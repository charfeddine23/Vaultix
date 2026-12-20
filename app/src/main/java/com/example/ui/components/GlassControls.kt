package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveTypography
import com.example.ui.theme.LocalAppearanceVisualConfig
import com.example.ui.theme.LocalForceOpaqueSettings
import com.example.ui.theme.contrastInk
import com.example.ui.theme.neumorphicDepth
import com.example.ui.theme.resolveCornerRadiusOverride
import com.example.ui.theme.solidOver

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color = LiquidGlassTheme.colors.primaryNeon,
    contentColor: Color = containerColor.contrastInk(),
    shape: Shape = RoundedCornerShape(16.dp),
    enabled: Boolean = true
) {
    val colors = LiquidGlassTheme.colors
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current
    val visualConfig = LocalAppearanceVisualConfig.current
    val forceOpaqueSettings = LocalForceOpaqueSettings.current
    val optics = visualConfig.liquidGlassOptics
    val effectiveCorner = resolveCornerRadiusOverride(16.dp, visualConfig.cornerStyle)
    val effectiveShape: Shape = if (shape is RoundedCornerShape && visualConfig.cornerStyle != "ROUNDED") {
        RoundedCornerShape(effectiveCorner)
    } else {
        shape
    }

    if (!forceOpaqueSettings && !optics.enabled && colors.isNeumorphic) {
        Box(
            modifier = modifier
                .defaultMinSize(minHeight = dimens.buttonHeight)
                .neumorphicDepth(
                    cornerRadius = dimens.cornerRadiusMd,
                    elevation = 4.dp,
                    isDark = colors.isDark,
                    backgroundColor = if (enabled) containerColor else (if (colors.isDark) Color(0xFF232731) else Color(0xFFD5DDE7))
                )
                .clip(effectiveShape)
                .clickable(
                    enabled = enabled,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = Color.White),
                    onClick = onClick
                )
                .padding(horizontal = dimens.spacingMd, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(dimens.iconSizeSm)
                    )
                    Spacer(modifier = Modifier.width(dimens.spacingSm))
                }
                Text(
                    text = text,
                    color = contentColor,
                    fontSize = typo.bodyLg,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    } else if (!forceOpaqueSettings && optics.enabled) {
        val specularRatio = (optics.specularStrength / 0.85f).coerceIn(0.45f, 1.55f)
        val darkInkOnBright = contentColor.luminance() < 0.35f
        val startAlpha = when {
            !enabled -> 0.24f
            containerColor.alpha < 0.12f -> containerColor.alpha
            darkInkOnBright -> (0.76f + optics.tintAlpha * 0.18f).coerceIn(0.72f, 0.90f)
            else -> (0.44f + optics.tintAlpha * 0.36f).coerceIn(0.36f, 0.74f)
        }
        val endAlpha = when {
            !enabled -> 0.18f
            containerColor.alpha < 0.12f -> containerColor.alpha
            darkInkOnBright -> (startAlpha - 0.10f).coerceAtLeast(0.68f)
            else -> (startAlpha * 0.74f).coerceIn(0.24f, 0.62f)
        }
        val baseTint = if (enabled) containerColor else Color.Gray
        val rimHighlightColor = if (enabled) {
            Color.White.copy(alpha = (0.72f * specularRatio).coerceAtMost(0.95f))
        } else {
            Color.White.copy(alpha = 0.28f)
        }
        val rimTailColor = if (enabled) {
            if (containerColor.alpha > 0.2f) containerColor.copy(alpha = 0.75f) else colors.primaryNeon.copy(alpha = 0.55f)
        } else {
            Color.Gray.copy(alpha = 0.32f)
        }

        Box(
            modifier = modifier
                .defaultMinSize(minHeight = dimens.buttonHeight)
                .clip(effectiveShape)
                .drawWithCache {
                    val strokePx = 1.15.dp.toPx()
                    val innerStrokePx = 0.8.dp.toPx()
                    val radiusPx = effectiveCorner.toPx()
                    val bodyBrush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to baseTint.copy(alpha = startAlpha),
                            0.48f to baseTint.copy(alpha = (startAlpha * 0.92f).coerceIn(0.18f, 0.90f)),
                            1.00f to baseTint.copy(alpha = endAlpha)
                        )
                    )
                    val topSheenBrush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to Color.White.copy(alpha = ((if (darkInkOnBright) 0.42f else 0.26f) * specularRatio).coerceAtMost(0.55f)),
                            0.42f to Color.White.copy(alpha = 0.04f),
                            0.72f to Color.Transparent
                        )
                    )
                    val glowBrush = if (enabled && optics.accentGlowAlpha > 0.01f) {
                        Brush.radialGradient(
                            colors = listOf(
                                baseTint.copy(alpha = (optics.accentGlowAlpha * 0.42f).coerceAtMost(0.22f)),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.25f, size.height * 0.2f),
                            radius = maxOf(size.width, size.height).coerceAtLeast(80f) * 0.8f
                        )
                    } else null
                    val specularBorderBrush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.00f to rimHighlightColor,
                            0.35f to Color.White.copy(alpha = (0.28f * specularRatio).coerceAtMost(0.55f)),
                            0.78f to rimTailColor,
                            1.00f to rimHighlightColor.copy(alpha = 0.55f)
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )

                    onDrawBehind {
                        val halfStroke = strokePx * 0.5f
                        val inset = strokePx + innerStrokePx * 0.5f
                        drawRect(brush = bodyBrush)
                        if (glowBrush != null) {
                            drawRect(brush = glowBrush)
                        }
                        drawRect(brush = topSheenBrush)
                        if (size.width > inset * 2f && size.height > inset * 2f) {
                            drawRoundRect(
                                color = Color.White.copy(alpha = (0.16f * specularRatio).coerceAtMost(0.32f)),
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                                cornerRadius = CornerRadius((radiusPx - inset).coerceAtLeast(1f)),
                                style = Stroke(width = innerStrokePx)
                            )
                        }
                        drawRoundRect(
                            brush = specularBorderBrush,
                            topLeft = Offset(halfStroke, halfStroke),
                            size = Size(
                                (size.width - strokePx).coerceAtLeast(1f),
                                (size.height - strokePx).coerceAtLeast(1f)
                            ),
                            cornerRadius = CornerRadius((radiusPx - halfStroke).coerceAtLeast(1f)),
                            style = Stroke(width = strokePx)
                        )
                    }
                }
                .clickable(
                    enabled = enabled,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = Color.White),
                    onClick = onClick
                )
                .padding(horizontal = dimens.spacingMd, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(dimens.iconSizeSm)
                    )
                    Spacer(modifier = Modifier.width(dimens.spacingSm))
                }
                Text(
                    text = text,
                    color = contentColor,
                    fontSize = typo.bodyLg,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    } else {
        val solidContainerStart = if (forceOpaqueSettings) {
            containerColor.solidOver(colors.glassCard)
        } else {
            containerColor
        }
        val solidContainerEnd = if (forceOpaqueSettings) {
            containerColor.copy(alpha = (containerColor.alpha * 0.85f).coerceAtLeast(0.75f)).solidOver(colors.glassCard)
        } else {
            containerColor.copy(alpha = 0.8f)
        }
        val solidDisabledStart = if (forceOpaqueSettings) {
            Color.Gray.copy(alpha = 0.4f).solidOver(colors.glassCard)
        } else {
            Color.Gray.copy(alpha = 0.4f)
        }
        val solidDisabledEnd = if (forceOpaqueSettings) {
            Color.Gray.copy(alpha = 0.3f).solidOver(colors.glassCard)
        } else {
            Color.Gray.copy(alpha = 0.3f)
        }
        Box(
            modifier = modifier
                .defaultMinSize(minHeight = dimens.buttonHeight)
                .clip(effectiveShape)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = if (enabled) {
                            listOf(solidContainerStart, solidContainerEnd)
                        } else {
                            listOf(solidDisabledStart, solidDisabledEnd)
                        }
                    ),
                    shape = effectiveShape
                )
                .clickable(
                    enabled = enabled,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = Color.White),
                    onClick = onClick
                )
                .padding(horizontal = dimens.spacingMd, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(dimens.iconSizeSm)
                    )
                    Spacer(modifier = Modifier.width(dimens.spacingSm))
                }
                Text(
                    text = text,
                    color = contentColor,
                    fontSize = typo.bodyLg,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun QuickActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    brush: Brush,
    borderColor: Color = Color(0x33FFFFFF),
    contentColor: Color = Color.White
) {
    val colors = LiquidGlassTheme.colors
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current
    val optics = LocalAppearanceVisualConfig.current.liquidGlassOptics

    if (!optics.enabled && colors.isNeumorphic) {
        Box(
            modifier = modifier
                .defaultMinSize(minHeight = dimens.buttonHeight)
                .neumorphicDepth(
                    cornerRadius = dimens.cornerRadiusMd,
                    elevation = 3.dp,
                    isDark = colors.isDark
                )
                .clip(RoundedCornerShape(dimens.cornerRadiusMd))
                .background(brush)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = Color.White),
                    onClick = onClick
                )
                .padding(horizontal = dimens.spacingSm, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(dimens.iconSizeSm)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = text,
                    color = contentColor,
                    fontSize = typo.bodyXs,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    } else if (optics.enabled) {
        val qaCorner = dimens.cornerRadiusMd
        val qaShape = RoundedCornerShape(qaCorner)
        val specularRatio = (optics.specularStrength / 0.85f).coerceIn(0.45f, 1.55f)
        Box(
            modifier = modifier
                .defaultMinSize(minHeight = dimens.buttonHeight)
                .clip(qaShape)
                .drawWithCache {
                    val strokePx = 1.05.dp.toPx()
                    val innerStrokePx = 0.75.dp.toPx()
                    val radiusPx = qaCorner.toPx()
                    val topSheenBrush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to Color.White.copy(alpha = ((if (colors.isDark) 0.20f else 0.38f) * specularRatio).coerceAtMost(0.48f)),
                            0.38f to Color.White.copy(alpha = 0.04f),
                            0.75f to Color.Transparent
                        )
                    )
                    val rimBrush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.00f to Color.White.copy(alpha = (0.68f * specularRatio).coerceAtMost(0.92f)),
                            0.38f to borderColor.copy(alpha = 0.65f),
                            0.85f to borderColor.copy(alpha = 0.85f),
                            1.00f to Color.White.copy(alpha = 0.45f)
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                    onDrawBehind {
                        val halfStroke = strokePx * 0.5f
                        val inset = strokePx + innerStrokePx * 0.5f
                        drawRect(brush = brush, alpha = 0.80f)
                        drawRect(brush = topSheenBrush)
                        if (size.width > inset * 2f && size.height > inset * 2f) {
                            drawRoundRect(
                                color = Color.White.copy(alpha = (0.14f * specularRatio).coerceAtMost(0.28f)),
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                                cornerRadius = CornerRadius((radiusPx - inset).coerceAtLeast(1f)),
                                style = Stroke(width = innerStrokePx)
                            )
                        }
                        drawRoundRect(
                            brush = rimBrush,
                            topLeft = Offset(halfStroke, halfStroke),
                            size = Size(
                                (size.width - strokePx).coerceAtLeast(1f),
                                (size.height - strokePx).coerceAtLeast(1f)
                            ),
                            cornerRadius = CornerRadius((radiusPx - halfStroke).coerceAtLeast(1f)),
                            style = Stroke(width = strokePx)
                        )
                    }
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = Color.White),
                    onClick = onClick
                )
                .padding(horizontal = dimens.spacingSm, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(dimens.iconSizeXs + 2.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = text,
                    color = contentColor,
                    fontSize = typo.bodyXs,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    } else {
        Box(
            modifier = modifier
                .defaultMinSize(minHeight = dimens.buttonHeight)
                .clip(RoundedCornerShape(dimens.cornerRadiusMd))
                .border(BorderStroke(1.dp, borderColor), RoundedCornerShape(dimens.cornerRadiusMd))
                .background(brush, RoundedCornerShape(dimens.cornerRadiusMd))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = Color.White),
                    onClick = onClick
                )
                .padding(horizontal = dimens.spacingSm, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(dimens.iconSizeXs + 2.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = text,
                    color = contentColor,
                    fontSize = typo.bodyXs,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun GlassPill(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val colors = LiquidGlassTheme.colors
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current
    val forceOpaqueSettings = LocalForceOpaqueSettings.current
    val optics = LocalAppearanceVisualConfig.current.liquidGlassOptics
    val bg = if (isSelected) {
        val raw = colors.primaryNeon.copy(alpha = if (!forceOpaqueSettings && optics.enabled) 0.28f else 0.25f)
        if (forceOpaqueSettings) raw.solidOver(colors.glassCard) else raw
    } else {
        if (forceOpaqueSettings) colors.glassSurface.solidOver(colors.glassCard) else colors.glassSurface
    }
    val txtCol = if (isSelected) colors.primaryNeon else colors.textSecondary
    val pillShape = RoundedCornerShape(dimens.cornerRadiusXl)
    val specularRatio = (optics.specularStrength / 0.85f).coerceIn(0.45f, 1.55f)
    val borderBrush = if (!forceOpaqueSettings && optics.enabled) {
        Brush.linearGradient(
            colors = if (isSelected) {
                listOf(
                    Color.White.copy(alpha = (0.68f * specularRatio).coerceAtMost(0.92f)),
                    colors.primaryNeon.copy(alpha = 0.78f),
                    colors.secondaryNeon.copy(alpha = 0.58f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = ((if (colors.isDark) 0.42f else 0.78f) * specularRatio).coerceAtMost(0.88f)),
                    colors.glassBorderSubtle,
                    colors.glassBorder.copy(alpha = 0.48f)
                )
            }
        )
    } else {
        val borderCol = if (isSelected) colors.primaryNeon else colors.glassBorderSubtle
        val resolvedBorder = if (forceOpaqueSettings) borderCol.solidOver(bg) else borderCol
        Brush.linearGradient(colors = listOf(resolvedBorder, resolvedBorder))
    }
    val bgBrush = if (!forceOpaqueSettings && optics.enabled) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (colors.isDark) 0.12f else 0.40f),
                bg
            )
        )
    } else {
        Brush.verticalGradient(colors = listOf(bg, bg))
    }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 38.dp)
            .clip(pillShape)
            .border(BorderStroke(1.dp, borderBrush), pillShape)
            .background(bgBrush)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = colors.primaryNeon),
                onClick = onClick
            )
            .padding(horizontal = dimens.spacingMd + 2.dp, vertical = dimens.spacingSm),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = txtCol,
                    modifier = Modifier.size(dimens.iconSizeSm)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = txtCol,
                fontSize = typo.body,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Simple minimalist WhatsApp-inspired speech bubble with handset silhouette.
 */
