package com.example

import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.security.VaultCryptoManager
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
class CloudSessionIsolationUnitTest {

    @Test
    fun applyCloudVaultSettingsSafely_restoresDecryptedSecretsAndOverridesAllPreferences() {
        val previous = com.example.data.UserSettings(
            firstName = "Old",
            language = "ar",
            themeMode = "LIGHT",
            designStyle = "NEUMORPHISM",
            classicCardNumber = "6280000000000000",
            vaultKeysJson = "[{\"id\":\"old_key\"}]"
        )
        val cloud = com.example.cloud.CloudVaultSettings(
            firstName = "Amine",
            lastName = "Belaid",
            language = "en",
            themeMode = "DARK",
            designStyle = "LIQUID_GLASS",
            lastBackupTimestamp = 1_764_000_000_000L
        )
        val secrets = com.example.cloud.DecryptedCloudVaultSecrets(
            classicCardNumber = "6280111122223333",
            classicCardCvc = "901",
            visaCardNumber = "4152111122223333",
            visaCardCvc = "402",
            thirdCardNumber = "5316111122223333",
            thirdCardCvc = "703",
            vaultKeysJson = "[{\"id\":\"cloud_k1\",\"secret\":\"s1\"}]",
            ccpAccountsJson = "[{\"id\":\"ccp_1\",\"rip\":\"00799999000111222333\"}]",
            latestSmsBalanceRawSnippet = "Solde: 82500.00 DA"
        )

        val restored = com.example.viewmodel.applyCloudVaultSettingsSafely(
            current = previous,
            cloud = cloud,
            overwritePreferences = true,
            cloudSecrets = secrets
        )
        assertEquals("Amine", restored.firstName)
        assertEquals("en", restored.language)
        assertEquals("DARK", restored.themeMode)
        assertEquals("LIQUID_GLASS", restored.designStyle)
        assertEquals(1_764_000_000_000L, restored.lastBackupTimestamp)
        assertEquals("6280111122223333", restored.classicCardNumber)
        assertEquals("901", restored.classicCardCvc)
        assertEquals("4152111122223333", restored.visaCardNumber)
        assertEquals("703", restored.thirdCardCvc)
        assertEquals("[{\"id\":\"cloud_k1\",\"secret\":\"s1\"}]", restored.vaultKeysJson)
        assertEquals("[{\"id\":\"ccp_1\",\"rip\":\"00799999000111222333\"}]", restored.ccpAccountsJson)
        assertEquals("Solde: 82500.00 DA", restored.latestSmsBalanceRawSnippet)
    }

    @Test
    fun preferencesManager_isolatesCloudMemoryFromGuestPrefsAndWipesOnSignOut() {
        val appContext = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        com.example.data.SessionMetaStore.setSessionRealm(appContext, com.example.data.SessionMetaStore.REALM_GUEST)
        val prefs = com.example.data.PreferencesManager(appContext)
        prefs.switchToGuestMode(activateAccount = true)
        prefs.updateSettings {
            it.copy(
                localUsername = "GuestUser",
                language = "en",
                themeMode = "DARK",
                salaryAmount = 42000.0
            )
        }

        com.example.data.SessionMetaStore.setSessionRealm(appContext, com.example.data.SessionMetaStore.REALM_CLOUD, "cloud_uid_1")
        prefs.switchToCloudMemoryMode(
            com.example.data.UserSettings(
                hasLocalAccount = true,
                localUsername = "CloudUserA",
                language = "ar",
                themeMode = "LIGHT",
                salaryAmount = 195000.0,
                classicCardNumber = "6280999988887777"
            )
        )
        prefs.updateSettings { it.copy(savingsWalletBalance = 75000.0) }
        assertEquals("CloudUserA", prefs.settingsFlow.value.localUsername)
        assertEquals(75000.0, prefs.settingsFlow.value.savingsWalletBalance, 0.01)

        val guestDisk = appContext.getSharedPreferences("vaultix_guest_prefs", android.content.Context.MODE_PRIVATE)
        assertEquals("GuestUser", guestDisk.getString("local_username_v1", ""))
        assertEquals("en", guestDisk.getString("app_language", ""))
        assertFalse(guestDisk.all.values.any { it.toString().contains("CloudUserA") })
        assertFalse(guestDisk.all.values.any { it.toString().contains("6280999988887777") })

        com.example.data.SessionMetaStore.setSessionRealm(appContext, com.example.data.SessionMetaStore.REALM_NONE)
        prefs.switchToSignedOutMode(resetAuthUiPreferences = true)
        assertFalse(prefs.settingsFlow.value.hasLocalAccount)
        assertEquals("", prefs.settingsFlow.value.localUsername)
        assertEquals("", prefs.settingsFlow.value.classicCardNumber)
        assertEquals(0.0, prefs.settingsFlow.value.savingsWalletBalance, 0.01)
        assertEquals("en", prefs.settingsFlow.value.language)
        assertEquals("DARK", prefs.settingsFlow.value.themeMode)

        prefs.switchToGuestMode()
        assertEquals("GuestUser", prefs.settingsFlow.value.localUsername)
        assertEquals(42000.0, prefs.settingsFlow.value.salaryAmount, 0.01)
    }

