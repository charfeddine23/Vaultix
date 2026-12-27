package com.example.ui.components

import android.content.Context
import android.content.ContextWrapper
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.ComponentDialog
import androidx.activity.OnBackPressedCallback
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.findViewTreeViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.findViewTreeSavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.R
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAppearanceVisualConfig
import com.example.ui.theme.LocalBaseThemeColors
import com.example.ui.theme.LocalForceOpaqueSettings
import com.example.ui.theme.LocalFullBlurDialogActive
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.LocalModalBlurController
import com.example.ui.theme.LocalReduceMotionEnabled
import com.example.ui.theme.LocalRootSafeAreaInsets
import com.example.ui.theme.LocalScreenshotProtection
import com.example.ui.theme.LocalUseDarkNavBarIcons
import com.example.ui.theme.LocalUseDarkStatusBarIcons
import com.example.ui.theme.ModalBlurController
import com.example.ui.theme.resolveFullBlurDialogColors

@Immutable
data class EffectiveSafeInsets(
    val top: Dp,
    val bottom: Dp,
    val start: Dp,
    val end: Dp,
    val imeBottom: Dp
)

@Composable
fun rememberEffectiveSafeInsets(): EffectiveSafeInsets {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val root = LocalRootSafeAreaInsets.current

    val localTopPx = maxOf(
        WindowInsets.statusBars.getTop(density),
        WindowInsets.displayCutout.getTop(density)
    )
    val localBottomPx = maxOf(
        WindowInsets.navigationBars.getBottom(density),
        WindowInsets.displayCutout.getBottom(density),
        WindowInsets.systemGestures.getBottom(density)
    )
    val localLeftPx = maxOf(
        WindowInsets.safeDrawing.getLeft(density, layoutDirection),
        WindowInsets.displayCutout.getLeft(density, layoutDirection)
    )
    val localRightPx = maxOf(
        WindowInsets.safeDrawing.getRight(density, layoutDirection),
        WindowInsets.displayCutout.getRight(density, layoutDirection)
    )
    val imeBottomPx = WindowInsets.ime.getBottom(density)

    return with(density) {
        val leftDp = maxOf(localLeftPx.toDp(), root.left)
        val rightDp = maxOf(localRightPx.toDp(), root.right)
        val startDp = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) rightDp else leftDp
        val endDp = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) leftDp else rightDp
        EffectiveSafeInsets(
            top = maxOf(localTopPx.toDp(), root.top),
            bottom = maxOf(localBottomPx.toDp(), root.bottom),
            start = startDp,
            end = endDp,
            imeBottom = imeBottomPx.toDp()
        )
    }
}

private fun Context.findActivityWindow(): android.view.Window? {
    var cur: Context? = this
    while (cur is ContextWrapper) {
        if (cur is android.app.Activity) return cur.window
        cur = cur.baseContext
    }
    return null
}

