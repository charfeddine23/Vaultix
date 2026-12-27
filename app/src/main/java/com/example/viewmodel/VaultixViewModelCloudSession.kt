package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.util.Base64
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.data.SessionMetaStore
import com.example.data.UserSettings
import com.example.data.VaultDisplayStateStore
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import com.example.notification.DebtReminderScheduler
import com.example.cloud.CloudPendingSyncCache
import com.example.cloud.CloudSyncUiState
import com.example.telemetry.DeveloperConsoleUiState
import com.example.cloud.GoogleAuthUiState
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.tasks.await
import java.io.File
import java.io.FileOutputStream


internal suspend fun VaultixViewModel.clearCloudSessionInMemoryStorage(appCtx: Context = getApplication<Application>()) {
    withContext(Dispatchers.IO) {
        runCatching {
            cloudSessionDatabase.withTransaction {
                cloudSessionDatabase.appDao().clearAllTransactions()
                cloudSessionDatabase.appDao().clearAllDebts()
                cloudSessionDatabase.appDao().clearAllArchivedAlgPosteSms()
            }
        }
        runCatching {
            appCtx.filesDir.listFiles()?.forEach { file ->
                if (file.name.startsWith("session_avatar_") && file.name.endsWith(".jpg")) {
                    file.delete()
                }
            }
        }
    }
    hasLocalCloudSettingEdits = false
    hasLocalCloudAppearanceEdits = false
    hasPendingRoomSyncWork = false
    secretsDecryptionBlockedUid = null
    synchronized(pendingDirtyFieldsLock) {
        pendingDirtySettingFields.clear()
        pendingDeletedVaultKeyIds.clear()
        pendingDeletedCcpIds.clear()
        localCloudMutationVersion.incrementAndGet()
    }
    synchronized(avatarCacheLock) {
        cachedAvatarPath = ""
        cachedAvatarLastModifiedMs = -1L
        cachedAvatarFileSize = -1L
        cachedAvatarBase64 = ""
    }
    cloudRepository?.clearCachedDocPaths()
    initialCloudHandshakeDoneForUid = null
    needsInitialCloudPullBeforePushForUid = null
    lastSyncedSettingsHash = 0L
    lastSyncedAppearanceHash = 0L
    lastSyncedTxHash = 0
    lastSyncedDebtHash = 0
    lastSyncedArchivedSmsHash = 0
    lastSyncedAvatarBase64 = ""
}

internal fun VaultixViewModel.encodeAvatarFileToBase64(avatarPath: String): String {
    if (avatarPath.isBlank()) {
        synchronized(avatarCacheLock) {
            cachedAvatarPath = ""
            cachedAvatarLastModifiedMs = -1L
            cachedAvatarFileSize = -1L
            cachedAvatarBase64 = ""
        }
        return ""
    }
    return runCatching {
        val file = File(avatarPath)
        if (!file.exists() || !file.isFile) {
            synchronized(avatarCacheLock) {
                cachedAvatarPath = avatarPath
                cachedAvatarLastModifiedMs = -1L
                cachedAvatarFileSize = 0L
                cachedAvatarBase64 = ""
            }
            return ""
        }
        val lastMod = file.lastModified()
        val fileLen = file.length()
        synchronized(avatarCacheLock) {
            if (cachedAvatarPath == avatarPath &&
                cachedAvatarLastModifiedMs == lastMod &&
                cachedAvatarFileSize == fileLen
            ) {
                return cachedAvatarBase64
            }
        }
        val rawBytes = file.readBytes()
        if (rawBytes.isEmpty()) return ""
        val finalBytes = if (rawBytes.size <= 220_000) {
            rawBytes
        } else {
            val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return ""
            val out = java.io.ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 70, out)
            bmp.recycle()
            out.toByteArray()
        }
        val encoded = if (finalBytes.size > 230_000) "" else Base64.encodeToString(finalBytes, Base64.NO_WRAP)
        synchronized(avatarCacheLock) {
            cachedAvatarPath = avatarPath
            cachedAvatarLastModifiedMs = lastMod
            cachedAvatarFileSize = fileLen
            cachedAvatarBase64 = encoded
        }
        encoded
    }.getOrDefault("")
}

