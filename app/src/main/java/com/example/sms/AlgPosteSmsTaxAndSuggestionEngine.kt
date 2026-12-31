package com.example.sms

import java.util.Locale

internal object AlgPosteSmsTaxAndSuggestionEngine {

    /**
     * Analyzes chronological ALG Poste / BaridiMob balance snapshots to detect tax anomalies.
     */
    fun detectTaxAnomalies(
        snapshots: List<SmsBalanceSnapshot>,
        existingAnomalies: List<SmsTaxAnomalyEntry> = emptyList(),
        failedAnalysis: FailedTransactionAnalysisResult = AlgPosteSmsAnomalyEngine.analyzeFailedTransactions(snapshots)
    ): List<SmsTaxAnomalyEntry> {
        if (snapshots.isEmpty()) return existingAnomalies

        val maxTax = AlgPosteSmsAnalyzer.MAX_CAUGHT_TAX_AMOUNT_DZD
        val ordered = snapshots
            .distinctBy { it.id }
            .sortedWith(compareBy<SmsBalanceSnapshot> { it.timestampMillis }.thenBy { it.id })
        val evaluatedSmsIds = ordered.map { it.id }.toSet()
        val existingById = existingAnomalies.associateBy { it.id }
        val resultMap = LinkedHashMap<String, SmsTaxAnomalyEntry>()
        existingAnomalies
            .filter {
                (it.smsId !in evaluatedSmsIds && it.taxAmount <= maxTax) ||
                    it.isRecordedAsExpense
            }
            .forEach { resultMap[it.id] = it }

        for (i in ordered.indices) {
            val curr = ordered[i]
            if (curr.id in failedAnalysis.voidedTaxDebitSmsIds ||
                curr.id in failedAnalysis.reversalRecoverySmsIds
            ) continue

            val prev = if (i > 0) ordered[i - 1] else null

            val inlinePrevBalance = if (prev == null && curr.rawBody.isNotBlank()) {
                AlgPosteSmsAnalyzer.extractPreviousBalanceMatchFromBody(
                    AlgPosteSmsAnalyzer.normalizeArabicDigits(curr.rawBody)
                )?.amount
            } else null

            val rawPrevBalance = prev?.balance ?: inlinePrevBalance
            val referencePrevBalance = failedAnalysis.adjustedPrevBalanceByRecoverySmsId[curr.id] ?: rawPrevBalance

            val resolvedOp = AlgPosteSmsAnomalyEngine.resolveEffectiveOperation(curr, rawPrevBalance)
            val effectiveHasTx = resolvedOp.hasTx
            val effectiveTxAmount = resolvedOp.txAmount
            val effectiveIsExpense = resolvedOp.isExpense

            if (referencePrevBalance != null) {
                val expectedBalance = AlgPosteSmsAnalyzer.roundTwoDecimals(
                    if (effectiveHasTx) {
                        if (effectiveIsExpense) referencePrevBalance - effectiveTxAmount
                        else referencePrevBalance + effectiveTxAmount
                    } else {
                        referencePrevBalance
                    }
                )
                val discrepancy = AlgPosteSmsAnalyzer.roundTwoDecimals(expectedBalance - curr.balance)

                if (discrepancy >= 0.01 && discrepancy <= maxTax) {
                    val anomalyId = "tax_diff_${curr.id}"
                    val alreadyRecorded = existingById[anomalyId]?.isRecordedAsExpense == true
                    val isLikelyFee = curr.hasExplicitFeeKeyword ||
                        !effectiveHasTx ||
                        discrepancy <= maxOf(500.0, effectiveTxAmount * 0.25)

                    val txFmt = AlgPosteSmsAnalyzer.formatCompactAmount(effectiveTxAmount)
                    val prevFmt = AlgPosteSmsAnalyzer.formatCompactAmount(referencePrevBalance)
                    val expFmt = AlgPosteSmsAnalyzer.formatCompactAmount(expectedBalance)
                    val curFmt = AlgPosteSmsAnalyzer.formatCompactAmount(curr.balance)
                    val diffFmt = AlgPosteSmsAnalyzer.formatCompactAmount(discrepancy)

                    val signStr = if (effectiveHasTx) {
                        if (effectiveIsExpense) " − المسحوب $txFmt"
                        else " + المضاف $txFmt"
                    } else ""
                    val signStrEn = if (effectiveHasTx) {
                        if (effectiveIsExpense) " − Withdrawn $txFmt"
                        else " + Credited $txFmt"
                    } else ""

                    val titleAr = when {
                        !effectiveHasTx -> "فارق رصيد / اقتطاع ضرائب مقارنة بالرسالة السابقة"
                        isLikelyFee -> "رصد ضريبة / عمولة مقتطعة بين الرسالتين"
                        else -> "فارق رصيد / خصم إضافي مكتشف"
                    }
                    val titleEn = when {
                        !effectiveHasTx -> "Tax / Deduction vs Previous SMS Balance"
                        isLikelyFee -> "Hidden Bank Fee / Tax Caught Between SMS"
                        else -> "Balance Discrepancy / Deduction Caught"
                    }
                    val explanationAr = if (effectiveHasTx) {
                        "الرصيد السابق $prevFmt$signStr = المتوقع $expFmt • الجديد الحالي $curFmt ⟵ الفرق (ضريبة): $diffFmt دج"
                    } else {
                        "الرصيد الجديد السابق $prevFmt • الرصيد الجديد الحالي $curFmt ⟵ الفرق المقتطع: $diffFmt دج"
                    }
                    val explanationEn = if (effectiveHasTx) {
                        "Prev New $prevFmt$signStrEn = Expected $expFmt • Current New $curFmt ⟵ Difference (Tax): $diffFmt DA"
                    } else {
                        "Prev New $prevFmt • Current New $curFmt ⟵ Caught Difference: $diffFmt DA"
                    }

                    resultMap[anomalyId] = SmsTaxAnomalyEntry(
                        id = anomalyId,
                        smsId = curr.id,
                        previousBalance = referencePrevBalance,
                        transactionAmount = if (effectiveHasTx) effectiveTxAmount else 0.0,
                        isExpense = effectiveIsExpense,
                        expectedBalance = expectedBalance,
                        actualBalance = curr.balance,
                        taxAmount = discrepancy,
                        detectionKind = "BALANCE_DISCREPANCY",
                        detectedAtMillis = curr.timestampMillis,
                        titleAr = titleAr,
                        titleEn = titleEn,
                        explanationAr = explanationAr,
                        explanationEn = explanationEn,
                        rawBody = curr.rawBody,
                        isRecordedAsExpense = alreadyRecorded
                    )
                }
            }

            // Explicit standalone fee/tax message (e.g. Frais de tenue de compte -250 DA)
            if (curr.hasExplicitFeeKeyword &&
                effectiveHasTx &&
                effectiveIsExpense &&
                effectiveTxAmount > 0.0 &&
                effectiveTxAmount <= maxTax
            ) {
                val anomalyId = "tax_fee_${curr.id}"
                val alreadyRecorded = existingById[anomalyId]?.isRecordedAsExpense == true
                val txFmt = AlgPosteSmsAnalyzer.formatCompactAmount(effectiveTxAmount)
                val curFmt = AlgPosteSmsAnalyzer.formatCompactAmount(curr.balance)
                resultMap[anomalyId] = SmsTaxAnomalyEntry(
                    id = anomalyId,
                    smsId = curr.id,
                    previousBalance = referencePrevBalance ?: AlgPosteSmsAnalyzer.roundTwoDecimals(curr.balance + effectiveTxAmount),
                    transactionAmount = effectiveTxAmount,
                    isExpense = true,
                    expectedBalance = curr.balance,
                    actualBalance = curr.balance,
                    taxAmount = effectiveTxAmount,
                    detectionKind = "EXPLICIT_TAX_FEE",
                    detectedAtMillis = curr.timestampMillis,
                    titleAr = "رسوم / ضريبة صريحة من بريد الجزائر",
                    titleEn = "Explicit ALG Poste Fee / Tax",
                    explanationAr = "اقتطاع مباشر مصنف كرسوم أو ضريبة بقيمة $txFmt دج (الرصيد الحالي: $curFmt دج)",
                    explanationEn = "Direct fee/tax debit detected for $txFmt DA (Current balance: $curFmt DA)",
                    rawBody = curr.rawBody,
                    isRecordedAsExpense = alreadyRecorded
                )
            }
        }

        return resultMap.values
            .sortedByDescending { it.detectedAtMillis }
    }

