package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ArchivedAlgPosteSmsEntity
import com.example.sms.SmsBalanceSnapshot
import com.example.ui.i18n.formatDate
import com.example.ui.i18n.formatDzdAmount
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassColors
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveTypography
import com.example.ui.theme.contrastInk
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SmsCleanBalanceTimelineRow(
    snapshot: SmsBalanceSnapshot,
    delta: Double?,
    isArabic: Boolean,
    isStealth: Boolean,
    currency: String,
    colors: LiquidGlassColors,
    failedStatusLabel: String? = null,
    failedStatusColor: Color = colors.adaptiveRose,
    isAlreadyAdded: Boolean = false,
    onAddToFromLog: ((SmsBalanceSnapshot, Double?) -> Unit)? = null
) {
    var peekRaw by remember { mutableStateOf(false) }
    var showAddToMenu by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val typo = LocalAdaptiveTypography.current
    val dimens = LocalAdaptiveDimens.current

    val effectiveDelta = when {
        snapshot.hasTransaction && snapshot.transactionAmount > 0.0 -> {
            if (snapshot.isExpense) -snapshot.transactionAmount else snapshot.transactionAmount
        }
        else -> delta
    }
    val canAddTo = !isAlreadyAdded && onAddToFromLog != null && (
        (snapshot.hasTransaction && snapshot.transactionAmount > 0.0) ||
            (effectiveDelta != null && abs(effectiveDelta) > 0.005)
        )
    val deltaColor = when {
        effectiveDelta == null -> colors.textMuted
        effectiveDelta > 0.005 -> colors.adaptiveEmerald
        effectiveDelta < -0.005 -> colors.adaptiveRose
        else -> colors.textMuted
    }
    val deltaLabel = when {
        isStealth -> "••••"
        effectiveDelta == null -> if (isArabic) "رصيد افتتاحي" else "Opening"
        effectiveDelta > 0.005 -> isolateLtr("+" + formatDzdAmount(effectiveDelta, currency))
        effectiveDelta < -0.005 -> isolateLtr("-" + formatDzdAmount(abs(effectiveDelta), currency))
        else -> if (isArabic) "مزامنة" else "Sync"
    }
    val operationLabel = when {
        snapshot.hasExplicitFeeKeyword -> if (isArabic) "رسوم / ضريبة" else "Bank Fee / Tax"
        snapshot.hasTransaction && snapshot.isExpense -> if (isArabic) "سحب / دفع (مصروف)" else "Debit / Payment"
        snapshot.hasTransaction && !snapshot.isExpense -> if (isArabic) "إيداع / تحويل وارد" else "Credit / Deposit"
        delta != null && delta > 0.005 -> if (isArabic) "زيادة رصيد" else "Balance Credit"
        delta != null && delta < -0.005 -> if (isArabic) "نقص رصيد" else "Balance Debit"
        else -> if (isArabic) "تحديث رصيد" else "Balance Check"
    }
    val opIcon = when {
        effectiveDelta != null && effectiveDelta > 0.005 -> Icons.AutoMirrored.Filled.TrendingUp
        effectiveDelta != null && effectiveDelta < -0.005 -> Icons.AutoMirrored.Filled.TrendingDown
        else -> Icons.Default.AccountBalanceWallet
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = { if (snapshot.rawBody.isNotBlank()) peekRaw = !peekRaw },
                    onLongClick = if (canAddTo) {
                        {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            showAddToMenu = true
                        }
                    } else null
                )
                .padding(horizontal = dimens.cardPadding, vertical = 12.dp)
        ) {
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
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(deltaColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = opIcon,
                            contentDescription = null,
                            tint = deltaColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = operationLabel,
                            color = colors.textPrimary,
                            fontSize = typo.body,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${if (isArabic) snapshot.sender.ifBlank { "بريد الجزائر" } else snapshot.sender.ifBlank { "ALG Poste" }} • ${isolateLtr(formatDate(snapshot.timestampMillis, isArabic))}",
                            color = colors.textMuted,
                            fontSize = typo.bodyXs,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!failedStatusLabel.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(failedStatusColor.copy(alpha = 0.15f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = failedStatusLabel,
                                    color = failedStatusColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else if (isAlreadyAdded) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(colors.adaptiveEmerald.copy(alpha = 0.15f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (isArabic) "مضافة ✓" else "Added ✓",
                                    color = colors.adaptiveEmerald,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(dimens.cornerRadiusXs))
                            .background(deltaColor.copy(alpha = 0.14f))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = deltaLabel,
                            color = deltaColor,
                            fontSize = typo.bodySm,
                            fontWeight = FontWeight.ExtraBold,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "${if (isArabic) "الرصيد:" else "Solde:"} ${isolateLtr(formatDzdAmount(snapshot.balance, currency, isStealth))}",
                        color = if (snapshot.balance < 0.0) colors.adaptiveRose else colors.textMuted,
                        fontSize = typo.caption,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1
                    )
                }
            }

            AnimatedVisibility(visible = peekRaw && snapshot.rawBody.isNotBlank()) {
                Text(
                    text = if (isStealth) "••••••" else isolateLtr(snapshot.rawBody),
                    color = colors.textMuted,
                    fontSize = typo.bodyXs,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.glassSurface)
                        .padding(10.dp)
                )
            }
        }

        DropdownMenu(
            expanded = showAddToMenu,
            onDismissRequest = { showAddToMenu = false },
            modifier = Modifier
                .background(colors.glassCard)
                .border(0.8.dp, colors.glassBorderSubtle, RoundedCornerShape(4.dp))
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = "Add To",
                        color = colors.textPrimary,
                        fontSize = typo.bodySm,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                },
                onClick = {
                    showAddToMenu = false
                    onAddToFromLog?.invoke(snapshot, effectiveDelta)
                },
                modifier = Modifier.testTag("balance_log_add_to_item")
            )
        }
    }
}