internal fun VaultixViewModel.restoreAvatarFromBase64(context: Context, uid: String, avatarBase64: String): String {
    val normalized = com.example.cloud.VaultixCloudRepository.normalizeAvatarBase64(avatarBase64)
    if (normalized.isBlank() || uid.isBlank()) return ""
    return runCatching {
        val decoded = Base64.decode(normalized, Base64.DEFAULT)
        if (decoded.isEmpty()) return ""
        val targetFile = File(context.applicationContext.filesDir, "session_avatar_${uid}.jpg")
        FileOutputStream(targetFile).use { it.write(decoded) }
        targetFile.absolutePath
    }.getOrDefault("")
}

internal fun VaultixViewModel.resetSessionUiEphemeralState() {
    _expandedKeyIds.value = emptySet()
    _revealedKeyIds.value = emptySet()
    _expandedCcpIds.value = emptySet()
    _hiddenCcpIds.value = emptySet()
}

internal suspend fun VaultixViewModel.prepareCleanCloudSessionForUser(user: FirebaseUser) {
    val appCtx = getApplication<Application>()
    cloudSessionMutex.withLock {
        stopCloudProfileListener()
        resetSessionUiEphemeralState()
        clearCloudSessionInMemoryStorage(appCtx)
        val uiLang = SessionMetaStore.readAuthUiLanguage(appCtx)
        val uiTheme = SessionMetaStore.readAuthUiThemeMode(appCtx)
        val cleanCloudSettings = UserSettings(
            hasLocalAccount = true,
            salaryAutoCredit = false,
            language = uiLang,
            themeMode = uiTheme
        )
        SessionMetaStore.setSessionRealm(appCtx, SessionMetaStore.REALM_CLOUD, user.uid)
        SessionMetaStore.resetAuthUiPreferences(appCtx)
        _activeCloudUid.value = user.uid
        _storageRealm.value = StorageRealm.CLOUD_MEMORY
        _hasCloudSessionSnapshotSynced.value = false
        _hiddenCcpIds.value = VaultDisplayStateStore.getHiddenCcpIds(appCtx, "cloud_${user.uid}")
        prefsManager.switchToCloudMemoryMode(cleanCloudSettings)
        _cloudSyncState.value = CloudSyncUiState.Idle
        _lastCloudSyncMillis.value = 0L
        SessionMetaStore.setLastCloudSyncMillis(appCtx, 0L)
    }
}

fun VaultixViewModel.activateLocalAccount(username: String = "") {
    val cleanUsername = username.trim()
    val appCtx = getApplication<Application>()

    stopCloudProfileListener()
    resetSessionUiEphemeralState()
    _hasCloudSessionSnapshotSynced.value = false
    _isHomeRetrySyncing.value = false
    _cloudSyncState.value = CloudSyncUiState.Idle
    if (runCatching { firebaseAuth?.currentUser != null }.getOrDefault(false)) {
        runCatching { firebaseAuth?.signOut() }
    }
    _googleAuthState.value = GoogleAuthUiState.SignedOut

    viewModelScope.launch {
        withTimeoutOrNull(4_000L) { activeCloudTransitionJob?.join() }
        cloudSessionMutex.withLock {
            clearCloudSessionInMemoryStorage(appCtx)
        }
    }

    SessionMetaStore.setSessionRealm(appCtx, SessionMetaStore.REALM_GUEST)
    _activeCloudUid.value = ""
    _storageRealm.value = StorageRealm.GUEST
    _hiddenCcpIds.value = VaultDisplayStateStore.getHiddenCcpIds(appCtx, "guest_local")
    prefsManager.switchToGuestMode(activateAccount = null)

    val wasAlreadyActive = settings.value.hasLocalAccount
    if (!wasAlreadyActive) {
        triggerAuthSuccessTransition(
            kind = AuthTransitionKind.SIGN_UP,
            displayName = cleanUsername
        )
    }
    val savedName = cleanUsername.ifEmpty { settings.value.localUsername }
    if (savedName.isNotBlank()) {
        persistSavedQuickAccount(
            displayName = savedName,
            email = "",
            isCloudLinked = false,
            uid = ""
        )
    }
    prefsManager.updateSettings(commitSync = true) {
        val isDefaultClassic = it.classicCardHolderName.isBlank() ||
            it.classicCardHolderName.equals("CARDHOLDER", ignoreCase = true) ||
            it.classicCardHolderName.equals("CHARFEDDINE KA", ignoreCase = true)
        val isDefaultVisa = it.visaCardHolderName.isBlank() ||
            it.visaCardHolderName.equals("CARDHOLDER", ignoreCase = true) ||
            it.visaCardHolderName.equals("CHARFEDDINE KA", ignoreCase = true)
        val isDefaultThird = it.thirdCardHolderName.isBlank() ||
            it.thirdCardHolderName.equals("CARDHOLDER", ignoreCase = true) ||
            it.thirdCardHolderName.equals("CHARFEDDINE KA", ignoreCase = true)
        it.copy(
            hasLocalAccount = true,
            localUsername = cleanUsername.ifEmpty { it.localUsername },
            classicCardHolderName = if (cleanUsername.isNotEmpty() && isDefaultClassic) cleanUsername.uppercase() else it.classicCardHolderName,
            visaCardHolderName = if (cleanUsername.isNotEmpty() && isDefaultVisa) cleanUsername.uppercase() else it.visaCardHolderName,
            thirdCardHolderName = if (cleanUsername.isNotEmpty() && isDefaultThird) cleanUsername.uppercase() else it.thirdCardHolderName
        )
    }

    viewModelScope.launch(Dispatchers.IO) {
        cleanExistingMockDataIfPresent()
        runActiveRealmMaintenanceAndSmsScan()
    }
}

