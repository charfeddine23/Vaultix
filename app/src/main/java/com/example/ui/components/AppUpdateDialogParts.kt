package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.solidOver
import com.example.update.LatestChangelogBundle
import com.example.update.ReleaseFeatureNote
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun WhatsNewLatestOnlyPanel(
    bundle: LatestChangelogBundle,
    fallbackVersion: String,
    isArabic: Boolean,
    sheenProgress: Float,
    onBack: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val versionLabel = bundle.versionTag.ifBlank { fallbackVersion }.let { tag ->
        if (tag.startsWith("v", ignoreCase = true)) tag else "v$tag"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .testTag("update_whats_new_panel"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            colors.adaptiveAmber.copy(alpha = 0.25f).solidOver(colors.dialogBackground),
                            colors.adaptiveCyan.copy(alpha = 0.22f).solidOver(colors.dialogBackground)
                        )
                    )
                )
                .border(1.2.dp, colors.adaptiveAmber.copy(alpha = 0.55f).solidOver(colors.dialogBackground), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = colors.adaptiveAmber,
                modifier = Modifier.size(26.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = if (isArabic) "الجديد في آخر تحديث فقط" else "What's New (Latest Release)",
            color = colors.textPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = if (isArabic) "الإصدار ${isolateLtr(versionLabel)} • ميزات هذا التحديث"
            else "Release $versionLabel • Latest Features Only",
            color = colors.adaptiveCyan,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (bundle.features.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.glassSurface)
                    .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isArabic) "تحسينات عامة واستقرار في الأداء لآخر إصدار."
                    else "General improvements and stability updates in the latest build.",
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 290.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                bundle.features.forEachIndexed { idx, feature ->
                    WhatsNewFeatureItemCard(
                        index = idx + 1,
                        feature = feature,
                        isArabic = isArabic
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        CapsuleShimmerButton(
            text = if (isArabic) "العودة للتحديث" else "Back to Update",
            gradientColors = listOf(colors.adaptiveCyan, colors.adaptiveBlue),
            sheenProgress = sheenProgress,
            onClick = onBack,
            testTag = "update_whats_new_back_button"
        )
    }
}

@Composable
private fun WhatsNewFeatureItemCard(
    index: Int,
    feature: ReleaseFeatureNote,
    isArabic: Boolean
) {
    val colors = LiquidGlassTheme.colors
    val title = if (isArabic) {
        feature.titleAr.ifBlank { feature.titleEn }
    } else {
        feature.titleEn.ifBlank { feature.titleAr }
    }
    val desc = if (isArabic) {
        feature.descAr.ifBlank { feature.descEn }
    } else {
        feature.descEn.ifBlank { feature.descAr }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.glassSurface)
            .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(colors.adaptiveAmber.copy(alpha = 0.22f).solidOver(colors.glassSurface)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = index.toString(),
                    color = colors.adaptiveAmber,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
        }
        if (desc.isNotBlank()) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = desc,
                color = colors.textSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
internal fun CapsuleShimmerButton(
    text: String,
    gradientColors: List<Color>,
    sheenProgress: Float,
    onClick: () -> Unit,
    enabled: Boolean = true,
    testTag: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .shadow(
                elevation = if (enabled) 10.dp else 2.dp,
                shape = RoundedCornerShape(50),
                spotColor = gradientColors.first().copy(alpha = 0.55f),
                ambientColor = gradientColors.last().copy(alpha = 0.35f)
            )
            .clip(RoundedCornerShape(50))
            .background(
                Brush.horizontalGradient(colors = gradientColors)
            )
            .drawBehind {
                if (enabled) {
                    val sheenWidth = size.width * 0.35f
                    val startX = (size.width + sheenWidth) * sheenProgress - sheenWidth
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.28f),
                                Color.Transparent
                            ),
                            start = Offset(startX, 0f),
                            end = Offset(startX + sheenWidth, size.height)
                        )
                    )
                }
            }
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = Color.White),
                onClick = onClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.3.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Artistic Animated Rocket Emblem inspired by the update screenshot with concentric glowing rings,
 * orbiting stars, pulsing thruster flames, and liquid glass highlights.
 */
