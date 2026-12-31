package com.example.viewmodel

import androidx.lifecycle.viewModelScope
import com.example.data.SavingsHistoryCodec
import com.example.data.SavingsMovementEntry
import com.example.data.SavingsMovementType
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.i18n.formatDzdAmount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Stealth Mode (Privacy / Shake to Hide)
fun VaultixViewModel.toggleStealthMode(): Boolean {
    val current = settings.value.stealthMode
    val next = !current
    val isAr = settings.value.language == "ar"
    prefsManager.updateSettings(commitSync = false) { it.copy(stealthMode = next) }
    viewModelScope.launch {
        if (next) {
            _toastEvent.emit(
                if (isAr) "وضع التخفي نشط • المبالغ المالية مخفية"
                else "Stealth Mode Active • Financial amounts masked"
            )
        } else {
            _toastEvent.emit(
                if (isAr) "تم إيقاف وضع التخفي • المبالغ ظاهرة"
                else "Stealth Mode Disabled • Amounts revealed"
            )
        }
    }
    return next
}

// Savings Wallet (محفظة الادخار) Actions
fun VaultixViewModel.transferToSavings(amount: Double, note: String = "") =
    depositToSavings(amount = amount, note = note, fromExternal = false)

fun VaultixViewModel.depositToSavings(amount: Double, note: String = "", fromExternal: Boolean = false) {
    if (!amount.isFinite() || amount <= 0.0) return
    val isAr = settings.value.language == "ar"
    if (!fromExternal) {
        val currentAvailable = financialSummary.value.totalBalance
        if (amount > currentAvailable && currentAvailable > 0) {
            viewModelScope.launch {
                _toastEvent.emit(
                    if (isAr) "تنبيه: المبلغ المراد تحويله أكبر من الرصيد المتاح (${formatDzdAmount(currentAvailable)} دج)"
                    else "Notice: Amount exceeds available balance (${formatDzdAmount(currentAvailable)} DZD)"
                )
            }
        }
    }
    val entry = SavingsMovementEntry(
        type = SavingsMovementType.DEPOSIT,
        amount = amount,
        title = if (fromExternal) {
            if (isAr) "إيداع خارجي إلى الادخار" else "External Deposit to Savings"
        } else {
            if (isAr) "إيداع إلى الادخار" else "Deposit to Savings"
        },
        note = note,
        fromExternal = fromExternal
    )
    prefsManager.updateSettings(commitSync = true) { current ->
        val updated = current.savingsWalletBalance + amount
        val updatedExternal = if (fromExternal) {
            current.savingsExternalBalance.coerceAtLeast(0.0) + amount
        } else {
            current.savingsExternalBalance.coerceAtLeast(0.0)
        }
        current.copy(
            savingsWalletBalance = updated,
            savingsExternalBalance = updatedExternal,
            savingsHistoryJson = SavingsHistoryCodec.prepend(current.savingsHistoryJson, entry)
        )
    }
    viewModelScope.launch {
        _toastEvent.emit(
            if (fromExternal) {
                if (isAr) "تمت إضافة ${formatDzdAmount(amount)} دج من خارج المحفظة إلى الادخار دون المساس برصيدك أو الدخل 💰"
                else "Savings Wallet: +${formatDzdAmount(amount)} DZD added from outside wallet (balance & Income unchanged) 💰"
            } else {
                if (isAr) "تم تحويل ${formatDzdAmount(amount)} دج إلى محفظة الادخار بنجاح 💰"
                else "Savings Wallet: ${formatDzdAmount(amount)} DZD transferred to savings 💰"
            }
        )
    }
}

