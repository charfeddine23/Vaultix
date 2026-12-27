package com.example.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class ThemeSurfaceEffect {
    AURORA_GLASS,
    NEUMORPHIC,
    BRUTALIST_LUXURY,
    BLUEPRINT_GRID,
    HOLOGRAPHIC_PRISM,
    RETRO_NOIR,
    MINIMAL_FLAT,
    METALLIC_SHEEN
}

@Immutable
data class LiquidGlassColors(
    val isDark: Boolean,
    val designStyle: String = "LIQUID_GLASS",
    val bgStart: Color,
    val bgCenter: Color,
    val bgEnd: Color,
    val glassSurface: Color,
    val glassCard: Color,
    val dialogBackground: Color,
    val glassBorder: Color,
    val glassBorderSubtle: Color,
    val primaryNeon: Color,
    val secondaryNeon: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val successColor: Color,
    val warningColor: Color,
    val errorColor: Color,
    val glassHighlightBrush: Brush,
    val surfaceEffect: ThemeSurfaceEffect = ThemeSurfaceEffect.AURORA_GLASS
) {
    val isNeumorphic: Boolean
        get() = designStyle == "NEUMORPHISM" || surfaceEffect == ThemeSurfaceEffect.NEUMORPHIC

    val adaptiveCyan: Color get() = if (isDark) CyanNeon else CyanLight
    val adaptiveBlue: Color get() = if (isDark) BlueNeon else BlueLight
    val adaptiveEmerald: Color get() = if (isDark) EmeraldNeon else EmeraldLight
    val adaptiveAmber: Color get() = if (isDark) AmberNeon else AmberLight
    val adaptiveRose: Color get() = if (isDark) RoseNeon else RoseLight
    val adaptiveIndigo: Color get() = if (isDark) Color(0xFF818CF8) else IndigoLight
}

fun Color.contrastInk(): Color = if (luminance() > 0.42f) Color(0xFF0A1220) else Color.White

val DarkLiquidGlassColors = LiquidGlassColors(
    isDark = true,
    designStyle = "LIQUID_GLASS",
    bgStart = DarkBgStart,
    bgCenter = DarkBgCenter,
    bgEnd = DarkBgEnd,
    glassSurface = GlassDarkSurface,
    glassCard = GlassDarkCard,
    dialogBackground = Color(0xFF111424), // Clean deep midnight sheet surface
    glassBorder = GlassDarkBorder,
    glassBorderSubtle = GlassDarkBorderSubtle,
    primaryNeon = CyanNeon,
    secondaryNeon = BlueNeon,
    textPrimary = TextDarkPrimary,
    textSecondary = TextDarkSecondary,
    textMuted = TextDarkMuted,
    successColor = EmeraldNeon,
    warningColor = AmberNeon,
    errorColor = RoseNeon,
    glassHighlightBrush = GlassHighlightGradient
)

val LightLiquidGlassColors = LiquidGlassColors(
    isDark = false,
    designStyle = "LIQUID_GLASS",
    bgStart = LightBgStart,
    bgCenter = LightBgCenter,
    bgEnd = LightBgEnd,
    glassSurface = GlassLightSurface,
    glassCard = GlassLightCard,
    dialogBackground = Color(0xFFFFFFFF), // Pure porcelain white sheet
    glassBorder = GlassLightBorder,
    glassBorderSubtle = GlassLightBorderSubtle,
    primaryNeon = CyanLight,
    secondaryNeon = BlueLight,
    textPrimary = TextLightPrimary,
    textSecondary = TextLightSecondary,
    textMuted = TextLightMuted,
    successColor = EmeraldLight,
    warningColor = AmberLight,
    errorColor = RoseLight,
    glassHighlightBrush = GlassHighlightGradient
)

val DarkNeumorphicColors = LiquidGlassColors(
    isDark = true,
    designStyle = "NEUMORPHISM",
    bgStart = NeuDarkBackground,
    bgCenter = NeuDarkBackground,
    bgEnd = NeuDarkBackground,
    glassSurface = Color(0xFF181C24), // Recessed inner widget surface
    glassCard = NeuDarkCard,          // 0xFF202530 extruded card surface
    dialogBackground = NeuDarkCard,
    glassBorder = NeuDarkHighlight.copy(alpha = 0.5f),
    glassBorderSubtle = NeuDarkHighlight.copy(alpha = 0.25f),
    primaryNeon = NeuRoyalBlueDark,
    secondaryNeon = Color(0xFF60A5FA),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    textMuted = Color(0xFF64748B),
    successColor = NeuVibrantGreenDark,
    warningColor = Color(0xFFF59E0B),
    errorColor = NeuBurntCoralDark,
    glassHighlightBrush = GlassHighlightGradient,
    surfaceEffect = ThemeSurfaceEffect.NEUMORPHIC
)

