package com.example.ui.components

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.data.DebtEntity
import com.example.data.DebtType
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.formatDate
import com.example.ui.i18n.formatDzd
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.DebtColors
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalScreenshotProtection
import com.example.ui.theme.solidOver
import java.util.Calendar

@Composable
fun AddDebtDialog(
    initialType: DebtType = DebtType.OWED_BY_ME,
    existingDebt: DebtEntity? = null,
    existingDebts: List<DebtEntity> = emptyList(),
    onAddToExistingDebt: ((targetDebt: DebtEntity, addedAmount: Double, extraNote: String, updatedDueDateMillis: Long?) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (
        type: DebtType,
        personName: String,
        amount: Double,
        note: String,
        dueDateMillis: Long,
        autoPay: Boolean,
        isRecurring: Boolean,
        monthlyInstallment: Double,
        installmentDay: Int,
        paidAmount: Double
    ) -> Unit
) {
    val strings = AppStrings.current
    val isArabic = strings is ArabicStrings
    val context = LocalContext.current

    var selectedType by remember { mutableStateOf(existingDebt?.type ?: initialType) }
    var personNameText by remember { mutableStateOf(existingDebt?.personName ?: "") }
    var addOnExistingMode by remember { mutableStateOf(false) }
    val matchingExistingDebts = remember(existingDebts, selectedType) {
        existingDebts
            .filter { it.type == selectedType }
            .sortedWith(compareBy<DebtEntity> { it.isPaid }.thenByDescending { it.createdDateMillis })
    }
    var selectedExistingDebtId by remember(matchingExistingDebts) {
        mutableLongStateOf(matchingExistingDebts.firstOrNull()?.id ?: -1L)
    }
    val selectedExistingDebt = remember(matchingExistingDebts, selectedExistingDebtId) {
        matchingExistingDebts.firstOrNull { it.id == selectedExistingDebtId }
            ?: matchingExistingDebts.firstOrNull()
    }

    var amountText by remember {
        val initialAmt = existingDebt?.amount?.let { a ->
            if (a % 1.0 == 0.0) a.toLong().toString() else a.toString()
        } ?: ""
        mutableStateOf(initialAmt)
    }

    // New: Paid Amount input state
    var paidAmountText by remember {
        val initialPaid = existingDebt?.let { d ->
            val paid = (d.amount - d.remainingAmount).coerceAtLeast(0.0)
            if (paid > 0) {
                if (paid % 1.0 == 0.0) paid.toLong().toString() else paid.toString()
            } else ""
        } ?: ""
        mutableStateOf(initialPaid)
    }

    var noteText by remember { mutableStateOf(existingDebt?.note ?: "") }
    var dueDateMillis by remember { mutableLongStateOf(existingDebt?.dueDateMillis ?: (System.currentTimeMillis() + 30 * 86400000L)) }
    var autoPayOnDueDate by remember { mutableStateOf(existingDebt?.autoPayOnDueDate ?: true) }

    // Recurring Monthly Installments
    var isRecurringInstallment by remember { mutableStateOf(existingDebt?.isRecurringMonthlyInstallment ?: false) }
    var installmentAmountText by remember {
        val initialInst = existingDebt?.let { d ->
            if (d.monthlyInstallmentAmount > 0) {
                if (d.monthlyInstallmentAmount % 1.0 == 0.0) d.monthlyInstallmentAmount.toLong().toString()
                else d.monthlyInstallmentAmount.toString()
            } else ""
        } ?: ""
        mutableStateOf(initialInst)
    }
    var installmentDay by remember { mutableIntStateOf(existingDebt?.installmentDayOfMonth ?: 15) }

    val isScreenshotProtected = LocalScreenshotProtection.current
    val contactPicker = rememberContactPickerFlow(secureScreenshots = isScreenshotProtected) { resolvedName, _, _ ->
        if (resolvedName.isNotBlank()) {
            personNameText = resolvedName
        }
    }

    fun openInstallmentDayPicker() {
        val now = Calendar.getInstance()
        val datePicker = DatePickerDialog(
            context,
            { _, _, _, dayOfMonth ->
                installmentDay = dayOfMonth
            },
            now.get(Calendar.YEAR),
            now.get(Calendar.MONTH),
            installmentDay.coerceIn(1, 28)
        )
        datePicker.applyScreenshotProtection(isScreenshotProtected)
        datePicker.show()
    }

    fun openCalendarPicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = dueDateMillis }
        val datePicker = DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val chosen = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                    set(Calendar.HOUR_OF_DAY, 12)
                    set(Calendar.MINUTE, 0)
                }
                dueDateMillis = chosen.timeInMillis
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )
        datePicker.datePicker.minDate = System.currentTimeMillis()
        datePicker.applyScreenshotProtection(isScreenshotProtected)
        datePicker.show()
    }

    val colors = LiquidGlassTheme.colors
    val isDark = colors.isDark
    AuraBottomSheetDialog(
        onDismiss = onDismiss,
        title = if (existingDebt != null) strings.editDebt else strings.addDebt
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.height(4.dp))

                // Debt Type Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.glassCard)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selectedType == DebtType.OWED_BY_ME) DebtColors.payableContainer(isDark).solidOver(colors.glassCard)
                                else Color.Transparent
                            )
                            .border(
                                1.dp,
                                if (selectedType == DebtType.OWED_BY_ME) DebtColors.payableBorder(isDark).solidOver(colors.glassCard)
                                else Color.Transparent,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedType = DebtType.OWED_BY_ME }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.debtsOwedByMe,
                            color = if (selectedType == DebtType.OWED_BY_ME) DebtColors.payable(isDark) else colors.textMuted,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selectedType == DebtType.OWED_TO_ME) DebtColors.receivableContainer(isDark).solidOver(colors.glassCard)
                                else Color.Transparent
                            )
                            .border(
                                1.dp,
                                if (selectedType == DebtType.OWED_TO_ME) DebtColors.receivableBorder(isDark).solidOver(colors.glassCard)
                                else Color.Transparent,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedType = DebtType.OWED_TO_ME }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.debtsOwedToMe,
                            color = if (selectedType == DebtType.OWED_TO_ME) DebtColors.receivable(isDark) else colors.textMuted,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (existingDebt == null && onAddToExistingDebt != null && matchingExistingDebts.isNotEmpty()) {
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
                                    if (!addOnExistingMode) colors.primaryNeon.copy(alpha = 0.22f).solidOver(colors.glassCard)
                                    else Color.Transparent
                                )
                                .clickable { addOnExistingMode = false }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isArabic) "دين جديد" else "New Debt",
                                color = if (!addOnExistingMode) colors.primaryNeon else colors.textMuted,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (addOnExistingMode) colors.primaryNeon.copy(alpha = 0.22f).solidOver(colors.glassCard)
                                    else Color.Transparent
                                )
                                .clickable {
                                    addOnExistingMode = true
                                    if (selectedExistingDebt == null) {
                                        selectedExistingDebtId = matchingExistingDebts.firstOrNull()?.id ?: -1L
                                    }
                                }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isArabic) "على دين قديم (${matchingExistingDebts.size})"
                                else "Add to Existing (${matchingExistingDebts.size})",
                                color = if (addOnExistingMode) colors.primaryNeon else colors.textMuted,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                } else {
                    Spacer(modifier = Modifier.height(4.dp))
                }

                if (existingDebt == null && onAddToExistingDebt != null && addOnExistingMode && selectedExistingDebt != null) {
                    AddToExistingDebtSection(
                        selectedType = selectedType,
                        matchingExistingDebts = matchingExistingDebts,
                        selectedExistingDebt = selectedExistingDebt,
                        onSelectDebtId = { selectedExistingDebtId = it },
                        amountText = amountText,
                        onAmountTextChange = { amountText = it },
                        noteText = noteText,
                        onNoteTextChange = { noteText = it },
                        onConfirm = { targetDebt, addedAmt, note ->
                            onAddToExistingDebt(targetDebt, addedAmt, note, null)
                            onDismiss()
                        }
                    )
                } else {
                // Title / Person with Contacts Picker Icon
                AuraPillTextField(
                    value = personNameText,
                    onValueChange = { personNameText = it },
                    label = strings.titleOrPerson,
                    trailingContent = {
                        IconButton(
                            onClick = { contactPicker.openPicker() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("debt_pick_contact_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContactPhone,
                                contentDescription = strings.pickFromContacts,
                                tint = colors.primaryNeon
                            )
                        }
                    },
                    singleLine = true
                )

                if (contactPicker.permissionDeniedHint && !contactPicker.hasPermission) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(DebtColors.payableContainer(isDark).solidOver(colors.dialogBackground))
                            .border(1.dp, DebtColors.payableBorder(isDark).solidOver(colors.dialogBackground), RoundedCornerShape(12.dp))
                            .clickable { openAppContactsPermissionSettings(context) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isArabic) {
                                "إذن جهات الاتصال مرفوض — اضغط لفتح الإعدادات وتفعيله"
                            } else {
                                "Contacts permission denied — tap to enable in Settings"
                            },
                            color = DebtColors.payable(isDark),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isArabic) "الإعدادات" else "Settings",
                            color = colors.primaryNeon,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Total Debt Amount (DZD) - No duplicated currency in label!
                AuraPillTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = strings.amount,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = TextStyle(textDirection = TextDirection.Ltr),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Paid Amount Field ("المبلغ المدفوع")
                AuraPillTextField(
                    value = paidAmountText,
                    onValueChange = { paidAmountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = strings.paidAmount,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = TextStyle(textDirection = TextDirection.Ltr),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(5.dp))
                run {
                    val total = amountText.toDoubleOrNull() ?: 0.0
                    val paid = paidAmountText.toDoubleOrNull() ?: 0.0
                    val rem = (total - paid).coerceAtLeast(0.0)
                    val pct = if (total > 0) ((paid / total) * 100).toInt().coerceIn(0, 100) else 0
                    val pctStr = if (isArabic) "$pct٪" else "$pct%"
                    if (paid > 0) {
                        Text(
                            text = "${strings.remainingBalance}: ${isolateLtr(formatDzd(rem, strings.currencyCode))} ($pctStr ${strings.paidOutOf} ${isolateLtr(formatDzd(total, strings.currencyCode))})",
                            color = if (rem <= 0.001) DebtColors.settled(isDark)
                            else if (selectedType == DebtType.OWED_BY_ME) DebtColors.payable(isDark)
                            else DebtColors.receivable(isDark),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    } else {
                        Text(
                            text = strings.initialPaidAmountHelp,
                            color = colors.textMuted,
                            fontSize = 10.5.sp,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                AddDebtPaymentPlanSection(
                    isRecurringInstallment = isRecurringInstallment,
                    onSetRecurring = { isRecurringInstallment = it },
                    dueDateMillis = dueDateMillis,
                    onDueDateChange = { dueDateMillis = it },
                    onOpenCalendarPicker = ::openCalendarPicker,
                    installmentAmountText = installmentAmountText,
                    onInstallmentAmountChange = { installmentAmountText = it },
                    installmentDay = installmentDay,
                    onInstallmentDayChange = { installmentDay = it },
                    onOpenInstallmentDayPicker = ::openInstallmentDayPicker
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Auto Pay Switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.glassCard)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.debtAutoPay,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = if (isArabic) {
                                if (isRecurringInstallment) "تنفيذ القسط تلقائياً في يوم $installmentDay من كل شهر"
                                else "خصم المبلغ تلقائياً بتاريخ الاستحقاق (${isolateLtr(formatDate(dueDateMillis, true))})"
                            } else {
                                if (isRecurringInstallment) "Automatically execute installment on Day $installmentDay"
                                else "Automatically deduct on due date (${formatDate(dueDateMillis, false)})"
                            },
                            color = colors.textSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = autoPayOnDueDate,
                        onCheckedChange = { autoPayOnDueDate = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = if (selectedType == DebtType.OWED_BY_ME) DebtColors.payable(isDark) else DebtColors.receivable(isDark),
                            uncheckedThumbColor = colors.textMuted,
                            uncheckedTrackColor = colors.glassCard
                        )
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Note
                AuraPillTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = strings.note,
                    singleLine = false,
                    maxLines = 2
                )

                Spacer(modifier = Modifier.height(22.dp))

                val totalAmount = amountText.toDoubleOrNull() ?: 0.0
                val paidAmount = paidAmountText.toDoubleOrNull() ?: 0.0
                val installmentAmount = installmentAmountText.toDoubleOrNull() ?: (totalAmount / 3.0)
                val isValid = totalAmount > 0.0 && personNameText.isNotBlank() &&
                        (!isRecurringInstallment || installmentAmount > 0.0) &&
                        (paidAmount <= totalAmount)

                AuraVioletActionButton(
                    text = strings.save,
                    enabled = isValid,
                    accentOverride = if (selectedType == DebtType.OWED_BY_ME) DebtColors.payable(isDark) else DebtColors.receivable(isDark),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onSave(
                            selectedType,
                            personNameText.trim(),
                            totalAmount,
                            noteText.trim(),
                            dueDateMillis,
                            autoPayOnDueDate,
                            isRecurringInstallment,
                            if (isRecurringInstallment) installmentAmount else 0.0,
                            installmentDay,
                            paidAmount
                        )
                        onDismiss()
                    }
                )
            }
        }
    }
}
