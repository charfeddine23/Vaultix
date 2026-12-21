package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.CcpAccountEntry
import com.example.data.DebtType
import com.example.data.HubVaultCodec
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.data.VaultDisplayStateStore
import com.example.data.VaultKeyEntry
import com.example.sensor.RememberShakeDetector
import com.example.sms.AlgPosteSmsInboxScanner
import com.example.ui.components.GlassBackground
import com.example.ui.components.LiquidGlassBackdropRecorder
import com.example.ui.components.SidebarDrawer
import com.example.ui.components.rememberLiquidGlassBackdropState
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveLayoutInfo
import com.example.ui.theme.ProvideOpaqueSettingsSurface
import com.example.update.AppUpdateManager
import com.example.update.AppUpdateUiState
import com.example.viewmodel.*
import kotlinx.coroutines.launch

@Composable
internal fun AuthenticatedVaultContent(
    viewModel: VaultixViewModel,
    userSettings: com.example.data.UserSettings,
    googleAuthState: com.example.cloud.GoogleAuthUiState,
    isArabic: Boolean,
    layoutDirection: LayoutDirection,
    launchIntent: Intent? = null,
    onConsumeLaunchIntent: () -> Unit = {},
    onSystemStatusBarDarkIconsChanged: (Boolean) -> Unit = {}
) {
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
    val settingsCategoryRoutes = MAIN_APP_SETTINGS_CATEGORY_ROUTES
    val allSettingsRoutes = MAIN_APP_ALL_SETTINGS_ROUTES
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
                            MainAppSettingsRouteContent(
                                route = route,
                                viewModel = viewModel,
                                context = context,
                                userSettings = userSettings,
                                googleAuthState = googleAuthState,
                                cloudSyncState = cloudSyncState,
                                lastCloudSyncMillis = lastCloudSyncMillis,
                                recordsCount = transactions.size + debts.size,
                                isSigningOutWithCloudSync = isSigningOutWithCloudSync,
                                googleDriveConfig = googleDriveConfig,
                                developerConsoleState = developerConsoleState,
                                navigateSettingsSubRoute = navigateSettingsSubRoute,
                                onOpenInstallUnknownAppsSettings = ::openInstallUnknownAppsSettings,
                                onReplayOnboardingWizard = {
                                    if (closeDrawerIfNeeded) {
                                        scope.launch { drawerState.close() }
                                    }
                                    forceShowPermissionsOnboarding = true
                                },
                                onAfterSignOut = {
                                    if (closeDrawerIfNeeded) {
                                        scope.launch { drawerState.close() }
                                    }
                                }
                            )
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
                            openErrorReportsCount = maxOf(
                                developerConsoleState.stats.openErrorsCount,
                                developerConsoleState.reports.count { !it.isResolved }.toLong()
                            ),
                            resolvedErrorReportsCount = maxOf(
                                developerConsoleState.stats.resolvedErrorsCount,
                                developerConsoleState.reports.count { it.isResolved }.toLong()
                            ),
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
                                            MainAppTopBarHost(
                                                currentRoute = currentRoute,
                                                isOnHubTabs = isOnHubTabs,
                                                isInsideCard = isInsideCard,
                                                isInOpaqueSettingsRoute = isInOpaqueSettingsRoute,
                                                isArabic = isArabic,
                                                isEditingGold = editingGoldHoldingForRoute != null,
                                                activeDockBackdrop = activeDockBackdrop,
                                                smoothedClassicTopBarCollapse = smoothedClassicTopBarCollapse,
                                                measuredClassicTopBarHeightPx = measuredClassicTopBarHeightPx,
                                                onMeasuredHeightPx = { measuredClassicTopBarHeightPx = it },
                                                classicTopBarInteractionsEnabled = classicTopBarInteractionsEnabled,
                                                totalBalance = summary.totalBalance,
                                                userSettings = userSettings,
                                                updateUiState = updateUiState,
                                                hasContextualVaultActions = hasContextualVaultActions,
                                                onBackClick = navigateBack,
                                                onMenuClick = {
                                                    scope.launch {
                                                        if (drawerState.isClosed) drawerState.open() else drawerState.close()
                                                    }
                                                },
                                                onOpenInsights = {
                                                    insightsReturnRoute = "dashboard_details"
                                                    currentRoute = "insights"
                                                },
                                                onShieldClick = { showScreenshotShieldDialog = true },
                                                onUpdateIndicatorClick = { viewModel.openUpdateDialogFromIndicator() },
                                                onToggleStealth = { viewModel.toggleStealthMode() },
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
                                                }
                                            )
                                        }
                                    },
                                    bottomBar = {
                                        MainAppBottomBarHost(
                                            showNavRail = showNavRail,
                                            isOnHubTabs = isOnHubTabs,
                                            isInsideCard = isInsideCard,
                                            currentRoute = currentRoute,
                                            activeDockBackdrop = activeDockBackdrop,
                                            isRefreshingSquareMarket = isRefreshingSquareMarket,
                                            pendingSmsCount = pendingSmsSuggestions.size,
                                            onRouteSelect = { currentRoute = it },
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
                                            val googlePhotoUrl = (googleAuthState as? com.example.cloud.GoogleAuthUiState.SignedIn)?.photoUrl
                                            val resolvedHubAvatar = remember(userSettings.profileAvatarPath, googlePhotoUrl) {
                                                val localPath = userSettings.profileAvatarPath.trim()
                                                if (localPath.isNotBlank() && java.io.File(localPath).exists()) {
                                                    localPath
                                                } else {
                                                    googlePhotoUrl
                                                }
                                            }
                            MainAppRouteTransitionHost(
                                currentRoute = currentRoute,
                                hubRoutes = hubRoutes,
                                cardInnerRoutes = cardInnerRoutes,
                                allSettingsRoutes = allSettingsRoutes,
                                showNavRail = showNavRail,
                                navBarBottomDp = navBarBottomDp,
                                rememberedNonHubTopPadding = rememberedNonHubTopPadding,
                                rememberedHubBottomPadding = rememberedHubBottomPadding,
                                rememberedCardBottomPadding = rememberedCardBottomPadding,
                                reduceMotion = userSettings.reduceMotionEnabled || userSettings.powerSavingModeEnabled
                            ) { activeRoute ->
                                if (activeRoute in allSettingsRoutes) {
                                    MainAppSettingsRouteContent(
                                        route = activeRoute,
                                        viewModel = viewModel,
                                        context = context,
                                        userSettings = userSettings,
                                        googleAuthState = googleAuthState,
                                        cloudSyncState = cloudSyncState,
                                        lastCloudSyncMillis = lastCloudSyncMillis,
                                        recordsCount = transactions.size + debts.size,
                                        isSigningOutWithCloudSync = isSigningOutWithCloudSync,
                                        googleDriveConfig = googleDriveConfig,
                                        developerConsoleState = developerConsoleState,
                                        navigateSettingsSubRoute = { target -> currentRoute = target },
                                        onOpenInstallUnknownAppsSettings = ::openInstallUnknownAppsSettings,
                                        onReplayOnboardingWizard = { forceShowPermissionsOnboarding = true }
                                    )
                                } else {
                                    MainAppHubAndInnerRouteContent(
                                        activeRoute = activeRoute,
                                        viewModel = viewModel,
                                        context = context,
                                        userSettings = userSettings,
                                        googleAuthState = googleAuthState,
                                        summary = summary,
                                        transactions = transactions,
                                        debts = debts,
                                        resolvedHubAvatar = resolvedHubAvatar,
                                        updateUiState = updateUiState,
                                        isInitialCloudLaunchSyncPending = isInitialCloudLaunchSyncPending,
                                        isHomeSyncing = isHomeSyncing,
                                        homeSyncState = homeSyncState,
                                        isHomeOnline = isHomeOnline,
                                        isHomeSynced = isHomeSynced,
                                        hubAddCardRequestToken = hubAddCardRequestToken,
                                        onConsumeAddCardRequest = { hubAddCardRequestToken = 0 },
                                        hubAddKeyRequestToken = hubAddKeyRequestToken,
                                        onConsumeAddKeyRequest = { hubAddKeyRequestToken = 0 },
                                        hubAddCcpRequestToken = hubAddCcpRequestToken,
                                        onConsumeAddCcpRequest = { hubAddCcpRequestToken = 0 },
                                        binancePortfolioTotalUsd = binancePortfolioTotalUsd,
                                        binanceHoldings = binanceHoldings,
                                        binancePrices = binancePrices,
                                        isRefreshingCryptoPrices = isRefreshingCryptoPrices,
                                        cryptoPriceError = cryptoPriceError,
                                        squareSnapshot = squareSnapshot,
                                        savingsHistory = savingsHistory,
                                        goldHoldings = goldHoldings,
                                        isRefreshingSquareMarket = isRefreshingSquareMarket,
                                        squareMarketError = squareMarketError,
                                        pendingSmsSuggestions = pendingSmsSuggestions,
                                        detectedSmsTaxes = detectedSmsTaxes,
                                        detectedFailedSmsTransactions = detectedFailedSmsTransactions,
                                        conflictingFailedLedgerIds = conflictingFailedLedgerIds,
                                        smsBalanceHistory = smsBalanceHistory,
                                        archivedAlgPosteSms = archivedAlgPosteSms,
                                        archiveStudyReport = archiveStudyReport,
                                        expandedKeyIds = expandedKeyIds,
                                        revealedKeyIds = revealedKeyIds,
                                        expandedCcpIds = expandedCcpIds,
                                        hiddenCcpIds = hiddenCcpIds,
                                        selectedKeyIdForActions = selectedKeyIdForActions,
                                        onSelectKeyForActions = { selectedKeyIdForActions = it },
                                        selectedKeyEntry = selectedKeyEntry,
                                        editRequestedKeyId = editRequestedKeyId,
                                        onEditRequestedKeyIdChange = { editRequestedKeyId = it },
                                        onDeleteConfirmTargetKey = { deleteConfirmTargetKey = it },
                                        selectedCcpIdForActions = selectedCcpIdForActions,
                                        onSelectCcpForActions = { selectedCcpIdForActions = it },
                                        selectedCcpEntry = selectedCcpEntry,
                                        editRequestedCcpId = editRequestedCcpId,
                                        onEditRequestedCcpIdChange = { editRequestedCcpId = it },
                                        onDeleteConfirmTargetCcp = { deleteConfirmTargetCcp = it },
                                        activeVisaDetailsIsThirdCard = activeVisaDetailsIsThirdCard,
                                        onActiveVisaDetailsIsThirdCardChange = { activeVisaDetailsIsThirdCard = it },
                                        editingGoldHoldingForRoute = editingGoldHoldingForRoute,
                                        onEditingGoldHoldingChange = { editingGoldHoldingForRoute = it },
                                        onRestoredGoldHoldingIdChange = { restoredGoldHoldingId = it },
                                        highlightedDebtId = highlightedDebtId,
                                        onConsumeHighlightedDebt = { highlightedDebtId = null },
                                        isArabic = isArabic,
                                        onNavigateRoute = { target -> currentRoute = target },
                                        onNavigateBack = navigateBack,
                                        onSetInsightsReturnRoute = { insightsReturnRoute = it },
                                        onOpenDrawer = {
                                            scope.launch {
                                                if (drawerState.isClosed) drawerState.open() else drawerState.close()
                                            }
                                        },
                                        onOpenScreenshotShield = { showScreenshotShieldDialog = true },
                                        onOpenAddTransaction = { type, tx ->
                                            editingHubTransaction = tx
                                            addTransactionType = type
                                            showAddTransactionDialog = true
                                        },
                                        onOpenAddDebt = { type ->
                                            addDebtType = type
                                            showAddDebtDialog = true
                                        },
                                        onOpenSalaryScheduler = { showSalarySchedulerDialog = true }
                                    )
                                }
                            }
                        }
                    }
            if (!isInOpaqueSettingsRoute) {
                MainAppEdgeFadeHost(
                    showNavRail = showNavRail,
                    isOnHubTabs = isOnHubTabs,
                    isInsideCard = isInsideCard,
                    currentRoute = currentRoute,
                    hubRoutes = hubRoutes,
                    innerPadding = innerPadding,
                    rememberedNonHubTopPadding = rememberedNonHubTopPadding,
                    rememberedHubBottomPadding = rememberedHubBottomPadding,
                    rememberedCardBottomPadding = rememberedCardBottomPadding,
                    smoothedClassicTopBarCollapse = smoothedClassicTopBarCollapse,
                    userSettings = userSettings,
                    activeDockBackdrop = activeDockBackdrop
                )
            }
            }
        }
    }
}
}

            MainAppGlobalDialogs(
                viewModel = viewModel,
                context = context,
                userSettings = userSettings,
                debts = debts,
                isArabic = isArabic,
                showAddTransactionDialog = showAddTransactionDialog,
                addTransactionType = addTransactionType,
                editingHubTransaction = editingHubTransaction,
                onDismissAddTransaction = {
                    showAddTransactionDialog = false
                    editingHubTransaction = null
                },
                showAddDebtDialog = showAddDebtDialog,
                addDebtType = addDebtType,
                onDismissAddDebt = { showAddDebtDialog = false },
                showSalarySchedulerDialog = showSalarySchedulerDialog,
                onDismissSalaryScheduler = { showSalarySchedulerDialog = false },
                updateDialogVisible = showUpdateDialog,
                updateUiState = updateUiState,
                canInstallPackages = canInstallPackages,
                onUpdateCanInstallPackages = { canInstallPackages = it },
                onOpenInstallUnknownAppsSettings = ::openInstallUnknownAppsSettings,
                showScreenshotShieldDialog = showScreenshotShieldDialog,
                onDismissScreenshotShield = { showScreenshotShieldDialog = false },
                allowOnboardingWindow = allowOnboardingWindow,
                isInitialCloudLaunchSyncPending = isInitialCloudLaunchSyncPending,
                forceShowPermissionsOnboarding = forceShowPermissionsOnboarding,
                onDismissPermissionsOnboarding = { forceShowPermissionsOnboarding = false },
                deleteConfirmTargetKey = deleteConfirmTargetKey,
                onClearDeleteConfirmTargetKey = { deleteConfirmTargetKey = null },
                onClearSelectedKeyId = { selectedKeyIdForActions = null },
                deleteConfirmTargetCcp = deleteConfirmTargetCcp,
                onClearDeleteConfirmTargetCcp = { deleteConfirmTargetCcp = null },
                onClearSelectedCcpId = { selectedCcpIdForActions = null }
            )
    }
}
}