val LightNeumorphicColors = LiquidGlassColors(
    isDark = false,
    designStyle = "NEUMORPHISM",
    bgStart = NeuLightBackground,
    bgCenter = NeuLightBackground,
    bgEnd = NeuLightBackground,
    glassSurface = Color(0xFFE1E8F2), // Subtly recessed soft slate surface inside cards
    glassCard = NeuLightCard,
    dialogBackground = Color(0xFFF3F6FA),
    glassBorder = NeuLightDarkShadow.copy(alpha = 0.48f),
    glassBorderSubtle = NeuLightDarkShadow.copy(alpha = 0.30f),
    primaryNeon = NeuRoyalBlue,
    secondaryNeon = Color(0xFF1E40AF),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF334155),
    textMuted = Color(0xFF64748B),
    successColor = NeuVibrantGreen,
    warningColor = AmberLight,
    errorColor = NeuBurntCoral,
    glassHighlightBrush = GlassHighlightGradient,
    surfaceEffect = ThemeSurfaceEffect.NEUMORPHIC
)

@Immutable
data class LiquidGlassOpticsConfig(
    val enabled: Boolean = false,
    val cornerRadiusDp: Float = 26f,
    val blurRadiusDp: Float = 22f,
    val refractionStrength: Float = 16f,
    val edgeFalloff: Float = 0.28f,
    val lensZoom: Float = 1.04f,
    val refractionCurve: Float = 2.2f,
    val chromaticDispersion: Float = 0.08f,
    val specularStrength: Float = 0.85f,
    val tintAlpha: Float = 0.40f,
    val accentGlowAlpha: Float = 0.24f
)

@Immutable
data class AppearanceVisualConfig(
    val amoledBlackEnabled: Boolean = false,
    val glassIntensity: String = "BALANCED",
    val cornerStyle: String = "ROUNDED",
    val layoutDensity: String = "COMFORTABLE",
    val reduceMotionEnabled: Boolean = false,
    val powerSavingModeEnabled: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true,
    val tabularNumbersEnabled: Boolean = false,
    val fontStylePreference: String = "DEFAULT",
    val liquidGlassOptics: LiquidGlassOpticsConfig = LiquidGlassOpticsConfig()
)

