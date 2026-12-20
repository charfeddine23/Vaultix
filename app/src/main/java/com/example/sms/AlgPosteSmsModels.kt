package com.example.sms

import com.example.data.TransactionType
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SmsSuggestionEntry(
    val id: String = "",
    val sender: String = "ALG Poste",
    val rawBody: String = "",
    val amount: Double = 0.0,
    val isExpense: Boolean = true,
    val suggestedCategory: String = "other",
    val suggestedTitleAr: String = "",
    val suggestedTitleEn: String = "",
    val receivedAtMillis: Long = System.currentTimeMillis(),
    val matchedReason: String = "",
    val extractedBalance: Double? = null,
    val previousBalance: Double? = null,
    val hasExplicitFeeKeyword: Boolean = false
) {
    val transactionType: TransactionType
        get() = if (isExpense) TransactionType.EXPENSE else TransactionType.INCOME
}

@JsonClass(generateAdapter = true)
data class SmsBalanceSnapshot(
    val id: String = "",
    val sender: String = "ALG Poste",
    val balance: Double = 0.0,
    val transactionAmount: Double = 0.0,
    val hasTransaction: Boolean = false,
    val isExpense: Boolean = true,
    val hasExplicitFeeKeyword: Boolean = false,
    val timestampMillis: Long = 0L,
    val rawBody: String = ""
)

@JsonClass(generateAdapter = true)
data class SmsTaxAnomalyEntry(
    val id: String = "",
    val smsId: String = "",
    val previousBalance: Double = 0.0,
    val transactionAmount: Double = 0.0,
    val isExpense: Boolean = true,
    val expectedBalance: Double = 0.0,
    val actualBalance: Double = 0.0,
    val taxAmount: Double = 0.0,
    val detectionKind: String = "BALANCE_DISCREPANCY", // "BALANCE_DISCREPANCY" or "EXPLICIT_TAX_FEE"
    val detectedAtMillis: Long = System.currentTimeMillis(),
    val titleAr: String = "",
    val titleEn: String = "",
    val explanationAr: String = "",
    val explanationEn: String = "",
    val rawBody: String = "",
    val isRecordedAsExpense: Boolean = false
)

@JsonClass(generateAdapter = true)
data class SmsFailedTransactionEntry(
    val id: String = "",
    val failedDebitSmsId: String = "",
    val recoverySmsId: String = "",
    val debitAmount: Double = 0.0,
    val recoveredAmount: Double = 0.0,
    val unrefundedFeeAmount: Double = 0.0,
    val balanceBeforeDebit: Double = 0.0,
    val balanceAfterDebit: Double = 0.0,
    val expectedBalanceBeforeRecovery: Double = 0.0,
    val actualBalanceAtRecovery: Double = 0.0,
    val debitTimestampMillis: Long = 0L,
    val recoveredTimestampMillis: Long = System.currentTimeMillis(),
    val detectionKind: String = "SILENT_BALANCE_JUMP", // SILENT_BALANCE_JUMP, EXPLICIT_REFUND_REVERSAL, FAILED_WITH_FEE_KEPT, MULTI_DEBIT_RECOVERY, EXPLICIT_FAILED_NO_DEDUCTION, EXPLICIT_REVERSAL_UNLINKED
    val confidencePercent: Int = 99,
    val titleAr: String = "",
    val titleEn: String = "",
    val explanationAr: String = "",
    val explanationEn: String = "",
    val debitRawBody: String = "",
    val recoveryRawBody: String = "",
    val isResolved: Boolean = false
)

data class FailedTransactionAnalysisResult(
    val failedTransactions: List<SmsFailedTransactionEntry> = emptyList(),
    val excludedSuggestionSmsIds: Set<String> = emptySet(),
    val voidedTaxDebitSmsIds: Set<String> = emptySet(),
    val reversalRecoverySmsIds: Set<String> = emptySet(),
    val adjustedPrevBalanceByRecoverySmsId: Map<String, Double> = emptyMap()
)

data class RawAlgPosteSms(
    val sender: String,
    val body: String,
    val dateMillis: Long
)

data class InboxScanResult(
    val suggestions: List<SmsSuggestionEntry>,
    val snapshots: List<SmsBalanceSnapshot>,
    val rawMessages: List<RawAlgPosteSms> = emptyList()
)

data class FeePatternStat(
    val amountDzd: Double,
    val occurrences: Int
)

data class ArchivedSmsStudyReport(
    val totalArchived: Int = 0,
    val fullMatchCount: Int = 0,
    val balanceExtractedCount: Int = 0,
    val amountOnlyCount: Int = 0,
    val needsStudyCount: Int = 0,
    val otpIgnoredCount: Int = 0,
    val recognitionAccuracyPercent: Int = 100,
    val learnedFeePatterns: List<FeePatternStat> = emptyList(),
    val totalValidCaughtTaxesDzd: Double = 0.0
)

data class AnnualSmsTaxesSummary(
    val year: Int,
    val referenceStartDateLabel: String,
    val yearStartMillis: Long,
    val totalYearTaxesDzd: Double,
    val yearTaxCount: Int,
    val recordedYearTaxesDzd: Double,
    val unrecordedYearTaxesDzd: Double
)
