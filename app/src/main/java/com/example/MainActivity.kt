package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.telemetry.DeveloperTelemetryManager
import com.example.ui.screens.MainAppScreen
import com.example.ui.theme.LiquidGlassOpticsConfig
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.VaultixTheme
import com.example.viewmodel.VaultixViewModel

class MainActivity : FragmentActivity() {
    private var pendingLaunchIntent by mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DeveloperTelemetryManager.installUncaughtExceptionHandler(applicationContext)
        pendingLaunchIntent = intent
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }

        setContent {
            val viewModel: VaultixViewModel = viewModel()
            val userSettings by viewModel.settings.collectAsState()

            val isDarkTheme = when (userSettings.themeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> isSystemInDarkTheme()
            }

            VaultixTheme(
                darkTheme = isDarkTheme,
                designStyle = userSettings.designStyle,
                isArabic = userSettings.language == "ar",
                amoledBlackEnabled = userSettings.amoledBlackEnabled,
                glassIntensity = userSettings.glassIntensity,
                cornerStyle = userSettings.cornerStyle,
                fontStylePreference = userSettings.fontStylePreference,
                tabularNumbersEnabled = userSettings.tabularNumbersEnabled,
                layoutDensity = userSettings.layoutDensity,
                reduceMotionEnabled = userSettings.reduceMotionEnabled,
                powerSavingModeEnabled = userSettings.powerSavingModeEnabled,
                hapticFeedbackEnabled = userSettings.hapticFeedbackEnabled,
                liquidGlassOptics = LiquidGlassOpticsConfig(
                    enabled = userSettings.liquidGlassLabEnabled,
                    cornerRadiusDp = userSettings.liquidGlassCornerRadiusDp,
                    blurRadiusDp = userSettings.liquidGlassBlurRadiusDp,
                    refractionStrength = userSettings.liquidGlassRefractionStrength,
                    edgeFalloff = userSettings.liquidGlassEdgeFalloff,
                    lensZoom = userSettings.liquidGlassLensZoom,
                    refractionCurve = userSettings.liquidGlassRefractionCurve,
                    chromaticDispersion = userSettings.liquidGlassChromaticDispersion,
                    specularStrength = userSettings.liquidGlassSpecularStrength,
                    tintAlpha = userSettings.liquidGlassTintAlpha,
                    accentGlowAlpha = userSettings.liquidGlassAccentGlowAlpha
                )
            ) {
                val activeGlassColors = LiquidGlassTheme.colors
                val useLightNavBarIcons = activeGlassColors.bgStart.luminance() >= 0.5f
                var useDarkStatusBarIcons by remember { mutableStateOf(false) }
                val view = LocalView.current

                if (!view.isInEditMode) {
                    LaunchedEffect(useDarkStatusBarIcons, useLightNavBarIcons) {
                        enableEdgeToEdge(
                            statusBarStyle = if (useDarkStatusBarIcons) {
                                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                            } else {
                                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                            },
                            navigationBarStyle = if (useLightNavBarIcons) {
                                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                            } else {
                                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                            }
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            window.isStatusBarContrastEnforced = false
                            window.isNavigationBarContrastEnforced = false
                        }
                        val controller = WindowCompat.getInsetsController(window, view)
                        if (controller.isAppearanceLightStatusBars != useDarkStatusBarIcons) {
                            controller.isAppearanceLightStatusBars = useDarkStatusBarIcons
                        }
                        if (controller.isAppearanceLightNavigationBars != useLightNavBarIcons) {
                            controller.isAppearanceLightNavigationBars = useLightNavBarIcons
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Transparent
                ) {
                    val density = androidx.compose.ui.platform.LocalDensity.current
                    val layoutDir = androidx.compose.ui.platform.LocalLayoutDirection.current
                    val statusTopPx = WindowInsets.statusBars.getTop(density)
                    val cutoutTopPx = WindowInsets.displayCutout.getTop(density)
                    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
                    val cutoutBottomPx = WindowInsets.displayCutout.getBottom(density)
                    val gestureBottomPx = WindowInsets.systemGestures.getBottom(density)
                    val safeLeftPx = maxOf(
                        WindowInsets.safeDrawing.getLeft(density, layoutDir),
                        WindowInsets.displayCutout.getLeft(density, layoutDir)
                    )
                    val safeRightPx = maxOf(
                        WindowInsets.safeDrawing.getRight(density, layoutDir),
                        WindowInsets.displayCutout.getRight(density, layoutDir)
                    )
                    val rootSafeInsets = with(density) {
                        com.example.ui.theme.RootSafeAreaInsets(
                            top = maxOf(statusTopPx, cutoutTopPx).toDp(),
                            bottom = maxOf(navBottomPx, cutoutBottomPx, gestureBottomPx).toDp(),
                            left = safeLeftPx.toDp(),
                            right = safeRightPx.toDp()
                        )
                    }
                    androidx.compose.runtime.CompositionLocalProvider(
                        com.example.ui.theme.LocalRootSafeAreaInsets provides rootSafeInsets,
                        com.example.ui.theme.LocalUseDarkStatusBarIcons provides useDarkStatusBarIcons,
                        com.example.ui.theme.LocalUseDarkNavBarIcons provides useLightNavBarIcons
                    ) {
                        MainAppScreen(
                            viewModel = viewModel,
                            launchIntent = pendingLaunchIntent,
                            onConsumeLaunchIntent = { pendingLaunchIntent = null },
                            onSystemStatusBarDarkIconsChanged = { darkIcons ->
                                useDarkStatusBarIcons = darkIcons
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingLaunchIntent = intent
    }
}


