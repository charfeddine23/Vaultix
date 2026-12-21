package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.example.cloud.GoogleAuthUiState
import com.example.data.UserSettings
import com.example.ui.components.GlassBackground
import com.example.ui.components.LiquidGlassBackdropState
import com.example.ui.components.LiquidGlassEdgeFadeOverlay
import com.example.ui.components.LocalEdgeFadeOuterPadding
import com.example.ui.components.LocalLiquidGlassBackdrop
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.ProvideOpaqueSettingsSurface
import com.example.ui.theme.adaptiveContentWidth
import com.example.update.AppUpdateUiState
import com.example.viewmodel.*
import kotlin.math.roundToInt

@Composable
internal fun MainAppTopBarHost(
    currentRoute: String,
    isOnHubTabs: Boolean,
    isInsideCard: Boolean,
    isInOpaqueSettingsRoute: Boolean,
    isArabic: Boolean,
    isEditingGold: Boolean,
    activeDockBackdrop: LiquidGlassBackdropState?,
    smoothedClassicTopBarCollapse: Float,
    measuredClassicTopBarHeightPx: Int,
    onMeasuredHeightPx: (Int) -> Unit,
    classicTopBarInteractionsEnabled: Boolean,
    totalBalance: Double,
    userSettings: UserSettings,
    updateUiState: AppUpdateUiState,
    hasContextualVaultActions: Boolean,
    onBackClick: () -> Unit,
    onMenuClick: () -> Unit,
    onOpenInsights: () -> Unit,
    onShieldClick: () -> Unit,
    onUpdateIndicatorClick: () -> Unit,
    onToggleStealth: () -> Unit,
    onContextualEdit: () -> Unit,
    onContextualDelete: () -> Unit,
    onClearContextualActions: () -> Unit
) {
    val density = LocalDensity.current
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
                    .onSizeChanged { onMeasuredHeightPx(it.height) }
                    .graphicsLayer {
                        val p = if (isInsideCard) smoothedClassicTopBarCollapse else 0f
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
                    title = resolveMainAppTopBarTitle(
                        currentRoute = currentRoute,
                        isArabic = isArabic,
                        isEditingGold = isEditingGold
                    ),
                    canGoBack = isSubScreen,
                    onBackClick = {
                        if (classicTopBarInteractionsEnabled) onBackClick()
                    },
                    onMenuClick = {
                        if (classicTopBarInteractionsEnabled) onMenuClick()
                    },
                    totalBalance = totalBalance,
                    showMoneyBag = isInsideCard && currentRoute !in setOf("insights", "assets_vault", "gold_asset_editor"),
                    onOpenInsights = {
                        if (classicTopBarInteractionsEnabled) onOpenInsights()
                    },
                    showScreenshotShield = currentRoute == "cards",
                    isScreenshotProtected = userSettings.screenshotProtectionEnabled,
                    onShieldClick = {
                        if (classicTopBarInteractionsEnabled) onShieldClick()
                    },
                    updateUiState = updateUiState,
                    onUpdateIndicatorClick = {
                        if (classicTopBarInteractionsEnabled) onUpdateIndicatorClick()
                    },
                    isStealthMode = userSettings.stealthMode,
                    onToggleStealth = {
                        if (classicTopBarInteractionsEnabled) onToggleStealth()
                    },
                    hasContextualActions = hasContextualVaultActions,
                    onContextualEdit = onContextualEdit,
                    onContextualDelete = onContextualDelete,
                    onClearContextualActions = onClearContextualActions,
                    floatingGlass = !isDemoRoute && !isInOpaqueSettingsRoute && !isInsideCard,
                    solidOpaqueBackground = isInOpaqueSettingsRoute,
                    forceLightForeground = isDemoRoute && LiquidGlassTheme.colors.isDark
                )
            }
        }
    }
}

