package com.example

import com.example.data.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlgPosteSmsFailedAndTaxesUnitTest {

  @Test
  fun algPosteSmsAnalyzer_extractsBalance_huntsHiddenTaxes_andRoundTripsSnapshots() {
    assertEquals(23950.0, com.example.sms.AlgPosteSmsAnalyzer.extractBalanceFromBody("Retrait GAB -1000.00 DA le 15/11/2026. Nouveau solde: 23 950,00 DA")!!, 0.01)
    assertEquals(19400.0, com.example.sms.AlgPosteSmsAnalyzer.extractBalanceFromBody("تم خصم -500.00 دج. الرصيد الحالي: 19400.00 دج")!!, 0.01)

    val snap1 = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Virement reçu +1000.00 DA. Nouveau solde: 25000.00 DA", 1_000_000L)!!
    val snap2 = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Paiement TPE -1000.00 DA. Nouveau solde: 23950.00 DA", 2_000_000L)!!
    val snap3 = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Frais tenue de compte -250.00 DA. Solde: 23700.00 DA", 3_000_000L)!!

    val existingRecorded = listOf(
      com.example.sms.SmsTaxAnomalyEntry(id = "tax_fee_${snap3.id}", smsId = snap3.id, taxAmount = 250.0, detectionKind = "EXPLICIT_TAX_FEE", isRecordedAsExpense = true)
    )
    val anomalies = com.example.sms.AlgPosteSmsAnalyzer.detectTaxAnomalies(listOf(snap1, snap2, snap3), existingRecorded)

    val discrepancy = anomalies.firstOrNull { it.smsId == snap2.id }
    assertNotNull("Expected 50 DA discrepancy anomaly to be caught", discrepancy)
    assertEquals(25000.0, discrepancy!!.previousBalance, 0.01)
    assertEquals(24000.0, discrepancy.expectedBalance, 0.01)
    assertEquals(23950.0, discrepancy.actualBalance, 0.01)
    assertEquals(50.0, discrepancy.taxAmount, 0.01)

    val explicitFee = anomalies.firstOrNull { it.smsId == snap3.id }
    assertNotNull("Expected explicit fee anomaly", explicitFee)
    assertEquals(250.0, explicitFee!!.taxAmount, 0.01)
    assertTrue("Should preserve recorded state", explicitFee.isRecordedAsExpense)

    val decodedSnaps = com.example.sms.AlgPosteSmsCodec.parseBalanceHistory(com.example.sms.AlgPosteSmsCodec.encodeBalanceHistory(listOf(snap1, snap2, snap3)))
    assertEquals(3, decodedSnaps.size)
    assertEquals(23950.0, decodedSnaps[1].balance, 0.01)
    assertEquals(anomalies.size, com.example.sms.AlgPosteSmsCodec.parseTaxAnomalies(com.example.sms.AlgPosteSmsCodec.encodeTaxAnomalies(anomalies)).size)
  }

  @Test
  fun algPosteSmsAnalyzer_improvedTaxDetection_comparesWithPreviousBalance_andClearsStaleAnomalies() {
    val prevSnap = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Virement reçu +5 000,00 DA. Nouveau solde: 25 000,00 DA", 10_000_000L)!!
    val neutralOpSnap = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "ALG Poste: Opération 2 000,00 DA. Nouveau solde: 22 950,00 DA", 10_100_000L)!!

    val caught = com.example.sms.AlgPosteSmsAnalyzer.detectTaxAnomalies(listOf(prevSnap, neutralOpSnap)).firstOrNull { it.smsId == neutralOpSnap.id }
    assertNotNull("Expected unsigned operation discrepancy of 50 DA to be caught", caught)
    assertEquals(25000.0, caught!!.previousBalance, 0.01)
    assertEquals(2000.0, caught.transactionAmount, 0.01)
    assertTrue(caught.isExpense)
    assertEquals(23000.0, caught.expectedBalance, 0.01)
    assertEquals(22950.0, caught.actualBalance, 0.01)
    assertEquals(50.0, caught.taxAmount, 0.01)
    assertTrue(caught.explanationEn.contains("25,000"))
    assertTrue(caught.explanationEn.contains("2,000"))
    assertTrue(caught.explanationEn.contains("22,950"))
    assertTrue(caught.explanationEn.contains("50"))

    val inlinePrevSnap = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Ancien solde: 10 000,00 DA. Retrait 1 000,00 DA. Nouveau solde: 8 970,00 DA", 20_000_000L)!!
    assertEquals(8970.0, inlinePrevSnap.balance, 0.01)
    val inlineAnomaly = com.example.sms.AlgPosteSmsAnalyzer.detectTaxAnomalies(listOf(inlinePrevSnap)).firstOrNull { it.smsId == inlinePrevSnap.id }
    assertNotNull("Expected inline Ancien solde discrepancy to be caught", inlineAnomaly)
    assertEquals(30.0, inlineAnomaly!!.taxAmount, 0.01)

    val cleanOpSnap = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Retrait GAB -2 000,00 DA. Nouveau solde: 23 000,00 DA", 10_100_000L)!!.copy(id = neutralOpSnap.id)
    val staleUnrecorded = caught.copy(isRecordedAsExpense = false)
    val externalRecorded = com.example.sms.SmsTaxAnomalyEntry(id = "tax_diff_old_recorded", smsId = "old_recorded_sms", taxAmount = 75.0, detectionKind = "BALANCE_DISCREPANCY", detectedAtMillis = 5_000_000L, isRecordedAsExpense = true)
    val refreshed = com.example.sms.AlgPosteSmsAnalyzer.detectTaxAnomalies(listOf(prevSnap, cleanOpSnap), listOf(staleUnrecorded, externalRecorded))
    assertFalse("Stale unrecorded anomaly should be cleared once balance matches", refreshed.any { it.id == staleUnrecorded.id })
    assertTrue("Already recorded historical anomaly must be preserved", refreshed.any { it.id == externalRecorded.id && it.isRecordedAsExpense })

    val baseSnap = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Nouveau solde: 20 000,00 DA", 30_000_000L)!!
    val feePlusDiscrepancySnap = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Frais de gestion -200,00 DA. Nouveau solde: 19 750,00 DA", 30_100_000L)!!
    val bothAnomalies = com.example.sms.AlgPosteSmsAnalyzer.detectTaxAnomalies(listOf(baseSnap, feePlusDiscrepancySnap))
    assertEquals(50.0, bothAnomalies.first { it.id == "tax_diff_${feePlusDiscrepancySnap.id}" }.taxAmount, 0.01)
    assertEquals(200.0, bothAnomalies.first { it.id == "tax_fee_${feePlusDiscrepancySnap.id}" }.taxAmount, 0.01)
  }

  @Test
  fun algPosteSmsAnalyzer_caughtTax_ignoresAmountsExceeding1000Dzd() {
    val snap0 = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Nouveau solde: 50 000,00 DA", 1_000_000L)!!
    val snapLargeDiff = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Retrait GAB -1 000,00 DA. Nouveau solde: 47 500,00 DA", 2_000_000L)!!
    val snapBoundaryDiff = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Retrait GAB -2 000,00 DA. Nouveau solde: 44 500,00 DA", 3_000_000L)!!
    val snapJustOver = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Retrait GAB -1 000,00 DA. Nouveau solde: 42 499,99 DA", 4_000_000L)!!
    val snapLargeExplicitFee = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Frais annuels -1 250,00 DA. Nouveau solde: 41 249,99 DA", 5_000_000L)!!
    val snapSmallTax = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Paiement TPE -500,00 DA. Nouveau solde: 40 719,99 DA", 6_000_000L)!!

    val caught = com.example.sms.AlgPosteSmsAnalyzer.detectTaxAnomalies(
      listOf(snap0, snapLargeDiff, snapBoundaryDiff, snapJustOver, snapLargeExplicitFee, snapSmallTax)
    )
    assertFalse(caught.any { it.smsId == snapLargeDiff.id })
    assertTrue(caught.any { it.smsId == snapBoundaryDiff.id && kotlin.math.abs(it.taxAmount - 1000.0) < 0.01 })
    assertFalse(caught.any { it.smsId == snapJustOver.id })
    assertFalse(caught.any { it.smsId == snapLargeExplicitFee.id })
    assertTrue(caught.any { it.smsId == snapSmallTax.id && kotlin.math.abs(it.taxAmount - 30.0) < 0.01 })

    val staleOver = com.example.sms.SmsTaxAnomalyEntry(id = "tax_diff_stale_over", smsId = "s_over", taxAmount = 2500.0, isRecordedAsExpense = false)
    val validTax = caught.first { it.smsId == snapSmallTax.id }
    val filteredParsed = com.example.sms.AlgPosteSmsCodec.parseTaxAnomalies(com.example.sms.AlgPosteSmsCodec.encodeTaxAnomalies(listOf(staleOver, validTax)))
    assertFalse(filteredParsed.any { it.id == staleOver.id })
    assertTrue(filteredParsed.any { it.id == validTax.id })
  }

  @Test
  fun algPosteSmsAnalyzer_computesCurrentYearTaxesSinceJanFirst() {
    val utc = java.util.TimeZone.getTimeZone("UTC")
    fun utcMillis(year: Int, month: Int, day: Int) = java.util.Calendar.getInstance(utc).apply {
      clear(); set(year, month, day, 12, 0, 0); set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis

    val taxes = listOf(
      com.example.sms.SmsTaxAnomalyEntry(id = "t_old", taxAmount = 500.0, detectedAtMillis = utcMillis(2025, java.util.Calendar.DECEMBER, 31), isRecordedAsExpense = true),
      com.example.sms.SmsTaxAnomalyEntry(id = "t_jan", taxAmount = 30.0, detectedAtMillis = utcMillis(2026, java.util.Calendar.JANUARY, 1), isRecordedAsExpense = true),
      com.example.sms.SmsTaxAnomalyEntry(id = "t_nov", taxAmount = 120.5, detectedAtMillis = utcMillis(2026, java.util.Calendar.NOVEMBER, 19), isRecordedAsExpense = false)
    )
    val summary = com.example.sms.AlgPosteSmsAnalyzer.computeAnnualTaxesSummary(taxes, utcMillis(2026, java.util.Calendar.NOVEMBER, 19), utc)
    assertEquals(2026, summary.year)
    assertEquals("1.1.2026", summary.referenceStartDateLabel)
    assertEquals(2, summary.yearTaxCount)
    assertEquals(150.5, summary.totalYearTaxesDzd, 0.01)
    assertEquals(30.0, summary.recordedYearTaxesDzd, 0.01)
    assertEquals(120.5, summary.unrecordedYearTaxesDzd, 0.01)
  }

  @Test
  fun autoAddTaxes_deduplicatesLoggedRefTagsAndLegacyEntries_withoutDuplicates() {
    val t1 = 1_763_500_000_000L
    val t2 = 1_763_500_100_000L
    val t3 = 1_763_500_200_000L
    val t4 = 1_763_500_300_000L

    val anomalies = listOf(
      com.example.sms.SmsTaxAnomalyEntry(id = "tax_flagged", taxAmount = 30.0, detectedAtMillis = t1, isRecordedAsExpense = true),
      com.example.sms.SmsTaxAnomalyEntry(id = "tax_ref_logged", taxAmount = 50.0, detectedAtMillis = t2, isRecordedAsExpense = false),
      com.example.sms.SmsTaxAnomalyEntry(id = "tax_legacy_logged", taxAmount = 120.0, detectedAtMillis = t3, isRecordedAsExpense = false),
      com.example.sms.SmsTaxAnomalyEntry(id = "tax_unlogged_valid", taxAmount = 75.5, detectedAtMillis = t4, isRecordedAsExpense = false),
      com.example.sms.SmsTaxAnomalyEntry(id = "tax_unlogged_valid", taxAmount = 75.5, detectedAtMillis = t4, isRecordedAsExpense = false),
      com.example.sms.SmsTaxAnomalyEntry(id = "tax_over_cap", taxAmount = 1500.0, detectedAtMillis = t4 + 10_000L, isRecordedAsExpense = false)
    )
    val existingTransactions = listOf(
      com.example.data.TransactionEntity(id = 1, title = "SMS Fee", amount = 50.0, type = TransactionType.EXPENSE, category = "taxes_fees", note = "Auto fee [tax_ref:tax_ref_logged]", dateMillis = t2 + 20_000L),
      com.example.data.TransactionEntity(id = 2, title = "Legacy Fee", amount = 120.0, type = TransactionType.EXPENSE, category = "taxes_fees", note = "BaridiMob deduction", dateMillis = t3 + 1_500L)
    )
    val unlogged = com.example.viewmodel.findUnloggedTaxAnomaliesForExpenses(anomalies, existingTransactions)
    assertEquals(1, unlogged.size)
    assertEquals("tax_unlogged_valid", unlogged[0].id)
    assertEquals(75.5, unlogged[0].taxAmount, 0.001)
  }

  @Test
  fun autoAddTaxes_defaultsOffAndStrictlySkipsPastTaxesWhenBaselineProvided() {
    val defaults = com.example.data.UserSettings()
    assertEquals(false, defaults.autoAddTaxesEnabled)
    assertEquals(0L, defaults.autoAddTaxesBaselineMillis)

    val baseline = 1_765_000_000_000L
    val eligible = com.example.viewmodel.findUnloggedTaxAnomaliesForExpenses(
      anomalies = listOf(
        com.example.sms.SmsTaxAnomalyEntry(id = "tax_past", taxAmount = 35.0, detectedAtMillis = baseline - 60_000L, isRecordedAsExpense = false),
        com.example.sms.SmsTaxAnomalyEntry(id = "tax_future_boundary", taxAmount = 40.0, detectedAtMillis = baseline, isRecordedAsExpense = false),
        com.example.sms.SmsTaxAnomalyEntry(id = "tax_future_later", taxAmount = 85.0, detectedAtMillis = baseline + 120_000L, isRecordedAsExpense = false)
      ),
      existingTransactions = emptyList(),
      minTimestampMillis = baseline
    )
    assertEquals(listOf("tax_future_boundary", "tax_future_later"), eligible.map { it.id })
  }

  @Test
  fun algPosteSmsAnalyzer_failedTransactions_detectsSilentNextSmsReversal_andExcludesFromSuggestions() {
    val s0 = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Virement reçu +10 000,00 DA. Nouveau solde: 30 000,00 DA", 10_000_000L)!!
    val s1FailedDebit = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("BaridiMob", "Transfert de 5 000,00 DA vers le compte RIP 00799999001234567890. Nouveau solde: 25 000,00 DA", 10_060_000L)!!
    val s2NextRealDebit = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Paiement TPE -1 000,00 DA. Nouveau solde: 29 000,00 DA", 10_300_000L)!!

    val snapshots = listOf(s0, s1FailedDebit, s2NextRealDebit)
    val failedAnalysis = com.example.sms.AlgPosteSmsAnalyzer.analyzeFailedTransactions(snapshots)
    assertEquals(1, failedAnalysis.failedTransactions.size)
    val entry = failedAnalysis.failedTransactions[0]
    assertEquals("SILENT_BALANCE_JUMP", entry.detectionKind)
    assertEquals(s1FailedDebit.id, entry.failedDebitSmsId)
    assertEquals(s2NextRealDebit.id, entry.recoverySmsId)
    assertEquals(5000.0, entry.debitAmount, 0.01)
    assertEquals(5000.0, entry.recoveredAmount, 0.01)
    assertEquals(24000.0, entry.expectedBalanceBeforeRecovery, 0.01)
    assertEquals(29000.0, entry.actualBalanceAtRecovery, 0.01)
    assertTrue(entry.confidencePercent >= 90)

    val suggestions = com.example.sms.AlgPosteSmsAnalyzer.detectBalanceOperationSuggestions(snapshots = snapshots, excludedSmsIds = failedAnalysis.excludedSuggestionSmsIds)
    assertFalse(suggestions.any { it.id == s1FailedDebit.id })
    assertTrue(suggestions.any { it.id == s2NextRealDebit.id && it.isExpense && kotlin.math.abs(it.amount - 1000.0) < 0.01 })
    assertTrue(com.example.sms.AlgPosteSmsAnalyzer.detectTaxAnomalies(snapshots, failedAnalysis = failedAnalysis).isEmpty())
  }

  @Test
  fun algPosteSmsAnalyzer_failedTransactions_excludesBalanceOnlySilentRecoveryFromFakeIncome() {
    val s0 = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Nouveau solde: 30 000,00 DA", 20_000_000L)!!
    val s1FailedWithdraw = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Retrait GAB -5 000,00 DA. Nouveau solde: 25 000,00 DA", 20_100_000L)!!
    val s2BalanceOnlyRecovery = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Nouveau solde: 30 000,00 DA", 20_500_000L)!!

    val snapshots = listOf(s0, s1FailedWithdraw, s2BalanceOnlyRecovery)
    val failedAnalysis = com.example.sms.AlgPosteSmsAnalyzer.analyzeFailedTransactions(snapshots)
    assertEquals(1, failedAnalysis.failedTransactions.size)
    assertEquals(5000.0, failedAnalysis.failedTransactions[0].recoveredAmount, 0.01)
    assertTrue(com.example.sms.AlgPosteSmsAnalyzer.detectBalanceOperationSuggestions(snapshots = snapshots, excludedSmsIds = failedAnalysis.excludedSuggestionSmsIds).isEmpty())
  }

  @Test
  fun algPosteSmsAnalyzer_failedTransactions_handlesFeesOnFailedDebitAndFeesOnRecoverySms() {
    val s0 = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Nouveau solde: 30 000,00 DA", 30_000_000L)!!
    val s1DebitWithFee = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("BaridiMob", "Transfert de 5 000,00 DA vers le compte RIP 00799999001234567890. Nouveau solde: 24 970,00 DA", 30_100_000L)!!
    val s2PrincipalReturnedWithNewFee = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("BaridiMob", "Paiement TPE -1 000,00 DA. Nouveau solde: 28 950,00 DA", 30_300_000L)!!

    val snapsA = listOf(s0, s1DebitWithFee, s2PrincipalReturnedWithNewFee)
    val failedA = com.example.sms.AlgPosteSmsAnalyzer.analyzeFailedTransactions(snapsA)
    assertEquals(1, failedA.failedTransactions.size)
    assertEquals("FAILED_WITH_FEE_KEPT", failedA.failedTransactions[0].detectionKind)
    assertEquals(5000.0, failedA.failedTransactions[0].recoveredAmount, 0.01)
    assertEquals(30.0, failedA.failedTransactions[0].unrefundedFeeAmount, 0.01)

    val taxesA = com.example.sms.AlgPosteSmsAnalyzer.detectTaxAnomalies(snapsA, failedAnalysis = failedA)
    assertTrue(taxesA.any { it.smsId == s1DebitWithFee.id && kotlin.math.abs(it.taxAmount - 30.0) < 0.01 })
    assertTrue(taxesA.any { it.smsId == s2PrincipalReturnedWithNewFee.id && kotlin.math.abs(it.taxAmount - 20.0) < 0.01 })

    val s2FullRefund = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("BaridiMob", "Paiement TPE -1 000,00 DA. Nouveau solde: 29 000,00 DA", 30_300_000L)!!
    val snapsB = listOf(s0, s1DebitWithFee, s2FullRefund)
    val failedB = com.example.sms.AlgPosteSmsAnalyzer.analyzeFailedTransactions(snapsB)
    assertEquals(1, failedB.failedTransactions.size)
    assertEquals(5030.0, failedB.failedTransactions[0].recoveredAmount, 0.01)
    assertEquals(0.0, failedB.failedTransactions[0].unrefundedFeeAmount, 0.01)
    assertFalse(com.example.sms.AlgPosteSmsAnalyzer.detectTaxAnomalies(snapsB, failedAnalysis = failedB).any { it.smsId == s1DebitWithFee.id })
  }

  @Test
  fun algPosteSmsAnalyzer_failedTransactions_detectsExplicitCancellationAndCodecRoundTrips() {
    val s0 = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Nouveau solde: 40 000,00 DA", 40_000_000L)!!
    val s1Debit = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("BaridiMob", "Retrait GAB -4 000,00 DA. Nouveau solde: 36 000,00 DA", 40_100_000L)!!
    val s2ExplicitCancel = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("BaridiMob", "Annulation opération de 4 000,00 DA — remboursement effectué. Nouveau solde: 40 000,00 DA", 40_250_000L)!!
    val s3ImmediateFail = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("BaridiMob", "Échec opération de paiement 1 500,00 DA. Nouveau solde: 40 000,00 DA", 40_400_000L)!!

    val snaps = listOf(s0, s1Debit, s2ExplicitCancel, s3ImmediateFail)
    val failedAnalysis = com.example.sms.AlgPosteSmsAnalyzer.analyzeFailedTransactions(snaps)
    assertEquals(2, failedAnalysis.failedTransactions.size)
    assertTrue(failedAnalysis.failedTransactions.any { it.detectionKind == "EXPLICIT_REFUND_REVERSAL" && kotlin.math.abs(it.recoveredAmount - 4000.0) < 0.01 })
    assertTrue(failedAnalysis.failedTransactions.any { it.detectionKind == "EXPLICIT_FAILED_NO_DEDUCTION" })
    assertTrue(com.example.sms.AlgPosteSmsAnalyzer.detectBalanceOperationSuggestions(snapshots = snaps, excludedSmsIds = failedAnalysis.excludedSuggestionSmsIds).isEmpty())

    val decoded = com.example.sms.AlgPosteSmsCodec.parseFailedTransactions(com.example.sms.AlgPosteSmsCodec.encodeFailedTransactions(failedAnalysis.failedTransactions))
    assertEquals(failedAnalysis.failedTransactions.map { it.id }.toSet(), decoded.map { it.id }.toSet())
  }

  @Test
  fun algPosteSmsAnalyzer_failedTransactions_detectsTwoDebitBatchSilentRecovery() {
    val s0 = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Nouveau solde: 50 000,00 DA", 50_000_000L)!!
    val s1FailA = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("BaridiMob", "Transfert de 2 000,00 DA vers le compte RIP 00799999001234567890. Nouveau solde: 48 000,00 DA", 50_100_000L)!!
    val s2FailB = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("BaridiMob", "Transfert de 3 000,00 DA vers le compte RIP 00799999001234567890. Nouveau solde: 45 000,00 DA", 50_200_000L)!!
    val s3NextPurchase = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("BaridiMob", "Paiement TPE -500,00 DA. Nouveau solde: 49 500,00 DA", 50_400_000L)!!

    val snaps = listOf(s0, s1FailA, s2FailB, s3NextPurchase)
    val failedAnalysis = com.example.sms.AlgPosteSmsAnalyzer.analyzeFailedTransactions(snaps)
    assertEquals(2, failedAnalysis.failedTransactions.size)
    assertTrue(failedAnalysis.failedTransactions.all { it.detectionKind == "MULTI_DEBIT_RECOVERY" })
    assertTrue(s1FailA.id in failedAnalysis.excludedSuggestionSmsIds)
    assertTrue(s2FailB.id in failedAnalysis.excludedSuggestionSmsIds)

    val suggestions = com.example.sms.AlgPosteSmsAnalyzer.detectBalanceOperationSuggestions(snapshots = snaps, excludedSmsIds = failedAnalysis.excludedSuggestionSmsIds)
    assertEquals(1, suggestions.size)
    assertEquals(s3NextPurchase.id, suggestions[0].id)
    assertEquals(500.0, suggestions[0].amount, 0.01)
  }
}