fun VaultixViewModel.signOutToAuthScreen(onComplete: (() -> Unit)? = null) {
    if (_isSigningOutWithCloudSync.value) return
    clearAuthTransition()
    val appCtx = getApplication<Application>()
    val isAr = settings.value.language == "ar"
    val wasCloudRealm = _storageRealm.value == StorageRealm.CLOUD_MEMORY
    val activeUser = runCatching { firebaseAuth?.currentUser }.getOrNull()
    val repo = cloudRepository

    if (wasCloudRealm && activeUser != null && repo != null) {
        _isSigningOutWithCloudSync.value = true
        _cloudSyncState.value = CloudSyncUiState.Syncing
        val priorTransitionJob = activeCloudTransitionJob

        activeCloudTransitionJob = viewModelScope.launch {
            var signOutSucceeded = false
            withContext(NonCancellable + Dispatchers.IO) {
                withTimeoutOrNull(4_000L) { priorTransitionJob?.join() }
                cloudSyncPushMutex.withLock {
                    val liveUser = runCatching { firebaseAuth?.currentUser }.getOrNull()
                    if (liveUser == null || liveUser.uid != activeUser.uid) {
                        val msg = if (isAr) "تعذّر التحقق من جلسة الحساب السحابي" else "Unable to verify Cloud session"
                        _cloudSyncState.value = CloudSyncUiState.Error(msg)
                        _toastEvent.emit(
                            if (isAr) "تعذّرت المزامنة الإجبارية مع السحابة قبل تسجيل الخروج: $msg"
                            else "Mandatory Cloud sync failed before sign out: $msg"
                        )
                        return@withLock
                    }

                    val pendingEnvelope = CloudPendingSyncCache.loadPendingWithDirtyFields(appCtx, activeUser.uid)
                    val pendingCached = pendingEnvelope?.settings
                    val (dirtyFields, deletedKeyIds, deletedCcpIds) = synchronized(pendingDirtyFieldsLock) {
                        Triple(
                            pendingDirtySettingFields + pendingEnvelope?.dirtyFields.orEmpty(),
                            pendingDeletedVaultKeyIds + pendingEnvelope?.deletedVaultKeyIds.orEmpty(),
                            pendingDeletedCcpIds + pendingEnvelope?.deletedCcpIds.orEmpty()
                        )
                    }
                    val preferApp = hasLocalCloudAppearanceEdits ||
                        CloudPendingSyncCache.hasPendingAppearanceDirty(appCtx, activeUser.uid)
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
                    val dirtyFingerprint = computeCloudSyncedSettingsFingerprint(dirtySettingsBeforePull)
                    val hadOfflineEdits = hasLocalCloudSettingEdits || pendingCached != null ||
                        (lastSyncedSettingsHash != 0L && dirtyFingerprint != lastSyncedSettingsHash)

                    // If initial launch pull hadn't completed yet, pull first and merge cleanly so empty RAM never overwrites Cloud
                    if (needsInitialCloudPullBeforePushForUid == activeUser.uid ||
                        initialCloudHandshakeDoneForUid != activeUser.uid
                    ) {
                        val prePushPull = withTimeoutOrNull(10_000L) {
                            repo.pullVaultFromCloud()
                        }
                        if (prePushPull == null || prePushPull.isFailure) {
                            val err = prePushPull?.exceptionOrNull()
                            val msg = if (err != null) {
                                friendlyCloudErrorMessage(err, isAr)
                            } else {
                                if (isAr) "انتهت مهلة الاتصال بالسحابة" else "Cloud connection timed out"
                            }
                            _cloudSyncState.value = CloudSyncUiState.Error(msg)
                            _toastEvent.emit(
                                if (isAr) "تعذّرت المزامنة الإجبارية مع السحابة قبل تسجيل الخروج: $msg"
                                else "Mandatory Cloud sync failed before sign out: $msg"
                            )
                            return@withLock
                        }
                        val pulled = prePushPull.getOrNull()
                        if (pulled != null && pulled.hasExistingCloudData()) {
                            applyPulledVaultWithOptionalMerge(
                                uid = activeUser.uid,
                                pulled = pulled,
                                preserveLocalOfflineEdits = hadOfflineEdits,
                                pendingLocalSnapshot = dirtySettingsBeforePull,
                                preferLocalAppearance = preferApp,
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
                                        preferLocalAppearance = preferApp,
                                        dirtyFields = dirtyFields,
                                        deletedVaultKeyIds = deletedKeyIds,
                                        deletedCcpIds = deletedCcpIds
                                    )
                                }
                            } finally {
                                isApplyingCloudPull = false
                            }
                        }
                        initialCloudHandshakeDoneForUid = activeUser.uid
                        needsInitialCloudPullBeforePushForUid = null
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
                    }

                    val freshSettings = settings.value
                    val txList = runCatching {
                        cloudSessionDatabase.appDao().getAllTransactionsList()
                    }.getOrDefault(emptyList())
                    val debtList = runCatching {
                        cloudSessionDatabase.appDao().getAllDebtsList()
                    }.getOrDefault(emptyList())
                    val smsList = runCatching {
                        cloudSessionDatabase.appDao().getAllArchivedAlgPosteSmsList()
                    }.getOrDefault(emptyList())
                    val avatarB64 = encodeAvatarFileToBase64(freshSettings.profileAvatarPath)

                    val pushOutcome = withTimeoutOrNull(15_000L) {
                        repo.pushVaultToCloud(
                            user = liveUser,
                            settings = freshSettings,
                            transactions = txList,
                            debts = debtList,
                            archivedSms = smsList,
                            avatarBase64 = avatarB64,
                            syncSettings = true,
                            syncTransactions = true,
                            syncDebts = true,
                            syncSecrets = secretsDecryptionBlockedUid != liveUser.uid,
                            syncArchivedSms = true
                        )
                    }

                    if (pushOutcome != null && pushOutcome.isSuccess) {
                        hasLocalCloudSettingEdits = false
                        hasLocalCloudAppearanceEdits = false
                        synchronized(pendingDirtyFieldsLock) {
                            pendingDirtySettingFields.clear()
                            pendingDeletedVaultKeyIds.clear()
                            pendingDeletedCcpIds.clear()
                        }
                        CloudPendingSyncCache.clear(appCtx, liveUser.uid)
                        lastSyncedSettingsHash = computeCloudSyncedSettingsFingerprint(freshSettings)
                        lastSyncedAppearanceHash = computeCloudSyncedAppearanceFingerprint(freshSettings)
                        lastSyncedTxHash = computeCloudSyncedTransactionsFingerprint(txList)
                        lastSyncedDebtHash = computeCloudSyncedDebtsFingerprint(debtList)
                        lastSyncedArchivedSmsHash = computeCloudSyncedArchivedSmsFingerprint(smsList)
                        lastSyncedAvatarBase64 = avatarB64
                        val syncedAt = System.currentTimeMillis()
                        recordLastCloudSyncMillis(syncedAt)
                        _cloudSyncState.value = CloudSyncUiState.Success(
                            syncedAtMillis = syncedAt,
                            transactionCount = txList.size,
                            debtCount = debtList.size
                        )

                        val resolvedName = listOf(freshSettings.firstName, freshSettings.lastName)
                            .filter { it.isNotBlank() }
                            .joinToString(" ")
                            .ifBlank { freshSettings.localUsername }
                            .ifBlank { liveUser.displayName?.trim().orEmpty() }
                            .ifBlank { liveUser.email?.substringBefore('@').orEmpty() }
                        persistSavedQuickAccount(
                            displayName = resolvedName,
                            email = liveUser.email.orEmpty(),
                            isCloudLinked = true,
                            uid = liveUser.uid
                        )

                        stopCloudProfileListener()
                        resetSessionUiEphemeralState()
                        cloudSessionMutex.withLock {
                            clearCloudSessionInMemoryStorage(appCtx)
                        }
                        userInteractedWithLockThisLaunch = true
                        _isAppLocked.value = false
                        _isAwaitingUnknownCloudLockGate.value = false
                        _isRestoringCloudSession.value = false
                        _isInitialCloudLaunchSyncPending.value = false
                        _lastCloudSyncMillis.value = 0L
                        SessionMetaStore.clearCloudBiometricGate(appCtx, liveUser.uid)
                        SessionMetaStore.clearCloudAppearanceMirror(appCtx, liveUser.uid)
                        VaultDisplayStateStore.clearCloudRealm(appCtx, liveUser.uid)
                        DebtReminderScheduler.clearCloudReminderSnapshot(appCtx, liveUser.uid)
                        CloudPendingSyncCache.clearCloudSmsStorage(appCtx, liveUser.uid)
                        SessionMetaStore.setLastCloudSyncMillis(appCtx, 0L)
                        SessionMetaStore.setSessionRealm(appCtx, SessionMetaStore.REALM_NONE)
                        _activeCloudUid.value = ""
                        _storageRealm.value = StorageRealm.SIGNED_OUT
                        _hasCloudSessionSnapshotSynced.value = false
                        _isHomeRetrySyncing.value = false
                        prefsManager.switchToSignedOutMode(resetAuthUiPreferences = true)
                        signOutSucceeded = true
                    } else {
                        val err = pushOutcome?.exceptionOrNull()
                        val msg = if (err != null) {
                            friendlyCloudErrorMessage(err, isAr)
                        } else {
                            if (isAr) "انتهت مهلة الاتصال بالسحابة" else "Cloud sync timed out"
                        }
                        _cloudSyncState.value = CloudSyncUiState.Error(msg)
                        _toastEvent.emit(
                            if (isAr) "تعذّرت المزامنة الإجبارية مع السحابة قبل تسجيل الخروج: $msg"
                            else "Mandatory Cloud sync failed before sign out: $msg"
                        )
                    }
                }
            }
            _isSigningOutWithCloudSync.value = false
            if (signOutSucceeded) {
                onComplete?.invoke()
            }
        }
        return
    }

    val currentSettings = settings.value
    val localDisplayName = listOf(currentSettings.firstName, currentSettings.lastName)
        .filter { it.isNotBlank() }
        .joinToString(" ")
        .ifBlank { currentSettings.localUsername }
    if (localDisplayName.isNotBlank()) {
        persistSavedQuickAccount(
            displayName = localDisplayName,
            email = "",
            isCloudLinked = false,
            uid = ""
        )
    }

    stopCloudProfileListener()
    resetSessionUiEphemeralState()
    _cloudSyncState.value = CloudSyncUiState.Idle
    userInteractedWithLockThisLaunch = true
    _isAppLocked.value = false
    _isAwaitingUnknownCloudLockGate.value = false
    _isRestoringCloudSession.value = false
    _isInitialCloudLaunchSyncPending.value = false
    _lastCloudSyncMillis.value = 0L
    SessionMetaStore.setLastCloudSyncMillis(appCtx, 0L)
    SessionMetaStore.setSessionRealm(appCtx, SessionMetaStore.REALM_NONE)
    _activeCloudUid.value = ""
    _storageRealm.value = StorageRealm.SIGNED_OUT
    _hasCloudSessionSnapshotSynced.value = false
    _isHomeRetrySyncing.value = false
    prefsManager.switchToSignedOutMode(resetAuthUiPreferences = true)

    activeCloudTransitionJob = viewModelScope.launch {
        withContext(NonCancellable + Dispatchers.IO) {
            cloudSessionMutex.withLock {
                clearCloudSessionInMemoryStorage(appCtx)
            }
        }
    }
    onComplete?.invoke()
}