@Composable
fun WhatsAppLogoIcon(
    modifier: Modifier = Modifier,
    tint: Color = LiquidGlassTheme.colors.successColor
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = (minOf(w, h) * 0.11f).coerceAtLeast(1.6f)
        val radius = minOf(w, h) * 0.40f
        val cx = w * 0.52f
        val cy = h * 0.48f

        // Speech bubble ring with subtle opening toward bottom-left tail
        drawArc(
            color = tint,
            startAngle = 148f,
            sweepAngle = 326f,
            useCenter = false,
            topLeft = Offset(cx - radius, cy - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Bottom-left speech tail
        val tailPath = Path().apply {
            moveTo(cx - radius * 0.85f, cy + radius * 0.53f)
            lineTo(w * 0.10f, h * 0.88f)
            lineTo(cx - radius * 0.45f, cy + radius * 0.89f)
        }
        drawPath(
            path = tailPath,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Minimalist phone handset curve inside the bubble
        val phonePath = Path().apply {
            moveTo(cx - radius * 0.34f, cy - radius * 0.36f)
            cubicTo(
                cx - radius * 0.42f, cy + radius * 0.04f,
                cx - radius * 0.06f, cy + radius * 0.40f,
                cx + radius * 0.36f, cy + radius * 0.34f
            )
        }
        drawPath(
            path = phonePath,
            color = tint,
            style = Stroke(width = stroke * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
