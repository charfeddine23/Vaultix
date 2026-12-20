package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HistoryToggleOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ArchivedAlgPosteSmsEntity
import com.example.sms.AnnualSmsTaxesSummary
import com.example.sms.SmsBalanceSnapshot
import com.example.sms.SmsFailedTransactionEntry
import com.example.sms.SmsTaxAnomalyEntry
import com.example.ui.i18n.formatDate
import com.example.ui.i18n.formatDzdAmount
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassColors
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveTypography
import com.example.ui.theme.LocalBreathingGlowEnabled
import com.example.ui.theme.contrastInk
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

enum class SmsWorkspaceTab {
    TAXES,
    TRANSACTIONS,
    FAILED,
    ARCHIVE
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmsHeroBalanceCard(
    latestBalance: Double,
    latestDelta: Double?,
    updatedAtMillis: Long,
    currencyCode: String,
    isStealth: Boolean,
    hasSmsPerm: Boolean,
    autoSyncEnabled: Boolean,
    hasFreshBaseline: Boolean,
    baselineMillis: Long,
    controlsExpanded: Boolean,
    isArabic: Boolean,
    colors: LiquidGlassColors,
    onUnifiedSyncClick: () -> Unit,
    onToggleControls: () -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onSkipOldSms: () -> Unit,
    onResetBaseline: () -> Unit
) {
    val hasBalance = updatedAtMillis > 0L || latestBalance >= 0.0
    val isNegativeBalance = hasBalance && latestBalance < 0.0
    val breathing = LocalBreathingGlowEnabled.current
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current
    val tnum = TextStyle(fontFeatureSettings = "tnum")
    val heroAccent = if (isNegativeBalance) colors.adaptiveRose else colors.adaptiveCyan

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sms_extracted_balance_card"),
        backgroundColor = colors.glassCard,
        borderColor = heroAccent.copy(alpha = 0.42f),
        shape = RoundedCornerShape(dimens.cornerRadiusXl),
        cornerRadius = dimens.cornerRadiusXl,
        breathingGlow = breathing
    ) {
        val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                heroAccent.copy(alpha = if (colors.isDark) 0.16f else 0.09f),
                                colors.adaptiveEmerald.copy(alpha = if (colors.isDark) 0.07f else 0.04f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * (if (isRtl) 0.15f else 0.85f), size.height * 0.12f),
                            radius = size.width * 0.78f
                        )
                    )
                    // Subtle telemetry horizontal hairline grid
                    drawLine(
                        color = heroAccent.copy(alpha = 0.08f),
                        start = Offset(0f, size.height * 0.48f),
                        end = Offset(size.width, size.height * 0.48f),
                        strokeWidth = 1f
                    )
                }
        ) {
            Column(modifier = Modifier.padding(dimens.cardPadding)) {
                // Cockpit Header Strip: Live Status Pill + Controls Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            colors.adaptiveCyan.copy(alpha = 0.24f),
                                            colors.adaptiveEmerald.copy(alpha = 0.18f)
                                        )
                                    )
                                )
                                .border(1.dp, colors.adaptiveCyan.copy(alpha = 0.40f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = colors.adaptiveCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) "مركز مزامنة بريدي موب" else "BaridiMob SMS Hub",
                                color = colors.textPrimary,
                                fontSize = typo.bodyLg,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                !hasSmsPerm -> colors.adaptiveRose
                                                autoSyncEnabled -> colors.adaptiveEmerald
                                                else -> colors.adaptiveAmber
                                            }
                                        )
                                )
                                val statusText = when {
                                    !hasSmsPerm -> if (isArabic) "يتطلب إذن الرسائل" else "SMS permission required"
                                    autoSyncEnabled -> if (isArabic) "مراقبة فورية نشطة" else "Live auto-sync active"
                                    else -> if (isArabic) "وضع المزامنة اليدوية" else "Manual sync mode"
                                }
                                Text(
                                    text = statusText,
                                    color = if (hasSmsPerm && autoSyncEnabled) colors.adaptiveEmerald else colors.textMuted,
                                    fontSize = typo.bodyXs,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (controlsExpanded) colors.adaptiveCyan.copy(alpha = 0.20f) else colors.glassSurface)
                            .border(
                                0.9.dp,
                                if (controlsExpanded) colors.adaptiveCyan.copy(alpha = 0.55f) else colors.glassBorderSubtle,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable(onClick = onToggleControls)
                            .testTag("sms_controls_toggle_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = if (isArabic) "إعدادات المزامنة" else "Sync controls",
                            tint = if (controlsExpanded) colors.adaptiveCyan else colors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Current Balance + Delta Display Box
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.glassSurface.copy(alpha = 0.60f))
                        .border(0.8.dp, colors.glassBorderSubtle, RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = if (isArabic) "رصيد بريدي موب المستخرج" else "EXTRACTED BARIDIMOB BALANCE",
                        color = colors.textMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = if (isArabic) 0.sp else 0.6.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (hasBalance) {
                            isolateLtr(formatDzdAmount(latestBalance, currencyCode, isStealth))
                        } else {
                            isolateLtr("--- $currencyCode")
                        },
                        color = when {
                            !hasBalance -> colors.textMuted
                            isNegativeBalance -> colors.adaptiveRose
                            else -> colors.textPrimary
                        },
                        fontSize = typo.display,
                        fontWeight = FontWeight.ExtraBold,
                        style = tnum,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (hasBalance && updatedAtMillis > 0L) {
                                (if (isArabic) "آخر تحديث: " else "Updated: ") + isolateLtr(formatDate(updatedAtMillis, isArabic))
                            } else {
                                if (isArabic) "اضغط تحديث لقراءة رصيدك تلقائياً" else "Tap Sync to read your latest Solde"
                            },
                            color = colors.textMuted,
                            fontSize = typo.bodyXs,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (latestDelta != null && abs(latestDelta) > 0.01 && !isStealth) {
                            val isUp = latestDelta > 0
                            val dColor = if (isUp) colors.adaptiveEmerald else colors.adaptiveRose
                            val sign = if (isUp) "+" else "-"
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(dColor.copy(alpha = 0.15f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = isolateLtr("$sign${formatDzdAmount(abs(latestDelta), currencyCode)}"),
                                    color = dColor,
                                    fontSize = typo.bodyXs,
                                    fontWeight = FontWeight.Bold,
                                    style = tnum,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Expandable Sync Controls Drawer (opened via Settings button)
                AnimatedVisibility(
                    visible = controlsExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.glassSurface.copy(alpha = 0.88f))
                            .border(0.8.dp, colors.glassBorderSubtle, RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassButton(
                            text = if (hasSmsPerm) {
                                if (isArabic) "مزامنة وفحص الرسائل الآن" else "Sync Balance & Inbox"
                            } else {
                                if (isArabic) "تفعيل قراءة رسائل بريد الجزائر" else "Enable ALG Poste SMS Sync"
                            },
                            icon = Icons.Default.Refresh,
                            containerColor = colors.adaptiveEmerald,
                            contentColor = colors.adaptiveEmerald.contrastInk(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("scan_alg_poste_sms_button"),
                            onClick = onUnifiedSyncClick
                        )

                        HorizontalDivider(color = colors.glassBorderSubtle.copy(alpha = 0.45f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isArabic) "المراقبة التلقائية" else "Auto-Detect New SMS",
                                    color = colors.textPrimary,
                                    fontSize = typo.body,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isArabic) "رصد المعاملات والضرائب فور وصول الرسالة" else "Detect operations & taxes as SMS arrive",
                                    color = colors.textMuted,
                                    fontSize = typo.bodyXs
                                )
                            }
                            Switch(
                                checked = autoSyncEnabled && hasSmsPerm,
                                onCheckedChange = onToggleAutoSync,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = if (colors.isDark) colors.adaptiveEmerald else Color.White,
                                    checkedTrackColor = if (colors.isDark) colors.adaptiveEmerald.copy(alpha = 0.35f) else colors.adaptiveEmerald,
                                    uncheckedThumbColor = colors.textMuted,
                                    uncheckedTrackColor = colors.glassSurface
                                )
                            )
                        }

                        HorizontalDivider(color = colors.glassBorderSubtle.copy(alpha = 0.45f))

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.HistoryToggleOff,
                                    contentDescription = null,
                                    tint = if (hasFreshBaseline) colors.adaptiveCyan else colors.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = if (hasFreshBaseline) {
                                            if (isArabic) "البدء من الصفر مفعّل" else "Fresh Start Active"
                                        } else {
                                            if (isArabic) "تصفية الرسائل القديمة" else "Old Messages Filter"
                                        },
                                        color = colors.textPrimary,
                                        fontSize = typo.bodySm,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (hasFreshBaseline && baselineMillis > 0L) {
                                        val dateFmt = remember(baselineMillis, isArabic) {
                                            isolateLtr(
                                                SimpleDateFormat("dd/MM HH:mm", if (isArabic) Locale.forLanguageTag("ar") else Locale.US)
                                                    .format(Date(baselineMillis))
                                            )
                                        }
                                        Text(
                                            text = if (isArabic) "تجاهل ما قبل $dateFmt" else "Ignoring before $dateFmt",
                                            color = colors.adaptiveCyan,
                                            fontSize = typo.bodyXs
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.adaptiveCyan.copy(alpha = 0.16f))
                                        .border(0.8.dp, colors.adaptiveCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                        .clickable(onClick = onSkipOldSms)
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("skip_old_sms_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.RestartAlt,
                                            contentDescription = null,
                                            tint = colors.adaptiveCyan,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isArabic) "من الصفر" else "Start 0",
                                            color = colors.adaptiveCyan,
                                            fontSize = typo.bodyXs,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }

                                if (hasFreshBaseline) {
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.glassCard)
                                            .border(0.8.dp, colors.glassBorderSubtle, RoundedCornerShape(10.dp))
                                            .clickable(onClick = onResetBaseline)
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                            .testTag("reset_sms_baseline_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (isArabic) "فحص الكل" else "All",
                                            color = colors.textSecondary,
                                            fontSize = typo.bodyXs,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SmsWorkspaceSegmentedTabs(
    selectedTab: SmsWorkspaceTab,
    taxesCount: Int,
    transactionsCount: Int,
    failedCount: Int = 0,
    archiveCount: Int,
    isArabic: Boolean,
    colors: LiquidGlassColors,
    onSelectTab: (SmsWorkspaceTab) -> Unit
) {
    val typo = LocalAdaptiveTypography.current

    data class TabSpec(
        val tab: SmsWorkspaceTab,
        val label: String,
        val count: Int,
        val icon: ImageVector,
        val accent: Color,
        val tag: String
    )

    val tabs = listOf(
        TabSpec(
            tab = SmsWorkspaceTab.TAXES,
            label = if (isArabic) "الضرائب" else "Taxes",
            count = taxesCount,
            icon = Icons.Default.Policy,
            accent = colors.adaptiveAmber,
            tag = "sms_tab_taxes"
        ),
        TabSpec(
            tab = SmsWorkspaceTab.TRANSACTIONS,
            label = if (isArabic) "المعاملات" else "Activity",
            count = transactionsCount,
            icon = Icons.Default.SwapHoriz,
            accent = colors.adaptiveEmerald,
            tag = "sms_tab_transactions"
        ),
        TabSpec(
            tab = SmsWorkspaceTab.FAILED,
            label = if (isArabic) "الفاشلة" else "Failed",
            count = failedCount,
            icon = Icons.Default.Replay,
            accent = colors.adaptiveRose,
            tag = "sms_tab_failed"
        ),
        TabSpec(
            tab = SmsWorkspaceTab.ARCHIVE,
            label = if (isArabic) "الأرشيف" else "Archive",
            count = archiveCount,
            icon = Icons.Default.VerifiedUser,
            accent = colors.adaptiveCyan,
            tag = "sms_tab_archive"
        )
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.glassSurface)
            .border(0.9.dp, colors.glassBorderSubtle, RoundedCornerShape(18.dp))
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        tabs.forEach { item ->
            val selected = selectedTab == item.tab
            val bgColor by animateColorAsState(
                targetValue = if (selected) item.accent.copy(alpha = 0.20f) else Color.Transparent,
                animationSpec = tween(200),
                label = "sms_tab_bg_${item.tab.name}"
            )
            val borderColor by animateColorAsState(
                targetValue = if (selected) item.accent.copy(alpha = 0.55f) else Color.Transparent,
                animationSpec = tween(200),
                label = "sms_tab_border_${item.tab.name}"
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgColor)
                    .border(
                        width = if (selected) 1.dp else 0.dp,
                        color = borderColor,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = item.accent),
                        onClick = { onSelectTab(item.tab) }
                    )
                    .padding(horizontal = 4.dp, vertical = 7.dp)
                    .testTag(item.tag),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = if (selected) item.accent else colors.textMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (item.count > 0 || selected) item.accent.copy(alpha = 0.16f)
                                else colors.glassCard.copy(alpha = 0.65f)
                            )
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "${item.count}",
                            color = if (selected || item.count > 0) item.accent else colors.textMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = item.label,
                    color = if (selected) item.accent else colors.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmsAnnualTaxSummaryCard(
    summary: AnnualSmsTaxesSummary,
    currencyCode: String,
    isStealth: Boolean,
    isArabic: Boolean,
    colors: LiquidGlassColors
) {
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current
    val tnum = TextStyle(fontFeatureSettings = "tnum")

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sms_annual_taxes_summary_card"),
        backgroundColor = colors.glassCard,
        borderColor = colors.adaptiveAmber.copy(alpha = 0.52f),
        shape = RoundedCornerShape(dimens.cornerRadiusLg),
        cornerRadius = dimens.cornerRadiusLg,
        breathingGlow = false
    ) {
        val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                colors.adaptiveAmber.copy(alpha = if (colors.isDark) 0.20f else 0.12f),
                                colors.adaptiveRose.copy(alpha = if (colors.isDark) 0.08f else 0.04f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * (if (isRtl) 0.85f else 0.15f), size.height * 0.2f),
                            radius = size.width * 0.72f
                        )
                    )
                }
                .padding(dimens.cardPadding)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.adaptiveAmber.copy(alpha = 0.18f))
                                .border(0.9.dp, colors.adaptiveAmber.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = colors.adaptiveAmber,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isArabic) "مجموع الضرائب للسنة الحالية" else "Current Year Total Taxes",
                                color = colors.textPrimary,
                                fontSize = typo.bodyLg,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (isArabic) "إجمالي الرسوم والاقتطاعات لسنة ${summary.year}"
                                else "Cumulative deductions for ${summary.year}",
                                color = colors.textMuted,
                                fontSize = typo.bodyXs
                            )
                        }
                    }

                    // Reference Date Pill: 1.1.xxxx
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(colors.adaptiveCyan.copy(alpha = 0.14f))
                            .border(0.9.dp, colors.adaptiveCyan.copy(alpha = 0.42f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("sms_annual_taxes_reference_badge"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = colors.adaptiveCyan,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (isArabic) {
                                "بداية العد ${isolateLtr(summary.referenceStartDateLabel)}"
                            } else {
                                "Since ${summary.referenceStartDateLabel}"
                            },
                            color = colors.adaptiveCyan,
                            fontSize = typo.caption,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = isolateLtr(formatDzdAmount(summary.totalYearTaxesDzd, currencyCode, isStealth)),
                    color = colors.adaptiveAmber,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    style = tnum,
                    modifier = Modifier.testTag("sms_annual_taxes_total_amount")
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.glassSurface)
                            .border(0.7.dp, colors.glassBorderSubtle, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isArabic) "${summary.yearTaxCount} عملية اقتطاع" else "${summary.yearTaxCount} entries",
                            color = colors.textSecondary,
                            fontSize = typo.bodyXs,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.adaptiveEmerald.copy(alpha = 0.12f))
                            .border(0.7.dp, colors.adaptiveEmerald.copy(alpha = 0.30f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isArabic) {
                                "مسجلة: ${isolateLtr(formatDzdAmount(summary.recordedYearTaxesDzd, currencyCode, isStealth))}"
                            } else {
                                "Logged: ${formatDzdAmount(summary.recordedYearTaxesDzd, currencyCode, isStealth)}"
                            },
                            color = colors.adaptiveEmerald,
                            fontSize = typo.bodyXs,
                            fontWeight = FontWeight.Bold,
                            style = tnum,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SmsTaxFeeCompactCard(
    anomaly: SmsTaxAnomalyEntry,
    isArabic: Boolean,
    isStealth: Boolean,
    currency: String,
    colors: LiquidGlassColors,
    onRecordAsExpense: () -> Unit,
    onDismiss: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tax_discrepancy_hunter_card"),
        backgroundColor = colors.glassCard,
        borderColor = colors.adaptiveAmber.copy(alpha = 0.42f),
        shape = RoundedCornerShape(dimens.cornerRadiusLg),
        cornerRadius = dimens.cornerRadiusLg
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Distinct Amber/Rose vertical edge ribbon
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(listOf(colors.adaptiveAmber, colors.adaptiveRose))
                    )
            )
            Column(modifier = Modifier.weight(1f).padding(dimens.cardPaddingSmall)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expanded = !expanded },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(colors.adaptiveAmber.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Policy,
                            contentDescription = null,
                            tint = colors.adaptiveAmber,
                            modifier = Modifier.size(dimens.iconSizeSm)
                        )
                    }
                    Spacer(modifier = Modifier.width(dimens.spacingSm))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) anomaly.titleAr else anomaly.titleEn,
                            color = colors.textPrimary,
                            fontSize = typo.body,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = isolateLtr(formatDate(anomaly.detectedAtMillis, isArabic)),
                            color = colors.textMuted,
                            fontSize = typo.bodyXs,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(colors.adaptiveRose.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isStealth) "••••" else isolateLtr("-" + formatDzdAmount(anomaly.taxAmount, currency, false)),
                            color = colors.adaptiveRose,
                            fontSize = typo.body,
                            fontWeight = FontWeight.ExtraBold,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isArabic) "تجاهل" else "Dismiss",
                            tint = colors.textMuted,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = expanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .clip(RoundedCornerShape(dimens.cornerRadiusSm))
                            .background(colors.glassSurface)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isStealth) "••••••" else if (isArabic) anomaly.explanationAr else anomaly.explanationEn,
                            color = colors.textSecondary,
                            fontSize = typo.bodySm
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (anomaly.isRecordedAsExpense) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.adaptiveEmerald.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = colors.adaptiveEmerald,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isArabic) "تم تسجيل الاقتطاع في المصاريف" else "Fee logged to Expenses",
                            color = colors.adaptiveEmerald,
                            fontSize = typo.bodySm,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = dimens.buttonHeight)
                            .clip(RoundedCornerShape(dimens.cornerRadiusSm))
                            .background(colors.adaptiveAmber.copy(alpha = 0.18f))
                            .border(0.8.dp, colors.adaptiveAmber.copy(alpha = 0.5f), RoundedCornerShape(dimens.cornerRadiusSm))
                            .clickable(onClick = onRecordAsExpense)
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .testTag("record_tax_expense_button"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddCircle,
                            contentDescription = null,
                            tint = colors.adaptiveAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isArabic) "تسجيل كرسوم في المصاريف" else "Record Fee as Expense",
                            color = colors.adaptiveAmber,
                            fontSize = typo.bodySm,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

