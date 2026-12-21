package com.example.ui.screens

import android.content.Context
import androidx.compose.runtime.Composable
import com.example.cloud.CloudSyncUiState
import com.example.cloud.GoogleAuthUiState
import com.example.cloud.GoogleDriveAutoBackupConfig
import com.example.data.UserSettings
import com.example.ui.i18n.AppStrings
import com.example.telemetry.DeveloperConsoleUiState
import com.example.viewmodel.*

internal val MAIN_APP_SETTINGS_CATEGORY_ROUTES = setOf(
    "settings_account",
    "settings_authorisation",
    "settings_appearance",
    "settings_security",
    "settings_language",
    "settings_developer",
    "settings_developer_console",
    "settings_web_version"
)

internal val MAIN_APP_ALL_SETTINGS_ROUTES = MAIN_APP_SETTINGS_CATEGORY_ROUTES + setOf(
    "theme_engine",
    "liquid_glass_demo",
    "access_permissions",
    "settings_backups_restore"
)

@Composable
internal fun MainAppSettingsRouteContent(
    route: String,
    viewModel: VaultixViewModel,
    context: Context,
    userSettings: UserSettings,
    googleAuthState: GoogleAuthUiState,
    cloudSyncState: CloudSyncUiState,
    lastCloudSyncMillis: Long,
    recordsCount: Int,
    isSigningOutWithCloudSync: Boolean,
    googleDriveConfig: GoogleDriveAutoBackupConfig,
    developerConsoleState: DeveloperConsoleUiState,
    navigateSettingsSubRoute: (String) -> Unit,
    onOpenInstallUnknownAppsSettings: (String) -> Unit,
    onReplayOnboardingWizard: () -> Unit,
    onAfterSignOut: () -> Unit = {}
) {
    when (route) {
        "access_permissions" -> AccessPermissionsScreen(
            userSettings = userSettings,
            onRequestInstallSourcesSettings = {
                onOpenInstallUnknownAppsSettings("permissions_settings")
            },
            onToggleBaridiMobSmsSync = { enabled ->
                viewModel.setBaridiMobSmsSyncEnabled(enabled)
            },
            onToggleBiometric = { enabled ->
                viewModel.setBiometricEnabled(enabled)
            },
            onReplayOnboardingWizard = onReplayOnboardingWizard
        )
        "settings_account" -> AccountSettingsScreen(
            userSettings = userSettings,
            googleAuthState = googleAuthState,
            cloudSyncState = cloudSyncState,
            lastCloudSyncMillis = lastCloudSyncMillis,
            recordsCount = recordsCount,
            isSigningOutWithCloudSync = isSigningOutWithCloudSync,
            googleDriveConfig = googleDriveConfig,
            onGoogleSignIn = { viewModel.signInWithGoogle(context) },
            onCloudSyncNow = { viewModel.syncNowWithCloud(showFeedback = true) },
            onOpenBackupRestore = { navigateSettingsSubRoute("settings_backups_restore") },
            onSignOutToAuthScreen = { onDone ->
                viewModel.signOutToAuthScreen {
                    onAfterSignOut()
                    onDone()
                }
            },
            onUpdateAccountProfile = { firstName, lastName, username, pickedPhotoUri, removeCustomPhoto ->
                viewModel.updateAccountProfile(
                    firstName = firstName,
                    lastName = lastName,
                    username = username,
                    pickedPhotoUri = pickedPhotoUri,
                    removeCustomPhoto = removeCustomPhoto
                )
            },
            onBeforeExternalFlow = { viewModel.suppressNextAutoLockForExternalFlow() }
        )
        "settings_backups_restore" -> BackupRestoreScreen(
            lastBackupTimestamp = userSettings.lastBackupTimestamp,
            requireStepUpAuth = userSettings.biometricEnabled,
            googleAuthState = googleAuthState,
            googleDriveConfig = googleDriveConfig,
            onSelectSyncAccountEmail = { email ->
                viewModel.setGoogleDriveSyncAccountEmail(email)
            },
            onAuthorizeGoogleDrive = { emailOverride ->
                viewModel.checkOrAuthorizeGoogleDrive(emailOverride)
            },
            onHandleGoogleDriveConsentResult = { data ->
                viewModel.handleGoogleDriveConsentResult(data)
            },
            onToggleAutoDriveBackup = { enabled ->
                viewModel.setGoogleDriveAutoBackupEnabled(enabled)
            },
            onSelectAutoDriveIntervalHours = { hours ->
                viewModel.setGoogleDriveAutoBackupIntervalHours(hours)
            },
            onToggleAutoDriveWifiOnly = { wifiOnly ->
                viewModel.setGoogleDriveAutoBackupWifiOnly(wifiOnly)
            },
            onBackupNowToGoogleDrive = { token, passphrase ->
                viewModel.backupNowToGoogleDrive(token, passphrase)
            },
            onListGoogleDriveBackups = { token ->
                viewModel.listGoogleDriveBackups(token)
            },
            onDownloadGoogleDriveBackup = { token, fileId ->
                viewModel.downloadGoogleDriveBackup(token, fileId)
            },
            onRestoreBackup = { raw, passphrase ->
                viewModel.restoreFromBackupWithOutcome(raw, passphrase)
            },
            onBeforeExternalFlow = { viewModel.suppressNextAutoLockForExternalFlow() }
        )
        "settings_authorisation" -> AuthorisationSettingsScreen(
            onOpenAccessPermissions = { navigateSettingsSubRoute("access_permissions") }
        )
        "settings_appearance" -> AppearanceSettingsScreen(
            userSettings = userSettings,
            onToggleLiquidGlassLab = { enabled ->
                viewModel.setLiquidGlassLabEnabled(enabled)
            },
            onToggleBreathingGlow = { enabled ->
                viewModel.setBreathingGlowEnabled(enabled)
            },
            onOpenThemeEngine = { navigateSettingsSubRoute("theme_engine") },
            onOpenLiquidGlassDemo = { navigateSettingsSubRoute("liquid_glass_demo") },
            onSelectThemeMode = { mode ->
                viewModel.setThemeMode(mode)
            },
            onToggleAmoledBlack = { enabled ->
                viewModel.setAmoledBlackEnabled(enabled)
            },
            onSelectGlassIntensity = { intensity ->
                viewModel.setGlassIntensity(intensity)
            },
            onSelectCornerStyle = { style ->
                viewModel.setCornerStyle(style)
            },
            onSelectFontStyle = { fontStyle ->
                viewModel.setFontStylePreference(fontStyle)
            },
            onToggleTabularNumbers = { enabled ->
                viewModel.setTabularNumbersEnabled(enabled)
            },
            onSelectLayoutDensity = { density ->
                viewModel.setLayoutDensity(density)
            },
            onToggleReduceMotion = { enabled ->
                viewModel.setReduceMotionEnabled(enabled)
            },
            onTogglePowerSaving = { enabled ->
                viewModel.setPowerSavingModeEnabled(enabled)
            },
            onToggleHapticFeedback = { enabled ->
                viewModel.setHapticFeedbackEnabled(enabled)
            },
            onToggleStealthOnLaunch = { enabled ->
                viewModel.setStealthOnLaunch(enabled)
            },
            onResetAppearanceDefaults = {
                viewModel.resetAppearanceSettings()
            }
        )
        "settings_security" -> SecuritySettingsScreen(
            userSettings = userSettings,
            onToggleScreenshotProtection = { enabled ->
                viewModel.setScreenshotProtectionEnabled(enabled)
            },
            onToggleBiometric = { enabled ->
                viewModel.setBiometricEnabled(enabled)
            },
            onSelectAutoLockTimeoutSeconds = { seconds ->
                viewModel.setAutoLockTimeoutSeconds(seconds)
            }
        )
        "settings_language" -> LanguageSettingsScreen(
            currentLanguage = userSettings.language,
            onSelectLanguage = { lang ->
                viewModel.setLanguage(lang)
            }
        )
        "settings_developer" -> DeveloperSettingsScreen(
            onBeforeExternalFlow = { viewModel.suppressNextAutoLockForExternalFlow() }
        )
        "settings_developer_console" -> DeveloperConsoleScreen(
            uiState = developerConsoleState,
            onRefresh = { viewModel.refreshDeveloperConsole() },
            onUpdateReportStatus = { id, status -> viewModel.setErrorReportStatus(id, status) },
            onDeleteReport = { id -> viewModel.deleteErrorReport(id) },
            onClearResolvedReports = { viewModel.clearResolvedErrorReports() },
            onUpdateDeveloperEmail = { newEmail, confirmEmail ->
                viewModel.updateDeveloperEmail(newEmail, confirmEmail)
            }
        )
        "settings_web_version" -> WebVersionScreen(
            googleAuthState = googleAuthState,
            requireStepUpAuth = userSettings.biometricEnabled,
            onGoogleSignIn = { viewModel.signInWithGoogle(context) },
            onCheckSyncPinStatus = { viewModel.checkWebSyncPinStatus() },
            onUpdateSyncPin = { newPin -> viewModel.updateWebSyncPin(newPin) },
            onBeforeExternalFlow = { viewModel.suppressNextAutoLockForExternalFlow() }
        )
        "theme_engine" -> ThemeEngineScreen(
            currentDesignStyle = userSettings.designStyle,
            currentThemeMode = userSettings.themeMode,
            onSelectDesignStyle = { style ->
                viewModel.setDesignStyle(style)
            },
            onSelectThemeMode = { mode ->
                viewModel.setThemeMode(mode)
            }
        )
        "liquid_glass_demo" -> LiquidGlassDemoScreen(
            isLabActive = userSettings.liquidGlassLabEnabled,
            onToggleLabActive = { enabled ->
                viewModel.setLiquidGlassLabEnabled(enabled)
            },
            initialCornerRadiusDp = userSettings.liquidGlassCornerRadiusDp,
            initialBlurRadiusDp = userSettings.liquidGlassBlurRadiusDp,
            initialRefractionStrength = userSettings.liquidGlassRefractionStrength,
            initialEdgeFalloff = userSettings.liquidGlassEdgeFalloff,
            initialLensZoom = userSettings.liquidGlassLensZoom,
            initialRefractionCurve = userSettings.liquidGlassRefractionCurve,
            initialChromaticDispersion = userSettings.liquidGlassChromaticDispersion,
            initialSpecularStrength = userSettings.liquidGlassSpecularStrength,
            initialTintAlpha = userSettings.liquidGlassTintAlpha,
            initialAccentGlowAlpha = userSettings.liquidGlassAccentGlowAlpha,
            onOpticsChanged = { c, b, r, ef, lz, rc, cd, sp, ta, ag ->
                viewModel.updateLiquidGlassLabOptics(
                    cornerRadiusDp = c,
                    blurRadiusDp = b,
                    refractionStrength = r,
                    edgeFalloff = ef,
                    lensZoom = lz,
                    refractionCurve = rc,
                    chromaticDispersion = cd,
                    specularStrength = sp,
                    tintAlpha = ta,
                    accentGlowAlpha = ag,
                    commitSync = false
                )
            },
            onCommitOptics = { c, b, r, ef, lz, rc, cd, sp, ta, ag ->
                viewModel.updateLiquidGlassLabOptics(
                    cornerRadiusDp = c,
                    blurRadiusDp = b,
                    refractionStrength = r,
                    edgeFalloff = ef,
                    lensZoom = lz,
                    refractionCurve = rc,
                    chromaticDispersion = cd,
                    specularStrength = sp,
                    tintAlpha = ta,
                    accentGlowAlpha = ag,
                    commitSync = true
                )
            },
            onResetOptics = {
                viewModel.resetLiquidGlassLabOptics()
            }
        )
    }
}

