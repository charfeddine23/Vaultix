package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import com.example.cloud.CloudPendingSyncCache
import com.example.cloud.CloudSyncUiState
import com.example.telemetry.DeveloperTelemetryManager
import com.example.telemetry.ErrorReportSource
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive


internal fun VaultixViewModel.handleNetworkConnectivityChange(
    wasOnline: Boolean,
    nowOnline: Boolean,
    allowRetryWhenAlreadyOnline: Boolean
) {
    if (!nowOnline || _storageRealm.value != StorageRealm.CLOUD_MEMORY) return
    viewModelScope.launch(Dispatchers.IO) {
        val uid = _activeCloudUid.value.ifBlank {
            runCatching { firebaseAuth?.currentUser?.uid }.getOrNull().orEmpty()
        }
        if (uid.isBlank() || _storageRealm.value != StorageRealm.CLOUD_MEMORY) return@launch
        if (!_hasCloudSessionSnapshotSynced.value || needsInitialCloudPullBeforePushForUid != null) {
            val cloudState = _cloudSyncState.value
            val shouldRetry = !wasOnline || (
                allowRetryWhenAlreadyOnline &&
                    cloudState !is CloudSyncUiState.Error &&
                    cloudState !is CloudSyncUiState.Syncing
                )
            if (shouldRetry) {
                retryHomeCloudSync(silentIfAlreadySyncing = true)
            }
        } else if (!wasOnline || hasPendingUnsyncedCloudWork(uid)) {
            triggerRealtimeCloudSync()
        }
    }
}

internal fun VaultixViewModel.hasPendingUnsyncedCloudWork(uid: String): Boolean {
    if (_storageRealm.value != StorageRealm.CLOUD_MEMORY || uid.isBlank()) return false
    if (hasLocalCloudSettingEdits || hasLocalCloudAppearanceEdits || hasPendingRoomSyncWork) return true
    if (needsInitialCloudPullBeforePushForUid == uid || initialCloudHandshakeDoneForUid != uid) return true
    if (CloudPendingSyncCache.loadPendingWithDirtyFields(getApplication<Application>(), uid) != null) return true
    val latestSettings = settings.value
    if (computeCloudSyncedSettingsFingerprint(latestSettings) != lastSyncedSettingsHash) return true
    val avatarB64 = encodeAvatarFileToBase64(latestSettings.profileAvatarPath)
    return avatarB64 != lastSyncedAvatarBase64
}

internal fun VaultixViewModel.startCloudAutoSyncObserver(uid: String) {
    if (_storageRealm.value != StorageRealm.CLOUD_MEMORY) return
    if (activeAutoSyncUid == uid && cloudAutoSyncJob?.isActive == true) {
        cloudSyncTriggerFlow.tryEmit(Unit)
        return
    }
    cloudAutoSyncJob?.cancel()
    activeAutoSyncUid = uid
    cloudAutoSyncJob = viewModelScope.launch(Dispatchers.IO) {
        val reactiveSnapshotFlow = combine(
            settings,
            allTransactions,
            allDebts,
            archivedAlgPosteSms
        ) { _, _, _, _ -> Unit }
        val onlineResumeFlow = _isOnline
            .drop(1)
            .distinctUntilChanged()
            .filter { it }
            .map { Unit }
        merge(reactiveSnapshotFlow, cloudSyncTriggerFlow, onlineResumeFlow)
            .collectLatest {
                val retryDelays = longArrayOf(1_000L, 3_000L, 8_000L, 20_000L, 30_000L)
                var attempt = 0
                var pullWaitCount = 0
                while (isActive && _storageRealm.value == StorageRealm.CLOUD_MEMORY) {
                    while (isApplyingCloudPull && isActive && _storageRealm.value == StorageRealm.CLOUD_MEMORY) {
                        delay(50L)
                    }
                    val currentUser = firebaseAuth?.currentUser ?: break
                    if (currentUser.uid != uid || !settings.value.hasLocalAccount) {
                        break
                    }
                    val stepResult = performImmediateCloudSyncStep(currentUser)
                    if (stepResult.isSuccess) {
                        break
                    }
                    if (stepResult.exceptionOrNull() is CloudPullInProgressException) {
                        pullWaitCount++
                        if (pullWaitCount > 40) break
                        delay(150L)
                        continue
                    }
                    if (!_isOnline.value) {
                        withTimeoutOrNull(60_000L) {
                            _isOnline.first { it }
                        }
                        attempt = 0
                    } else {
                        stepResult.exceptionOrNull()?.let { err ->
                            val queued = DeveloperTelemetryManager.recordHandledError(
                                context = getApplication<Application>(),
                                errorType = err.javaClass.simpleName.ifBlank { "CloudSyncError" },
                                throwable = err,
                                source = ErrorReportSource.CLOUD_SYNC,
                                screen = "cloud_sync"
                            )
                            if (queued) {
                                viewModelScope.launch(Dispatchers.IO) {
                                    delay(5_000L)
                                    developerTelemetryRepository?.let { repo ->
                                        DeveloperTelemetryManager.flushQueuedReportsIfSignedIn(getApplication<Application>(), repo)
                                    }
                                }
                            }
                        }
                        delay(retryDelays[attempt.coerceAtMost(retryDelays.lastIndex)])
                        if (attempt < retryDelays.lastIndex) {
                            attempt++
                        }
                    }
                }
            }
    }
}

