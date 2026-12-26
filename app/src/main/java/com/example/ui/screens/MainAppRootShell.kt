package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.ModalBlurBackdropHost
import com.example.ui.components.VaultixStartInOverlay
import com.example.ui.components.VaultixStartInState
import com.example.ui.components.rememberModalBlurController
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.EnglishStrings
import com.example.ui.i18n.LocalStealthMode
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalBreathingGlowEnabled
import com.example.ui.theme.LocalModalBlurController
import com.example.ui.theme.LocalScreenshotProtection
import com.example.viewmodel.AuthTransitionState
import com.example.viewmodel.VaultixViewModel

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

    val disableMotion = userSettings.reduceMotionEnabled || userSettings.powerSavingModeEnabled
    var showStartIn by remember {
        mutableStateOf(!VaultixStartInState.hasPlayedInProcess && !disableMotion)
    }
    LaunchedEffect(disableMotion) {
        if (disableMotion && showStartIn) {
            VaultixStartInState.hasPlayedInProcess = true
            showStartIn = false
        }
    }

    CompositionLocalProvider(
        LocalStrings provides activeStrings,
        LocalLayoutDirection provides layoutDirection,
        LocalStealthMode provides userSettings.stealthMode,
        LocalBreathingGlowEnabled provides (userSettings.breathingGlowEnabled && !userSettings.powerSavingModeEnabled),
        LocalScreenshotProtection provides isScreenshotProtected,
        LocalModalBlurController provides modalBlurController
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            ModalBlurBackdropHost(
                controller = modalBlurController,
                modifier = Modifier.fillMaxSize()
            ) {
                AnimatedContent(
                    targetState = rootStage,
                    transitionSpec = {
                        if (disableMotion) {
                            fadeIn(tween(durationMillis = 0)).togetherWith(fadeOut(tween(durationMillis = 0)))
                        } else {
                            (fadeIn(tween(durationMillis = 180, delayMillis = 80, easing = FastOutSlowInEasing)) +
                                scaleIn(
                                    initialScale = 0.99f,
                                    animationSpec = tween(durationMillis = 180, delayMillis = 80, easing = FastOutSlowInEasing)
                                ))
                                .togetherWith(
                                    fadeOut(tween(durationMillis = 80, easing = FastOutSlowInEasing))
                                )
                        }
                    },
                    label = "app_root_stage_transition"
                ) { stage ->
                    if (stage == AppRootStage.AUTHENTICATED_VAULT) {
                        key(activeVaultSessionKey) {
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
                    } else {
                        MainAppUnauthenticatedStage(
                            isLocked = stage == AppRootStage.LOCKED,
                            isAwaitingLockGate = stage == AppRootStage.AWAITING_LOCK_GATE,
                            authTransitionState = authTransitionState,
                            hasLocalAccount = userSettings.hasLocalAccount,
                            isRestoringCloud = stage == AppRootStage.RESTORING_CLOUD,
                            userSettings = userSettings,
                            googleAuthState = googleAuthState,
                            savedAuthAccount = savedAuthAccount,
                            isArabic = isArabic,
                            viewModel = viewModel
                        )
                    }
                }
            }

            if (showStartIn) {
                VaultixStartInOverlay(
                    onFinished = {
                        VaultixStartInState.hasPlayedInProcess = true
                        showStartIn = false
                    }
                )
            }
        }
    }
}

internal tailrec fun Context.isHostActivityChangingConfigurations(): Boolean = when (this) {
    is Activity -> isChangingConfigurations
    is ContextWrapper -> baseContext.isHostActivityChangingConfigurations()
    else -> false
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}
