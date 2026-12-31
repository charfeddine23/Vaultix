package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DebtEntity
import com.example.data.DebtType
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.formatDate
import com.example.ui.i18n.formatDzd
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.DebtColors
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.solidOver

@Composable
internal fun AddToExistingDebtSection(
    selectedType: DebtType,
    matchingExistingDebts: List<DebtEntity>,
    selectedExistingDebt: DebtEntity,
    onSelectDebtId: (Long) -> Unit,
    amountText: String,
    onAmountTextChange: (String) -> Unit,
    noteText: String,
    onNoteTextChange: (String) -> Unit,
    onConfirm: (targetDebt: DebtEntity, addedAmount: Double, note: String) -> Unit
) {
    val strings = AppStrings.current
    val isArabic = strings is ArabicStrings
    val colors = LiquidGlassTheme.colors
    val isDark = colors.isDark
    val accentColor = if (selectedType == DebtType.OWED_BY_ME) {
        DebtColors.payable(isDark)
    } else {
        DebtColors.receivable(isDark)
    }

    Text(
        text = if (isArabic) "اختر الدين القديم" else "Select existing debt",
        color = colors.textSecondary,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium
    )
    Spacer(modifier = Modifier.height(8.dp))

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        matchingExistingDebts.forEach { candidate ->
            val isSelected = candidate.id == selectedExistingDebt.id
            val candidateRem = candidate.remainingAmount.coerceAtLeast(0.0)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (isSelected) accentColor.copy(alpha = 0.14f).solidOver(colors.dialogBackground)
                        else colors.glassCard
                    )
                    .border(
                        width = if (isSelected) 1.3.dp else 1.dp,
                        color = if (isSelected) accentColor else colors.glassBorderSubtle,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable { onSelectDebtId(candidate.id) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = candidate.personName,
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (candidate.isPaid) {
                            if (isArabic) "مسدد بالكامل • الإجمالي: ${isolateLtr(formatDzd(candidate.amount, strings.currencyCode))}"
                            else "Settled • Total: ${formatDzd(candidate.amount, strings.currencyCode)}"
                        } else {
                            if (isArabic) "المتبقي: ${isolateLtr(formatDzd(candidateRem, strings.currencyCode))}"
                            else "Remaining: ${formatDzd(candidateRem, strings.currencyCode)}"
                        },
                        color = if (candidate.isPaid) DebtColors.settled(isDark) else accentColor,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    AuraPillTextField(
        value = amountText,
        onValueChange = { onAmountTextChange(it.filter { ch -> ch.isDigit() || ch == '.' }) },
        label = if (isArabic) "مبلغ الدين المضاف (${strings.currencyCode})"
        else "Added Amount (${strings.currencyCode})",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        textStyle = TextStyle(textDirection = TextDirection.Ltr),
        singleLine = true
    )

    Spacer(modifier = Modifier.height(8.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(500L, 1000L, 2000L, 5000L).forEach { step ->
            GlassPill(
                text = "+$step",
                isSelected = false,
                onClick = {
                    val nextVal = (amountText.toDoubleOrNull() ?: 0.0) + step
                    onAmountTextChange(
                        if (nextVal % 1.0 == 0.0) nextVal.toLong().toString() else nextVal.toString()
                    )
                }
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    AuraPillTextField(
        value = noteText,
        onValueChange = onNoteTextChange,
        label = if (isArabic) "ملاحظة الإضافة (اختياري)"
        else "Addition note (optional)",
        singleLine = false,
        maxLines = 2
    )

    val addedAmt = amountText.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 } ?: 0.0
    if (addedAmt > 0.0) {
        val projRem = selectedExistingDebt.remainingAmount.coerceAtLeast(0.0) + addedAmt
        val projTot = selectedExistingDebt.amount + addedAmt
        Spacer(modifier = Modifier.height(14.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(accentColor.copy(alpha = 0.12f).solidOver(colors.dialogBackground))
                .border(0.8.dp, accentColor.copy(alpha = 0.35f).solidOver(colors.dialogBackground), RoundedCornerShape(14.dp))
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isArabic) "النتيجة بعد الإضافة:" else "Projected outcome:",
                        color = accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isArabic) {
                            "المتبقي الجديد: ${isolateLtr(formatDzd(projRem, strings.currencyCode))}"
                        } else {
                            "New Remaining: ${formatDzd(projRem, strings.currencyCode)}"
                        },
                        color = colors.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (isArabic) {
                            "الإجمالي الجديد: ${isolateLtr(formatDzd(projTot, strings.currencyCode))}"
                        } else {
                            "New Total: ${formatDzd(projTot, strings.currencyCode)}"
                        },
                        color = colors.textSecondary,
                        fontSize = 11.sp
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(22.dp))

    AuraVioletActionButton(
        text = if (addedAmt > 0.0) {
            if (isArabic) "إضافة ${isolateLtr(formatDzd(addedAmt, strings.currencyCode))}"
            else "Add ${formatDzd(addedAmt, strings.currencyCode)}"
        } else strings.save,
        icon = Icons.Default.Add,
        enabled = addedAmt > 0.0,
        accentOverride = accentColor,
        modifier = Modifier.fillMaxWidth(),
        onClick = {
            onConfirm(selectedExistingDebt, addedAmt, noteText.trim())
        }
    )
}

@Composable
internal fun AddDebtPaymentPlanSection(
    isRecurringInstallment: Boolean,
    onSetRecurring: (Boolean) -> Unit,
    dueDateMillis: Long,
    onDueDateChange: (Long) -> Unit,
    onOpenCalendarPicker: () -> Unit,
    installmentAmountText: String,
    onInstallmentAmountChange: (String) -> Unit,
    installmentDay: Int,
    onInstallmentDayChange: (Int) -> Unit,
    onOpenInstallmentDayPicker: () -> Unit
) {
    val strings = AppStrings.current
    val isArabic = strings is ArabicStrings
    val colors = LiquidGlassTheme.colors
    val isDark = colors.isDark

    Text(
        text = strings.debtPaymentMode,
        color = colors.textSecondary,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium
    )
    Spacer(modifier = Modifier.height(6.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.glassCard)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    if (!isRecurringInstallment) colors.primaryNeon.copy(alpha = 0.25f).solidOver(colors.glassCard)
                    else Color.Transparent
                )
                .clickable { onSetRecurring(false) }
                .padding(vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = strings.debtPayInFull,
                color = if (!isRecurringInstallment) colors.primaryNeon else colors.textMuted,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    if (isRecurringInstallment) DebtColors.autoPayContainer(isDark).solidOver(colors.glassCard)
                    else Color.Transparent
                )
                .border(
                    1.dp,
                    if (isRecurringInstallment) DebtColors.autoPayBorder(isDark).solidOver(colors.glassCard)
                    else Color.Transparent,
                    RoundedCornerShape(11.dp)
                )
                .clickable { onSetRecurring(true) }
                .padding(vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = strings.debtMonthlyInstallments,
                color = if (isRecurringInstallment) DebtColors.autoPay(isDark) else colors.textMuted,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    if (!isRecurringInstallment) {
        Text(
            text = strings.debtDueDate,
            color = colors.textSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.glassCard)
                .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(16.dp))
                .clickable { onOpenCalendarPicker() }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = strings.pickFromCalendar,
                    tint = colors.primaryNeon,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = isolateLtr(formatDate(dueDateMillis, isArabic)),
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.primaryNeon.copy(alpha = 0.2f).solidOver(colors.glassCard))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = strings.pickFromCalendar,
                    color = colors.primaryNeon,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(7, 14, 30, 60).forEach { days ->
                val targetMillis = System.currentTimeMillis() + days * 86400000L
                val isSelected = Math.abs(dueDateMillis - targetMillis) < 86400000L
                GlassPill(
                    text = if (isArabic) "+$days يوم" else "+$days d",
                    isSelected = isSelected,
                    onClick = { onDueDateChange(targetMillis) }
                )
            }
        }
    } else {
        AuraPillTextField(
            value = installmentAmountText,
            onValueChange = { onInstallmentAmountChange(it.filter { ch -> ch.isDigit() || ch == '.' }) },
            label = strings.monthlyInstallmentAmount,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = TextStyle(textDirection = TextDirection.Ltr),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.glassCard)
                .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(16.dp))
                .clickable { onOpenInstallmentDayPicker() }
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = strings.pickFromCalendar,
                    tint = DebtColors.autoPay(isDark),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = strings.installmentDayOfMonth,
                    color = colors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(DebtColors.autoPayContainer(isDark).solidOver(colors.glassCard))
                    .border(1.dp, DebtColors.autoPayBorder(isDark).solidOver(colors.glassCard), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (isArabic) "يوم $installmentDay" else "Day $installmentDay",
                    color = DebtColors.autoPay(isDark),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(1, 5, 10, 15, 20, 25, 28).forEach { day ->
                GlassPill(
                    text = if (isArabic) "يوم $day" else "Day $day",
                    isSelected = installmentDay == day,
                    onClick = { onInstallmentDayChange(day) }
                )
            }
        }
    }
}