internal fun configureWindowEdgeToEdge(
    dialogWindow: android.view.Window,
    useLightStatusIcons: Boolean,
    useLightNavIcons: Boolean,
    isSecure: Boolean
) {
    runCatching {
        WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
        dialogWindow.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        dialogWindow.setGravity(Gravity.FILL)
        dialogWindow.addFlags(
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS
        )
        dialogWindow.clearFlags(
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_DIM_BEHIND
        )
        dialogWindow.setFormat(PixelFormat.TRANSLUCENT)
        if (isSecure) {
            dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        @Suppress("DEPRECATION")
        dialogWindow.statusBarColor = android.graphics.Color.TRANSPARENT
        @Suppress("DEPRECATION")
        dialogWindow.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            dialogWindow.isStatusBarContrastEnforced = false
            dialogWindow.isNavigationBarContrastEnforced = false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val attrs = dialogWindow.attributes
            val targetCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            if (attrs.layoutInDisplayCutoutMode != targetCutoutMode) {
                attrs.layoutInDisplayCutoutMode = targetCutoutMode
                dialogWindow.attributes = attrs
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            dialogWindow.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        } else {
            @Suppress("DEPRECATION")
            dialogWindow.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        val controller = WindowCompat.getInsetsController(dialogWindow, dialogWindow.decorView)
        if (controller.isAppearanceLightStatusBars != useLightStatusIcons) {
            controller.isAppearanceLightStatusBars = useLightStatusIcons
        }
        if (controller.isAppearanceLightNavigationBars != useLightNavIcons) {
            controller.isAppearanceLightNavigationBars = useLightNavIcons
        }
        ViewCompat.requestApplyInsets(dialogWindow.decorView)
    }
}

internal fun configureEdgeToEdgeDialogWindow(view: View) {
    val dialogWindow = (view.parent as? DialogWindowProvider)?.window ?: return
    runCatching {
        WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
        dialogWindow.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        dialogWindow.setGravity(Gravity.FILL)
        dialogWindow.addFlags(
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS
        )
        dialogWindow.clearFlags(
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_DIM_BEHIND
        )
        @Suppress("DEPRECATION")
        dialogWindow.statusBarColor = android.graphics.Color.TRANSPARENT
        @Suppress("DEPRECATION")
        dialogWindow.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            dialogWindow.isStatusBarContrastEnforced = false
            dialogWindow.isNavigationBarContrastEnforced = false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val attrs = dialogWindow.attributes
            val targetCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            if (attrs.layoutInDisplayCutoutMode != targetCutoutMode) {
                attrs.layoutInDisplayCutoutMode = targetCutoutMode
                dialogWindow.attributes = attrs
            }
        }
        ViewCompat.requestApplyInsets(dialogWindow.decorView)
    }
}

private val LocalHostDialogWindow = androidx.compose.runtime.compositionLocalOf<android.view.Window?> { null }

/**
 * Full-screen edge-to-edge modal Dialog backed by [Theme.Vaultix.EdgeToEdgeDialog] (`windowIsFloating = false`).
 * Eliminates Compose's default floating DialogWindowTheme inset-zeroing, top black status bar seams,
 * and OEM vertical/bottom clipping across all bottom sheets and centered modal cards.
 */
@Composable
fun VaultixEdgeToEdgeDialog(
    onDismissRequest: () -> Unit,
    dismissOnBackPress: Boolean = true,
    securePolicy: SecureFlagPolicy = SecureFlagPolicy.Inherit,
    useFallbackScrim: Boolean = true,
    content: @Composable () -> Unit
) {
    val hostView = LocalView.current
    val context = LocalContext.current
    val composition = rememberCompositionContext()
    val currentOnDismiss by rememberUpdatedState(onDismissRequest)
    val currentDismissOnBack by rememberUpdatedState(dismissOnBackPress)
    val currentUseFallbackScrim by rememberUpdatedState(useFallbackScrim)
    val currentContent by rememberUpdatedState(content)
    val layoutDirection = LocalLayoutDirection.current
    val screenshotProtected = LocalScreenshotProtection.current
    val useLightStatusIcons = LocalUseDarkStatusBarIcons.current
    val useLightNavIcons = LocalUseDarkNavBarIcons.current

    val isSecure = when (securePolicy) {
        SecureFlagPolicy.SecureOn -> true
        SecureFlagPolicy.SecureOff -> false
        SecureFlagPolicy.Inherit -> {
            val hostWindowFlags = context.findActivityWindow()?.attributes?.flags ?: 0
            screenshotProtected || ((hostWindowFlags and WindowManager.LayoutParams.FLAG_SECURE) != 0)
        }
    }

    val dialogHolder = remember(hostView, context) {
        val dialog = ComponentDialog(context, R.style.Theme_Vaultix_EdgeToEdgeDialog)
        val composeView = ComposeView(context).apply {
            setViewTreeLifecycleOwner(hostView.findViewTreeLifecycleOwner())
            setViewTreeViewModelStoreOwner(hostView.findViewTreeViewModelStoreOwner())
            setViewTreeSavedStateRegistryOwner(hostView.findViewTreeSavedStateRegistryOwner())
            setParentCompositionContext(composition)
        }
        dialog.setCanceledOnTouchOutside(false)
        dialog.setCancelable(false)
        dialog.onBackPressedDispatcher.addCallback(
            dialog,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (currentDismissOnBack) {
                        currentOnDismiss()
                    }
                }
            }
        )
        dialog.setContentView(
            composeView,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        composeView.setContent {
            val isDark = LiquidGlassTheme.colors.isDark
            val hasFullBlurHost = LocalModalBlurController.current?.isBlurred == true
            CompositionLocalProvider(LocalHostDialogWindow provides dialog.window) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (currentUseFallbackScrim && !hasFullBlurHost) {
                                Modifier.background(
                                    Color(0xFF040812).copy(alpha = if (isDark) 0.58f else 0.42f)
                                )
                            } else {
                                Modifier
                            }
                        )
                ) {
                    currentContent()
                }
            }
        }
        Pair(dialog, composeView)
    }

    val dialog = dialogHolder.first
    val composeView = dialogHolder.second

    if (!hostView.isInEditMode) {
        SideEffect {
            composeView.layoutDirection = when (layoutDirection) {
                androidx.compose.ui.unit.LayoutDirection.Rtl -> View.LAYOUT_DIRECTION_RTL
                androidx.compose.ui.unit.LayoutDirection.Ltr -> View.LAYOUT_DIRECTION_LTR
            }
            dialog.window?.let { win ->
                configureWindowEdgeToEdge(
                    dialogWindow = win,
                    useLightStatusIcons = useLightStatusIcons,
                    useLightNavIcons = useLightNavIcons,
                    isSecure = isSecure
                )
            }
        }
    }

    DisposableEffect(dialog) {
        runCatching { dialog.show() }
        onDispose {
            runCatching { composeView.disposeComposition() }
            runCatching { dialog.dismiss() }
        }
    }
}

