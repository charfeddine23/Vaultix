package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.viewModelScope
import com.example.data.DebtEntity
import com.example.data.DebtType
import com.example.data.SessionMetaStore
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.data.UserSettings
import com.example.data.VaultDisplayStateStore
import com.example.security.VaultCryptoManager
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import com.example.notification.DebtReminderScheduler
import com.example.cloud.CloudPendingSyncCache
import com.example.cloud.CloudSyncUiState
import com.example.cloud.CloudVaultSettings
import com.example.cloud.EmailAuthResult
import com.example.cloud.GoogleAuthHelper
import com.example.cloud.GoogleAuthUiState
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay


fun VaultixViewModel.clearAuthError() {
    if (_googleAuthState.value is GoogleAuthUiState.Error) {
        val currentUser = firebaseAuth?.currentUser
        if (currentUser != null) {
            updateGoogleAuthFromFirebaseUser(currentUser)
        } else {
            _googleAuthState.value = GoogleAuthUiState.SignedOut
        }
    }
}

fun VaultixViewModel.attemptSilentGoogleSignIn(context: Context) {
    viewModelScope.launch {
        val appCtx = getApplication<Application>()
        val auth = withContext(Dispatchers.IO) {
            runCatching { firebaseAuth }.getOrNull()
        }
        val currentUser = auth?.currentUser
        if (currentUser != null) {
            updateGoogleAuthFromFirebaseUser(currentUser)
            val resolvedName = currentUser.displayName?.trim()?.takeIf { it.isNotEmpty() }
                ?: currentUser.email?.substringBefore('@')?.trim().orEmpty()
            persistSavedQuickAccount(
                displayName = resolvedName,
                email = currentUser.email.orEmpty(),
                isCloudLinked = true,
                uid = currentUser.uid
            )
            return@launch
        }
        if (silentGoogleSignInAttempted) return@launch
        silentGoogleSignInAttempted = true
        delay(500L)
        val explicitSignedOut = withContext(Dispatchers.IO) {
            SessionMetaStore.isExplicitGoogleSignedOut(appCtx)
        }
        if (explicitSignedOut || auth == null) return@launch
        GoogleAuthHelper.attemptAutoSignIn(
            context = context,
            scope = viewModelScope,
            onGooglePhotoResolved = { uid, photoUrl ->
                lastGoogleCredentialPhotoUrlByUid[uid] = photoUrl
            },
            onAuthSuccess = { user ->
                viewModelScope.launch {
                    establishAuthenticatedCloudSession(user = user)
                }
            },
            onUnauthenticated = {
                // Stay SignedOut silently until user taps Sign In
            }
        )
    }
}

fun VaultixViewModel.signInWithGoogle(context: Context) {
    if (_googleAuthState.value is GoogleAuthUiState.Loading) return
    val isAr = settings.value.language == "ar"
    suppressNextAutoLockForExternalFlow()
    SessionMetaStore.setExplicitGoogleSignedOut(getApplication<Application>(), false)
    _googleAuthState.value = GoogleAuthUiState.Loading

    GoogleAuthHelper.onGoogleSignInClicked(
        context = context,
        scope = viewModelScope,
        isArabic = isAr,
        onGooglePhotoResolved = { uid, photoUrl ->
            lastGoogleCredentialPhotoUrlByUid[uid] = photoUrl
        },
        onAuthSuccess = { user ->
            val resolvedName = user.displayName?.trim()?.takeIf { it.isNotEmpty() }
                ?: user.email?.substringBefore('@')?.trim().orEmpty()
            if (!settings.value.hasLocalAccount) {
                triggerAuthSuccessTransition(
                    kind = AuthTransitionKind.SIGN_IN,
                    displayName = resolvedName
                )
            }
            viewModelScope.launch {
                establishAuthenticatedCloudSession(user = user)
            }
        },
        onAuthCancelled = {
            val existingUser = firebaseAuth?.currentUser
            if (existingUser != null) {
                updateGoogleAuthFromFirebaseUser(existingUser)
            } else {
                _googleAuthState.value = GoogleAuthUiState.SignedOut
            }
            viewModelScope.launch {
                _toastEvent.emit(
                    if (isAr) "تم إلغاء تسجيل الدخول بحساب Google"
                    else "Google Sign-In cancelled"
                )
            }
        },
        onAuthError = { errorMsg ->
            _googleAuthState.value = GoogleAuthUiState.Error(errorMsg)
            viewModelScope.launch {
                _toastEvent.emit(
                    if (isAr) "فشل تسجيل الدخول عبر Google: $errorMsg"
                    else "Google Sign-In failed: $errorMsg"
                )
            }
        }
    )
}

