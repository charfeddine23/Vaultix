package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.data.UserSettings
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import com.example.cloud.CloudPendingSyncCache
import com.example.cloud.CloudSyncUiState
import com.google.firebase.auth.FirebaseUser


internal suspend fun VaultixViewModel.restoreCloudSessionOnLaunch(user: FirebaseUser) {
    val repo = cloudRepository ?: return
    val appCtx = getApplication<Application>()
    val isAr = settings.value.language == "ar"
    _cloudSyncState.value = CloudSyncUiState.Syncing

    val (pendingEnvelope, pendingAppearanceDirty) = withContext(Dispatchers.IO) {
        CloudPendingSyncCache.loadPendingWithDirtyFields(appCtx, user.uid) to
            CloudPendingSyncCache.hasPendingAppearanceDirty(appCtx, user.uid)
    }
    val pendingCached = pendingEnvelope?.settings
    val diskDirtyFields = pendingEnvelope?.dirtyFields.orEmpty()
    val diskDeletedKeys = pendingEnvelope?.deletedVaultKeyIds.orEmpty()
    val diskDeletedCcps = pendingEnvelope?.deletedCcpIds.orEmpty()
    val (combinedDirtyAtStart, combinedDeletedKeysAtStart, combinedDeletedCcpsAtStart) = synchronized(pendingDirtyFieldsLock) {
        pendingDirtySettingFields.addAll(diskDirtyFields)
        pendingDeletedVaultKeyIds.addAll(diskDeletedKeys)
        pendingDeletedCcpIds.addAll(diskDeletedCcps)
        Triple(
            pendingDirtySettingFields.toSet(),
            pendingDeletedVaultKeyIds.toSet(),
            pendingDeletedCcpIds.toSet()
        )
    }
    val preferLocalApp = hasLocalCloudAppearanceEdits || pendingAppearanceDirty
    val prePullSnapshot = pendingCached?.let {
        CloudPendingSyncCache.mergeCloudAndLocalSettings(
            cloud = settings.value,
            localPending = it,
            preferLocalAppearance = preferLocalApp,
            dirtyFields = combinedDirtyAtStart,
            deletedVaultKeyIds = combinedDeletedKeysAtStart,
            deletedCcpIds = combinedDeletedCcpsAtStart
        )
    } ?: settings.value
    val prePullSettingsHash = computeCloudSyncedSettingsFingerprint(prePullSnapshot)

    val pullResult = withContext(Dispatchers.IO) {
        cloudSyncPushMutex.withLock {
            repo.pullVaultFromCloud()
        }
    }
    pullResult.onSuccess { pulled ->
        val currentSettings = settings.value
        val userEditedDuringPull = computeCloudSyncedSettingsFingerprint(currentSettings) != prePullSettingsHash
        val userEditedAppearanceDuringPull = computeCloudSyncedAppearanceFingerprint(currentSettings) !=
            computeCloudSyncedAppearanceFingerprint(prePullSnapshot)
        val effectivePreferApp = preferLocalApp || userEditedAppearanceDuringPull
        val dirtyDuringPull = CloudPendingSyncCache.computeChangedSettingFields(prePullSnapshot, currentSettings)
        val deletedKeysDuringPull = CloudPendingSyncCache.computeDeletedVaultKeyIds(prePullSnapshot.vaultKeysJson, currentSettings.vaultKeysJson)
        val deletedCcpsDuringPull = CloudPendingSyncCache.computeDeletedCcpIds(prePullSnapshot.ccpAccountsJson, currentSettings.ccpAccountsJson)
        val (mergedDirtyFields, mergedDeletedKeys, mergedDeletedCcps) = synchronized(pendingDirtyFieldsLock) {
            pendingDirtySettingFields.addAll(dirtyDuringPull)
            pendingDeletedVaultKeyIds.addAll(deletedKeysDuringPull)
            pendingDeletedCcpIds.addAll(deletedCcpsDuringPull)
            Triple(
                pendingDirtySettingFields.toSet(),
                pendingDeletedVaultKeyIds.toSet(),
                pendingDeletedCcpIds.toSet()
            )
        }
        val localToPreserve = if (userEditedDuringPull) {
            pendingCached?.let {
                CloudPendingSyncCache.mergeCloudAndLocalSettings(
                    cloud = it,
                    localPending = currentSettings,
                    preferLocalAppearance = userEditedAppearanceDuringPull,
                    dirtyFields = mergedDirtyFields,
                    deletedVaultKeyIds = mergedDeletedKeys,
                    deletedCcpIds = mergedDeletedCcps
                )
            } ?: currentSettings
        } else {
            pendingCached
        }
        val hadOfflineEdits = hasLocalCloudSettingEdits || pendingCached != null || userEditedDuringPull ||
            mergedDeletedKeys.isNotEmpty() || mergedDeletedCcps.isNotEmpty()

        if (pulled.hasExistingCloudData()) {
            applyPulledVaultWithOptionalMerge(
                uid = user.uid,
                pulled = pulled,
                preserveLocalOfflineEdits = hadOfflineEdits,
                pendingLocalSnapshot = localToPreserve,
                preferLocalAppearance = effectivePreferApp,
                pendingDirtyFields = mergedDirtyFields,
                pendingDeletedVaultKeyIds = mergedDeletedKeys,
                pendingDeletedCcpIds = mergedDeletedCcps
            )
        } else {
            if (localToPreserve != null) {
                isApplyingCloudPull = true
                try {
                    prefsManager.updateSettings { current ->
                        CloudPendingSyncCache.mergeCloudAndLocalSettings(
                            cloud = current,
                            localPending = localToPreserve,
                            preferLocalAppearance = effectivePreferApp,
                            dirtyFields = mergedDirtyFields,
                            deletedVaultKeyIds = mergedDeletedKeys,
                            deletedCcpIds = mergedDeletedCcps
                        )
                    }
                } finally {
                    isApplyingCloudPull = false
                }
            }
            activateGoogleConnectedAccount(user)
        }
        initialCloudHandshakeDoneForUid = user.uid
        needsInitialCloudPullBeforePushForUid = null
        _hasCloudSessionSnapshotSynced.value = true
        val now = System.currentTimeMillis()
        recordLastCloudSyncMillis(now)
        val txCount = withContext(Dispatchers.IO) { activeDao().getAllTransactionsList().size }
        val debtCount = withContext(Dispatchers.IO) { activeDao().getAllDebtsList().size }
        _cloudSyncState.value = CloudSyncUiState.Success(
            syncedAtMillis = now,
            transactionCount = txCount,
            debtCount = debtCount
        )
        startCloudProfileListener(user.uid)
        if (hadOfflineEdits) {
            hasLocalCloudSettingEdits = true
            if (effectivePreferApp) hasLocalCloudAppearanceEdits = true
            flushPendingCloudChangesAsync()
        } else {
            hasLocalCloudSettingEdits = false
            hasLocalCloudAppearanceEdits = false
            synchronized(pendingDirtyFieldsLock) {
                pendingDirtySettingFields.clear()
                pendingDeletedVaultKeyIds.clear()
                pendingDeletedCcpIds.clear()
            }
            withContext(Dispatchers.IO) {
                CloudPendingSyncCache.clear(appCtx, user.uid)
            }
        }
    }.onFailure { err ->
        needsInitialCloudPullBeforePushForUid = user.uid
        val msg = friendlyCloudErrorMessage(err, isAr)
        _cloudSyncState.value = CloudSyncUiState.Error(msg)
        startCloudProfileListener(user.uid)
        _toastEvent.emit(
            if (isAr) "تعذّر جلب البيانات السحابية — تحقّق من الاتصال: $msg"
            else "Unable to fetch Cloud data — check connection: $msg"
        )
    }
}