    @Test
    fun resolveStartupRealm_defaultsToNoneOnFreshInstallAndGuestOnlyWhenGuestAccountExists() {
        val appContext = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val metaPrefs = appContext.getSharedPreferences("vaultix_session_meta", android.content.Context.MODE_PRIVATE)
        val guestPrefs = appContext.getSharedPreferences("vaultix_guest_prefs", android.content.Context.MODE_PRIVATE)
        metaPrefs.edit().clear().commit()
        guestPrefs.edit().clear().commit()

        assertEquals(
            com.example.data.SessionMetaStore.REALM_NONE,
            com.example.data.SessionMetaStore.resolveStartupRealm(appContext)
        )

        guestPrefs.edit().putBoolean("has_local_account_v1", true).commit()
        assertEquals(
            com.example.data.SessionMetaStore.REALM_GUEST,
            com.example.data.SessionMetaStore.resolveStartupRealm(appContext)
        )

        com.example.data.SessionMetaStore.setSessionRealm(appContext, com.example.data.SessionMetaStore.REALM_CLOUD, "uid_a")
        assertEquals(
            com.example.data.SessionMetaStore.REALM_CLOUD,
            com.example.data.SessionMetaStore.resolveStartupRealm(appContext)
        )
    }

    @Test
    fun cloudSessionSignOut_immediatelyWipesCloudRamRecordsAndPreservesGuest() {
        kotlinx.coroutines.runBlocking {
            val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
            val metaPrefs = app.getSharedPreferences("vaultix_session_meta", android.content.Context.MODE_PRIVATE)
            val guestPrefs = app.getSharedPreferences("vaultix_guest_prefs", android.content.Context.MODE_PRIVATE)
            metaPrefs.edit().clear().commit()
            guestPrefs.edit().clear().commit()

            val cloudDb = com.example.data.AppDatabase.getCloudSessionDatabase(app)
            val guestDb = com.example.data.AppDatabase.getDatabase(app)
            cloudDb.appDao().clearAllTransactions()
            guestDb.appDao().clearAllTransactions()

            guestDb.appDao().insertTransaction(
                TransactionEntity(
                    type = TransactionType.INCOME,
                    amount = 5000.0,
                    category = "salary",
                    title = "Guest Tx",
                    note = "",
                    dateMillis = 1_763_200_000_000L
                )
            )
            cloudDb.appDao().insertTransaction(
                TransactionEntity(
                    type = TransactionType.EXPENSE,
                    amount = 12345.0,
                    category = "shopping",
                    title = "Account A Secret Purchase",
                    note = "",
                    dateMillis = 1_763_200_000_000L
                )
            )

            com.example.data.SessionMetaStore.setSessionRealm(
                app,
                com.example.data.SessionMetaStore.REALM_NONE
            )
            val vm = com.example.viewmodel.VaultixViewModel(app)
            kotlinx.coroutines.delay(150L)

            vm.signOutToAuthScreen()
            kotlinx.coroutines.delay(150L)
            assertEquals(0, vm.allTransactions.value.size)
            assertEquals(0, cloudDb.appDao().getAllTransactionsList().size)
            assertFalse(vm.settings.value.hasLocalAccount)

            cloudDb.appDao().insertTransaction(
                TransactionEntity(
                    type = TransactionType.EXPENSE,
                    amount = 9999.0,
                    category = "food",
                    title = "Account A Second Purchase",
                    note = "",
                    dateMillis = 1_763_200_000_000L
                )
            )
            vm.signOutGoogleAccount(app, clearQuickResume = true)
            kotlinx.coroutines.delay(150L)
            assertEquals(0, vm.allTransactions.value.size)
            assertEquals(0, cloudDb.appDao().getAllTransactionsList().size)
            assertEquals(1, guestDb.appDao().getAllTransactionsList().size)
        }
    }

