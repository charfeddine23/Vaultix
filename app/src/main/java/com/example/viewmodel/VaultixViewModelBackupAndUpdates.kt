package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.data.BackupPayload
import com.example.security.VaultCryptoManager
import com.example.ui.i18n.APP_VERSION
import com.example.ui.i18n.DEVELOPER_NAME
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.sms.AlgPosteSmsInboxScanner
import com.example.update.AppUpdateManager
import com.example.update.AppUpdateUiState
import com.example.update.DownloadState
import com.example.update.GitHubReleaseInfo
import com.example.update.compareVersionTags
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive


suspend fun VaultixViewModel.exportBackupJson(passphrase: String = ""): String {
    val trans = activeDao().getAllTransactionsList()
    val debts = activeDao().getAllDebtsList()
    val archivedSms = activeDao().getAllArchivedAlgPosteSmsList()
    val userConfig = settings.value
    val usePassphraseEncryption = passphrase.isNotBlank()

    val payload = BackupPayload(
        exportTimestamp = System.currentTimeMillis(),
        appVersion = APP_VERSION,
        developer = DEVELOPER_NAME,
        transactions = trans,
        debts = debts,
        salaryAmount = userConfig.salaryAmount,
        salaryPayday = userConfig.salaryPayday,
        salaryEmployer = userConfig.salaryEmployer,
        classicCardHolderName = userConfig.classicCardHolderName,
        classicCardNumber = userConfig.classicCardNumber,
        classicCardExpiry = userConfig.classicCardExpiry,
        classicCardCvc = userConfig.classicCardCvc,
        archivedAlgPosteSms = archivedSms,
        classicCardBankStyle = userConfig.classicCardBankStyle,
        visaCardProvider = userConfig.visaCardProvider,
        visaCardHolderName = userConfig.visaCardHolderName,
        visaCardNumber = userConfig.visaCardNumber,
        visaCardExpiry = userConfig.visaCardExpiry,
        visaCardCvc = userConfig.visaCardCvc,
        visaCardBalance = userConfig.visaCardBalance,
        thirdCardEnabled = userConfig.thirdCardEnabled,
        thirdCardProvider = userConfig.thirdCardProvider,
        thirdCardHolderName = userConfig.thirdCardHolderName,
        thirdCardNumber = userConfig.thirdCardNumber,
        thirdCardExpiry = userConfig.thirdCardExpiry,
        thirdCardCvc = userConfig.thirdCardCvc,
        thirdCardBalance = userConfig.thirdCardBalance,
        vaultKeysJson = userConfig.vaultKeysJson,
        ccpAccountsJson = userConfig.ccpAccountsJson,
        savingsWalletBalance = userConfig.savingsWalletBalance,
        savingsExternalBalance = userConfig.savingsExternalBalance,
        savingsGoalAmount = userConfig.savingsGoalAmount,
        savingsHistoryJson = userConfig.savingsHistoryJson,
        includeAssetsInSavingsTotal = userConfig.includeAssetsInSavingsTotal,
        goldAssetHoldingsJson = userConfig.goldAssetHoldingsJson,
        binanceHoldingsJson = userConfig.binanceHoldingsJson,
        cardHubOrderJson = userConfig.cardHubOrderJson,
        localUsername = userConfig.localUsername,
        localWilayaCode = userConfig.localWilayaCode,
        localWilayaName = userConfig.localWilayaName,
        localCommuneName = userConfig.localCommuneName,
        amoledBlackEnabled = userConfig.amoledBlackEnabled,
        glassIntensity = userConfig.glassIntensity,
        cornerStyle = userConfig.cornerStyle,
        fontStylePreference = userConfig.fontStylePreference,
        tabularNumbersEnabled = userConfig.tabularNumbersEnabled,
        layoutDensity = userConfig.layoutDensity,
        reduceMotionEnabled = userConfig.reduceMotionEnabled,
        powerSavingModeEnabled = userConfig.powerSavingModeEnabled,
        hapticFeedbackEnabled = userConfig.hapticFeedbackEnabled,
        stealthOnLaunch = userConfig.stealthOnLaunch,
        breathingGlowEnabled = userConfig.breathingGlowEnabled,
        liquidGlassLabEnabled = userConfig.liquidGlassLabEnabled,
        liquidGlassCornerRadiusDp = userConfig.liquidGlassCornerRadiusDp,
        liquidGlassBlurRadiusDp = userConfig.liquidGlassBlurRadiusDp,
        liquidGlassRefractionStrength = userConfig.liquidGlassRefractionStrength,
        liquidGlassEdgeFalloff = userConfig.liquidGlassEdgeFalloff,
        liquidGlassLensZoom = userConfig.liquidGlassLensZoom,
        liquidGlassRefractionCurve = userConfig.liquidGlassRefractionCurve,
        liquidGlassChromaticDispersion = userConfig.liquidGlassChromaticDispersion,
        liquidGlassSpecularStrength = userConfig.liquidGlassSpecularStrength,
        liquidGlassTintAlpha = userConfig.liquidGlassTintAlpha,
        liquidGlassAccentGlowAlpha = userConfig.liquidGlassAccentGlowAlpha
    )

    val output = if (usePassphraseEncryption) {
        withContext(Dispatchers.Default) {
            val fullJson = payload.toJsonString(includeSensitiveCardFields = true)
            VaultCryptoManager.encryptBackupWithPassphrase(fullJson, passphrase)
        }
    } else {
        payload.toJsonString(includeSensitiveCardFields = false)
    }

    prefsManager.updateSettings(commitSync = true) {
        it.copy(lastBackupTimestamp = System.currentTimeMillis())
    }
    return output
}

