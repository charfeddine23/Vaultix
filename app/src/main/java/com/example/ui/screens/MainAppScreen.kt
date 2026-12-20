package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import kotlin.math.roundToInt
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveLayoutInfo
import com.example.ui.theme.adaptiveContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.example.data.CcpAccountEntry
import com.example.data.DebtType
import com.example.data.HubVaultCodec
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.data.VaultAppPresets
import com.example.data.VaultDisplayStateStore
import com.example.data.VaultKeyEntry
import com.example.ui.components.AddDebtDialog
import com.example.ui.components.AddTransactionDialog
import com.example.ui.components.GlassBackground
import com.example.ui.components.LiquidGlassBackdropRecorder
import com.example.ui.components.LiquidGlassEdgeFadeOverlay
import com.example.ui.components.LocalEdgeFadeOuterPadding
import com.example.ui.components.LocalLiquidGlassBackdrop
import com.example.ui.components.SalarySchedulerDialog
import com.example.ui.components.ScreenshotProtectionDialog
import com.example.ui.components.SidebarDrawer
import com.example.ui.components.ModalBlurBackdropHost
import com.example.ui.components.rememberLiquidGlassBackdropState
import com.example.ui.components.rememberModalBlurController
import com.example.ui.i18n.APP_NAME
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.EnglishStrings
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalBreathingGlowEnabled
import com.example.ui.theme.LocalModalBlurController
import com.example.ui.theme.LocalScreenshotProtection
import com.example.ui.theme.ProvideOpaqueSettingsSurface
import com.example.viewmodel.AuthTransitionState
import com.example.viewmodel.VaultixViewModel
import kotlinx.coroutines.launch

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.sensor.RememberShakeDetector
import com.example.sms.AlgPosteSmsInboxScanner
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.PermissionsOnboardingDialog
import com.example.ui.i18n.LocalStealthMode
import com.example.update.AppUpdateManager
import com.example.update.AppUpdateUiState

val LocalVaultRealmKey = compositionLocalOf { "" }

private enum class AppRootStage {
    LOCKED,
    AWAITING_LOCK_GATE,
    AUTH_TRANSITION,
    AUTH_WELCOME,
    RESTORING_CLOUD,
    AUTHENTICATED_VAULT
}

