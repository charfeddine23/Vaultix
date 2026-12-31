package com.example

import com.example.data.BackupPayload
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.security.VaultCryptoManager
import com.example.update.AppUpdateManager
import com.example.viewmodel.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SecurityAuditUnitTest {

    @Test
    fun patternHash_usesUniqueSaltAndVerifiesConstantTime() {
        val hashA = VaultCryptoManager.hashPattern("0-1-2-5-8")
        val hashB = VaultCryptoManager.hashPattern("0-1-2-5-8")

        assertTrue(VaultCryptoManager.isSaltedPatternHash(hashA))
        assertNotEquals(hashA, hashB)
        assertTrue(VaultCryptoManager.verifyPattern("0-1-2-5-8", hashA))
        assertTrue(VaultCryptoManager.verifyPattern("0-1-2-5-8", hashB))
        assertFalse(VaultCryptoManager.verifyPattern("0-1-2-4-8", hashA))
    }

    @Test
    fun patternVerification_supportsLegacyUnsaltedPatternForUpgradeMigration() {
        assertFalse(VaultCryptoManager.isSaltedPatternHash("0-1-2-5-8"))
        assertTrue(VaultCryptoManager.verifyPattern("0-1-2-5-8", "0-1-2-5-8"))
        assertFalse(VaultCryptoManager.verifyPattern("0-1-2-5-7", "0-1-2-5-8"))
    }

    @Test
    fun backupExport_redactsCardNumberAndCvcFromPlaintextJson() {
        val payload = BackupPayload(
            exportTimestamp = 1_763_200_000_000L,
            appVersion = "1.0.3",
            developer = "Charfeddine Ka",
            transactions = listOf(
                TransactionEntity(
                    type = TransactionType.EXPENSE,
                    amount = 2500.0,
                    category = "food",
                    title = "Lunch",
                    note = "",
                    dateMillis = 1_763_200_000_000L
                )
            ),
            debts = emptyList(),
            salaryAmount = 85000.0,
            salaryPayday = 25,
            salaryEmployer = "Algiers Corp",
            classicCardHolderName = "CHARFEDDINE KA",
            classicCardNumber = "6280123456789012",
            classicCardExpiry = "11/29",
            classicCardCvc = "987"
        )

        val exportedJson = payload.toJsonString()
        assertFalse(exportedJson.contains("6280123456789012"))
        assertFalse(exportedJson.contains("\"cvc\": \"987\""))

        val parsed = BackupPayload.fromJsonString(exportedJson)
        assertNotNull(parsed)
        assertEquals("", parsed!!.classicCardNumber)
        assertEquals("", parsed.classicCardCvc)
        assertEquals("CHARFEDDINE KA", parsed.classicCardHolderName)
        assertEquals(1, parsed.transactions.size)
    }

    @Test
    fun backupRestore_rejectsOversizedPayloadsAndNegativeAmounts() {
        val hugeJson = "{ \"a\": \"" + "x".repeat(10 * 1024 * 1024 + 32) + "\" }"
        assertNull(BackupPayload.fromJsonString(hugeJson))

        val negativeJson = """
            {
              "salarySettings": { "amount": -500.0, "payday": 99, "employer": "Corp" },
              "transactions": [
                { "type": "EXPENSE", "amount": -100.0, "category": "food", "title": "Bad" },
                { "type": "INCOME", "amount": 1500.0, "category": "salary", "title": "Valid" }
              ],
              "debts": [
                { "type": "OWED_BY_ME", "personName": "Invalid", "amount": -20.0, "dueDateMillis": 1000 }
              ]
            }
        """.trimIndent()
        val parsed = BackupPayload.fromJsonString(negativeJson)
        assertNotNull(parsed)
        assertEquals(85000.0, parsed!!.salaryAmount, 0.01)
        assertEquals(31, parsed.salaryPayday)
        assertEquals(1, parsed.transactions.size)
        assertEquals(1500.0, parsed.transactions[0].amount, 0.01)
        assertEquals(0, parsed.debts.size)
    }

    @Test
    fun otaUpdateUrlAllowlist_enforcesHttpsAndOfficialGitHubHostsOnly() {
        assertTrue(AppUpdateManager.isTrustedUpdateUrl("https://github.com/charfeddine23/Salery/releases/download/v1.0.5/app.apk"))
        assertTrue(AppUpdateManager.isTrustedUpdateUrl("https://objects.githubusercontent.com/github-production-release-asset/app.apk"))
        assertTrue(AppUpdateManager.isTrustedUpdateUrl("https://release-assets.githubusercontent.com/app.apk"))

        assertFalse(AppUpdateManager.isTrustedUpdateUrl("http://github.com/charfeddine23/Salery/app.apk"))
        assertFalse(AppUpdateManager.isTrustedUpdateUrl("https://github.com.evil.example/app.apk"))
        assertFalse(AppUpdateManager.isTrustedUpdateUrl("https://evil-githubusercontent.com/app.apk"))
        assertFalse(AppUpdateManager.isTrustedUpdateUrl("http://169.254.169.254/latest/meta-data/"))
        assertFalse(AppUpdateManager.isTrustedUpdateUrl("file:///sdcard/Download/update.apk"))
        assertFalse(AppUpdateManager.isTrustedUpdateUrl(""))
    }

    @Test
    fun cryptoHelper_preservesEmptyAndLegacyValuesSafelyOnJvm() {
        assertEquals("", VaultCryptoManager.encryptSensitive(""))
        assertEquals("", VaultCryptoManager.decryptSensitive(""))
        assertEquals("[{\"id\":\"k1\"}]", VaultCryptoManager.decryptSensitive("[{\"id\":\"k1\"}]"))
        assertEquals(30, com.example.data.UserSettings().autoLockTimeoutSeconds)
    }

    @Test
    fun encryptedBackupEnvelope_roundTripsWithCorrectPassphrase_andRejectsWrongOrTampered() {
        val payload = BackupPayload(
            exportTimestamp = 1_763_200_000_000L,
            appVersion = "1.0.3",
            developer = "Charfeddine Ka",
            transactions = emptyList(),
            debts = emptyList(),
            salaryAmount = 95000.0,
            salaryPayday = 20,
            salaryEmployer = "Algiers Tech",
            classicCardHolderName = "CHARFEDDINE KA",
            classicCardNumber = "6280998877665544",
            classicCardExpiry = "12/30",
            classicCardCvc = "456"
        )

        val plainWithSecrets = payload.toJsonString(includeSensitiveCardFields = true)
        val envelope = VaultCryptoManager.encryptBackupWithPassphrase(plainWithSecrets, "StrongVaultPass#2026")

        assertTrue(VaultCryptoManager.isEncryptedBackupEnvelope(envelope))
        assertFalse(VaultCryptoManager.isEncryptedBackupEnvelope(plainWithSecrets))
        assertFalse(envelope.contains("6280998877665544"))
        assertFalse(envelope.contains("Algiers Tech"))

        assertNull(VaultCryptoManager.decryptBackupWithPassphrase(envelope, "WrongPassword"))
        assertNull(VaultCryptoManager.decryptBackupWithPassphrase(envelope, ""))

        val tampered = envelope.replaceFirst("\"ciphertextB64\": \"", "\"ciphertextB64\": \"AA")
        assertNull(VaultCryptoManager.decryptBackupWithPassphrase(tampered, "StrongVaultPass#2026"))

        val decrypted = VaultCryptoManager.decryptBackupWithPassphrase(envelope, "StrongVaultPass#2026")
        assertNotNull(decrypted)
        val restored = BackupPayload.fromJsonString(decrypted!!)
        assertNotNull(restored)
        assertEquals("6280998877665544", restored!!.classicCardNumber)
        assertEquals("456", restored.classicCardCvc)
        assertEquals("Algiers Tech", restored.salaryEmployer)
        assertEquals(
            VaultCryptoManager.sha256Hex("secret-copy"),
            VaultCryptoManager.sha256Hex("secret-copy")
        )
    }

    @Test
    fun stepUpAuth_failsClosedWhenBiometricRequiredAndHostActivityUnavailable() {
        val appContext = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        var verified = false
        var rejected = false

        com.example.security.StepUpAuthHelper.verifyIfEnabled(
            context = appContext,
            requireBiometric = true,
            title = "Verify",
            subtitle = "Confirm",
            cancelText = "Cancel",
            onVerified = { verified = true },
            onRejected = { rejected = true }
        )

        assertFalse(verified)
        assertTrue(rejected)

        var unguardedVerified = false
        com.example.security.StepUpAuthHelper.verifyIfEnabled(
            context = appContext,
            requireBiometric = false,
            title = "Verify",
            subtitle = "Confirm",
            cancelText = "Cancel",
            onVerified = { unguardedVerified = true },
            onRejected = { }
        )
        assertTrue(unguardedVerified)
    }

    @Test
    fun preferencesReadLanguageFast_readsStoredLanguageWithoutFullSettingsLoad() {
        val appContext = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = com.example.data.PreferencesManager(appContext)
        prefs.updateSettings { it.copy(language = "ar") }
        assertEquals("ar", com.example.data.PreferencesManager.readLanguageFast(appContext))
        prefs.updateSettings { it.copy(language = "en") }
        assertEquals("en", com.example.data.PreferencesManager.readLanguageFast(appContext))
    }

    @Test
    fun backupRestore_skipsUnknownEnumsWithoutDiscardingValidRecords() {
        val mixedJson = """
            {
              "transactions": [
                { "type": "FUTURE_TX_TYPE", "amount": 500.0, "category": "other", "title": "Future" },
                { "type": "INCOME", "amount": 2500.0, "category": "salary", "title": "Valid Income" }
              ],
              "debts": [
                { "type": "FUTURE_DEBT_TYPE", "personName": "Unknown", "amount": 100.0 },
                { "type": "OWED_TO_ME", "personName": "Karim", "amount": 3000.0, "dueDateMillis": 2000000 }
              ]
            }
        """.trimIndent()
        val parsed = BackupPayload.fromJsonString(mixedJson)
        assertNotNull(parsed)
        assertEquals(1, parsed!!.transactions.size)
        assertEquals("Valid Income", parsed.transactions[0].title)
        assertEquals(1, parsed.debts.size)
        assertEquals("Karim", parsed.debts[0].personName)
    }

    @Test
    fun fullVaultBackup_redactsAllCardsAndVaultSecretsInPlaintext_andPreservesWhenEncrypted() {
        val payload = BackupPayload(
            exportTimestamp = 1_763_200_000_000L,
            appVersion = "1.0.5",
            developer = "Vaultix",
            transactions = emptyList(),
            debts = emptyList(),
            salaryAmount = 90000.0,
            salaryPayday = 25,
            salaryEmployer = "Algiers Corp",
            classicCardHolderName = "CARDHOLDER",
            classicCardNumber = "6280000011112222",
            classicCardExpiry = "11/29",
            classicCardCvc = "111",
            visaCardProvider = "REDOTPAY",
            visaCardHolderName = "CARDHOLDER",
            visaCardNumber = "4152000033334444",
            visaCardExpiry = "08/28",
            visaCardCvc = "222",
            thirdCardEnabled = true,
            thirdCardProvider = "BYBIT",
            thirdCardHolderName = "CARDHOLDER",
            thirdCardNumber = "5316000055556666",
            thirdCardExpiry = "09/29",
            thirdCardCvc = "333",
            vaultKeysJson = "[{\"id\":\"vk1\",\"secret\":\"super-secret-pass\"}]",
            ccpAccountsJson = "[{\"id\":\"ccp1\",\"rip\":\"00799999001234567890\"}]",
            savingsWalletBalance = 50000.0,
            savingsExternalBalance = 15000.0,
            localUsername = "Amine",
            localWilayaCode = "16",
            localWilayaName = "Alger",
            localCommuneName = "Hydra"
        )

        val plaintext = payload.toJsonString(includeSensitiveCardFields = false)
        assertFalse(plaintext.contains("6280000011112222"))
        assertFalse(plaintext.contains("4152000033334444"))
        assertFalse(plaintext.contains("5316000055556666"))
        assertFalse(plaintext.contains("super-secret-pass"))
        assertFalse(plaintext.contains("00799999001234567890"))
        assertTrue(plaintext.contains("Amine"))

        val plainParsed = BackupPayload.fromJsonString(plaintext)
        assertNotNull(plainParsed)
        assertEquals("", plainParsed!!.visaCardNumber)
        assertEquals("", plainParsed.thirdCardNumber)
        assertEquals("[]", plainParsed.vaultKeysJson)
        assertEquals("[]", plainParsed.ccpAccountsJson)
        assertEquals(50000.0, plainParsed.savingsWalletBalance!!, 0.01)
        assertEquals(15000.0, plainParsed.savingsExternalBalance!!, 0.01)
        assertEquals("16", plainParsed.localWilayaCode)

        val encrypted = VaultCryptoManager.encryptBackupWithPassphrase(
            payload.toJsonString(includeSensitiveCardFields = true),
            "StrongPass2026!"
        )
        val decrypted = VaultCryptoManager.decryptBackupWithPassphrase(encrypted, "StrongPass2026!")
        assertNotNull(decrypted)
        val encParsed = BackupPayload.fromJsonString(decrypted!!)
        assertNotNull(encParsed)
        assertEquals("4152000033334444", encParsed!!.visaCardNumber)
        assertEquals("222", encParsed.visaCardCvc)
        assertEquals("5316000055556666", encParsed.thirdCardNumber)
        assertTrue(encParsed.vaultKeysJson.contains("super-secret-pass"))
        assertTrue(encParsed.ccpAccountsJson.contains("00799999001234567890"))
        assertEquals("", VaultCryptoManager.decryptSensitiveOrNull(""))
    }

    @Test
    fun cloudSyncSettingsMerge_preservesLocalEncryptedSecretsAndUpdatesSafePreferences() {
        val local = com.example.data.UserSettings(
            salaryAmount = 85000.0,
            classicCardNumber = "6280111122223333",
            classicCardCvc = "321",
            visaCardNumber = "4152444455556666",
            visaCardCvc = "654",
            thirdCardNumber = "5316777788889999",
            thirdCardCvc = "987",
            vaultKeysJson = "[{\"id\":\"k1\",\"secret\":\"top-secret\"}]",
            ccpAccountsJson = "[{\"id\":\"c1\",\"rip\":\"00799999000011112222\"}]",
            latestSmsBalanceRawSnippet = "Solde: 50000 DA"
        )
        val remote = com.example.cloud.CloudVaultSettings(
            firstName = "Charfeddine",
            lastName = "Kaddouri",
            salaryAmount = 120000.0,
            salaryPayday = 27,
            salaryEmployer = "TechDZ",
            lastCreditedMonthYear = "2026-11",
            biometricEnabled = true,
            autoLockTimeoutSeconds = 60,
            hasCompletedPermissionsOnboarding = true,
            savingsWalletBalance = 35000.0,
            savingsExternalBalance = 12000.0,
            savingsGoalAmount = 100000.0,
            language = "ar",
            themeMode = "LIGHT",
            localUsername = "Charfeddine"
        )
        val remoteAssets = com.example.cloud.CloudVaultAssets(
            goldAssetHoldingsJson = "[{\"id\":\"g1\",\"grams\":10.0}]",
            binanceHoldingsJson = "[{\"symbol\":\"BTC\",\"amount\":0.05}]",
            binancePricesJson = "[{\"symbol\":\"BTC\",\"priceUsd\":92000.0}]",
            binanceLastPriceSyncMillis = 1_763_200_123_000L,
            squareMarketSnapshotJson = "{\"usdParallel\":245.0}",
            squareLastPriceSyncMillis = 1_763_200_456_000L,
            squareSyncIntervalMinutes = 30
        )
        val remoteSmsSync = com.example.cloud.CloudVaultSmsSync(
            baridiMobSmsSyncEnabled = true,
            latestSmsBalanceAmount = 74500.0,
            latestSmsBalanceUpdatedAt = 1_763_200_789_000L,
            smsBalanceHistoryJson = "[{\"amount\":74500.0}]",
            detectedSmsTaxesJson = "[{\"id\":\"t1\",\"amount\":10.0}]",
            autoAddTaxesEnabled = true
        )

        val merged = com.example.viewmodel.applyCloudVaultSettingsSafely(
            current = local,
            cloud = remote,
            overwritePreferences = true,
            cloudAssets = remoteAssets,
            cloudSmsSync = remoteSmsSync
        )
        assertTrue(merged.hasLocalAccount)
        assertEquals("Charfeddine", merged.firstName)
        assertEquals("Kaddouri", merged.lastName)
        assertEquals(120000.0, merged.salaryAmount, 0.01)
        assertEquals(27, merged.salaryPayday)
        assertEquals("TechDZ", merged.salaryEmployer)
        assertEquals("2026-11", merged.lastCreditedMonthYear)
        assertTrue(merged.biometricEnabled)
        assertEquals(60, merged.autoLockTimeoutSeconds)
        assertTrue(merged.hasCompletedPermissionsOnboarding)
        assertEquals(35000.0, merged.savingsWalletBalance, 0.01)
        assertEquals(12000.0, merged.savingsExternalBalance, 0.01)
        assertEquals("ar", merged.language)
        assertEquals("LIGHT", merged.themeMode)
        assertEquals("Charfeddine", merged.localUsername)
        assertEquals("[{\"id\":\"g1\",\"grams\":10.0}]", merged.goldAssetHoldingsJson)
        assertEquals("[{\"symbol\":\"BTC\",\"amount\":0.05}]", merged.binanceHoldingsJson)
        assertEquals("[{\"symbol\":\"BTC\",\"priceUsd\":92000.0}]", merged.binancePricesJson)
        assertEquals("{\"usdParallel\":245.0}", merged.squareMarketSnapshotJson)
        assertEquals(30, merged.squareSyncIntervalMinutes)
        assertEquals(74500.0, merged.latestSmsBalanceAmount, 0.01)
        assertEquals("[{\"amount\":74500.0}]", merged.smsBalanceHistoryJson)
        assertEquals("[{\"id\":\"t1\",\"amount\":10.0}]", merged.detectedSmsTaxesJson)
        assertTrue(merged.autoAddTaxesEnabled)

        assertEquals("6280111122223333", merged.classicCardNumber)
        assertEquals("321", merged.classicCardCvc)
        assertEquals("4152444455556666", merged.visaCardNumber)
        assertEquals("654", merged.visaCardCvc)
        assertEquals("5316777788889999", merged.thirdCardNumber)
        assertEquals("987", merged.thirdCardCvc)
        assertEquals("[{\"id\":\"k1\",\"secret\":\"top-secret\"}]", merged.vaultKeysJson)
        assertEquals("[{\"id\":\"c1\",\"rip\":\"00799999000011112222\"}]", merged.ccpAccountsJson)
        assertEquals("Solde: 50000 DA", merged.latestSmsBalanceRawSnippet)
    }

    @Test
    fun cloudSyncDedupeKeys_matchEquivalentRecordsDeterministically() {
        val txKeyA = com.example.viewmodel.buildTransactionDedupeKey(
            typeName = "EXPENSE",
            amount = 1500.0,
            category = "Food",
            title = "Lunch ",
            dateMillis = 1_763_200_000_000L
        )
        val txKeyB = com.example.viewmodel.buildTransactionDedupeKey(
            typeName = "EXPENSE",
            amount = 1500.00,
            category = "food",
            title = "lunch",
            dateMillis = 1_763_200_000_000L
        )
        assertEquals(txKeyA, txKeyB)

        val debtKeyA = com.example.viewmodel.buildDebtDedupeKey(
            typeName = "OWED_TO_ME",
            personName = "Karim ",
            amount = 4200.0,
            createdDateMillis = 1_763_100_000_000L
        )
        val debtKeyB = com.example.viewmodel.buildDebtDedupeKey(
            typeName = "OWED_TO_ME",
            personName = "karim",
            amount = 4200.0,
            createdDateMillis = 1_763_100_000_000L
        )
        assertEquals(debtKeyA, debtKeyB)
    }

    @Test
    fun cloudVaultSecretsAndText_roundTripPerUid_andRejectWrongUidOrTampering() {
        val uidA = "user_alpha_123"
        val uidB = "user_beta_999"
        val plainSecrets = """{"classicCardNumber":"6280123456789012","vaultKeysJson":"[{\"id\":\"vk1\"}]"}"""

        val secretsEnvelope = VaultCryptoManager.encryptCloudVaultSecrets(plainSecrets, uidA)
        assertTrue(VaultCryptoManager.isCloudSecretsEnvelope(secretsEnvelope))
        assertFalse(secretsEnvelope.contains("6280123456789012"))
        assertEquals(plainSecrets, VaultCryptoManager.decryptCloudVaultSecrets(secretsEnvelope, uidA))
        assertNull(VaultCryptoManager.decryptCloudVaultSecrets(secretsEnvelope, uidB))
        assertNull(VaultCryptoManager.decryptCloudVaultSecrets(secretsEnvelope.replace("a", "b"), uidA))

        val smsBody = "Votre compte CCP a ete debite de 4500.00 DA. Nouveau solde: 51200.00 DA"
        val encryptedSms = VaultCryptoManager.encryptCloudText(smsBody, uidA)
        assertFalse(encryptedSms.contains("51200.00"))
        assertEquals(smsBody, VaultCryptoManager.decryptCloudText(encryptedSms, uidA))
        assertNull(VaultCryptoManager.decryptCloudText(encryptedSms, uidB))
    }
}
