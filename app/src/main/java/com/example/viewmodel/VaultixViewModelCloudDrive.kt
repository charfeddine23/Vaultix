package com.example.viewmodel

import android.app.Application
import android.content.Intent
import androidx.room.withTransaction
import com.example.data.DebtEntity
import com.example.data.DebtType
import com.example.data.SessionMetaStore
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.data.UserSettings
import com.example.security.VaultCryptoManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.notification.DebtReminderScheduler
import com.example.cloud.CloudPendingSyncCache
import com.example.cloud.CloudPulledVault
import com.example.cloud.CloudVaultSettings
import com.example.cloud.DriveAuthResult
import com.example.cloud.DriveBackupFileEntry
import com.example.cloud.GoogleDriveBackupManager
import com.example.cloud.GoogleDriveBackupPrefs
import com.example.cloud.GoogleDriveBackupScheduler
import com.example.cloud.getWebSyncPinActive
import com.example.cloud.pullEncryptedBackupEnvelope
import com.example.cloud.pushEncryptedBackupEnvelope
import com.example.cloud.updateWebSyncPinState


suspend fun VaultixViewModel.uploadEncryptedBackupToCloud(passphrase: String): Result<Unit> {
    val isAr = settings.value.language == "ar"
    val repo = cloudRepository ?: return Result.failure(
        IllegalStateException(if (isAr) "الخدمة السحابية غير مهيأة" else "Cloud repository unavailable")
    )
    if (passphrase.length < 6) {
        return Result.failure(
            IllegalArgumentException(
                if (isAr) "كلمة المرور يجب أن تكون 6 أحرف على الأقل"
                else "Passphrase must be at least 6 characters"
            )
        )
    }
    val encryptedEnvelope = exportBackupJson(passphrase)
    return withContext(Dispatchers.IO) {
        repo.pushEncryptedBackupEnvelope(encryptedEnvelope)
    }.onSuccess {
        val now = System.currentTimeMillis()
        recordLastCloudSyncMillis(now)
    }
}

suspend fun VaultixViewModel.restoreEncryptedBackupFromCloud(passphrase: String): Result<BackupRestoreOutcome> {
    val isAr = settings.value.language == "ar"
    val repo = cloudRepository ?: return Result.failure(
        IllegalStateException(if (isAr) "الخدمة السحابية غير مهيأة" else "Cloud repository unavailable")
    )
    val pullResult = withContext(Dispatchers.IO) {
        repo.pullEncryptedBackupEnvelope()
    }
    return pullResult.mapCatching { envelope ->
        if (envelope.isNullOrBlank()) {
            throw IllegalStateException(
                if (isAr) "لا توجد نسخة سحابية مشفرة محفوظة بعد"
                else "No encrypted cloud backup found yet"
            )
        }
        restoreFromBackupWithOutcome(envelope, passphrase)
    }
}

suspend fun VaultixViewModel.checkWebSyncPinStatus(): Result<Boolean> {
    val isAr = settings.value.language == "ar"
    val user = firebaseAuth?.currentUser
    val repo = cloudRepository
    if (user == null || repo == null || _storageRealm.value != StorageRealm.CLOUD_MEMORY) {
        return Result.failure(
            IllegalStateException(
                if (isAr) "سجّل الدخول بحساب سحابي أولاً"
                else "Sign in with a Cloud account first"
            )
        )
    }
    return withContext(Dispatchers.IO) {
        repo.getWebSyncPinActive()
    }
}

