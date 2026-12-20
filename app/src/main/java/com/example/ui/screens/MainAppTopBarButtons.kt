package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalReduceMotionEnabled
import com.example.update.AppUpdateUiState

@Composable
internal fun ScreenshotShieldTopButton(
    isProtected: Boolean,
    onClick: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val isArabic = AppStrings.current is ArabicStrings
    val reduceMotion = LocalReduceMotionEnabled.current
    val pulse: Float
    val orbitAngle: Float
    if (reduceMotion) {
        pulse = 0.88f
        orbitAngle = 0f
    } else {
        val infinite = rememberInfiniteTransition(label = "top_shield_glow")
        val animPulse by infinite.animateFloat(
            initialValue = 0.72f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(1700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "shield_glow_pulse"
        )
        val animOrbit by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(7200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shield_light_orbit"
        )
        pulse = animPulse
        orbitAngle = animOrbit
    }

    Box(
        modifier = Modifier
            .size(48.dp)
            .semantics {
                contentDescription = if (isProtected) {
                    if (isArabic) "حماية منع التصوير مفعّلة" else "No-Screenshot Protection Active"
                } else {
                    if (isArabic) "حماية منع التصوير معطّلة" else "No-Screenshot Protection Disabled"
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 24.dp, color = colors.adaptiveCyan),
                onClick = onClick
            )
            .testTag("cards_hub_shield_top_button"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(32.dp)) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val haloCyan = colors.adaptiveCyan
            val haloEmerald = colors.adaptiveEmerald
            val haloIndigo = colors.adaptiveIndigo

            if (isProtected) {
                val glowAlpha = if (colors.isDark) 1f else 0.56f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            haloCyan.copy(alpha = 0.58f * pulse * glowAlpha),
                            haloEmerald.copy(alpha = 0.34f * pulse * glowAlpha),
                            haloIndigo.copy(alpha = 0.22f * pulse * glowAlpha),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = w * (1.25f + 0.14f * pulse)
                    ),
                    radius = w * (1.25f + 0.14f * pulse),
                    center = Offset(cx, cy)
                )

                rotate(degrees = orbitAngle, pivot = Offset(cx, cy)) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                haloEmerald.copy(alpha = 0.62f * pulse * glowAlpha),
                                Color.Transparent
                            ),
                            center = Offset(cx - w * 0.24f, cy - h * 0.14f),
                            radius = w * 0.72f
                        ),
                        radius = w * 0.72f,
                        center = Offset(cx - w * 0.24f, cy - h * 0.14f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                haloIndigo.copy(alpha = 0.56f * pulse * glowAlpha),
                                Color.Transparent
                            ),
                            center = Offset(cx + w * 0.24f, cy + h * 0.16f),
                            radius = w * 0.72f
                        ),
                        radius = w * 0.72f,
                        center = Offset(cx + w * 0.24f, cy + h * 0.16f)
                    )
                }
            }

            val shieldPath = Path().apply {
                moveTo(cx, h * 0.08f)
                lineTo(w * 0.87f, h * 0.22f)
                cubicTo(
                    w * 0.87f, h * 0.54f,
                    w * 0.74f, h * 0.77f,
                    cx, h * 0.93f
                )
                cubicTo(
                    w * 0.26f, h * 0.77f,
                    w * 0.13f, h * 0.54f,
                    w * 0.13f, h * 0.22f
                )
                close()
            }

            val innerFacetPath = Path().apply {
                moveTo(cx, h * 0.14f)
                lineTo(w * 0.80f, h * 0.26f)
                cubicTo(
                    w * 0.79f, h * 0.52f,
                    w * 0.68f, h * 0.71f,
                    cx, h * 0.85f
                )
                lineTo(cx, h * 0.14f)
                close()
            }

            if (isProtected) {
                drawPath(
                    path = shieldPath,
                    brush = Brush.linearGradient(
                        colors = if (colors.isDark) {
                            listOf(Color(0xFF34D399), haloCyan, Color(0xFF6366F1))
                        } else {
                            listOf(haloEmerald, haloCyan, haloIndigo)
                        },
                        start = Offset(w * 0.15f, h * 0.10f),
                        end = Offset(w * 0.85f, h * 0.92f)
                    )
                )

                drawPath(
                    path = innerFacetPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.28f),
                            Color.White.copy(alpha = 0.06f)
                        )
                    )
                )

                drawPath(
                    path = shieldPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.95f),
                            haloCyan,
                            haloEmerald
                        )
                    ),
                    style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
                )

                val checkPath = Path().apply {
                    moveTo(cx - w * 0.16f, cy + h * 0.02f)
                    lineTo(cx - w * 0.04f, cy + h * 0.14f)
                    lineTo(cx + w * 0.18f, cy - h * 0.10f)
                }
                drawPath(
                    path = checkPath,
                    color = Color(0xFF0A1628).copy(alpha = if (colors.isDark) 1f else 0.45f),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = checkPath,
                    color = Color.White,
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            } else {
                drawPath(
                    path = shieldPath,
                    color = colors.textSecondary.copy(alpha = if (colors.isDark) 0.16f else 0.12f)
                )
                drawPath(
                    path = shieldPath,
                    color = colors.textSecondary.copy(alpha = 0.82f),
                    style = Stroke(width = 1.7.dp.toPx(), join = StrokeJoin.Round)
                )
                drawLine(
                    color = colors.textSecondary.copy(alpha = 0.85f),
                    start = Offset(w * 0.25f, h * 0.72f),
                    end = Offset(w * 0.75f, h * 0.24f),
                    strokeWidth = 1.7.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
internal fun LuxuriousUpdateArrowButton(
    state: AppUpdateUiState,
    onClick: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val isArabic = AppStrings.current is ArabicStrings
    val isReady = state is AppUpdateUiState.ReadyToInstall
    val isDownloading = state is AppUpdateUiState.Downloading
    val isRetrying = state is AppUpdateUiState.Error

    val targetProgress = if (state is AppUpdateUiState.Downloading) state.progress else if (isReady) 1f else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = if (LocalReduceMotionEnabled.current) 0 else 260, easing = FastOutSlowInEasing),
        label = "update_arrow_progress"
    )

    val reduceMotion = LocalReduceMotionEnabled.current
    val pulse: Float
    val orbitAngle: Float
    val arrowGlide: Float
    if (reduceMotion) {
        pulse = 0.88f
        orbitAngle = 0f
        arrowGlide = 0f
    } else {
        val infinite = rememberInfiniteTransition(label = "lux_update_arrow")
        val animPulse by infinite.animateFloat(
            initialValue = 0.75f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "update_arrow_pulse"
        )
        val animOrbit by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (isDownloading) 1800 else 5600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "update_arrow_orbit"
        )
        val animGlide by infinite.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (isDownloading) 780 else 1350, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "update_arrow_glide"
        )
        pulse = animPulse
        orbitAngle = animOrbit
        arrowGlide = animGlide
    }

    val desc = when {
        isReady -> if (isArabic) "تحديث جاهز للتثبيت — اضغط للعرض" else "Update ready to install — tap to view"
        isDownloading -> if (isArabic) "جاري تحميل التحديث في الخلفية" else "Downloading update in background"
        isRetrying -> if (isArabic) "إعادة محاولة تحميل التحديث تلقائياً" else "Retrying update download automatically"
        else -> if (isArabic) "تحديث جديد متاح" else "New update available"
    }

    val goldAccent = if (colors.isDark) Color(0xFFFBBF24) else colors.adaptiveAmber
    val cyanAccent = colors.adaptiveCyan
    val emeraldAccent = colors.adaptiveEmerald
    val amberAccent = colors.adaptiveAmber
    val primaryGlow = when {
        isReady -> emeraldAccent
        isRetrying -> amberAccent
        else -> cyanAccent
    }

    Box(
        modifier = Modifier
            .size(48.dp)
            .semantics { contentDescription = desc }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 24.dp, color = primaryGlow),
                onClick = onClick
            )
            .testTag("top_bar_update_arrow_button"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(34.dp)) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val glowAlpha = if (colors.isDark) 1f else 0.78f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.56f * pulse * glowAlpha),
                        goldAccent.copy(alpha = (if (isReady) 0.34f else 0.22f) * pulse * glowAlpha),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = w * (0.95f + 0.10f * pulse)
                ),
                radius = w * (0.95f + 0.10f * pulse),
                center = Offset(cx, cy)
            )

            val coreRadius = w * 0.38f
            drawCircle(
                brush = Brush.linearGradient(
                    colors = if (colors.isDark) {
                        listOf(Color(0xFF0F172A), Color(0xFF1E293B))
                    } else {
                        listOf(Color(0xFFFFFFFF), Color(0xFFE2E8F0))
                    },
                    start = Offset(cx - coreRadius, cy - coreRadius),
                    end = Offset(cx + coreRadius, cy + coreRadius)
                ),
                radius = coreRadius,
                center = Offset(cx, cy)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (colors.isDark) 0.20f else 0.75f),
                        Color.Transparent
                    ),
                    center = Offset(cx - coreRadius * 0.32f, cy - coreRadius * 0.38f),
                    radius = coreRadius * 0.85f
                ),
                radius = coreRadius,
                center = Offset(cx, cy)
            )

            val ringRadius = w * 0.43f
            val ringTopLeft = Offset(cx - ringRadius, cy - ringRadius)
            val ringSize = Size(ringRadius * 2f, ringRadius * 2f)
            val strokePx = 2.2.dp.toPx()

            drawCircle(
                color = primaryGlow.copy(alpha = if (colors.isDark) 0.22f else 0.26f),
                radius = ringRadius,
                center = Offset(cx, cy),
                style = Stroke(width = strokePx)
            )

            if (isDownloading) {
                val hasPct = state.totalBytes > 0L
                if (hasPct) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(cyanAccent, emeraldAccent, goldAccent, cyanAccent)
                        ),
                        startAngle = -90f,
                        sweepAngle = (animatedProgress * 360f).coerceAtLeast(24f),
                        useCenter = false,
                        topLeft = ringTopLeft,
                        size = ringSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                } else {
                    rotate(degrees = orbitAngle, pivot = Offset(cx, cy)) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(Color.Transparent, cyanAccent, goldAccent, Color.Transparent)
                            ),
                            startAngle = -90f,
                            sweepAngle = 210f,
                            useCenter = false,
                            topLeft = ringTopLeft,
                            size = ringSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                }
            } else if (isReady) {
                rotate(degrees = orbitAngle, pivot = Offset(cx, cy)) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(emeraldAccent, goldAccent, cyanAccent, emeraldAccent)
                        ),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = ringTopLeft,
                        size = ringSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            } else {
                rotate(degrees = orbitAngle, pivot = Offset(cx, cy)) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(Color.Transparent, amberAccent, goldAccent, Color.Transparent)
                        ),
                        startAngle = -90f,
                        sweepAngle = 190f,
                        useCenter = false,
                        topLeft = ringTopLeft,
                        size = ringSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }

            val dy = arrowGlide * h * (if (isDownloading) 0.055f else 0.035f)
            val arrowColor = when {
                isReady -> emeraldAccent
                isRetrying -> amberAccent
                else -> cyanAccent
            }
            val arrowHighlight = if (colors.isDark) Color.White else arrowColor

            val shaftTop = cy - h * 0.17f + dy
            val tipY = cy + h * 0.10f + dy
            val wingDx = w * 0.135f
            val wingY = tipY - h * 0.12f

            drawLine(
                color = arrowColor.copy(alpha = 0.42f),
                start = Offset(cx, shaftTop),
                end = Offset(cx, tipY),
                strokeWidth = 3.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(arrowHighlight, arrowColor),
                    startY = shaftTop,
                    endY = tipY
                ),
                start = Offset(cx, shaftTop),
                end = Offset(cx, tipY),
                strokeWidth = 2.0.dp.toPx(),
                cap = StrokeCap.Round
            )
            val chevron = Path().apply {
                moveTo(cx - wingDx, wingY)
                lineTo(cx, tipY)
                lineTo(cx + wingDx, wingY)
            }
            drawPath(
                path = chevron,
                color = arrowHighlight,
                style = Stroke(
                    width = 2.0.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            val trayY = cy + h * 0.195f
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(arrowColor, goldAccent, arrowColor)
                ),
                start = Offset(cx - w * 0.16f, trayY),
                end = Offset(cx + w * 0.16f, trayY),
                strokeWidth = 2.0.dp.toPx(),
                cap = StrokeCap.Round
            )

            if (isReady) {
                val dotCenter = Offset(cx + ringRadius * 0.72f, cy - ringRadius * 0.72f)
                drawCircle(
                    color = if (colors.isDark) Color(0xFF0F172A) else Color.White,
                    radius = 4.2.dp.toPx(),
                    center = dotCenter
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, goldAccent, emeraldAccent),
                        center = dotCenter,
                        radius = 3.2.dp.toPx()
                    ),
                    radius = (2.8.dp.toPx() * (0.88f + 0.18f * pulse)),
                    center = dotCenter
                )
            }
        }
    }
}