internal suspend fun VaultixViewModel.syncAfterCloudSignIn(
    user: FirebaseUser,
    showFeedback: Boolean,
    registrationFirstName: String? = null,
    registrationLastName: String? = null,
    registrationUsername: String? = null,
    guestMigration: GuestMigrationPayload? = null
) {
    val repo = cloudRepository ?: return
    val appCtx = getApplication<Application>()
    val isAr = settings.value.language == "ar"
    _cloudSyncState.value = CloudSyncUiState.Syncing

    val pendingEnvelope = withContext(Dispatchers.IO) {
        CloudPendingSyncCache.loadPendingWithDirtyFields(appCtx, user.uid)
    }
    val pendingCached = pendingEnvelope?.settings
    val (cachedDirtyFields, cachedDeletedKeys, cachedDeletedCcps) = synchronized(pendingDirtyFieldsLock) {
        Triple(
            pendingDirtySettingFields + pendingEnvelope?.dirtyFields.orEmpty(),
            pendingDeletedVaultKeyIds + pendingEnvelope?.deletedVaultKeyIds.orEmpty(),
            pendingDeletedCcpIds + pendingEnvelope?.deletedCcpIds.orEmpty()
        )
    }

    fun applyDefaultProfileFields() {
        if (!registrationUsername.isNullOrBlank()) {
            activateRegisteredCloudProfile(
                user = user,
                firstName = registrationFirstName.orEmpty(),
                lastName = registrationLastName.orEmpty(),
                username = registrationUsername
            )
        } else {
            activateGoogleConnectedAccount(user)
        }
    }

    suspend fun insertExtraGuestRecords(migration: GuestMigrationPayload?) {
        if (migration == null) return
        if (migration.transactions.isEmpty() && migration.debts.isEmpty() && migration.archivedSms.isEmpty()) return
        withContext(Dispatchers.IO) {
            val db = activeDatabase()
            val daoRef = activeDao()
            val existingTxKeys = daoRef.getAllTransactionsList().map {
                buildTransactionDedupeKey(it.type.name, it.amount, it.category, it.title, it.dateMillis)
            }.toHashSet()
            val toInsertTx = migration.transactions.filter { tx ->
                existingTxKeys.add(buildTransactionDedupeKey(tx.type.name, tx.amount, tx.category, tx.title, tx.dateMillis))
            }.map { it.copy(id = 0L) }

            val existingDebtKeys = daoRef.getAllDebtsList().map {
                buildDebtDedupeKey(it.type.name, it.personName, it.amount, it.createdDateMillis)
            }.toHashSet()
            val toInsertDebts = migration.debts.filter { debt ->
                existingDebtKeys.add(buildDebtDedupeKey(debt.type.name, debt.personName, debt.amount, debt.createdDateMillis))
            }.map { it.copy(id = 0L) }

            db.withTransaction {
                if (toInsertTx.isNotEmpty()) daoRef.insertTransactions(toInsertTx)
                if (toInsertDebts.isNotEmpty()) daoRef.insertDebts(toInsertDebts)
                if (migration.archivedSms.isNotEmpty()) daoRef.insertArchivedSmsIfMissing(migration.archivedSms)
            }
        }
    }

    val combinedLocalForMerge: UserSettings? = when {
        guestMigration != null && pendingCached != null ->
            CloudPendingSyncCache.mergeCloudAndLocalSettings(
                cloud = guestMigration.settings,
                localPending = pendingCached,
                dirtyFields = cachedDirtyFields,
                deletedVaultKeyIds = cachedDeletedKeys,
                deletedCcpIds = cachedDeletedCcps
            )
        guestMigration != null -> guestMigration.settings
        else -> pendingCached
    }

    cloudSyncPushMutex.withLock {
        val pullResult = withContext(Dispatchers.IO) {
            repo.pullVaultFromCloud()
        }
        pullResult.onFailure { err ->
            applyDefaultProfileFields()
            if (combinedLocalForMerge != null) {
                isApplyingCloudPull = true
                try {
                    prefsManager.updateSettings { current ->
                        CloudPendingSyncCache.mergeCloudAndLocalSettings(
                            cloud = current,
                            localPending = combinedLocalForMerge,
                            dirtyFields = cachedDirtyFields,
                            deletedVaultKeyIds = cachedDeletedKeys,
                            deletedCcpIds = cachedDeletedCcps
                        )
                    }
                } finally {
                    isApplyingCloudPull = false
                }
                hasLocalCloudSettingEdits = true
                withContext(Dispatchers.IO) {
                    CloudPendingSyncCache.savePending(
                        context = appCtx,
                        uid = user.uid,
                        settings = settings.value,
                        commitSync = true,
                        dirtyFields = cachedDirtyFields,
                        deletedVaultKeyIds = cachedDeletedKeys,
                        deletedCcpIds = cachedDeletedCcps
                    )
                }
            }
            insertExtraGuestRecords(guestMigration)
            needsInitialCloudPullBeforePushForUid = user.uid
            val msg = friendlyCloudErrorMessage(err, isAr)
            _cloudSyncState.value = CloudSyncUiState.Error(msg)
            if (showFeedback) {
                _toastEvent.emit(
                    if (isAr) "تعذّر الاتصال بالسحابة لجلب بيانات الحساب: $msg"
                    else "Failed to fetch Cloud account data: $msg"
                )
            }
            return@withLock
        }

        val pulled = pullResult.getOrNull() ?: return@withLock
        if (pulled.hasExistingCloudData()) {
            var (restoredTxCount, restoredDebtCount) = applyPulledVaultWithOptionalMerge(
                uid = user.uid,
                pulled = pulled,
                preserveLocalOfflineEdits = combinedLocalForMerge != null,
                pendingLocalSnapshot = combinedLocalForMerge,
                preferLocalAppearance = guestMigration != null ||
                    CloudPendingSyncCache.hasPendingAppearanceDirty(appCtx, user.uid),
                pendingDirtyFields = cachedDirtyFields,
                pendingDeletedVaultKeyIds = cachedDeletedKeys,
                pendingDeletedCcpIds = cachedDeletedCcps
            )
            if (pulled.settings == null) {
                applyDefaultProfileFields()
            }
            if (guestMigration != null) {
                insertExtraGuestRecords(guestMigration)
                val (updatedTxCount, updatedDebtCount) = withContext(Dispatchers.IO) {
                    activeDao().getAllTransactionsList().size to activeDao().getAllDebtsList().size
                }
                restoredTxCount = updatedTxCount
                restoredDebtCount = updatedDebtCount
            }
            initialCloudHandshakeDoneForUid = user.uid
            needsInitialCloudPullBeforePushForUid = null
            _hasCloudSessionSnapshotSynced.value = true

            val hasExtraLocalDataToPush = guestMigration != null || pendingCached != null
            if (hasExtraLocalDataToPush) {
                val latestSettings = settings.value
                withContext(Dispatchers.IO) {
                    CloudPendingSyncCache.savePending(
                        context = appCtx,
                        uid = user.uid,
                        settings = latestSettings,
                        commitSync = true,
                        dirtyFields = cachedDirtyFields,
                        deletedVaultKeyIds = cachedDeletedKeys,
                        deletedCcpIds = cachedDeletedCcps
                    )
                }
                val (txList, debtList, smsList) = withContext(Dispatchers.IO) {
                    Triple(
                        activeDao().getAllTransactionsList(),
                        activeDao().getAllDebtsList(),
                        activeDao().getAllArchivedAlgPosteSmsList()
                    )
                }
                val avatarB64 = withContext(Dispatchers.IO) { encodeAvatarFileToBase64(latestSettings.profileAvatarPath) }
                val pushMergedRes = withContext(Dispatchers.IO) {
                    repo.pushVaultToCloud(
                        user = user,
                        settings = latestSettings,
                        transactions = txList,
                        debts = debtList,
                        archivedSms = smsList,
                        avatarBase64 = avatarB64,
                        syncSettings = true,
                        syncTransactions = txList.isNotEmpty(),
                        syncDebts = debtList.isNotEmpty(),
                        syncSecrets = secretsDecryptionBlockedUid != user.uid,
                        syncArchivedSms = smsList.isNotEmpty()
                    )
                }
                pushMergedRes.onSuccess { summary ->
                    hasLocalCloudSettingEdits = false
                    hasLocalCloudAppearanceEdits = false
                    synchronized(pendingDirtyFieldsLock) {
                        pendingDirtySettingFields.clear()
                        pendingDeletedVaultKeyIds.clear()
                        pendingDeletedCcpIds.clear()
                    }
                    withContext(Dispatchers.IO) { CloudPendingSyncCache.clear(appCtx, user.uid) }
                    lastSyncedSettingsHash = computeCloudSyncedSettingsFingerprint(latestSettings)
                    lastSyncedAppearanceHash = computeCloudSyncedAppearanceFingerprint(latestSettings)
                    lastSyncedTxHash = computeCloudSyncedTransactionsFingerprint(txList)
                    lastSyncedDebtHash = computeCloudSyncedDebtsFingerprint(debtList)
                    lastSyncedArchivedSmsHash = computeCloudSyncedArchivedSmsFingerprint(smsList)
                    lastSyncedAvatarBase64 = avatarB64
                    recordLastCloudSyncMillis(summary.syncedAtMillis)
                }.onFailure {
                    hasLocalCloudSettingEdits = true
                }
            } else {
                hasLocalCloudSettingEdits = false
                hasLocalCloudAppearanceEdits = false
                synchronized(pendingDirtyFieldsLock) {
                    pendingDirtySettingFields.clear()
                    pendingDeletedVaultKeyIds.clear()
                    pendingDeletedCcpIds.clear()
                }
                withContext(Dispatchers.IO) { CloudPendingSyncCache.clear(appCtx, user.uid) }
            }

            val resolvedDisplayName = listOf(settings.value.firstName, settings.value.lastName)
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .ifBlank { settings.value.localUsername }
                .ifBlank { user.displayName?.trim().orEmpty() }
            if (resolvedDisplayName.isNotBlank()) {
                persistSavedQuickAccount(
                    displayName = resolvedDisplayName,
                    email = user.email.orEmpty(),
                    isCloudLinked = true,
                    uid = user.uid
                )
            }
            val now = System.currentTimeMillis()
            recordLastCloudSyncMillis(now)
            _cloudSyncState.value = CloudSyncUiState.Success(
                syncedAtMillis = now,
                transactionCount = restoredTxCount,
                debtCount = restoredDebtCount
            )
            if (showFeedback) {
                _toastEvent.emit(
                    if (isAr) "تمت استعادة الحساب السحابي بالكامل ($restoredTxCount معاملة) ✓"
                    else "Cloud account restored ($restoredTxCount transactions) ✓"
                )
            }
            return@withLock
        }

        // Brand-new Cloud account with no remote vault yet -> apply profile defaults + migrate any Guest/pending data cleanly
        clearCloudSessionInMemoryStorage(appCtx)
        applyDefaultProfileFields()
        if (combinedLocalForMerge != null) {
            isApplyingCloudPull = true
            try {
                prefsManager.updateSettings { current ->
                    CloudPendingSyncCache.mergeCloudAndLocalSettings(
                        cloud = current,
                        localPending = combinedLocalForMerge,
                        dirtyFields = cachedDirtyFields,
                        deletedVaultKeyIds = cachedDeletedKeys,
                        deletedCcpIds = cachedDeletedCcps
                    )
                }
            } finally {
                isApplyingCloudPull = false
            }
        }
        insertExtraGuestRecords(guestMigration)

        val latestSettings = settings.value
        val (txList, debtList, smsList) = withContext(Dispatchers.IO) {
            Triple(
                activeDao().getAllTransactionsList(),
                activeDao().getAllDebtsList(),
                activeDao().getAllArchivedAlgPosteSmsList()
            )
        }
        withContext(Dispatchers.IO) {
            CloudPendingSyncCache.savePending(
                context = appCtx,
                uid = user.uid,
                settings = latestSettings,
                commitSync = true,
                dirtyFields = cachedDirtyFields,
                deletedVaultKeyIds = cachedDeletedKeys,
                deletedCcpIds = cachedDeletedCcps
            )
        }
        // Pull confirmed Firestore is empty, so allow future immediate auto-syncs even if initial push fails transiently
        initialCloudHandshakeDoneForUid = user.uid
        needsInitialCloudPullBeforePushForUid = null
        _hasCloudSessionSnapshotSynced.value = true
        val avatarB64 = withContext(Dispatchers.IO) { encodeAvatarFileToBase64(latestSettings.profileAvatarPath) }
        val pushResult = withContext(Dispatchers.IO) {
            repo.pushVaultToCloud(
                user = user,
                settings = latestSettings,
                transactions = txList,
                debts = debtList,
                archivedSms = smsList,
                avatarBase64 = avatarB64,
                syncSettings = true,
                syncTransactions = txList.isNotEmpty(),
                syncDebts = debtList.isNotEmpty(),
                syncSecrets = secretsDecryptionBlockedUid != user.uid,
                syncArchivedSms = smsList.isNotEmpty()
            )
        }
        pushResult.onSuccess { summary ->
            hasLocalCloudSettingEdits = false
            hasLocalCloudAppearanceEdits = false
            synchronized(pendingDirtyFieldsLock) {
                pendingDirtySettingFields.clear()
                pendingDeletedVaultKeyIds.clear()
                pendingDeletedCcpIds.clear()
            }
            withContext(Dispatchers.IO) { CloudPendingSyncCache.clear(appCtx, user.uid) }
            lastSyncedSettingsHash = computeCloudSyncedSettingsFingerprint(latestSettings)
            lastSyncedAppearanceHash = computeCloudSyncedAppearanceFingerprint(latestSettings)
            lastSyncedTxHash = computeCloudSyncedTransactionsFingerprint(txList)
            lastSyncedDebtHash = computeCloudSyncedDebtsFingerprint(debtList)
            lastSyncedArchivedSmsHash = computeCloudSyncedArchivedSmsFingerprint(smsList)
            lastSyncedAvatarBase64 = avatarB64
            recordLastCloudSyncMillis(summary.syncedAtMillis)
            _cloudSyncState.value = CloudSyncUiState.Success(
                syncedAtMillis = summary.syncedAtMillis,
                transactionCount = summary.transactionCount,
                debtCount = summary.debtCount
            )
            if (showFeedback) {
                _toastEvent.emit(
                    if (isAr) "تم إنشاء ومزامنة الحساب السحابي الجديد ✓"
                    else "New Cloud account initialized & synced ✓"
                )
            }
        }.onFailure { err ->
            hasLocalCloudSettingEdits = true
            val msg = friendlyCloudErrorMessage(err, isAr)
            _cloudSyncState.value = CloudSyncUiState.Error(msg)
            if (showFeedback) {
                _toastEvent.emit(
                    if (isAr) "تعذرت المزامنة السحابية: $msg"
                    else "Cloud sync failed: $msg"
                )
            }
        }
    }
}

