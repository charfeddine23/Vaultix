package com.example.viewmodel

import androidx.lifecycle.viewModelScope
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.i18n.formatDzdAmount
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.sms.AlgPosteSmsCodec
import com.example.sms.SmsBalanceSnapshot
import com.example.sms.SmsFailedTransactionEntry
import com.example.sms.SmsSuggestionEntry


fun VaultixViewModel.setAutoAddTaxesEnabled(
    enabled: Boolean,
    activationTimestampMillis: Long = System.currentTimeMillis()
) {
    val isAr = settings.value.language == "ar"
    prefsManager.updateSettings(commitSync = true) { current ->
        if (enabled) {
            current.copy(
                autoAddTaxesEnabled = true,
                autoAddTaxesBaselineMillis = activationTimestampMillis.coerceAtLeast(1L)
            )
        } else {
            current.copy(
                autoAddTaxesEnabled = false,
                autoAddTaxesBaselineMillis = 0L
            )
        }
    }
    viewModelScope.launch {
        _toastEvent.emit(
            if (enabled) {
                if (isAr) "تم تفعيل الإضافة التلقائية للضرائب — المستقبلية فقط (بدون السابقة) ✓"
                else "Auto Add Taxes enabled — future taxes only (past skipped) ✓"
            } else {
                if (isAr) "تم تعطيل الإضافة التلقائية للضرائب"
                else "Auto Add Taxes disabled"
            }
        )
    }
}

fun VaultixViewModel.recordTaxAnomalyAsExpense(anomalyId: String) {
    viewModelScope.launch {
        val currentSettings = settings.value
        val isAr = currentSettings.language == "ar"
        val taxes = AlgPosteSmsCodec.parseTaxAnomalies(currentSettings.detectedSmsTaxesJson)
        val target = taxes.firstOrNull { it.id == anomalyId } ?: return@launch
        if (target.isRecordedAsExpense) return@launch
        val existingTransactions = withContext(Dispatchers.IO) { activeDao().getAllTransactionsList() }
        if (isTaxAnomalyAlreadyLoggedInTransactions(target, existingTransactions)) {
            prefsManager.updateSettings { current ->
                val updated = AlgPosteSmsCodec.parseTaxAnomalies(current.detectedSmsTaxesJson).map { item ->
                    if (item.id == anomalyId) item.copy(isRecordedAsExpense = true) else item
                }
                current.copy(detectedSmsTaxesJson = AlgPosteSmsCodec.encodeTaxAnomalies(updated))
            }
            return@launch
        }

        val refTag = "[tax_ref:${target.id}]"
        val explanation = if (isAr) target.explanationAr else target.explanationEn
        val composedNote = if (explanation.isBlank()) {
            refTag
        } else {
            "${explanation.take((240 - refTag.length - 1).coerceAtLeast(0))} $refTag"
        }
        withContext(Dispatchers.IO) {
            activeDao().insertTransaction(
                TransactionEntity(
                    type = TransactionType.EXPENSE,
                    amount = target.taxAmount,
                    category = "taxes_fees",
                    title = if (isAr) target.titleAr.ifBlank { "ضرائب ورسوم بريدي موب" }
                    else target.titleEn.ifBlank { "BaridiMob Tax / Fee" },
                    note = composedNote.take(240),
                    dateMillis = target.detectedAtMillis
                )
            )
        }

        prefsManager.updateSettings(commitSync = true) { current ->
            val updated = AlgPosteSmsCodec.parseTaxAnomalies(current.detectedSmsTaxesJson).map { item ->
                if (item.id == anomalyId) item.copy(isRecordedAsExpense = true) else item
            }
            current.copy(detectedSmsTaxesJson = AlgPosteSmsCodec.encodeTaxAnomalies(updated))
        }
        triggerRealtimeCloudSync()

        val formattedTax = formatDzdAmount(target.taxAmount, if (isAr) "دج" else "DA")
        _toastEvent.emit(
            if (isAr) "تم تسجيل الضريبة/الفارق ($formattedTax) في المصاريف ✓"
            else "Recorded caught tax/fee ($formattedTax) to Expenses ✓"
        )
    }
}

fun VaultixViewModel.dismissTaxAnomaly(anomalyId: String) {
    prefsManager.updateSettings(commitSync = true) { current ->
        val updated = AlgPosteSmsCodec.parseTaxAnomalies(current.detectedSmsTaxesJson)
            .filterNot { it.id == anomalyId }
        current.copy(detectedSmsTaxesJson = AlgPosteSmsCodec.encodeTaxAnomalies(updated))
    }
}