fun VaultixViewModel.updateAccountProfile(
    firstName: String,
    lastName: String,
    username: String,
    pickedPhotoUri: Uri? = null,
    removeCustomPhoto: Boolean = false
) {
    val cleanFirst = firstName.trim().take(80)
    val cleanLast = lastName.trim().take(80)
    val cleanUser = username.trim().take(80)
    val isAr = settings.value.language == "ar"
    val currentRealm = _storageRealm.value
    val activeUser = firebaseAuth?.currentUser

    viewModelScope.launch {
        val appCtx = getApplication<Application>()
        val resolvedAvatarPath = withContext(Dispatchers.IO) {
            val avatarFileName = if (currentRealm == StorageRealm.CLOUD_MEMORY && activeUser != null) {
                "session_avatar_${activeUser.uid}.jpg"
            } else {
                "guest_profile_avatar.jpg"
            }
            val targetFile = File(appCtx.filesDir, avatarFileName)
            when {
                pickedPhotoUri != null -> {
                    saveDownscaledAvatar(appCtx, pickedPhotoUri, targetFile)
                        ?: settings.value.profileAvatarPath
                }
                removeCustomPhoto -> {
                    runCatching { targetFile.delete() }
                    ""
                }
                else -> settings.value.profileAvatarPath
            }
        }

        prefsManager.updateSettings(commitSync = true) { current ->
            current.copy(
                firstName = cleanFirst,
                lastName = cleanLast,
                localUsername = cleanUser.ifBlank { current.localUsername },
                profileAvatarPath = resolvedAvatarPath
            )
        }

        val fullDisplayName = listOf(cleanFirst, cleanLast)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { cleanUser }

        val isCloud = currentRealm == StorageRealm.CLOUD_MEMORY && activeUser != null
        if (fullDisplayName.isNotBlank()) {
            persistSavedQuickAccount(
                displayName = fullDisplayName,
                email = activeUser?.email.orEmpty(),
                isCloudLinked = isCloud,
                uid = if (isCloud) activeUser?.uid.orEmpty() else ""
            )
        }
        var cloudSyncSucceeded = true
        var cloudFailureMsg = ""
        if (currentRealm == StorageRealm.CLOUD_MEMORY && activeUser != null) {
            if (fullDisplayName.isNotBlank()) {
                runCatching {
                    activeUser.updateProfile(
                        UserProfileChangeRequest.Builder()
                            .setDisplayName(fullDisplayName)
                            .build()
                    ).await()
                }
                _googleAuthState.value = GoogleAuthUiState.SignedIn(
                    uid = activeUser.uid,
                    displayName = fullDisplayName,
                    email = activeUser.email.orEmpty(),
                    photoUrl = resolveUserPhotoUrl(activeUser)
                )
            }
            val syncResult = performImmediateCloudSyncStep(
                user = activeUser,
                forceSettingsAndSecrets = true
            )
            syncResult.onFailure { err ->
                cloudSyncSucceeded = false
                cloudFailureMsg = friendlyCloudErrorMessage(err, isAr)
            }
        }

        _toastEvent.emit(
            when {
                !isCloud -> if (isAr) "تم تحديث الملف الشخصي ✓" else "Profile updated ✓"
                cloudSyncSucceeded -> if (isAr) "تم تحديث الملف الشخصي ومزامنته سحابياً ✓" else "Profile updated & synced to Cloud ✓"
                else -> if (isAr) "تم الحفظ في الجلسة • تعذرت المزامنة السحابية: $cloudFailureMsg" else "Saved locally • Cloud sync failed: $cloudFailureMsg"
            }
        )
    }
}