fun VaultixViewModel.syncNowWithCloud(showFeedback: Boolean = true) {
    val user = firebaseAuth?.currentUser
    val repo = cloudRepository
    val appCtx = getApplication<Application>()
    val isAr = settings.value.language == "ar"
    if (user == null || repo == null || _storageRealm.value != StorageRealm.CLOUD_MEMORY) {
        val msg = if (isAr) "سجّل الدخول بحساب سحابي أولاً للمزامنة" else "Sign in with a Cloud account first to sync"
        _cloudSyncState.value = CloudSyncUiState.Error(msg)
        if (showFeedback) {
            viewModelScope.launch { _toastEvent.emit(msg) }
        }
        return
    }

    viewModelScope.launch {
        cloudSyncPushMutex.withLock {
            val (pendingEnvelope, pendingAppearanceDirty) = withContext(Dispatchers.IO) {
                CloudPendingSyncCache.loadPendingWithDirtyFields(appCtx, user.uid) to
                    CloudPendingSyncCache.hasPendingAppearanceDirty(appCtx, user.uid)
            }
            val pendingCached = pendingEnvelope?.settings
            val (dirtyFields, deletedKeyIds, deletedCcpIds) = synchronized(pendingDirtyFieldsLock) {
                Triple(
                    pendingDirtySettingFields + pendingEnvelope?.dirtyFields.orEmpty(),
                    pendingDeletedVaultKeyIds + pendingEnvelope?.deletedVaultKeyIds.orEmpty(),
                    pendingDeletedCcpIds + pendingEnvelope?.deletedCcpIds.orEmpty()
                )
            }
            val preferLocalApp = hasLocalCloudAppearanceEdits || pendingAppearanceDirty
            if (needsInitialCloudPullBeforePushForUid == user.uid || initialCloudHandshakeDoneForUid != user.uid) {
                val dirtySettingsBeforePull = pendingCached?.let {
                    CloudPendingSyncCache.mergeCloudAndLocalSettings(
                        cloud = settings.value,
                        localPending = it,
                        preferLocalAppearance = preferLocalApp,
                        dirtyFields = dirtyFields,
                        deletedVaultKeyIds = deletedKeyIds,
                        deletedCcpIds = deletedCcpIds
                    )
                } ?: settings.value
                val dirtyFingerprint = computeCloudSyncedSettingsFingerprint(dirtySettingsBeforePull)
                val hadOfflineEdits = hasLocalCloudSettingEdits || pendingCached != null ||
                    deletedKeyIds.isNotEmpty() || deletedCcpIds.isNotEmpty() ||
                    (lastSyncedSettingsHash != 0L && dirtyFingerprint != lastSyncedSettingsHash)

                val pullRes = withContext(Dispatchers.IO) { repo.pullVaultFromCloud() }
                pullRes.onFailure { err ->
                    val msg = friendlyCloudErrorMessage(err, isAr)
                    _cloudSyncState.value = CloudSyncUiState.Error(msg)
                    if (showFeedback) {
                        _toastEvent.emit(
                            if (isAr) "تعذرت المزامنة السحابية: $msg"
                            else "Cloud sync failed: $msg"
                        )
                    }
                    return@withLock
                }
                val pulled = pullRes.getOrNull()
                if (pulled != null && pulled.hasExistingCloudData()) {
                    applyPulledVaultWithOptionalMerge(
                        uid = user.uid,
                        pulled = pulled,
                        preserveLocalOfflineEdits = hadOfflineEdits,
                        pendingLocalSnapshot = dirtySettingsBeforePull,
                        preferLocalAppearance = preferLocalApp,
                        pendingDirtyFields = dirtyFields,
                        pendingDeletedVaultKeyIds = deletedKeyIds,
                        pendingDeletedCcpIds = deletedCcpIds
                    )
                } else if (pendingCached != null) {
                    isApplyingCloudPull = true
                    try {
                        prefsManager.updateSettings { current ->
                            CloudPendingSyncCache.mergeCloudAndLocalSettings(
                                cloud = current,
                                localPending = pendingCached,
                                preferLocalAppearance = preferLocalApp,
                                dirtyFields = dirtyFields,
                                deletedVaultKeyIds = deletedKeyIds,
                                deletedCcpIds = deletedCcpIds
                            )
                        }
                    } finally {
                        isApplyingCloudPull = false
                    }
                }
                initialCloudHandshakeDoneForUid = user.uid
                needsInitialCloudPullBeforePushForUid = null
                _hasCloudSessionSnapshotSynced.value = true
            } else {
                _hasCloudSessionSnapshotSynced.value = true
            }

            _cloudSyncState.value = CloudSyncUiState.Syncing
            val (latestSettings, txList, debtList, smsList) = withContext(Dispatchers.IO) {
                CloudVaultSnapshotForSync(
                    settings = settings.value,
                    transactions = activeDao().getAllTransactionsList(),
                    debts = activeDao().getAllDebtsList(),
                    archivedSms = activeDao().getAllArchivedAlgPosteSmsList()
                )
            }
            val avatarB64 = withContext(Dispatchers.IO) { encodeAvatarFileToBase64(latestSettings.profileAvatarPath) }
            val result = withContext(Dispatchers.IO) {
                repo.pushVaultToCloud(
                    user = user,
                    settings = latestSettings,
                    transactions = txList,
                    debts = debtList,
                    archivedSms = smsList,
                    avatarBase64 = avatarB64,
                    syncSettings = true,
                    syncTransactions = true,
                    syncDebts = true,
                    syncSecrets = secretsDecryptionBlockedUid != user.uid,
                    syncArchivedSms = true
                )
            }
            result.onSuccess { summary ->
                hasLocalCloudSettingEdits = false
                hasLocalCloudAppearanceEdits = false
                synchronized(pendingDirtyFieldsLock) {
                    pendingDirtySettingFields.clear()
                    pendingDeletedVaultKeyIds.clear()
                    pendingDeletedCcpIds.clear()
                }
                withContext(Dispatchers.IO) { CloudPendingSyncCache.clear(appCtx, user.uid) }
                lastSyncedSettingsHash = computeCloudSyncedSettingsFingerprint(latestSettings)
                lastSyncedAppearanceHash = computeCloudSyncedAppearanceFingerprint(latestSettings)
                lastSyncedTxHash = computeCloudSyncedTransactionsFingerprint(txList)
                lastSyncedDebtHash = computeCloudSyncedDebtsFingerprint(debtList)
                lastSyncedArchivedSmsHash = computeCloudSyncedArchivedSmsFingerprint(smsList)
                lastSyncedAvatarBase64 = avatarB64
                recordLastCloudSyncMillis(summary.syncedAtMillis)
                _hasCloudSessionSnapshotSynced.value = true
                _cloudSyncState.value = CloudSyncUiState.Success(
                    syncedAtMillis = summary.syncedAtMillis,
                    transactionCount = summary.transactionCount,
                    debtCount = summary.debtCount
                )
                if (showFeedback) {
                    _toastEvent.emit(
                        if (isAr) "تمت المزامنة السحابية الكاملة (${summary.transactionCount} معاملة • ${summary.debtCount} ديون) ☁️"
                        else "Full Cloud sync complete (${summary.transactionCount} tx • ${summary.debtCount} debts) ☁️"
                    )
                }
            }.onFailure { err ->
                val msg = friendlyCloudErrorMessage(err, isAr)
                _cloudSyncState.value = CloudSyncUiState.Error(msg)
                if (showFeedback) {
                    _toastEvent.emit(
                        if (isAr) "تعذرت المزامنة السحابية: $msg"
                        else "Cloud sync failed: $msg"
                    )
                }
            }
        }
    }
}