fun VaultixViewModel.clearAllTaxAnomalies() {
    prefsManager.updateSettings(commitSync = true) { it.copy(detectedSmsTaxesJson = "[]") }
}

internal fun VaultixViewModel.findMatchingConflictingTransactions(
    entry: SmsFailedTransactionEntry,
    transactions: List<TransactionEntity>
): List<TransactionEntity> {
    val debitSnippet = entry.debitRawBody.trim().take(32)
    val recoverySnippet = entry.recoveryRawBody.trim().take(32)
    val isExplicitReversal = entry.detectionKind in setOf(
        "EXPLICIT_REFUND_REVERSAL",
        "EXPLICIT_REVERSAL_UNLINKED"
    )
    return transactions.filter { tx ->
        val matchesFailedDebit = tx.type == TransactionType.EXPENSE &&
            entry.debitAmount > 0.0 &&
            kotlin.math.abs(tx.amount - entry.debitAmount) < 0.01 &&
            kotlin.math.abs(tx.dateMillis - entry.debitTimestampMillis) <= 120_000L &&
            (debitSnippet.isBlank() || tx.note.contains(debitSnippet, ignoreCase = true))

        val matchesExplicitRefundIncome = isExplicitReversal &&
            tx.type == TransactionType.INCOME &&
            entry.recoveredAmount > 0.0 &&
            kotlin.math.abs(tx.amount - entry.recoveredAmount) < 0.01 &&
            kotlin.math.abs(tx.dateMillis - entry.recoveredTimestampMillis) <= 120_000L &&
            (recoverySnippet.isBlank() || tx.note.contains(recoverySnippet, ignoreCase = true))

        matchesFailedDebit || matchesExplicitRefundIncome
    }
}

fun VaultixViewModel.dismissFailedSmsTransaction(failedId: String) {
    prefsManager.updateSettings(commitSync = true) { current ->
        val updated = AlgPosteSmsCodec.parseFailedTransactions(current.detectedFailedSmsTransactionsJson)
            .filterNot { it.id == failedId }
        val dismissed = AlgPosteSmsCodec.parseProcessedKeys(current.dismissedFailedSmsIdsJson) + failedId
        current.copy(
            detectedFailedSmsTransactionsJson = AlgPosteSmsCodec.encodeFailedTransactions(updated),
            dismissedFailedSmsIdsJson = AlgPosteSmsCodec.encodeProcessedKeys(dismissed)
        )
    }
}

fun VaultixViewModel.clearAllFailedSmsTransactions() {
    prefsManager.updateSettings(commitSync = true) { current ->
        val existingIds = AlgPosteSmsCodec.parseFailedTransactions(current.detectedFailedSmsTransactionsJson)
            .map { it.id }
        val dismissed = AlgPosteSmsCodec.parseProcessedKeys(current.dismissedFailedSmsIdsJson) + existingIds
        current.copy(
            detectedFailedSmsTransactionsJson = "[]",
            dismissedFailedSmsIdsJson = AlgPosteSmsCodec.encodeProcessedKeys(dismissed)
        )
    }
}

fun VaultixViewModel.resolveFailedTransactionAndDeleteConflictingLedgerEntries(failedId: String) {
    viewModelScope.launch {
        val isAr = settings.value.language == "ar"
        val failedList = AlgPosteSmsCodec.parseFailedTransactions(
            settings.value.detectedFailedSmsTransactionsJson
        )
        val target = failedList.firstOrNull { it.id == failedId } ?: return@launch
        val deletedCount = withContext(Dispatchers.IO) {
            val allTx = activeDao().getAllTransactionsList()
            val matches = findMatchingConflictingTransactions(target, allTx)
            for (tx in matches) {
                activeDao().deleteTransaction(tx)
            }
            prefsManager.updateSettings(commitSync = true) { current ->
                val updated = AlgPosteSmsCodec.parseFailedTransactions(current.detectedFailedSmsTransactionsJson)
                    .map { item -> if (item.id == failedId) item.copy(isResolved = true) else item }
                current.copy(
                    detectedFailedSmsTransactionsJson = AlgPosteSmsCodec.encodeFailedTransactions(updated)
                )
            }
            matches.size
        }
        triggerRealtimeCloudSync()
        _toastEvent.emit(
            if (deletedCount > 0) {
                if (isAr) "تم حذف $deletedCount معاملة وهمية من الحسابات لمنع التناقض ✓"
                else "Removed $deletedCount ghost entry from ledger to keep balances accurate ✓"
            } else {
                if (isAr) "تمت معالجة الحالة — لا توجد معاملات متضاربة في السجل ✓"
                else "Marked resolved — no conflicting ledger entries found ✓"
            }
        )
    }
}

