package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.example.data.DebtEntity
import com.example.data.DebtType
import com.example.data.SavingsHistoryCodec
import com.example.data.SavingsMovementEntry
import com.example.data.SavingsMovementType
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.i18n.formatDzdAmount
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.notification.DebtReminderScheduler


fun VaultixViewModel.addTransaction(type: TransactionType, amount: Double, category: String, title: String, note: String, dateMillis: Long) {
    if (!amount.isFinite() || amount <= 0.0) return
    viewModelScope.launch {
        withContext(Dispatchers.IO) {
            activeDao().insertTransaction(
                TransactionEntity(
                    type = type,
                    amount = amount,
                    category = category,
                    title = title,
                    note = note,
                    dateMillis = dateMillis
                )
            )
        }
        triggerRealtimeCloudSync()
    }
}

fun VaultixViewModel.updateTransaction(transaction: TransactionEntity) {
    if (!transaction.amount.isFinite() || transaction.amount <= 0.0) return
    viewModelScope.launch {
        withContext(Dispatchers.IO) {
            activeDao().updateTransaction(transaction)
        }
        triggerRealtimeCloudSync()
        val isAr = settings.value.language == "ar"
        _toastEvent.emit(
            if (isAr) "تم تحديث المعاملة بنجاح ✓" else "Transaction updated ✓"
        )
    }
}

fun VaultixViewModel.restoreTransaction(transaction: TransactionEntity) {
    if (!transaction.amount.isFinite() || transaction.amount <= 0.0) return
    viewModelScope.launch {
        withContext(Dispatchers.IO) {
            activeDao().insertTransaction(transaction)
        }
        if (
            transaction.type == TransactionType.EXPENSE &&
            transaction.isPaidFromSavings
        ) {
            prefsManager.updateSettings(commitSync = true) { current ->
                val deducted = (current.savingsWalletBalance - transaction.amount).coerceAtLeast(0.0)
                current.copy(savingsWalletBalance = deducted)
            }
        }
        triggerRealtimeCloudSync()
    }
}

fun VaultixViewModel.deleteTransaction(transaction: TransactionEntity) {
    viewModelScope.launch {
        withContext(Dispatchers.IO) {
            activeDao().deleteTransaction(transaction)
        }
        if (
            transaction.type == TransactionType.EXPENSE &&
            transaction.isPaidFromSavings &&
            transaction.amount.isFinite() &&
            transaction.amount > 0.0
        ) {
            val isAr = settings.value.language == "ar"
            val refundTitle = if (isAr) {
                "استرجاع مصروف ملغى: ${transaction.title}".take(80)
            } else {
                "Refunded Deleted Expense: ${transaction.title}".take(80)
            }
            val entry = SavingsMovementEntry(
                type = SavingsMovementType.DEPOSIT,
                amount = transaction.amount,
                title = refundTitle,
                note = transaction.note
            )
            prefsManager.updateSettings(commitSync = true) { current ->
                val updated = computeSavingsBalanceAfterTransactionDelete(transaction, current.savingsWalletBalance)
                current.copy(
                    savingsWalletBalance = updated,
                    savingsHistoryJson = SavingsHistoryCodec.prepend(current.savingsHistoryJson, entry)
                )
            }
            _toastEvent.emit(
                if (isAr) "تم حذف المصروف وإرجاع ${formatDzdAmount(transaction.amount)} دج إلى محفظة الادخار ✓"
                else "Deleted expense and refunded ${formatDzdAmount(transaction.amount)} DZD to Savings Wallet ✓"
            )
        }
        triggerRealtimeCloudSync()
    }
}

