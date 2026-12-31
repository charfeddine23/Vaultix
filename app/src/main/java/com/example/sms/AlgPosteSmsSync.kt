package com.example.sms

import com.example.data.ArchivedAlgPosteSmsEntity
import java.security.MessageDigest
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

object AlgPosteSmsAnalyzer {

    /**
     * Caught Tax ignores any balance discrepancy or explicit fee above 1,000 DZD,
     * since larger jumps indicate unlogged transfers/withdrawals or missing SMS rather than taxes.
     */
    const val MAX_CAUGHT_TAX_AMOUNT_DZD = 1000.0

    fun computeAnnualTaxesSummary(
        taxes: List<SmsTaxAnomalyEntry>,
        referenceNowMillis: Long = System.currentTimeMillis(),
        timeZone: java.util.TimeZone = java.util.TimeZone.getDefault()
    ): AnnualSmsTaxesSummary {
        val cal = java.util.Calendar.getInstance(timeZone).apply {
            timeInMillis = referenceNowMillis
        }
        val currentYear = cal.get(java.util.Calendar.YEAR)
        val startCal = java.util.Calendar.getInstance(timeZone).apply {
            clear()
            set(currentYear, java.util.Calendar.JANUARY, 1, 0, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val endCal = java.util.Calendar.getInstance(timeZone).apply {
            clear()
            set(currentYear + 1, java.util.Calendar.JANUARY, 1, 0, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val yearStartMillis = startCal.timeInMillis
        val nextYearStartMillis = endCal.timeInMillis

        val yearEntries = taxes.filter { entry ->
            entry.taxAmount > 0.0 &&
                entry.detectedAtMillis >= yearStartMillis &&
                entry.detectedAtMillis < nextYearStartMillis
        }
        val total = yearEntries.sumOf { it.taxAmount }
        val recorded = yearEntries.filter { it.isRecordedAsExpense }.sumOf { it.taxAmount }
        val unrecorded = (total - recorded).coerceAtLeast(0.0)

        return AnnualSmsTaxesSummary(
            year = currentYear,
            referenceStartDateLabel = "1.1.$currentYear",
            yearStartMillis = yearStartMillis,
            totalYearTaxesDzd = (total * 100.0).roundToLong() / 100.0,
            yearTaxCount = yearEntries.size,
            recordedYearTaxesDzd = (recorded * 100.0).roundToLong() / 100.0,
            unrecordedYearTaxesDzd = (unrecorded * 100.0).roundToLong() / 100.0
        )
    }

    private val debitKeywords get() = AlgPosteSmsPatterns.debitKeywords
    private val outgoingTransferPhrases get() = AlgPosteSmsPatterns.outgoingTransferPhrases
    private val versWordRegex get() = AlgPosteSmsPatterns.versWordRegex
    private val arabicOutgoingTransferRegex get() = AlgPosteSmsPatterns.arabicOutgoingTransferRegex
    private val frenchOutgoingTransferRegex get() = AlgPosteSmsPatterns.frenchOutgoingTransferRegex
    private val creditKeywords get() = AlgPosteSmsPatterns.creditKeywords
    private val explicitFeeKeywords get() = AlgPosteSmsPatterns.explicitFeeKeywords
    internal val explicitFailureKeywords get() = AlgPosteSmsPatterns.explicitFailureKeywords
    internal val strongReversalKeywords get() = AlgPosteSmsPatterns.strongReversalKeywords
    internal val softRefundKeywords get() = AlgPosteSmsPatterns.softRefundKeywords
    private val prioritizedBalanceCurrencyRegex get() = AlgPosteSmsPatterns.prioritizedBalanceCurrencyRegex
    private val prioritizedBalanceNoCurrencyRegex get() = AlgPosteSmsPatterns.prioritizedBalanceNoCurrencyRegex
    private val genericBalanceCurrencyRegex get() = AlgPosteSmsPatterns.genericBalanceCurrencyRegex
    private val genericBalanceNoCurrencyRegex get() = AlgPosteSmsPatterns.genericBalanceNoCurrencyRegex
    private val reversedBalanceRegex get() = AlgPosteSmsPatterns.reversedBalanceRegex
    private val previousBalanceCurrencyRegex get() = AlgPosteSmsPatterns.previousBalanceCurrencyRegex
    private val previousBalanceNoCurrencyRegex get() = AlgPosteSmsPatterns.previousBalanceNoCurrencyRegex
    private val otpNonTransactionMarkers get() = AlgPosteSmsPatterns.otpNonTransactionMarkers
    private val signedAmountRegex get() = AlgPosteSmsPatterns.signedAmountRegex
    private val currencyAmountRegex get() = AlgPosteSmsPatterns.currencyAmountRegex

    internal data class ExtractedBalanceMatch(
        val amount: Double,
        val range: IntRange
    )

    fun isAlgPosteSender(sender: String): Boolean {
        val norm = normalizeArabicDigits(sender)
            .lowercase(Locale.US)
            .replace(Regex("[\\s._-]+"), "")
        if (norm.isBlank()) return false
        return norm.contains("algpost") ||
            norm.contains("algeriepost") ||
            norm.contains("algériepost") ||
            norm.contains("algeriapost") ||
            norm.contains("baridi") ||
            norm.contains("edahabia") ||
            norm.contains("dahabia") ||
            norm.contains("postedz") ||
            norm.contains("postealgerie") ||
            norm == "poste" ||
            norm == "ccp" ||
            norm == "eccp" ||
            norm.contains("بريدالجزائر") ||
            norm.contains("بريدي") ||
            norm.contains("الذهبية")
    }

    fun isAlgPosteMessage(sender: String, body: String): Boolean {
        if (isAlgPosteSender(sender)) return true
        val normSender = normalizeArabicDigits(sender)
            .lowercase(Locale.US)
            .replace(Regex("[\\s._-]+"), "")
        val normBody = normalizeArabicDigits(body).lowercase(Locale.US)
        val compactBody = normBody.replace(Regex("[\\s._-]+"), "")
        if (compactBody.contains("algpost") ||
            compactBody.contains("algeriepost") ||
            compactBody.contains("algériepost") ||
            compactBody.contains("baridimob") ||
            compactBody.contains("barididz") ||
            compactBody.contains("edahabia") ||
            compactBody.contains("eccp") ||
            compactBody.contains("compteccp") ||
            compactBody.contains("soldeccp") ||
            compactBody.contains("بريدالجزائر") ||
            compactBody.contains("بريدي") ||
            compactBody.contains("البطاقةالذهبية") ||
            compactBody.contains("حسابكمالبريدي") ||
            compactBody.contains("حسابكالبريدي")
        ) {
            return true
        }
        // Carrier short numeric codes (e.g. 600 / 777 / 1530) with explicit Solde + Currency
        val isShortNumericSender = normSender.isNotBlank() &&
            normSender.all { it.isDigit() || it == '+' } &&
            normSender.length <= 6
        if (isShortNumericSender && extractBalanceFromBody(body) != null) {
            val hasCurrency = normBody.contains("da") || normBody.contains("dzd") ||
                normBody.contains("دج") || normBody.contains("د.ج") || normBody.contains("دينار")
            if (hasCurrency) return true
        }
        return false
    }

    fun buildSuggestionId(sender: String, body: String, timestampMillis: Long): String {
        val minuteBucket = timestampMillis / 60_000L
        val payload = "${sender.trim().lowercase(Locale.US)}|${body.trim()}|$minuteBucket"
        val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
        return digest.take(16).joinToString("") { "%02x".format(it) }
    }

    fun hasExplicitFeeKeyword(body: String): Boolean {
        val lower = normalizeArabicDigits(body).lowercase(Locale.US)
        return explicitFeeKeywords.any { lower.contains(it) }
    }

    fun extractBalanceFromBody(body: String): Double? {
        val normalizedBody = normalizeArabicDigits(body)
        if (normalizedBody.isBlank()) return null
        return extractBalanceMatchFromBody(normalizedBody)?.amount
    }

    private fun extractBalanceMatchFromBody(normalizedBody: String): ExtractedBalanceMatch? {
        val patterns = listOf(
            prioritizedBalanceCurrencyRegex,
            prioritizedBalanceNoCurrencyRegex,
            genericBalanceCurrencyRegex,
            genericBalanceNoCurrencyRegex,
            reversedBalanceRegex
        )
        for (regex in patterns) {
            val match = regex.findAll(normalizedBody)
                .mapNotNull { res ->
                    val isNegative = res.groupValues[1] == "-" || res.groupValues.getOrNull(3) == "-"
                    val mag = parseFlexibleAmount(res.groupValues[2]) ?: return@mapNotNull null
                    val signed = if (isNegative) -mag else mag
                    val rounded = roundTwoDecimals(signed).let {
                        if (kotlin.math.abs(it) < 0.005) 0.0 else it
                    }
                    ExtractedBalanceMatch(rounded, res.range)
                }
                .lastOrNull()
            if (match != null) return match
        }
        return null
    }

    internal fun extractPreviousBalanceMatchFromBody(normalizedBody: String): ExtractedBalanceMatch? {
        for (regex in listOf(previousBalanceCurrencyRegex, previousBalanceNoCurrencyRegex)) {
            val match = regex.findAll(normalizedBody)
                .mapNotNull { res ->
                    val isNegative = res.groupValues[1] == "-" || res.groupValues.getOrNull(3) == "-"
                    val mag = parseFlexibleAmount(res.groupValues[2]) ?: return@mapNotNull null
                    val signed = if (isNegative) -mag else mag
                    val rounded = roundTwoDecimals(signed).let {
                        if (kotlin.math.abs(it) < 0.005) 0.0 else it
                    }
                    ExtractedBalanceMatch(rounded, res.range)
                }
                .firstOrNull()
            if (match != null) return match
        }
        return null
    }

    internal fun extractUnsignedCandidateAmountOutsideBalances(normalizedBody: String): Double? {
        val currentBalRange = extractBalanceMatchFromBody(normalizedBody)?.range
        val prevBalRange = extractPreviousBalanceMatchFromBody(normalizedBody)?.range
        val lowerBody = normalizedBody.lowercase(Locale.US)

        for (match in currencyAmountRegex.findAll(normalizedBody)) {
            if (currentBalRange != null && rangesOverlap(match.range, currentBalRange)) continue
            if (prevBalRange != null && rangesOverlap(match.range, prevBalRange)) continue
            if (isInsideBalanceLabel(lowerBody, match.range.first)) continue
            val parsed = parseFlexibleAmount(match.groupValues[1]) ?: continue
            if (parsed > 0.0) return roundTwoDecimals(parsed)
        }
        return null
    }

    fun parseBalanceSnapshot(
        sender: String,
        body: String,
        timestampMillis: Long = System.currentTimeMillis(),
        allowAnySenderForManualTest: Boolean = false
    ): SmsBalanceSnapshot? {
        val trimmedSender = sender.trim().ifBlank { "ALG Poste" }
        val trimmedBody = body.trim()
        if (trimmedBody.isBlank()) return null

        val isKnownPoste = isAlgPosteMessage(trimmedSender, trimmedBody)
        val senderMatches = isKnownPoste ||
            (allowAnySenderForManualTest && (trimmedSender.isNotBlank() || trimmedBody.isNotBlank()))
        if (!senderMatches) return null

        val normalizedBody = normalizeArabicDigits(trimmedBody)
        val lowerBody = normalizedBody.lowercase(Locale.US)
        val extractedBalance = extractBalanceFromBody(normalizedBody) ?: return null

        val txParsed = parseSms(
            sender = trimmedSender,
            body = trimmedBody,
            timestampMillis = timestampMillis,
            allowAnySenderForManualTest = allowAnySenderForManualTest
        )
        val id = txParsed?.id ?: buildSuggestionId(trimmedSender, trimmedBody, timestampMillis)

        return SmsBalanceSnapshot(
            id = id,
            sender = if (isAlgPosteSender(trimmedSender)) trimmedSender else if (isKnownPoste) trimmedSender else "ALG Poste",
            balance = extractedBalance,
            transactionAmount = txParsed?.amount ?: 0.0,
            hasTransaction = txParsed != null,
            isExpense = txParsed?.isExpense ?: true,
            hasExplicitFeeKeyword = explicitFeeKeywords.any { lowerBody.contains(it) },
            timestampMillis = timestampMillis,
            rawBody = trimmedBody
        )
    }

    fun parseSms(
        sender: String,
        body: String,
        timestampMillis: Long = System.currentTimeMillis(),
        allowAnySenderForManualTest: Boolean = false
    ): SmsSuggestionEntry? {
        val trimmedSender = sender.trim().ifBlank { "ALG Poste" }
        val trimmedBody = body.trim()
        if (trimmedBody.isBlank()) return null

        val isKnownPoste = isAlgPosteMessage(trimmedSender, trimmedBody)
        val senderMatches = isKnownPoste ||
            (allowAnySenderForManualTest && (trimmedSender.isNotBlank() || trimmedBody.isNotBlank()))
        if (!senderMatches) return null

        val normalizedBody = normalizeArabicDigits(trimmedBody)
        val lowerBody = normalizedBody.lowercase(Locale.US)

        // Ignore pure OTP / authentication codes that do not contain currency amounts
        val hasCurrencyToken = lowerBody.contains(" da") ||
            lowerBody.endsWith("da") ||
            lowerBody.contains("dzd") ||
            lowerBody.contains("دج") ||
            lowerBody.contains("د.ج") ||
            lowerBody.contains("د ج") ||
            lowerBody.contains("دينار")
        if (!hasCurrencyToken && otpNonTransactionMarkers.any { lowerBody.contains(it) }) {
            return null
        }

        val hasStrongReversalKeyword = strongReversalKeywords.any { lowerBody.contains(it) }
        val hasSoftRefundKeyword = softRefundKeywords.any { lowerBody.contains(it) }
        val hasCreditKeyword = creditKeywords.any { lowerBody.contains(it) } || hasStrongReversalKeyword
        val hasDebitKeyword = debitKeywords.any { lowerBody.contains(it) } ||
            outgoingTransferPhrases.any { lowerBody.contains(it) } ||
            (!hasCreditKeyword && (
                versWordRegex.containsMatchIn(lowerBody) ||
                    arabicOutgoingTransferRegex.containsMatchIn(lowerBody) ||
                    frenchOutgoingTransferRegex.containsMatchIn(lowerBody)
                ))
        val balanceMatch = extractBalanceMatchFromBody(normalizedBody)
        val prevBalanceMatch = extractPreviousBalanceMatchFromBody(normalizedBody)
        val extractedBalance = balanceMatch?.amount
        val isExplicitFee = explicitFeeKeywords.any { lowerBody.contains(it) }

        // 1. Prioritize explicitly signed amounts (e.g. -300.00 DA or +5000.00 DA), ignoring Solde/Balance spans
        var pickedAmount: Double? = null
        var pickedIsExpense: Boolean? = null
        var matchedReason = ""

        val signedMatches = signedAmountRegex.findAll(normalizedBody).toList()
        for (match in signedMatches) {
            if (balanceMatch != null && rangesOverlap(match.range, balanceMatch.range)) continue
            if (prevBalanceMatch != null && rangesOverlap(match.range, prevBalanceMatch.range)) continue
            if (isInsideBalanceLabel(lowerBody, match.range.first)) continue
            val sign = match.groupValues[1]
            val numStr = match.groupValues[2]
            val parsed = parseFlexibleAmount(numStr) ?: continue
            if (parsed <= 0.0) continue

            // Avoid matching dates like "-2026" unless currency present or number looks like an amount
            val hasCurrency = match.groupValues[3].isNotBlank()
            if (!hasCurrency && parsed in 1900.0..2100.0 && !hasDebitKeyword && !hasCreditKeyword) continue

            pickedAmount = parsed
            val balRose = balanceMatch != null && prevBalanceMatch != null &&
                (balanceMatch.amount - prevBalanceMatch.amount) > 0.01
            pickedIsExpense = if ((hasStrongReversalKeyword || hasSoftRefundKeyword) && balRose) {
                false
            } else {
                (sign == "-")
            }
            matchedReason = if (pickedIsExpense == true) "SIGN_MINUS" else "SIGN_PLUS"
            break
        }

        // 2. Fallback to unsigned currency amount (e.g. "300.00 DA") + transaction keyword or balance delta direction
        if (pickedAmount == null) {
            val currencyMatches = currencyAmountRegex.findAll(normalizedBody).toList()
            for (match in currencyMatches) {
                if (balanceMatch != null && rangesOverlap(match.range, balanceMatch.range)) continue
                if (prevBalanceMatch != null && rangesOverlap(match.range, prevBalanceMatch.range)) continue
                if (isInsideBalanceLabel(lowerBody, match.range.first)) continue
                val parsed = parseFlexibleAmount(match.groupValues[1]) ?: continue
                if (parsed <= 0.0) continue

                if (hasStrongReversalKeyword || hasSoftRefundKeyword) {
                    val balDropped = balanceMatch != null && prevBalanceMatch != null &&
                        (balanceMatch.amount - prevBalanceMatch.amount) < -0.01
                    pickedAmount = parsed
                    pickedIsExpense = balDropped
                    matchedReason = if (balDropped) "DEBIT_KEYWORD" else "REVERSAL_CREDIT"
                    break
                } else if (hasDebitKeyword && !hasCreditKeyword) {
                    pickedAmount = parsed
                    pickedIsExpense = true
                    matchedReason = "DEBIT_KEYWORD"
                    break
                } else if (hasCreditKeyword && !hasDebitKeyword) {
                    pickedAmount = parsed
                    pickedIsExpense = false
                    matchedReason = "CREDIT_KEYWORD"
                    break
                } else if (hasDebitKeyword && hasCreditKeyword) {
                    val firstDebitIdx = debitKeywords.mapNotNull { kw ->
                        lowerBody.indexOf(kw).takeIf { it >= 0 }
                    }.minOrNull() ?: Int.MAX_VALUE
                    val firstCreditIdx = creditKeywords.mapNotNull { kw ->
                        lowerBody.indexOf(kw).takeIf { it >= 0 }
                    }.minOrNull() ?: Int.MAX_VALUE
                    pickedAmount = parsed
                    pickedIsExpense = firstDebitIdx <= firstCreditIdx
                    matchedReason = if (pickedIsExpense == true) "DEBIT_KEYWORD" else "CREDIT_KEYWORD"
                    break
                } else if (balanceMatch != null && prevBalanceMatch != null) {
                    val balDelta = balanceMatch.amount - prevBalanceMatch.amount
                    if (kotlin.math.abs(balDelta) >= 0.01) {
                        pickedAmount = parsed
                        pickedIsExpense = balDelta < 0.0
                        matchedReason = if (pickedIsExpense == true) "BALANCE_DECREASE" else "BALANCE_INCREASE"
                        break
                    }
                }
            }
        }

        val finalAmount = pickedAmount ?: return null
        val finalIsExpense = pickedIsExpense ?: return null

        val (category, titleAr, titleEn) = classifyMetadata(lowerBody, finalIsExpense, isExplicitFee)
        val id = buildSuggestionId(trimmedSender, trimmedBody, timestampMillis)

        return SmsSuggestionEntry(
            id = id,
            sender = if (isAlgPosteSender(trimmedSender)) trimmedSender else if (isKnownPoste) trimmedSender else "ALG Poste",
            rawBody = trimmedBody,
            amount = roundTwoDecimals(finalAmount),
            isExpense = finalIsExpense,
            suggestedCategory = category,
            suggestedTitleAr = titleAr,
            suggestedTitleEn = titleEn,
            receivedAtMillis = timestampMillis,
            matchedReason = matchedReason,
            extractedBalance = extractedBalance,
            previousBalance = prevBalanceMatch?.amount,
            hasExplicitFeeKeyword = isExplicitFee
        )
    }

    fun analyzeFailedTransactions(
        snapshots: List<SmsBalanceSnapshot>,
        existingEntries: List<SmsFailedTransactionEntry> = emptyList(),
        dismissedIds: Set<String> = emptySet()
    ): FailedTransactionAnalysisResult =
        AlgPosteSmsAnomalyEngine.analyzeFailedTransactions(snapshots, existingEntries, dismissedIds)

    fun detectTaxAnomalies(
        snapshots: List<SmsBalanceSnapshot>,
        existingAnomalies: List<SmsTaxAnomalyEntry> = emptyList(),
        failedAnalysis: FailedTransactionAnalysisResult = analyzeFailedTransactions(snapshots)
    ): List<SmsTaxAnomalyEntry> =
        AlgPosteSmsAnomalyEngine.detectTaxAnomalies(snapshots, existingAnomalies, failedAnalysis)

    fun detectBalanceOperationSuggestions(
        snapshots: List<SmsBalanceSnapshot>,
        minTimestampMillis: Long = 0L,
        excludedSmsIds: Set<String> = analyzeFailedTransactions(snapshots).excludedSuggestionSmsIds
    ): List<SmsSuggestionEntry> =
        AlgPosteSmsAnomalyEngine.detectBalanceOperationSuggestions(snapshots, minTimestampMillis, excludedSmsIds)

    fun toArchivedEntity(
        sender: String,
        body: String,
        timestampMillis: Long = System.currentTimeMillis(),
        captureSource: String = "INBOX",
        allowAnySenderForManualTest: Boolean = false
    ): ArchivedAlgPosteSmsEntity? {
        val trimmedSender = sender.trim().ifBlank { "ALG Poste" }
        val trimmedBody = body.trim()
        if (trimmedBody.isBlank()) return null

        val isKnownPoste = isAlgPosteMessage(trimmedSender, trimmedBody)
        if (!isKnownPoste && !allowAnySenderForManualTest) return null

        val normalizedBody = normalizeArabicDigits(trimmedBody)
        val lowerBody = normalizedBody.lowercase(Locale.US)
        val parsedTx = parseSms(
            sender = trimmedSender,
            body = trimmedBody,
            timestampMillis = timestampMillis,
            allowAnySenderForManualTest = allowAnySenderForManualTest
        )
        val extractedBalance = parsedTx?.extractedBalance ?: extractBalanceFromBody(normalizedBody)
        val isFeeKeyword = parsedTx?.hasExplicitFeeKeyword ?: hasExplicitFeeKeyword(trimmedBody)
        val isOtpMessage = parsedTx == null &&
            extractedBalance == null &&
            otpNonTransactionMarkers.any { lowerBody.contains(it) }

        val matchedRule = when {
            parsedTx != null && parsedTx.matchedReason.isNotBlank() -> parsedTx.matchedReason
            extractedBalance != null -> "BALANCE_ONLY"
            isOtpMessage -> "OTP_AUTH"
            else -> "UNRECOGNIZED"
        }
        val studyStatus = when {
            parsedTx != null && extractedBalance != null -> "FULL_MATCH"
            parsedTx == null && extractedBalance != null -> "BALANCE_ONLY"
            parsedTx != null -> "AMOUNT_ONLY"
            isOtpMessage -> "OTP_IGNORED"
            else -> "NEEDS_STUDY"
        }

        return ArchivedAlgPosteSmsEntity(
            id = buildSuggestionId(trimmedSender, trimmedBody, timestampMillis),
            sender = if (isAlgPosteSender(trimmedSender) || isKnownPoste) trimmedSender else "ALG Poste",
            rawBody = trimmedBody,
            receivedAtMillis = timestampMillis,
            capturedAtMillis = System.currentTimeMillis(),
            captureSource = captureSource,
            extractedBalance = extractedBalance,
            extractedTxAmount = parsedTx?.amount,
            extractedIsExpense = parsedTx?.isExpense,
            hasExplicitFeeKeyword = isFeeKeyword,
            matchedRule = matchedRule,
            studyStatus = studyStatus
        )
    }

    fun reanalyzeArchivedEntity(existing: ArchivedAlgPosteSmsEntity): ArchivedAlgPosteSmsEntity {
        val refreshed = toArchivedEntity(
            sender = existing.sender,
            body = existing.rawBody,
            timestampMillis = existing.receivedAtMillis,
            captureSource = existing.captureSource,
            allowAnySenderForManualTest = true
        ) ?: return existing
        return existing.copy(
            extractedBalance = refreshed.extractedBalance,
            extractedTxAmount = refreshed.extractedTxAmount,
            extractedIsExpense = refreshed.extractedIsExpense,
            hasExplicitFeeKeyword = refreshed.hasExplicitFeeKeyword,
            matchedRule = refreshed.matchedRule,
            studyStatus = refreshed.studyStatus
        )
    }

    fun reconstructSnapshotsFromArchive(
        archived: List<ArchivedAlgPosteSmsEntity>
    ): List<SmsBalanceSnapshot> {
        if (archived.isEmpty()) return emptyList()
        return archived
            .sortedWith(compareBy<ArchivedAlgPosteSmsEntity> { it.receivedAtMillis }.thenBy { it.id })
            .mapNotNull { entry ->
                parseBalanceSnapshot(
                    sender = entry.sender,
                    body = entry.rawBody,
                    timestampMillis = entry.receivedAtMillis,
                    allowAnySenderForManualTest = true
                )?.copy(id = entry.id)
            }
            .distinctBy { it.id }
            .sortedBy { it.timestampMillis }
    }

    fun buildStudyReport(
        archived: List<ArchivedAlgPosteSmsEntity>,
        caughtTaxes: List<SmsTaxAnomalyEntry>
    ): ArchivedSmsStudyReport {
        val total = archived.size
        val fullCount = archived.count { it.studyStatus == "FULL_MATCH" }
        val balCount = archived.count { it.extractedBalance != null }
        val amtOnlyCount = archived.count { it.studyStatus == "AMOUNT_ONLY" }
        val otpCount = archived.count { it.studyStatus == "OTP_IGNORED" }
        val needsStudyCount = archived.count { it.studyStatus == "NEEDS_STUDY" }
        val nonOtpTotal = (total - otpCount).coerceAtLeast(0)
        val recognizedNonOtp = archived.count {
            it.studyStatus == "FULL_MATCH" ||
                it.studyStatus == "BALANCE_ONLY" ||
                it.studyStatus == "AMOUNT_ONLY"
        }
        val accuracy = if (nonOtpTotal == 0) 100
        else ((recognizedNonOtp * 100.0) / nonOtpTotal).roundToInt().coerceIn(0, 100)

        val validTaxes = caughtTaxes.filter { it.taxAmount > 0.0 && it.taxAmount <= MAX_CAUGHT_TAX_AMOUNT_DZD }
        val feeStats = validTaxes
            .groupBy { roundTwoDecimals(it.taxAmount) }
            .map { (amt, list) -> FeePatternStat(amountDzd = amt, occurrences = list.size) }
            .sortedWith(compareByDescending<FeePatternStat> { it.occurrences }.thenByDescending { it.amountDzd })
            .take(5)

        return ArchivedSmsStudyReport(
            totalArchived = total,
            fullMatchCount = fullCount,
            balanceExtractedCount = balCount,
            amountOnlyCount = amtOnlyCount,
            needsStudyCount = needsStudyCount,
            otpIgnoredCount = otpCount,
            recognitionAccuracyPercent = accuracy,
            learnedFeePatterns = feeStats,
            totalValidCaughtTaxesDzd = roundTwoDecimals(validTaxes.sumOf { it.taxAmount })
        )
    }

    private fun rangesOverlap(a: IntRange, b: IntRange): Boolean =
        AlgPosteSmsPatterns.rangesOverlap(a, b)

    private fun isInsideBalanceLabel(lowerText: String, matchStart: Int): Boolean =
        AlgPosteSmsPatterns.isInsideBalanceLabel(lowerText, matchStart)

    internal fun classifyMetadata(
        lowerBody: String,
        isExpense: Boolean,
        isExplicitFee: Boolean
    ): Triple<String, String, String> =
        AlgPosteSmsPatterns.classifyMetadata(lowerBody, isExpense, isExplicitFee)

    internal fun parseFlexibleAmount(rawNumber: String): Double? =
        AlgPosteSmsPatterns.parseFlexibleAmount(rawNumber)

    internal fun roundTwoDecimals(value: Double): Double =
        AlgPosteSmsPatterns.roundTwoDecimals(value)

    internal fun formatCompactAmount(value: Double): String =
        AlgPosteSmsPatterns.formatCompactAmount(value)

    internal fun normalizeArabicDigits(input: String): String =
        AlgPosteSmsPatterns.normalizeArabicDigits(input)
}