fun VaultixViewModel.acceptSmsSuggestion(
    suggestionId: String,
    overrideType: TransactionType? = null,
    customCategory: String? = null,
    customReasonOrSource: String? = null
) {
    viewModelScope.launch {
        val currentSettings = settings.value
        val isAr = currentSettings.language == "ar"
        val pending = AlgPosteSmsCodec.parseSuggestions(currentSettings.pendingSmsSuggestionsJson)
        val target = pending.firstOrNull { it.id == suggestionId } ?: return@launch

        val finalType = overrideType ?: target.transactionType
        val cleanCustomCat = customCategory?.trim()?.takeIf { it.isNotBlank() }
        val cleanReasonOrSource = customReasonOrSource?.trim()?.takeIf { it.isNotBlank() }
        val resolvedCategory = when {
            cleanCustomCat != null -> cleanCustomCat
            overrideType != null && overrideType != target.transactionType -> {
                if (finalType == TransactionType.EXPENSE) "other" else "transfer"
            }
            else -> target.suggestedCategory
        }
        val baseFallbackTitle = if (isAr) {
            if (finalType == TransactionType.EXPENSE) {
                if (overrideType == TransactionType.EXPENSE && target.transactionType != TransactionType.EXPENSE) {
                    "مصروف بريدي موب (بريد الجزائر)"
                } else {
                    target.suggestedTitleAr.ifBlank { "مصروف بريدي موب (بريد الجزائر)" }
                }
            } else {
                if (overrideType == TransactionType.INCOME && target.transactionType != TransactionType.INCOME) {
                    "دخل بريدي موب (بريد الجزائر)"
                } else {
                    target.suggestedTitleAr.ifBlank { "دخل بريدي موب (بريد الجزائر)" }
                }
            }
        } else {
            if (finalType == TransactionType.EXPENSE) {
                if (overrideType == TransactionType.EXPENSE && target.transactionType != TransactionType.EXPENSE) {
                    "BaridiMob Expense (ALG Poste)"
                } else {
                    target.suggestedTitleEn.ifBlank { "BaridiMob Expense (ALG Poste)" }
                }
            } else {
                if (overrideType == TransactionType.INCOME && target.transactionType != TransactionType.INCOME) {
                    "BaridiMob Income (ALG Poste)"
                } else {
                    target.suggestedTitleEn.ifBlank { "BaridiMob Income (ALG Poste)" }
                }
            }
        }
        val title = cleanReasonOrSource ?: baseFallbackTitle
        val composedNote = if (cleanReasonOrSource != null) {
            val prefix = if (finalType == TransactionType.EXPENSE) {
                if (isAr) "سبب السحب: $cleanReasonOrSource" else "Reason: $cleanReasonOrSource"
            } else {
                if (isAr) "جهة/سبب الدخل: $cleanReasonOrSource" else "Source/Reason: $cleanReasonOrSource"
            }
            "$prefix • ${target.sender}: ${target.rawBody}".take(240)
        } else {
            "${target.sender}: ${target.rawBody}".take(240)
        }
        withContext(Dispatchers.IO) {
            activeDao().insertTransaction(
                TransactionEntity(
                    type = finalType,
                    amount = target.amount,
                    category = resolvedCategory,
                    title = title,
                    note = composedNote,
                    dateMillis = target.receivedAtMillis
                )
            )
        }

        prefsManager.updateSettings(commitSync = true) { current ->
            val baseKey = suggestionId.removePrefix("bal_op_")
            val remaining = AlgPosteSmsCodec.parseSuggestions(current.pendingSmsSuggestionsJson)
                .filterNot { it.id == suggestionId || it.id.removePrefix("bal_op_") == baseKey }
            val processed = AlgPosteSmsCodec.parseProcessedKeys(current.processedSmsKeysJson) +
                listOf(suggestionId, baseKey, "bal_op_$baseKey", "added_log_$baseKey")
            current.copy(
                pendingSmsSuggestionsJson = AlgPosteSmsCodec.encodeSuggestions(remaining),
                processedSmsKeysJson = AlgPosteSmsCodec.encodeProcessedKeys(processed)
            )
        }
        triggerRealtimeCloudSync()

        val formattedAmt = formatDzdAmount(target.amount, if (isAr) "دج" else "DA")
        _toastEvent.emit(
            if (finalType == TransactionType.EXPENSE) {
                if (isAr) "تمت إضافة $formattedAmt إلى المصاريف" else "Added $formattedAmt to Expenses"
            } else {
                if (isAr) "تمت إضافة $formattedAmt إلى الدخل" else "Added $formattedAmt to Income"
            }
        )
    }
}