@Composable
internal fun MainAppBottomBarHost(
    showNavRail: Boolean,
    isOnHubTabs: Boolean,
    isInsideCard: Boolean,
    currentRoute: String,
    activeDockBackdrop: LiquidGlassBackdropState?,
    isRefreshingSquareMarket: Boolean,
    pendingSmsCount: Int,
    onRouteSelect: (String) -> Unit,
    onQuickAddClick: () -> Unit
) {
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
                            onRouteSelect = onRouteSelect,
                            isRefreshingSquare = isRefreshingSquareMarket,
                            onQuickAddClick = onQuickAddClick
                        )
                    }
                    BottomDockMode.CARD_INNER -> {
                        LiquidGlassBottomBar(
                            currentRoute = currentRoute,
                            pendingSmsCount = pendingSmsCount,
                            onRouteSelect = onRouteSelect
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

@Composable
internal fun MainAppEdgeFadeHost(
    showNavRail: Boolean,
    isOnHubTabs: Boolean,
    isInsideCard: Boolean,
    currentRoute: String,
    hubRoutes: List<String>,
    innerPadding: PaddingValues,
    rememberedNonHubTopPadding: Dp,
    rememberedHubBottomPadding: Dp,
    rememberedCardBottomPadding: Dp,
    smoothedClassicTopBarCollapse: Float,
    userSettings: UserSettings,
    activeDockBackdrop: LiquidGlassBackdropState?
) {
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

@Composable
internal fun MainAppRouteTransitionHost(
    currentRoute: String,
    hubRoutes: List<String>,
    cardInnerRoutes: List<String>,
    allSettingsRoutes: Set<String>,
    showNavRail: Boolean,
    navBarBottomDp: Dp,
    rememberedNonHubTopPadding: Dp,
    rememberedHubBottomPadding: Dp,
    rememberedCardBottomPadding: Dp,
    reduceMotion: Boolean,
    content: @Composable (activeRoute: String) -> Unit
) {
    val dimens = LocalAdaptiveDimens.current
    val hubTabOrder = remember { listOf("cards", "keys", "ccps", "square") }
    val isRtlLayout = LocalLayoutDirection.current == LayoutDirection.Rtl
    val hubSaveableStateHolder = rememberSaveableStateHolder()

    AnimatedContent(
        targetState = currentRoute,
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds(),
        transitionSpec = {
            if (reduceMotion) {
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
        CompositionLocalProvider(LocalEdgeFadeOuterPadding provides activeOuterPadding) {
            val routeBody: @Composable () -> Unit = {
                if (activeRoute in hubRoutes) {
                    hubSaveableStateHolder.SaveableStateProvider(activeRoute) {
                        content(activeRoute)
                    }
                } else {
                    content(activeRoute)
                }
            }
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
    }
}

@Composable
internal fun MainAppUnauthenticatedStage(
    isLocked: Boolean,
    isAwaitingLockGate: Boolean,
    authTransitionState: AuthTransitionState,
    hasLocalAccount: Boolean,
    isRestoringCloud: Boolean,
    userSettings: UserSettings,
    googleAuthState: GoogleAuthUiState,
    savedAuthAccount: SavedAuthAccount?,
    isArabic: Boolean,
    viewModel: VaultixViewModel
) {
    val context = LocalContext.current
    val activeStrings = AppStrings.current
    when {
        isLocked -> {
            LockScreen(
                onBiometricUnlock = { viewModel.unlockAppByBiometrics() },
                onFallbackDisableLock = { viewModel.disableBiometricsAndUnlock() }
            )
        }
        isAwaitingLockGate -> {
            GlassBackground(modifier = Modifier.fillMaxSize()) {}
        }
        authTransitionState is AuthTransitionState.Active -> {
            AuthTransitionLuxuryScreen(
                state = authTransitionState,
                isArabic = activeStrings is ArabicStrings
            )
        }
        !hasLocalAccount -> {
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
                onToggleTheme = { viewModel.setThemeMode(if (isAuthDarkTheme) "LIGHT" else "DARK") },
                onGoogleSignIn = { viewModel.signInWithGoogle(context) },
                onEmailSignIn = { email, password -> viewModel.signInWithEmailAccount(context, email, password) },
                onEmailSignUp = { firstName, lastName, username, email, password ->
                    viewModel.signUpWithEmailAccount(context, firstName, lastName, username, email, password)
                },
                onSendPasswordReset = { email, onResult -> viewModel.sendPasswordResetEmail(context, email, onResult) },
                onClearAuthError = { viewModel.clearAuthError() },
                onContinueSignedInGoogle = { viewModel.continueWithSignedInGoogleAccount() },
                onGoogleSignOut = { viewModel.signOutGoogleAccount(context, clearQuickResume = true) },
                onCreateGuestAccount = { guestUsername -> viewModel.activateLocalAccount(username = guestUsername) }
            )
        }
        isRestoringCloud -> {
            CloudSessionRestoringScreen(isArabic = isArabic)
        }
    }
}