suspend fun VaultixViewModel.restoreFromBackupWithOutcome(
    rawContent: String,
    passphrase: String = ""
): BackupRestoreOutcome {
    val plainJson = if (VaultCryptoManager.isEncryptedBackupEnvelope(rawContent)) {
        if (passphrase.isBlank()) return BackupRestoreOutcome.WRONG_PASSWORD_OR_TAMPERED
        val decrypted = withContext(Dispatchers.Default) {
            VaultCryptoManager.decryptBackupWithPassphrase(rawContent, passphrase)
        } ?: return BackupRestoreOutcome.WRONG_PASSWORD_OR_TAMPERED
        decrypted
    } else {
        rawContent
    }

    val payload = BackupPayload.fromJsonString(plainJson)
        ?: return BackupRestoreOutcome.INVALID_FORMAT

    activeDatabase().withTransaction {
        activeDao().clearAllTransactions()
        activeDao().clearAllDebts()

        activeDao().insertTransactions(payload.transactions)
        activeDao().insertDebts(payload.debts)
        if (payload.archivedAlgPosteSms.isNotEmpty()) {
            // Merge into permanent archive without deleting existing permanent SMS records
            activeDao().insertArchivedSmsIfMissing(payload.archivedAlgPosteSms)
        }
    }

    prefsManager.updateSettings(commitSync = true) {
        it.copy(
            salaryAmount = payload.salaryAmount,
            salaryPayday = payload.salaryPayday,
            salaryEmployer = payload.salaryEmployer,
            classicCardBankStyle = payload.classicCardBankStyle.ifBlank { it.classicCardBankStyle },
            classicCardHolderName = payload.classicCardHolderName,
            classicCardNumber = payload.classicCardNumber.ifBlank { it.classicCardNumber },
            classicCardExpiry = payload.classicCardExpiry,
            classicCardCvc = payload.classicCardCvc.ifBlank { it.classicCardCvc },
            visaCardProvider = payload.visaCardProvider.ifBlank { it.visaCardProvider },
            visaCardHolderName = payload.visaCardHolderName.ifBlank { it.visaCardHolderName },
            visaCardNumber = payload.visaCardNumber.ifBlank { it.visaCardNumber },
            visaCardExpiry = payload.visaCardExpiry.ifBlank { it.visaCardExpiry },
            visaCardCvc = payload.visaCardCvc.ifBlank { it.visaCardCvc },
            visaCardBalance = payload.visaCardBalance ?: it.visaCardBalance,
            thirdCardEnabled = payload.thirdCardEnabled || it.thirdCardEnabled,
            thirdCardProvider = payload.thirdCardProvider.ifBlank { it.thirdCardProvider },
            thirdCardHolderName = payload.thirdCardHolderName.ifBlank { it.thirdCardHolderName },
            thirdCardNumber = payload.thirdCardNumber.ifBlank { it.thirdCardNumber },
            thirdCardExpiry = payload.thirdCardExpiry.ifBlank { it.thirdCardExpiry },
            thirdCardCvc = payload.thirdCardCvc.ifBlank { it.thirdCardCvc },
            thirdCardBalance = payload.thirdCardBalance ?: it.thirdCardBalance,
            vaultKeysJson = if (payload.vaultKeysJson != "[]" && payload.vaultKeysJson.isNotBlank()) payload.vaultKeysJson else it.vaultKeysJson,
            ccpAccountsJson = if (payload.ccpAccountsJson != "[]" && payload.ccpAccountsJson.isNotBlank()) payload.ccpAccountsJson else it.ccpAccountsJson,
            savingsWalletBalance = payload.savingsWalletBalance ?: it.savingsWalletBalance,
            savingsExternalBalance = payload.savingsExternalBalance ?: it.savingsExternalBalance,
            savingsGoalAmount = payload.savingsGoalAmount ?: it.savingsGoalAmount,
            savingsHistoryJson = payload.savingsHistoryJson?.ifBlank { null } ?: it.savingsHistoryJson,
            includeAssetsInSavingsTotal = payload.includeAssetsInSavingsTotal ?: it.includeAssetsInSavingsTotal,
            goldAssetHoldingsJson = payload.goldAssetHoldingsJson?.ifBlank { null } ?: it.goldAssetHoldingsJson,
            binanceHoldingsJson = payload.binanceHoldingsJson?.ifBlank { null } ?: it.binanceHoldingsJson,
            cardHubOrderJson = payload.cardHubOrderJson?.ifBlank { null } ?: it.cardHubOrderJson,
            localUsername = payload.localUsername?.ifBlank { null } ?: it.localUsername,
            localWilayaCode = payload.localWilayaCode?.ifBlank { null } ?: it.localWilayaCode,
            localWilayaName = payload.localWilayaName?.ifBlank { null } ?: it.localWilayaName,
            localCommuneName = payload.localCommuneName?.ifBlank { null } ?: it.localCommuneName,
            amoledBlackEnabled = payload.amoledBlackEnabled ?: it.amoledBlackEnabled,
            glassIntensity = payload.glassIntensity ?: it.glassIntensity,
            cornerStyle = payload.cornerStyle ?: it.cornerStyle,
            fontStylePreference = payload.fontStylePreference ?: it.fontStylePreference,
            tabularNumbersEnabled = payload.tabularNumbersEnabled ?: it.tabularNumbersEnabled,
            layoutDensity = payload.layoutDensity ?: it.layoutDensity,
            reduceMotionEnabled = payload.reduceMotionEnabled ?: it.reduceMotionEnabled,
            powerSavingModeEnabled = payload.powerSavingModeEnabled ?: it.powerSavingModeEnabled,
            hapticFeedbackEnabled = payload.hapticFeedbackEnabled ?: it.hapticFeedbackEnabled,
            stealthOnLaunch = payload.stealthOnLaunch ?: it.stealthOnLaunch,
            breathingGlowEnabled = payload.breathingGlowEnabled ?: it.breathingGlowEnabled,
            liquidGlassLabEnabled = payload.liquidGlassLabEnabled ?: it.liquidGlassLabEnabled,
            liquidGlassCornerRadiusDp = payload.liquidGlassCornerRadiusDp ?: it.liquidGlassCornerRadiusDp,
            liquidGlassBlurRadiusDp = payload.liquidGlassBlurRadiusDp ?: it.liquidGlassBlurRadiusDp,
            liquidGlassRefractionStrength = payload.liquidGlassRefractionStrength ?: it.liquidGlassRefractionStrength,
            liquidGlassEdgeFalloff = payload.liquidGlassEdgeFalloff ?: it.liquidGlassEdgeFalloff,
            liquidGlassLensZoom = payload.liquidGlassLensZoom ?: it.liquidGlassLensZoom,
            liquidGlassRefractionCurve = payload.liquidGlassRefractionCurve ?: it.liquidGlassRefractionCurve,
            liquidGlassChromaticDispersion = payload.liquidGlassChromaticDispersion ?: it.liquidGlassChromaticDispersion,
            liquidGlassSpecularStrength = payload.liquidGlassSpecularStrength ?: it.liquidGlassSpecularStrength,
            liquidGlassTintAlpha = payload.liquidGlassTintAlpha ?: it.liquidGlassTintAlpha,
            liquidGlassAccentGlowAlpha = payload.liquidGlassAccentGlowAlpha ?: it.liquidGlassAccentGlowAlpha,
            lastBackupTimestamp = System.currentTimeMillis()
        )
    }
    reanalyzePermanentSmsArchive(showFeedback = false)
    triggerRealtimeCloudSync()
    val isAr = settings.value.language == "ar"
    _toastEvent.emit(
        if (isAr) "تمت استعادة ${payload.transactions.size} معاملة و ${payload.debts.size} ديون"
        else "Restored ${payload.transactions.size} transactions and ${payload.debts.size} debts"
    )
    return BackupRestoreOutcome.SUCCESS
}