internal fun VaultixViewModel.suggestionToBalanceLogSnapshot(
    target: SmsSuggestionEntry,
    existingHistory: List<SmsBalanceSnapshot>,
    fallbackBalance: Double
): SmsBalanceSnapshot {
    val baseKey = target.id.removePrefix("bal_op_")
    val refBalance = existingHistory
        .filter { it.timestampMillis <= target.receivedAtMillis }
        .maxByOrNull { it.timestampMillis }
        ?.balance
        ?: fallbackBalance.takeIf { it >= 0.0 }
        ?: 0.0
    return SmsBalanceSnapshot(
        id = baseKey,
        sender = target.sender.ifBlank { "ALG Poste" },
        balance = refBalance,
        transactionAmount = target.amount,
        hasTransaction = true,
        isExpense = target.transactionType == TransactionType.EXPENSE,
        hasExplicitFeeKeyword = false,
        timestampMillis = target.receivedAtMillis,
        rawBody = target.rawBody
    )
}

fun VaultixViewModel.dismissSmsSuggestion(suggestionId: String) {
    prefsManager.updateSettings(commitSync = true) { current ->
        val baseKey = suggestionId.removePrefix("bal_op_")
        val pending = AlgPosteSmsCodec.parseSuggestions(current.pendingSmsSuggestionsJson)
        val dismissed = pending.firstOrNull { it.id == suggestionId || it.id.removePrefix("bal_op_") == baseKey }
        val remaining = pending.filterNot { it.id == suggestionId || it.id.removePrefix("bal_op_") == baseKey }
        val existingHistory = AlgPosteSmsCodec.parseBalanceHistory(current.smsBalanceHistoryJson)
        val historyBaseIds = existingHistory.map { it.id.removePrefix("bal_op_") }.toSet()
        val updatedHistory = if (dismissed != null && baseKey !in historyBaseIds) {
            (existingHistory + suggestionToBalanceLogSnapshot(dismissed, existingHistory, current.latestSmsBalanceAmount))
                .distinctBy { it.id }
                .sortedBy { it.timestampMillis }
        } else {
            existingHistory
        }
        val processed = AlgPosteSmsCodec.parseProcessedKeys(current.processedSmsKeysJson) +
            listOf(suggestionId, baseKey, "bal_op_$baseKey")
        current.copy(
            pendingSmsSuggestionsJson = AlgPosteSmsCodec.encodeSuggestions(remaining),
            processedSmsKeysJson = AlgPosteSmsCodec.encodeProcessedKeys(processed),
            smsBalanceHistoryJson = AlgPosteSmsCodec.encodeBalanceHistory(updatedHistory)
        )
    }
    triggerRealtimeCloudSync()
}

fun VaultixViewModel.clearAllSmsSuggestions() {
    prefsManager.updateSettings(commitSync = true) { current ->
        val pending = AlgPosteSmsCodec.parseSuggestions(current.pendingSmsSuggestionsJson)
        val pendingKeys = pending.flatMap { s ->
            val base = s.id.removePrefix("bal_op_")
            listOf(s.id, base, "bal_op_$base")
        }
        val existingHistory = AlgPosteSmsCodec.parseBalanceHistory(current.smsBalanceHistoryJson)
        val historyBaseIds = existingHistory.map { it.id.removePrefix("bal_op_") }.toSet()
        val additions = pending
            .filter { it.id.removePrefix("bal_op_") !in historyBaseIds }
            .map { s -> suggestionToBalanceLogSnapshot(s, existingHistory, current.latestSmsBalanceAmount) }
        val updatedHistory = if (additions.isNotEmpty()) {
            (existingHistory + additions)
                .distinctBy { it.id }
                .sortedBy { it.timestampMillis }
        } else {
            existingHistory
        }
        val processed = AlgPosteSmsCodec.parseProcessedKeys(current.processedSmsKeysJson) + pendingKeys
        current.copy(
            pendingSmsSuggestionsJson = "[]",
            processedSmsKeysJson = AlgPosteSmsCodec.encodeProcessedKeys(processed),
            smsBalanceHistoryJson = AlgPosteSmsCodec.encodeBalanceHistory(updatedHistory)
        )
    }
    triggerRealtimeCloudSync()
}