    /**
     * Detects Income (+) or Outcome (-) operation suggestions whenever Alg Post Balance changes.
     */
    fun detectBalanceOperationSuggestions(
        snapshots: List<SmsBalanceSnapshot>,
        minTimestampMillis: Long = 0L,
        excludedSmsIds: Set<String> = AlgPosteSmsAnomalyEngine.analyzeFailedTransactions(snapshots).excludedSuggestionSmsIds
    ): List<SmsSuggestionEntry> {
        if (snapshots.isEmpty()) return emptyList()

        val ordered = snapshots
            .distinctBy { it.id }
            .sortedWith(compareBy<SmsBalanceSnapshot> { it.timestampMillis }.thenBy { it.id })

        val results = mutableListOf<SmsSuggestionEntry>()
        for (i in ordered.indices) {
            val curr = ordered[i]
            val prev = if (i > 0) ordered[i - 1] else null
            val inlinePrev = if (prev == null && curr.rawBody.isNotBlank()) {
                AlgPosteSmsAnalyzer.extractPreviousBalanceMatchFromBody(
                    AlgPosteSmsAnalyzer.normalizeArabicDigits(curr.rawBody)
                )?.amount
            } else null
            val refPrevBalance = prev?.balance ?: inlinePrev

            if (minTimestampMillis > 0L && curr.timestampMillis <= minTimestampMillis) {
                continue
            }
            if (curr.id in excludedSmsIds) {
                continue
            }

            val explicitParsed = if (curr.rawBody.isNotBlank()) {
                AlgPosteSmsAnalyzer.parseSms(
                    sender = curr.sender,
                    body = curr.rawBody,
                    timestampMillis = curr.timestampMillis,
                    allowAnySenderForManualTest = true
                )
            } else null

            if (explicitParsed != null) {
                var resolved = explicitParsed
                if (refPrevBalance != null &&
                    explicitParsed.matchedReason != "SIGN_MINUS" &&
                    explicitParsed.matchedReason != "SIGN_PLUS"
                ) {
                    val balDelta = AlgPosteSmsAnalyzer.roundTwoDecimals(curr.balance - refPrevBalance)
                    val shouldBeExpense = when {
                        balDelta < -0.01 && kotlin.math.abs(balDelta) >= explicitParsed.amount * 0.5 -> true
                        balDelta > 0.01 && balDelta >= explicitParsed.amount * 0.5 -> false
                        else -> explicitParsed.isExpense
                    }
                    if (shouldBeExpense != explicitParsed.isExpense) {
                        val lower = AlgPosteSmsAnalyzer.normalizeArabicDigits(curr.rawBody).lowercase(Locale.US)
                        val (cat, titleAr, titleEn) = AlgPosteSmsAnalyzer.classifyMetadata(
                            lower,
                            shouldBeExpense,
                            explicitParsed.hasExplicitFeeKeyword
                        )
                        resolved = explicitParsed.copy(
                            isExpense = shouldBeExpense,
                            suggestedCategory = cat,
                            suggestedTitleAr = titleAr,
                            suggestedTitleEn = titleEn,
                            matchedReason = if (shouldBeExpense) "BALANCE_DECREASE" else "BALANCE_INCREASE"
                        )
                    }
                }
                results.add(
                    resolved.copy(
                        extractedBalance = resolved.extractedBalance ?: curr.balance,
                        previousBalance = refPrevBalance ?: resolved.previousBalance
                    )
                )
                continue
            }

            if (refPrevBalance != null) {
                val delta = AlgPosteSmsAnalyzer.roundTwoDecimals(curr.balance - refPrevBalance)
                if (kotlin.math.abs(delta) >= 0.01) {
                    val isOutcome = delta < 0.0
                    val candidateAmt = if (curr.rawBody.isNotBlank()) {
                        AlgPosteSmsAnalyzer.extractUnsignedCandidateAmountOutsideBalances(
                            AlgPosteSmsAnalyzer.normalizeArabicDigits(curr.rawBody)
                        )
                    } else null
                    val finalAmt = candidateAmt?.takeIf { it > 0.0 }
                        ?: AlgPosteSmsAnalyzer.roundTwoDecimals(kotlin.math.abs(delta))
                    val lower = AlgPosteSmsAnalyzer.normalizeArabicDigits(curr.rawBody).lowercase(Locale.US)
                    val (cat, titleAr, titleEn) = if (candidateAmt != null) {
                        AlgPosteSmsAnalyzer.classifyMetadata(lower, isOutcome, curr.hasExplicitFeeKeyword)
                    } else {
                        Triple(
                            if (isOutcome) "other" else "transfer",
                            if (isOutcome) "سحب / عملية خصم في بريد الجزائر" else "دخول رصيد / إيداع في بريد الجزائر",
                            if (isOutcome) "Alg Post Balance Withdrawal" else "Alg Post Balance Income"
                        )
                    }
                    results.add(
                        SmsSuggestionEntry(
                            id = if (candidateAmt != null) curr.id else "bal_op_${curr.id}",
                            sender = curr.sender.ifBlank { "ALG Poste" },
                            rawBody = curr.rawBody,
                            amount = finalAmt,
                            isExpense = isOutcome,
                            suggestedCategory = cat,
                            suggestedTitleAr = titleAr,
                            suggestedTitleEn = titleEn,
                            receivedAtMillis = curr.timestampMillis,
                            matchedReason = if (isOutcome) "BALANCE_DELTA_EXPENSE" else "BALANCE_DELTA_INCOME",
                            extractedBalance = curr.balance,
                            previousBalance = refPrevBalance,
                            hasExplicitFeeKeyword = curr.hasExplicitFeeKeyword
                        )
                    )
                }
            }
        }
        return results.sortedByDescending { it.receivedAtMillis }
    }
}
