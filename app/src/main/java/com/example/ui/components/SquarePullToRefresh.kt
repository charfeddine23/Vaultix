package com.example.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.min

private const val HOLD_TO_SETTINGS_DURATION_NANOS = 2_000_000_000L // 2.0 seconds

@Composable
fun SquareTopAnchoredPullToRefresh(
    isRefreshing: Boolean,
    isArabic: Boolean,
    onRefresh: () -> Unit,
    onOpenSyncSettings: () -> Unit,
    modifier: Modifier = Modifier,
    topAnchorPadding: Dp = 0.dp,
    contentTopOffset: Dp = 30.dp,
    showIdleHint: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val refreshThresholdPx = remember(density) { with(density) { 82.dp.toPx() } }
    val maxPullPx = remember(density) { with(density) { 164.dp.toPx() } }
    val refreshingVisualPx = remember(density) { with(density) { 54.dp.toPx() } }

    val pullOffset = remember { Animatable(0f) }
    var isFingerDown by remember { mutableStateOf(false) }
    var hasCrossedThreshold by remember { mutableStateOf(false) }
    var holdTriggeredSettings by remember { mutableStateOf(false) }
    var holdProgress by remember { mutableFloatStateOf(0f) }

    val latestOnRefresh by rememberUpdatedState(onRefresh)
    val latestOnOpenSyncSettings by rememberUpdatedState(onOpenSyncSettings)
    val latestIsRefreshing by rememberUpdatedState(isRefreshing)

    val isPastThreshold by remember(refreshThresholdPx) {
        derivedStateOf { pullOffset.value >= refreshThresholdPx }
    }

    // Animate top aurora depth when refresh starts/stops programmatically
    val visualRefreshingHeightPx by animateFloatAsState(
        targetValue = if (isRefreshing) refreshingVisualPx else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "square_refreshing_glow_height"
    )

    // 2-second continuous pull-and-hold timer -> opens Sync Interval Settings
    LaunchedEffect(isFingerDown, isPastThreshold, holdTriggeredSettings, isRefreshing) {
        if (isFingerDown && isPastThreshold && !holdTriggeredSettings && !isRefreshing) {
            val startNanos = System.nanoTime()
            while (isActive) {
                var reachedGoal = false
                withFrameNanos { frameNanos ->
                    val elapsed = (frameNanos - startNanos).coerceAtLeast(0L)
                    val progress = (elapsed.toFloat() / HOLD_TO_SETTINGS_DURATION_NANOS.toFloat()).coerceIn(0f, 1f)
                    holdProgress = progress
                    if (progress >= 1f) {
                        reachedGoal = true
                    }
                }
                if (reachedGoal) {
                    holdTriggeredSettings = true
                    holdProgress = 0f
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    latestOnOpenSyncSettings()
                    pullOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                    break
                }
            }
        } else if (!isFingerDown || !isPastThreshold) {
            holdProgress = 0f
        }
    }

    // Unified release handler when finger lifts from screen
    LaunchedEffect(isFingerDown) {
        if (!isFingerDown) {
            val currentPull = pullOffset.value
            val shouldTriggerRefresh =
                !holdTriggeredSettings &&
                    !latestIsRefreshing &&
                    currentPull >= refreshThresholdPx
            if (shouldTriggerRefresh) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                latestOnRefresh()
            }
            if (currentPull > 0f) {
                pullOffset.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            hasCrossedThreshold = false
            holdTriggeredSettings = false
            holdProgress = 0f
        }
    }

    val nestedScrollConnection = remember(refreshThresholdPx, maxPullPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y < 0f && pullOffset.value > 0f) {
                    val current = pullOffset.value
                    val consumedY = available.y.coerceAtLeast(-current)
                    val nextVal = (current + consumedY).coerceAtLeast(0f)
                    scope.launch(start = CoroutineStart.UNDISPATCHED) { pullOffset.snapTo(nextVal) }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f && !holdTriggeredSettings) {
                    val current = pullOffset.value
                    val progressRatio = (current / maxPullPx).coerceIn(0f, 0.94f)
                    val dragMultiplier = (0.58f * (1f - progressRatio)).coerceAtLeast(0.10f)
                    val nextVal = (current + available.y * dragMultiplier).coerceIn(0f, maxPullPx)
                    scope.launch(start = CoroutineStart.UNDISPATCHED) { pullOffset.snapTo(nextVal) }
                    if (!hasCrossedThreshold && nextVal >= refreshThresholdPx) {
                        hasCrossedThreshold = true
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullOffset.value > 0f) {
                    return Velocity(0f, available.y)
                }
                return Velocity.Zero
            }
        }
    }

    val effectiveTopGlowHeightPx by remember {
        derivedStateOf {
            maxOf(pullOffset.value, visualRefreshingHeightPx)
        }
    }
    val pullProgress by remember(refreshThresholdPx) {
        derivedStateOf {
            (effectiveTopGlowHeightPx / refreshThresholdPx).coerceIn(0f, 1.5f)
        }
    }

    val reduceOrPowerSaving = com.example.ui.theme.LocalReduceMotionEnabled.current ||
        com.example.ui.theme.LocalPowerSavingMode.current
    val isActivelyPullingOrRefreshing = isRefreshing || pullOffset.value > 1f
    val ambientWave: Float
    val refreshSpin: Float
    val glidePhase: Float
    if (!reduceOrPowerSaving && isActivelyPullingOrRefreshing) {
        val infiniteTransition = rememberInfiniteTransition(label = "square_top_blur_pulse")
        val animWave by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "square_blur_wave"
        )
        val animSpin by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "square_refresh_spin"
        )
        val animGlide by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "square_pull_hint_glide"
        )
        ambientWave = animWave
        refreshSpin = animSpin
        glidePhase = animGlide
    } else {
        ambientWave = 0.5f
        refreshSpin = 0f
        glidePhase = 0f
    }

    val goldAccent = if (colors.isDark) SquareGoldAccent else colors.adaptiveAmber
    val activeAccent by animateColorAsState(
        targetValue = when {
            holdProgress > 0.05f -> colors.adaptiveCyan
            isPastThreshold -> colors.adaptiveEmerald
            else -> goldAccent
        },
        animationSpec = tween(220),
        label = "square_pull_glow_accent"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .nestedScroll(nestedScrollConnection)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val anyPressed = event.changes.any { it.pressed }
                        if (anyPressed != isFingerDown) {
                            isFingerDown = anyPressed
                        }
                    }
                }
            }
            .testTag("square_pull_refresh_container")
    ) {
        // 1. Main scrollable Square content slides downward elastically with pull
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = contentTopOffset)
                .graphicsLayer {
                    translationY = effectiveTopGlowHeightPx * 0.78f
                },
            content = content
        )

        // 2. Top-glued glowing blur aura (visible only while actively pulling/refreshing or when idle hint is enabled)
        val glowBandHeightDp = with(density) {
            (effectiveTopGlowHeightPx * 1.28f).toDp()
        }
        val activeIntensity = if (effectiveTopGlowHeightPx > 2f) {
            (0.28f + pullProgress * 0.68f).coerceIn(0.28f, 1f)
        } else {
            0f
        }

        if (effectiveTopGlowHeightPx > 1f || showIdleHint) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = topAnchorPadding)
                .fillMaxWidth()
                .height(glowBandHeightDp.coerceAtLeast(if (showIdleHint) 24.dp else 0.dp))
                .testTag("square_top_blur_glow"),
            contentAlignment = Alignment.TopCenter
        ) {
            val blurModifier = if (!reduceOrPowerSaving && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier
                    .fillMaxSize()
                    .blur(
                        radius = (18f + 16f * min(pullProgress, 1.2f)).dp,
                        edgeTreatment = BlurredEdgeTreatment.Unbounded
                    )
            } else {
                Modifier.fillMaxSize()
            }

            // Atmospheric blurred glow mass glued along y = 0 while pulling/refreshing
            if (activeIntensity > 0.01f) {
                Canvas(modifier = blurModifier) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@Canvas

                    val stretchDepth = (h * (0.48f + 0.44f * min(pullProgress, 1.3f)))
                        .coerceAtMost(h)
                    val edgeDepth = h * 0.14f

                    val curtainPath = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(w, 0f)
                        lineTo(w, edgeDepth)
                        cubicTo(
                            w * 0.74f, stretchDepth * 0.96f,
                            w * 0.26f, stretchDepth * 0.96f,
                            0f, edgeDepth
                        )
                        close()
                    }

                    drawPath(
                        path = curtainPath,
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to activeAccent.copy(alpha = (0.58f * activeIntensity).coerceIn(0f, 0.72f)),
                                0.42f to colors.adaptiveCyan.copy(alpha = (0.28f * activeIntensity).coerceIn(0f, 0.42f)),
                                1.0f to Color.Transparent
                            ),
                            startY = 0f,
                            endY = stretchDepth
                        )
                    )

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = (0.26f * activeIntensity).coerceIn(0f, 0.34f)),
                                activeAccent.copy(alpha = (0.34f * activeIntensity).coerceIn(0f, 0.44f)),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.5f, 0f),
                            radius = (w * 0.46f).coerceAtLeast(h * 0.85f)
                        ),
                        center = Offset(w * 0.5f, 0f),
                        radius = (w * 0.46f).coerceAtLeast(h * 0.85f)
                    )
                }
            }

            // Sleek, fluid micro-indicator pill aligned cleanly above header/list when idle
            val idleHintAlpha = if (!showIdleHint || isRefreshing) {
                0f
            } else {
                (1f - (effectiveTopGlowHeightPx / 22f)).coerceIn(0f, 1f)
            }

            if (idleHintAlpha > 0.02f) {
                val trackShiftPx = with(density) { ((glidePhase - 0.5f) * 5.dp.toPx()) }
                val shimmerPulse = 0.55f + 0.45f * ambientWave

                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 5.dp)
                        .alpha(idleHintAlpha)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (colors.isDark) colors.glassCard.copy(alpha = 0.56f)
                            else colors.glassCard.copy(alpha = 0.78f)
                        )
                        .border(
                            width = 0.8.dp,
                            color = colors.glassBorderSubtle.copy(alpha = 0.75f),
                            shape = RoundedCornerShape(50)
                        )
                        .padding(horizontal = 11.dp, vertical = 3.5.dp)
                        .testTag("square_pull_hint_cue"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Micro vertical glide track with smooth animated bead
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(11.dp)
                            .clip(CircleShape)
                            .background(colors.glassBorderSubtle.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(3.5.dp)
                                .graphicsLayer { translationY = trackShiftPx * 0.55f }
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            goldAccent.copy(alpha = shimmerPulse),
                                            colors.adaptiveCyan.copy(alpha = shimmerPulse)
                                        )
                                    )
                                )
                        )
                    }

                    Text(
                        text = if (isArabic) "اسحب للتحديث" else "Pull to refresh",
                        color = colors.textSecondary.copy(alpha = 0.85f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.2.sp,
                        maxLines = 1
                    )
                }
            }

            // Pull feedback HUD capsule (appears organically when pulling or refreshing)
            val hudAlpha = when {
                isRefreshing -> 1f
                effectiveTopGlowHeightPx > 14f -> ((effectiveTopGlowHeightPx - 14f) / (refreshThresholdPx * 0.65f)).coerceIn(0f, 1f)
                else -> 0f
            }

            if (hudAlpha > 0.02f) {
                val secsLeftText = remember(holdProgress) {
                    val left = ((1f - holdProgress) * 2f).coerceIn(0f, 2f)
                    isolateLtr(String.format(Locale.US, "%.1f", left))
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = ((effectiveTopGlowHeightPx / density.density) * 0.22f).coerceIn(8f, 22f).dp)
                        .alpha(hudAlpha)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (colors.isDark) Color(0xFF0A1220).copy(alpha = 0.72f)
                            else Color.White.copy(alpha = 0.85f)
                        )
                        .border(
                            width = 1.dp,
                            color = activeAccent.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(50)
                        )
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .testTag("square_pull_status_pill"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Indicator glyph + 2s hold progress ring
                    Box(
                        modifier = Modifier.size(26.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 2.4.dp.toPx()
                            drawCircle(
                                color = activeAccent.copy(alpha = 0.22f),
                                style = Stroke(width = strokeW)
                            )
                            val arcSweep = when {
                                isRefreshing -> 240f
                                holdProgress > 0f -> holdProgress * 360f
                                else -> min(pullProgress, 1f) * 360f
                            }
                            drawArc(
                                color = if (holdProgress > 0f) colors.adaptiveCyan else activeAccent,
                                startAngle = -90f + if (isRefreshing) refreshSpin else 0f,
                                sweepAngle = arcSweep,
                                useCenter = false,
                                size = Size(size.width, size.height),
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        }
                        Icon(
                            imageVector = when {
                                isRefreshing -> Icons.Default.Refresh
                                holdProgress > 0.08f -> Icons.Default.Tune
                                isPastThreshold -> Icons.Default.Refresh
                                else -> Icons.Default.ArrowDownward
                            },
                            contentDescription = null,
                            tint = activeAccent,
                            modifier = Modifier
                                .size(14.dp)
                                .rotate(
                                    when {
                                        isRefreshing -> refreshSpin
                                        isPastThreshold -> 180f
                                        else -> pullProgress * 140f
                                    }
                                )
                        )
                    }

                    Text(
                        text = when {
                            isRefreshing -> {
                                if (isArabic) "جاري تحديث الأسعار..." else "Updating live rates..."
                            }
                            holdProgress > 0.06f -> {
                                if (isArabic) "أفلت للتحديث • انتظر ${secsLeftText} ث لوقت المزامنة"
                                else "Release to refresh • Hold ${secsLeftText}s for sync settings"
                            }
                            isPastThreshold -> {
                                if (isArabic) "أفلت للتحديث أو انتظر ${isolateLtr("2")} ث للإعدادات"
                                else "Release to refresh • Hold 2s for sync settings"
                            }
                            else -> {
                                if (isArabic) "اسحب للأسفل للتحديث" else "Pull down to refresh"
                            }
                        },
                        color = colors.textPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        }
    }
}