fun VaultixViewModel.addTransactionFromBalanceLog(
    snapshot: SmsBalanceSnapshot,
    effectiveDelta: Double?,
    overrideType: TransactionType? = null,
    customCategory: String? = null,
    customReasonOrSource: String? = null
) {
    viewModelScope.launch {
        val currentSettings = settings.value
        val isAr = currentSettings.language == "ar"
        val amount = when {
            snapshot.hasTransaction && snapshot.transactionAmount > 0.0 -> snapshot.transactionAmount
            effectiveDelta != null && kotlin.math.abs(effectiveDelta) > 0.005 -> kotlin.math.abs(effectiveDelta)
            else -> 0.0
        }
        if (amount <= 0.005) {
            _toastEvent.emit(
                if (isAr) "لا يوجد مبلغ مالي لإضافته من هذا السطر" else "No transaction amount to add from this entry"
            )
            return@launch
        }
        val defaultType = when {
            snapshot.hasTransaction -> if (snapshot.isExpense) TransactionType.EXPENSE else TransactionType.INCOME
            (effectiveDelta ?: 0.0) >= 0.0 -> TransactionType.INCOME
            else -> TransactionType.EXPENSE
        }
        val finalType = overrideType ?: defaultType
        val cleanCustomCat = customCategory?.trim()?.takeIf { it.isNotBlank() }
        val cleanReasonOrSource = customReasonOrSource?.trim()?.takeIf { it.isNotBlank() }
        val resolvedCategory = cleanCustomCat ?: if (finalType == TransactionType.EXPENSE) "other" else "transfer"
        val fallbackTitle = if (isAr) {
            if (finalType == TransactionType.EXPENSE) "مصروف بريدي موب (بريد الجزائر)" else "دخل بريدي موب (بريد الجزائر)"
        } else {
            if (finalType == TransactionType.EXPENSE) "BaridiMob Expense (ALG Poste)" else "BaridiMob Income (ALG Poste)"
        }
        val title = cleanReasonOrSource ?: fallbackTitle
        val composedNote = if (cleanReasonOrSource != null) {
            val prefix = if (finalType == TransactionType.EXPENSE) {
                if (isAr) "سبب السحب: $cleanReasonOrSource" else "Reason: $cleanReasonOrSource"
            } else {
                if (isAr) "جهة/سبب الدخل: $cleanReasonOrSource" else "Source/Reason: $cleanReasonOrSource"
            }
            "$prefix • ${snapshot.sender}: ${snapshot.rawBody}".take(240)
        } else {
            "${snapshot.sender}: ${snapshot.rawBody}".take(240)
        }
        withContext(Dispatchers.IO) {
            activeDao().insertTransaction(
                TransactionEntity(
                    type = finalType,
                    amount = amount,
                    category = resolvedCategory,
                    title = title,
                    note = composedNote,
                    dateMillis = snapshot.timestampMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
                )
            )
        }
        prefsManager.updateSettings(commitSync = true) { current ->
            val baseKey = snapshot.id.removePrefix("bal_op_")
            val remaining = AlgPosteSmsCodec.parseSuggestions(current.pendingSmsSuggestionsJson)
                .filterNot { it.id == snapshot.id || it.id.removePrefix("bal_op_") == baseKey }
            val processed = AlgPosteSmsCodec.parseProcessedKeys(current.processedSmsKeysJson) +
                listOf(snapshot.id, baseKey, "bal_op_$baseKey", "added_log_$baseKey")
            current.copy(
                pendingSmsSuggestionsJson = AlgPosteSmsCodec.encodeSuggestions(remaining),
                processedSmsKeysJson = AlgPosteSmsCodec.encodeProcessedKeys(processed)
            )
        }
        triggerRealtimeCloudSync()
        val formattedAmt = formatDzdAmount(amount, if (isAr) "دج" else "DA")
        _toastEvent.emit(
            if (finalType == TransactionType.EXPENSE) {
                if (isAr) "تمت إضافة $formattedAmt إلى المصاريف" else "Added $formattedAmt to Expenses"
            } else {
                if (isAr) "تمت إضافة $formattedAmt إلى الدخل" else "Added $formattedAmt to Income"
            }
        )
    }
}

// ==================== Binance Crypto Card & Hourly Market Prices ====================