fun LiquidGlassColors.applyAppearanceOverrides(
    amoledBlack: Boolean,
    glassIntensity: String,
    liquidGlassOptics: LiquidGlassOpticsConfig = LiquidGlassOpticsConfig()
): LiquidGlassColors {
    val withAmoled = if (amoledBlack && isDark) {
        if (isNeumorphic && !liquidGlassOptics.enabled) {
            copy(
                bgStart = Color(0xFF0A0C10),
                bgCenter = Color(0xFF0A0C10),
                bgEnd = Color(0xFF0A0C10),
                glassCard = Color(0xFF131722),
                glassSurface = Color(0xFF0E1118),
                dialogBackground = Color(0xFF121620),
                glassBorderSubtle = glassBorderSubtle.copy(alpha = maxOf(glassBorderSubtle.alpha, 0.28f))
            )
        } else {
            copy(
                bgStart = Color.Black,
                bgCenter = Color(0xFF040407),
                bgEnd = Color.Black,
                glassCard = Color(0xFF0A0C12).copy(alpha = glassCard.alpha.coerceAtLeast(0.45f)),
                glassSurface = Color(0xFF10131C).copy(alpha = glassSurface.alpha.coerceAtLeast(0.42f)),
                dialogBackground = Color(0xFA050608),
                glassBorderSubtle = glassBorderSubtle.copy(alpha = maxOf(glassBorderSubtle.alpha, 0.24f))
            )
        }
    } else {
        this
    }

    if (liquidGlassOptics.enabled) {
        val specularScale = (liquidGlassOptics.specularStrength / 0.85f).coerceIn(0.55f, 1.5f)
        val borderAlpha = (0.38f * specularScale).coerceIn(0.24f, 0.78f)
        val subtleBorderAlpha = (borderAlpha * 0.62f).coerceIn(0.14f, 0.50f)
        return if (withAmoled.isDark) {
            val darkGlassBase = if (amoledBlack) Color(0xFF090E18) else Color(0xFF0E182B)
            val cardAlpha = liquidGlassOptics.tintAlpha.coerceIn(0.18f, 0.68f)
            val surfaceAlpha = (liquidGlassOptics.tintAlpha * 0.82f).coerceIn(0.14f, 0.58f)
            val dialogAlpha = (liquidGlassOptics.tintAlpha + 0.34f).coerceIn(0.68f, 0.88f)
            withAmoled.copy(
                glassCard = darkGlassBase.copy(alpha = cardAlpha),
                glassSurface = darkGlassBase.copy(alpha = surfaceAlpha),
                dialogBackground = darkGlassBase.copy(alpha = dialogAlpha),
                glassBorder = Color.White.copy(alpha = borderAlpha),
                glassBorderSubtle = Color.White.copy(alpha = subtleBorderAlpha)
            )
        } else {
            val cardAlpha = (liquidGlassOptics.tintAlpha + 0.18f).coerceIn(0.42f, 0.80f)
            val surfaceAlpha = (liquidGlassOptics.tintAlpha + 0.12f).coerceIn(0.32f, 0.70f)
            val dialogAlpha = (liquidGlassOptics.tintAlpha + 0.48f).coerceIn(0.84f, 0.95f)
            withAmoled.copy(
                glassCard = Color(0xFFFCFDFF).copy(alpha = cardAlpha),
                glassSurface = Color(0xFFEBF1FA).copy(alpha = surfaceAlpha),
                dialogBackground = Color(0xFFFCFDFF).copy(alpha = dialogAlpha),
                glassBorder = Color(0xFF94A3B8).copy(alpha = (borderAlpha + 0.10f).coerceIn(0.32f, 0.65f)),
                glassBorderSubtle = Color(0xFF94A3B8).copy(alpha = (subtleBorderAlpha + 0.06f).coerceIn(0.20f, 0.44f))
            )
        }
    }

    if (withAmoled.isNeumorphic || glassIntensity == "BALANCED") {
        return withAmoled
    }

    val adjustedCardAlpha = when (glassIntensity) {
        "TRANSLUCENT" -> (withAmoled.glassCard.alpha * 0.56f).coerceIn(0.06f, 0.52f)
        "SOLID" -> maxOf(withAmoled.glassCard.alpha, if (withAmoled.isDark) 0.88f else 0.94f)
        else -> withAmoled.glassCard.alpha
    }
    val adjustedSurfaceAlpha = when (glassIntensity) {
        "TRANSLUCENT" -> (withAmoled.glassSurface.alpha * 0.56f).coerceIn(0.05f, 0.48f)
        "SOLID" -> maxOf(withAmoled.glassSurface.alpha, if (withAmoled.isDark) 0.86f else 0.92f)
        else -> withAmoled.glassSurface.alpha
    }
    val adjustedBorder = when (glassIntensity) {
        "TRANSLUCENT" -> withAmoled.glassBorder.copy(alpha = (withAmoled.glassBorder.alpha * 0.78f).coerceAtLeast(0.14f))
        "SOLID" -> withAmoled.glassBorder.copy(alpha = maxOf(withAmoled.glassBorder.alpha, 0.42f))
        else -> withAmoled.glassBorder
    }

    return withAmoled.copy(
        glassCard = withAmoled.glassCard.copy(alpha = adjustedCardAlpha),
        glassSurface = withAmoled.glassSurface.copy(alpha = adjustedSurfaceAlpha),
        glassBorder = adjustedBorder
    )
}

fun resolveCornerRadiusOverride(
    baseRadius: Dp,
    cornerStyle: String
): Dp = when (cornerStyle) {
    "SHARP" -> (baseRadius * 0.48f).coerceIn(6.dp, 12.dp)
    "MEDIUM" -> (baseRadius * 0.72f).coerceIn(10.dp, 16.dp)
    "PILL" -> (baseRadius * 1.32f).coerceIn(14.dp, 32.dp)
    else -> baseRadius
}

fun Color.solidOver(base: Color): Color {
    val opaqueBase = if (base.alpha >= 0.999f) base else base.copy(alpha = 1f)
    return if (alpha >= 0.999f) copy(alpha = 1f) else compositeOver(opaqueBase).copy(alpha = 1f)
}