// Debt Actions
fun VaultixViewModel.addDebt(
    type: DebtType,
    personName: String,
    amount: Double,
    note: String,
    dueDateMillis: Long,
    autoPay: Boolean,
    isRecurring: Boolean = false,
    monthlyInstallment: Double = 0.0,
    installmentDay: Int = 1,
    initialPaidAmount: Double = 0.0
) {
    if (!amount.isFinite() || amount <= 0.0) return
    viewModelScope.launch {
        val safePaidInput = if (initialPaidAmount.isFinite()) initialPaidAmount else 0.0
        val validPaid = safePaidInput.coerceIn(0.0, amount)
        val remaining = (amount - validPaid).coerceAtLeast(0.0)
        val isSettled = remaining <= 0.001
        val now = System.currentTimeMillis()

        val newEntity = DebtEntity(
            type = type,
            personName = personName,
            amount = amount,
            remainingAmount = remaining,
            note = note,
            dueDateMillis = dueDateMillis,
            autoPayOnDueDate = autoPay,
            isRecurringMonthlyInstallment = isRecurring,
            monthlyInstallmentAmount = monthlyInstallment,
            installmentDayOfMonth = installmentDay,
            isPaid = isSettled,
            paidDateMillis = if (isSettled) now else null
        )
        withContext(Dispatchers.IO) {
            activeDao().insertDebt(newEntity)
        }
        syncDebtRemindersForActiveRealm()
        triggerRealtimeCloudSync()
        val isAr = settings.value.language == "ar"
        _toastEvent.emit(
            if (isAr) "تم تسجيل الدين بنجاح" else "Debt recorded successfully"
        )
    }
}

fun VaultixViewModel.markDebtAsPaid(debt: DebtEntity) {
    viewModelScope.launch {
        val isAr = settings.value.language == "ar"
        val now = System.currentTimeMillis()
        val payAmount = if (debt.remainingAmount > 0) debt.remainingAmount else debt.amount
        withContext(Dispatchers.IO) {
            activeDao().updateDebt(
                debt.copy(
                    remainingAmount = 0.0,
                    isPaid = true,
                    paidDateMillis = now
                )
            )
            // Record wallet impact
            if (debt.type == DebtType.OWED_BY_ME) {
                activeDao().insertTransaction(
                    TransactionEntity(
                        type = TransactionType.EXPENSE,
                        amount = payAmount,
                        category = "debt_payment",
                        title = if (isAr) "دين مسدّد: ${debt.personName}" else "Paid Debt: ${debt.personName}",
                        note = if (isAr) "تسوية يدوية: ${debt.note}" else "Manual settlement: ${debt.note}",
                        dateMillis = now
                    )
                )
            } else {
                activeDao().insertTransaction(
                    TransactionEntity(
                        type = TransactionType.INCOME,
                        amount = payAmount,
                        category = "debt_collection",
                        title = if (isAr) "دين محصّل: ${debt.personName}" else "Collected Debt: ${debt.personName}",
                        note = if (isAr) "تسوية يدوية: ${debt.note}" else "Manual settlement: ${debt.note}",
                        dateMillis = now
                    )
                )
            }
        }
        DebtReminderScheduler.cancelDebtReminder(getApplication<Application>(), debt.id)
        syncDebtRemindersForActiveRealm()
        triggerRealtimeCloudSync()
        _toastEvent.emit(
            if (isAr) "تم تحديد الدين كمدفوع وتحديث المحفظة"
            else "Debt marked as paid and wallet updated"
        )
    }
}

fun VaultixViewModel.updateDebt(debt: DebtEntity) {
    viewModelScope.launch {
        val isAr = settings.value.language == "ar"
        withContext(Dispatchers.IO) {
            activeDao().updateDebt(debt)
        }
        syncDebtRemindersForActiveRealm()
        triggerRealtimeCloudSync()
        _toastEvent.emit(
            if (isAr) "تم تحديث الدين بنجاح" else "Debt updated successfully"
        )
    }
}

fun VaultixViewModel.addAmountToExistingDebt(
    debt: DebtEntity,
    addedAmount: Double,
    extraNote: String = "",
    updatedDueDateMillis: Long? = null
) {
    if (!addedAmount.isFinite() || addedAmount <= 0.0) return
    viewModelScope.launch {
        val isAr = settings.value.language == "ar"
        val newTotal = debt.amount + addedAmount
        val newRemaining = debt.remainingAmount.coerceAtLeast(0.0) + addedAmount
        val cleanExtra = extraNote.trim()
        val mergedNote = when {
            cleanExtra.isBlank() -> debt.note
            debt.note.isBlank() -> cleanExtra
            else -> "${debt.note}\n+ ${addedAmount.toLong()}: $cleanExtra"
        }
        val nextDue = updatedDueDateMillis ?: debt.dueDateMillis
        val updatedDebt = debt.copy(
            amount = newTotal,
            remainingAmount = newRemaining,
            isPaid = false,
            paidDateMillis = null,
            dueDateMillis = nextDue,
            note = mergedNote
        )
        withContext(Dispatchers.IO) {
            activeDao().updateDebt(updatedDebt)
        }
        syncDebtRemindersForActiveRealm()
        triggerRealtimeCloudSync()
        _toastEvent.emit(
            if (isAr) {
                "تمت إضافة ${addedAmount.toLong()} د.ج إلى دين ${debt.personName} • المتبقي: ${newRemaining.toLong()} د.ج"
            } else {
                "Added ${addedAmount.toLong()} DZD to ${debt.personName} • Remaining: ${newRemaining.toLong()} DZD"
            }
        )
    }
}

