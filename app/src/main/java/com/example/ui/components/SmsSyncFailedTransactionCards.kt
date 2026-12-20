package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sms.SmsFailedTransactionEntry
import com.example.ui.i18n.formatDate
import com.example.ui.i18n.formatDzdAmount
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassColors
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveTypography

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmsFailedTransactionsSummaryCard(
    failedEntries: List<SmsFailedTransactionEntry>,
    conflictingMap: Map<String, List<Long>>,
    currencyCode: String,
    isStealth: Boolean,
    isArabic: Boolean,
    colors: LiquidGlassColors
) {
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current
    val tnum = TextStyle(fontFeatureSettings = "tnum")

    val totalRecovered = failedEntries.sumOf { it.recoveredAmount }
    val totalUnrefundedFees = failedEntries.sumOf { it.unrefundedFeeAmount }
    val conflictingCount = failedEntries.count { (conflictingMap[it.id]?.size ?: 0) > 0 }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sms_failed_transactions_summary_card"),
        backgroundColor = colors.glassCard,
        borderColor = colors.adaptiveRose.copy(alpha = 0.48f),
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
                                colors.adaptiveRose.copy(alpha = if (colors.isDark) 0.18f else 0.10f),
                                colors.adaptiveEmerald.copy(alpha = if (colors.isDark) 0.08f else 0.04f),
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
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(colors.adaptiveRose.copy(alpha = 0.16f))
                                .border(0.9.dp, colors.adaptiveRose.copy(alpha = 0.45f), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Replay,
                                contentDescription = null,
                                tint = colors.adaptiveRose,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isArabic) "التعاملات الفاشلة (الوهمية)" else "Failed / Ghost Transactions",
                                color = colors.textPrimary,
                                fontSize = typo.bodyLg,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (isArabic) {
                                    "رصد المبالغ المخصومة خطأً والمسترجعة تلقائياً أو برسالة"
                                } else {
                                    "Catches failed debits recovered on later SMS or refund alerts"
                                },
                                color = colors.textMuted,
                                fontSize = typo.bodyXs
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background((if (conflictingCount > 0) colors.adaptiveAmber else colors.adaptiveEmerald).copy(alpha = 0.14f))
                            .border(
                                0.9.dp,
                                (if (conflictingCount > 0) colors.adaptiveAmber else colors.adaptiveEmerald).copy(alpha = 0.42f),
                                RoundedCornerShape(50)
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = if (conflictingCount > 0) colors.adaptiveAmber else colors.adaptiveEmerald,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (conflictingCount > 0) {
                                if (isArabic) "تضارب مسجل ($conflictingCount)" else "Conflict ($conflictingCount)"
                            } else {
                                if (isArabic) "الحساب محمي ✓" else "Ledger Protected ✓"
                            },
                            color = if (conflictingCount > 0) colors.adaptiveAmber else colors.adaptiveEmerald,
                            fontSize = typo.caption,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = isolateLtr(formatDzdAmount(totalRecovered, currencyCode, isStealth)),
                    color = colors.adaptiveEmerald,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    style = tnum,
                    modifier = Modifier.testTag("sms_failed_total_recovered")
                )
                Text(
                    text = if (isArabic) "إجمالي المبالغ الفاشلة المسترجعة للرصيد" else "Total failed debit funds returned to balance",
                    color = colors.textMuted,
                    fontSize = typo.bodyXs
                )

                Spacer(modifier = Modifier.height(10.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.glassSurface)
                            .border(0.7.dp, colors.glassBorderSubtle, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isArabic) "${failedEntries.size} عملية مرصودة" else "${failedEntries.size} caught ops",
                            color = colors.textSecondary,
                            fontSize = typo.bodyXs,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (totalUnrefundedFees >= 0.01) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.adaptiveAmber.copy(alpha = 0.14f))
                                .border(0.7.dp, colors.adaptiveAmber.copy(alpha = 0.32f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (isArabic) {
                                    "رسوم بقيت مقتطعة: ${isolateLtr(formatDzdAmount(totalUnrefundedFees, currencyCode, isStealth))}"
                                } else {
                                    "Unrefunded fees: ${formatDzdAmount(totalUnrefundedFees, currencyCode, isStealth)}"
                                },
                                color = colors.adaptiveAmber,
                                fontSize = typo.bodyXs,
                                fontWeight = FontWeight.Bold,
                                style = tnum
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmsFailedTransactionCard(
    entry: SmsFailedTransactionEntry,
    conflictingLedgerCount: Int,
    isArabic: Boolean,
    isStealth: Boolean,
    currency: String,
    colors: LiquidGlassColors,
    onResolveConflicting: () -> Unit,
    onDismiss: () -> Unit
) {
    var showRawMessages by remember(entry.id) { mutableStateOf(false) }
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current
    val tnum = TextStyle(fontFeatureSettings = "tnum")

    val kindLabel = when (entry.detectionKind) {
        "EXPLICIT_REFUND_REVERSAL" -> if (isArabic) "استرجاع برسالة إلغاء" else "Explicit Reversal"
        "FAILED_WITH_FEE_KEPT" -> if (isArabic) "استرجاع صامت (رسوم مقتطعة)" else "Silent Return (Fee Kept)"
        "MULTI_DEBIT_RECOVERY" -> if (isArabic) "استرجاع مجمع" else "Batch Recovery"
        "EXPLICIT_FAILED_NO_DEDUCTION" -> if (isArabic) "فشل بدون خصم" else "Failed (No Debit)"
        "EXPLICIT_REVERSAL_UNLINKED" -> if (isArabic) "إشعار إلغاء / استرجاع" else "Reversal Notice"
        else -> if (isArabic) "رصد صامت بالرسالة القادمة" else "Silent Next-SMS Catch"
    }
    val kindAccent = when (entry.detectionKind) {
        "FAILED_WITH_FEE_KEPT" -> colors.adaptiveAmber
        "EXPLICIT_REFUND_REVERSAL", "SILENT_BALANCE_JUMP", "MULTI_DEBIT_RECOVERY" -> colors.adaptiveEmerald
        else -> colors.adaptiveRose
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sms_failed_transaction_card"),
        backgroundColor = colors.glassCard,
        borderColor = colors.adaptiveRose.copy(alpha = 0.42f),
        shape = RoundedCornerShape(dimens.cornerRadiusLg),
        cornerRadius = dimens.cornerRadiusLg
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(listOf(colors.adaptiveRose, colors.adaptiveAmber, colors.adaptiveEmerald))
                    )
            )
            Column(modifier = Modifier.weight(1f).padding(dimens.cardPaddingSmall)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(colors.adaptiveRose.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Replay,
                            contentDescription = null,
                            tint = colors.adaptiveRose,
                            modifier = Modifier.size(dimens.iconSizeSm)
                        )
                    }
                    Spacer(modifier = Modifier.width(dimens.spacingSm))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) entry.titleAr else entry.titleEn,
                            color = colors.textPrimary,
                            fontSize = typo.body,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(kindAccent.copy(alpha = 0.15f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "$kindLabel • ${entry.confidencePercent}%",
                                    color = kindAccent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = isolateLtr(formatDate(entry.recoveredTimestampMillis, isArabic)),
                                color = colors.textMuted,
                                fontSize = typo.bodyXs,
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(colors.adaptiveEmerald.copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isStealth) "••••" else isolateLtr("+" + formatDzdAmount(entry.recoveredAmount, currency, false)),
                                color = colors.adaptiveEmerald,
                                fontSize = typo.bodySm,
                                fontWeight = FontWeight.ExtraBold,
                                style = tnum,
                                maxLines = 1
                            )
                        }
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

                Spacer(modifier = Modifier.height(10.dp))

                // 4-step Balance Proof Grid
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.glassSurface)
                        .border(0.7.dp, colors.glassBorderSubtle, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FailedProofCell(
                            label = if (isArabic) "قبل الخصم" else "Before Debit",
                            value = isolateLtr(formatDzdAmount(entry.balanceBeforeDebit, currency, isStealth)),
                            valueColor = colors.textSecondary,
                            mutedColor = colors.textMuted,
                            modifier = Modifier.weight(1f)
                        )
                        FailedProofCell(
                            label = if (isArabic) "بعد الخصم الوهمي" else "After Ghost Debit",
                            value = isolateLtr(formatDzdAmount(entry.balanceAfterDebit, currency, isStealth)),
                            valueColor = colors.adaptiveRose,
                            mutedColor = colors.textMuted,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider(color = colors.glassBorderSubtle.copy(alpha = 0.35f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FailedProofCell(
                            label = if (isArabic) "المتوقع لاحقاً" else "Expected Next",
                            value = isolateLtr(formatDzdAmount(entry.expectedBalanceBeforeRecovery, currency, isStealth)),
                            valueColor = colors.textSecondary,
                            mutedColor = colors.textMuted,
                            modifier = Modifier.weight(1f)
                        )
                        FailedProofCell(
                            label = if (isArabic) "الفعلي عند الرجوع" else "Actual Returned",
                            value = isolateLtr(formatDzdAmount(entry.actualBalanceAtRecovery, currency, isStealth)),
                            valueColor = colors.adaptiveEmerald,
                            mutedColor = colors.textMuted,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (isStealth) "••••••" else if (isArabic) entry.explanationAr else entry.explanationEn,
                    color = colors.textSecondary,
                    fontSize = typo.bodyXs,
                    lineHeight = 16.sp
                )

                if (entry.debitRawBody.isNotBlank() || entry.recoveryRawBody.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (showRawMessages) {
                            if (isArabic) "إخفاء نصوص الرسائل ▲" else "Hide SMS evidence ▲"
                        } else {
                            if (isArabic) "عرض نصوص رسالتي الخصم والاسترجاع ▼" else "Show debit & recovery SMS ▼"
                        },
                        color = colors.adaptiveCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { showRawMessages = !showRawMessages }
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                    )
                    AnimatedVisibility(visible = showRawMessages) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (entry.debitRawBody.isNotBlank()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.adaptiveRose.copy(alpha = 0.08f))
                                        .border(0.6.dp, colors.adaptiveRose.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = if (isArabic) "1) رسالة الخصم الفاشلة:" else "1) Failed Debit SMS:",
                                        color = colors.adaptiveRose,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isStealth) "••••••" else isolateLtr(entry.debitRawBody),
                                        color = colors.textSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            if (entry.recoveryRawBody.isNotBlank() && entry.recoverySmsId != entry.failedDebitSmsId) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.adaptiveEmerald.copy(alpha = 0.08f))
                                        .border(0.6.dp, colors.adaptiveEmerald.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = if (isArabic) "2) الرسالة الكاشفة للاسترجاع:" else "2) Recovery Reveal SMS:",
                                        color = colors.adaptiveEmerald,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isStealth) "••••••" else isolateLtr(entry.recoveryRawBody),
                                        color = colors.textSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (conflictingLedgerCount > 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = dimens.buttonHeight)
                            .clip(RoundedCornerShape(dimens.cornerRadiusSm))
                            .background(colors.adaptiveRose.copy(alpha = 0.18f))
                            .border(0.8.dp, colors.adaptiveRose.copy(alpha = 0.55f), RoundedCornerShape(dimens.cornerRadiusSm))
                            .clickable(onClick = onResolveConflicting)
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .testTag("resolve_failed_tx_button"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = null,
                            tint = colors.adaptiveRose,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isArabic) {
                                "حذف المعاملة الوهمية المسجلة لمنع التناقض ($conflictingLedgerCount)"
                            } else {
                                "Delete Ghost Ledger Entry to Fix Balance ($conflictingLedgerCount)"
                            },
                            color = colors.adaptiveRose,
                            fontSize = typo.bodySm,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.adaptiveEmerald.copy(alpha = 0.13f))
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
                            text = if (isArabic) {
                                "مستبعدة تلقائياً من المصاريف والدخل لمنع الخلط ✓"
                            } else {
                                "Auto-excluded from Expenses & Income ✓"
                            },
                            color = colors.adaptiveEmerald,
                            fontSize = typo.bodyXs,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FailedProofCell(
    label: String,
    value: String,
    valueColor: Color,
    mutedColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            color = mutedColor,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.ExtraBold,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