suspend fun VaultixViewModel.updateWebSyncPin(newPin: String?): Result<Boolean> {
    val isAr = settings.value.language == "ar"
    val user = firebaseAuth?.currentUser
    val repo = cloudRepository
    if (user == null || repo == null || _storageRealm.value != StorageRealm.CLOUD_MEMORY) {
        return Result.failure(
            IllegalStateException(
                if (isAr) "سجّل الدخول بحساب سحابي أولاً لتعيين الرقم السري للمزامنة"
                else "Sign in with a Cloud account first to set the sync password"
            )
        )
    }
    val cleanPin = newPin?.trim()
    if (cleanPin != null) {
        if (cleanPin.length < 4) {
            return Result.failure(
                IllegalArgumentException(
                    if (isAr) "الرقم السري للمزامنة يجب أن يكون 4 أحرف أو أرقام على الأقل"
                    else "Sync password must be at least 4 characters"
                )
            )
        }
        if (cleanPin.length > 64) {
            return Result.failure(
                IllegalArgumentException(
                    if (isAr) "الرقم السري طويل جداً (الحد الأقصى 64)"
                    else "Sync password is too long (max 64 characters)"
                )
            )
        }
    }
    val currentSettings = settings.value
    val txList = withContext(Dispatchers.IO) { activeDao().getAllTransactionsList() }
    val result = withContext(Dispatchers.IO) {
        repo.updateWebSyncPinState(
            user = user,
            settings = currentSettings,
            transactions = txList,
            newPin = cleanPin
        )
    }
    result.onSuccess { active ->
        _toastEvent.emit(
            if (active) {
                if (isAr) "تم تحديث الرقم السري للمزامنة ☁️" else "Sync password updated ☁️"
            } else {
                if (isAr) "تم إزالة قفل الرقم السري للمزامنة" else "Sync password removed"
            }
        )
    }
    return result
}

// Real Google Drive Permissions, Scheduled Auto-Backups & Direct Restore Controls
fun VaultixViewModel.setGoogleDriveAutoBackupEnabled(enabled: Boolean) {
    val appCtx = getApplication<Application>()
    val updated = GoogleDriveBackupPrefs.updateConfig(appCtx) {
        it.copy(
            enabled = enabled,
            lastAutoBackupError = if (enabled) "" else it.lastAutoBackupError
        )
    }
    GoogleDriveBackupScheduler.syncSchedule(appCtx, updated)
}

fun VaultixViewModel.setGoogleDriveAutoBackupIntervalHours(hours: Int) {
    val appCtx = getApplication<Application>()
    val updated = GoogleDriveBackupPrefs.updateConfig(appCtx) {
        it.copy(intervalHours = hours)
    }
    GoogleDriveBackupScheduler.syncSchedule(appCtx, updated)
}

fun VaultixViewModel.setGoogleDriveAutoBackupWifiOnly(wifiOnly: Boolean) {
    val appCtx = getApplication<Application>()
    val updated = GoogleDriveBackupPrefs.updateConfig(appCtx) {
        it.copy(wifiOnly = wifiOnly)
    }
    GoogleDriveBackupScheduler.syncSchedule(appCtx, updated)
}

fun VaultixViewModel.configureGoogleDriveAutoBackupEncryption(enabled: Boolean, passphrase: String) {
    val appCtx = getApplication<Application>()
    val updated = if (enabled && passphrase.trim().length >= 6) {
        GoogleDriveBackupPrefs.saveEncryptedPassphrase(appCtx, passphrase)
    } else {
        GoogleDriveBackupPrefs.clearSavedPassphrase(appCtx)
    }
    GoogleDriveBackupScheduler.syncSchedule(appCtx, updated)
}

fun VaultixViewModel.setGoogleDriveSyncAccountEmail(email: String) {
    val appCtx = getApplication<Application>()
    val clean = email.trim()
    if (clean.isEmpty()) return
    val updated = GoogleDriveBackupPrefs.updateConfig(appCtx) { current ->
        val changed = !current.driveAccountEmail.equals(clean, ignoreCase = true)
        current.copy(
            driveAccountEmail = clean,
            drivePermissionGranted = if (changed) false else current.drivePermissionGranted,
            lastAutoBackupError = if (changed) "" else current.lastAutoBackupError
        )
    }
    GoogleDriveBackupScheduler.syncSchedule(appCtx, updated)
}

fun VaultixViewModel.handleGoogleDriveConsentResult(data: Intent?): Result<String> {
    val appCtx = getApplication<Application>()
    val result = GoogleDriveBackupManager.extractAccessTokenFromIntent(appCtx, data)
    if (result.isSuccess) {
        val cfg = GoogleDriveBackupPrefs.readConfig(appCtx)
        if (cfg.enabled) {
            GoogleDriveBackupScheduler.syncSchedule(appCtx, cfg)
        }
    }
    return result
}

suspend fun VaultixViewModel.checkOrAuthorizeGoogleDrive(accountEmailOverride: String? = null): DriveAuthResult {
    return GoogleDriveBackupManager.authorizeDrive(getApplication<Application>(), accountEmailOverride)
}

