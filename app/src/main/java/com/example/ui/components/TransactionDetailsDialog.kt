package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ExpenseCategories
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.formatDzd
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.solidOver
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TransactionDetailsDialog(
    transaction: TransactionEntity,
    onDismiss: () -> Unit
) {
    val strings = AppStrings.current
    val isArabic = strings is ArabicStrings
    val colors = LiquidGlassTheme.colors
    val palette = rememberAuraPalette()
    val font = hubDisplayFont(isArabic)

    val isIncome = transaction.type == TransactionType.INCOME
    val activeAccent = if (isIncome) colors.adaptiveEmerald else colors.adaptiveRose
    val categoryItem = remember(transaction.category) {
        ExpenseCategories.findCategory(transaction.category)
    }
    val formattedDate = remember(transaction.dateMillis) {
        if (transaction.dateMillis > 0L) {
            SimpleDateFormat("yyyy-MM-dd • HH:mm", Locale.US).format(Date(transaction.dateMillis))
        } else {
            "—"
        }
    }
    val formattedAmount = isolateLtr(formatDzd(transaction.amount, strings.currencyCode))

    AuraBottomSheetDialog(
        onDismiss = onDismiss,
        title = if (isArabic) "تفاصيل العملية" else "Transaction Details"
    ) {
        // Read-only Type Toggle Display (mirrors Edit Transaction)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(palette.pillNeutralBg)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (!isIncome) palette.cardBackground else Color.Transparent)
                    .border(
                        width = if (!isIncome) 1.dp else 0.dp,
                        color = if (!isIncome) colors.adaptiveRose.copy(alpha = 0.40f) else Color.Transparent,
                        shape = CircleShape
                    )
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.navExpenses,
                    color = if (!isIncome) colors.adaptiveRose else palette.textMuted.copy(alpha = 0.65f),
                    fontFamily = font,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (isIncome) palette.cardBackground else Color.Transparent)
                    .border(
                        width = if (isIncome) 1.dp else 0.dp,
                        color = if (isIncome) colors.adaptiveEmerald.copy(alpha = 0.42f) else Color.Transparent,
                        shape = CircleShape
                    )
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.navIncome,
                    color = if (isIncome) colors.adaptiveEmerald else palette.textMuted.copy(alpha = 0.65f),
                    fontFamily = font,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Amount Field (read-only)
        TransactionDetailReadOnlyField(
            label = strings.amount,
            value = formattedAmount,
            valueColor = activeAccent,
            isBold = true,
            fontSize = 18.sp,
            palette = palette,
            font = font,
            tabularNums = true
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Title / Description Field (read-only)
        TransactionDetailReadOnlyField(
            label = if (isIncome) strings.incomeSource else strings.expenseDescription,
            value = transaction.title.ifBlank { "—" },
            valueColor = palette.textPrimary,
            isBold = true,
            fontSize = 15.sp,
            palette = palette,
            font = font
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Category Row (mirrors Edit Transaction badge)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.pillNeutralBg)
                .border(1.dp, palette.dividerColor, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.category,
                color = palette.textMuted,
                fontFamily = font,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(categoryItem.color.copy(alpha = 0.14f).solidOver(palette.sheetBackground))
                    .border(
                        1.dp,
                        categoryItem.color.copy(alpha = 0.36f).solidOver(palette.sheetBackground),
                        CircleShape
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = categoryItem.icon,
                    contentDescription = null,
                    tint = categoryItem.color,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.categoryName(transaction.category),
                    color = categoryItem.color,
                    fontFamily = font,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Date & Time Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.pillNeutralBg)
                .border(1.dp, palette.dividerColor, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = null,
                    tint = palette.textMuted,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (isArabic) "التاريخ والوقت" else "Date & Time",
                    color = palette.textMuted,
                    fontFamily = font,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = isolateLtr(formattedDate),
                color = palette.textPrimary,
                fontFamily = font,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }

        if (transaction.isPaidFromSavings || transaction.isSalaryCredit) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (transaction.isPaidFromSavings) {
                    Text(
                        text = if (isArabic) "من الادخار" else "From Savings",
                        color = palette.buttonStart,
                        fontFamily = font,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.buttonStart.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (transaction.isSalaryCredit) {
                    Text(
                        text = if (isArabic) "راتب" else "Salary",
                        color = colors.adaptiveEmerald,
                        fontFamily = font,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.adaptiveEmerald.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Note Field (read-only)
        TransactionDetailReadOnlyField(
            label = strings.note,
            value = transaction.note.ifBlank { if (isArabic) "لا توجد ملاحظة" else "No note" },
            valueColor = if (transaction.note.isNotBlank()) palette.textPrimary else palette.textMuted,
            isBold = false,
            fontSize = 14.sp,
            palette = palette,
            font = font
        )

        Spacer(modifier = Modifier.height(20.dp))

        AuraVioletActionButton(
            text = if (isArabic) "إغلاق" else "Close",
            icon = Icons.Default.Close,
            enabled = true,
            accentOverride = activeAccent.takeIf { isIncome },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tx_details_close_btn"),
            onClick = onDismiss
        )
    }
}

@Composable
private fun TransactionDetailReadOnlyField(
    label: String,
    value: String,
    valueColor: Color,
    isBold: Boolean,
    fontSize: androidx.compose.ui.unit.TextUnit,
    palette: AuraVisualPalette,
    font: androidx.compose.ui.text.font.FontFamily,
    tabularNums: Boolean = false
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.pillNeutralBg)
            .border(1.dp, palette.dividerColor, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            text = label,
            color = palette.textMuted,
            fontFamily = font,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            color = valueColor,
            fontFamily = font,
            fontSize = fontSize,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
            style = if (tabularNums) TextStyle(fontFeatureSettings = "tnum") else TextStyle.Default
        )
    }
}