internal fun VaultixViewModel.flushPendingCloudChangesAsync() {
    if (_storageRealm.value != StorageRealm.CLOUD_MEMORY) return
    val currentUser = firebaseAuth?.currentUser ?: return
    if (!settings.value.hasLocalAccount) return
    viewModelScope.launch(NonCancellable + Dispatchers.IO) {
        performImmediateCloudSyncStep(currentUser)
    }
}

internal suspend fun VaultixViewModel.performImmediateCloudSyncStep(
    user: FirebaseUser,
    forceSettingsAndSecrets: Boolean = false
): Result<Unit> = withContext(NonCancellable + Dispatchers.IO) {
    val repo = cloudRepository ?: return@withContext Result.failure(
        IllegalStateException("Cloud repository unavailable")
    )
    val appCtx = getApplication<Application>()
    val uid = user.uid
    cloudSyncPushMutex.withLock {
        if (_storageRealm.value != StorageRealm.CLOUD_MEMORY) return@withLock Result.success(Unit)
        val activeUser = firebaseAuth?.currentUser ?: return@withLock Result.failure(
            IllegalStateException("User signed out")
        )
        if (activeUser.uid != uid || !settings.value.hasLocalAccount) return@withLock Result.success(Unit)
        if ((isApplyingCloudPull || (!_hasCloudSessionSnapshotSynced.value && (_isHomeRetrySyncing.value || _isInitialCloudLaunchSyncPending.value))) && !forceSettingsAndSecrets) {
            return@withLock Result.failure(CloudPullInProgressException())
        }

        val pendingEnvelope = CloudPendingSyncCache.loadPendingWithDirtyFields(appCtx, uid)
        val pendingCached = pendingEnvelope?.settings
        val (dirtyFields, deletedKeyIds, deletedCcpIds) = synchronized(pendingDirtyFieldsLock) {
            Triple(
                pendingDirtySettingFields + pendingEnvelope?.dirtyFields.orEmpty(),
                pendingDeletedVaultKeyIds + pendingEnvelope?.deletedVaultKeyIds.orEmpty(),
                pendingDeletedCcpIds + pendingEnvelope?.deletedCcpIds.orEmpty()
            )
        }
        val preferApp = hasLocalCloudAppearanceEdits ||
            CloudPendingSyncCache.hasPendingAppearanceDirty(appCtx, uid)
        var forceOnce = forceSettingsAndSecrets || pendingCached != null

        // If initial Cloud handshake/pull didn't finish (e.g. offline at cold launch), pull first before pushing
        // so we never overwrite existing Cloud vault data, while preserving any edits made offline this session.
        if (needsInitialCloudPullBeforePushForUid == uid || initialCloudHandshakeDoneForUid != uid) {
            val dirtySettingsBeforePull = pendingCached?.let {
                CloudPendingSyncCache.mergeCloudAndLocalSettings(
                    cloud = settings.value,
                    localPending = it,
                    preferLocalAppearance = preferApp,
                    dirtyFields = dirtyFields,
                    deletedVaultKeyIds = deletedKeyIds,
                    deletedCcpIds = deletedCcpIds
                )
            } ?: settings.value
            val dirtySettingsFingerprint = computeCloudSyncedSettingsFingerprint(dirtySettingsBeforePull)
            val hadOfflineEdits = hasLocalCloudSettingEdits || pendingCached != null ||
                (lastSyncedSettingsHash != 0L && dirtySettingsFingerprint != lastSyncedSettingsHash)
            val pullRes = repo.pullVaultFromCloud()
            pullRes.onFailure { err ->
                val isAr = settings.value.language == "ar"
                _cloudSyncState.value = CloudSyncUiState.Error(friendlyCloudErrorMessage(err, isAr))
                return@withLock Result.failure(err)
            }
            val pulled = pullRes.getOrNull()
            if (pulled != null && pulled.hasExistingCloudData()) {
                applyPulledVaultWithOptionalMerge(
                    uid = uid,
                    pulled = pulled,
                    preserveLocalOfflineEdits = hadOfflineEdits,
                    pendingLocalSnapshot = dirtySettingsBeforePull,
                    preferLocalAppearance = preferApp,
                    pendingDirtyFields = dirtyFields,
                    pendingDeletedVaultKeyIds = deletedKeyIds,
                    pendingDeletedCcpIds = deletedCcpIds
                )
                if (hadOfflineEdits) {
                    forceOnce = true
                }
            } else if (pendingCached != null) {
                isApplyingCloudPull = true
                try {
                    prefsManager.updateSettings { current ->
                        CloudPendingSyncCache.mergeCloudAndLocalSettings(
                            cloud = current,
                            localPending = pendingCached,
                            preferLocalAppearance = preferApp,
                            dirtyFields = dirtyFields,
                            deletedVaultKeyIds = deletedKeyIds,
                            deletedCcpIds = deletedCcpIds
                        )
                    }
                } finally {
                    isApplyingCloudPull = false
                }
                forceOnce = true
            }
            val wasAwaitingInitialSync = !_hasCloudSessionSnapshotSynced.value
            initialCloudHandshakeDoneForUid = uid
            needsInitialCloudPullBeforePushForUid = null
            _hasCloudSessionSnapshotSynced.value = true
            if (wasAwaitingInitialSync) {
                viewModelScope.launch(Dispatchers.IO) {
                    runActiveRealmMaintenanceAndSmsScan()
                }
            }
        }

        var pass = 0
        var allSyncedCleanly = false
        var lastClearedMutationVersion = localCloudMutationVersion.get()
        while (pass < 3) {
            pass++
            if (_storageRealm.value != StorageRealm.CLOUD_MEMORY) break
            val latestUser = firebaseAuth?.currentUser ?: break
            if (latestUser.uid != uid || !settings.value.hasLocalAccount) break

            val mutationVersionAtStart = localCloudMutationVersion.get()
            val latestSettings = settings.value
            val txList = activeDao().getAllTransactionsList()
            val debtList = activeDao().getAllDebtsList()
            val archivedList = activeDao().getAllArchivedAlgPosteSmsList()
            val avatarB64 = encodeAvatarFileToBase64(latestSettings.profileAvatarPath)

            val sHash = computeCloudSyncedSettingsFingerprint(latestSettings)
            val tHash = computeCloudSyncedTransactionsFingerprint(txList)
            val dHash = computeCloudSyncedDebtsFingerprint(debtList)
            val aHash = computeCloudSyncedArchivedSmsFingerprint(archivedList)

            val settingsChanged = forceOnce || (sHash != lastSyncedSettingsHash)
            val avatarChanged = forceOnce || (avatarB64 != lastSyncedAvatarBase64)
            val txChanged = tHash != lastSyncedTxHash
            val debtChanged = dHash != lastSyncedDebtHash
            val archivedChanged = aHash != lastSyncedArchivedSmsHash
            if (txChanged || debtChanged || archivedChanged) {
                hasPendingRoomSyncWork = true
            }
            forceOnce = false

            if (!settingsChanged && !avatarChanged && !txChanged && !debtChanged && !archivedChanged) {
                if (_cloudSyncState.value !is CloudSyncUiState.Success) {
                    val syncedAt = System.currentTimeMillis()
                    recordLastCloudSyncMillis(syncedAt)
                    _cloudSyncState.value = CloudSyncUiState.Success(
                        syncedAtMillis = syncedAt,
                        transactionCount = txList.size,
                        debtCount = debtList.size
                    )
                }
                lastClearedMutationVersion = mutationVersionAtStart
                allSyncedCleanly = true
                break
            }

            _cloudSyncState.value = CloudSyncUiState.Syncing
            val canPushSecrets = secretsDecryptionBlockedUid != uid
            val pushRes = repo.pushVaultToCloud(
                user = latestUser,
                settings = latestSettings,
                transactions = txList,
                debts = debtList,
                archivedSms = archivedList,
                avatarBase64 = avatarB64,
                syncSettings = settingsChanged,
                syncTransactions = txChanged,
                syncDebts = debtChanged,
                syncSecrets = (settingsChanged || avatarChanged) && canPushSecrets,
                syncArchivedSms = archivedChanged
            )
            val summary = pushRes.getOrElse { err ->
                val isAr = settings.value.language == "ar"
                _cloudSyncState.value = CloudSyncUiState.Error(friendlyCloudErrorMessage(err, isAr))
                return@withLock Result.failure(err)
            }
            lastSyncedSettingsHash = sHash
            lastSyncedAppearanceHash = computeCloudSyncedAppearanceFingerprint(latestSettings)
            lastSyncedTxHash = tHash
            lastSyncedDebtHash = dHash
            lastSyncedArchivedSmsHash = aHash
            lastSyncedAvatarBase64 = avatarB64
            recordLastCloudSyncMillis(summary.syncedAtMillis)
            _cloudSyncState.value = CloudSyncUiState.Success(
                syncedAtMillis = summary.syncedAtMillis,
                transactionCount = summary.transactionCount,
                debtCount = summary.debtCount
            )

            // Check if another edit occurred during the network push; if not, we're up to date
            val afterSettings = settings.value
            val afterAvatar = encodeAvatarFileToBase64(afterSettings.profileAvatarPath)
            if (localCloudMutationVersion.get() == mutationVersionAtStart &&
                computeCloudSyncedSettingsFingerprint(afterSettings) == lastSyncedSettingsHash &&
                afterAvatar == lastSyncedAvatarBase64 &&
                computeCloudSyncedTransactionsFingerprint(activeDao().getAllTransactionsList()) == lastSyncedTxHash &&
                computeCloudSyncedDebtsFingerprint(activeDao().getAllDebtsList()) == lastSyncedDebtHash &&
                computeCloudSyncedArchivedSmsFingerprint(activeDao().getAllArchivedAlgPosteSmsList()) == lastSyncedArchivedSmsHash
            ) {
                lastClearedMutationVersion = mutationVersionAtStart
                allSyncedCleanly = true
                break
            }
        }
        if (allSyncedCleanly) {
            var clearedAll = false
            synchronized(pendingDirtyFieldsLock) {
                if (localCloudMutationVersion.get() == lastClearedMutationVersion) {
                    hasLocalCloudSettingEdits = false
                    hasLocalCloudAppearanceEdits = false
                    hasPendingRoomSyncWork = false
                    pendingDirtySettingFields.clear()
                    pendingDeletedVaultKeyIds.clear()
                    pendingDeletedCcpIds.clear()
                    clearedAll = true
                }
            }
            if (clearedAll) {
                CloudPendingSyncCache.clear(appCtx, uid)
            } else {
                cloudSyncTriggerFlow.tryEmit(Unit)
            }
        }
        Result.success(Unit)
    }
}

internal fun VaultixViewModel.stopCloudProfileListener() {
    activeAutoSyncUid = null
    cloudAutoSyncJob?.cancel()
    cloudAutoSyncJob = null
    initialCloudHandshakeDoneForUid = null
    needsInitialCloudPullBeforePushForUid = null
}