fun VaultixViewModel.withdrawFromSavings(amount: Double, note: String = "") {
    if (!amount.isFinite() || amount <= 0.0) return
    val isAr = settings.value.language == "ar"
    val currentSavings = settings.value.savingsWalletBalance
    val actualWithdraw = amount.coerceAtMost(currentSavings)
    if (actualWithdraw <= 0.0) return
    val entry = SavingsMovementEntry(
        type = SavingsMovementType.WITHDRAW,
        amount = actualWithdraw,
        title = if (isAr) "سحب إلى الرصيد المتاح" else "Withdraw to Available",
        note = note
    )
    prefsManager.updateSettings(commitSync = true) { current ->
        val updated = (current.savingsWalletBalance - actualWithdraw).coerceAtLeast(0.0)
        current.copy(
            savingsWalletBalance = updated,
            savingsHistoryJson = SavingsHistoryCodec.prepend(current.savingsHistoryJson, entry)
        )
    }
    viewModelScope.launch {
        _toastEvent.emit(
            if (isAr) "تم استرجاع ${formatDzdAmount(actualWithdraw)} دج إلى الرصيد المتاح بنجاح 🔄"
            else "Savings Wallet: ${formatDzdAmount(actualWithdraw)} DZD withdrawn back to available balance 🔄"
        )
    }
}

fun VaultixViewModel.spendFromSavings(amount: Double, title: String, category: String, note: String) {
    if (!amount.isFinite() || amount <= 0.0) return
    val currentSavings = settings.value.savingsWalletBalance
    if (amount > currentSavings) {
        viewModelScope.launch {
            val isAr = settings.value.language == "ar"
            _toastEvent.emit(
                if (isAr) "رصيد محفظة الادخار غير كافٍ (${formatDzdAmount(currentSavings)} دج)"
                else "Insufficient savings wallet balance (${formatDzdAmount(currentSavings)} DZD)"
            )
        }
        return
    }

    val isAr = settings.value.language == "ar"
    val resolvedTitle = title.ifBlank { if (isAr) "مصروف من محفظة الادخار" else "Savings Expense" }
    val savingsTagNote = if (isAr) {
        if (note.isNotBlank()) "تم الصرف من محفظة الادخار • $note" else "تم الصرف مباشرة من محفظة الادخار"
    } else {
        if (note.isNotBlank()) "Paid from Savings Wallet • $note" else "Paid directly from Savings Wallet"
    }

    viewModelScope.launch {
        // 1. Record in Expenses page first so the savings ledger entry stores the linked transaction ID
        val insertedTxId = withContext(Dispatchers.IO) {
            activeDao().insertTransaction(
                TransactionEntity(
                    type = TransactionType.EXPENSE,
                    amount = amount,
                    category = category.ifBlank { "savings_expense" },
                    title = resolvedTitle,
                    note = savingsTagNote,
                    dateMillis = System.currentTimeMillis(),
                    isPaidFromSavings = true
                )
            )
        }.takeIf { it > 0L }

        val entry = SavingsMovementEntry(
            type = SavingsMovementType.SPEND,
            amount = amount,
            title = resolvedTitle,
            note = note,
            linkedTransactionId = insertedTxId
        )

        // 2. Deduct directly from savings balance & record in history
        prefsManager.updateSettings(commitSync = true) { current ->
            val updated = (current.savingsWalletBalance - amount).coerceAtLeast(0.0)
            current.copy(
                savingsWalletBalance = updated,
                savingsHistoryJson = SavingsHistoryCodec.prepend(current.savingsHistoryJson, entry)
            )
        }
        triggerRealtimeCloudSync()

        _toastEvent.emit(
            if (isAr) "تم تسجيل المصروف بنجاح (${formatDzdAmount(amount)} دج) وخصمه من محفظة الادخار 💳"
            else "Expense of ${formatDzdAmount(amount)} DZD recorded and deducted from Savings Wallet 💳"
        )
    }
}

fun VaultixViewModel.setSavingsGoal(goalAmount: Double) {
    val safe = goalAmount.coerceAtLeast(0.0)
    prefsManager.updateSettings(commitSync = true) { it.copy(savingsGoalAmount = safe) }
}