fun VaultixViewModel.signInWithEmailAccount(
    context: Context,
    email: String,
    password: String
) {
    if (_googleAuthState.value is GoogleAuthUiState.Loading) return
    val isAr = settings.value.language == "ar"
    val cleanEmail = email.trim()
    if (cleanEmail.isEmpty() || !cleanEmail.contains("@") || password.isEmpty()) {
        _googleAuthState.value = GoogleAuthUiState.Error(
            if (isAr) "يرجى إدخال البريد الإلكتروني وكلمة السر"
            else "Please enter your email and password"
        )
        return
    }

    SessionMetaStore.setExplicitGoogleSignedOut(getApplication<Application>(), false)
    _googleAuthState.value = GoogleAuthUiState.Loading

    viewModelScope.launch {
        withTimeoutOrNull(4_000L) { activeCloudTransitionJob?.join() }
        when (val res = GoogleAuthHelper.signInWithEmailPassword(context, cleanEmail, password, isAr)) {
            is EmailAuthResult.Success -> {
                val resolvedName = res.user.displayName?.trim()?.takeIf { it.isNotEmpty() }
                    ?: res.user.email?.substringBefore('@')?.trim().orEmpty()
                triggerAuthSuccessTransition(
                    kind = AuthTransitionKind.SIGN_IN,
                    displayName = resolvedName
                )
                establishAuthenticatedCloudSession(user = res.user)
            }
            is EmailAuthResult.Error -> {
                _googleAuthState.value = GoogleAuthUiState.Error(
                    message = res.message,
                    accountNotFound = res.accountNotFound
                )
            }
        }
    }
}

fun VaultixViewModel.signUpWithEmailAccount(
    context: Context,
    firstName: String,
    lastName: String,
    username: String,
    email: String,
    password: String
) {
    if (_googleAuthState.value is GoogleAuthUiState.Loading) return
    val isAr = settings.value.language == "ar"
    val cleanFirst = firstName.trim()
    val cleanLast = lastName.trim()
    val cleanUser = username.trim()
    val cleanEmail = email.trim()
    if (cleanFirst.isEmpty() || cleanLast.isEmpty() || cleanUser.isEmpty() || cleanEmail.isEmpty()) {
        _googleAuthState.value = GoogleAuthUiState.Error(
            if (isAr) "يرجى ملء جميع الحقول المطلوبة"
            else "Please complete all required fields"
        )
        return
    }
    if (password.length < 6) {
        _googleAuthState.value = GoogleAuthUiState.Error(
            if (isAr) "كلمة السر يجب أن تتكون من 6 أحرف على الأقل"
            else "Password must be at least 6 characters"
        )
        return
    }

    SessionMetaStore.setExplicitGoogleSignedOut(getApplication<Application>(), false)
    _googleAuthState.value = GoogleAuthUiState.Loading

    viewModelScope.launch {
        withTimeoutOrNull(4_000L) { activeCloudTransitionJob?.join() }
        when (
            val res = GoogleAuthHelper.signUpWithEmailPassword(
                context = context,
                firstName = cleanFirst,
                lastName = cleanLast,
                email = cleanEmail,
                password = password,
                isArabic = isAr
            )
        ) {
            is EmailAuthResult.Success -> {
                val fullName = listOf(cleanFirst, cleanLast)
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                    .ifBlank { cleanUser }
                triggerAuthSuccessTransition(
                    kind = AuthTransitionKind.SIGN_UP,
                    displayName = fullName
                )
                establishAuthenticatedCloudSession(
                    user = res.user,
                    firstName = cleanFirst,
                    lastName = cleanLast,
                    username = cleanUser
                )
            }
            is EmailAuthResult.Error -> {
                _googleAuthState.value = GoogleAuthUiState.Error(res.message)
            }
        }
    }
}

