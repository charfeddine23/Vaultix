package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.lifecycle.viewModelScope
import com.example.cloud.CloudPendingSyncCache
import com.example.cloud.CloudSyncUiState
import com.example.cloud.GoogleDriveBackupManager
import com.example.cloud.GoogleDriveBackupPrefs
import com.example.cloud.GoogleDriveBackupScheduler
import com.example.crypto.BinanceCryptoCodec
import com.example.crypto.CRYPTO_PRICE_REFRESH_INTERVAL_MILLIS
import com.example.data.HubVaultCodec
import com.example.data.SessionMetaStore
import com.example.data.VaultDisplayStateStore
import com.example.market.GoldAssetCodec
import com.example.sms.AlgPosteSmsLiveEvents
import com.example.notification.DebtReminderScheduler
import com.example.update.AppUpdateManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.yield

internal fun VaultixViewModel.setupCloudMemoryUpdateHook() {
    prefsManager.onCloudMemoryUpdated = { prev, updated, commitSync ->
        if (!isApplyingCloudPull && _storageRealm.value == StorageRealm.CLOUD_MEMORY) {
            val uid = _activeCloudUid.value.ifBlank {
                runCatching { firebaseAuth?.currentUser?.uid }.getOrNull().orEmpty()
            }
            if (uid.isNotBlank() && updated.hasLocalAccount) {
                CloudPendingSyncCache.saveCloudSmsConfig(
                    context = getApplication(),
                    uid = uid,
                    baridiMobSmsSyncEnabled = updated.baridiMobSmsSyncEnabled,
                    smsSyncBaselineTimestampMillis = updated.smsSyncBaselineTimestampMillis,
                    language = updated.language,
                    processedSmsKeysJson = updated.processedSmsKeysJson
                )
                val deltaFields = CloudPendingSyncCache.computeChangedSettingFields(prev, updated)
                val deletedKeyDelta = CloudPendingSyncCache.computeDeletedVaultKeyIds(prev.vaultKeysJson, updated.vaultKeysJson)
                val deletedCcpDelta = CloudPendingSyncCache.computeDeletedCcpIds(prev.ccpAccountsJson, updated.ccpAccountsJson)
                val presentKeyIds = if (prev.vaultKeysJson != updated.vaultKeysJson) {
                    HubVaultCodec.parseVaultKeys(updated.vaultKeysJson).mapNotNull { it.id.takeIf(String::isNotBlank) }.toSet()
                } else emptySet()
                val presentCcpIds = if (prev.ccpAccountsJson != updated.ccpAccountsJson) {
                    HubVaultCodec.parseCcpAccounts(updated.ccpAccountsJson).mapNotNull { it.id.takeIf(String::isNotBlank) }.toSet()
                } else emptySet()

                val (allAccumulatedDirty, allDeletedKeyIds, allDeletedCcpIds) = synchronized(pendingDirtyFieldsLock) {
                    localCloudMutationVersion.incrementAndGet()
                    if (deltaFields.isNotEmpty()) {
                        pendingDirtySettingFields.addAll(deltaFields)
                    }
                    if (presentKeyIds.isNotEmpty()) {
                        pendingDeletedVaultKeyIds.removeAll(presentKeyIds)
                    }
                    if (deletedKeyDelta.isNotEmpty()) {
                        pendingDeletedVaultKeyIds.addAll(deletedKeyDelta)
                    }
                    if (presentCcpIds.isNotEmpty()) {
                        pendingDeletedCcpIds.removeAll(presentCcpIds)
                    }
                    if (deletedCcpDelta.isNotEmpty()) {
                        pendingDeletedCcpIds.addAll(deletedCcpDelta)
                    }
                    Triple(
                        pendingDirtySettingFields.toSet(),
                        pendingDeletedVaultKeyIds.toSet(),
                        pendingDeletedCcpIds.toSet()
                    )
                }
                val fp = computeCloudSyncedSettingsFingerprint(updated)
                val appFp = computeCloudSyncedAppearanceFingerprint(updated)
                val appearanceDirty = lastSyncedAppearanceHash == 0L || appFp != lastSyncedAppearanceHash
                if (appearanceDirty) {
                    hasLocalCloudAppearanceEdits = true
                }
                if (lastSyncedSettingsHash == 0L || fp != lastSyncedSettingsHash || deltaFields.isNotEmpty() || deletedKeyDelta.isNotEmpty() || deletedCcpDelta.isNotEmpty()) {
                    hasLocalCloudSettingEdits = true
                    val nowMs = System.currentTimeMillis()
                    val isPureSliderScrub = !commitSync &&
                        deltaFields.isNotEmpty() &&
                        deltaFields.all { it != "liquidGlassLabEnabled" && it.startsWith("liquidGlass") }
                    if (commitSync || !isPureSliderScrub || nowMs - lastPendingCacheSaveAtMillis >= 250L) {
                        lastPendingCacheSaveAtMillis = nowMs
                        CloudPendingSyncCache.savePending(
                            context = getApplication(),
                            uid = uid,
                            settings = updated,
                            markAppearanceDirty = appearanceDirty || hasLocalCloudAppearanceEdits,
                            commitSync = commitSync || !isPureSliderScrub,
                            dirtyFields = allAccumulatedDirty,
                            deletedVaultKeyIds = allDeletedKeyIds,
                            deletedCcpIds = allDeletedCcpIds
                        )
                    }
                    if (!isPureSliderScrub) {
                        if (!_isInitialCloudLaunchSyncPending.value && !_isRestoringCloudSession.value) {
                            triggerRealtimeCloudSync()
                        } else {
                            cloudSyncTriggerFlow.tryEmit(Unit)
                        }
                    }
                }
            }
        }
    }
}