/**
 * Safe centered modal container enforcing Activity + Dialog hardware safe-area padding
 * (`top`, `bottom`, `start`, `end`, and `imeBottom`) plus constrained `maxHeight` so no centered
 * dialog can ever clip under the status bar, camera cutout, or bottom navigation/gesture bar.
 */
@Composable
fun SafeCenteredDialogBackdrop(
    onDismiss: () -> Unit,
    dismissEnabled: Boolean = true,
    horizontalPadding: Dp = 18.dp,
    verticalPadding: Dp = 16.dp,
    maxWidth: Dp = 460.dp,
    content: @Composable BoxScope.(maxCardHeight: Dp) -> Unit
) {
    val safe = rememberEffectiveSafeInsets()
    val topPad = maxOf(safe.top, 24.dp) + verticalPadding
    val bottomClearance = maxOf(safe.imeBottom, maxOf(safe.bottom, 22.dp)) + verticalPadding
    val startPad = safe.start + horizontalPadding
    val endPad = safe.end + horizontalPadding

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                enabled = dismissEnabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(
                start = startPad,
                end = endPad,
                top = topPad,
                bottom = bottomClearance
            ),
        contentAlignment = Alignment.Center
    ) {
        val boundedHeight = maxHeight.coerceAtLeast(220.dp)
        Box(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .heightIn(max = boundedHeight)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            content(boundedHeight)
        }
    }
}

@Composable
fun rememberModalBlurController(): ModalBlurController = remember { ModalBlurController() }

/**
 * Wraps the main Activity content tree so whenever any full-blur modal (data-entry or update dialog)
 * is open, the entire underlying screen blurs 100% via hardware RenderEffect (API 31+) with an
 * atmospheric frosted scrim fallback for older Android versions.
 */