internal fun VaultixViewModel.saveDownscaledAvatar(context: Context, uri: Uri, destFile: File): String? {
    return try {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        var sampleSize = 1
        val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        if (maxDim > 512) {
            while (maxDim / (sampleSize * 2) >= 256) {
                sampleSize *= 2
            }
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val scaled = if (decoded.width > 512 || decoded.height > 512) {
            val ratio = minOf(512f / decoded.width, 512f / decoded.height)
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * ratio).toInt().coerceAtLeast(1),
                (decoded.height * ratio).toInt().coerceAtLeast(1),
                true
            ).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        FileOutputStream(destFile).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
        }
        scaled.recycle()
        destFile.absolutePath
    } catch (_: Exception) {
        null
    }
}

// ==================== Google Sign-In & Cloud Firestore Sync (Cloud-Only Realm) ====================

internal fun VaultixViewModel.resolveUserPhotoUrl(user: FirebaseUser): String? {
    val direct = user.photoUrl?.toString()?.trim()?.takeIf { it.isNotEmpty() }
    if (direct != null) return direct
    val googleProviderPhoto = runCatching {
        user.providerData
            .firstOrNull { it.providerId == com.google.firebase.auth.GoogleAuthProvider.PROVIDER_ID }
            ?.photoUrl
            ?.toString()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    }.getOrNull()
    if (googleProviderPhoto != null) return googleProviderPhoto
    return lastGoogleCredentialPhotoUrlByUid[user.uid]?.takeIf { it.isNotEmpty() }
}