fun VaultixViewModel.sendPasswordResetEmail(
    context: Context,
    email: String,
    onResult: (success: Boolean, message: String) -> Unit
) {
    val isAr = settings.value.language == "ar"
    val cleanEmail = email.trim()
    if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
        onResult(
            false,
            if (isAr) "يرجى إدخال بريد إلكتروني صالح" else "Please enter a valid email address"
        )
        return
    }
    viewModelScope.launch {
        val result = GoogleAuthHelper.sendPasswordResetEmail(context, cleanEmail, isAr)
        result.onSuccess {
            val msg = if (isAr) {
                "تم إرسال رابط إعادة تعيين كلمة السر إلى $cleanEmail"
            } else {
                "Password reset link sent to $cleanEmail"
            }
            _toastEvent.emit(msg)
            onResult(true, msg)
        }.onFailure { err ->
            val msg = err.message ?: if (isAr) {
                "تعذر إرسال رابط إعادة التعيين"
            } else {
                "Unable to send password reset email"
            }
            onResult(false, msg)
        }
    }
}

internal fun VaultixViewModel.activateRegisteredCloudProfile(
    user: FirebaseUser,
    firstName: String,
    lastName: String,
    username: String
) {
    val fullName = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ")
    val resolvedHolder = (fullName.ifBlank { username }).uppercase()
    persistSavedQuickAccount(
        displayName = fullName.ifBlank { username },
        email = user.email.orEmpty(),
        isCloudLinked = true,
        uid = user.uid
    )
    prefsManager.updateSettings { current ->
        val isDefaultClassic = current.classicCardHolderName.isBlank() ||
            current.classicCardHolderName.equals("CARDHOLDER", ignoreCase = true)
        val isDefaultVisa = current.visaCardHolderName.isBlank() ||
            current.visaCardHolderName.equals("CARDHOLDER", ignoreCase = true)
        val isDefaultThird = current.thirdCardHolderName.isBlank() ||
            current.thirdCardHolderName.equals("CARDHOLDER", ignoreCase = true)
        current.copy(
            hasLocalAccount = true,
            firstName = firstName,
            lastName = lastName,
            localUsername = username,
            classicCardHolderName = if (resolvedHolder.isNotEmpty() && isDefaultClassic) resolvedHolder else current.classicCardHolderName,
            visaCardHolderName = if (resolvedHolder.isNotEmpty() && isDefaultVisa) resolvedHolder else current.visaCardHolderName,
            thirdCardHolderName = if (resolvedHolder.isNotEmpty() && isDefaultThird) resolvedHolder else current.thirdCardHolderName
        )
    }
}

fun VaultixViewModel.continueWithSignedInGoogleAccount() {
    val currentUserSnapshot = firebaseAuth?.currentUser
    if (currentUserSnapshot != null) {
        val resolvedName = currentUserSnapshot.displayName?.trim()?.takeIf { it.isNotEmpty() }
            ?: currentUserSnapshot.email?.substringBefore('@')?.trim().orEmpty()
        triggerAuthSuccessTransition(
            kind = AuthTransitionKind.SIGN_IN,
            displayName = resolvedName
        )
        viewModelScope.launch {
            _isRestoringCloudSession.value = true
            try {
                withTimeoutOrNull(4_000L) { activeCloudTransitionJob?.join() }
                val activeUser = firebaseAuth?.currentUser
                if (activeUser != null) {
                    establishAuthenticatedCloudSession(user = activeUser)
                } else {
                    clearAuthTransition()
                }
            } finally {
                _isRestoringCloudSession.value = false
            }
        }
        return
    }

    val saved = savedAuthAccount.value ?: return
    if (!saved.isCloudLinked) {
        activateLocalAccount(saved.displayName)
    } else {
        val isAr = settings.value.language == "ar"
        viewModelScope.launch {
            _toastEvent.emit(
                if (isAr) "يرجى تسجيل الدخول مجدداً لاستعادة حسابك السحابي"
                else "Please sign in again to restore your Cloud account"
            )
        }
    }
}