fun LiquidGlassColors.resolveOpaqueSettingsColors(
    amoledBlack: Boolean = false
): LiquidGlassColors {
    val solidBgStart = if (amoledBlack && isDark) Color.Black else bgStart.copy(alpha = 1f)
    val solidBgCenter = if (amoledBlack && isDark) Color(0xFF040407) else bgCenter.copy(alpha = 1f)
    val solidBgEnd = if (amoledBlack && isDark) Color.Black else bgEnd.copy(alpha = 1f)

    val solidGlassCard = if (amoledBlack && isDark) {
        Color(0xFF111520)
    } else {
        val cardSource = if (glassCard.alpha < 0.88f) glassCard.copy(alpha = 0.92f) else glassCard
        cardSource.solidOver(solidBgCenter)
    }

    val solidGlassSurface = when {
        amoledBlack && isDark -> Color(0xFF171C2A)
        !isDark -> {
            val raw = (if (glassSurface.alpha < 0.85f) glassSurface.copy(alpha = 0.90f) else glassSurface)
                .solidOver(solidGlassCard)
            val diff = kotlin.math.abs(raw.red - solidGlassCard.red) +
                kotlin.math.abs(raw.green - solidGlassCard.green) +
                kotlin.math.abs(raw.blue - solidGlassCard.blue)
            if (diff < 0.07f) {
                Color(0xFF64748B).copy(alpha = 0.08f).compositeOver(solidGlassCard)
            } else {
                raw
            }
        }
        else -> {
            val surfaceSource = if (glassSurface.alpha < 0.85f) glassSurface.copy(alpha = 0.90f) else glassSurface
            surfaceSource.solidOver(solidGlassCard)
        }
    }

    val solidDialogBg = if (amoledBlack && isDark) {
        Color(0xFF0B0E16)
    } else {
        val dialogSource = if (dialogBackground.alpha < 0.96f) dialogBackground.copy(alpha = 1f) else dialogBackground
        dialogSource.solidOver(solidBgCenter)
    }

    val solidGlassBorder = glassBorder.copy(alpha = maxOf(glassBorder.alpha, 0.55f)).solidOver(solidGlassCard)
    val solidGlassBorderSubtle = glassBorderSubtle.copy(alpha = maxOf(glassBorderSubtle.alpha, 0.35f)).solidOver(solidGlassCard)

    return copy(
        bgStart = solidBgStart,
        bgCenter = solidBgCenter,
        bgEnd = solidBgEnd,
        glassCard = solidGlassCard,
        glassSurface = solidGlassSurface,
        dialogBackground = solidDialogBg,
        glassBorder = solidGlassBorder,
        glassBorderSubtle = solidGlassBorderSubtle
    )
}

fun LiquidGlassColors.resolveFullBlurDialogColors(
    amoledBlack: Boolean = false,
    isHardwareBlurSupported: Boolean
): LiquidGlassColors {
    val opaque = resolveOpaqueSettingsColors(amoledBlack = amoledBlack)
    if (!isHardwareBlurSupported) {
        return opaque
    }
    // On API 31+, the underlying Activity root blurs via a single hardware RenderEffect blur (38dp).
    // All inner surfaces (glassCard, glassSurface, borders) stay 100% solid opaque for zero bleed-through.
    val frostedCardShell = opaque.dialogBackground.copy(
        alpha = if (isDark) 0.82f else 0.86f
    )
    return opaque.copy(
        dialogBackground = frostedCardShell
    )
}

@Stable
class ModalBlurController {
    private var activeRefs by mutableIntStateOf(0)

    val activeCount: Int
        get() = activeRefs

    val isBlurred: Boolean
        get() = activeRefs > 0

    fun acquire() {
        activeRefs += 1
    }

    fun release() {
        if (activeRefs > 0) {
            activeRefs -= 1
        }
    }
}

@Immutable
data class RootSafeAreaInsets(
    val top: Dp = 0.dp,
    val bottom: Dp = 0.dp,
    val left: Dp = 0.dp,
    val right: Dp = 0.dp
)

val LocalLiquidGlass = staticCompositionLocalOf { DarkLiquidGlassColors }
val LocalBaseThemeColors = staticCompositionLocalOf { DarkLiquidGlassColors }
val LocalForceOpaqueSettings = compositionLocalOf { false }
val LocalFullBlurDialogActive = compositionLocalOf { false }
val LocalModalBlurController = staticCompositionLocalOf<ModalBlurController?> { null }
val LocalBreathingGlowEnabled = compositionLocalOf { true }
val LocalScreenshotProtection = compositionLocalOf { false }
val LocalReduceMotionEnabled = compositionLocalOf { false }
val LocalPowerSavingMode = compositionLocalOf { false }
val LocalAppearanceVisualConfig = compositionLocalOf { AppearanceVisualConfig() }
val LocalRootSafeAreaInsets = staticCompositionLocalOf { RootSafeAreaInsets() }
val LocalUseDarkStatusBarIcons = compositionLocalOf { false }
val LocalUseDarkNavBarIcons = compositionLocalOf { false }