fun VaultixViewModel.makePartialPayment(debt: DebtEntity, paymentAmount: Double, recordTransaction: Boolean = true) {
    viewModelScope.launch {
        if (!paymentAmount.isFinite() || paymentAmount <= 0.0) return@launch
        val isAr = settings.value.language == "ar"
        val now = System.currentTimeMillis()
        val actualPay = minOf(paymentAmount, debt.remainingAmount)
        val newRemaining = (debt.remainingAmount - actualPay).coerceAtLeast(0.0)
        val isFullySettled = newRemaining <= 0.001

        val updatedDebt = debt.copy(
            remainingAmount = newRemaining,
            isPaid = isFullySettled,
            paidDateMillis = if (isFullySettled) now else debt.paidDateMillis
        )
        withContext(Dispatchers.IO) {
            activeDao().updateDebt(updatedDebt)
            if (recordTransaction) {
                if (debt.type == DebtType.OWED_BY_ME) {
                    activeDao().insertTransaction(
                        TransactionEntity(
                            type = TransactionType.EXPENSE,
                            amount = actualPay,
                            category = "debt_payment",
                            title = if (isAr) "دفعة جزئية: ${debt.personName}" else "Partial Payment: ${debt.personName}",
                            note = if (isAr) {
                                if (isFullySettled) "تسوية نهائية (${debt.note})"
                                else "دفعة جزئية - المتبقي: ${newRemaining.toLong()} د.ج (${debt.note})"
                            } else {
                                if (isFullySettled) "Final settlement (${debt.note})"
                                else "Partial payment - Rem: ${newRemaining.toLong()} DZD (${debt.note})"
                            },
                            dateMillis = now
                        )
                    )
                } else {
                    activeDao().insertTransaction(
                        TransactionEntity(
                            type = TransactionType.INCOME,
                            amount = actualPay,
                            category = "debt_collection",
                            title = if (isAr) "تحصيل جزئي: ${debt.personName}" else "Partial Collection: ${debt.personName}",
                            note = if (isAr) {
                                if (isFullySettled) "تحصيل نهائي (${debt.note})"
                                else "تحصيل جزئي - المتبقي: ${newRemaining.toLong()} د.ج (${debt.note})"
                            } else {
                                if (isFullySettled) "Final collection (${debt.note})"
                                else "Partial collection - Rem: ${newRemaining.toLong()} DZD (${debt.note})"
                            },
                            dateMillis = now
                        )
                    )
                }
            }
        }
        syncDebtRemindersForActiveRealm()
        triggerRealtimeCloudSync()

        if (isFullySettled) {
            _toastEvent.emit(
                if (isAr) "تمت تسوية الدين مع ${debt.personName} بالكامل!"
                else "Debt with ${debt.personName} fully settled!"
            )
        } else {
            _toastEvent.emit(
                if (isAr) "تم تسجيل دفعة بقيمة ${actualPay.toLong()} د.ج • المتبقي: ${newRemaining.toLong()} د.ج"
                else "Payment of ${actualPay.toLong()} DZD recorded. Remaining: ${newRemaining.toLong()} DZD"
            )
        }
    }
}

fun VaultixViewModel.deleteDebt(debt: DebtEntity) {
    viewModelScope.launch {
        val isAr = settings.value.language == "ar"
        withContext(Dispatchers.IO) {
            activeDao().deleteDebt(debt)
        }
        DebtReminderScheduler.cancelDebtReminder(getApplication<Application>(), debt.id)
        syncDebtRemindersForActiveRealm()
        triggerRealtimeCloudSync()
        _toastEvent.emit(
            if (isAr) "تم حذف سجل الدين" else "Debt record removed"
        )
    }
}

