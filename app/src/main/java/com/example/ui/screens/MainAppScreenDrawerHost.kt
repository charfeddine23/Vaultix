package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DrawerState
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.example.cloud.CloudSyncUiState
import com.example.cloud.GoogleAuthUiState
import com.example.cloud.GoogleDriveAutoBackupConfig
import com.example.data.UserSettings
import com.example.sms.AlgPosteSmsInboxScanner
import com.example.ui.components.SidebarDrawer
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.ProvideOpaqueSettingsSurface
import com.example.update.AppUpdateManager
import com.example.update.AppUpdateUiState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.runtime.LaunchedEffect
import com.example.telemetry.DeveloperConsoleUiState
import com.example.viewmodel.VaultixViewModel
import com.example.viewmodel.checkForUpdates
import com.example.viewmodel.checkForUpdatesIfDueOnResume
import com.example.viewmodel.installReadyUpdate
import com.example.viewmodel.onAppBackgrounded
import com.example.viewmodel.onAppForegrounded
import com.example.viewmodel.refreshCurrentBalanceOnlyFromInbox
import com.example.viewmodel.scanAlgPosteSmsInbox
import com.example.viewmodel.setPowerSavingModeEnabled
import com.example.viewmodel.startUpdateDownload
import com.example.viewmodel.suppressNextAutoLockForExternalFlow
import com.example.viewmodel.refreshCryptoMarketPrices
import com.example.viewmodel.refreshSquareMarketData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun MainAppLifecycleObserver(
    lifecycleOwner: LifecycleOwner,
    context: Context,
    baridiMobSmsSyncEnabled: Boolean,
    hasCompletedPermissionsOnboarding: Boolean,
    pendingActionAfterInstallPerm: String?,
    onClearPendingAction: () -> Unit,
    onUpdateCanInstallPackages: (Boolean) -> Unit,
    viewModel: VaultixViewModel
) {
    DisposableEffect(lifecycleOwner, context, baridiMobSmsSyncEnabled, hasCompletedPermissionsOnboarding, pendingActionAfterInstallPerm) {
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
                onUpdateCanInstallPackages(allowed)
                if (allowed) {
                    when (pendingActionAfterInstallPerm) {
                        "download" -> {
                            onClearPendingAction()
                            viewModel.startUpdateDownload()
                        }
                        "install" -> {
                            onClearPendingAction()
                            viewModel.installReadyUpdate(context)
                        }
                        "onboarding", "permissions_settings" -> {
                            onClearPendingAction()
                        }
                    }
                }
                if (isInitialResume) {
                    isInitialResume = false
                    return@LifecycleEventObserver
                }
                if (hasCompletedPermissionsOnboarding && AlgPosteSmsInboxScanner.hasSmsPermissions(context)) {
                    if (baridiMobSmsSyncEnabled) {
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
}

@Composable
internal fun MainAppSettingsDrawerSheet(
    viewModel: VaultixViewModel,
    context: Context,
    drawerState: DrawerState,
    scope: CoroutineScope,
    currentRoute: String,
    allSettingsRoutes: Set<String>,
    settingsCategoryRoutes: Set<String>,
    drawerSettingsRoute: String?,
    onSetDrawerSettingsRoute: (String?) -> Unit,
    onNavigateRoute: (String) -> Unit,
    onUpdateRouteBeforeSettings: (String) -> Unit,
    onBackFromSettingsSubPage: () -> Unit,
    userSettings: UserSettings,
    googleAuthState: GoogleAuthUiState,
    cloudSyncState: CloudSyncUiState,
    lastCloudSyncMillis: Long,
    recordsCount: Int,
    isSigningOutWithCloudSync: Boolean,
    googleDriveConfig: GoogleDriveAutoBackupConfig,
    developerConsoleState: DeveloperConsoleUiState,
    pendingSmsCount: Int,
    updateUiState: AppUpdateUiState,
    onOpenInstallUnknownAppsSettings: (String) -> Unit,
    onReplayOnboardingWizard: () -> Unit
) {
    ProvideOpaqueSettingsSurface {
        val drawerColors = LiquidGlassTheme.colors
        ModalDrawerSheet(
            drawerContainerColor = drawerColors.bgStart,
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .widthIn(min = 272.dp, max = 336.dp)
        ) {
            SidebarDrawer(
                selectedRoute = currentRoute,
                onNavigate = { route ->
                    if (route in settingsCategoryRoutes && currentRoute !in allSettingsRoutes) {
                        onUpdateRouteBeforeSettings(currentRoute)
                    }
                    onNavigateRoute(route)
                    scope.launch { drawerState.close() }
                },
                userSettings = userSettings,
                pendingSmsCount = pendingSmsCount,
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
                    onSetDrawerSettingsRoute(route)
                },
                onBackFromSettingsSubPage = onBackFromSettingsSubPage,
                settingsSubPageContent = { subRoute ->
                    MainAppSettingsRouteContent(
                        route = subRoute,
                        viewModel = viewModel,
                        context = context,
                        userSettings = userSettings,
                        googleAuthState = googleAuthState,
                        cloudSyncState = cloudSyncState,
                        lastCloudSyncMillis = lastCloudSyncMillis,
                        recordsCount = recordsCount,
                        isSigningOutWithCloudSync = isSigningOutWithCloudSync,
                        googleDriveConfig = googleDriveConfig,
                        developerConsoleState = developerConsoleState,
                        navigateSettingsSubRoute = { childRoute -> onSetDrawerSettingsRoute(childRoute) },
                        onOpenInstallUnknownAppsSettings = onOpenInstallUnknownAppsSettings,
                        onReplayOnboardingWizard = {
                            scope.launch { drawerState.close() }
                            onReplayOnboardingWizard()
                        },
                        onAfterSignOut = {
                            scope.launch { drawerState.close() }
                        }
                    )
                }
            )
        }
    }
}

internal class ClassicTopBarCollapseState(
    val smoothedCollapse: Float,
    val measuredHeightPx: Int,
    val onMeasuredHeightPx: (Int) -> Unit,
    val scrollConnection: NestedScrollConnection,
    val interactionsEnabled: Boolean
)

@Composable
internal fun rememberClassicTopBarCollapseState(
    currentRoute: String,
    hubRoutes: List<String>,
    isInsideCard: Boolean,
    isDrawerVisible: Boolean,
    reduceMotion: Boolean
): ClassicTopBarCollapseState {
    val density = LocalDensity.current
    val collapseTravelPx = with(density) { 215.dp.toPx() }
    val revealTravelPx = with(density) { 115.dp.toPx() }
    var targetCollapse by remember { mutableFloatStateOf(0f) }
    var measuredHeightPx by remember { mutableIntStateOf(0) }
    LaunchedEffect(currentRoute, isInsideCard, isDrawerVisible) {
        if (!isInsideCard || isDrawerVisible) {
            targetCollapse = 0f
        }
    }
    val smoothedCollapse by animateFloatAsState(
        targetValue = if (!isInsideCard || isDrawerVisible) 0f else targetCollapse,
        animationSpec = if (!isInsideCard || isDrawerVisible || reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 480f
            )
        },
        label = "classic_top_bar_smooth_collapse"
    )
    val scrollConnection = remember(isInsideCard, collapseTravelPx, revealTravelPx) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (!isInsideCard || consumed.y == 0f) return Offset.Zero
                targetCollapse = if (consumed.y < 0f) {
                    (targetCollapse - (consumed.y / collapseTravelPx)).coerceIn(0f, 1f)
                } else {
                    (targetCollapse - (consumed.y / revealTravelPx)).coerceIn(0f, 1f)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity
            ): Velocity {
                if (!isInsideCard) return Velocity.Zero
                val vy = consumed.y
                targetCollapse = when {
                    vy < -180f -> 1f
                    vy > 180f -> 0f
                    targetCollapse >= 0.42f -> 1f
                    else -> 0f
                }
                return Velocity.Zero
            }
        }
    }
    val interactionsEnabled = (currentRoute !in hubRoutes) &&
        (!isInsideCard || smoothedCollapse < 0.6f)
    return ClassicTopBarCollapseState(
        smoothedCollapse = smoothedCollapse,
        measuredHeightPx = measuredHeightPx,
        onMeasuredHeightPx = { measuredHeightPx = it },
        scrollConnection = scrollConnection,
        interactionsEnabled = interactionsEnabled
    )
}

