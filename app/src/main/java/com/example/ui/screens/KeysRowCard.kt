package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PasswordAnalysis
import com.example.data.PasswordStrengthLevel
import com.example.data.VaultAppPresets
import com.example.data.VaultKeyEntry
import com.example.ui.components.GlassCard
import com.example.ui.components.VaultAppEmblemBadge
import com.example.ui.components.adaptivePrimary
import com.example.ui.i18n.formatPercent
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VaultKeyRowCard(
    entry: VaultKeyEntry,
    analysis: PasswordAnalysis,
    isVisible: Boolean,
    isExpanded: Boolean,
    isSelected: Boolean,
    isStealth: Boolean,
    isArabic: Boolean,
    onToggleExpand: () -> Unit,
    onToggleReveal: () -> Unit,
    onTogglePin: () -> Unit,
    onHoldActions: () -> Unit,
    onCopyUsername: () -> Unit,
    onCopySecret: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val haptic = LocalHapticFeedback.current
    val preset = remember(entry.appPresetId, entry.label) {
        VaultAppPresets.resolveForEntry(entry)
    }
    val brandPrimary by animateColorAsState(preset.adaptivePrimary(colors.isDark), tween(320), label = "card_bp")
    val (strengthColor, _) = strengthMeta(analysis.level, isArabic, colors)

    var copiedUsernameRecently by remember { mutableStateOf(false) }
    var copiedSecretRecently by remember { mutableStateOf(false) }

    // Standardized 0.5s hold (~100ms TapTimeout + 400ms linear fill)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val holdAnim = remember { Animatable(0f) }
    var didTriggerLongPress by remember { mutableStateOf(false) }

    LaunchedEffect(isPressed) {
        if (isPressed) {
            didTriggerLongPress = false
            holdAnim.snapTo(0f)
            delay(100L)
            holdAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 400, easing = LinearEasing)
            )
            didTriggerLongPress = true
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onHoldActions()
        } else {
            holdAnim.snapTo(0f)
            if (didTriggerLongPress) {
                delay(150)
                didTriggerLongPress = false
            }
        }
    }

    LaunchedEffect(copiedUsernameRecently) {
        if (copiedUsernameRecently) {
            delay(1400)
            copiedUsernameRecently = false
        }
    }
    LaunchedEffect(copiedSecretRecently) {
        if (copiedSecretRecently) {
            delay(1400)
            copiedSecretRecently = false
        }
    }

    val borderCol by animateColorAsState(
        targetValue = when {
            isSelected -> brandPrimary
            holdAnim.value > 0.05f -> brandPrimary
            entry.isPinned -> colors.adaptiveAmber.copy(alpha = if (colors.isDark) 0.65f else 0.72f)
            else -> colors.glassBorder
        },
        animationSpec = tween(220),
        label = "key_card_border"
    )
    val cardBackground = if (isSelected) {
        brandPrimary.copy(alpha = if (colors.isDark) 0.14f else 0.08f).compositeOver(colors.glassCard)
    } else {
        colors.glassCard
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val s = 1f - (holdAnim.value * 0.015f)
                scaleX = s
                scaleY = s
            }
            .testTag("vault_key_card_${preset.id}"),
        shape = RoundedCornerShape(18.dp),
        cornerRadius = 18.dp,
        backgroundColor = cardBackground,
        borderColor = borderCol,
        borderWidth = when {
            isSelected -> 1.85.dp
            entry.isPinned || holdAnim.value > 0.05f -> 1.35.dp
            else -> 1.dp
        },
        breathingGlow = false
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = brandPrimary),
                    onClick = {
                        if (didTriggerLongPress) {
                            didTriggerLongPress = false
                        } else {
                            onToggleExpand()
                        }
                    }
                )
        ) {
            // Top 0.5s hold progress indicator
            if (holdAnim.value > 0.04f) {
                LinearProgressIndicator(
                    progress = { holdAnim.value },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = brandPrimary,
                    trackColor = colors.glassBorderSubtle.copy(alpha = 0.4f)
                )
            }

            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                // Minimal Header Row: App Icon + App Name + Strength % + Pin Icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VaultAppEmblemBadge(preset = preset, size = 40.dp, isArabic = isArabic, showBorder = false)
                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = entry.label,
                        color = colors.textPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        lineHeight = 20.sp,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    AnimatedVisibility(visible = isSelected) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = if (isArabic) "محدد" else "Selected",
                                tint = brandPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(strengthColor.copy(alpha = if (colors.isDark) 0.16f else 0.13f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = isolateLtr(formatPercent(analysis.score, isArabic)),
                            color = strengthColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pin_key_${entry.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (entry.isPinned) colors.adaptiveAmber.copy(alpha = 0.16f)
                                    else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (entry.isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                                contentDescription = if (isArabic) "تثبيت التطبيق في الأعلى" else "Pin app to top",
                                tint = if (entry.isPinned) colors.adaptiveAmber else colors.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // 3. Structured Expanded Utility Panel (single critically damped spring for zero-jank expand/collapse)
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = fadeIn(
                        animationSpec = tween(
                            durationMillis = 220,
                            delayMillis = 35,
                            easing = FastOutSlowInEasing
                        )
                    ) + expandVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = 380f,
                            visibilityThreshold = IntSize.VisibilityThreshold
                        ),
                        expandFrom = Alignment.Top
                    ),
                    exit = fadeOut(
                        animationSpec = tween(
                            durationMillis = 120,
                            easing = FastOutSlowInEasing
                        )
                    ) + shrinkVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = 420f,
                            visibilityThreshold = IntSize.VisibilityThreshold
                        ),
                        shrinkTowards = Alignment.Top
                    )
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(10.dp))

                        // Structured Username Row
                        if (entry.username.isNotBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.glassSurface)
                                    .border(
                                        width = 0.9.dp,
                                        color = if (copiedUsernameRecently) colors.adaptiveEmerald.copy(alpha = 0.75f)
                                        else colors.glassBorderSubtle,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        copiedUsernameRecently = true
                                        onCopyUsername()
                                    }
                                    .padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = brandPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isArabic) "اسم المستخدم" else "USERNAME",
                                            color = colors.textMuted,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = if (isArabic) 0.sp else 0.5.sp
                                        )
                                        Text(
                                            text = if (isStealth) "••••••••" else isolateLtr(entry.username),
                                            color = colors.textPrimary,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        copiedUsernameRecently = true
                                        onCopyUsername()
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (copiedUsernameRecently) Icons.Default.Check else Icons.Default.ContentCopy,
                                        contentDescription = if (isArabic) "نسخ اسم المستخدم" else "Copy username",
                                        tint = if (copiedUsernameRecently) colors.adaptiveEmerald else brandPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        // Structured Secret Row with 48dp Reveal & Copy Actions
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.glassSurface)
                                .border(
                                    width = 1.dp,
                                    color = when {
                                        copiedSecretRecently -> colors.adaptiveEmerald.copy(alpha = 0.80f)
                                        isVisible -> brandPrimary.copy(alpha = 0.65f)
                                        else -> colors.glassBorderSubtle
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = if (isVisible) colors.adaptiveEmerald else brandPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isArabic) "كلمة المرور" else "SECRET",
                                        color = colors.textMuted,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = if (isArabic) 0.sp else 0.5.sp
                                    )
                                    AnimatedContent(
                                        targetState = isVisible,
                                        transitionSpec = {
                                            fadeIn(tween(120, delayMillis = 60)) togetherWith fadeOut(tween(60))
                                        },
                                        label = "secret_reveal_anim"
                                    ) { revealed ->
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = if (revealed) entry.secretValue else "•".repeat(entry.secretValue.length.coerceIn(6, 14)),
                                                color = colors.textPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace,
                                                letterSpacing = 1.1.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = onToggleReveal, modifier = Modifier.size(48.dp)) {
                                    Icon(
                                        imageVector = if (isVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (isArabic) "إظهار/إخفاء" else "Reveal/Hide",
                                        tint = brandPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        copiedSecretRecently = true
                                        onCopySecret()
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (copiedSecretRecently) Icons.Default.Check else Icons.Default.ContentCopy,
                                        contentDescription = if (isArabic) "نسخ كلمة السر" else "Copy password",
                                        tint = colors.adaptiveEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Strength Meter & Optional Audit Warning
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { (analysis.score / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(50)),
                            color = strengthColor,
                            trackColor = colors.glassBorderSubtle.copy(alpha = 0.5f)
                        )

                        val showAuditWarning = analysis.level == PasswordStrengthLevel.WEAK ||
                            analysis.level == PasswordStrengthLevel.FAIR ||
                            analysis.isReused
                        if (showAuditWarning) {
                            val primaryTip = if (isArabic) analysis.tipsAr.firstOrNull() else analysis.tipsEn.firstOrNull()
                            if (!primaryTip.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(strengthColor.copy(alpha = 0.13f))
                                        .border(0.7.dp, strengthColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = strengthColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = primaryTip,
                                        color = strengthColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        if (entry.note.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = entry.note,
                                color = colors.textSecondary,
                                fontSize = 11.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