internal fun VaultixViewModel.updateGoogleAuthFromFirebaseUser(user: FirebaseUser?) {
    if (user != null) {
        val resolvedName = user.displayName?.trim()?.takeIf { it.isNotEmpty() }
            ?: user.email?.substringBefore('@')?.takeIf { it.isNotBlank() }
            ?: settings.value.localUsername.ifBlank { "Vaultix User" }
        _googleAuthState.value = GoogleAuthUiState.SignedIn(
            uid = user.uid,
            displayName = resolvedName,
            email = user.email.orEmpty(),
            photoUrl = resolveUserPhotoUrl(user)
        )
        if (lastVerifiedTelemetryUid != user.uid) {
            lastVerifiedTelemetryUid = user.uid
            runTelemetryBootstrapForUser()
        }
        if (_storageRealm.value == StorageRealm.CLOUD_MEMORY &&
            settings.value.hasLocalAccount &&
            !_isRestoringCloudSession.value &&
            !_isInitialCloudLaunchSyncPending.value
        ) {
            startCloudProfileListener(user.uid)
        } else if (_storageRealm.value != StorageRealm.CLOUD_MEMORY) {
            stopCloudProfileListener()
        }
    } else {
        lastVerifiedTelemetryUid = null
        _developerConsoleState.value = DeveloperConsoleUiState()
        stopCloudProfileListener()
        if (_googleAuthState.value is GoogleAuthUiState.SignedIn) {
            _googleAuthState.value = GoogleAuthUiState.SignedOut
        }
        if (_cloudSyncState.value !is CloudSyncUiState.Idle) {
            _cloudSyncState.value = CloudSyncUiState.Idle
        }
    }
}

internal fun VaultixViewModel.startCloudProfileListener(uid: String) {
    if (_storageRealm.value != StorageRealm.CLOUD_MEMORY) return
    startCloudAutoSyncObserver(uid)
}

fun VaultixViewModel.triggerRealtimeCloudSync() {
    if (_storageRealm.value != StorageRealm.CLOUD_MEMORY) return
    val currentUser = firebaseAuth?.currentUser ?: return
    if (currentUser.uid.isBlank() || !settings.value.hasLocalAccount) return
    if (activeAutoSyncUid != currentUser.uid || cloudAutoSyncJob?.isActive != true) {
        startCloudAutoSyncObserver(currentUser.uid)
    }
    cloudSyncTriggerFlow.tryEmit(Unit)
}


