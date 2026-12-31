package com.example

import com.example.data.DebtType
import com.example.data.ExpenseCategories
import com.example.data.TransactionType
import com.example.data.UserSettings
import com.example.security.toPatternHash
import com.example.ui.i18n.APP_NAME
import com.example.ui.i18n.APP_VERSION
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.DEVELOPER_NAME
import com.example.ui.i18n.EnglishStrings
import com.example.ui.i18n.formatDate
import com.example.ui.i18n.formatDzdAmount
import com.example.ui.i18n.formatPercent
import com.example.ui.i18n.isolateLtr
import com.example.update.hasVisibleTopIndicator
import com.example.update.isMandatoryBlockActive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun appIdentity_andDeveloper_areCorrect() {
    assertEquals("Vaultix", APP_NAME)
    assertEquals("Charfeddine Ka", DEVELOPER_NAME)
    assertTrue(APP_VERSION.isNotBlank())
  }

  @Test
  fun currencyFormatting_usesDzd() {
    val formatted = formatDzdAmount(85000.0, "DZD")
    assertTrue(formatted.contains("85,000") && formatted.contains("DZD"))

    val stealthFormatted = formatDzdAmount(85000.0, "DZD", isStealth = true)
    assertTrue(stealthFormatted.contains("••••••") && stealthFormatted.contains("DZD"))
  }

  @Test
  fun patternHash_isFormattedCorrectly() {
    val pattern = listOf(0, 1, 2, 5, 8)
    val hash = pattern.toPatternHash()
    assertEquals("0-1-2-5-8", hash)
  }

  @Test
  fun enumTypes_areConsistent() {
    assertEquals(TransactionType.INCOME.name, "INCOME")
    assertEquals(TransactionType.EXPENSE.name, "EXPENSE")
    assertEquals(DebtType.OWED_BY_ME.name, "OWED_BY_ME")
    assertEquals(DebtType.OWED_TO_ME.name, "OWED_TO_ME")
  }

  @Test
  fun savingsWallet_balanceCalculation_andSpending_isMathematicallyConsistent() {
    val totalIncome = 100000.0
    var totalExpenses = 0.0
    var savingsWallet = 0.0

    var availableBalance = totalIncome - totalExpenses - savingsWallet
    var grossWealth = totalIncome - totalExpenses
    assertEquals(100000.0, availableBalance, 0.01)
    assertEquals(100000.0, grossWealth, 0.01)

    val depositAmount = 25000.0
    savingsWallet += depositAmount
    availableBalance = totalIncome - totalExpenses - savingsWallet
    grossWealth = totalIncome - totalExpenses
    assertEquals(75000.0, availableBalance, 0.01)
    assertEquals(25000.0, savingsWallet, 0.01)
    assertEquals(100000.0, grossWealth, 0.01)

    val withdrawAmount = 5000.0
    savingsWallet -= withdrawAmount
    availableBalance = totalIncome - totalExpenses - savingsWallet
    grossWealth = totalIncome - totalExpenses
    assertEquals(80000.0, availableBalance, 0.01)
    assertEquals(20000.0, savingsWallet, 0.01)
    assertEquals(100000.0, grossWealth, 0.01)

    val spendAmount = 4000.0
    savingsWallet -= spendAmount
    totalExpenses += spendAmount
    availableBalance = totalIncome - totalExpenses - savingsWallet
    grossWealth = totalIncome - totalExpenses
    assertEquals(16000.0, savingsWallet, 0.01)
    assertEquals(80000.0, availableBalance, 0.01)
    assertEquals(96000.0, grossWealth, 0.01)
  }

  @Test
  fun predefinedCategories_containsFoodTransportUtilities_andResolvesAccurately() {
    val expenseCategories = ExpenseCategories.getExpenseCategories()
    assertTrue(expenseCategories.isNotEmpty())

    val categoryIds = expenseCategories.map { it.id }
    assertTrue("Should contain food category", categoryIds.contains("food"))
    assertTrue("Should contain transport category", categoryIds.contains("transport"))
    assertTrue("Should contain utilities category", categoryIds.contains("utilities"))
    assertTrue("Should contain shopping category", categoryIds.contains("shopping"))
    assertTrue("Should contain health category", categoryIds.contains("health"))

    val foodCat = ExpenseCategories.findCategory("food")
    assertEquals("food", foodCat.id)
    assertNotNull(foodCat.icon)

    val transportCat = ExpenseCategories.findCategory("transport")
    assertEquals("transport", transportCat.id)
    assertNotNull(transportCat.icon)

    val utilitiesCat = ExpenseCategories.findCategory("utilities")
    assertEquals("utilities", utilitiesCat.id)
    assertNotNull(utilitiesCat.icon)

    assertEquals("food", ExpenseCategories.findCategory("طعام").id)
    assertEquals("transport", ExpenseCategories.findCategory("نقل").id)
    assertEquals("utilities", ExpenseCategories.findCategory("bills").id)
  }

  @Test
  fun categoryTranslations_matchEnglishAndArabic() {
    assertEquals("Food & Dining", EnglishStrings.categoryName("food"))
    assertEquals("Transport", EnglishStrings.categoryName("transport"))
    assertEquals("Utilities", EnglishStrings.categoryName("utilities"))

    assertEquals("طعام ومطاعم", ArabicStrings.categoryName("food"))
    assertEquals("نقل ومواصلات", ArabicStrings.categoryName("transport"))
    assertEquals("فواتير وخدمات", ArabicStrings.categoryName("utilities"))
  }

  @Test
  fun classicCardFormatting_handlesDefaultCustomAndStealth() {
    assertEquals("6280  26••  ••••  9842", com.example.ui.components.formatCardDigitsDisplay("", isStealth = false))
    assertEquals("••••  ••••  ••••  ••••", com.example.ui.components.formatCardDigitsDisplay("", isStealth = true))
    assertEquals("6280  2612  3456  9842", com.example.ui.components.formatCardDigitsDisplay("6280261234569842", isStealth = false))
    assertEquals("••••  ••••  ••••  9842", com.example.ui.components.formatCardDigitsDisplay("6280261234569842", isStealth = true))
  }

  @Test
  fun appUpdate_versionComparison_andSizeFormatting_areAccurate() {
    assertTrue(com.example.update.compareVersionTags("v1.0.14", "1.0.3") > 0)
    assertTrue(com.example.update.compareVersionTags("v2.0.0", "1.9.99") > 0)
    assertEquals(0, com.example.update.compareVersionTags("v1.0.3", "1.0.3"))
    assertTrue(com.example.update.compareVersionTags("v1.0.2", "1.0.3") < 0)
    assertEquals("12.0 MB", com.example.update.formatBytesToMb(12L * 1024L * 1024L))
  }

  @Test
  fun appUpdate_validation_rejectsMissingAndCorruptApkFiles() {
    val missing = java.io.File("non_existent_salery_update.apk")
    val emptyOrSmall = java.io.File.createTempFile("corrupt_update", ".apk")
    val invalidLargeNonZip = java.io.File.createTempFile("invalid_non_zip", ".apk")
    try {
      emptyOrSmall.writeText("<html>404 Not Found</html>")
      invalidLargeNonZip.writeBytes(ByteArray(120_000) { 0x41 })
      assertFalse(com.example.update.AppUpdateManager.hasValidApkHeaderAndSize(missing))
      assertFalse(com.example.update.AppUpdateManager.hasValidApkHeaderAndSize(emptyOrSmall))
      assertFalse(com.example.update.AppUpdateManager.hasValidApkHeaderAndSize(invalidLargeNonZip))
    } finally {
      emptyOrSmall.delete()
      invalidLargeNonZip.delete()
    }
  }

  @Test
  fun userSettings_defaultsToScreenshotProtectionDisabled() {
    assertFalse(UserSettings().screenshotProtectionEnabled)
  }

  @Test
  fun appUpdateUiState_updatesAreOptionalAndNeverBlockApp() {
    val dummyRelease = com.example.update.GitHubReleaseInfo(
      tagName = "v9.9.9",
      versionName = "9.9.9",
      title = "Optional Release",
      releaseNotes = "Feature update",
      publishedAt = "2026-11-15T00:00:00Z",
      htmlUrl = "https://github.com/charfeddine23/Salery/releases",
      apkName = "Vaultix-9.9.9.apk",
      apkDownloadUrl = "https://example.com/Vaultix.apk",
      apkSizeBytes = 12_000_000L
    )

    assertFalse(com.example.update.AppUpdateUiState.Idle.isMandatoryBlockActive)
    assertFalse(com.example.update.AppUpdateUiState.Checking.isMandatoryBlockActive)
    assertFalse(com.example.update.AppUpdateUiState.UpToDate("1.0.0").isMandatoryBlockActive)
    assertFalse(com.example.update.AppUpdateUiState.Error("Offline", null).isMandatoryBlockActive)
    assertFalse(com.example.update.AppUpdateUiState.Available(dummyRelease).isMandatoryBlockActive)
    assertFalse(com.example.update.AppUpdateUiState.Downloading(dummyRelease, 500L, 1000L).isMandatoryBlockActive)
    assertFalse(com.example.update.AppUpdateUiState.ReadyToInstall(dummyRelease, java.io.File("dummy.apk")).isMandatoryBlockActive)
    assertFalse(com.example.update.AppUpdateUiState.Error("Failed download", dummyRelease).isMandatoryBlockActive)
  }

  @Test
  fun releaseChangelogProvider_parsesLatestOnlyJsonAndMarkdownStrippingBoilerplate() {
    val embeddedBody = """
      ### ✨ What's New in Vaultix (v1.0.9)
      - **Assets & Saving** — Gold & Crypto sync added
      - **Developer:** Charfeddine Ka
      - **Version:** 1.0.9 (Build 9)
      <!-- WHATS_NEW_JSON:{"versionTag":"v1.0.9","features":[{"titleAr":"ميزة الأصول","titleEn":"Assets Vault","descAr":"تخزين الذهب","descEn":"Store Gold","badge":"New"}]} -->
    """.trimIndent()

    val parsedEmbedded = com.example.update.ReleaseChangelogProvider.parseRemoteReleaseNotes(embeddedBody)
    assertNotNull(parsedEmbedded)
    assertEquals("v1.0.9", parsedEmbedded!!.versionTag)
    assertEquals(1, parsedEmbedded.features.size)
    assertEquals("ميزة الأصول", parsedEmbedded.features[0].titleAr)

    val markdownOnly = """
      ### Release v1.0.10
      - **Gold Sync** — Live valuation from Square
      - **Developer:** Charfeddine Ka
      - **Package:** Vaultix.apk
    """.trimIndent()
    val parsedMd = com.example.update.ReleaseChangelogProvider.parseRemoteReleaseNotes(markdownOnly)
    assertNotNull(parsedMd)
    assertEquals(1, parsedMd!!.features.size)
    assertEquals("Gold Sync", parsedMd.features[0].titleEn)
    assertEquals("Live valuation from Square", parsedMd.features[0].descEn)
  }

  @Test
  fun deleteTransaction_refundsSavingsWalletOnlyForPaidFromSavingsExpense() {
    val savingsExpense = com.example.data.TransactionEntity(
      id = 10,
      title = "Emergency",
      amount = 4500.0,
      type = TransactionType.EXPENSE,
      category = "other",
      dateMillis = 1_763_500_000_000L,
      isPaidFromSavings = true
    )
    assertEquals(14_500.0, com.example.viewmodel.computeSavingsBalanceAfterTransactionDelete(savingsExpense, 10_000.0), 0.001)
    assertEquals(10_000.0, com.example.viewmodel.computeSavingsBalanceAfterTransactionDelete(savingsExpense.copy(id = 11, isPaidFromSavings = false), 10_000.0), 0.001)
    assertEquals(10_000.0, com.example.viewmodel.computeSavingsBalanceAfterTransactionDelete(savingsExpense.copy(id = 12, type = TransactionType.INCOME, isPaidFromSavings = true), 10_000.0), 0.001)
  }

  @Test
  fun localizedStrings_includeTaxesFeesCategoryAndHalfSecondHoldHint() {
    assertEquals("Taxes & Fees", EnglishStrings.categoryName("taxes_fees"))
    assertEquals("ضرائب ورسوم", ArabicStrings.categoryName("taxes_fees"))
    assertTrue(EnglishStrings.holdToEditCardHint.contains("0.5s"))
    assertTrue(ArabicStrings.holdToEditCardHint.contains("نصف ثانية") || ArabicStrings.holdToEditCardHint.contains("0.5"))
  }

  @Test
  fun arabicLocalization_preservesIdentityAndEliminatesLatinLeaks() {
    assertEquals("Vaultix", APP_NAME)
    assertEquals("Charfeddine Ka", DEVELOPER_NAME)
    assertEquals("Vaultix", ArabicStrings.appName)
    assertEquals("Vaultix", EnglishStrings.appName)

    assertEquals("د.ج", ArabicStrings.currencyCode)
    assertEquals("\u206612,500 د.ج\u2069", isolateLtr("12,500 د.ج"))
    assertEquals("45٪", formatPercent(45, isArabic = true))
    assertEquals("45%", formatPercent(45, isArabic = false))
    assertTrue(formatDate(1_765_000_000_000L, isArabic = true).isNotBlank())

    val forbiddenAcronyms = listOf("DZD", "USD", "CCP", "SMS", "CVC", "EXP", "JSON", "Google Drive", "BaridiMob", "Binance", "Square")
    val auditedArabicStrings = listOf(
      ArabicStrings.currencyCode, ArabicStrings.currentAccount, ArabicStrings.cardCvcLabel,
      ArabicStrings.salaryAmount, ArabicStrings.monthlyInstallmentAmount, ArabicStrings.partialPaymentAmount,
      ArabicStrings.amount, ArabicStrings.backupDriveTitle, ArabicStrings.backupToDrive,
      ArabicStrings.restoreFromDrive, ArabicStrings.restoreError, ArabicStrings.pasteJsonFallback,
      ArabicStrings.visaComingSoonDesc
    )
    auditedArabicStrings.forEach { value ->
      forbiddenAcronyms.forEach { token ->
        assertTrue("Unexpected Latin token '$token' in Arabic string '$value'", !value.contains(token))
      }
    }
    assertTrue(ArabicStrings.visaComingSoonDesc.contains("Vaultix"))
  }

  @Test
  fun appUpdate_topBarIndicatorVisibility_retryBackoff_andArabicButtons() {
    val sampleRelease = com.example.update.GitHubReleaseInfo(
      tagName = "v1.9.0", versionName = "1.9.0", title = "Vaultix v1.9.0",
      releaseNotes = "", publishedAt = "",
      htmlUrl = "https://github.com/charfeddine23/Salery/releases/tag/v1.9.0",
      apkName = "Vaultix-1.9.0.apk",
      apkDownloadUrl = "https://github.com/charfeddine23/Salery/releases/download/v1.9.0/Vaultix-1.9.0.apk",
      apkSizeBytes = 10_000_000L
    )
    assertFalse(com.example.update.AppUpdateUiState.Idle.hasVisibleTopIndicator)
    assertFalse(com.example.update.AppUpdateUiState.Checking.hasVisibleTopIndicator)
    assertFalse(com.example.update.AppUpdateUiState.UpToDate("1.0.0").hasVisibleTopIndicator)
    assertFalse(com.example.update.AppUpdateUiState.Error("Offline", null).hasVisibleTopIndicator)
    assertTrue(com.example.update.AppUpdateUiState.Available(sampleRelease).hasVisibleTopIndicator)
    assertTrue(com.example.update.AppUpdateUiState.Downloading(sampleRelease, 100L, 1000L).hasVisibleTopIndicator)
    assertTrue(com.example.update.AppUpdateUiState.ReadyToInstall(sampleRelease, java.io.File("dummy.apk")).hasVisibleTopIndicator)
    assertTrue(com.example.update.AppUpdateUiState.Error("Retrying", sampleRelease, isRetrying = true).hasVisibleTopIndicator)

    assertEquals(4_000L, com.example.update.AppUpdateManager.computeRetryBackoffMillis(1))
    assertEquals(8_000L, com.example.update.AppUpdateManager.computeRetryBackoffMillis(2))
    assertEquals(15_000L, com.example.update.AppUpdateManager.computeRetryBackoffMillis(3))
    assertEquals(30_000L, com.example.update.AppUpdateManager.computeRetryBackoffMillis(4))
    assertEquals(60_000L, com.example.update.AppUpdateManager.computeRetryBackoffMillis(5))

    assertEquals("ثبّت التحديث", ArabicStrings.installUpdateButton)
    assertEquals("ربما لاحقاً", ArabicStrings.updateMaybeLater)
    assertEquals("Install Update", EnglishStrings.installUpdateButton)
    assertEquals("Maybe Later", EnglishStrings.updateMaybeLater)
  }

  @Test
  fun shakeDetector_requiresStrongDeliberateDoublePeakShake() {
    var shakeTriggers = 0
    val detector = com.example.sensor.ShakeDetector { shakeTriggers += 1 }
    val g = android.hardware.SensorManager.GRAVITY_EARTH

    assertFalse(detector.processAccelerationSample(2.5f * g, 0f, 0f, 1_000L))
    assertFalse(detector.processAccelerationSample(2.5f * g, 0f, 0f, 1_250L))
    assertFalse(detector.processAccelerationSample(3.6f * g, 0f, 0f, 2_000L))
    assertFalse(detector.processAccelerationSample(3.6f * g, 0f, 0f, 2_060L))
    assertTrue(detector.processAccelerationSample(3.6f * g, 0f, 0f, 2_250L))
  }

  @Test
  fun googleDriveBackupAndRestore_titlesAndScheduleConfig_areValid() {
    assertEquals("Backups & Restore", EnglishStrings.backupDriveTitle)
    assertEquals("النسخ الاحتياطي والاستعادة", ArabicStrings.backupDriveTitle)
    assertEquals("https://www.googleapis.com/auth/drive.file", com.example.cloud.GoogleDriveBackupManager.DRIVE_FILE_SCOPE)
    assertEquals(listOf(6, 12, 24, 72, 168), com.example.cloud.GoogleDriveAutoBackupConfig.SUPPORTED_INTERVAL_HOURS)
    val defaultConfig = com.example.cloud.GoogleDriveAutoBackupConfig()
    assertEquals(false, defaultConfig.enabled)
    assertEquals(24, defaultConfig.intervalHours)
    assertEquals(true, defaultConfig.wifiOnly)
  }
}