// In-App GitHub Releases Optional Update & Silent Auto-Download + Auto-Retry Actions
fun VaultixViewModel.checkForUpdates(manual: Boolean = true) {
    if (manual) {
        dismissedUpdateVersionTag = null
    }

    lastUpdateCheckElapsedMillis = System.currentTimeMillis()
    viewModelScope.launch {
        val currentState = _updateUiState.value
        val hasOngoingOrReadyUpdate = when (currentState) {
            is AppUpdateUiState.Downloading -> true
            is AppUpdateUiState.ReadyToInstall -> true
            is AppUpdateUiState.Error -> currentState.release != null && downloadJob?.isActive == true
            else -> false
        }

        if (manual) {
            _showUpdateDialog.value = true
            if (hasOngoingOrReadyUpdate) {
                return@launch
            }
            _updateUiState.value = AppUpdateUiState.Checking
        }

        val result = AppUpdateManager.fetchLatestRelease()
        result.onSuccess { release ->
            val isNewer = compareVersionTags(release.versionName, APP_VERSION) > 0
            if (isNewer) {
                val existing = _updateUiState.value
                val sameTagActive = (
                    (existing is AppUpdateUiState.Downloading && existing.release.tagName == release.tagName) ||
                        (existing is AppUpdateUiState.ReadyToInstall && existing.release.tagName == release.tagName) ||
                        (existing is AppUpdateUiState.Error && existing.release?.tagName == release.tagName && downloadJob?.isActive == true)
                    )
                if (sameTagActive) {
                    return@onSuccess
                }

                val alreadyDownloadedApk = AppUpdateManager.findReadyUpdateApk(getApplication<Application>(), release)
                if (alreadyDownloadedApk != null) {
                    downloadJob?.cancel()
                    downloadJob = null
                    activeDownloadTag = null
                    _updateUiState.value = AppUpdateUiState.ReadyToInstall(release, alreadyDownloadedApk)
                } else {
                    _updateUiState.value = AppUpdateUiState.Available(release)
                    if (!release.apkDownloadUrl.isNullOrBlank()) {
                        startUpdateDownload(releaseOverride = release, forceRestart = false)
                    }
                }
                // Automatic background checks stay silent — the luxurious top-bar arrow appears without popping a dialog.
                if (manual) {
                    _showUpdateDialog.value = true
                }
            } else if (manual) {
                _updateUiState.value = AppUpdateUiState.UpToDate(APP_VERSION)
                _showUpdateDialog.value = true
            }
        }.onFailure { err ->
            if (manual) {
                val isAr = settings.value.language == "ar"
                val msg = err.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: if (isAr) "تعذر الاتصال بجيت هب" else "Unable to reach GitHub"
                _updateUiState.value = AppUpdateUiState.Error(msg)
                _showUpdateDialog.value = true
            }
        }
    }
}

