package com.example

import com.example.cloud.CloudPendingSyncCache
import com.example.cloud.CloudPulledVault
import com.example.cloud.CloudSyncUiState
import com.example.data.ArchivedAlgPosteSmsEntity
import com.example.data.DebtEntity
import com.example.data.DebtType
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.data.UserSettings
import com.example.viewmodel.StorageRealm
import com.example.viewmodel.SyncState
import com.example.viewmodel.computeCloudSyncedArchivedSmsFingerprint
import com.example.viewmodel.computeCloudSyncedDebtsFingerprint
import com.example.viewmodel.computeCloudSyncedSettingsFingerprint
import com.example.viewmodel.computeCloudSyncedTransactionsFingerprint
import com.example.viewmodel.resolveHomeSyncUiFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SalaryAndCloudSyncUnitTest {

    @Test
    fun transactionsFingerprintIsOrderIndependentAndDetectsSingleFieldEdits() {
        val tx1 = TransactionEntity(
            id = 10L,
            type = TransactionType.INCOME,
            amount = 95000.0,
            category = "Salary",
            title = "Salary — Sonatrach",
            note = "Monthly salary",
            dateMillis = 1_700_000_000_000L,
            isSalaryCredit = true,
            isPaidFromSavings = false
        )
        val tx2 = TransactionEntity(
            id = 11L,
            type = TransactionType.EXPENSE,
            amount = 3200.0,
            category = "Food",
            title = "Groceries",
            note = "",
            dateMillis = 1_700_050_000_000L,
            isSalaryCredit = false,
            isPaidFromSavings = false
        )

        val base = computeCloudSyncedTransactionsFingerprint(listOf(tx1, tx2))
        val reversedOrder = computeCloudSyncedTransactionsFingerprint(listOf(tx2, tx1))
        assertEquals(base, reversedOrder)

        assertNotEquals(base, computeCloudSyncedTransactionsFingerprint(listOf(tx1)))
        assertNotEquals(base, computeCloudSyncedTransactionsFingerprint(listOf(tx1.copy(amount = 95001.0), tx2)))
        assertNotEquals(base, computeCloudSyncedTransactionsFingerprint(listOf(tx1.copy(title = "Salary — Updated"), tx2)))
        assertNotEquals(base, computeCloudSyncedTransactionsFingerprint(listOf(tx1.copy(note = "Edited note"), tx2)))
        assertNotEquals(base, computeCloudSyncedTransactionsFingerprint(listOf(tx1.copy(dateMillis = 1_700_000_000_001L), tx2)))
        assertNotEquals(base, computeCloudSyncedTransactionsFingerprint(listOf(tx1.copy(isSalaryCredit = false), tx2)))
    }

    @Test
    fun debtsFingerprintIsOrderIndependentAndDetectsFieldEdits() {
        val debt1 = DebtEntity(
            id = 1L,
            type = DebtType.OWED_BY_ME,
            personName = "Karim",
            amount = 20000.0,
            note = "Rent",
            dueDateMillis = 1_700_100_000_000L,
            autoPayOnDueDate = true,
            isPaid = false,
            paidDateMillis = null,
            createdDateMillis = 1_700_000_000_000L,
            isRecurringMonthlyInstallment = false,
            monthlyInstallmentAmount = 0.0,
            installmentDayOfMonth = 1,
            remainingAmount = 20000.0,
            lastInstallmentCreditedMonth = ""
        )
        val debt2 = DebtEntity(
            id = 2L,
            type = DebtType.OWED_TO_ME,
            personName = "Amine",
            amount = 15000.0,
            dueDateMillis = 1_700_200_000_000L,
            createdDateMillis = 1_700_010_000_000L,
            isRecurringMonthlyInstallment = true,
            monthlyInstallmentAmount = 5000.0,
            installmentDayOfMonth = 5,
            remainingAmount = 10000.0,
            lastInstallmentCreditedMonth = "2026-11"
        )

        val base = computeCloudSyncedDebtsFingerprint(listOf(debt1, debt2))
        assertEquals(base, computeCloudSyncedDebtsFingerprint(listOf(debt2, debt1)))

        assertNotEquals(base, computeCloudSyncedDebtsFingerprint(listOf(debt1)))
        assertNotEquals(base, computeCloudSyncedDebtsFingerprint(listOf(debt1.copy(remainingAmount = 15000.0), debt2)))
        assertNotEquals(base, computeCloudSyncedDebtsFingerprint(listOf(debt1.copy(isPaid = true), debt2)))
        assertNotEquals(base, computeCloudSyncedDebtsFingerprint(listOf(debt1, debt2.copy(lastInstallmentCreditedMonth = "2026-12"))))
    }

    @Test
    fun archivedSmsFingerprintIsOrderIndependentAndDetectsEdits() {
        val sms1 = ArchivedAlgPosteSmsEntity(
            id = "sms_1",
            sender = "ALG Poste",
            rawBody = "Solde: 120000.00 DA",
            receivedAtMillis = 1_700_000_000_000L,
            capturedAtMillis = 1_700_000_001_000L,
            captureSource = "INBOX",
            extractedBalance = 120000.0,
            extractedTxAmount = 50000.0,
            extractedIsExpense = false,
            hasExplicitFeeKeyword = false,
            matchedRule = "SOLDE_CREDIT",
            studyStatus = "FULL_MATCH"
        )
        val sms2 = ArchivedAlgPosteSmsEntity(
            id = "sms_2",
            sender = "BaridiMob",
            rawBody = "Debit: 1500.00 DA",
            receivedAtMillis = 1_700_010_000_000L,
            capturedAtMillis = 1_700_010_001_000L,
            captureSource = "RECEIVER",
            extractedBalance = 118500.0,
            extractedTxAmount = 1500.0,
            extractedIsExpense = true,
            hasExplicitFeeKeyword = true,
            matchedRule = "DEBIT_FEE",
            studyStatus = "FULL_MATCH"
        )

        val base = computeCloudSyncedArchivedSmsFingerprint(listOf(sms1, sms2))
        assertEquals(base, computeCloudSyncedArchivedSmsFingerprint(listOf(sms2, sms1)))
        assertNotEquals(base, computeCloudSyncedArchivedSmsFingerprint(listOf(sms1.copy(extractedBalance = 120500.0), sms2)))
        assertNotEquals(base, computeCloudSyncedArchivedSmsFingerprint(listOf(sms1)))
    }

    @Test
    fun settingsFingerprintDetectsAllSalarySchedulerChanges() {
        val base = UserSettings(
            hasLocalAccount = true,
            salaryAmount = 80000.0,
            salaryPayday = 1,
            salaryEmployer = "Algerie Telecom",
            salaryAutoCredit = true,
            lastCreditedMonthYear = "2026-11"
        )
        val fp = computeCloudSyncedSettingsFingerprint(base)

        assertNotEquals(fp, computeCloudSyncedSettingsFingerprint(base.copy(salaryAmount = 85000.0)))
        assertNotEquals(fp, computeCloudSyncedSettingsFingerprint(base.copy(salaryPayday = 25)))
        assertNotEquals(fp, computeCloudSyncedSettingsFingerprint(base.copy(salaryEmployer = "Sonelgaz")))
        assertNotEquals(fp, computeCloudSyncedSettingsFingerprint(base.copy(salaryAutoCredit = false)))
        assertNotEquals(fp, computeCloudSyncedSettingsFingerprint(base.copy(lastCreditedMonthYear = "2026-12")))
    }

    @Test
    fun cloudPendingSyncCachePreservesSalaryEditsAndCreditedMonthDuringMerge() {
        val cloudSettings = UserSettings(
            hasLocalAccount = true,
            salaryAmount = 70000.0,
            salaryPayday = 5,
            salaryEmployer = "Old Employer",
            salaryAutoCredit = true,
            lastCreditedMonthYear = "2026-11"
        )
        val localEdited = cloudSettings.copy(
            salaryAmount = 92000.0,
            salaryPayday = 15,
            salaryEmployer = "New Employer",
            salaryAutoCredit = false,
            lastCreditedMonthYear = "2026-12"
        )

        val dirty = CloudPendingSyncCache.computeChangedSettingFields(cloudSettings, localEdited)
        assertTrue(dirty.containsAll(setOf("salaryAmount", "salaryPayday", "salaryEmployer", "salaryAutoCredit", "lastCreditedMonthYear")))

        val merged = CloudPendingSyncCache.mergeCloudAndLocalSettings(
            cloud = cloudSettings,
            localPending = localEdited,
            preferLocalAppearance = false,
            dirtyFields = dirty
        )

        assertEquals(92000.0, merged.salaryAmount, 0.001)
        assertEquals(15, merged.salaryPayday)
        assertEquals("New Employer", merged.salaryEmployer)
        assertEquals(false, merged.salaryAutoCredit)
        assertEquals("2026-12", merged.lastCreditedMonthYear)
    }

    @Test
    fun settingsFingerprintAndDirtyTrackingCoverAllMajorVaultSections() {
        val base = UserSettings(hasLocalAccount = true)
        val baseFp = computeCloudSyncedSettingsFingerprint(base)

        val variants = listOf(
            base.copy(liquidGlassLabEnabled = true) to "liquidGlassLabEnabled",
            base.copy(smsBalanceHistoryJson = "[{\"id\":\"1\"}]") to "smsBalanceHistoryJson",
            base.copy(latestSmsBalanceAmount = 42000.0) to "latestSmsBalanceAmount",
            base.copy(goldAssetHoldingsJson = "[{\"id\":\"g1\"}]") to "goldAssetHoldingsJson",
            base.copy(binanceHoldingsJson = "[{\"id\":\"b1\"}]") to "binanceHoldingsJson",
            base.copy(vaultKeysJson = "[{\"id\":\"k1\"}]") to "vaultKeysJson",
            base.copy(ccpAccountsJson = "[{\"id\":\"c1\"}]") to "ccpAccountsJson"
        )

        for ((updated, expectedField) in variants) {
            assertNotEquals(
                "Fingerprint did not change for $expectedField",
                baseFp,
                computeCloudSyncedSettingsFingerprint(updated)
            )
            val dirty = CloudPendingSyncCache.computeChangedSettingFields(base, updated)
            assertTrue(
                "Dirty field $expectedField was not tracked",
                expectedField in dirty
            )
        }
    }

    @Test
    fun homeSyncFlagsStaySyncedAfterSnapshotLoadedDespiteBackgroundPushErrorsOrRetries() {
        val afterPushError = resolveHomeSyncUiFlags(
            realm = StorageRealm.CLOUD_MEMORY,
            initialPending = false,
            restoring = false,
            retrySyncing = false,
            cloudState = CloudSyncUiState.Error("Permission denied"),
            snapshotSynced = true
        )
        assertFalse(afterPushError.isSyncing)
        assertTrue(afterPushError.isSynced)
        assertEquals(SyncState.SYNCED, afterPushError.syncState)

        val duringBackgroundPush = resolveHomeSyncUiFlags(
            realm = StorageRealm.CLOUD_MEMORY,
            initialPending = false,
            restoring = false,
            retrySyncing = false,
            cloudState = CloudSyncUiState.Syncing,
            snapshotSynced = true
        )
        assertFalse(duringBackgroundPush.isSyncing)
        assertTrue(duringBackgroundPush.isSynced)
        assertEquals(SyncState.SYNCED, duringBackgroundPush.syncState)

        val duringManualRetryAfterLoad = resolveHomeSyncUiFlags(
            realm = StorageRealm.CLOUD_MEMORY,
            initialPending = false,
            restoring = false,
            retrySyncing = true,
            cloudState = CloudSyncUiState.Syncing,
            snapshotSynced = true
        )
        assertFalse(duringManualRetryAfterLoad.isSyncing)
        assertTrue(duringManualRetryAfterLoad.isSynced)
        assertEquals(SyncState.SYNCED, duringManualRetryAfterLoad.syncState)
    }

    @Test
    fun homeSyncFlagsShowSkeletonBeforeInitialSnapshotAndForSignedOutRealm() {
        val coldLaunchSyncing = resolveHomeSyncUiFlags(
            realm = StorageRealm.CLOUD_MEMORY,
            initialPending = true,
            restoring = false,
            retrySyncing = false,
            cloudState = CloudSyncUiState.Syncing,
            snapshotSynced = false
        )
        assertTrue(coldLaunchSyncing.isSyncing)
        assertFalse(coldLaunchSyncing.isSynced)
        assertEquals(SyncState.SYNCING, coldLaunchSyncing.syncState)

        val coldLaunchFailed = resolveHomeSyncUiFlags(
            realm = StorageRealm.CLOUD_MEMORY,
            initialPending = false,
            restoring = false,
            retrySyncing = false,
            cloudState = CloudSyncUiState.Error("Offline"),
            snapshotSynced = false
        )
        assertFalse(coldLaunchFailed.isSyncing)
        assertFalse(coldLaunchFailed.isSynced)
        assertEquals(SyncState.NO_SYNC_OFFLINE, coldLaunchFailed.syncState)

        val explicitRestore = resolveHomeSyncUiFlags(
            realm = StorageRealm.CLOUD_MEMORY,
            initialPending = false,
            restoring = true,
            retrySyncing = false,
            cloudState = CloudSyncUiState.Syncing,
            snapshotSynced = true
        )
        assertTrue(explicitRestore.isSyncing)
        assertFalse(explicitRestore.isSynced)
        assertEquals(SyncState.SYNCING, explicitRestore.syncState)

        val guestRealm = resolveHomeSyncUiFlags(
            realm = StorageRealm.GUEST,
            initialPending = true,
            restoring = false,
            retrySyncing = false,
            cloudState = CloudSyncUiState.Error("Unused"),
            snapshotSynced = false
        )
        assertFalse(guestRealm.isSyncing)
        assertTrue(guestRealm.isSynced)
        assertEquals(SyncState.SYNCED, guestRealm.syncState)

        val signedOutRealm = resolveHomeSyncUiFlags(
            realm = StorageRealm.SIGNED_OUT,
            initialPending = false,
            restoring = false,
            retrySyncing = false,
            cloudState = CloudSyncUiState.Idle,
            snapshotSynced = false
        )
        assertFalse(signedOutRealm.isSyncing)
        assertFalse(signedOutRealm.isSynced)
        assertEquals(SyncState.NO_SYNC_OFFLINE, signedOutRealm.syncState)
    }

    @Test
    fun cloudPulledVaultTreatsSecretsDecryptionFailureAsExistingData() {
        val emptyVault = CloudPulledVault(
            profile = null,
            settings = null,
            secretsDecryptionFailed = false,
            transactions = emptyList(),
            debts = emptyList()
        )
        assertFalse(emptyVault.hasExistingCloudData())

        val unreadableSecretsVault = emptyVault.copy(secretsDecryptionFailed = true)
        assertTrue(unreadableSecretsVault.hasExistingCloudData())
    }
}