@Composable
fun MainAppScreen(
    viewModel: VaultixViewModel,
    launchIntent: Intent? = null,
    onConsumeLaunchIntent: () -> Unit = {},
    onSystemStatusBarDarkIconsChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val userSettings by viewModel.settings.collectAsState()
    val isAppLocked by viewModel.isAppLocked.collectAsState()
    val isAwaitingUnknownCloudLockGate by viewModel.isAwaitingUnknownCloudLockGate.collectAsState()
    val googleAuthState by viewModel.googleAuthState.collectAsState()
    val savedAuthAccount by viewModel.savedAuthAccount.collectAsState()
    val authTransitionState by viewModel.authTransitionState.collectAsState()
    val isRestoringCloudSession by viewModel.isRestoringCloudSession.collectAsState()
    val isInitialCloudLaunchSyncPending by viewModel.isInitialCloudLaunchSyncPending.collectAsState()
    val activeVaultSessionKey by viewModel.activeVaultSessionKey.collectAsState()

    val isArabic = userSettings.language == "ar"
    val activeStrings = if (isArabic) ArabicStrings else EnglishStrings
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    val lifecycleOwner = LocalLifecycleOwner.current
    val isScreenshotProtected = userSettings.screenshotProtectionEnabled

    // Enforce FLAG_SECURE & Android Recents preview blocking across the entire app when enabled
    DisposableEffect(context, lifecycleOwner, isScreenshotProtected) {
        val activity = context.findHostActivity()
        var lastAppliedRecentsDisabled: Boolean? = null
        val applySecureWindowState: () -> Unit = {
            activity?.let { act ->
                val win = act.window
                if (win != null) {
                    val hasSecure = (win.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
                    if (isScreenshotProtected && !hasSecure) {
                        win.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    } else if (!isScreenshotProtected && hasSecure) {
                        win.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    lastAppliedRecentsDisabled != isScreenshotProtected &&
                    (isScreenshotProtected || lastAppliedRecentsDisabled != null)
                ) {
                    try {
                        act.setRecentsScreenshotEnabled(!isScreenshotProtected)
                        lastAppliedRecentsDisabled = isScreenshotProtected
                    } catch (_: Exception) {
                    }
                }
            }
        }
        applySecureWindowState()
        val windowObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START || event == Lifecycle.Event.ON_RESUME) {
                applySecureWindowState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(windowObserver)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(windowObserver)
        }
    }

    val rootStage = when {
        isAppLocked -> AppRootStage.LOCKED
        isAwaitingUnknownCloudLockGate -> AppRootStage.AWAITING_LOCK_GATE
        authTransitionState is AuthTransitionState.Active -> AppRootStage.AUTH_TRANSITION
        !userSettings.hasLocalAccount -> AppRootStage.AUTH_WELCOME
        isRestoringCloudSession -> AppRootStage.RESTORING_CLOUD
        else -> AppRootStage.AUTHENTICATED_VAULT
    }

    val rootGlassColors = LiquidGlassTheme.colors
    LaunchedEffect(rootStage, rootGlassColors.bgStart) {
        if (rootStage != AppRootStage.AUTHENTICATED_VAULT) {
            val useDarkIcons = when (rootStage) {
                AppRootStage.LOCKED,
                AppRootStage.AUTH_TRANSITION,
                AppRootStage.AUTH_WELCOME -> false
                AppRootStage.AWAITING_LOCK_GATE,
                AppRootStage.RESTORING_CLOUD -> rootGlassColors.bgStart.luminance() >= 0.5f
                AppRootStage.AUTHENTICATED_VAULT -> false
            }
            onSystemStatusBarDarkIconsChanged(useDarkIcons)
        }
    }

    val modalBlurController = rememberModalBlurController()

    CompositionLocalProvider(
        LocalStrings provides activeStrings,
        LocalLayoutDirection provides layoutDirection,
        LocalStealthMode provides userSettings.stealthMode,
        LocalBreathingGlowEnabled provides (userSettings.breathingGlowEnabled && !userSettings.powerSavingModeEnabled),
        LocalScreenshotProtection provides isScreenshotProtected,
        LocalModalBlurController provides modalBlurController
    ) {
        ModalBlurBackdropHost(
            controller = modalBlurController,
            modifier = Modifier.fillMaxSize()
        ) {
        val disableMotion = userSettings.reduceMotionEnabled || userSettings.powerSavingModeEnabled
        AnimatedContent(
            targetState = rootStage,
            transitionSpec = {
                if (disableMotion) {
                    fadeIn(tween(durationMillis = 0)).togetherWith(fadeOut(tween(durationMillis = 0)))
                } else {
                    (fadeIn(tween(durationMillis = 180, delayMillis = 80, easing = FastOutSlowInEasing)) +
                        scaleIn(initialScale = 0.99f, animationSpec = tween(durationMillis = 180, delayMillis = 80, easing = FastOutSlowInEasing)))
                        .togetherWith(
                            fadeOut(tween(durationMillis = 80, easing = FastOutSlowInEasing))
                        )
                }
            },
            label = "app_root_stage_transition"
        ) { stage ->
            when (stage) {
                AppRootStage.LOCKED -> {
                    LockScreen(
                        onBiometricUnlock = {
                            viewModel.unlockAppByBiometrics()
                        },
                        onFallbackDisableLock = {
                            viewModel.disableBiometricsAndUnlock()
                        }
                    )
                }
                AppRootStage.AWAITING_LOCK_GATE -> {
                    GlassBackground(modifier = Modifier.fillMaxSize()) {}
                }
                AppRootStage.AUTH_TRANSITION -> {
                    val activeTransition = authTransitionState as? AuthTransitionState.Active
                    if (activeTransition != null) {
                        AuthTransitionLuxuryScreen(
                            state = activeTransition,
                            isArabic = activeStrings is ArabicStrings
                        )
                    } else {
                        GlassBackground(modifier = Modifier.fillMaxSize()) {}
                    }
                }
                AppRootStage.AUTH_WELCOME -> {
                    LaunchedEffect(Unit) {
                        viewModel.attemptSilentGoogleSignIn(context)
                    }
                    val isAuthDarkTheme = when (userSettings.themeMode) {
                        "DARK" -> true
                        "LIGHT" -> false
                        else -> isSystemInDarkTheme()
                    }
                    AuthWelcomeScreen(
                        isArabic = activeStrings is ArabicStrings,
                        isDarkTheme = isAuthDarkTheme,
                        googleAuthState = googleAuthState,
                        savedAccount = savedAuthAccount,
                        onToggleLanguage = { lang -> viewModel.setLanguage(lang) },
                        onToggleTheme = {
                            viewModel.setThemeMode(if (isAuthDarkTheme) "LIGHT" else "DARK")
                        },
                        onGoogleSignIn = { viewModel.signInWithGoogle(context) },
                        onEmailSignIn = { email, password ->
                            viewModel.signInWithEmailAccount(context, email, password)
                        },
                        onEmailSignUp = { firstName, lastName, username, email, password ->
                            viewModel.signUpWithEmailAccount(context, firstName, lastName, username, email, password)
                        },
                        onSendPasswordReset = { email, onResult ->
                            viewModel.sendPasswordResetEmail(context, email, onResult)
                        },
                        onClearAuthError = { viewModel.clearAuthError() },
                        onContinueSignedInGoogle = { viewModel.continueWithSignedInGoogleAccount() },
                        onGoogleSignOut = { viewModel.signOutGoogleAccount(context, clearQuickResume = true) },
                        onCreateGuestAccount = { guestUsername ->
                            viewModel.activateLocalAccount(username = guestUsername)
                        }
                    )
                }
                AppRootStage.RESTORING_CLOUD -> {
                    CloudSessionRestoringScreen(isArabic = isArabic)
                }
                AppRootStage.AUTHENTICATED_VAULT -> {
                    androidx.compose.runtime.key(activeVaultSessionKey) {
                        AuthenticatedVaultContent(
                            viewModel = viewModel,
                            userSettings = userSettings,
                            googleAuthState = googleAuthState,
                            isArabic = isArabic,
                            layoutDirection = layoutDirection,
                            launchIntent = launchIntent,
                            onConsumeLaunchIntent = onConsumeLaunchIntent,
                            onSystemStatusBarDarkIconsChanged = onSystemStatusBarDarkIconsChanged
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun AuthenticatedVaultContent(
    viewModel: VaultixViewModel,
    userSettings: com.example.data.UserSettings,
    googleAuthState: com.example.cloud.GoogleAuthUiState,
    isArabic: Boolean,
    layoutDirection: LayoutDirection,
    launchIntent: Intent? = null,
    onConsumeLaunchIntent: () -> Unit = {},
    onSystemStatusBarDarkIconsChanged: (Boolean) -> Unit = {}
) {
    val activeStrings = AppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val lifecycleOwner = LocalLifecycleOwner.current

    val transactions by viewModel.allTransactions.collectAsState()
    val debts by viewModel.allDebts.collectAsState()
    val summary by viewModel.financialSummary.collectAsState()
    val updateUiState by viewModel.updateUiState.collectAsState()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsState()
    val pendingSmsSuggestions by viewModel.pendingSmsSuggestions.collectAsState()
    val detectedSmsTaxes by viewModel.detectedSmsTaxes.collectAsState()
    val detectedFailedSmsTransactions by viewModel.detectedFailedSmsTransactions.collectAsState()
    val conflictingFailedLedgerIds by viewModel.conflictingLedgerTransactionIdsByFailedId.collectAsState()
    val smsBalanceHistory by viewModel.smsBalanceHistory.collectAsState()
    val archivedAlgPosteSms by viewModel.archivedAlgPosteSms.collectAsState()
    val archiveStudyReport by viewModel.archiveStudyReport.collectAsState()
    val expandedKeyIds by viewModel.expandedKeyIds.collectAsState()
    val revealedKeyIds by viewModel.revealedKeyIds.collectAsState()
    val expandedCcpIds by viewModel.expandedCcpIds.collectAsState()
    val hiddenCcpIds by viewModel.hiddenCcpIds.collectAsState()
    val binanceHoldings by viewModel.binanceHoldings.collectAsState()
    val binancePrices by viewModel.binancePrices.collectAsState()
    val isRefreshingCryptoPrices by viewModel.isRefreshingCryptoPrices.collectAsState()
    val cryptoPriceError by viewModel.cryptoPriceError.collectAsState()
    val squareSnapshot by viewModel.squareSnapshot.collectAsState()
    val savingsHistory by viewModel.savingsHistory.collectAsState()
    val goldHoldings by viewModel.goldHoldings.collectAsState()
    val isRefreshingSquareMarket by viewModel.isRefreshingSquareMarket.collectAsState()
    val squareMarketError by viewModel.squareMarketError.collectAsState()
    val cloudSyncState by viewModel.cloudSyncState.collectAsState()
    val developerConsoleState by viewModel.developerConsoleState.collectAsState()
    val lastCloudSyncMillis by viewModel.lastCloudSyncMillis.collectAsState()
    val googleDriveConfig by viewModel.googleDriveConfig.collectAsState()
    val isInitialCloudLaunchSyncPending by viewModel.isInitialCloudLaunchSyncPending.collectAsState()
    val isSigningOutWithCloudSync by viewModel.isSigningOutWithCloudSync.collectAsState()
    val homeSyncState by viewModel.syncState.collectAsState()
    val isHomeSyncing by viewModel.isSyncing.collectAsState()
    val isHomeOnline by viewModel.isOnline.collectAsState()
    val isHomeSynced by viewModel.isSynced.collectAsState()
    val binancePortfolioTotalUsd = remember(binanceHoldings, binancePrices) {
        com.example.crypto.BinanceCryptoCatalog.calculatePortfolioTotalUsd(binanceHoldings, binancePrices)
    }

    var canInstallPackages by remember { mutableStateOf(false) }
    var pendingActionAfterInstallPerm by remember { mutableStateOf<String?>(null) }
    var forceShowPermissionsOnboarding by remember { mutableStateOf(false) }
    var allowOnboardingWindow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(450L)
        canInstallPackages = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            AppUpdateManager.canRequestPackageInstalls(context)
        }
        allowOnboardingWindow = true
    }

    DisposableEffect(lifecycleOwner, context, userSettings.baridiMobSmsSyncEnabled) {
        var isInitialResume = true
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                if (!context.isHostActivityChangingConfigurations()) {
                    viewModel.onAppBackgrounded()
                }
            } else if (event == Lifecycle.Event.ON_START) {
                viewModel.onAppForegrounded()
            } else if (event == Lifecycle.Event.ON_RESUME) {
                val allowed = AppUpdateManager.canRequestPackageInstalls(context)
                canInstallPackages = allowed
                if (allowed) {
                    when (pendingActionAfterInstallPerm) {
                        "download" -> {
                            pendingActionAfterInstallPerm = null
                            viewModel.startUpdateDownload()
                        }
                        "install" -> {
                            pendingActionAfterInstallPerm = null
                            viewModel.installReadyUpdate(context)
                        }
                        "onboarding", "permissions_settings" -> {
                            pendingActionAfterInstallPerm = null
                        }
                    }
                }
                if (isInitialResume) {
                    isInitialResume = false
                    return@LifecycleEventObserver
                }
                if (userSettings.hasCompletedPermissionsOnboarding && AlgPosteSmsInboxScanner.hasSmsPermissions(context)) {
                    if (userSettings.baridiMobSmsSyncEnabled) {
                        viewModel.scanAlgPosteSmsInbox(context, showFeedback = false)
                    } else {
                        viewModel.refreshCurrentBalanceOnlyFromInbox(context, showFeedback = false)
                    }
                }
                viewModel.checkForUpdatesIfDueOnResume()
                viewModel.refreshCryptoMarketPrices(force = false, showFeedback = false)
                viewModel.refreshSquareMarketData(force = false, showFeedback = false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val installPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val allowed = AppUpdateManager.canRequestPackageInstalls(context)
        canInstallPackages = allowed
        val pending = pendingActionAfterInstallPerm
        pendingActionAfterInstallPerm = null
        if (allowed) {
            when (pending) {
                "download" -> viewModel.startUpdateDownload()
                "install" -> if (updateUiState is AppUpdateUiState.ReadyToInstall) {
                    viewModel.installReadyUpdate(context)
                }
                else -> Unit
            }
        }
    }

    fun openInstallUnknownAppsSettings(pendingAction: String) {
        pendingActionAfterInstallPerm = pendingAction
        try {
            viewModel.suppressNextAutoLockForExternalFlow()
            installPermissionLauncher.launch(
                AppUpdateManager.buildManageUnknownAppSourcesIntent(context)
            )
        } catch (_: Exception) {
            pendingActionAfterInstallPerm = null
            if (pendingAction == "download" || pendingAction == "install") {
                viewModel.reportInstallPermissionUnavailable()
            }
        }
    }

    // Shake to Hide / Stealth Mode Sensor Listener (deferred slightly off Frame 1)
    var shakeDetectorReady by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(350L)
        shakeDetectorReady = true
    }
    RememberShakeDetector(enabled = shakeDetectorReady && !userSettings.powerSavingModeEnabled) {
        viewModel.toggleStealthMode()
    }

    LaunchedEffect(viewModel, context) {
        viewModel.toastEvent.collect { message ->
            if (message.isNotBlank()) {
                android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Active route & sub-containers persisted per session realm (Guest vs Cloud UID)
    val activeVaultRealmKey by viewModel.activeVaultSessionKey.collectAsState()
    val normalizedRealmKey = remember(activeVaultRealmKey) {
        VaultDisplayStateStore.normalizeRealmKey(activeVaultRealmKey).orEmpty()
    }
    var currentRoute by rememberSaveable(normalizedRealmKey) {
        mutableStateOf("cards")
    }
    var highlightedDebtId by rememberSaveable { mutableStateOf<Long?>(null) }
    var routeBeforeSettings by remember(normalizedRealmKey) {
        mutableStateOf(
            if (normalizedRealmKey.isNotEmpty()) {
                VaultDisplayStateStore.getRouteBeforeSettings(context, normalizedRealmKey)
            } else {
                "cards"
            }
        )
    }
    var activeVisaDetailsIsThirdCard by remember(normalizedRealmKey) {
        mutableStateOf(
            if (normalizedRealmKey.isNotEmpty()) {
                VaultDisplayStateStore.getActiveVisaIsThirdCard(context, normalizedRealmKey)
            } else {
                false
            }
        )
    }
    var restoredGoldHoldingId by remember(normalizedRealmKey) {
        mutableStateOf(
            if (normalizedRealmKey.isNotEmpty()) {
                VaultDisplayStateStore.getEditingGoldHoldingId(context, normalizedRealmKey)
            } else {
                null
            }
        )
    }
    var editingGoldHoldingForRoute by remember(normalizedRealmKey) {
        mutableStateOf<com.example.market.GoldAssetHolding?>(null)
    }

    LaunchedEffect(normalizedRealmKey, currentRoute, restoredGoldHoldingId, goldHoldings) {
        if (currentRoute == "gold_asset_editor" && editingGoldHoldingForRoute == null && !restoredGoldHoldingId.isNullOrBlank()) {
            editingGoldHoldingForRoute = goldHoldings.firstOrNull { it.id == restoredGoldHoldingId }
        }
    }
    LaunchedEffect(normalizedRealmKey, routeBeforeSettings) {
        if (normalizedRealmKey.isNotEmpty()) {
            VaultDisplayStateStore.setRouteBeforeSettings(context, normalizedRealmKey, routeBeforeSettings)
        }
    }
    LaunchedEffect(normalizedRealmKey, activeVisaDetailsIsThirdCard) {
        if (normalizedRealmKey.isNotEmpty()) {
            VaultDisplayStateStore.setActiveVisaIsThirdCard(context, normalizedRealmKey, activeVisaDetailsIsThirdCard)
        }
    }
    LaunchedEffect(normalizedRealmKey, restoredGoldHoldingId) {
        if (normalizedRealmKey.isNotEmpty()) {
            VaultDisplayStateStore.setEditingGoldHoldingId(context, normalizedRealmKey, restoredGoldHoldingId)
        }
    }

    LaunchedEffect(launchIntent) {
        val intent = launchIntent ?: return@LaunchedEffect
        val navTarget = intent.getStringExtra("NAVIGATE_TO")
        if (navTarget == "DEBTS") {
            val targetDebtId = intent.getLongExtra("HIGHLIGHT_DEBT_ID", -1L).takeIf { it > 0L }
            currentRoute = "debts"
            highlightedDebtId = targetDebtId
            onConsumeLaunchIntent()
        }
    }
    val hubRoutes = listOf("cards", "keys", "ccps", "square")
    val isOnHubTabs = currentRoute in hubRoutes
    val cardInnerRoutes = listOf("dashboard_details", "income", "expenses", "debts", "baridimob_sync", "insights", "assets_vault", "gold_asset_editor")
    val isInsideCard = currentRoute in cardInnerRoutes
    val settingsCategoryRoutes = setOf(
        "settings_account",
        "settings_authorisation",
        "settings_appearance",
        "settings_security",
        "settings_language",
        "settings_developer",
        "settings_developer_console",
        "settings_web_version"
    )
    val allSettingsRoutes = settingsCategoryRoutes + setOf(
        "theme_engine",
        "liquid_glass_demo",
        "access_permissions",
        "settings_backups_restore"
    )
    val isInOpaqueSettingsRoute = currentRoute in allSettingsRoutes

    var insightsReturnRoute by rememberSaveable { mutableStateOf("dashboard_details") }

    val navigateBack: () -> Unit = {
        when (currentRoute) {
            "gold_asset_editor" -> {
                editingGoldHoldingForRoute = null
                restoredGoldHoldingId = null
                currentRoute = "assets_vault"
            }
            "assets_vault" -> currentRoute = "insights"
            "insights" -> {
                val target = insightsReturnRoute
                insightsReturnRoute = "dashboard_details"
                currentRoute = target
            }
            "income", "expenses", "debts", "baridimob_sync" -> currentRoute = "dashboard_details"
            "settings_backups_restore" -> currentRoute = "settings_account"
            "theme_engine" -> currentRoute = "settings_appearance"
            "liquid_glass_demo" -> currentRoute = "settings_appearance"
            "access_permissions" -> currentRoute = "settings_authorisation"
            in settingsCategoryRoutes -> {
                currentRoute = routeBeforeSettings
                scope.launch { drawerState.open() }
            }
            else -> currentRoute = "cards"
        }
    }

    var drawerSettingsRoute by rememberSaveable(normalizedRealmKey) { mutableStateOf<String?>(null) }

    LaunchedEffect(drawerState.currentValue, drawerState.isAnimationRunning) {
        if (drawerState.currentValue == DrawerValue.Closed && !drawerState.isAnimationRunning) {
            drawerSettingsRoute = null
        }
    }
    LaunchedEffect(currentRoute, drawerSettingsRoute) {
        com.example.telemetry.DeveloperTelemetryManager.currentScreen = drawerSettingsRoute ?: currentRoute
    }
    LaunchedEffect(developerConsoleState.isDeveloper, drawerSettingsRoute, currentRoute) {
        if (!developerConsoleState.isDeveloper) {
            if (drawerSettingsRoute == "settings_developer_console") {
                drawerSettingsRoute = null
            }
            if (currentRoute == "settings_developer_console") {
                currentRoute = "cards"
            }
        }
    }

    val navigateBackInDrawerSettings: () -> Unit = {
        drawerSettingsRoute = when (drawerSettingsRoute) {
            "settings_backups_restore" -> "settings_account"
            "access_permissions" -> "settings_authorisation"
            "theme_engine", "liquid_glass_demo" -> "settings_appearance"
            else -> null
        }
    }

    // Intercept system back gestures: sub-screens step up cleanly; settings_* reopens the Settings drawer
    if (currentRoute != "cards") {
        BackHandler {
            navigateBack()
        }
    }
    BackHandler(enabled = drawerState.isOpen) {
        if (drawerSettingsRoute != null) {
            navigateBackInDrawerSettings()
        } else {
            scope.launch { drawerState.close() }
        }
    }

    // Contextual selection state for Keys & CCP screens (actions rendered in TopBar trailing slot)
    var selectedKeyIdForActions by remember { mutableStateOf<String?>(null) }
    var editRequestedKeyId by remember { mutableStateOf<String?>(null) }
    var deleteConfirmTargetKey by remember { mutableStateOf<VaultKeyEntry?>(null) }

    var selectedCcpIdForActions by remember { mutableStateOf<String?>(null) }
    var editRequestedCcpId by remember { mutableStateOf<String?>(null) }
    var deleteConfirmTargetCcp by remember { mutableStateOf<CcpAccountEntry?>(null) }

    var hubAddCardRequestToken by remember { mutableStateOf(0) }
    var hubAddKeyRequestToken by remember { mutableStateOf(0) }
    var hubAddCcpRequestToken by remember { mutableStateOf(0) }

    val parsedKeysForSelection = remember(userSettings.vaultKeysJson) {
        HubVaultCodec.parseVaultKeys(userSettings.vaultKeysJson)
    }
    val parsedCcpsForSelection = remember(userSettings.ccpAccountsJson) {
        HubVaultCodec.parseCcpAccounts(userSettings.ccpAccountsJson)
    }
    val selectedKeyEntry = remember(currentRoute, selectedKeyIdForActions, parsedKeysForSelection) {
        if (currentRoute == "keys" && selectedKeyIdForActions != null) {
            parsedKeysForSelection.find { it.id == selectedKeyIdForActions }
        } else null
    }
    val selectedCcpEntry = remember(currentRoute, selectedCcpIdForActions, parsedCcpsForSelection) {
        if (currentRoute == "ccps" && selectedCcpIdForActions != null) {
            parsedCcpsForSelection.find { it.id == selectedCcpIdForActions }
        } else null
    }

    LaunchedEffect(currentRoute, selectedKeyEntry, selectedCcpEntry) {
        if (currentRoute != "keys" && selectedKeyIdForActions != null) {
            selectedKeyIdForActions = null
            editRequestedKeyId = null
        } else if (currentRoute == "keys" && selectedKeyIdForActions != null && selectedKeyEntry == null) {
            selectedKeyIdForActions = null
        }
        if (currentRoute != "ccps" && selectedCcpIdForActions != null) {
            selectedCcpIdForActions = null
            editRequestedCcpId = null
        } else if (currentRoute == "ccps" && selectedCcpIdForActions != null && selectedCcpEntry == null) {
            selectedCcpIdForActions = null
        }
    }

    val hasContextualVaultActions =
        (currentRoute == "keys" && selectedKeyEntry != null) ||
            (currentRoute == "ccps" && selectedCcpEntry != null)

    BackHandler(enabled = hasContextualVaultActions && !drawerState.isOpen) {
        selectedKeyIdForActions = null
        selectedCcpIdForActions = null
    }

    // Dialog States
    var showAddTransactionDialog by remember { mutableStateOf(false) }
    var addTransactionType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var editingHubTransaction by remember { mutableStateOf<TransactionEntity?>(null) }

    var showAddDebtDialog by remember { mutableStateOf(false) }
    var addDebtType by remember { mutableStateOf(DebtType.OWED_BY_ME) }

    var showSalarySchedulerDialog by remember { mutableStateOf(false) }
    var showScreenshotShieldDialog by remember { mutableStateOf(false) }

    // Respect the active language's layout direction for the entire interface and drawer
    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalVaultRealmKey provides normalizedRealmKey
    ) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ProvideOpaqueSettingsSurface {
                    val drawerColors = LiquidGlassTheme.colors
                    ModalDrawerSheet(
                        drawerContainerColor = drawerColors.bgStart,
                        modifier = Modifier
                            .fillMaxWidth(0.84f)
                            .widthIn(min = 272.dp, max = 336.dp)
                    ) {
                        val renderSettingsRouteContent: @Composable (
                            route: String,
                            navigateSettingsSubRoute: (String) -> Unit,
                            closeDrawerIfNeeded: Boolean
                        ) -> Unit = { route, navigateSettingsSubRoute, closeDrawerIfNeeded ->
                            when (route) {
                                "access_permissions" -> AccessPermissionsScreen(
                                    userSettings = userSettings,
                                    onRequestInstallSourcesSettings = {
                                        openInstallUnknownAppsSettings("permissions_settings")
                                    },
                                    onToggleBaridiMobSmsSync = { enabled ->
                                        viewModel.setBaridiMobSmsSyncEnabled(enabled)
                                    },
                                    onToggleBiometric = { enabled ->
                                        viewModel.setBiometricEnabled(enabled)
                                    },
                                    onReplayOnboardingWizard = {
                                        if (closeDrawerIfNeeded) {
                                            scope.launch { drawerState.close() }
                                        }
                                        forceShowPermissionsOnboarding = true
                                    }
                                )
                                "settings_account" -> AccountSettingsScreen(
                                    userSettings = userSettings,
                                    googleAuthState = googleAuthState,
                                    cloudSyncState = cloudSyncState,
                                    lastCloudSyncMillis = lastCloudSyncMillis,
                                    recordsCount = transactions.size + debts.size,
                                    isSigningOutWithCloudSync = isSigningOutWithCloudSync,
                                    googleDriveConfig = googleDriveConfig,
                                    onGoogleSignIn = { viewModel.signInWithGoogle(context) },
                                    onCloudSyncNow = { viewModel.syncNowWithCloud(showFeedback = true) },
                                    onOpenBackupRestore = { navigateSettingsSubRoute("settings_backups_restore") },
                                    onSignOutToAuthScreen = { onDone ->
                                        viewModel.signOutToAuthScreen {
                                            if (closeDrawerIfNeeded) {
                                                scope.launch { drawerState.close() }
                                            }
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
                        SidebarDrawer(
                            selectedRoute = currentRoute,
                            onNavigate = { route ->
                                if (route in settingsCategoryRoutes && currentRoute !in allSettingsRoutes) {
                                    routeBeforeSettings = currentRoute
                                }
                                currentRoute = route
                                scope.launch { drawerState.close() }
                            },
                            userSettings = userSettings,
                            pendingSmsCount = pendingSmsSuggestions.size,
                            updateUiState = updateUiState,
                            onCheckForUpdates = {
                                scope.launch { drawerState.close() }
                                viewModel.checkForUpdates(manual = true)
                            },
                            onTogglePowerSaving = { enabled ->
                                viewModel.setPowerSavingModeEnabled(enabled)
                            },
                            onBeforeExternalFlow = {
                                viewModel.suppressNextAutoLockForExternalFlow()
                            },
                            googleAuthState = googleAuthState,
                            isDeveloper = developerConsoleState.isDeveloper,
                            settingsSubRoute = drawerSettingsRoute,
                            onOpenSettingsSubPage = { route ->
                                drawerSettingsRoute = route
                            },
                            onBackFromSettingsSubPage = navigateBackInDrawerSettings,
                            settingsSubPageContent = { subRoute ->
                                renderSettingsRouteContent(
                                    subRoute,
                                    { childRoute -> drawerSettingsRoute = childRoute },
                                    true
                                )
                            }
                        )
                    }
                }
            }
        ) {
                    // Main App Content adopts the chosen layoutDirection (RTL in Arabic, LTR in English)
                    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                        val dimens = LocalAdaptiveDimens.current
                        val layoutInfo = LocalAdaptiveLayoutInfo.current
                        val showNavRail = layoutInfo.useNavRail && (isOnHubTabs || isInsideCard)

                        val outerColors = LiquidGlassTheme.colors
                        val isDrawerVisible = drawerState.targetValue == DrawerValue.Open || drawerState.isOpen
                        LaunchedEffect(currentRoute, isDrawerVisible, outerColors.isDark, outerColors.bgStart) {
                            val useDarkIcons = when {
                                isDrawerVisible -> !outerColors.isDark && outerColors.bgStart.luminance() >= 0.5f
                                isOnHubTabs -> false
                                else -> !outerColors.isDark && outerColors.bgStart.luminance() >= 0.5f
                            }
                            onSystemStatusBarDarkIconsChanged(useDarkIcons)
                        }
                        val hostContainer: @Composable (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) -> Unit = { hostContent ->
                            if (showNavRail) {
                                GlassBackground(content = hostContent)
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(outerColors.bgStart),
                                    content = hostContent
                                )
                            }
                        }
                        hostContainer {
                            Row(modifier = Modifier.fillMaxSize()) {
                                if (showNavRail) {
                                    LiquidGlassNavigationRail(
                                        currentRoute = currentRoute,
                                        isInsideCard = isInsideCard,
                                        pendingSmsCount = pendingSmsSuggestions.size,
                                        onRouteSelect = { currentRoute = it }
                                    )
                                }

                                val dockBackdropState = rememberLiquidGlassBackdropState()
                                LaunchedEffect(
                                    currentRoute,
                                    userSettings.stealthMode,
                                    userSettings.designStyle,
                                    userSettings.themeMode,
                                    userSettings.amoledBlackEnabled,
                                    userSettings.glassIntensity,
                                    userSettings.liquidGlassLabEnabled,
                                    userSettings.liquidGlassCornerRadiusDp,
                                    userSettings.liquidGlassBlurRadiusDp,
                                    userSettings.liquidGlassRefractionStrength,
                                    userSettings.liquidGlassEdgeFalloff,
                                    userSettings.liquidGlassLensZoom,
                                    userSettings.liquidGlassRefractionCurve,
                                    userSettings.liquidGlassChromaticDispersion,
                                    userSettings.liquidGlassSpecularStrength,
                                    userSettings.liquidGlassTintAlpha,
                                    userSettings.liquidGlassAccentGlowAlpha,
                                    transactions.size,
                                    debts.size,
                                    pendingSmsSuggestions.size,
                                    parsedKeysForSelection.size,
                                    parsedCcpsForSelection.size,
                                    userSettings.powerSavingModeEnabled,
                                    isInOpaqueSettingsRoute
                                ) {
                                    if (userSettings.powerSavingModeEnabled || isInOpaqueSettingsRoute) return@LaunchedEffect
                                    androidx.compose.runtime.withFrameNanos { }
                                    dockBackdropState.invalidateBackdrop()
                                    kotlinx.coroutines.delay(140L)
                                    dockBackdropState.invalidateBackdrop()
                                }
                                val activeDockBackdrop = if (userSettings.powerSavingModeEnabled || isInOpaqueSettingsRoute) null else dockBackdropState
                                val density = LocalDensity.current
                                val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                                val navBarBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                                var rememberedNonHubTopPadding by remember { mutableStateOf(statusBarTopDp + 76.dp) }
                                var rememberedHubBottomPadding by remember { mutableStateOf(navBarBottomDp + 84.dp) }
                                var rememberedCardBottomPadding by remember { mutableStateOf(navBarBottomDp + 84.dp) }

                                val collapseTravelPx = with(density) { 215.dp.toPx() }
                                val revealTravelPx = with(density) { 115.dp.toPx() }
                                var classicTopBarTargetCollapse by remember { mutableFloatStateOf(0f) }
                                var measuredClassicTopBarHeightPx by remember { mutableIntStateOf(0) }
                                LaunchedEffect(currentRoute, isInsideCard, isDrawerVisible) {
                                    if (!isInsideCard || isDrawerVisible) {
                                        classicTopBarTargetCollapse = 0f
                                    }
                                }
                                val smoothedClassicTopBarCollapse by animateFloatAsState(
                                    targetValue = if (!isInsideCard || isDrawerVisible) 0f else classicTopBarTargetCollapse,
                                    animationSpec = if (!isInsideCard || isDrawerVisible || userSettings.reduceMotionEnabled || userSettings.powerSavingModeEnabled) {
                                        snap()
                                    } else {
                                        spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = 480f
                                        )
                                    },
                                    label = "classic_top_bar_smooth_collapse"
                                )
                                val classicTopBarScrollConnection = remember(isInsideCard, collapseTravelPx, revealTravelPx) {
                                    object : NestedScrollConnection {
                                        override fun onPostScroll(
                                            consumed: Offset,
                                            available: Offset,
                                            source: NestedScrollSource
                                        ): Offset {
                                            if (!isInsideCard || consumed.y == 0f) return Offset.Zero
                                            classicTopBarTargetCollapse = if (consumed.y < 0f) {
                                                // User swipes upward / scrolls down page -> fade & glide out slowly
                                                (classicTopBarTargetCollapse - (consumed.y / collapseTravelPx)).coerceIn(0f, 1f)
                                            } else {
                                                // User pulls down / scrolls up -> return smoothly
                                                (classicTopBarTargetCollapse - (consumed.y / revealTravelPx)).coerceIn(0f, 1f)
                                            }
                                            return Offset.Zero
                                        }

                                        override suspend fun onPostFling(
                                            consumed: Velocity,
                                            available: Velocity
                                        ): Velocity {
                                            if (!isInsideCard) return Velocity.Zero
                                            val vy = consumed.y
                                            classicTopBarTargetCollapse = when {
                                                vy < -180f -> 1f
                                                vy > 180f -> 0f
                                                classicTopBarTargetCollapse >= 0.42f -> 1f
                                                else -> 0f
                                            }
                                            return Velocity.Zero
                                        }
                                    }
                                }
                                val classicTopBarInteractionsEnabled = (currentRoute !in hubRoutes) &&
                                    (!isInsideCard || smoothedClassicTopBarCollapse < 0.6f)
                                Scaffold(
                                    modifier = Modifier.weight(1f),
                                    containerColor = Color.Transparent,
                                    topBar = {
                                        if (currentRoute !in hubRoutes) {
                                            val isSubScreen = !isOnHubTabs
                                            val isDemoRoute = currentRoute == "liquid_glass_demo"
                                            val topBarWrapper: @Composable (@Composable () -> Unit) -> Unit = { barContent ->
                                                if (isInOpaqueSettingsRoute) {
                                                    ProvideOpaqueSettingsSurface { barContent() }
                                                } else {
                                                    barContent()
                                                }
                                            }
                                            topBarWrapper {
                                                CompositionLocalProvider(LocalLiquidGlassBackdrop provides activeDockBackdrop) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .onSizeChanged { measuredClassicTopBarHeightPx = it.height }
                                                            .graphicsLayer {
                                                                val p = if (isInsideCard) {
                                                                    smoothedClassicTopBarCollapse
                                                                } else {
                                                                    0f
                                                                }
                                                                val barPx = if (measuredClassicTopBarHeightPx > 0) {
                                                                    measuredClassicTopBarHeightPx.toFloat()
                                                                } else {
                                                                    with(density) { 88.dp.toPx() }
                                                                }
                                                                translationY = -(barPx * 0.72f) * p
                                                                alpha = (1f - (p * 1.18f)).coerceIn(0f, 1f)
                                                                val scale = 1f - (0.025f * p)
                                                                scaleX = scale
                                                                scaleY = scale
                                                            }
                                                    ) {
                                                        MainTopAppBar(
                                                            title = when (currentRoute) {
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
                                                                "gold_asset_editor" -> if (editingGoldHoldingForRoute != null) {
                                                                    if (isArabic) "تعديل رصيد الذهب" else "Edit Gold"
                                                                } else {
                                                                    if (isArabic) "إضافة ذهب" else "Add Gold"
                                                                }
                                                                else -> APP_NAME
                                                            },
                                                            canGoBack = isSubScreen,
                                                            onBackClick = {
                                                                if (classicTopBarInteractionsEnabled) navigateBack()
                                                            },
                                                            onMenuClick = {
                                                                if (classicTopBarInteractionsEnabled) {
                                                                    scope.launch {
                                                                        if (drawerState.isClosed) drawerState.open() else drawerState.close()
                                                                    }
                                                                }
                                                            },
                                                            totalBalance = summary.totalBalance,
                                                            showMoneyBag = isInsideCard && currentRoute !in setOf("insights", "assets_vault", "gold_asset_editor"),
                                                            onOpenInsights = {
                                                                if (classicTopBarInteractionsEnabled) {
                                                                    insightsReturnRoute = "dashboard_details"
                                                                    currentRoute = "insights"
                                                                }
                                                            },
                                                            showScreenshotShield = currentRoute == "cards",
                                                            isScreenshotProtected = userSettings.screenshotProtectionEnabled,
                                                            onShieldClick = {
                                                                if (classicTopBarInteractionsEnabled) showScreenshotShieldDialog = true
                                                            },
                                                            updateUiState = updateUiState,
                                                            onUpdateIndicatorClick = {
                                                                if (classicTopBarInteractionsEnabled) viewModel.openUpdateDialogFromIndicator()
                                                            },
                                                            isStealthMode = userSettings.stealthMode,
                                                            onToggleStealth = {
                                                                if (classicTopBarInteractionsEnabled) viewModel.toggleStealthMode()
                                                            },
                                                            hasContextualActions = hasContextualVaultActions,
                                                            onContextualEdit = {
                                                                when (currentRoute) {
                                                                    "keys" -> selectedKeyEntry?.let { entry ->
                                                                        editRequestedKeyId = entry.id
                                                                        selectedKeyIdForActions = null
                                                                    }
                                                                    "ccps" -> selectedCcpEntry?.let { acc ->
                                                                        editRequestedCcpId = acc.id
                                                                        selectedCcpIdForActions = null
                                                                    }
                                                                }
                                                            },
                                                            onContextualDelete = {
                                                                when (currentRoute) {
                                                                    "keys" -> selectedKeyEntry?.let { entry ->
                                                                        deleteConfirmTargetKey = entry
                                                                    }
                                                                    "ccps" -> selectedCcpEntry?.let { acc ->
                                                                        deleteConfirmTargetCcp = acc
                                                                    }
                                                                }
                                                            },
                                                            onClearContextualActions = {
                                                                selectedKeyIdForActions = null
                                                                selectedCcpIdForActions = null
                                                            },
                                                            floatingGlass = !isDemoRoute && !isInOpaqueSettingsRoute && !isInsideCard,
                                                            solidOpaqueBackground = isInOpaqueSettingsRoute,
                                                            forceLightForeground = isDemoRoute && LiquidGlassTheme.colors.isDark
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    bottomBar = {
                                        val bottomDockMode = when {
                                            showNavRail -> BottomDockMode.NONE
                                            isOnHubTabs -> BottomDockMode.HUB
                                            isInsideCard -> BottomDockMode.CARD_INNER
                                            else -> BottomDockMode.NONE
                                        }
                                        if (!showNavRail) {
                                            CompositionLocalProvider(LocalLiquidGlassBackdrop provides activeDockBackdrop) {
                                                Box(modifier = Modifier.fillMaxWidth()) {
                                                    when (bottomDockMode) {
                                                        BottomDockMode.HUB -> {
                                                            HubBottomBar(
                                                                currentRoute = currentRoute,
                                                                onRouteSelect = { currentRoute = it },
                                                                isRefreshingSquare = isRefreshingSquareMarket,
                                                                onQuickAddClick = {
                                                                    when (currentRoute) {
                                                                        "cards" -> hubAddCardRequestToken += 1
                                                                        "keys" -> hubAddKeyRequestToken += 1
                                                                        "ccps" -> hubAddCcpRequestToken += 1
                                                                        "square" -> viewModel.refreshSquareMarketData(force = true, showFeedback = true)
                                                                        else -> {
                                                                            editingHubTransaction = null
                                                                            addTransactionType = TransactionType.EXPENSE
                                                                            showAddTransactionDialog = true
                                                                        }
                                                                    }
                                                                }
                                                            )
                                                        }
                                                        BottomDockMode.CARD_INNER -> {
                                                            LiquidGlassBottomBar(
                                                                currentRoute = currentRoute,
                                                                pendingSmsCount = pendingSmsSuggestions.size,
                                                                onRouteSelect = { currentRoute = it }
                                                            )
                                                        }
                                                        BottomDockMode.NONE -> {
                                                            Spacer(modifier = Modifier.fillMaxWidth().height(0.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                ) { innerPadding ->
                                    val scaffoldTopPadding = innerPadding.calculateTopPadding()
                                    val scaffoldBottomPadding = innerPadding.calculateBottomPadding()
                                    LaunchedEffect(currentRoute, scaffoldTopPadding, scaffoldBottomPadding, showNavRail) {
                                        if (currentRoute !in hubRoutes && scaffoldTopPadding > 0.dp) {
                                            rememberedNonHubTopPadding = scaffoldTopPadding
                                        }
                                        if (!showNavRail && isOnHubTabs && scaffoldBottomPadding > navBarBottomDp) {
                                            rememberedHubBottomPadding = scaffoldBottomPadding
                                        }
                                        if (!showNavRail && isInsideCard && scaffoldBottomPadding > navBarBottomDp) {
                                            rememberedCardBottomPadding = scaffoldBottomPadding
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .nestedScroll(classicTopBarScrollConnection)
                                    ) {
                                    LiquidGlassBackdropRecorder(
                                        backdropState = dockBackdropState,
                                        enabled = !userSettings.powerSavingModeEnabled && !isInOpaqueSettingsRoute,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        GlassBackground(modifier = Modifier.fillMaxSize()) {
                                            val hubTabOrder = remember { listOf("cards", "keys", "ccps", "square") }
                                            val isRtlLayout = LocalLayoutDirection.current == LayoutDirection.Rtl
                                            val hubSaveableStateHolder = rememberSaveableStateHolder()
                                            val googlePhotoUrl = (googleAuthState as? com.example.cloud.GoogleAuthUiState.SignedIn)?.photoUrl
                                            val resolvedHubAvatar = remember(userSettings.profileAvatarPath, googlePhotoUrl) {
                                                val localPath = userSettings.profileAvatarPath.trim()
                                                if (localPath.isNotBlank() && java.io.File(localPath).exists()) {
                                                    localPath
                                                } else {
                                                    googlePhotoUrl
                                                }
                                            }
                            AnimatedContent(
                                targetState = currentRoute,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clipToBounds(),
                                transitionSpec = {
                                    if (userSettings.reduceMotionEnabled || userSettings.powerSavingModeEnabled) {
                                        EnterTransition.None togetherWith ExitTransition.None
                                    } else {
                                        val fromIdx = hubTabOrder.indexOf(initialState)
                                        val toIdx = hubTabOrder.indexOf(targetState)
                                        if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
                                            val forward = toIdx > fromIdx
                                            val dir = if (isRtlLayout) {
                                                if (forward) -1 else 1
                                            } else {
                                                if (forward) 1 else -1
                                            }
                                            val silkEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                                            ContentTransform(
                                                targetContentEnter = slideInHorizontally(
                                                    animationSpec = tween(durationMillis = 150, delayMillis = 60, easing = silkEase)
                                                ) { fullWidth -> (fullWidth * 0.03f * dir).roundToInt() } +
                                                    fadeIn(tween(durationMillis = 130, delayMillis = 60, easing = silkEase)),
                                                initialContentExit = fadeOut(
                                                    animationSpec = tween(durationMillis = 60, easing = FastOutSlowInEasing)
                                                )
                                            )
                                        } else {
                                            (fadeIn(tween(durationMillis = 140, delayMillis = 75, easing = FastOutSlowInEasing)) +
                                                scaleIn(initialScale = 0.99f, animationSpec = tween(durationMillis = 140, delayMillis = 75, easing = FastOutSlowInEasing)))
                                                .togetherWith(
                                                    fadeOut(tween(durationMillis = 75, easing = FastOutSlowInEasing))
                                                )
                                        }
                                    }
                                },
                                label = "vault_route_transition"
                            ) { activeRoute ->
                                val activeOuterPadding = when {
                                    activeRoute in hubRoutes -> PaddingValues(
                                        top = 0.dp,
                                        bottom = if (showNavRail) navBarBottomDp else rememberedHubBottomPadding
                                    )
                                    activeRoute in cardInnerRoutes -> PaddingValues(
                                        top = rememberedNonHubTopPadding,
                                        bottom = if (showNavRail) navBarBottomDp else rememberedCardBottomPadding
                                    )
                                    else -> PaddingValues(
                                        top = rememberedNonHubTopPadding,
                                        bottom = navBarBottomDp
                                    )
                                }
                                val routeSurfaceWrapper: @Composable (@Composable () -> Unit) -> Unit = { routeBody ->
                                    when {
                                        activeRoute == "liquid_glass_demo" -> {
                                            Box(modifier = Modifier.fillMaxSize()) {
                                                routeBody()
                                            }
                                        }
                                        activeRoute in allSettingsRoutes -> {
                                            ProvideOpaqueSettingsSurface {
                                                val opaqueColors = LiquidGlassTheme.colors
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(opaqueColors.bgStart),
                                                    contentAlignment = Alignment.TopCenter
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .adaptiveContentWidth(dimens.contentMaxWidth),
                                                        contentAlignment = Alignment.TopCenter
                                                    ) {
                                                        routeBody()
                                                    }
                                                }
                                            }
                                        }
                                        else -> {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.TopCenter
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .adaptiveContentWidth(dimens.contentMaxWidth),
                                                    contentAlignment = Alignment.TopCenter
                                                ) {
                                                    routeBody()
                                                }
                                            }
                                        }
                                    }
                                }
                                CompositionLocalProvider(LocalEdgeFadeOuterPadding provides activeOuterPadding) {
                                routeSurfaceWrapper {
                                val wrapHubIfNeeded: @Composable (@Composable () -> Unit) -> Unit = { content ->
                                    if (activeRoute in hubRoutes) {
                                        hubSaveableStateHolder.SaveableStateProvider(activeRoute) {
                                            content()
                                        }
                                    } else {
                                        content()
                                    }
                                }
                                wrapHubIfNeeded {
                                when (activeRoute) {
                                "cards" -> CardsHubScreen(
                                    summary = summary,
                                    userSettings = userSettings,
                                    transactions = transactions,
                                    userAvatarUrl = resolvedHubAvatar,
                                    userDisplayName = (googleAuthState as? com.example.cloud.GoogleAuthUiState.SignedIn)?.displayName
                                        ?: userSettings.localUsername.ifBlank {
                                            listOf(userSettings.firstName, userSettings.lastName)
                                                .filter { it.isNotBlank() }
                                                .joinToString(" ")
                                        },
                                    hasAppUpdateAvailable = updateUiState is AppUpdateUiState.Available ||
                                        updateUiState is AppUpdateUiState.ReadyToInstall,
                                    isCloudSyncPending = isInitialCloudLaunchSyncPending,
                                    isSyncing = isHomeSyncing,
                                    syncState = homeSyncState,
                                    isOnline = isHomeOnline,
                                    isSynced = isHomeSynced,
                                    onRetrySync = { viewModel.retryHomeCloudSync() },
                                    externalAddCardRequestToken = hubAddCardRequestToken,
                                    onConsumeAddCardRequest = { hubAddCardRequestToken = 0 },
                                    binancePortfolioTotalUsd = binancePortfolioTotalUsd,
                                    binanceHoldingsCount = binanceHoldings.size,
                                    onOpenDashboard = { currentRoute = "dashboard_details" },
                                    onOpenVisaDetails = { isThirdCard ->
                                        activeVisaDetailsIsThirdCard = isThirdCard
                                        currentRoute = "visa_coming_soon"
                                    },
                                    onOpenBinanceWallet = { currentRoute = "binance_wallet" },
                                    onUpdateClassicCard = { name, number, expiry, cvc, bankStyle ->
                                        viewModel.updateClassicCardDetails(name, number, expiry, cvc, bankStyle)
                                    },
                                    onUpdateVisaCard = { provider, name, number, expiry, cvc, balance ->
                                        viewModel.updateVisaCardDetails(provider, name, number, expiry, cvc, balance)
                                    },
                                    onUpdateThirdCard = { provider, name, number, expiry, cvc, balance ->
                                        viewModel.updateThirdCardDetails(provider, name, number, expiry, cvc, balance)
                                    },
                                    onRemoveThirdCard = {
                                        viewModel.removeThirdCard()
                                    },
                                    onUpdateCardOrder = { newOrder ->
                                        viewModel.updateCardHubOrder(newOrder)
                                    },
                                    latestSmsBalance = if (userSettings.latestSmsBalanceUpdatedAt > 0L || userSettings.latestSmsBalanceAmount >= 0.0) {
                                        userSettings.latestSmsBalanceAmount
                                    } else null,
                                    pendingSmsCount = pendingSmsSuggestions.size,
                                    onOpenBaridiMobSync = { currentRoute = "baridimob_sync" },
                                    onOpenInsights = {
                                        insightsReturnRoute = "cards"
                                        currentRoute = "insights"
                                    },
                                    onOpenDrawer = {
                                        scope.launch {
                                            if (drawerState.isClosed) drawerState.open() else drawerState.close()
                                        }
                                    },
                                    onOpenUpdateDialog = { viewModel.openUpdateDialogFromIndicator() },
                                    onToggleStealth = { viewModel.toggleStealthMode() },
                                    onToggleScreenshotShield = { showScreenshotShieldDialog = true },
                                    onQuickDeposit = {
                                        editingHubTransaction = null
                                        addTransactionType = TransactionType.INCOME
                                        showAddTransactionDialog = true
                                    },
                                    onQuickWithdraw = {
                                        editingHubTransaction = null
                                        addTransactionType = TransactionType.EXPENSE
                                        showAddTransactionDialog = true
                                    },
                                    onEditTransaction = { tx ->
                                        editingHubTransaction = tx
                                        showAddTransactionDialog = true
                                    },
                                    onDeleteTransaction = { tx ->
                                        viewModel.deleteTransaction(tx)
                                    }
                                )
                                "keys" -> KeysScreen(
                                    userSettings = userSettings,
                                    expandedKeyIds = expandedKeyIds,
                                    revealedKeyIds = revealedKeyIds,
                                    selectedKeyId = selectedKeyIdForActions,
                                    onSelectKeyForActions = { selectedKeyIdForActions = it },
                                    editRequestedKeyId = editRequestedKeyId,
                                    onConsumeEditRequest = { editRequestedKeyId = null },
                                    externalAddKeyRequestToken = hubAddKeyRequestToken,
                                    onConsumeAddKeyRequest = { hubAddKeyRequestToken = 0 },
                                    onToggleExpandKey = { viewModel.toggleKeyExpanded(it) },
                                    onToggleRevealKey = { viewModel.toggleKeyRevealed(it) },
                                    onCollapseAllKeys = { viewModel.collapseAllKeys() },
                                    onAddKey = { label, username, secret, category, note, pinned, appPresetId ->
                                        viewModel.addVaultKey(label, username, secret, category, note, pinned, appPresetId)
                                    },
                                    onUpdateKey = { id, label, username, secret, category, note, pinned, appPresetId ->
                                        viewModel.updateVaultKey(id, label, username, secret, category, note, pinned, appPresetId)
                                    },
                                    onTogglePinKey = { id ->
                                        viewModel.togglePinVaultKey(id)
                                    },
                                    onDeleteKey = { id ->
                                        viewModel.deleteVaultKey(id)
                                    },
                                    userAvatarUrl = resolvedHubAvatar,
                                    userDisplayName = (googleAuthState as? com.example.cloud.GoogleAuthUiState.SignedIn)?.displayName
                                        ?: userSettings.localUsername.ifBlank {
                                            listOf(userSettings.firstName, userSettings.lastName)
                                                .filter { it.isNotBlank() }
                                                .joinToString(" ")
                                        },
                                    hasAppUpdateAvailable = updateUiState is AppUpdateUiState.Available ||
                                        updateUiState is AppUpdateUiState.ReadyToInstall,
                                    onOpenDrawer = {
                                        scope.launch {
                                            if (drawerState.isClosed) drawerState.open() else drawerState.close()
                                        }
                                    },
                                    onOpenUpdateDialog = { viewModel.openUpdateDialogFromIndicator() },
                                    onToggleStealth = { viewModel.toggleStealthMode() },
                                    onContextualEdit = {
                                        selectedKeyEntry?.let { entry ->
                                            editRequestedKeyId = entry.id
                                            selectedKeyIdForActions = null
                                        }
                                    },
                                    onContextualDelete = {
                                        selectedKeyEntry?.let { entry ->
                                            deleteConfirmTargetKey = entry
                                        }
                                    },
                                    onClearContextualActions = {
                                        selectedKeyIdForActions = null
                                    }
                                )
                                "ccps" -> CcpsScreen(
                                    userSettings = userSettings,
                                    expandedCcpIds = expandedCcpIds,
                                    hiddenCcpIds = hiddenCcpIds,
                                    selectedCcpId = selectedCcpIdForActions,
                                    onSelectCcpForActions = { selectedCcpIdForActions = it },
                                    editRequestedCcpId = editRequestedCcpId,
                                    onConsumeEditRequest = { editRequestedCcpId = null },
                                    externalAddCcpRequestToken = hubAddCcpRequestToken,
                                    onConsumeAddCcpRequest = { hubAddCcpRequestToken = 0 },
                                    onToggleExpandCcp = { viewModel.toggleCcpExpanded(it) },
                                    onToggleHideCcp = { viewModel.toggleCcpHidden(it) },
                                    onCollapseAllCcps = { viewModel.collapseAllCcps() },
                                    onAddCcpAccount = { first, last, ccp, key, rip, note, cName, cUri, cPhone, pinned, appPresetId ->
                                        viewModel.addCcpAccount(first, last, ccp, key, rip, note, cName, cUri, cPhone, pinned, appPresetId)
                                    },
                                    onUpdateCcpAccount = { id, first, last, ccp, key, rip, note, cName, cUri, cPhone, pinned, appPresetId ->
                                        viewModel.updateCcpAccount(id, first, last, ccp, key, rip, note, cName, cUri, cPhone, pinned, appPresetId)
                                    },
                                    onTogglePinCcpAccount = { id ->
                                        viewModel.togglePinCcpAccount(id)
                                    },
                                    onDeleteCcpAccount = { id ->
                                        viewModel.deleteCcpAccount(id)
                                    },
                                    userAvatarUrl = resolvedHubAvatar,
                                    userDisplayName = (googleAuthState as? com.example.cloud.GoogleAuthUiState.SignedIn)?.displayName
                                        ?: userSettings.localUsername.ifBlank {
                                            listOf(userSettings.firstName, userSettings.lastName)
                                                .filter { it.isNotBlank() }
                                                .joinToString(" ")
                                        },
                                    hasAppUpdateAvailable = updateUiState is AppUpdateUiState.Available ||
                                        updateUiState is AppUpdateUiState.ReadyToInstall,
                                    onOpenDrawer = {
                                        scope.launch {
                                            if (drawerState.isClosed) drawerState.open() else drawerState.close()
                                        }
                                    },
                                    onOpenUpdateDialog = { viewModel.openUpdateDialogFromIndicator() },
                                    onToggleStealth = { viewModel.toggleStealthMode() },
                                    onContextualEdit = {
                                        selectedCcpEntry?.let { acc ->
                                            editRequestedCcpId = acc.id
                                            selectedCcpIdForActions = null
                                        }
                                    },
                                    onContextualDelete = {
                                        selectedCcpEntry?.let { acc ->
                                            deleteConfirmTargetCcp = acc
                                        }
                                    },
                                    onClearContextualActions = {
                                        selectedCcpIdForActions = null
                                    }
                                )
                                "square" -> SquareScreen(
                                    snapshot = squareSnapshot,
                                    lastSyncMillis = userSettings.squareLastPriceSyncMillis,
                                    syncIntervalMinutes = userSettings.squareSyncIntervalMinutes,
                                    pinnedIdsJson = userSettings.squarePinnedIdsJson,
                                    enabledSourceIdsJson = userSettings.squareEnabledSourceIdsJson,
                                    isRefreshing = isRefreshingSquareMarket,
                                    errorMessage = squareMarketError,
                                    onRefresh = { force ->
                                        viewModel.refreshSquareMarketData(force = force, showFeedback = force)
                                    },
                                    onUpdateSyncIntervalMinutes = { mins ->
                                        viewModel.updateSquareSyncIntervalMinutes(mins)
                                    },
                                    onUpdateEnabledSourceIds = { ids ->
                                        viewModel.updateSquareEnabledSourceIds(ids)
                                    },
                                    onTogglePin = { tickerId ->
                                        viewModel.toggleSquarePinnedId(tickerId)
                                    },
                                    userAvatarUrl = resolvedHubAvatar,
                                    userDisplayName = (googleAuthState as? com.example.cloud.GoogleAuthUiState.SignedIn)?.displayName
                                        ?: userSettings.localUsername.ifBlank {
                                            listOf(userSettings.firstName, userSettings.lastName)
                                                .filter { it.isNotBlank() }
                                                .joinToString(" ")
                                        },
                                    hasAppUpdateAvailable = updateUiState is AppUpdateUiState.Available ||
                                        updateUiState is AppUpdateUiState.ReadyToInstall,
                                    onOpenDrawer = {
                                        scope.launch {
                                            if (drawerState.isClosed) drawerState.open() else drawerState.close()
                                        }
                                    },
                                    onOpenUpdateDialog = { viewModel.openUpdateDialogFromIndicator() }
                                )
                                "baridimob_sync" -> BaridiMobSmsSyncScreen(
                                    userSettings = userSettings,
                                    pendingSuggestions = pendingSmsSuggestions,
                                    detectedTaxes = detectedSmsTaxes,
                                    failedTransactions = detectedFailedSmsTransactions,
                                    conflictingLedgerIdsByFailedId = conflictingFailedLedgerIds,
                                    balanceHistory = smsBalanceHistory,
                                    archivedSmsList = archivedAlgPosteSms,
                                    archiveStudyReport = archiveStudyReport,
                                    onToggleSyncEnabled = { enabled ->
                                        viewModel.setBaridiMobSmsSyncEnabled(enabled)
                                    },
                                    onScanInboxNow = {
                                        viewModel.scanAlgPosteSmsInbox(context, showFeedback = true)
                                    },
                                    onRefreshCurrentBalanceOnly = { showFeedback ->
                                        viewModel.refreshCurrentBalanceOnlyFromInbox(context, showFeedback)
                                    },
                                    onClearBalanceHistory = {
                                        viewModel.clearSmsBalanceHistory()
                                    },
                                    onReanalyzePermanentArchive = {
                                        viewModel.reanalyzePermanentSmsArchive(showFeedback = true)
                                    },
                                    onSkipOldSmsAndStartFresh = {
                                        viewModel.skipOldSmsAndStartFresh()
                                    },
                                    onResetBaselineAndRescan = {
                                        viewModel.resetSmsBaselineAndRescan(context)
                                    },
                                    onAnalyzeManualSms = { sender, body ->
                                        viewModel.analyzeManualSmsSample(sender, body)
                                    },
                                    onAcceptSuggestion = { id, overrideType, customCategory, customReasonOrSource ->
                                        viewModel.acceptSmsSuggestion(
                                            suggestionId = id,
                                            overrideType = overrideType,
                                            customCategory = customCategory,
                                            customReasonOrSource = customReasonOrSource
                                        )
                                    },
                                    onDismissSuggestion = { id ->
                                        viewModel.dismissSmsSuggestion(id)
                                    },
                                    onClearAllSuggestions = {
                                        viewModel.clearAllSmsSuggestions()
                                    },
                                    onAddTransactionFromBalanceLog = { snapshot, effectiveDelta, overrideType, customCategory, customReasonOrSource ->
                                        viewModel.addTransactionFromBalanceLog(
                                            snapshot = snapshot,
                                            effectiveDelta = effectiveDelta,
                                            overrideType = overrideType,
                                            customCategory = customCategory,
                                            customReasonOrSource = customReasonOrSource
                                        )
                                    },
                                    onRecordTaxAsExpense = { anomalyId ->
                                        viewModel.recordTaxAnomalyAsExpense(anomalyId)
                                    },
                                    onDismissTaxAnomaly = { anomalyId ->
                                        viewModel.dismissTaxAnomaly(anomalyId)
                                    },
                                    onClearAllTaxes = {
                                        viewModel.clearAllTaxAnomalies()
                                    },
                                    onToggleAutoAddTaxes = { enabled ->
                                        viewModel.setAutoAddTaxesEnabled(enabled)
                                    },
                                    onResolveFailedTransaction = { failedId ->
                                        viewModel.resolveFailedTransactionAndDeleteConflictingLedgerEntries(failedId)
                                    },
                                    onDismissFailedTransaction = { failedId ->
                                        viewModel.dismissFailedSmsTransaction(failedId)
                                    },
                                    onClearAllFailedTransactions = {
                                        viewModel.clearAllFailedSmsTransactions()
                                    }
                                )
                                "access_permissions" -> AccessPermissionsScreen(
                                    userSettings = userSettings,
                                    onRequestInstallSourcesSettings = {
                                        openInstallUnknownAppsSettings("permissions_settings")
                                    },
                                    onToggleBaridiMobSmsSync = { enabled ->
                                        viewModel.setBaridiMobSmsSyncEnabled(enabled)
                                    },
                                    onToggleBiometric = { enabled ->
                                        viewModel.setBiometricEnabled(enabled)
                                    },
                                    onReplayOnboardingWizard = {
                                        forceShowPermissionsOnboarding = true
                                    }
                                )
                                "settings_account" -> AccountSettingsScreen(
                                    userSettings = userSettings,
                                    googleAuthState = googleAuthState,
                                    cloudSyncState = cloudSyncState,
                                    lastCloudSyncMillis = lastCloudSyncMillis,
                                    recordsCount = transactions.size + debts.size,
                                    isSigningOutWithCloudSync = isSigningOutWithCloudSync,
                                    googleDriveConfig = googleDriveConfig,
                                    onGoogleSignIn = { viewModel.signInWithGoogle(context) },
                                    onCloudSyncNow = { viewModel.syncNowWithCloud(showFeedback = true) },
                                    onOpenBackupRestore = { currentRoute = "settings_backups_restore" },
                                    onSignOutToAuthScreen = { onDone ->
                                        viewModel.signOutToAuthScreen(onComplete = onDone)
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
                                    onOpenAccessPermissions = { currentRoute = "access_permissions" }
                                )
                                "settings_appearance" -> AppearanceSettingsScreen(
                                    userSettings = userSettings,
                                    onToggleLiquidGlassLab = { enabled ->
                                        viewModel.setLiquidGlassLabEnabled(enabled)
                                    },
                                    onToggleBreathingGlow = { enabled ->
                                        viewModel.setBreathingGlowEnabled(enabled)
                                    },
                                    onOpenThemeEngine = { currentRoute = "theme_engine" },
                                    onOpenLiquidGlassDemo = { currentRoute = "liquid_glass_demo" },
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
                                "dashboard_details" -> DashboardScreen(
                                    summary = summary,
                                    transactions = transactions,
                                    debts = debts,
                                    userSettings = userSettings,
                                    pendingSmsSuggestions = pendingSmsSuggestions,
                                    onAddIncomeClick = {
                                        addTransactionType = TransactionType.INCOME
                                        showAddTransactionDialog = true
                                    },
                                    onAddExpenseClick = {
                                        addTransactionType = TransactionType.EXPENSE
                                        showAddTransactionDialog = true
                                    },
                                    onAddDebtClick = {
                                        addDebtType = DebtType.OWED_BY_ME
                                        showAddDebtDialog = true
                                    },
                                    onAddTransactionClick = {
                                        addTransactionType = TransactionType.EXPENSE
                                        showAddTransactionDialog = true
                                    },
                                    onSeeAllClick = { currentRoute = "expenses" },
                                    onOpenSalaryScheduler = { showSalarySchedulerDialog = true },
                                    goldValueDzd = remember(goldHoldings, squareSnapshot) {
                                        com.example.market.GoldValuationEngine
                                            .evaluatePortfolio(goldHoldings, squareSnapshot)
                                            .totalValueDzdParallel
                                    },
                                    cryptoDzdApprox = remember(binancePortfolioTotalUsd, squareSnapshot) {
                                        val usdParallel = squareSnapshot?.currencies?.firstOrNull {
                                            it.code.equals("USD", ignoreCase = true)
                                        }?.parallelSellDzd ?: 0.0
                                        if (binancePortfolioTotalUsd > 0.0 && usdParallel > 0.0) {
                                            binancePortfolioTotalUsd * usdParallel
                                        } else 0.0
                                    },
                                    onDeleteTransaction = { viewModel.deleteTransaction(it) },
                                    onUpdateTransaction = { viewModel.updateTransaction(it) },
                                    onRestoreTransaction = { viewModel.restoreTransaction(it) },
                                    onLockToVault = { viewModel.lockToVault(it) },
                                    onUnlockFromVault = { viewModel.unlockFromVault(it) },
                                    onAcceptSmsSuggestion = { id, overrideType, customCategory, customReasonOrSource ->
                                        viewModel.acceptSmsSuggestion(
                                            suggestionId = id,
                                            overrideType = overrideType,
                                            customCategory = customCategory,
                                            customReasonOrSource = customReasonOrSource
                                        )
                                    },
                                    onDismissSmsSuggestion = { id ->
                                        viewModel.dismissSmsSuggestion(id)
                                    },
                                    onOpenBaridiMobSync = { currentRoute = "baridimob_sync" },
                                    onRefreshCcpBalanceFromSms = { showFeedback ->
                                        if (userSettings.baridiMobSmsSyncEnabled) {
                                            viewModel.scanAlgPosteSmsInbox(
                                                context = context,
                                                showFeedback = showFeedback
                                            )
                                        } else {
                                            viewModel.refreshCurrentBalanceOnlyFromInbox(
                                                context = context,
                                                showFeedback = showFeedback
                                            )
                                        }
                                    }
                                )
                                "visa_coming_soon" -> VisaComingSoonScreen(
                                    provider = if (activeVisaDetailsIsThirdCard) {
                                        userSettings.thirdCardProvider
                                    } else {
                                        userSettings.visaCardProvider
                                    },
                                    holderName = if (activeVisaDetailsIsThirdCard) {
                                        userSettings.thirdCardHolderName.ifBlank {
                                            userSettings.localUsername.ifBlank { "CARDHOLDER" }
                                        }
                                    } else {
                                        userSettings.visaCardHolderName.ifBlank {
                                            userSettings.localUsername.ifBlank { "CARDHOLDER" }
                                        }
                                    },
                                    cardNumber = if (activeVisaDetailsIsThirdCard) {
                                        userSettings.thirdCardNumber
                                    } else {
                                        userSettings.visaCardNumber
                                    },
                                    onBackClick = { currentRoute = "cards" }
                                )
                                "binance_wallet" -> BinanceWalletScreen(
                                    userSettings = userSettings,
                                    holdings = binanceHoldings,
                                    prices = binancePrices,
                                    isRefreshingPrices = isRefreshingCryptoPrices,
                                    priceError = cryptoPriceError,
                                    onBackClick = { currentRoute = "cards" },
                                    onRefreshPrices = { force ->
                                        viewModel.refreshCryptoMarketPrices(force = force, showFeedback = force)
                                    },
                                    onSaveHolding = { holdingId, symbol, qty, note ->
                                        viewModel.saveCryptoHolding(holdingId, symbol, qty, note)
                                    },
                                    onRemoveHolding = { holdingId ->
                                        viewModel.removeCryptoHoldingById(holdingId)
                                    },
                                    onConvertHoldingToUsdt = { holdingId, convertQuantity, targetSymbol ->
                                        viewModel.convertCryptoHoldingToUsdt(holdingId, convertQuantity, targetSymbol)
                                    }
                                )
                                "income" -> IncomeScreen(
                                    transactions = transactions,
                                    onAddIncomeClick = {
                                        addTransactionType = TransactionType.INCOME
                                        showAddTransactionDialog = true
                                    },
                                    onDeleteTransaction = { viewModel.deleteTransaction(it) },
                                    onUpdateTransaction = { viewModel.updateTransaction(it) },
                                    onRestoreTransaction = { viewModel.restoreTransaction(it) }
                                )
                                "expenses" -> ExpenseScreen(
                                    transactions = transactions,
                                    autoAddTaxesEnabled = userSettings.autoAddTaxesEnabled,
                                    autoAddTaxesBaselineMillis = userSettings.autoAddTaxesBaselineMillis,
                                    onToggleAutoAddTaxes = { enabled ->
                                        viewModel.setAutoAddTaxesEnabled(enabled)
                                    },
                                    unloggedTaxesCount = remember(
                                        detectedSmsTaxes,
                                        userSettings.autoAddTaxesEnabled,
                                        userSettings.autoAddTaxesBaselineMillis
                                    ) {
                                        if (userSettings.autoAddTaxesEnabled && userSettings.autoAddTaxesBaselineMillis > 0L) {
                                            detectedSmsTaxes.count {
                                                !it.isRecordedAsExpense &&
                                                    it.taxAmount > 0.0 &&
                                                    it.detectedAtMillis >= userSettings.autoAddTaxesBaselineMillis
                                            }
                                        } else 0
                                    },
                                    onAddExpenseClick = {
                                        addTransactionType = TransactionType.EXPENSE
                                        showAddTransactionDialog = true
                                    },
                                    onDeleteTransaction = { viewModel.deleteTransaction(it) },
                                    onUpdateTransaction = { viewModel.updateTransaction(it) },
                                    onRestoreTransaction = { viewModel.restoreTransaction(it) }
                                )
                                "debts" -> DebtScreen(
                                    debts = debts,
                                    onAddDebtClick = { type ->
                                        addDebtType = type
                                        showAddDebtDialog = true
                                    },
                                    onEditDebt = { viewModel.updateDebt(it) },
                                    onPartialPay = { debt, amount, recordInWallet ->
                                        viewModel.makePartialPayment(debt, amount, recordInWallet)
                                    },
                                    onAddToExistingDebt = { debt, addedAmount, extraNote, updatedDueDateMillis ->
                                        viewModel.addAmountToExistingDebt(debt, addedAmount, extraNote, updatedDueDateMillis)
                                    },
                                    onPayDebtNow = { viewModel.markDebtAsPaid(it) },
                                    onDeleteDebt = { viewModel.deleteDebt(it) },
                                    onClearSettledDebts = { viewModel.clearSettledDebts() },
                                    highlightedDebtId = highlightedDebtId,
                                    onConsumeHighlightedDebt = { highlightedDebtId = null }
                                )
                                "insights" -> FinancialInsightsScreen(
                                    summary = summary,
                                    transactions = transactions,
                                    debts = debts,
                                    userSettings = userSettings,
                                    savingsHistory = savingsHistory,
                                    goldHoldings = goldHoldings,
                                    squareSnapshot = squareSnapshot,
                                    binanceHoldings = binanceHoldings,
                                    binancePrices = binancePrices,
                                    onBackClick = navigateBack,
                                    onTransferToSavings = { amount, fromExternal ->
                                        viewModel.depositToSavings(amount = amount, fromExternal = fromExternal)
                                    },
                                    onWithdrawFromSavings = { viewModel.withdrawFromSavings(it) },
                                    onSpendFromSavings = { amount, title, category, note ->
                                        viewModel.spendFromSavings(amount, title, category, note)
                                    },
                                    onSetSavingsGoal = { viewModel.setSavingsGoal(it) },
                                    onClearSavingsHistory = { viewModel.clearSavingsHistory() },
                                    onToggleIncludeAssets = { enabled ->
                                        viewModel.setIncludeAssetsInSavingsTotal(enabled)
                                    },
                                    onOpenAssetsScreen = {
                                        currentRoute = "assets_vault"
                                    },
                                    onSyncEverythingOnEnter = {
                                        viewModel.syncEverythingOnAssetsSavingEnter(context)
                                    }
                                )
                                "assets_vault" -> AssetsManagementScreen(
                                    userSettings = userSettings,
                                    goldHoldings = goldHoldings,
                                    squareSnapshot = squareSnapshot,
                                    binanceHoldings = binanceHoldings,
                                    binancePrices = binancePrices,
                                    isRefreshingSquare = isRefreshingSquareMarket,
                                    isRefreshingCrypto = isRefreshingCryptoPrices,
                                    onBackClick = { currentRoute = "insights" },
                                    onSyncPricesNow = { force ->
                                        viewModel.syncAssetsMarketPrices(force = force, showFeedback = force)
                                    },
                                    onOpenAddGold = {
                                        editingGoldHoldingForRoute = null
                                        restoredGoldHoldingId = null
                                        currentRoute = "gold_asset_editor"
                                    },
                                    onOpenEditGold = { holding ->
                                        editingGoldHoldingForRoute = holding
                                        restoredGoldHoldingId = holding.id
                                        currentRoute = "gold_asset_editor"
                                    },
                                    onRemoveGoldHolding = { id ->
                                        if (editingGoldHoldingForRoute?.id == id) {
                                            editingGoldHoldingForRoute = null
                                            restoredGoldHoldingId = null
                                        }
                                        viewModel.removeGoldHolding(id)
                                    }
                                )
                                "gold_asset_editor" -> GoldAssetEditorScreen(
                                    editingHolding = editingGoldHoldingForRoute,
                                    squareSnapshot = squareSnapshot,
                                    isRefreshingSquare = isRefreshingSquareMarket,
                                    isArabic = isArabic,
                                    onBackClick = {
                                        editingGoldHoldingForRoute = null
                                        restoredGoldHoldingId = null
                                        currentRoute = "assets_vault"
                                    },
                                    onRequestSyncSquare = {
                                        viewModel.syncAssetsMarketPrices(force = true, showFeedback = true)
                                    },
                                    onSaveGold = { karat, grams, label, existingId ->
                                        viewModel.upsertGoldHolding(karat, grams, label, existingId)
                                    }
                                )
                                }
                                }
                                }
                                }
                            }
                        }
                    }
            if (!isInOpaqueSettingsRoute) {
                val hasFloatingBottomBar = !showNavRail && (isOnHubTabs || isInsideCard)
                val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                val effectiveNonHubTop = maxOf(innerPadding.calculateTopPadding(), rememberedNonHubTopPadding)
                val expandedTopFade = (effectiveNonHubTop + 28.dp).coerceAtLeast(68.dp)
                val collapsedTopFade = (statusBarTop + 34.dp).coerceAtLeast(46.dp)
                val topFadeHeight = when {
                    currentRoute in hubRoutes -> 0.dp
                    isInsideCard -> lerp(expandedTopFade, collapsedTopFade, smoothedClassicTopBarCollapse.coerceIn(0f, 1f))
                    else -> expandedTopFade
                }
                val bottomFadeTarget = if (hasFloatingBottomBar) {
                    val effectiveBottom = maxOf(
                        innerPadding.calculateBottomPadding(),
                        if (isOnHubTabs) rememberedHubBottomPadding else rememberedCardBottomPadding
                    )
                    (effectiveBottom + 28.dp).coerceAtLeast(72.dp)
                } else {
                    0.dp
                }
                val animatedBottomFadeHeight by animateDpAsState(
                    targetValue = bottomFadeTarget,
                    animationSpec = if (bottomFadeTarget == 0.dp || userSettings.reduceMotionEnabled || userSettings.powerSavingModeEnabled) {
                        snap()
                    } else {
                        tween(durationMillis = 160)
                    },
                    label = "edge_fade_bottom_height"
                )
                val subtleEdgeBlurRadius = if (userSettings.liquidGlassLabEnabled) {
                    (userSettings.liquidGlassBlurRadiusDp * 0.62f).coerceIn(11f, 18f).dp
                } else {
                    14.dp
                }
                LiquidGlassEdgeFadeOverlay(
                    topHeight = topFadeHeight,
                    bottomHeight = animatedBottomFadeHeight,
                    backdropState = activeDockBackdrop,
                    blurRadius = subtleEdgeBlurRadius,
                    useLabOptics = isInsideCard
                )
            }
            }
        }
    }
}
}

            // Dialogs
            if (showAddTransactionDialog || editingHubTransaction != null) {
                AddTransactionDialog(
                    initialType = addTransactionType,
                    existingTransaction = editingHubTransaction,
                    onDismiss = {
                        showAddTransactionDialog = false
                        editingHubTransaction = null
                    },
                    onSave = { type, amount, category, title, note, dateMillis ->
                        viewModel.addTransaction(type, amount, category, title, note, dateMillis)
                    },
                    onUpdate = { updated ->
                        viewModel.updateTransaction(updated)
                        editingHubTransaction = null
                        showAddTransactionDialog = false
                    }
                )
            }

            if (showAddDebtDialog) {
                AddDebtDialog(
                    initialType = addDebtType,
                    existingDebts = debts,
                    onAddToExistingDebt = { targetDebt, addedAmount, extraNote, updatedDueDateMillis ->
                        viewModel.addAmountToExistingDebt(targetDebt, addedAmount, extraNote, updatedDueDateMillis)
                    },
                    onDismiss = { showAddDebtDialog = false },
                    onSave = { type, person, amount, note, dueDateMillis, autoPay, isRecurring, monthlyInstallment, installmentDay, paidAmount ->
                        viewModel.addDebt(
                            type = type,
                            personName = person,
                            amount = amount,
                            note = note,
                            dueDateMillis = dueDateMillis,
                            autoPay = autoPay,
                            isRecurring = isRecurring,
                            monthlyInstallment = monthlyInstallment,
                            installmentDay = installmentDay,
                            initialPaidAmount = paidAmount
                        )
                    }
                )
            }

            if (showSalarySchedulerDialog) {
                SalarySchedulerDialog(
                    currentAmount = userSettings.salaryAmount,
                    currentPayday = userSettings.salaryPayday,
                    currentEmployer = userSettings.salaryEmployer,
                    currentAutoCredit = userSettings.salaryAutoCredit,
                    onDismiss = { showSalarySchedulerDialog = false },
                    onSave = { amount, payday, employer, autoCredit ->
                        viewModel.updateSalarySettings(amount, payday, employer, autoCredit)
                    },
                    onDepositNow = { amount, payday, employer, autoCredit ->
                        viewModel.depositSalaryNowManually(
                            amount = amount,
                            payday = payday,
                            employer = employer,
                            autoCredit = autoCredit
                        )
                    }
                )
            }

            val updateDialogVisible = showUpdateDialog
            if (updateDialogVisible) {
                LaunchedEffect(updateUiState) {
                    canInstallPackages = AppUpdateManager.canRequestPackageInstalls(context)
                }
                AppUpdateDialog(
                    state = updateUiState,
                    canInstallPackages = canInstallPackages,
                    onDismiss = { viewModel.dismissUpdateDialog() },
                    onStartDownload = {
                        viewModel.startUpdateDownload(forceRestart = true)
                    },
                    onInstallApk = {
                        val allowed = AppUpdateManager.canRequestPackageInstalls(context)
                        canInstallPackages = allowed
                        if (allowed) {
                            viewModel.installReadyUpdate(context)
                        } else {
                            openInstallUnknownAppsSettings("install")
                        }
                    },
                    onRequestInstallPermission = {
                        openInstallUnknownAppsSettings("install")
                    },
                    onRetryCheck = { viewModel.checkForUpdates(manual = true) }
                )
            }

            if (showScreenshotShieldDialog && !updateDialogVisible) {
                ScreenshotProtectionDialog(
                    isProtected = userSettings.screenshotProtectionEnabled,
                    onToggleProtection = { enabled ->
                        viewModel.setScreenshotProtectionEnabled(enabled)
                    },
                    onDismiss = { showScreenshotShieldDialog = false }
                )
            }

            if (allowOnboardingWindow &&
                !isInitialCloudLaunchSyncPending &&
                !updateDialogVisible &&
                (!userSettings.hasCompletedPermissionsOnboarding || forceShowPermissionsOnboarding)
            ) {
                PermissionsOnboardingDialog(
                    onRequestInstallSourcesSettings = {
                        openInstallUnknownAppsSettings("onboarding")
                    },
                    onCompleted = { enableSms ->
                        forceShowPermissionsOnboarding = false
                        viewModel.completePermissionsOnboarding(enableSms)
                    },
                    onSkip = {
                        forceShowPermissionsOnboarding = false
                        viewModel.completePermissionsOnboarding(false)
                    }
                )
            }
            deleteConfirmTargetKey?.let { targetKey ->
                val preset = remember(targetKey.appPresetId, targetKey.label) {
                    VaultAppPresets.resolveForEntry(targetKey)
                }
                ContextualVaultItemDeleteDialog(
                    title = targetKey.label,
                    subtitle = if (preset.id == "custom") targetKey.category else if (isArabic) preset.nameAr else preset.nameEn,
                    preset = preset,
                    isArabic = isArabic,
                    onConfirmDelete = {
                        viewModel.deleteVaultKey(targetKey.id)
                        deleteConfirmTargetKey = null
                        selectedKeyIdForActions = null
                    },
                    onDismiss = { deleteConfirmTargetKey = null }
                )
            }

            deleteConfirmTargetCcp?.let { targetAcc ->
                val preset = remember(targetAcc.appPresetId, targetAcc.displayFullName, targetAcc.agencyNote) {
                    VaultAppPresets.resolveForCcpEntry(targetAcc)
                }
                ContextualVaultItemDeleteDialog(
                    title = targetAcc.displayFullName,
                    subtitle = buildString {
                        append(if (isArabic) preset.nameAr else preset.nameEn)
                        if (targetAcc.ccpNumber.isNotBlank()) {
                            append(" • ${targetAcc.ccpNumber}")
                        }
                    },
                    preset = preset,
                    isArabic = isArabic,
                    onConfirmDelete = {
                        viewModel.deleteCcpAccount(targetAcc.id)
                        deleteConfirmTargetCcp = null
                        selectedCcpIdForActions = null
                    },
                    onDismiss = { deleteConfirmTargetCcp = null }
                )
            }
    }
}
}

private tailrec fun Context.isHostActivityChangingConfigurations(): Boolean = when (this) {
    is Activity -> isChangingConfigurations
    is ContextWrapper -> baseContext.isHostActivityChangingConfigurations()
    else -> false
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}
