package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.APP_NAME
import com.example.ui.theme.LiquidGlassTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Tracks cold-start execution so the start-in logo animation runs once per
 * app process launch instead of replaying on configuration changes.
 */
object VaultixStartInState {
    @Volatile
    var hasPlayedInProcess: Boolean = false
}

private val LogoEaseOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
private val ShimmerEase = CubicBezierEasing(0.35f, 0f, 0.2f, 1f)

/**
 * Full-bleed Liquid Glass launch overlay presenting the Vaultix emblem with
 * a radial bloom, expanding hairline ring, diagonal specular shimmer sweep,
 * and refined wordmark reveal before fading smoothly into the live app.
 */
@Composable
fun VaultixStartInOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val density = LocalDensity.current

    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.74f) }
    val ringProgress = remember { Animatable(0f) }
    val glowAlpha = remember { Animatable(0f) }
    val shimmerProgress = remember { Animatable(-0.55f) }
    val wordmarkProgress = remember { Animatable(0f) }
    val accentBarProgress = remember { Animatable(0f) }
    val exitProgress = remember { Animatable(0f) }

    val wordmarkSlidePx = remember(density) { with(density) { 14.dp.toPx() } }
    val emblemSize = 92.dp
    val emblemCorner = 26.dp

    LaunchedEffect(Unit) {
        // Phase 1: Ambient halo + emblem entrance + expanding hairline ring
        launch {
            glowAlpha.animateTo(1f, animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing))
        }
        launch {
            logoAlpha.animateTo(1f, animationSpec = tween(durationMillis = 250, easing = LogoEaseOut))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            delay(80L)
            ringProgress.animateTo(1f, animationSpec = tween(durationMillis = 640, easing = LogoEaseOut))
        }

        // Phase 2: Wordmark glide + gradient accent pill + diagonal glass shimmer
        launch {
            delay(150L)
            wordmarkProgress.animateTo(1f, animationSpec = tween(durationMillis = 340, easing = LogoEaseOut))
        }
        launch {
            delay(250L)
            accentBarProgress.animateTo(1f, animationSpec = tween(durationMillis = 320, easing = LogoEaseOut))
        }
        launch {
            delay(220L)
            shimmerProgress.animateTo(1.55f, animationSpec = tween(durationMillis = 480, easing = ShimmerEase))
        }

        // Phase 3: Smooth fade & gentle lift out to reveal the live screen
        delay(720L)
        exitProgress.animateTo(1f, animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing))
        VaultixStartInState.hasPlayedInProcess = true
        onFinished()
    }

    val backdropBrush = remember(colors.bgStart, colors.bgCenter, colors.bgEnd) {
        Brush.verticalGradient(
            colors = listOf(colors.bgStart, colors.bgCenter, colors.bgEnd)
        )
    }
    val primaryGlow = colors.primaryNeon
    val secondaryGlow = colors.secondaryNeon
    val shimmerHighlight = if (colors.isDark) colors.textPrimary else Color.White

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("vaultix_start_in_overlay")
            .clearAndSetSemantics { }
            .graphicsLayer {
                val exit = exitProgress.value
                alpha = (1f - exit).coerceIn(0f, 1f)
                val s = 1f + (exit * 0.045f)
                scaleX = s
                scaleY = s
            }
            .background(backdropBrush)
            .drawBehind {
                val cx = size.width * 0.5f
                val cy = size.height * 0.48f
                val minDim = size.minDimension
                val gAlpha = glowAlpha.value

                if (gAlpha > 0.005f) {
                    val primaryRadius = minDim * (0.42f + 0.08f * gAlpha)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primaryGlow.copy(alpha = (if (colors.isDark) 0.24f else 0.16f) * gAlpha),
                                primaryGlow.copy(alpha = 0f)
                            ),
                            center = Offset(cx - minDim * 0.06f, cy - minDim * 0.04f),
                            radius = primaryRadius
                        ),
                        center = Offset(cx - minDim * 0.06f, cy - minDim * 0.04f),
                        radius = primaryRadius
                    )

                    val secondaryRadius = minDim * (0.38f + 0.06f * gAlpha)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                secondaryGlow.copy(alpha = (if (colors.isDark) 0.20f else 0.14f) * gAlpha),
                                secondaryGlow.copy(alpha = 0f)
                            ),
                            center = Offset(cx + minDim * 0.08f, cy + minDim * 0.06f),
                            radius = secondaryRadius
                        ),
                        center = Offset(cx + minDim * 0.08f, cy + minDim * 0.06f),
                        radius = secondaryRadius
                    )
                }
            }
            .pointerInput(Unit) {
                // Keep screen non-interactive only while overlay is substantially opaque
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (exitProgress.value < 0.35f) {
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(emblemSize + 64.dp)
            ) {
                // Expanding concentric glass ring
                Box(
                    modifier = Modifier
                        .size(emblemSize)
                        .graphicsLayer {
                            val p = ringProgress.value
                            val s = 1f + p * 0.72f
                            scaleX = s
                            scaleY = s
                            alpha = (1f - p).coerceIn(0f, 1f) * 0.65f
                        }
                        .drawBehind {
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(primaryGlow, secondaryGlow)
                                ),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                                    emblemCorner.toPx(),
                                    emblemCorner.toPx()
                                ),
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                        }
                )

                // Soft bloom halo directly behind emblem
                Box(
                    modifier = Modifier
                        .size(emblemSize + 24.dp)
                        .graphicsLayer {
                            alpha = logoAlpha.value * (if (colors.isDark) 0.55f else 0.35f)
                            scaleX = logoScale.value
                            scaleY = logoScale.value
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    primaryGlow.copy(alpha = 0.42f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                // Main Vaultix emblem with clipped diagonal glass shimmer sweep
                Box(
                    modifier = Modifier
                        .size(emblemSize)
                        .graphicsLayer {
                            alpha = logoAlpha.value
                            scaleX = logoScale.value
                            scaleY = logoScale.value
                        }
                        .clip(RoundedCornerShape(emblemCorner))
                        .drawWithContent {
                            drawContent()
                            val p = shimmerProgress.value
                            if (p in -0.5f..1.5f) {
                                val bandWidth = size.width * 0.48f
                                val startX = (p * (size.width + bandWidth)) - bandWidth
                                val shimmerBrush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        shimmerHighlight.copy(alpha = 0.34f),
                                        shimmerHighlight.copy(alpha = 0.08f),
                                        Color.Transparent
                                    ),
                                    start = Offset(startX, 0f),
                                    end = Offset(startX + bandWidth, size.height)
                                )
                                drawRect(brush = shimmerBrush)
                            }
                        }
                ) {
                    VaultixLogoContainer(
                        size = emblemSize,
                        cornerRadius = emblemCorner,
                        padding = 12.dp,
                        forceObsidianFrame = !colors.isDark
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = APP_NAME,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.5.sp
                ),
                color = colors.textPrimary,
                modifier = Modifier.graphicsLayer {
                    val p = wordmarkProgress.value
                    alpha = p
                    translationY = (1f - p) * wordmarkSlidePx
                    val s = 0.94f + 0.06f * p
                    scaleX = s
                    scaleY = s
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(3.dp)
                    .graphicsLayer {
                        val p = accentBarProgress.value
                        scaleX = p.coerceIn(0.01f, 1f)
                        alpha = p
                    }
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(primaryGlow, secondaryGlow)
                        )
                    )
            )
        }
    }
}
