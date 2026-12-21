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
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Policy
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
import com.example.sms.AnnualSmsTaxesSummary
import com.example.sms.SmsTaxAnomalyEntry
import com.example.ui.i18n.formatDate
import com.example.ui.i18n.formatDzdAmount
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassColors
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveTypography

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