@Composable
fun SmsCleanArchiveRow(
    item: ArchivedAlgPosteSmsEntity,
    isArabic: Boolean,
    isStealth: Boolean,
    currency: String,
    colors: LiquidGlassColors
) {
    var showRaw by remember { mutableStateOf(false) }
    val typo = LocalAdaptiveTypography.current
    val dimens = LocalAdaptiveDimens.current
    val amountText = item.extractedTxAmount?.let { amt ->
        val isExp = item.extractedIsExpense ?: true
        val prefix = if (isExp) "-" else "+"
        val color = if (isExp) colors.adaptiveRose else colors.adaptiveEmerald
        (if (isStealth) "••••" else isolateLtr("$prefix${formatDzdAmount(amt, currency)}")) to color
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showRaw = !showRaw }
            .padding(horizontal = dimens.cardPadding, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = colors.adaptiveCyan,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isArabic) item.sender.ifBlank { "بريد الجزائر" } else item.sender.ifBlank { "ALG Poste" },
                        color = colors.textPrimary,
                        fontSize = typo.body,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = isolateLtr(formatDate(item.receivedAtMillis, isArabic)),
                        color = colors.textMuted,
                        fontSize = typo.bodyXs,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                if (amountText != null) {
                    Text(
                        text = amountText.first,
                        color = amountText.second,
                        fontSize = typo.body,
                        fontWeight = FontWeight.ExtraBold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1
                    )
                }
                item.extractedBalance?.let { bal ->
                    Text(
                        text = if (isStealth) "••••" else "${if (isArabic) "رصيد:" else "Solde:"} ${isolateLtr(formatDzdAmount(bal, currency))}",
                        color = if (bal < 0.0) colors.adaptiveRose else colors.textMuted,
                        fontSize = typo.bodyXs,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1
                    )
                }
            }
        }

        AnimatedVisibility(visible = showRaw) {
            Text(
                text = if (isStealth) "••••••" else isolateLtr(item.rawBody),
                color = colors.textSecondary,
                fontSize = typo.bodyXs,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
fun SmsManualTestAccordion(
    latestBalance: Double,
    manualSmsText: String,
    onManualSmsTextChange: (String) -> Unit,
    onAnalyzeManualSms: (sender: String, body: String) -> Unit,
    isArabic: Boolean,
    colors: LiquidGlassColors
) {
    var expanded by remember { mutableStateOf(false) }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = colors.glassCard,
        borderColor = colors.glassBorderSubtle,
        shape = RoundedCornerShape(18.dp),
        cornerRadius = 18.dp,
        breathingGlow = false
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = colors.adaptiveCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isArabic) "اختبار تحليل رسالة يدوياً" else "Manual SMS Analyzer",
                        color = colors.textPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(if (expanded) 180f else 0f)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.glassSurface)
                            .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        if (manualSmsText.isEmpty()) {
                            Text(
                                text = if (isArabic) "ألصق رسالة بريد الجزائر هنا..." else "Paste an ALG Poste SMS here...",
                                color = colors.textMuted.copy(alpha = 0.65f),
                                fontSize = 12.sp
                            )
                        }
                        BasicTextField(
                            value = manualSmsText,
                            onValueChange = onManualSmsTextChange,
                            textStyle = TextStyle(
                                color = colors.textPrimary,
                                fontSize = 13.sp,
                                fontFamily = FontFamily.Monospace,
                                textDirection = TextDirection.Ltr
                            ),
                            cursorBrush = SolidColor(colors.adaptiveCyan),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("manual_sms_input")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.adaptiveRose.copy(alpha = 0.14f))
                                .clickable {
                                    onManualSmsTextChange("ALG Poste: Retrait GAB -300.00 DA le 15/11/2026. Nouveau solde: 24500.00 DA")
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isArabic) "نموذج سحب" else "Sample Withdraw",
                                color = colors.adaptiveRose,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.adaptiveEmerald.copy(alpha = 0.14f))
                                .clickable {
                                    val base = if (latestBalance >= 1000.0) latestBalance else 24500.0
                                    val nextFmt = String.format(Locale.US, "%.2f", base + 15000.0)
                                    onManualSmsTextChange("ALG Poste: Virement reçu +15000.00 DA. Nouveau solde: $nextFmt DA")
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isArabic) "نموذج دخل" else "Sample Income",
                                color = colors.adaptiveEmerald,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    GlassButton(
                        text = if (isArabic) "تحليل الرسالة" else "Analyze SMS",
                        enabled = manualSmsText.isNotBlank(),
                        containerColor = colors.adaptiveCyan,
                        contentColor = colors.adaptiveCyan.contrastInk(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("analyze_manual_sms_button"),
                        onClick = {
                            onAnalyzeManualSms("ALG Poste", manualSmsText)
                            onManualSmsTextChange("")
                        }
                    )
                }
            }
        }
    }
}
