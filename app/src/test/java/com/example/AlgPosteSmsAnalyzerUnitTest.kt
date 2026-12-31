package com.example

import com.example.data.TransactionType
import com.example.data.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlgPosteSmsAnalyzerUnitTest {

  @Test
  fun algPosteSmsAnalyzer_parsesExpenseIncomeAndIgnoresBalanceOrOtp() {
    val debitSms = com.example.sms.AlgPosteSmsAnalyzer.parseSms(
      sender = "ALG Poste",
      body = "Retrait GAB -300.00 DA le 14/11/2026. Solde: 24500.00 DA",
      timestampMillis = 1_763_120_000_000L
    )
    assertNotNull(debitSms)
    assertEquals(true, debitSms!!.isExpense)
    assertEquals(TransactionType.EXPENSE, debitSms.transactionType)
    assertEquals(300.0, debitSms.amount, 0.01)

    val creditSms = com.example.sms.AlgPosteSmsAnalyzer.parseSms(
      sender = "BaridiMob",
      body = "Virement reçu +15 000,00 DA. Nouveau solde: 39500.00 DA",
      timestampMillis = 1_763_120_120_000L
    )
    assertNotNull(creditSms)
    assertEquals(false, creditSms!!.isExpense)
    assertEquals(TransactionType.INCOME, creditSms.transactionType)
    assertEquals(15000.0, creditSms.amount, 0.01)

    val arabicDebitSms = com.example.sms.AlgPosteSmsAnalyzer.parseSms(
      sender = "ALG Poste",
      body = "تم سحب -٣٠٠.٠٠ دج من حسابك",
      timestampMillis = 1_763_120_240_000L
    )
    assertNotNull(arabicDebitSms)
    assertTrue(arabicDebitSms!!.isExpense)
    assertEquals(300.0, arabicDebitSms.amount, 0.01)

    assertNull(
      com.example.sms.AlgPosteSmsAnalyzer.parseSms(
        sender = "ALG Poste",
        body = "Votre code OTP de confirmation est 482910.",
        timestampMillis = 1_763_120_360_000L
      )
    )
    assertNull(
      com.example.sms.AlgPosteSmsAnalyzer.parseSms(
        sender = "Mobilis",
        body = "Promo -300.00 DA",
        timestampMillis = 1_763_120_480_000L,
        allowAnySenderForManualTest = false
      )
    )

    val encoded = com.example.sms.AlgPosteSmsCodec.encodeSuggestions(listOf(debitSms, creditSms))
    assertEquals(2, com.example.sms.AlgPosteSmsCodec.parseSuggestions(encoded).size)
  }

  @Test
  fun algPosteSmsAnalyzer_handlesRealWorldSenders_frenchArabicFormats_andBalanceLog() {
    val algPostTruncated = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot(
      sender = "ALG Post",
      body = "Votre nouveau solde est de : 24 500,00 DA",
      timestampMillis = 1_000_000L
    )
    assertNotNull("Truncated 'ALG Post' sender must match", algPostTruncated)
    assertEquals(24500.0, algPostTruncated!!.balance, 0.01)

    val edahabiaSender = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot(
      sender = "EDAHABIA",
      body = "Opération de paiement TPE de 1 200,00 DA effectuée. Solde le 15/11/2026 : 19.800,50 DZD",
      timestampMillis = 2_000_000L
    )
    assertNotNull("EDAHABIA sender and dated Solde format must match", edahabiaSender)
    assertEquals(19800.50, edahabiaSender!!.balance, 0.01)
    assertTrue(edahabiaSender.hasTransaction)
    assertTrue(edahabiaSender.isExpense)
    assertEquals(1200.0, edahabiaSender.transactionAmount, 0.01)

    val carrierShortCode = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot(
      sender = "777",
      body = "BaridiMob: Nouveau solde de votre compte 0024567890 est de 32 100.00 DA",
      timestampMillis = 3_000_000L
    )
    assertNotNull("Short carrier code with BaridiMob body must match", carrierShortCode)
    assertEquals(32100.0, carrierShortCode!!.balance, 0.01)

    val arAvailableBal = com.example.sms.AlgPosteSmsAnalyzer.extractBalanceFromBody("الرصيد المتاح هو : ٣٢ ١٠٠ د ج")
    assertEquals(32100.0, arAvailableBal!!, 0.01)

    val arDebitAndPostalBal = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot(
      sender = "بريدي موب",
      body = "تم خصم 1500.00 دج من حسابكم البريدي. الرصيد البريدي: 18500.00 دج",
      timestampMillis = 4_000_000L
    )
    assertNotNull(arDebitAndPostalBal)
    assertEquals(18500.0, arDebitAndPostalBal!!.balance, 0.01)
    assertTrue(arDebitAndPostalBal.hasTransaction)
    assertTrue(arDebitAndPostalBal.isExpense)
    assertEquals(1500.0, arDebitAndPostalBal.transactionAmount, 0.01)

    assertNull(
      com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot(
        sender = "Mobilis",
        body = "Solde internet: 500.00 DA",
        timestampMillis = 5_000_000L,
        allowAnySenderForManualTest = false
      )
    )

    val decoded = com.example.sms.AlgPosteSmsCodec.parseBalanceHistory(
      com.example.sms.AlgPosteSmsCodec.encodeBalanceHistory(
        listOf(arDebitAndPostalBal, algPostTruncated, carrierShortCode, edahabiaSender)
      )
    )
    assertEquals(4, decoded.size)
    assertEquals(listOf(1_000_000L, 2_000_000L, 3_000_000L, 4_000_000L), decoded.map { it.timestampMillis })
  }

  @Test
  fun algPosteBalanceOperations_suggestsIncomeAndOutcome_andSupportsDismiss() {
    assertTrue(UserSettings().baridiMobSmsSyncEnabled)

    val snapBase = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Nouveau solde: 20 000,00 DA", 1_000_000L)!!
    val snapIncrease = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Votre solde disponible est de 28 500,00 DA", 2_000_000L)!!
    val snapDecrease = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Votre nouveau solde est de 25 200,00 DA", 3_000_000L)!!
    val snapExplicitDebit = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Paiement TPE -1 200,00 DA. Nouveau solde: 24 000,00 DA", 4_000_000L)!!

    val ops = com.example.sms.AlgPosteSmsAnalyzer.detectBalanceOperationSuggestions(
      snapshots = listOf(snapBase, snapIncrease, snapDecrease, snapExplicitDebit)
    )
    assertEquals(3, ops.size)

    assertEquals(1200.0, ops[0].amount, 0.01)
    assertTrue(ops[0].isExpense)
    assertEquals(25200.0, ops[0].previousBalance!!, 0.01)
    assertEquals(24000.0, ops[0].extractedBalance!!, 0.01)

    assertEquals("bal_op_${snapDecrease.id}", ops[1].id)
    assertEquals(3300.0, ops[1].amount, 0.01)
    assertTrue("Balance decrease must suggest Outcome/Expense", ops[1].isExpense)
    assertEquals(28500.0, ops[1].previousBalance!!, 0.01)
    assertEquals(25200.0, ops[1].extractedBalance!!, 0.01)

    assertEquals("bal_op_${snapIncrease.id}", ops[2].id)
    assertEquals(8500.0, ops[2].amount, 0.01)
    assertFalse("Balance increase must suggest Income", ops[2].isExpense)
    assertEquals(20000.0, ops[2].previousBalance!!, 0.01)
    assertEquals(28500.0, ops[2].extractedBalance!!, 0.01)

    val decoded = com.example.sms.AlgPosteSmsCodec.parseSuggestions(com.example.sms.AlgPosteSmsCodec.encodeSuggestions(ops))
    assertEquals(3, decoded.size)
    assertEquals(28500.0, decoded[1].previousBalance!!, 0.01)
  }

  @Test
  fun algPosteNegativeBalance_extractsStoresAndPreservesSign() {
    assertEquals(-1500.0, com.example.sms.AlgPosteSmsAnalyzer.extractBalanceFromBody("Retrait GAB -5 000,00 DA. Nouveau solde: -1 500,00 DA")!!, 0.01)
    assertEquals(-250.50, com.example.sms.AlgPosteSmsAnalyzer.extractBalanceFromBody("Solde:-250.50 DA")!!, 0.01)
    assertEquals(-500.0, com.example.sms.AlgPosteSmsAnalyzer.extractBalanceFromBody("الرصيد الجديد: \u200E-\u200F500.00 دج")!!, 0.01)

    assertNull(
      com.example.sms.AlgPosteSmsAnalyzer.parseSms("ALG Poste", "Votre nouveau solde est de -1 500,00 DA", 1_000_000L)
    )

    val snapPos = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Nouveau solde: 500,00 DA", 1_000_000L)!!
    val snapNeg = com.example.sms.AlgPosteSmsAnalyzer.parseBalanceSnapshot("ALG Poste", "Retrait GAB -2 000,00 DA. Nouveau solde: -1 520,00 DA", 2_000_000L)!!
    assertEquals(-1520.0, snapNeg.balance, 0.01)

    val decoded = com.example.sms.AlgPosteSmsCodec.parseBalanceHistory(com.example.sms.AlgPosteSmsCodec.encodeBalanceHistory(listOf(snapPos, snapNeg)))
    assertEquals(2, decoded.size)
    assertEquals(-1520.0, decoded[1].balance, 0.01)

    val taxes = com.example.sms.AlgPosteSmsAnalyzer.detectTaxAnomalies(decoded)
    assertEquals(1, taxes.size)
    assertEquals(20.0, taxes[0].taxAmount, 0.01)
  }

  @Test
  fun algPosteSmsAnalyzer_smartClassifiesWithdrawalsAsExpenseAndCreditsAsIncome() {
    val outgoing = com.example.sms.AlgPosteSmsAnalyzer.parseSms(
      sender = "BaridiMob",
      body = "Transfert de 2 500,00 DA vers le compte RIP 00799999001234567890. Nouveau solde: 17 500,00 DA",
      timestampMillis = 1_763_200_000_000L
    )
    assertNotNull(outgoing)
    assertTrue(outgoing!!.isExpense)
    assertEquals(TransactionType.EXPENSE, outgoing.transactionType)
    assertEquals(2500.0, outgoing.amount, 0.01)

    val outgoingAr = com.example.sms.AlgPosteSmsAnalyzer.parseSms(
      sender = "ALG Poste",
      body = "تم تحويل 4000 دج إلى الحساب البريدي. الرصيد الجديد: 13500 دج",
      timestampMillis = 1_763_200_060_000L
    )
    assertNotNull(outgoingAr)
    assertTrue(outgoingAr!!.isExpense)
    assertEquals(4000.0, outgoingAr.amount, 0.01)

    val incomingAr = com.example.sms.AlgPosteSmsAnalyzer.parseSms(
      sender = "ALG Poste",
      body = "تم إيداع 12 000 دج في حسابكم البريدي. الرصيد الجديد: 25 500 دج",
      timestampMillis = 1_763_200_120_000L
    )
    assertNotNull(incomingAr)
    assertFalse(incomingAr!!.isExpense)
    assertEquals(TransactionType.INCOME, incomingAr.transactionType)
    assertEquals(12000.0, incomingAr.amount, 0.01)

    val inferredIncome = com.example.sms.AlgPosteSmsAnalyzer.parseSms(
      sender = "BaridiMob",
      body = "Opération BaridiMob 5 000,00 DA. Ancien solde: 10 000,00 DA. Nouveau solde: 15 000,00 DA",
      timestampMillis = 1_763_200_180_000L
    )
    assertNotNull(inferredIncome)
    assertFalse(inferredIncome!!.isExpense)
    assertEquals(TransactionType.INCOME, inferredIncome.transactionType)
    assertEquals(5000.0, inferredIncome.amount, 0.01)
  }

  @Test
  fun permanentAlgPosteArchive_reconstructsDeletedHistory_studiesPatterns_andRoundTripsBackup() {
    val msg1 = com.example.sms.AlgPosteSmsAnalyzer.toArchivedEntity("ALG Poste", "Virement reçu +10 000,00 DA. Nouveau solde: 30 000,00 DA", 10_000_000L, "RECEIVER")!!
    val msg2 = com.example.sms.AlgPosteSmsAnalyzer.toArchivedEntity("ALG Poste", "Retrait GAB -2 000,00 DA. Nouveau solde: 27 970,00 DA", 20_000_000L, "RECEIVER")!!
    val msgOtp = com.example.sms.AlgPosteSmsAnalyzer.toArchivedEntity("ALG Poste", "Votre code OTP de confirmation est 123456.", 25_000_000L, "RECEIVER")!!
    val msgUnknown = com.example.sms.AlgPosteSmsAnalyzer.toArchivedEntity("ALG Poste", "Notification BaridiMob: mise a jour de votre profil effectuee.", 30_000_000L, "INBOX")!!

    assertEquals("FULL_MATCH", msg1.studyStatus)
    assertEquals(30000.0, msg1.extractedBalance!!, 0.01)
    assertEquals("OTP_IGNORED", msgOtp.studyStatus)
    assertEquals("NEEDS_STUDY", msgUnknown.studyStatus)

    val reconstructed = com.example.sms.AlgPosteSmsAnalyzer.reconstructSnapshotsFromArchive(listOf(msg2, msgOtp, msgUnknown, msg1))
    assertEquals(2, reconstructed.size)
    assertEquals(30000.0, reconstructed[0].balance, 0.01)
    assertEquals(27970.0, reconstructed[1].balance, 0.01)

    val taxes = com.example.sms.AlgPosteSmsAnalyzer.detectTaxAnomalies(reconstructed)
    assertEquals(1, taxes.size)
    assertEquals(30.0, taxes[0].taxAmount, 0.01)

    val report = com.example.sms.AlgPosteSmsAnalyzer.buildStudyReport(listOf(msg1, msg2, msgOtp, msgUnknown), taxes)
    assertEquals(4, report.totalArchived)
    assertEquals(2, report.fullMatchCount)
    assertEquals(1, report.otpIgnoredCount)
    assertEquals(1, report.needsStudyCount)
    assertEquals(67, report.recognitionAccuracyPercent)
    assertEquals(1, report.learnedFeePatterns.size)
    assertEquals(30.0, report.learnedFeePatterns[0].amountDzd, 0.01)
    assertEquals(1, report.learnedFeePatterns[0].occurrences)
  }
}