@Composable
internal fun UpdateRocketEmblem(
    isLaunching: Boolean,
    isUpToDate: Boolean,
    isChecking: Boolean,
    isDark: Boolean
) {
    val reduceOrPowerSaving = com.example.ui.theme.LocalReduceMotionEnabled.current ||
        com.example.ui.theme.LocalPowerSavingMode.current
    val bobPhase: Float
    val orbitAngle: Float
    val flamePulse: Float
    val rippleExpand: Float
    if (reduceOrPowerSaving) {
        bobPhase = 0f
        orbitAngle = 0f
        flamePulse = 0.9f
        rippleExpand = 0f
    } else {
        val infinite = rememberInfiniteTransition(label = "rocket_emblem")

        val animBob by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (isLaunching) 700 else 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "rocket_bob"
        )
        val animOrbit by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (isLaunching) 4500 else 11000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbit_ring"
        )
        val animFlame by infinite.animateFloat(
            initialValue = 0.78f,
            targetValue = if (isLaunching) 1.38f else 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (isLaunching) 160 else 380, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "flame_pulse"
        )
        val animRipple by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sonar_ring"
        )
        bobPhase = animBob
        orbitAngle = animOrbit
        flamePulse = animFlame
        rippleExpand = animRipple
    }

    val colors = LiquidGlassTheme.colors
    val ringAccent = if (isUpToDate) colors.adaptiveEmerald else UpdateCrimsonStart
    val cosmosCyan = Color(0xFF38BDF8)
    val cosmosEmerald = Color(0xFF34D399)

    Box(
        modifier = Modifier.size(134.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val baseR = size.minDimension * 0.35f

            // Expanding sonar wave ring
            drawCircle(
                color = ringAccent.copy(alpha = (1f - rippleExpand) * 0.35f),
                radius = baseR + (size.minDimension * 0.14f * rippleExpand),
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx())
            )

            // Outer translucent glowing halo ring (matching reference screenshot)
            drawCircle(
                color = ringAccent.copy(alpha = if (isDark) 0.22f else 0.14f),
                radius = baseR * 1.24f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = ringAccent.copy(alpha = 0.9f),
                radius = baseR * 1.07f,
                center = Offset(cx, cy),
                style = Stroke(width = 2.6.dp.toPx())
            )

            // Inner deep cosmos core circle
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF1A1025),
                        Color(0xFF0E0B16)
                    ),
                    center = Offset(cx, cy),
                    radius = baseR
                ),
                radius = baseR,
                center = Offset(cx, cy)
            )

            // Rotating dotted orbital glow arc inside border
            rotate(degrees = orbitAngle, pivot = Offset(cx, cy)) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            cosmosCyan.copy(alpha = 0.7f),
                            Color.White.copy(alpha = 0.85f),
                            Color.Transparent
                        )
                    ),
                    startAngle = 0f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = Offset(cx - baseR * 1.07f, cy - baseR * 1.07f),
                    size = Size(baseR * 2.14f, baseR * 2.14f),
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Twinkling cosmic stars & pixel sparks inside cosmos circle
            val starOffsets = listOf(
                Triple(-0.56f, -0.32f, Color(0xFFEF4444)),
                Triple(0.58f, -0.40f, Color.White),
                Triple(-0.50f, 0.44f, Color(0xFFFACC15)),
                Triple(0.56f, 0.34f, cosmosCyan)
            )
            starOffsets.forEachIndexed { idx, (ox, oy, starCol) ->
                val twinkle = 0.45f + 0.55f * (0.5f + 0.5f * sin(bobPhase + idx * 1.6f))
                val sx = cx + baseR * ox
                val sy = cy + baseR * oy
                val sq = (3.6f + (idx % 2) * 1.6f) * twinkle
                drawRoundRect(
                    color = starCol.copy(alpha = twinkle),
                    topLeft = Offset(sx - sq / 2f, sy - sq / 2f),
                    size = Size(sq, sq),
                    cornerRadius = CornerRadius(1.5f, 1.5f)
                )
            }

            if (isUpToDate) {
                // Smooth Checkmark Crest when already up to date
                val checkPath = Path().apply {
                    moveTo(cx - baseR * 0.36f, cy + baseR * 0.02f)
                    lineTo(cx - baseR * 0.08f, cy + baseR * 0.28f)
                    lineTo(cx + baseR * 0.40f, cy - baseR * 0.24f)
                }
                drawPath(
                    path = checkPath,
                    color = cosmosEmerald,
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
            } else {
                // Bobbing & Launching Rocket Vector Artwork
                val hoverDy = sin(bobPhase) * (if (isLaunching) 3.5f else 5.5f)
                val jitterDx = if (isLaunching) cos(bobPhase * 3f) * 1.8f else 0f

                translate(left = jitterDx, top = hoverDy) {
                    val rw = baseR * 0.50f
                    val rh = baseR * 1.18f
                    val rTop = cy - rh * 0.52f
                    val rBottom = cy + rh * 0.34f

                    // Dynamic Thruster Exhaust Flame
                    val flameLen = baseR * 0.44f * flamePulse
                    val outerFlame = Path().apply {
                        moveTo(cx - rw * 0.32f, rBottom)
                        lineTo(cx, rBottom + flameLen)
                        lineTo(cx + rw * 0.32f, rBottom)
                        close()
                    }
                    drawPath(
                        path = outerFlame,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFF97316), Color(0xFFFACC15), Color(0xFFFFEDD5)),
                            startY = rBottom,
                            endY = rBottom + flameLen
                        )
                    )
                    val innerFlame = Path().apply {
                        moveTo(cx - rw * 0.16f, rBottom)
                        lineTo(cx, rBottom + flameLen * 0.62f)
                        lineTo(cx + rw * 0.16f, rBottom)
                        close()
                    }
                    drawPath(
                        path = innerFlame,
                        color = if (isLaunching) cosmosCyan else Color(0xFFFEF08A)
                    )

                    // Left Swept Wing Fin
                    val leftFin = Path().apply {
                        moveTo(cx - rw * 0.45f, rBottom - rh * 0.26f)
                        lineTo(cx - rw * 1.08f, rBottom + rh * 0.04f)
                        lineTo(cx - rw * 0.42f, rBottom + rh * 0.02f)
                        close()
                    }
                    drawPath(leftFin, Color(0xFFDC2626))

                    // Right Swept Wing Fin
                    val rightFin = Path().apply {
                        moveTo(cx + rw * 0.45f, rBottom - rh * 0.26f)
                        lineTo(cx + rw * 1.08f, rBottom + rh * 0.04f)
                        lineTo(cx + rw * 0.42f, rBottom + rh * 0.02f)
                        close()
                    }
                    drawPath(rightFin, Color(0xFFB91C1C))

                    // Rocket White Main Body Fuselage
                    val bodyPath = Path().apply {
                        moveTo(cx, rTop)
                        cubicTo(
                            cx + rw * 0.68f, rTop + rh * 0.25f,
                            cx + rw * 0.64f, rBottom - rh * 0.10f,
                            cx + rw * 0.34f, rBottom
                        )
                        lineTo(cx - rw * 0.34f, rBottom)
                        cubicTo(
                            cx - rw * 0.64f, rBottom - rh * 0.10f,
                            cx - rw * 0.68f, rTop + rh * 0.25f,
                            cx, rTop
                        )
                        close()
                    }
                    drawPath(
                        path = bodyPath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color(0xFFFFFFFF), Color(0xFFF1F5F9), Color(0xFFCBD5E1))
                        )
                    )

                    // Rocket Crimson Red Nose Cone Tip (clipped visually to upper nose section)
                    val noseSplitY = rTop + rh * 0.26f
                    val nosePath = Path().apply {
                        moveTo(cx, rTop)
                        cubicTo(
                            cx + rw * 0.38f, rTop + rh * 0.11f,
                            cx + rw * 0.42f, noseSplitY,
                            cx + rw * 0.42f, noseSplitY
                        )
                        lineTo(cx - rw * 0.42f, noseSplitY)
                        cubicTo(
                            cx - rw * 0.42f, noseSplitY,
                            cx - rw * 0.38f, rTop + rh * 0.11f,
                            cx, rTop
                        )
                        close()
                    }
                    drawPath(nosePath, Color(0xFFDC2626))

                    // Bottom Center Exhaust Nozzle Collar
                    drawRoundRect(
                        color = Color(0xFF475569),
                        topLeft = Offset(cx - rw * 0.34f, rBottom - 4f),
                        size = Size(rw * 0.68f, 6f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )

                    // Center Glowing Cyan Porthole Window
                    val windowCy = rTop + rh * 0.49f
                    val windowR = rw * 0.34f
                    drawCircle(
                        color = Color(0xFF1E293B),
                        radius = windowR * 1.24f,
                        center = Offset(cx, windowCy)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF67E8F9), cosmosCyan, Color(0xFF0284C7)),
                            center = Offset(cx - windowR * 0.25f, windowCy - windowR * 0.25f),
                            radius = windowR * 1.2f
                        ),
                        radius = windowR,
                        center = Offset(cx, windowCy)
                    )
                    // Crisp white lens highlight inside window
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = windowR * 0.28f,
                        center = Offset(cx - windowR * 0.32f, windowCy - windowR * 0.32f)
                    )
                }
            }
        }
    }
}
