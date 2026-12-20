package com.example.ui.screens

import android.accounts.Account
import android.accounts.AccountManager
import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.cloud.DriveApiDisabledException
import com.example.cloud.DriveAuthResult
import com.example.cloud.DriveBackupFileEntry
import com.example.cloud.DriveUnauthorizedException
import com.example.cloud.GoogleAuthUiState
import com.example.cloud.GoogleDriveAutoBackupConfig
import com.example.cloud.GoogleDriveBackupPrefs
import com.example.security.StepUpAuthHelper
import com.example.security.VaultCryptoManager
import com.example.ui.components.edgeFadeVerticalContentPadding
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.viewmodel.BackupRestoreOutcome
import kotlinx.coroutines.launch

private enum class PendingDriveOperation {
    NONE,
    AUTHORIZE_ONLY,
    ENABLE_AUTO_BACKUP,
    BACKUP_NOW,
    RESTORE_NOW
}

@Composable
fun BackupRestoreScreen(
    lastBackupTimestamp: Long,
    requireStepUpAuth: Boolean,
    googleAuthState: GoogleAuthUiState,
    googleDriveConfig: GoogleDriveAutoBackupConfig,
    onSelectSyncAccountEmail: (String) -> Unit,
    onAuthorizeGoogleDrive: suspend (String?) -> DriveAuthResult,
    onHandleGoogleDriveConsentResult: (Intent?) -> Result<String>,
    onToggleAutoDriveBackup: (Boolean) -> Unit,
    onSelectAutoDriveIntervalHours: (Int) -> Unit,
    onToggleAutoDriveWifiOnly: (Boolean) -> Unit,
    onBackupNowToGoogleDrive: suspend (accessToken: String, passphrase: String) -> Result<DriveBackupFileEntry>,
    onListGoogleDriveBackups: suspend (accessToken: String) -> Result<List<DriveBackupFileEntry>>,
    onDownloadGoogleDriveBackup: suspend (accessToken: String, fileId: String) -> Result<String>,
    onRestoreBackup: suspend (rawJson: String, passphrase: String) -> BackupRestoreOutcome,
    onBeforeExternalFlow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = AppStrings.current
    val isArabic = strings is ArabicStrings
    val dimens = LocalAdaptiveDimens.current
    val scope = rememberCoroutineScope()

    val signedInEmail = (googleAuthState as? GoogleAuthUiState.SignedIn)?.email?.trim().orEmpty()
    val effectiveAccountEmail = googleDriveConfig.driveAccountEmail.ifBlank { signedInEmail }.trim()
    val effectiveLastTs = maxOf(lastBackupTimestamp, googleDriveConfig.lastAutoBackupTimestamp)

    var isBackingUp by remember { mutableStateOf(false) }
    var isRestoring by remember { mutableStateOf(false) }
    var isAuthorizingAccount by remember { mutableStateOf(false) }
    var pendingOperation by remember { mutableStateOf(PendingDriveOperation.NONE) }

    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }
    var driveApiEnableUrl by remember { mutableStateOf<String?>(null) }

    // Inline decryption prompt only when the latest downloaded backup is password-encrypted
    var pendingEncryptedPayload by remember { mutableStateOf<String?>(null) }
    var decryptPassphrase by remember { mutableStateOf("") }
    var decryptError by remember { mutableStateOf<String?>(null) }
    var isDecryptingRestore by remember { mutableStateOf(false) }

    val isBusy = isBackingUp || isRestoring || isAuthorizingAccount || isDecryptingRestore

    fun showSuccess(message: String) {
        feedbackMessage = message
        feedbackIsError = false
        driveApiEnableUrl = null
    }

    fun showError(err: Throwable?, fallback: String) {
        feedbackIsError = true
        if (err is DriveApiDisabledException) {
            driveApiEnableUrl = err.enableUrl
            feedbackMessage = if (isArabic) {
                "Google Drive API غير مفعّل في هذا المشروع (${err.projectId}). اضغط على تفعيل الخدمة ثم أعد المحاولة."
            } else {
                "Google Drive API is disabled for project ${err.projectId}. Enable it and try again."
            }
        } else {
            driveApiEnableUrl = null
            feedbackMessage = err?.localizedMessage?.takeIf { it.isNotBlank() } ?: fallback
        }
    }

    suspend fun runBackupWithToken(initialToken: String) {
        isBackingUp = true
        feedbackMessage = null
        driveApiEnableUrl = null
        try {
            val savedPass = if (googleDriveConfig.encryptAutoBackup) {
                GoogleDriveBackupPrefs.readDecryptedPassphrase(context)
            } else {
                ""
            }
            var result = onBackupNowToGoogleDrive(initialToken, savedPass)
            if (result.exceptionOrNull() is DriveUnauthorizedException) {
                when (val retryAuth = onAuthorizeGoogleDrive(effectiveAccountEmail.ifBlank { null })) {
                    is DriveAuthResult.Authorized -> {
                        result = onBackupNowToGoogleDrive(retryAuth.accessToken, savedPass)
                    }
                    is DriveAuthResult.NeedsUserConsent -> {
                        pendingOperation = PendingDriveOperation.BACKUP_NOW
                        onBeforeExternalFlow()
                        return
                    }
                    is DriveAuthResult.Failed -> {
                        showError(null, retryAuth.message)
                        return
                    }
                }
            }
            result.onSuccess { entry ->
                val sizeKb = (entry.sizeBytes / 1024L).coerceAtLeast(1L)
                showSuccess(
                    if (isArabic) "تم حفظ النسخة الاحتياطية على Google Drive (${sizeKb} KB) ✓"
                    else "Backup uploaded to Google Drive (${sizeKb} KB) ✓"
                )
            }.onFailure { err ->
                showError(err, if (isArabic) "فشل رفع النسخة الاحتياطية" else "Failed to upload backup")
            }
        } finally {
            isBackingUp = false
        }
    }

    suspend fun applyDownloadedBackup(rawContent: String) {
        if (VaultCryptoManager.isEncryptedBackupEnvelope(rawContent)) {
            val savedPass = GoogleDriveBackupPrefs.readDecryptedPassphrase(context)
            if (savedPass.isNotBlank()) {
                when (onRestoreBackup(rawContent, savedPass)) {
                    BackupRestoreOutcome.SUCCESS -> {
                        pendingEncryptedPayload = null
                        decryptPassphrase = ""
                        decryptError = null
                        showSuccess(
                            if (isArabic) "تمت استعادة بياناتك بنجاح من Google Drive ✓"
                            else "Data restored successfully from Google Drive ✓"
                        )
                        return
                    }
                    BackupRestoreOutcome.WRONG_PASSWORD_OR_TAMPERED -> Unit
                    BackupRestoreOutcome.INVALID_FORMAT -> {
                        showError(null, strings.restoreError)
                        return
                    }
                }
            }
            pendingEncryptedPayload = rawContent
            decryptPassphrase = ""
            decryptError = null
            feedbackMessage = null
            return
        }

        when (onRestoreBackup(rawContent, "")) {
            BackupRestoreOutcome.SUCCESS -> {
                pendingEncryptedPayload = null
                showSuccess(
                    if (isArabic) "تمت استعادة بياناتك بنجاح من Google Drive ✓"
                    else "Data restored successfully from Google Drive ✓"
                )
            }
            BackupRestoreOutcome.WRONG_PASSWORD_OR_TAMPERED,
            BackupRestoreOutcome.INVALID_FORMAT -> {
                showError(null, strings.restoreError)
            }
        }
    }

    suspend fun runRestoreWithToken(initialToken: String) {
        isRestoring = true
        feedbackMessage = null
        driveApiEnableUrl = null
        pendingEncryptedPayload = null
        try {
            var token = initialToken
            var listRes = onListGoogleDriveBackups(token)
            if (listRes.exceptionOrNull() is DriveUnauthorizedException) {
                when (val retryAuth = onAuthorizeGoogleDrive(effectiveAccountEmail.ifBlank { null })) {
                    is DriveAuthResult.Authorized -> {
                        token = retryAuth.accessToken
                        listRes = onListGoogleDriveBackups(token)
                    }
                    is DriveAuthResult.NeedsUserConsent -> {
                        pendingOperation = PendingDriveOperation.RESTORE_NOW
                        return
                    }
                    is DriveAuthResult.Failed -> {
                        showError(null, retryAuth.message)
                        return
                    }
                }
            }

            val backups = listRes.getOrElse { err ->
                showError(err, if (isArabic) "تعذر جلب النسخ الاحتياطية من Google Drive" else "Could not fetch Google Drive backups")
                return
            }

            val latestBackup = backups.firstOrNull()
            if (latestBackup == null) {
                showError(
                    null,
                    if (isArabic) "لا توجد أي نسخة احتياطية محفوظة في هذا الحساب"
                    else "No backups found in this Google Drive account"
                )
                return
            }

            val downloadRes = onDownloadGoogleDriveBackup(token, latestBackup.id)
            val content = downloadRes.getOrElse { err ->
                showError(err, if (isArabic) "فشل تحميل النسخة الاحتياطية" else "Failed to download backup")
                return
            }

            applyDownloadedBackup(content)
        } finally {
            isRestoring = false
        }
    }

    val driveConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val op = pendingOperation
        pendingOperation = PendingDriveOperation.NONE
        isAuthorizingAccount = false
        if (result.resultCode == Activity.RESULT_OK) {
            onHandleGoogleDriveConsentResult(result.data)
                .onSuccess { token ->
                    scope.launch {
                        when (op) {
                            PendingDriveOperation.ENABLE_AUTO_BACKUP -> {
                                onToggleAutoDriveBackup(true)
                                showSuccess(
                                    if (isArabic) "تم ربط الحساب وتفعيل النسخ التلقائي ✓"
                                    else "Account connected & Auto-Backup enabled ✓"
                                )
                            }
                            PendingDriveOperation.BACKUP_NOW -> runBackupWithToken(token)
                            PendingDriveOperation.RESTORE_NOW -> runRestoreWithToken(token)
                            PendingDriveOperation.AUTHORIZE_ONLY,
                            PendingDriveOperation.NONE -> {
                                showSuccess(
                                    if (isArabic) "تم ربط حساب Google Drive بنجاح ✓"
                                    else "Google Drive account connected ✓"
                                )
                            }
                        }
                    }
                }
                .onFailure { err ->
                    isBackingUp = false
                    isRestoring = false
                    showError(err, if (isArabic) "تعذر تأكيد صلاحية Google Drive" else "Failed to confirm Drive permission")
                }
        } else {
            isBackingUp = false
            isRestoring = false
            showError(
                null,
                if (isArabic) "تم إلغاء منح صلاحية Google Drive"
                else "Google Drive permission cancelled"
            )
        }
    }

    fun startDriveOperation(operation: PendingDriveOperation, accountEmailOverride: String? = null) {
        if (isBusy) return
        feedbackMessage = null
        driveApiEnableUrl = null
        pendingOperation = operation
        when (operation) {
            PendingDriveOperation.BACKUP_NOW -> isBackingUp = true
            PendingDriveOperation.RESTORE_NOW -> isRestoring = true
            else -> isAuthorizingAccount = true
        }
        scope.launch {
            val targetEmail = accountEmailOverride?.trim()?.ifBlank { null }
                ?: effectiveAccountEmail.ifBlank { null }
            when (val authRes = onAuthorizeGoogleDrive(targetEmail)) {
                is DriveAuthResult.Authorized -> {
                    pendingOperation = PendingDriveOperation.NONE
                    isAuthorizingAccount = false
                    when (operation) {
                        PendingDriveOperation.ENABLE_AUTO_BACKUP -> {
                            onToggleAutoDriveBackup(true)
                            showSuccess(
                                if (isArabic) "تم تفعيل النسخ التلقائي ✓"
                                else "Auto-Backup enabled ✓"
                            )
                        }
                        PendingDriveOperation.BACKUP_NOW -> runBackupWithToken(authRes.accessToken)
                        PendingDriveOperation.RESTORE_NOW -> runRestoreWithToken(authRes.accessToken)
                        PendingDriveOperation.AUTHORIZE_ONLY,
                        PendingDriveOperation.NONE -> {
                            showSuccess(
                                if (isArabic) "تم تحديد حساب المزامنة بنجاح ✓"
                                else "Sync account ready ✓"
                            )
                        }
                    }
                }
                is DriveAuthResult.NeedsUserConsent -> {
                    isAuthorizingAccount = false
                    isBackingUp = false
                    isRestoring = false
                    onBeforeExternalFlow()
                    driveConsentLauncher.launch(
                        IntentSenderRequest.Builder(authRes.pendingIntent.intentSender).build()
                    )
                }
                is DriveAuthResult.Failed -> {
                    pendingOperation = PendingDriveOperation.NONE
                    isAuthorizingAccount = false
                    isBackingUp = false
                    isRestoring = false
                    showError(null, authRes.message)
                }
            }
        }
    }

    val accountPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pickedEmail = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)?.trim().orEmpty()
            if (pickedEmail.isNotEmpty()) {
                onSelectSyncAccountEmail(pickedEmail)
                startDriveOperation(PendingDriveOperation.AUTHORIZE_ONLY, accountEmailOverride = pickedEmail)
            }
        }
    }

    fun launchAccountChooser() {
        if (isBusy) return
        val preselected = effectiveAccountEmail
            .takeIf { it.isNotBlank() }
            ?.let { Account(it, "com.google") }
        val intent = AccountManager.newChooseAccountIntent(
            preselected,
            null,
            arrayOf("com.google"),
            null,
            null,
            null,
            null
        )
        runCatching {
            onBeforeExternalFlow()
            accountPickerLauncher.launch(intent)
        }.onFailure {
            startDriveOperation(PendingDriveOperation.AUTHORIZE_ONLY)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = dimens.screenPaddingH)
                .padding(edgeFadeVerticalContentPadding(extraTop = 10.dp, extraBottom = 28.dp)),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Sync Account Selection Card
            BackupSyncAccountCard(
                googleDriveConfig = googleDriveConfig,
                effectiveAccountEmail = effectiveAccountEmail,
                isAuthorizingAccount = isAuthorizingAccount,
                isBusy = isBusy,
                isArabic = isArabic,
                onClick = { launchAccountChooser() }
            )

            // 2. Minimal, Professional Auto-Backup Container
            BackupAutoScheduleCard(
                googleDriveConfig = googleDriveConfig,
                effectiveLastTs = effectiveLastTs,
                isBusy = isBusy,
                isArabic = isArabic,
                onToggleAuto = { enabled ->
                    if (enabled && !googleDriveConfig.drivePermissionGranted) {
                        startDriveOperation(PendingDriveOperation.ENABLE_AUTO_BACKUP)
                    } else {
                        onToggleAutoDriveBackup(enabled)
                    }
                },
                onSelectAutoDriveIntervalHours = onSelectAutoDriveIntervalHours,
                onToggleAutoDriveWifiOnly = onToggleAutoDriveWifiOnly
            )

            // 3. Direct Action Buttons: Backup & Restore
            BackupDirectActionsRow(
                isBusy = isBusy,
                isBackingUp = isBackingUp,
                isRestoring = isRestoring,
                onBackupClick = {
                    StepUpAuthHelper.verifyIfEnabled(
                        context = context,
                        requireBiometric = requireStepUpAuth,
                        title = if (isArabic) "تأكيد الهوية" else "Verify Identity",
                        subtitle = if (isArabic) "تحقق لرفع النسخة الاحتياطية" else "Authenticate to upload backup",
                        cancelText = strings.cancel,
                        onVerified = {
                            startDriveOperation(PendingDriveOperation.BACKUP_NOW)
                        },
                        onRejected = { err ->
                            if (!err.isNullOrBlank()) {
                                showError(null, err)
                            }
                        }
                    )
                },
                onRestoreClick = {
                    startDriveOperation(PendingDriveOperation.RESTORE_NOW)
                }
            )

            // 4. Inline Passphrase Entry (only shown if downloaded Drive backup is encrypted and needs password)
            BackupInlineDecryptCard(
                visible = pendingEncryptedPayload != null,
                decryptPassphrase = decryptPassphrase,
                decryptError = decryptError,
                isDecryptingRestore = isDecryptingRestore,
                isArabic = isArabic,
                onPassphraseChange = {
                    decryptPassphrase = it
                    decryptError = null
                },
                onCancel = {
                    pendingEncryptedPayload = null
                    decryptPassphrase = ""
                    decryptError = null
                },
                onConfirm = {
                    val payload = pendingEncryptedPayload ?: return@BackupInlineDecryptCard
                    scope.launch {
                        isDecryptingRestore = true
                        try {
                            when (onRestoreBackup(payload, decryptPassphrase)) {
                                BackupRestoreOutcome.SUCCESS -> {
                                    pendingEncryptedPayload = null
                                    decryptPassphrase = ""
                                    decryptError = null
                                    showSuccess(
                                        if (isArabic) "تمت استعادة البيانات بنجاح ✓"
                                        else "Data restored successfully ✓"
                                    )
                                }
                                BackupRestoreOutcome.WRONG_PASSWORD_OR_TAMPERED -> {
                                    decryptError = if (isArabic) "كلمة المرور غير صحيحة" else "Incorrect backup password"
                                }
                                BackupRestoreOutcome.INVALID_FORMAT -> {
                                    decryptError = strings.restoreError
                                }
                            }
                        } finally {
                            isDecryptingRestore = false
                        }
                    }
                }
            )

            // 5. Clean Inline Status Feedback Banner
            BackupFeedbackBanner(
                feedbackMessage = feedbackMessage,
                feedbackIsError = feedbackIsError,
                driveApiEnableUrl = driveApiEnableUrl,
                isArabic = isArabic,
                onDismiss = {
                    feedbackMessage = null
                    driveApiEnableUrl = null
                },
                onEnableDriveApi = { url ->
                    runCatching {
                        onBeforeExternalFlow()
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                }
            )
        }
    }
}