fun VaultixViewModel.clearSettledDebts() {
    viewModelScope.launch {
        val isAr = settings.value.language == "ar"
        val count = withContext(Dispatchers.IO) {
            activeDao().clearSettledDebts()
        }
        syncDebtRemindersForActiveRealm()
        triggerRealtimeCloudSync()
        _toastEvent.emit(
            if (isAr) "تم حذف $count ديون مسددة" else "$count settled debts deleted"
        )
    }
}

// Salary Settings Actions
fun VaultixViewModel.updateSalarySettings(amount: Double, payday: Int, employer: String, autoCredit: Boolean) {
    if (!amount.isFinite() || amount < 0.0) return
    val cleanEmployer = employer.trim().take(120)
    prefsManager.updateSettings(commitSync = true) { current ->
        current.copy(
            salaryAmount = amount,
            salaryPayday = payday.coerceIn(1, 31),
            salaryEmployer = cleanEmployer,
            salaryAutoCredit = autoCredit
        )
    }
    triggerRealtimeCloudSync()
    viewModelScope.launch {
        checkAndApplySalaryScheduler(force = false)
    }
}

fun VaultixViewModel.depositSalaryNowManually(
    amount: Double? = null,
    payday: Int? = null,
    employer: String? = null,
    autoCredit: Boolean? = null
) {
    if (amount != null || payday != null || employer != null || autoCredit != null) {
        val safeAmount = amount?.takeIf { it.isFinite() && it > 0.0 }
        val cleanEmployer = employer?.trim()?.take(120)
        prefsManager.updateSettings(commitSync = true) { current ->
            current.copy(
                salaryAmount = safeAmount ?: current.salaryAmount,
                salaryPayday = (payday ?: current.salaryPayday).coerceIn(1, 31),
                salaryEmployer = cleanEmployer?.ifBlank { current.salaryEmployer } ?: current.salaryEmployer,
                salaryAutoCredit = autoCredit ?: current.salaryAutoCredit
            )
        }
        triggerRealtimeCloudSync()
    }
    viewModelScope.launch {
        checkAndApplySalaryScheduler(force = true)
    }
}

// Classic Card Info Update
fun VaultixViewModel.updateClassicCardDetails(
    holderName: String,
    cardNumber: String,
    expiryDate: String,
    cvc: String,
    bankStyle: String = settings.value.classicCardBankStyle
) {
    val cleanName = holderName.trim().ifBlank {
        settings.value.localUsername.trim().ifBlank { "CARDHOLDER" }
    }
    val cleanDigits = cardNumber.filter { it.isDigit() }.take(16)
    val cleanExpiryDigits = expiryDate.filter { it.isDigit() }.take(4)
    val formattedExpiry = if (cleanExpiryDigits.length == 4) {
        "${cleanExpiryDigits.substring(0, 2)}/${cleanExpiryDigits.substring(2, 4)}"
    } else {
        expiryDate.trim().ifBlank { "11/29" }
    }
    val cleanCvc = cvc.filter { it.isDigit() }.take(4)
    val cleanBankStyle = com.example.data.AlgerianBankCardCatalog.findById(bankStyle).id

    prefsManager.updateSettings(commitSync = true) {
        it.copy(
            classicCardBankStyle = cleanBankStyle,
            classicCardHolderName = cleanName,
            classicCardNumber = cleanDigits,
            classicCardExpiry = formattedExpiry,
            classicCardCvc = cleanCvc
        )
    }
    viewModelScope.launch {
        val isAr = settings.value.language == "ar"
        _toastEvent.emit(
            if (isAr) "تم تحديث معلومات البطاقة بنجاح 💳"
            else "Card details updated successfully 💳"
        )
    }
}