@Composable
fun ProvideOpaqueSettingsSurface(
    content: @Composable () -> Unit
) {
    val baseThemeColors = LocalBaseThemeColors.current
    val visualConfig = LocalAppearanceVisualConfig.current
    val opaqueColors = remember(baseThemeColors, visualConfig.amoledBlackEnabled) {
        baseThemeColors.resolveOpaqueSettingsColors(
            amoledBlack = visualConfig.amoledBlackEnabled
        )
    }
    val opaqueVisualConfig = remember(visualConfig) {
        visualConfig.copy(
            glassIntensity = "SOLID",
            liquidGlassOptics = visualConfig.liquidGlassOptics.copy(enabled = false)
        )
    }

    val view = androidx.compose.ui.platform.LocalView.current
    if (!view.isInEditMode) {
        androidx.compose.runtime.SideEffect {
            com.example.ui.components.configureEdgeToEdgeDialogWindow(view)
        }
    }

    CompositionLocalProvider(
        LocalLiquidGlass provides opaqueColors,
        LocalForceOpaqueSettings provides true,
        LocalAppearanceVisualConfig provides opaqueVisualConfig,
        content = content
    )
}

object LiquidGlassTheme {
    val colors: LiquidGlassColors
        @Composable
        get() = LocalLiquidGlass.current
}

/**
 * Custom Modifier implementing the Liquid Glass v3 'breathing' glow effect for Card containers.
 * Smoothly animates both the ambient background glow alpha and scale, plus an ultra-subtle
 * container scale pulse, and cleanly disables itself when [LocalBreathingGlowEnabled] is false
 * or [LocalReduceMotionEnabled] is true.
 */
fun Modifier.breathingGlow(
    enabled: Boolean = true,
    glowColor: Color = Color.Unspecified,
    secondaryGlowColor: Color = Color.Unspecified,
    cornerRadius: Dp = 20.dp,
    minAlpha: Float = 0.06f,
    maxAlpha: Float = 0.22f,
    minScale: Float = 0.985f,
    maxScale: Float = 1.035f,
    animateContainerScale: Boolean = true,
    durationMillis: Int = 2600
): Modifier = composed {
    val colors = LiquidGlassTheme.colors
    val globalEnabled = LocalBreathingGlowEnabled.current
    val reduceMotion = LocalReduceMotionEnabled.current
    if (!enabled || !globalEnabled || reduceMotion) return@composed this

    val infiniteTransition = rememberInfiniteTransition(label = "liquid_glass_breathing")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = minAlpha,
        targetValue = maxAlpha,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathing_alpha"
    )
    val glowScale by infiniteTransition.animateFloat(
        initialValue = minScale,
        targetValue = maxScale,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathing_scale"
    )

    val primaryCol = if (glowColor != Color.Unspecified) glowColor else colors.primaryNeon
    val secondaryCol = if (secondaryGlowColor != Color.Unspecified) secondaryGlowColor else colors.secondaryNeon

    val scaleRange = (maxScale - minScale).coerceAtLeast(0.001f)
    val normalizedPhase = ((glowScale - minScale) / scaleRange).coerceIn(0f, 1f)
    val containerScale = if (animateContainerScale) 0.997f + normalizedPhase * 0.006f else 1f

    this
        .graphicsLayer {
            scaleX = containerScale
            scaleY = containerScale
        }
        .drawBehind {
            val expandPx = 10.dp.toPx() * glowScale
            val radiusPx = (cornerRadius + 6.dp).toPx()
            val maxDim = maxOf(size.width, size.height)

            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryCol.copy(alpha = glowAlpha),
                        secondaryCol.copy(alpha = glowAlpha * 0.45f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                    radius = (maxDim * 0.72f * glowScale).coerceAtLeast(1f)
                ),
                topLeft = Offset(-expandPx * 0.45f, -expandPx * 0.45f),
                size = Size(size.width + expandPx * 0.9f, size.height + expandPx * 0.9f),
                cornerRadius = CornerRadius(radiusPx, radiusPx)
            )
        }
}