    @Test
    fun cloudPulledVault_detectsProfileOnlyAsExistingCloudData() {
        val emptyPull = com.example.cloud.CloudPulledVault(
            profile = null,
            settings = null,
            assets = null,
            smsSync = null,
            secrets = null,
            transactions = emptyList(),
            debts = emptyList(),
            archivedSms = emptyList()
        )
        assertFalse(emptyPull.hasExistingCloudData())

        val profileOnlyPull = emptyPull.copy(
            profile = com.example.cloud.CloudUserProfile(
                userId = "uid_profile_only",
                firstName = "Charfeddine",
                lastName = "Kaddouri",
                localUsername = "charfeddine"
            )
        )
        assertTrue(profileOnlyPull.hasExistingCloudData())
    }

    @Test
    fun computeCloudSyncedSettingsFingerprint_changesForAllSensitiveAndProfileFields() {
        val baseline = com.example.data.UserSettings()
        val baselineHash = com.example.viewmodel.computeCloudSyncedSettingsFingerprint(baseline)

        val variants = listOf(
            baseline.copy(vaultKeysJson = """[{"id":"k1","label":"Gmail","secret":"Abc#123"}]"""),
            baseline.copy(ccpAccountsJson = """[{"id":"c1","rip":"00799999001234567890","label":"CCP"}]"""),
            baseline.copy(firstName = "Charfeddine"),
            baseline.copy(lastName = "Kaddouri"),
            baseline.copy(localUsername = "charfeddine_dz"),
            baseline.copy(localWilayaCode = "16"),
            baseline.copy(localWilayaName = "Alger"),
            baseline.copy(localCommuneName = "Hydra"),
            baseline.copy(classicCardNumber = "6280111122223333"),
            baseline.copy(visaCardNumber = "4152111122223333"),
            baseline.copy(thirdCardNumber = "5316111122223333"),
            baseline.copy(themeMode = "LIGHT"),
            baseline.copy(language = "ar"),
            baseline.copy(designStyle = "MINIMAL_MONO")
        )

        variants.forEach { modified ->
            assertNotEquals(
                baselineHash,
                com.example.viewmodel.computeCloudSyncedSettingsFingerprint(modified)
            )
        }
    }

    @Test
    fun buildEncryptedSecretsEnvelope_roundTripsKeysCcpsAndArabicLabelsPerUid() {
        val uid = "uid_secrets_arabic_test"
        val richKeys = """[{"id":"vk1","service":"حساب البريد","username":"user@dz.com","secret":"P@ss#2026!"}]"""
        val richCcps = """[{"id":"ccp1","holder":"شرف الدين","rip":"00799999004455667788","key":"42"}]"""
        val settings = com.example.data.UserSettings(
            classicCardNumber = "6280111122223333",
            classicCardCvc = "321",
            visaCardNumber = "4152444455556666",
            visaCardCvc = "654",
            thirdCardNumber = "5316777788889999",
            thirdCardCvc = "987",
            vaultKeysJson = richKeys,
            ccpAccountsJson = richCcps,
            latestSmsBalanceRawSnippet = "الرصيد الجديد: 120000.00 دج"
        )

        val envelope = com.example.cloud.VaultixCloudRepository.buildEncryptedSecretsEnvelope(uid, settings, avatarBase64 = "avatar_b64_sample")
        assertTrue(VaultCryptoManager.isCloudSecretsEnvelope(envelope))
        val plain = VaultCryptoManager.decryptCloudVaultSecrets(envelope, uid)
        assertNotNull(plain)
        val obj = org.json.JSONObject(plain!!)
        assertEquals(richKeys, obj.getString("vaultKeysJson"))
        assertEquals(richCcps, obj.getString("ccpAccountsJson"))
        assertEquals("6280111122223333", obj.getString("classicCardNumber"))
        assertEquals("321", obj.getString("classicCardCvc"))
        assertEquals("4152444455556666", obj.getString("visaCardNumber"))
        assertEquals("987", obj.getString("thirdCardCvc"))
        assertEquals("avatar_b64_sample", obj.getString("avatarBase64"))
        assertNull(VaultCryptoManager.decryptCloudVaultSecrets(envelope, "other_uid"))
    }