fun VaultixViewModel.checkForUpdatesIfDueOnResume() {
    val now = System.currentTimeMillis()
    if (now - lastUpdateCheckElapsedMillis >= 5 * 60 * 1000L) {
        checkForUpdates(manual = false)
    }
}

fun VaultixViewModel.openUpdateDialogFromIndicator() {
    val current = _updateUiState.value
    _showUpdateDialog.value = true
    when (current) {
        is AppUpdateUiState.Available -> {
            if (!current.release.apkDownloadUrl.isNullOrBlank() && downloadJob?.isActive != true) {
                startUpdateDownload(releaseOverride = current.release, forceRestart = false)
            }
        }
        is AppUpdateUiState.Error -> {
            val rel = current.release
            if (rel != null && !rel.apkDownloadUrl.isNullOrBlank() && downloadJob?.isActive != true) {
                startUpdateDownload(releaseOverride = rel, forceRestart = true)
            }
        }
        else -> Unit
    }
}

fun VaultixViewModel.startUpdateDownload(
    releaseOverride: GitHubReleaseInfo? = null,
    forceRestart: Boolean = true
) {
    val release = releaseOverride ?: when (val current = _updateUiState.value) {
        is AppUpdateUiState.Available -> current.release
        is AppUpdateUiState.Error -> current.release
        else -> null
    } ?: run {
        checkForUpdates(manual = true)
        return
    }

    if (release.apkDownloadUrl.isNullOrBlank()) {
        val isAr = settings.value.language == "ar"
        val msg = if (isAr) {
            "ملف التحديث غير مرفق بعد في هذا الإصدار. أعد المحاولة بعد قليل."
        } else {
            "No downloadable APK asset is available for this release yet."
        }
        _updateUiState.value = AppUpdateUiState.Error(msg, release, isRetrying = false)
        return
    }

    if (!forceRestart && downloadJob?.isActive == true && activeDownloadTag == release.tagName) {
        return
    }

    downloadJob?.cancel()
    activeDownloadTag = release.tagName
    downloadJob = viewModelScope.launch {
        val appCtx = getApplication<Application>()
        var attempt = 0
        while (isActive) {
            val cachedValidApk = AppUpdateManager.findReadyUpdateApk(appCtx, release)
            if (cachedValidApk != null) {
                _updateUiState.value = AppUpdateUiState.ReadyToInstall(release, cachedValidApk)
                break
            }

            var completed = false
            var failedMessage: String? = null
            _updateUiState.value = AppUpdateUiState.Downloading(release, 0L, release.apkSizeBytes)

            AppUpdateManager.downloadApk(appCtx, release).collect { dlState ->
                when (dlState) {
                    is DownloadState.Progress -> {
                        _updateUiState.value = AppUpdateUiState.Downloading(
                            release = release,
                            bytesDownloaded = dlState.bytesDownloaded,
                            totalBytes = dlState.totalBytes
                        )
                    }
                    is DownloadState.Completed -> {
                        completed = true
                        _updateUiState.value = AppUpdateUiState.ReadyToInstall(
                            release = release,
                            apkFile = dlState.file
                        )
                    }
                    is DownloadState.Failed -> {
                        failedMessage = dlState.errorMessage
                    }
                }
            }

            if (completed) break

            attempt++
            val isAr = settings.value.language == "ar"
            val detail = failedMessage?.takeIf { it.isNotBlank() }
            val retryMsg = if (isAr) {
                "تعذر إكمال التحميل، سيتم إعادة المحاولة تلقائياً..."
            } else {
                if (detail != null) "Download failed ($detail). Retrying automatically..."
                else "Download failed. Retrying automatically..."
            }
            _updateUiState.value = AppUpdateUiState.Error(
                message = retryMsg,
                release = release,
                isRetrying = true
            )
            delay(AppUpdateManager.computeRetryBackoffMillis(attempt))
        }
        activeDownloadTag = null
    }
}