internal fun VaultixViewModel.startStartupBootstrap() {
    val initialRealm = initialStartupRealm
    viewModelScope.launch {
        yield()
        val appCtx = getApplication<Application>()
        withContext(Dispatchers.IO) {
            runCatching { SessionMetaStore.purgeLegacySharedStorageOnce(appCtx) }
            if (initialRealm == StorageRealm.GUEST) {
                runCatching { prefsManager.warmDecryptedSecrets() }
            }
        }
        val auth = withContext(Dispatchers.IO) {
            runCatching { firebaseAuth }.getOrNull()
        }
        if (initialRealm == StorageRealm.CLOUD_MEMORY) {
            val user = auth?.currentUser
            if (user != null) {
                _activeCloudUid.value = user.uid
                _hiddenCcpIds.value = VaultDisplayStateStore.getHiddenCcpIds(appCtx, "cloud_${user.uid}")
                updateGoogleAuthFromFirebaseUser(user)
                val (cachedEnvelope, pendingAppearanceDirty) = withContext(Dispatchers.IO) {
                    CloudPendingSyncCache.loadPendingWithDirtyFields(appCtx, user.uid) to
                        CloudPendingSyncCache.hasPendingAppearanceDirty(appCtx, user.uid)
                }
                val cachedPending = cachedEnvelope?.settings
                if (cachedEnvelope != null && (cachedEnvelope.dirtyFields.isNotEmpty() || cachedEnvelope.deletedVaultKeyIds.isNotEmpty() || cachedEnvelope.deletedCcpIds.isNotEmpty())) {
                    synchronized(pendingDirtyFieldsLock) {
                        pendingDirtySettingFields.addAll(cachedEnvelope.dirtyFields)
                        pendingDeletedVaultKeyIds.addAll(cachedEnvelope.deletedVaultKeyIds)
                        pendingDeletedCcpIds.addAll(cachedEnvelope.deletedCcpIds)
                    }
                }
                if (cachedPending != null) {
                    isApplyingCloudPull = true
                    try {
                        prefsManager.switchToCloudMemoryMode(cachedPending.copy(hasLocalAccount = true))
                        hasLocalCloudSettingEdits = true
                        if (pendingAppearanceDirty) {
                            hasLocalCloudAppearanceEdits = true
                        }
                    } finally {
                        isApplyingCloudPull = false
                    }
                }
                try {
                    val completed = withTimeoutOrNull(8_000L) {
                        restoreCloudSessionOnLaunch(user)
                        true
                    }
                    if (completed == null) {
                        needsInitialCloudPullBeforePushForUid = user.uid
                        if (!_hasCloudSessionSnapshotSynced.value) {
                            val isAr = settings.value.language == "ar"
                            _cloudSyncState.value = CloudSyncUiState.Error(
                                if (isAr) "انتهت مهلة الاتصال بالسحابة" else "Cloud connection timed out"
                            )
                        }
                        if (!_isHomeRetrySyncing.value) {
                            startCloudProfileListener(user.uid)
                        }
                    }
                } finally {
                    val currentCfg = settings.value
                    if (currentCfg.stealthOnLaunch && !currentCfg.stealthMode) {
                        prefsManager.updateSettings { it.copy(stealthMode = true) }
                    }
                    val resolvedBio = settings.value.biometricEnabled
                    SessionMetaStore.setCloudBiometricGate(appCtx, user.uid, resolvedBio)
                    _isInitialCloudLaunchSyncPending.value = false
                    _isAwaitingUnknownCloudLockGate.value = false
                    if (!userInteractedWithLockThisLaunch) {
                        _isAppLocked.value = resolvedBio
                    }
                    updateGoogleAuthFromFirebaseUser(user)
                }
                viewModelScope.launch(Dispatchers.IO) {
                    runActiveRealmMaintenanceAndSmsScan()
                }
            } else {
                clearCloudSessionInMemoryStorage(appCtx)
                SessionMetaStore.clearCloudBiometricGate(appCtx, initialStartupCloudUid)
                SessionMetaStore.clearCloudAppearanceMirror(appCtx, initialStartupCloudUid)
                VaultDisplayStateStore.clearCloudRealm(appCtx, initialStartupCloudUid)
                SessionMetaStore.setSessionRealm(appCtx, SessionMetaStore.REALM_NONE)
                _activeCloudUid.value = ""
                _storageRealm.value = StorageRealm.SIGNED_OUT
                _hasCloudSessionSnapshotSynced.value = false
                prefsManager.switchToSignedOutMode(resetAuthUiPreferences = true)
                _isAppLocked.value = false
                _isAwaitingUnknownCloudLockGate.value = false
                _isInitialCloudLaunchSyncPending.value = false
            }
        } else {
            val currentCfg = settings.value
            if (initialRealm == StorageRealm.GUEST && currentCfg.stealthOnLaunch && !currentCfg.stealthMode) {
                prefsManager.updateSettings { it.copy(stealthMode = true) }
            }
            _isAwaitingUnknownCloudLockGate.value = false
            _isInitialCloudLaunchSyncPending.value = false
        }

        registerConnectivityCallback(appCtx)

        if (auth != null) {
            runCatching {
                updateGoogleAuthFromFirebaseUser(auth.currentUser)
                auth.addAuthStateListener(firebaseAuthStateListener)
            }
        }
    }
}