@Composable
internal fun resolveMainAppTopBarTitle(
    currentRoute: String,
    isArabic: Boolean,
    isEditingGold: Boolean
): String {
    val activeStrings = AppStrings.current
    return when (currentRoute) {
        "cards" -> activeStrings.cardsHubTitle
        "keys" -> if (isArabic) "المفاتيح" else "Keys"
        "ccps" -> if (isArabic) "الحسابات البريدية" else "CCP's"
        "square" -> if (isArabic) "السكوار" else "Square"
        "baridimob_sync" -> if (isArabic) "مزامنة بريدي موب" else "BaridiMob SMS Sync"
        "settings_account" -> if (isArabic) "الحساب والسحابة" else "Account & Cloud"
        "settings_backups_restore" -> activeStrings.backupDriveTitle
        "settings_authorisation" -> if (isArabic) "التراخيص (Authorisation)" else "Authorisation"
        "settings_appearance" -> if (isArabic) "المظهر (Appearance)" else "Appearance"
        "settings_security" -> if (isArabic) "الأمان (Security)" else "Security"
        "settings_language" -> if (isArabic) "اللغة (Language)" else "Language"
        "settings_developer" -> if (isArabic) "المطور" else "Developer"
        "settings_developer_console" -> "The Developer Console"
        "settings_web_version" -> "Web Version"
        "access_permissions" -> if (isArabic) "صلاحيات الوصول" else "Access Permissions"
        "theme_engine" -> if (isArabic) "محرك الثيمات" else "Theme Engine"
        "liquid_glass_demo" -> if (isArabic) "مختبر الزجاج السائل" else "Liquid Glass Lab"
        "dashboard_details" -> if (isArabic) "لوحة التحكم" else "Dashboard"
        "visa_coming_soon" -> activeStrings.visaCardTitle
        "binance_wallet" -> if (isArabic) "محفظة بينانس" else "Binance Wallet"
        "income" -> activeStrings.navIncome
        "expenses" -> activeStrings.navExpenses
        "debts" -> activeStrings.navDebts
        "insights" -> if (isArabic) "الأصول والادخار" else "Assets & Saving"
        "assets_vault" -> if (isArabic) "إدارة الأصول" else "Manage Assets"
        "gold_asset_editor" -> if (isEditingGold) {
            if (isArabic) "تعديل رصيد الذهب" else "Edit Gold"
        } else {
            if (isArabic) "إضافة ذهب" else "Add Gold"
        }
        else -> com.example.ui.i18n.APP_NAME
    }
}