fun VaultixViewModel.reportInstallPermissionUnavailable() {
    val currentRelease = when (val current = _updateUiState.value) {
        is AppUpdateUiState.ReadyToInstall -> current.release
        is AppUpdateUiState.Error -> current.release
        else -> null
    }
    val isAr = settings.value.language == "ar"
    val msg = if (isAr) {
        "يرجى تفعيل إذن تثبيت التطبيقات من مصادر غير معروفة من إعدادات الجهاز."
    } else {
        "Please enable 'Install unknown apps' permission in device settings."
    }
    _updateUiState.value = AppUpdateUiState.Error(msg, currentRelease, isRetrying = false)
}

fun VaultixViewModel.installReadyUpdate(launcherContext: Context = getApplication<Application>()): Boolean {
    val current = _updateUiState.value as? AppUpdateUiState.ReadyToInstall ?: return false
    val launched = AppUpdateManager.installApk(launcherContext, current.apkFile)
    if (!launched) {
        val isAr = settings.value.language == "ar"
        val msg = if (isAr) {
            "تعذر تشغيل مثبت التحديثات على جهازك. يرجى إعادة المحاولة."
        } else {
            "Could not launch the package installer. Please try again."
        }
        _updateUiState.value = AppUpdateUiState.Error(msg, current.release, isRetrying = false)
    }
    return launched
}

fun VaultixViewModel.dismissUpdateDialog() {
    val releaseTag = when (val current = _updateUiState.value) {
        is AppUpdateUiState.Available -> current.release.tagName
        is AppUpdateUiState.Downloading -> current.release.tagName
        is AppUpdateUiState.ReadyToInstall -> current.release.tagName
        is AppUpdateUiState.Error -> current.release?.tagName
        else -> null
    }
    if (!releaseTag.isNullOrBlank()) {
        dismissedUpdateVersionTag = releaseTag
    }
    _showUpdateDialog.value = false
}

// First-Launch Luxury Permissions Onboarding
fun VaultixViewModel.completePermissionsOnboarding(enableSmsSyncIfGranted: Boolean = true) {
    val smsGranted = AlgPosteSmsInboxScanner.hasSmsPermissions(getApplication<Application>())
    prefsManager.updateSettings(commitSync = true) {
        it.copy(
            hasCompletedPermissionsOnboarding = true,
            baridiMobSmsSyncEnabled = if (enableSmsSyncIfGranted && smsGranted) true else it.baridiMobSmsSyncEnabled
        )
    }
    if (smsGranted) {
        if (enableSmsSyncIfGranted) {
            scanAlgPosteSmsInbox(getApplication<Application>(), showFeedback = false)
        } else {
            refreshCurrentBalanceOnlyFromInbox(getApplication<Application>(), showFeedback = false)
        }
    }
}