private fun VaultixViewModel.registerConnectivityCallback(appCtx: Context) {
    runCatching {
        val cm = appCtx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm != null && networkCallbackRef == null) {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    val wasOnline = _isOnline.value
                    val nowOnline = checkNetworkConnected(getApplication())
                    _isOnline.value = nowOnline
                    handleNetworkConnectivityChange(
                        wasOnline = wasOnline,
                        nowOnline = nowOnline,
                        allowRetryWhenAlreadyOnline = true
                    )
                }

                override fun onLost(network: Network) {
                    _isOnline.value = checkNetworkConnected(getApplication())
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) {
                    val wasOnline = _isOnline.value
                    val nowOnline = checkNetworkConnected(getApplication())
                    _isOnline.value = nowOnline
                    handleNetworkConnectivityChange(
                        wasOnline = wasOnline,
                        nowOnline = nowOnline,
                        allowRetryWhenAlreadyOnline = false
                    )
                }
            }
            cm.registerDefaultNetworkCallback(callback)
            connectivityManagerRef = cm
            networkCallbackRef = callback
            _isOnline.value = checkNetworkConnected(getApplication())
        }
    }
}

internal fun VaultixViewModel.startBackgroundMaintenanceAndMarketsLoops() {
    // Check Smart Salary Scheduler, Debt Auto-Payments, clean obsolete update APKs, and scan ALG Poste SMS
    // off the Main Thread after a brief yield so Frame 1 completes within the SurfaceSyncGroup budget.
    viewModelScope.launch(Dispatchers.IO) {
        delay(350L)
        try {
            DebtReminderScheduler.createNotificationChannel(getApplication())
        } catch (_: Exception) {
        }
        try {
            AppUpdateManager.cleanupObsoleteUpdates(getApplication())
        } catch (_: Exception) {
        }
        if (_storageRealm.value == StorageRealm.GUEST) {
            try {
                cleanExistingMockDataIfPresent()
                runActiveRealmMaintenanceAndSmsScan()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
        try {
            val appCtx = getApplication<Application>()
            val driveCfg = GoogleDriveBackupPrefs.readConfig(appCtx)
            GoogleDriveBackupScheduler.syncSchedule(appCtx, driveCfg)
            GoogleDriveBackupManager.authorizeDrive(appCtx)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
        delay(900L)
        // Silent background check for newer release on GitHub (skipped in Power Saving Mode)
        if (!settings.value.powerSavingModeEnabled) {
            checkForUpdates(manual = false)
        }
    }

    // Hourly market price synchronization loop for Binance Crypto Card
    viewModelScope.launch(Dispatchers.IO) {
        delay(800L)
        while (isActive) {
            val cfg = settings.value
            if (_storageRealm.value != StorageRealm.SIGNED_OUT && !cfg.powerSavingModeEnabled) {
                val hasGoldHoldings = GoldAssetCodec.parseHoldings(cfg.goldAssetHoldingsJson).isNotEmpty()
                val usesBinance = cfg.visaCardProvider.equals("BINANCE", ignoreCase = true) ||
                    (cfg.thirdCardEnabled && cfg.thirdCardProvider.equals("BINANCE", ignoreCase = true)) ||
                    BinanceCryptoCodec.parseHoldings(cfg.binanceHoldingsJson).isNotEmpty() ||
                    hasGoldHoldings ||
                    cfg.includeAssetsInSavingsTotal
                if (usesBinance) {
                    refreshCryptoMarketPrices(force = false, showFeedback = false)
                }
                if (hasGoldHoldings || cfg.includeAssetsInSavingsTotal) {
                    refreshSquareMarketData(force = false, showFeedback = false)
                }
            }
            delay(CRYPTO_PRICE_REFRESH_INTERVAL_MILLIS)
        }
    }

    // Observe live incoming ALG Poste SMS notifications while a Cloud session is active in memory
    viewModelScope.launch(Dispatchers.IO) {
        AlgPosteSmsLiveEvents.incomingCloudSmsUid.collect { targetUid ->
            val currentUid = _activeCloudUid.value.ifBlank {
                runCatching { firebaseAuth?.currentUser?.uid }.getOrNull().orEmpty()
            }
            if (_storageRealm.value == StorageRealm.CLOUD_MEMORY &&
                targetUid.isNotBlank() &&
                targetUid == currentUid
            ) {
                drainQueuedCloudSms(targetUid)
            }
        }
    }
}