suspend fun VaultixViewModel.backupNowToGoogleDrive(
    accessToken: String,
    passphrase: String = ""
): Result<DriveBackupFileEntry> {
    val appCtx = getApplication<Application>()
    val isAr = settings.value.language == "ar"
    val cleanPass = passphrase.trim()
    if (cleanPass.isNotEmpty() && cleanPass.length < 6) {
        return Result.failure(
            IllegalArgumentException(
                if (isAr) "كلمة مرور التشفير يجب أن تكون 6 أحرف على الأقل"
                else "Encryption password must be at least 6 characters"
            )
        )
    }
    val exportedJson = exportBackupJson(cleanPass)
    val uploadResult = GoogleDriveBackupManager.uploadBackupToDrive(
        accessToken = accessToken,
        backupContent = exportedJson,
        isAuto = false,
        isEncrypted = cleanPass.isNotEmpty()
    )
    if (uploadResult.isSuccess) {
        val now = System.currentTimeMillis()
        GoogleDriveBackupPrefs.updateConfig(appCtx) {
            it.copy(
                drivePermissionGranted = true,
                lastAutoBackupStatus = GoogleDriveBackupPrefs.STATUS_SUCCESS,
                lastAutoBackupError = ""
            )
        }
        prefsManager.updateSettings(commitSync = true) {
            it.copy(lastBackupTimestamp = now)
        }
        _toastEvent.emit(
            if (isAr) "تم رفع النسخة الاحتياطية إلى جوجل درايف ☁️"
            else "Backup uploaded to Google Drive ☁️"
        )
    }
    return uploadResult
}

suspend fun VaultixViewModel.listGoogleDriveBackups(accessToken: String): Result<List<DriveBackupFileEntry>> {
    return GoogleDriveBackupManager.listDriveBackups(accessToken)
}

suspend fun VaultixViewModel.downloadGoogleDriveBackup(accessToken: String, fileId: String): Result<String> {
    return GoogleDriveBackupManager.downloadDriveBackupContent(accessToken, fileId)
}

suspend fun VaultixViewModel.deleteGoogleDriveBackup(accessToken: String, fileId: String): Result<Unit> {
    return GoogleDriveBackupManager.deleteDriveBackupFile(accessToken, fileId)
}

internal suspend fun VaultixViewModel.applyPulledVaultWithOptionalMerge(
    uid: String,
    pulled: CloudPulledVault,
    preserveLocalOfflineEdits: Boolean,
    pendingLocalSnapshot: UserSettings?,
    preferLocalAppearance: Boolean = false,
    pendingDirtyFields: Set<String> = emptySet(),
    pendingDeletedVaultKeyIds: Set<String> = emptySet(),
    pendingDeletedCcpIds: Set<String> = emptySet()
): Pair<Int, Int> {
    val localForMerge = if (preserveLocalOfflineEdits) {
        pendingLocalSnapshot ?: settings.value
    } else {
        null
    }
    val counts = replaceActiveRealmWithCloudPull(
        uid = uid,
        pulled = pulled,
        forceApplySettings = true,
        preserveLocalRecords = preserveLocalOfflineEdits
    )
    if (localForMerge != null) {
        isApplyingCloudPull = true
        try {
            val (effectiveDirty, effectiveDeletedKeys, effectiveDeletedCcps) = synchronized(pendingDirtyFieldsLock) {
                Triple(
                    if (pendingDirtyFields.isNotEmpty()) pendingDirtyFields else pendingDirtySettingFields.toSet(),
                    pendingDeletedVaultKeyIds + this@applyPulledVaultWithOptionalMerge.pendingDeletedVaultKeyIds,
                    pendingDeletedCcpIds + this@applyPulledVaultWithOptionalMerge.pendingDeletedCcpIds
                )
            }
            prefsManager.updateSettings { pulledSettings ->
                CloudPendingSyncCache.mergeCloudAndLocalSettings(
                    cloud = pulledSettings,
                    localPending = localForMerge,
                    preferLocalAppearance = preferLocalAppearance,
                    dirtyFields = effectiveDirty,
                    deletedVaultKeyIds = effectiveDeletedKeys,
                    deletedCcpIds = effectiveDeletedCcps
                )
            }
            hasLocalCloudSettingEdits = true
            if (preferLocalAppearance) {
                hasLocalCloudAppearanceEdits = true
            }
        } finally {
            isApplyingCloudPull = false
        }
    }
    return counts
}