fun VaultixViewModel.retryHomeCloudSync(silentIfAlreadySyncing: Boolean = false) {
    val appCtx = getApplication<Application>()
    _isOnline.value = checkNetworkConnected(appCtx)
    if (_storageRealm.value != StorageRealm.CLOUD_MEMORY) return
    val user = firebaseAuth?.currentUser ?: return
    val isAr = settings.value.language == "ar"

    if (_isInitialCloudLaunchSyncPending.value || _isHomeRetrySyncing.value) {
        if (!silentIfAlreadySyncing) {
            viewModelScope.launch {
                _toastEvent.emit(
                    if (isAr) "المزامنة قيد التنفيذ بالفعل..." else "Sync is already in progress..."
                )
            }
        }
        return
    }

    if (!_hasCloudSessionSnapshotSynced.value || needsInitialCloudPullBeforePushForUid != null) {
        viewModelScope.launch {
            _isHomeRetrySyncing.value = true
            _cloudSyncState.value = CloudSyncUiState.Syncing
            try {
                val completed = withTimeoutOrNull(10_000L) {
                    restoreCloudSessionOnLaunch(user)
                    true
                }
                if (completed == null) {
                    needsInitialCloudPullBeforePushForUid = user.uid
                    _cloudSyncState.value = CloudSyncUiState.Error(
                        if (isAr) "انتهت مهلة الاتصال بالسحابة" else "Cloud connection timed out"
                    )
                }
            } finally {
                _isHomeRetrySyncing.value = false
                _isOnline.value = checkNetworkConnected(appCtx)
            }
        }
    } else {
        syncNowWithCloud(showFeedback = true)
    }
}