internal suspend fun VaultixViewModel.establishAuthenticatedCloudSession(
    user: FirebaseUser,
    firstName: String? = null,
    lastName: String? = null,
    username: String? = null
) {
    _isRestoringCloudSession.value = true
    try {
        withTimeoutOrNull(4_000L) { activeCloudTransitionJob?.join() }
        val guestMigration: GuestMigrationPayload? = if (_storageRealm.value == StorageRealm.GUEST) {
            withContext(Dispatchers.IO) {
                val gSettings = prefsManager.snapshotGuestSettingsDecrypted()
                val gTx = runCatching { guestDatabase.appDao().getAllTransactionsList() }.getOrDefault(emptyList())
                val gDebts = runCatching { guestDatabase.appDao().getAllDebtsList() }.getOrDefault(emptyList())
                val gSms = runCatching { guestDatabase.appDao().getAllArchivedAlgPosteSmsList() }.getOrDefault(emptyList())
                if (CloudPendingSyncCache.hasMeaningfulVaultData(gSettings, gTx.size, gDebts.size) || gSms.isNotEmpty()) {
                    GuestMigrationPayload(
                        settings = gSettings,
                        transactions = gTx,
                        debts = gDebts,
                        archivedSms = gSms
                    )
                } else {
                    null
                }
            }
        } else {
            null
        }
        prepareCleanCloudSessionForUser(user)
        updateGoogleAuthFromFirebaseUser(user)
        syncAfterCloudSignIn(
            user = user,
            showFeedback = false,
            registrationFirstName = firstName,
            registrationLastName = lastName,
            registrationUsername = username,
            guestMigration = guestMigration
        )
    } finally {
        _isRestoringCloudSession.value = false
        updateGoogleAuthFromFirebaseUser(user)
    }
    withContext(Dispatchers.IO) {
        runActiveRealmMaintenanceAndSmsScan()
    }
}

internal fun VaultixViewModel.activateGoogleConnectedAccount(user: FirebaseUser) {
    val googleFullName = user.displayName?.trim().orEmpty()
    val googleFirst = googleFullName.substringBefore(' ').trim()
    val googleLast = googleFullName.substringAfter(' ', "").trim()
    val googleName = googleFullName.takeIf { it.isNotEmpty() }
        ?: user.email?.substringBefore('@')?.trim().orEmpty()
    persistSavedQuickAccount(
        displayName = googleName,
        email = user.email.orEmpty(),
        isCloudLinked = true,
        uid = user.uid
    )
    prefsManager.updateSettings { current ->
        val resolvedFirst = current.firstName.ifBlank { googleFirst }
        val resolvedLast = current.lastName.ifBlank { googleLast }
        val resolvedName = current.localUsername.ifBlank { googleName }
        val isDefaultClassic = current.classicCardHolderName.isBlank() ||
            current.classicCardHolderName.equals("CARDHOLDER", ignoreCase = true)
        val isDefaultVisa = current.visaCardHolderName.isBlank() ||
            current.visaCardHolderName.equals("CARDHOLDER", ignoreCase = true)
        val isDefaultThird = current.thirdCardHolderName.isBlank() ||
            current.thirdCardHolderName.equals("CARDHOLDER", ignoreCase = true)
        current.copy(
            hasLocalAccount = true,
            firstName = resolvedFirst,
            lastName = resolvedLast,
            localUsername = resolvedName,
            classicCardHolderName = if (resolvedName.isNotEmpty() && isDefaultClassic) resolvedName.uppercase() else current.classicCardHolderName,
            visaCardHolderName = if (resolvedName.isNotEmpty() && isDefaultVisa) resolvedName.uppercase() else current.visaCardHolderName,
            thirdCardHolderName = if (resolvedName.isNotEmpty() && isDefaultThird) resolvedName.uppercase() else current.thirdCardHolderName
        )
    }
}