internal suspend fun VaultixViewModel.replaceActiveRealmWithCloudPull(
    uid: String,
    pulled: CloudPulledVault,
    forceApplySettings: Boolean = true,
    preserveLocalRecords: Boolean = false
): Pair<Int, Int> {
    var restoredTxCount = 0
    var restoredDebtCount = 0
    isApplyingCloudPull = true
    try {
        val appCtx = getApplication<Application>()
        val db = activeDatabase()
        val daoRef = activeDao()

        val existingLocalTx = if (preserveLocalRecords) {
            withContext(Dispatchers.IO) { daoRef.getAllTransactionsList() }
        } else emptyList()
        val existingLocalDebts = if (preserveLocalRecords) {
            withContext(Dispatchers.IO) { daoRef.getAllDebtsList() }
        } else emptyList()
        val existingLocalSms = if (preserveLocalRecords) {
            withContext(Dispatchers.IO) { daoRef.getAllArchivedAlgPosteSmsList() }
        } else emptyList()

        cloudRepository?.resetRemoteDocIdMappings(uid)
        val seenTxIds = HashSet<Long>()
        val seenTxKeys = HashSet<String>()
        val txEntities = mutableListOf<TransactionEntity>()
        var mergedExtraLocalTx = false
        for (cloudTx in pulled.transactions) {
            val txType = runCatching { TransactionType.valueOf(cloudTx.type) }.getOrNull() ?: continue
            if (!cloudTx.amount.isFinite() || cloudTx.amount < 0.0) continue
            val parsedId = VaultCryptoManager.stablePositiveEntityId(cloudTx.id, "tx_", seenTxIds)
            cloudRepository?.registerRemoteTxDocId(uid, parsedId, cloudTx.id)
            val entity = TransactionEntity(
                id = parsedId,
                type = txType,
                amount = cloudTx.amount,
                category = cloudTx.category.ifBlank { "other" },
                title = cloudTx.title.ifBlank { cloudTx.category.ifBlank { "Transaction" } },
                note = cloudTx.note,
                dateMillis = cloudTx.dateMillis.coerceAtLeast(0L),
                isSalaryCredit = cloudTx.salaryCredit,
                isPaidFromSavings = cloudTx.paidFromSavings,
                sourceSmsId = cloudTx.sourceSmsId.trim().take(128)
            )
            seenTxKeys.add(buildTransactionDedupeKey(entity.type.name, entity.amount, entity.category, entity.title, entity.dateMillis, entity.sourceSmsId))
            txEntities.add(entity)
        }
        for (localTx in existingLocalTx) {
            val key = buildTransactionDedupeKey(localTx.type.name, localTx.amount, localTx.category, localTx.title, localTx.dateMillis, localTx.sourceSmsId)
            if (seenTxKeys.add(key)) {
                txEntities.add(localTx.copy(id = 0L))
                mergedExtraLocalTx = true
            }
        }

        val seenDebtIds = HashSet<Long>()
        val seenDebtKeys = HashSet<String>()
        val debtEntities = mutableListOf<DebtEntity>()
        var mergedExtraLocalDebt = false
        for (cloudDebt in pulled.debts) {
            val debtType = runCatching { DebtType.valueOf(cloudDebt.type) }.getOrNull() ?: continue
            if (!cloudDebt.amount.isFinite() || cloudDebt.amount < 0.0) continue
            val parsedId = VaultCryptoManager.stablePositiveEntityId(cloudDebt.id, "debt_", seenDebtIds)
            cloudRepository?.registerRemoteDebtDocId(uid, parsedId, cloudDebt.id)
            val entity = DebtEntity(
                id = parsedId,
                type = debtType,
                personName = cloudDebt.personName.trim().ifBlank { "Contact" },
                amount = cloudDebt.amount,
                note = cloudDebt.note,
                dueDateMillis = cloudDebt.dueDateMillis.coerceAtLeast(0L),
                autoPayOnDueDate = cloudDebt.autoPayOnDueDate,
                isPaid = cloudDebt.paid,
                paidDateMillis = cloudDebt.paidDateMillis,
                createdDateMillis = cloudDebt.createdDateMillis.coerceAtLeast(0L),
                isRecurringMonthlyInstallment = cloudDebt.recurringMonthlyInstallment,
                monthlyInstallmentAmount = cloudDebt.monthlyInstallmentAmount.coerceAtLeast(0.0),
                installmentDayOfMonth = cloudDebt.installmentDayOfMonth.coerceIn(1, 31),
                remainingAmount = cloudDebt.remainingAmount.coerceAtLeast(0.0),
                lastInstallmentCreditedMonth = cloudDebt.lastInstallmentCreditedMonth
            )
            seenDebtKeys.add(buildDebtDedupeKey(entity.type.name, entity.personName, entity.amount, entity.createdDateMillis))
            debtEntities.add(entity)
        }
        for (localDebt in existingLocalDebts) {
            val key = buildDebtDedupeKey(localDebt.type.name, localDebt.personName, localDebt.amount, localDebt.createdDateMillis)
            if (seenDebtKeys.add(key)) {
                debtEntities.add(localDebt.copy(id = 0L))
                mergedExtraLocalDebt = true
            }
        }

        val cloudSmsIds = pulled.archivedSms.map { it.id }.toSet()
        val mergedExtraLocalSms = existingLocalSms.any { it.id !in cloudSmsIds }
        val combinedSms = (pulled.archivedSms + existingLocalSms).distinctBy { it.id }

        withContext(Dispatchers.IO) {
            db.withTransaction {
                daoRef.clearAllTransactions()
                daoRef.clearAllDebts()
                daoRef.clearAllArchivedAlgPosteSms()
                if (txEntities.isNotEmpty()) {
                    daoRef.insertTransactions(txEntities)
                }
                if (debtEntities.isNotEmpty()) {
                    daoRef.insertDebts(debtEntities)
                }
                if (combinedSms.isNotEmpty()) {
                    daoRef.insertArchivedSmsIfMissing(combinedSms)
                }
            }
        }

        if (pulled.secretsDecryptionFailed) {
            secretsDecryptionBlockedUid = uid
            val isAr = settings.value.language == "ar"
            _toastEvent.emit(
                if (isAr) "تعذّر فك تشفير بيانات البطاقات والمفاتيح السحابية — لن يتم استبدالها للحفاظ على أمانها"
                else "Could not decrypt cloud card/key secrets — kept remote copy protected"
            )
        } else if (secretsDecryptionBlockedUid == uid) {
            secretsDecryptionBlockedUid = null
        }

        val restoredAvatarPath = withContext(Dispatchers.IO) {
            val b64 = pulled.secrets?.avatarBase64.orEmpty()
            if (b64.isNotBlank()) {
                restoreAvatarFromBase64(appCtx, uid, b64)
            } else {
                ""
            }
        }

        val currentBeforeMerge = settings.value
        val effectiveCloudSettings = pulled.settings ?: CloudVaultSettings(
            firstName = pulled.profile?.firstName,
            lastName = pulled.profile?.lastName,
            localUsername = pulled.profile?.localUsername,
            localWilayaCode = pulled.profile?.localWilayaCode,
            localWilayaName = pulled.profile?.localWilayaName,
            localCommuneName = pulled.profile?.localCommuneName,
            language = pulled.profile?.language ?: currentBeforeMerge.language,
            themeMode = pulled.profile?.themeMode ?: currentBeforeMerge.themeMode,
            designStyle = pulled.profile?.designStyle ?: currentBeforeMerge.designStyle,
            cardHubOrderJson = currentBeforeMerge.cardHubOrderJson,
            classicCardBankStyle = currentBeforeMerge.classicCardBankStyle,
            classicCardHolderName = currentBeforeMerge.classicCardHolderName,
            classicCardExpiry = currentBeforeMerge.classicCardExpiry,
            visaCardProvider = currentBeforeMerge.visaCardProvider,
            visaCardHolderName = currentBeforeMerge.visaCardHolderName,
            visaCardExpiry = currentBeforeMerge.visaCardExpiry,
            visaCardBalance = currentBeforeMerge.visaCardBalance,
            thirdCardEnabled = currentBeforeMerge.thirdCardEnabled,
            thirdCardProvider = currentBeforeMerge.thirdCardProvider,
            thirdCardHolderName = currentBeforeMerge.thirdCardHolderName,
            thirdCardExpiry = currentBeforeMerge.thirdCardExpiry,
            thirdCardBalance = currentBeforeMerge.thirdCardBalance,
            salaryAutoCredit = currentBeforeMerge.salaryAutoCredit,
            hasCompletedPermissionsOnboarding = false
        )
        prefsManager.updateSettings { current ->
            val merged = applyCloudVaultSettingsSafely(
                current = current,
                cloud = effectiveCloudSettings,
                overwritePreferences = forceApplySettings,
                cloudAssets = pulled.assets,
                cloudSmsSync = pulled.smsSync,
                cloudSecrets = pulled.secrets
            )
            val pFirst = pulled.profile?.firstName?.trim().orEmpty()
            val pLast = pulled.profile?.lastName?.trim().orEmpty()
            val pUser = pulled.profile?.localUsername?.trim().orEmpty()
            val pWilayaCode = pulled.profile?.localWilayaCode?.trim().orEmpty()
            val pWilayaName = pulled.profile?.localWilayaName?.trim().orEmpty()
            val pCommuneName = pulled.profile?.localCommuneName?.trim().orEmpty()
            merged.copy(
                firstName = merged.firstName.ifBlank { pFirst },
                lastName = merged.lastName.ifBlank { pLast },
                localUsername = merged.localUsername.ifBlank { pUser },
                localWilayaCode = merged.localWilayaCode.ifBlank { pWilayaCode },
                localWilayaName = merged.localWilayaName.ifBlank { pWilayaName },
                localCommuneName = merged.localCommuneName.ifBlank { pCommuneName },
                profileAvatarPath = restoredAvatarPath.ifBlank { merged.profileAvatarPath }
            )
        }

        val (latestTx, latestDebts, latestSms) = withContext(Dispatchers.IO) {
            Triple(
                daoRef.getAllTransactionsList(),
                daoRef.getAllDebtsList(),
                daoRef.getAllArchivedAlgPosteSmsList()
            )
        }
        restoredTxCount = latestTx.size
        restoredDebtCount = latestDebts.size
        lastSyncedSettingsHash = computeCloudSyncedSettingsFingerprint(settings.value)
        lastSyncedAppearanceHash = computeCloudSyncedAppearanceFingerprint(settings.value)
        lastSyncedTxHash = if (mergedExtraLocalTx) 0L else computeCloudSyncedTransactionsFingerprint(latestTx)
        lastSyncedDebtHash = if (mergedExtraLocalDebt) 0L else computeCloudSyncedDebtsFingerprint(latestDebts)
        lastSyncedArchivedSmsHash = if (mergedExtraLocalSms) 0L else computeCloudSyncedArchivedSmsFingerprint(latestSms)
        lastSyncedAvatarBase64 = if (restoredAvatarPath.isNotBlank()) {
            encodeAvatarFileToBase64(restoredAvatarPath)
        } else {
            ""
        }
        SessionMetaStore.setCloudBiometricGate(appCtx, uid, settings.value.biometricEnabled)
        CloudPendingSyncCache.saveCloudSmsConfig(
            context = appCtx,
            uid = uid,
            baridiMobSmsSyncEnabled = settings.value.baridiMobSmsSyncEnabled,
            smsSyncBaselineTimestampMillis = settings.value.smsSyncBaselineTimestampMillis,
            language = settings.value.language,
            processedSmsKeysJson = settings.value.processedSmsKeysJson
        )
        DebtReminderScheduler.saveCloudReminderSnapshot(appCtx, uid, latestDebts)
        DebtReminderScheduler.rescheduleAllReminders(appCtx, latestDebts)
    } finally {
        isApplyingCloudPull = false
    }
    return restoredTxCount to restoredDebtCount
}

internal fun VaultixViewModel.recordLastCloudSyncMillis(timestamp: Long) {
    _lastCloudSyncMillis.value = timestamp
    SessionMetaStore.setLastCloudSyncMillis(getApplication<Application>(), timestamp)
}

internal fun VaultixViewModel.friendlyCloudErrorMessage(err: Throwable, isAr: Boolean): String {
    val raw = err.localizedMessage?.takeIf { it.isNotBlank() } ?: ""
    return when {
        raw.contains("PERMISSION_DENIED", ignoreCase = true) ->
            if (isAr) "تم رفض الصلاحية في قواعد Firestore" else "Permission denied by Firestore rules"
        raw.contains("UNAVAILABLE", ignoreCase = true) || raw.contains("network", ignoreCase = true) ->
            if (isAr) "لا يوجد اتصال بالسحابة حالياً • البيانات محفوظة محلياً" else "Offline — local vault remains up to date"
        raw.isNotBlank() -> raw
        else -> if (isAr) "خطأ غير متوقع في المزامنة" else "Unexpected cloud sync error"
    }
}


