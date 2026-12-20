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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import com.example.data.CcpAccountEntry
import com.example.data.HubVaultCodec
import com.example.data.VaultAppPresets
import com.example.ui.components.GlassCard
import com.example.ui.components.VaultAppEmblemBadge
import com.example.ui.components.adaptivePrimary
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CcpAccountCard(
    account: CcpAccountEntry,
    isExpanded: Boolean,
    isSelected: Boolean,
    isDigitsVisible: Boolean,
    isStealth: Boolean,
    isArabic: Boolean,
    onToggleExpand: () -> Unit,
    onToggleDigitsVisibility: () -> Unit,
    onTogglePin: () -> Unit,
    onHoldActions: () -> Unit,
    onCopyName: () -> Unit,
    onCopyCcp: () -> Unit,
    onCopyRip: () -> Unit,
    onCopyPhone: () -> Unit,
    onCopyAll: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val haptic = LocalHapticFeedback.current
    val preset = remember(account.appPresetId, account.displayFullName, account.agencyNote) {
        VaultAppPresets.resolveForCcpEntry(account)
    }
    val brandPrimary by animateColorAsState(preset.adaptivePrimary(colors.isDark), tween(320), label = "ccp_bp")

    var copiedCcpRecently by remember { mutableStateOf(false) }
    var copiedRipRecently by remember { mutableStateOf(false) }
    var copiedAllRecently by remember { mutableStateOf(false) }

    // Standardized 0.5s hold (~100ms TapTimeout + 400ms linear progress)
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

    LaunchedEffect(copiedCcpRecently) {
        if (copiedCcpRecently) {
            delay(1400)
            copiedCcpRecently = false
        }
    }
    LaunchedEffect(copiedRipRecently) {
        if (copiedRipRecently) {
            delay(1400)
            copiedRipRecently = false
        }
    }
    LaunchedEffect(copiedAllRecently) {
        if (copiedAllRecently) {
            delay(1400)
            copiedAllRecently = false
        }
    }

    val borderCol by animateColorAsState(
        targetValue = when {
            isSelected -> brandPrimary
            holdAnim.value > 0.05f -> brandPrimary
            account.isPinned -> colors.adaptiveAmber.copy(alpha = if (colors.isDark) 0.65f else 0.72f)
            else -> colors.glassBorder
        },
        animationSpec = tween(220),
        label = "ccp_card_border"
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
            .testTag("ccp_vault_card_${account.id}"),
        shape = RoundedCornerShape(18.dp),
        cornerRadius = 18.dp,
        backgroundColor = cardBackground,
        borderColor = borderCol,
        borderWidth = when {
            isSelected -> 1.85.dp
            account.isPinned || holdAnim.value > 0.05f -> 1.35.dp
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
                // Minimal Header Row: Person/App Icon + Name + Pin Icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VaultAppEmblemBadge(preset = preset, size = 40.dp, isArabic = isArabic, showBorder = false)
                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = account.displayFullName,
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

                    val hasRip = account.ripFull.isNotBlank()
                    val statusBadgeColor = if (hasRip) colors.adaptiveEmerald else colors.adaptiveCyan
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(statusBadgeColor.copy(alpha = if (colors.isDark) 0.16f else 0.13f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (hasRip) "RIP ✓" else "CCP",
                            color = statusBadgeColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pin_ccp_${account.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (account.isPinned) colors.adaptiveAmber.copy(alpha = 0.16f)
                                    else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (account.isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                                contentDescription = if (isArabic) "تثبيت في الأعلى" else "Pin to top",
                                tint = if (account.isPinned) colors.adaptiveAmber else colors.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Expanded Structured Utility Rows (single critically damped spring for zero-jank expand/collapse)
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

                        if (account.hasLinkedContact) {
                            val contactMeta = buildString {
                                append(account.contactName)
                                if (account.contactPhone.isNotBlank()) {
                                    append(" • ${if (isStealth) "••••••" else isolateLtr(account.contactPhone)}")
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.adaptiveEmerald.copy(alpha = 0.10f))
                                    .then(
                                        if (account.contactPhone.isNotBlank()) {
                                            Modifier.clickable { onCopyPhone() }
                                        } else Modifier
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContactPhone,
                                    contentDescription = null,
                                    tint = colors.adaptiveEmerald,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = contactMeta,
                                    color = colors.adaptiveEmerald,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        if (account.ccpNumber.isNotBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.glassSurface)
                                    .border(
                                        width = 0.9.dp,
                                        color = if (copiedCcpRecently) colors.adaptiveEmerald.copy(alpha = 0.80f)
                                        else colors.glassBorderSubtle,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        copiedCcpRecently = true
                                        onCopyCcp()
                                    }
                                    .padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isArabic) "الحساب البريدي • المفتاح" else "CCP • CLÉ",
                                        color = brandPrimary,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = if (isArabic) 0.sp else 0.5.sp
                                    )
                                    val ccpDisplay = if (!isDigitsVisible) "••••••••••" else buildString {
                                        append(account.ccpNumber)
                                        if (account.ccpKey.isNotBlank()) {
                                            append(if (isArabic) "   (${account.ccpKey})" else "   Clé ${account.ccpKey}")
                                        }
                                    }
                                    AnimatedContent(
                                        targetState = ccpDisplay,
                                        transitionSpec = { fadeIn(tween(120, delayMillis = 60)) togetherWith fadeOut(tween(60)) },
                                        label = "ccp_digits_anim"
                                    ) { textVal ->
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = textVal,
                                                color = colors.textPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace,
                                                style = TextStyle(fontFeatureSettings = "tnum")
                                            )
                                        }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = onToggleDigitsVisibility, modifier = Modifier.size(48.dp)) {
                                        Icon(
                                            imageVector = if (isDigitsVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = if (isArabic) "إظهار/إخفاء" else "Show/Hide",
                                            tint = brandPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            copiedCcpRecently = true
                                            onCopyCcp()
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (copiedCcpRecently) Icons.Default.Check else Icons.Default.ContentCopy,
                                            contentDescription = if (isArabic) "نسخ رقم الحساب" else "Copy CCP",
                                            tint = if (copiedCcpRecently) colors.adaptiveEmerald else brandPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (account.ripFull.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.glassSurface)
                                    .border(
                                        width = 0.9.dp,
                                        color = if (copiedRipRecently) colors.adaptiveEmerald.copy(alpha = 0.85f)
                                        else colors.glassBorderSubtle,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        copiedRipRecently = true
                                        onCopyRip()
                                    }
                                    .padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isArabic) "الهوية البريدية (بريد الجزائر)" else "RIP (ALGÉRIE POSTE)",
                                        color = colors.adaptiveEmerald,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = if (isArabic) 0.sp else 0.5.sp
                                    )
                                    val ripDisplay = if (!isDigitsVisible) "007 99999 •••••••••• ••" else {
                                        HubVaultCodec.formatRipGrouped(account.ripFull)
                                    }
                                    AnimatedContent(
                                        targetState = ripDisplay,
                                        transitionSpec = { fadeIn(tween(120, delayMillis = 60)) togetherWith fadeOut(tween(60)) },
                                        label = "rip_digits_anim"
                                    ) { textVal ->
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = textVal,
                                                color = colors.textPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace,
                                                style = TextStyle(fontFeatureSettings = "tnum"),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        copiedRipRecently = true
                                        onCopyRip()
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (copiedRipRecently) Icons.Default.Check else Icons.Default.ContentCopy,
                                        contentDescription = if (isArabic) "نسخ الهوية البريدية" else "Copy RIP",
                                        tint = colors.adaptiveEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Note + Quick Utility Footer Actions (48dp touch targets)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (account.agencyNote.isNotBlank()) {
                                Text(
                                    text = account.agencyNote,
                                    color = colors.textSecondary,
                                    fontSize = 11.5.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                            } else {
                                Row(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.glassSurface)
                                        .border(0.8.dp, colors.glassBorderSubtle, RoundedCornerShape(12.dp))
                                        .clickable { onCopyName() }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = brandPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (isArabic) "نسخ الاسم" else "Copy Name",
                                        color = colors.textSecondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(modifier = Modifier.weight(1f))
                            }

                            Row(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (copiedAllRecently) colors.adaptiveEmerald.copy(alpha = 0.20f)
                                        else brandPrimary.copy(alpha = 0.14f)
                                    )
                                    .border(
                                        0.8.dp,
                                        if (copiedAllRecently) colors.adaptiveEmerald.copy(alpha = 0.55f)
                                        else brandPrimary.copy(alpha = 0.38f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        copiedAllRecently = true
                                        onCopyAll()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (copiedAllRecently) Icons.Default.Check else Icons.Default.ContentCopy,
                                    contentDescription = null,
                                    tint = if (copiedAllRecently) colors.adaptiveEmerald else brandPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (copiedAllRecently) {
                                        if (isArabic) "تم النسخ ✓" else "Copied ✓"
                                    } else {
                                        if (isArabic) "نسخ الكل" else "Copy All"
                                    },
                                    color = if (copiedAllRecently) colors.adaptiveEmerald else brandPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