fun VaultixViewModel.signOutGoogleAccount(
    context: Context,
    clearQuickResume: Boolean = false
) {
    clearAuthTransition()
    val appCtx = getApplication<Application>()
    val isAr = settings.value.language == "ar"
    val wasCloudRealm = _storageRealm.value == StorageRealm.CLOUD_MEMORY
    val activeUser = runCatching { firebaseAuth?.currentUser }.getOrNull()
    val currentSettings = settings.value
    val repo = cloudRepository
    val pendingEnvelopeOnDisk = if (activeUser != null) {
        CloudPendingSyncCache.loadPendingWithDirtyFields(appCtx, activeUser.uid)
    } else null
    val pendingCachedOnDisk = pendingEnvelopeOnDisk?.settings
    val (dirtyFieldsSnapshot, deletedKeysSnapshot, deletedCcpsSnapshot) = synchronized(pendingDirtyFieldsLock) {
        Triple(
            pendingDirtySettingFields + pendingEnvelopeOnDisk?.dirtyFields.orEmpty(),
            pendingDeletedVaultKeyIds + pendingEnvelopeOnDisk?.deletedVaultKeyIds.orEmpty(),
            pendingDeletedCcpIds + pendingEnvelopeOnDisk?.deletedCcpIds.orEmpty()
        )
    }
    val hadPendingAppearanceSnapshot = hasLocalCloudAppearanceEdits || (activeUser != null &&
        CloudPendingSyncCache.hasPendingAppearanceDirty(appCtx, activeUser.uid))
    val effectiveSettings = pendingCachedOnDisk?.let {
        CloudPendingSyncCache.mergeCloudAndLocalSettings(
            cloud = currentSettings,
            localPending = it,
            preferLocalAppearance = hadPendingAppearanceSnapshot,
            dirtyFields = dirtyFieldsSnapshot,
            deletedVaultKeyIds = deletedKeysSnapshot,
            deletedCcpIds = deletedCcpsSnapshot
        )
    } ?: currentSettings
    val hadLocalEditsSnapshot = hasLocalCloudSettingEdits || pendingCachedOnDisk != null
    val handshakeWasDone = activeUser != null &&
        initialCloudHandshakeDoneForUid == activeUser.uid &&
        needsInitialCloudPullBeforePushForUid != activeUser.uid
    val canAttemptCloudFlush = wasCloudRealm && activeUser != null && repo != null
    val prevSettingsHash = lastSyncedSettingsHash
    val prevTxHash = lastSyncedTxHash
    val prevDebtHash = lastSyncedDebtHash
    val prevArchivedHash = lastSyncedArchivedSmsHash
    val prevAvatarB64 = lastSyncedAvatarBase64

    if (clearQuickResume || wasCloudRealm) {
        clearSavedQuickAccount()
    }

    // Immediately stop all listeners & wipe active session UI state before any network call
    stopCloudProfileListener()
    resetSessionUiEphemeralState()
    _cloudSyncState.value = CloudSyncUiState.Idle
    userInteractedWithLockThisLaunch = true
    _isAppLocked.value = false
    _isAwaitingUnknownCloudLockGate.value = false
    _isRestoringCloudSession.value = false
    _isInitialCloudLaunchSyncPending.value = false
    _lastCloudSyncMillis.value = 0L
    hasLocalCloudSettingEdits = false
    hasLocalCloudAppearanceEdits = false
    synchronized(pendingDirtyFieldsLock) {
        pendingDirtySettingFields.clear()
        pendingDeletedVaultKeyIds.clear()
        pendingDeletedCcpIds.clear()
    }
    if (activeUser != null) {
        SessionMetaStore.clearCloudBiometricGate(appCtx, activeUser.uid)
        SessionMetaStore.clearCloudAppearanceMirror(appCtx, activeUser.uid)
        VaultDisplayStateStore.clearCloudRealm(appCtx, activeUser.uid)
        DebtReminderScheduler.clearCloudReminderSnapshot(appCtx, activeUser.uid)
        CloudPendingSyncCache.clearCloudSmsStorage(appCtx, activeUser.uid)
    }
    SessionMetaStore.setLastCloudSyncMillis(appCtx, 0L)
    SessionMetaStore.setSessionRealm(appCtx, SessionMetaStore.REALM_NONE)
    _activeCloudUid.value = ""
    _storageRealm.value = StorageRealm.SIGNED_OUT
    _hasCloudSessionSnapshotSynced.value = false
    _isHomeRetrySyncing.value = false
    prefsManager.switchToSignedOutMode(resetAuthUiPreferences = true)

    if (activeUser == null) {
        _googleAuthState.value = GoogleAuthUiState.SignedOut
        activeCloudTransitionJob = viewModelScope.launch {
            withContext(NonCancellable + Dispatchers.IO) {
                cloudSessionMutex.withLock {
                    clearCloudSessionInMemoryStorage(appCtx)
                }
            }
        }
        if (clearQuickResume) {
            viewModelScope.launch {
                _toastEvent.emit(
                    if (isAr) "تمت إزالة الحساب من شاشة الدخول"
                    else "Account removed from quick login"
                )
            }
        }
        return
    }

    SessionMetaStore.setExplicitGoogleSignedOut(appCtx, true)
    activeCloudTransitionJob = viewModelScope.launch {
        withContext(NonCancellable + Dispatchers.IO) {
            val txList = if (canAttemptCloudFlush) {
                runCatching { cloudSessionDatabase.appDao().getAllTransactionsList() }.getOrDefault(emptyList())
            } else emptyList()
            val debtList = if (canAttemptCloudFlush) {
                runCatching { cloudSessionDatabase.appDao().getAllDebtsList() }.getOrDefault(emptyList())
            } else emptyList()
            val smsList = if (canAttemptCloudFlush) {
                runCatching { cloudSessionDatabase.appDao().getAllArchivedAlgPosteSmsList() }.getOrDefault(emptyList())
            } else emptyList()
            val avatarB64 = if (canAttemptCloudFlush) {
                encodeAvatarFileToBase64(effectiveSettings.profileAvatarPath)
            } else ""

            val sChanged = computeCloudSyncedSettingsFingerprint(effectiveSettings) != prevSettingsHash
            val aChanged = avatarB64 != prevAvatarB64
            val tChanged = computeCloudSyncedTransactionsFingerprint(txList) != prevTxHash
            val dChanged = computeCloudSyncedDebtsFingerprint(debtList) != prevDebtHash
            val sSmsChanged = computeCloudSyncedArchivedSmsFingerprint(smsList) != prevArchivedHash
            val needsPush = hadLocalEditsSnapshot || sChanged || aChanged || tChanged || dChanged || sSmsChanged

            if (needsPush && activeUser.uid.isNotBlank()) {
                CloudPendingSyncCache.savePending(
                    context = appCtx,
                    uid = activeUser.uid,
                    settings = effectiveSettings,
                    commitSync = true,
                    dirtyFields = dirtyFieldsSnapshot,
                    deletedVaultKeyIds = deletedKeysSnapshot,
                    deletedCcpIds = deletedCcpsSnapshot
                )
            }

            // Clear active Room/avatar files from RAM realm after snapshotting them cleanly above
            cloudSessionMutex.withLock {
                clearCloudSessionInMemoryStorage(appCtx)
            }

            var pushSucceededOrNotNeeded = !needsPush
            if (wasCloudRealm && repo != null && needsPush) {
                cloudSyncPushMutex.withLock {
                    val stillSameUser = runCatching {
                        firebaseAuth?.currentUser?.uid == activeUser.uid
                    }.getOrDefault(false)
                    if (stillSameUser) {
                        var finalSettingsForPush = effectiveSettings
                        var finalTx = txList
                        var finalDebts = debtList
                        var finalSms = smsList
                        var finalAvatar = avatarB64

                        if (!handshakeWasDone) {
                            val pullRes = withTimeoutOrNull(8_000L) {
                                repo.pullVaultFromCloud()
                            }
                            val pulled = pullRes?.getOrNull()
                            if (pullRes == null || pullRes.isFailure) {
                                return@withLock
                            }
                            if (pulled != null && pulled.hasExistingCloudData()) {
                                val cloudBase = applyCloudVaultSettingsSafely(
                                    current = UserSettings(hasLocalAccount = true),
                                    cloud = pulled.settings ?: CloudVaultSettings(),
                                    overwritePreferences = true,
                                    cloudAssets = pulled.assets,
                                    cloudSmsSync = pulled.smsSync,
                                    cloudSecrets = pulled.secrets
                                )
                                finalSettingsForPush = CloudPendingSyncCache.mergeCloudAndLocalSettings(
                                    cloud = cloudBase,
                                    localPending = effectiveSettings,
                                    preferLocalAppearance = hadPendingAppearanceSnapshot,
                                    dirtyFields = dirtyFieldsSnapshot,
                                    deletedVaultKeyIds = deletedKeysSnapshot,
                                    deletedCcpIds = deletedCcpsSnapshot
                                )
                                if (finalAvatar.isBlank()) {
                                    finalAvatar = pulled.secrets?.avatarBase64.orEmpty()
                                }
                                val seenSignOutTxIds = HashSet<Long>(pulled.transactions.size.coerceAtLeast(8))
                                val mergedTxKeys = HashSet<String>()
                                val combinedTx = mutableListOf<TransactionEntity>()
                                for (ctx in pulled.transactions) {
                                    val txType = runCatching { TransactionType.valueOf(ctx.type) }.getOrNull() ?: continue
                                    if (!ctx.amount.isFinite() || ctx.amount < 0.0) continue
                                    val entity = TransactionEntity(
                                        id = VaultCryptoManager.stablePositiveEntityId(ctx.id, "tx_", seenSignOutTxIds),
                                        type = txType,
                                        amount = ctx.amount,
                                        category = ctx.category.ifBlank { "other" },
                                        title = ctx.title.ifBlank { ctx.category.ifBlank { "Transaction" } },
                                        note = ctx.note,
                                        dateMillis = ctx.dateMillis.coerceAtLeast(0L),
                                        isSalaryCredit = ctx.salaryCredit,
                                        isPaidFromSavings = ctx.paidFromSavings,
                                        sourceSmsId = ctx.sourceSmsId.trim().take(128)
                                    )
                                    mergedTxKeys.add(buildTransactionDedupeKey(entity.type.name, entity.amount, entity.category, entity.title, entity.dateMillis, entity.sourceSmsId))
                                    combinedTx.add(entity)
                                }
                                for (ltx in txList) {
                                    val key = buildTransactionDedupeKey(ltx.type.name, ltx.amount, ltx.category, ltx.title, ltx.dateMillis, ltx.sourceSmsId)
                                    if (mergedTxKeys.add(key)) {
                                        combinedTx.add(ltx.copy(id = 0L))
                                    }
                                }
                                finalTx = combinedTx

                                val seenSignOutDebtIds = HashSet<Long>(pulled.debts.size.coerceAtLeast(8))
                                val mergedDebtKeys = HashSet<String>()
                                val combinedDebts = mutableListOf<DebtEntity>()
                                for (cd in pulled.debts) {
                                    val dType = runCatching { DebtType.valueOf(cd.type) }.getOrNull() ?: continue
                                    if (!cd.amount.isFinite() || cd.amount < 0.0) continue
                                    val entity = DebtEntity(
                                        id = VaultCryptoManager.stablePositiveEntityId(cd.id, "debt_", seenSignOutDebtIds),
                                        type = dType,
                                        personName = cd.personName.trim().ifBlank { "Contact" },
                                        amount = cd.amount,
                                        note = cd.note,
                                        dueDateMillis = cd.dueDateMillis.coerceAtLeast(0L),
                                        autoPayOnDueDate = cd.autoPayOnDueDate,
                                        isPaid = cd.paid,
                                        paidDateMillis = cd.paidDateMillis,
                                        createdDateMillis = cd.createdDateMillis.coerceAtLeast(0L),
                                        isRecurringMonthlyInstallment = cd.recurringMonthlyInstallment,
                                        monthlyInstallmentAmount = cd.monthlyInstallmentAmount.coerceAtLeast(0.0),
                                        installmentDayOfMonth = cd.installmentDayOfMonth.coerceIn(1, 31),
                                        remainingAmount = cd.remainingAmount.coerceAtLeast(0.0),
                                        lastInstallmentCreditedMonth = cd.lastInstallmentCreditedMonth
                                    )
                                    mergedDebtKeys.add(buildDebtDedupeKey(entity.type.name, entity.personName, entity.amount, entity.createdDateMillis))
                                    combinedDebts.add(entity)
                                }
                                for (ld in debtList) {
                                    val key = buildDebtDedupeKey(ld.type.name, ld.personName, ld.amount, ld.createdDateMillis)
                                    if (mergedDebtKeys.add(key)) {
                                        combinedDebts.add(ld.copy(id = 0L))
                                    }
                                }
                                finalDebts = combinedDebts
                                finalSms = (pulled.archivedSms + smsList).distinctBy { it.id }
                            }
                        }

                        val pushOutcome = withTimeoutOrNull(12_000L) {
                            runCatching {
                                repo.pushVaultToCloud(
                                    user = activeUser,
                                    settings = finalSettingsForPush,
                                    transactions = finalTx,
                                    debts = finalDebts,
                                    archivedSms = finalSms,
                                    avatarBase64 = finalAvatar,
                                    syncSettings = true,
                                    syncTransactions = tChanged || finalTx.isNotEmpty(),
                                    syncDebts = dChanged || finalDebts.isNotEmpty(),
                                    syncSecrets = secretsDecryptionBlockedUid != activeUser.uid,
                                    syncArchivedSms = sSmsChanged || finalSms.isNotEmpty()
                                )
                            }.getOrNull()
                        }
                        if (pushOutcome != null && pushOutcome.isSuccess) {
                            pushSucceededOrNotNeeded = true
                            CloudPendingSyncCache.clear(appCtx, activeUser.uid)
                        }
                    }
                }
            }

            GoogleAuthHelper.signOutSuspend(
                context = context,
                beforeFirebaseSignOut = {
                    clearCloudSessionInMemoryStorage(appCtx)
                },
                onSignOutComplete = {
                    _googleAuthState.value = GoogleAuthUiState.SignedOut
                    viewModelScope.launch {
                        _toastEvent.emit(
                            when {
                                pushSucceededOrNotNeeded && isAr ->
                                    "تم تسجيل الخروج بالكامل ومحو الجلسة من الجهاز • بياناتك محفوظة في السحابة فقط"
                                pushSucceededOrNotNeeded ->
                                    "Signed out & cleared session from device • Data stays safely in Cloud only"
                                isAr ->
                                    "تم تسجيل الخروج • بقي تعديل غير متزامن محفوظاً مشفراً لهذا الحساب وسيُرفع عند عودة الاتصال"
                                else ->
                                    "Signed out • Unsynced edits were encrypted for this account and will upload on next sign-in"
                            }
                        )
                    }
                }
            )
        }
    }
}