    @Test
    fun cloudSessionColdLaunch_neverShowsRestoringOverlayByDefault() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        com.example.data.SessionMetaStore.setSessionRealm(
            app,
            com.example.data.SessionMetaStore.REALM_CLOUD,
            "cold_launch_test_uid"
        )
        val vm = com.example.viewmodel.VaultixViewModel(app)
        assertFalse(vm.isRestoringCloudSession.value)
        assertEquals("cloud_cold_launch_test_uid", vm.activeVaultSessionKey.value)
    }

    @Test
    fun cardHubOrder_preservesExactThreeSlotOrderingAcrossCloudSerialization() {
        val customOrder = listOf(
            com.example.data.CardHubSlot.THIRD,
            com.example.data.CardHubSlot.CLASSIC,
            com.example.data.CardHubSlot.VISA
        )
        val encoded = com.example.data.CardHubOrder.encode(customOrder)
        val parsed = com.example.data.CardHubOrder.parse(encoded)
        assertEquals(customOrder, parsed)

        val partialParsed = com.example.data.CardHubOrder.parse("""["THIRD"]""")
        assertEquals(
            listOf(
                com.example.data.CardHubSlot.THIRD,
                com.example.data.CardHubSlot.CLASSIC,
                com.example.data.CardHubSlot.VISA
            ),
            partialParsed
        )
    }

    @Test
    fun activeVaultSessionKey_isolatesGuestAndSignedOutRealms() {
        kotlinx.coroutines.runBlocking {
            val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
            val metaPrefs = app.getSharedPreferences("vaultix_session_meta", android.content.Context.MODE_PRIVATE)
            val guestPrefs = app.getSharedPreferences("vaultix_guest_prefs", android.content.Context.MODE_PRIVATE)
            metaPrefs.edit().clear().commit()
            guestPrefs.edit().clear().commit()

            com.example.data.SessionMetaStore.setSessionRealm(app, com.example.data.SessionMetaStore.REALM_NONE)
            val vm = com.example.viewmodel.VaultixViewModel(app)
            assertEquals("signed_out", vm.activeVaultSessionKey.value)

            vm.activateLocalAccount(username = "guest_user")
            kotlinx.coroutines.delay(150L)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            assertEquals("guest_local", vm.activeVaultSessionKey.value)

            vm.signOutToAuthScreen()
            kotlinx.coroutines.delay(150L)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            assertEquals("signed_out", vm.activeVaultSessionKey.value)
        }
    }

    @Test
    fun webSyncPinEnvelope_roundTripsAndRejectsWrongPinOrUid() {
        val uid = "uid_web_sync_test_01"
        val pin = "482910"
        val envelope = com.example.security.VaultCryptoManager.encryptWebPinEnvelope(pin, uid)

        assertEquals("VAULTIX_WEB_GCM_V1", envelope["format"])
        assertEquals("PBKDF2-SHA256", envelope["kdf"])
        assertEquals(150_000, envelope["iterations"])

        assertEquals(
            "{\"ok\":true}",
            com.example.security.VaultCryptoManager.decryptWebPinEnvelope(pin, uid, envelope)
        )
        assertNull(com.example.security.VaultCryptoManager.decryptWebPinEnvelope("000000", uid, envelope))
        assertNull(com.example.security.VaultCryptoManager.decryptWebPinEnvelope(pin, "other_uid", envelope))
    }
}