@Composable
fun ModalBlurBackdropHost(
    controller: ModalBlurController,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val reduceMotion = LocalReduceMotionEnabled.current
    val powerSaving = com.example.ui.theme.LocalPowerSavingMode.current
    val isDark = LiquidGlassTheme.colors.isDark
    val isBlurred = controller.isBlurred
    val animatedBlurDp by animateFloatAsState(
        targetValue = if (isBlurred && !powerSaving) 38f else 0f,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else 130,
            easing = FastOutSlowInEasing
        ),
        label = "modal_host_full_blur"
    )
    val animatedFallbackScrim by animateFloatAsState(
        targetValue = if (isBlurred) {
            if (!powerSaving && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (isDark) 0.30f else 0.20f
            } else {
                if (isDark) 0.58f else 0.44f
            }
        } else {
            0f
        },
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else 130,
            easing = FastOutSlowInEasing
        ),
        label = "modal_host_scrim"
    )

    val blurModifier = if (!powerSaving && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && animatedBlurDp > 0.5f) {
        Modifier.blur(
            radius = animatedBlurDp.dp,
            edgeTreatment = BlurredEdgeTreatment.Rectangle
        )
    } else {
        Modifier
    }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(blurModifier),
            content = content
        )
        if (animatedFallbackScrim > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isDark) {
                            Color(0xFF040812).copy(alpha = animatedFallbackScrim)
                        } else {
                            Color(0xFF0F172A).copy(alpha = animatedFallbackScrim)
                        }
                    )
            )
        }
    }
}

/**
 * Replaces raw transparency inside data-entry dialogs & update modals with 100% real-time blur:
 * 1. Acquires [LocalModalBlurController] so the entire Activity host blurs at 44dp behind the dialog.
 * 2. Configures edge-to-edge translucent window without status/nav seams.
 * 3. Provides solid opaque inner surfaces (cards, inputs, pills) with a frosted crystal dialog shell on API 31+
 *    (and 100% opaque fallback on API < 31) so sharp underlying UI never bleeds through.
 */
@Composable
fun ProvideFullBlurDialogSurface(
    content: @Composable () -> Unit
) {
    val blurController = LocalModalBlurController.current
    DisposableEffect(blurController) {
        blurController?.acquire()
        onDispose {
            blurController?.release()
        }
    }

    val baseThemeColors = LocalBaseThemeColors.current
    val visualConfig = LocalAppearanceVisualConfig.current
    val powerSaving = com.example.ui.theme.LocalPowerSavingMode.current
    val hardwareBlurSupported = !powerSaving && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val dialogColors = remember(baseThemeColors, visualConfig.amoledBlackEnabled, hardwareBlurSupported) {
        baseThemeColors.resolveFullBlurDialogColors(
            amoledBlack = visualConfig.amoledBlackEnabled,
            isHardwareBlurSupported = hardwareBlurSupported
        )
    }
    val modalVisualConfig = remember(visualConfig) {
        visualConfig.copy(
            glassIntensity = "SOLID",
            liquidGlassOptics = visualConfig.liquidGlassOptics.copy(enabled = false)
        )
    }

    val view = LocalView.current
    val hostDialogWindow = LocalHostDialogWindow.current
    if (!view.isInEditMode) {
        SideEffect {
            configureEdgeToEdgeDialogWindow(view)
            val dialogWindow = (view.parent as? DialogWindowProvider)?.window ?: hostDialogWindow ?: return@SideEffect
            runCatching {
                dialogWindow.setFormat(PixelFormat.TRANSLUCENT)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    val params = dialogWindow.attributes
                    if (params.blurBehindRadius != 0) {
                        params.blurBehindRadius = 0
                        dialogWindow.attributes = params
                    }
                    dialogWindow.setBackgroundBlurRadius(0)
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalLiquidGlass provides dialogColors,
        LocalForceOpaqueSettings provides true,
        LocalFullBlurDialogActive provides true,
        LocalAppearanceVisualConfig provides modalVisualConfig,
        content = content
    )
}