fun VaultixViewModel.deleteSavingsMovement(entryId: String) {
    if (entryId.isBlank()) return
    val isAr = settings.value.language == "ar"
    viewModelScope.launch {
        val snapshotEntry = SavingsHistoryCodec.parse(settings.value.savingsHistoryJson)
            .firstOrNull { it.id == entryId } ?: return@launch

        // For linked SPEND entries, remove the expense first so deleting an already-refunded expense never double-refunds.
        val shouldRestoreBalance = if (
            snapshotEntry.type == SavingsMovementType.SPEND &&
            snapshotEntry.linkedTransactionId != null
        ) {
            withContext(Dispatchers.IO) {
                activeDao().deleteTransactionById(snapshotEntry.linkedTransactionId) > 0
            }
        } else {
            true
        }

        var removedEntry: SavingsMovementEntry? = null
        var actualDelta = 0.0
        prefsManager.updateSettings(commitSync = true) { current ->
            val (removed, updatedJson) = SavingsHistoryCodec.removeById(current.savingsHistoryJson, entryId)
            if (removed == null) return@updateSettings current
            removedEntry = removed
            val amount = removed.amount.takeIf { it.isFinite() && it > 0.0 } ?: 0.0
            val (newWalletBalance, newExternalBalance) = when (removed.type) {
                SavingsMovementType.DEPOSIT -> {
                    val updatedWallet = (current.savingsWalletBalance - amount).coerceAtLeast(0.0)
                    actualDelta = (current.savingsWalletBalance - updatedWallet).coerceAtLeast(0.0)
                    val updatedExternal = if (removed.fromExternal) {
                        (current.savingsExternalBalance.coerceAtLeast(0.0) - amount).coerceAtLeast(0.0)
                    } else {
                        current.savingsExternalBalance.coerceAtLeast(0.0)
                    }
                    updatedWallet to updatedExternal
                }
                SavingsMovementType.WITHDRAW,
                SavingsMovementType.SPEND -> {
                    if (shouldRestoreBalance) {
                        actualDelta = amount
                        (current.savingsWalletBalance + amount) to current.savingsExternalBalance.coerceAtLeast(0.0)
                    } else {
                        actualDelta = 0.0
                        current.savingsWalletBalance to current.savingsExternalBalance.coerceAtLeast(0.0)
                    }
                }
            }
            current.copy(
                savingsWalletBalance = newWalletBalance,
                savingsExternalBalance = newExternalBalance,
                savingsHistoryJson = updatedJson
            )
        }
        val removed = removedEntry ?: return@launch
        triggerRealtimeCloudSync()
        val message = when (removed.type) {
            SavingsMovementType.DEPOSIT -> {
                if (isAr) "تم حذف الرصيد وخصم ${formatDzdAmount(actualDelta)} دج من مجموع الادخار ✓"
                else "Deleted entry and subtracted ${formatDzdAmount(actualDelta)} DZD from savings total ✓"
            }
            SavingsMovementType.WITHDRAW,
            SavingsMovementType.SPEND -> {
                if (actualDelta > 0.0) {
                    if (isAr) "تم حذف الحركة وإرجاع ${formatDzdAmount(actualDelta)} دج إلى مجموع الادخار ✓"
                    else "Deleted movement and restored ${formatDzdAmount(actualDelta)} DZD to savings total ✓"
                } else {
                    if (isAr) "تم حذف الحركة من سجل الادخار (المصروف المرتبط محذوف ومُسترجع مسبقاً) ✓"
                    else "Deleted movement from savings history (linked expense was already removed and refunded) ✓"
                }
            }
        }
        _toastEvent.emit(message)
    }
}

fun VaultixViewModel.resetReservedSavings() {
    val isAr = settings.value.language == "ar"
    val previousWallet = settings.value.savingsWalletBalance
    val previousExternal = settings.value.savingsExternalBalance.coerceAtLeast(0.0)
    if (previousWallet <= 0.0 && previousExternal <= 0.0 && settings.value.savingsHistoryJson.trim() in setOf("", "[]")) {
        return
    }
    prefsManager.updateSettings(commitSync = true) { current ->
        current.copy(
            savingsWalletBalance = 0.0,
            savingsExternalBalance = 0.0,
            savingsHistoryJson = "[]"
        )
    }
    viewModelScope.launch {
        _toastEvent.emit(
            if (isAr) "تم تصفير إجمالي الرصيد المدّخر بنجاح ✓"
            else "Total Reserved Savings reset to 0 ✓"
        )
    }
}

// Keep vault aliases for dashboard compatibility
fun VaultixViewModel.lockToVault(amount: Double) = transferToSavings(amount)
fun VaultixViewModel.unlockFromVault(amount: Double) = withdrawFromSavings(amount)