fun VaultixViewModel.updateVisaCardDetails(
    provider: String,
    holderName: String,
    cardNumber: String,
    expiryDate: String,
    cvc: String,
    balance: Double = settings.value.visaCardBalance
) {
    val cleanProvider = when (provider.uppercase()) {
        "REDOTPAY" -> "REDOTPAY"
        "BYBIT" -> "BYBIT"
        "BINANCE" -> "BINANCE"
        else -> "DEFAULT"
    }
    val cleanName = holderName.trim().ifBlank {
        settings.value.localUsername.trim().ifBlank { "CARDHOLDER" }
    }.uppercase()
    val cleanDigits = cardNumber.filter { it.isDigit() }.take(16)
    val cleanExpiryDigits = expiryDate.filter { it.isDigit() }.take(4)
    val formattedExpiry = if (cleanExpiryDigits.length == 4) {
        "${cleanExpiryDigits.substring(0, 2)}/${cleanExpiryDigits.substring(2, 4)}"
    } else {
        expiryDate.trim().ifBlank { "08/28" }
    }
    val cleanCvc = cvc.filter { it.isDigit() }.take(4)
    val cleanBalance = balance.takeIf { it.isFinite() && it >= 0.0 } ?: settings.value.visaCardBalance

    prefsManager.updateSettings(commitSync = true) {
        it.copy(
            visaCardProvider = cleanProvider,
            visaCardHolderName = cleanName,
            visaCardNumber = cleanDigits,
            visaCardExpiry = formattedExpiry,
            visaCardCvc = cleanCvc,
            visaCardBalance = cleanBalance
        )
    }
    viewModelScope.launch {
        val isAr = settings.value.language == "ar"
        val label = when (cleanProvider) {
            "REDOTPAY" -> if (isAr) "ريدوت باي" else "RedotPay"
            "BYBIT" -> if (isAr) "بايبت" else "Bybit"
            "BINANCE" -> if (isAr) "بينانس" else "Binance"
            else -> if (isAr) "فيزا" else "Visa"
        }
        _toastEvent.emit(
            if (isAr) "تم حفظ بطاقة $label بنجاح 💳"
            else "$label card saved successfully 💳"
        )
    }
}

fun VaultixViewModel.updateThirdCardDetails(
    provider: String,
    holderName: String,
    cardNumber: String,
    expiryDate: String,
    cvc: String,
    balance: Double = settings.value.thirdCardBalance
) {
    val cleanProvider = when (provider.uppercase()) {
        "REDOTPAY" -> "REDOTPAY"
        "BYBIT" -> "BYBIT"
        "BINANCE" -> "BINANCE"
        else -> "DEFAULT"
    }
    val cleanName = holderName.trim().ifBlank {
        settings.value.localUsername.trim().ifBlank { "CARDHOLDER" }
    }.uppercase()
    val cleanDigits = cardNumber.filter { it.isDigit() }.take(16)
    val cleanExpiryDigits = expiryDate.filter { it.isDigit() }.take(4)
    val formattedExpiry = if (cleanExpiryDigits.length == 4) {
        "${cleanExpiryDigits.substring(0, 2)}/${cleanExpiryDigits.substring(2, 4)}"
    } else {
        expiryDate.trim().ifBlank { "08/28" }
    }
    val cleanCvc = cvc.filter { it.isDigit() }.take(4)
    val cleanBalance = balance.takeIf { it.isFinite() && it >= 0.0 } ?: settings.value.thirdCardBalance

    prefsManager.updateSettings(commitSync = true) {
        it.copy(
            thirdCardEnabled = true,
            thirdCardProvider = cleanProvider,
            thirdCardHolderName = cleanName,
            thirdCardNumber = cleanDigits,
            thirdCardExpiry = formattedExpiry,
            thirdCardCvc = cleanCvc,
            thirdCardBalance = cleanBalance
        )
    }
    viewModelScope.launch {
        val isAr = settings.value.language == "ar"
        val label = when (cleanProvider) {
            "REDOTPAY" -> if (isAr) "ريدوت باي" else "RedotPay"
            "BYBIT" -> if (isAr) "بايبت" else "Bybit"
            "BINANCE" -> if (isAr) "بينانس" else "Binance"
            else -> if (isAr) "فيزا" else "Visa"
        }
        _toastEvent.emit(
            if (isAr) "تم حفظ البطاقة الثالثة ($label) بنجاح 💳"
            else "Third card ($label) saved successfully 💳"
        )
    }
}

fun VaultixViewModel.removeThirdCard() {
    prefsManager.updateSettings(commitSync = true) {
        it.copy(
            thirdCardEnabled = false,
            thirdCardNumber = "",
            thirdCardCvc = "",
            thirdCardBalance = 0.0
        )
    }
    viewModelScope.launch {
        val isAr = settings.value.language == "ar"
        _toastEvent.emit(
            if (isAr) "تمت إزالة البطاقة الثالثة 💳"
            else "Third card removed 💳"
        )
    }
}

fun VaultixViewModel.updateCardHubOrder(order: List<com.example.data.CardHubSlot>) {
    val encoded = com.example.data.CardHubOrder.encode(order)
    prefsManager.updateSettings(commitSync = true) {
        it.copy(cardHubOrderJson = encoded)
    }
}


