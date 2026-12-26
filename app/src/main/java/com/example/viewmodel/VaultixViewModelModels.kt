package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.ArchivedAlgPosteSmsEntity
import com.example.data.DebtEntity
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.data.UserSettings
import java.util.Calendar
import java.util.Locale
import com.example.sms.SmsTaxAnomalyEntry
import com.example.sms.TaxExpenseAutoLogger
import com.example.cloud.CloudSyncUiState
import com.example.cloud.CloudVaultAssets
import com.example.cloud.CloudVaultSettings
import com.example.cloud.CloudVaultSmsSync
import com.example.cloud.DecryptedCloudVaultSecrets
import kotlin.math.roundToLong


data class FinancialSummary(
    val totalBalance: Double = 0.0,
    val grossBalance: Double = 0.0,
    val savingsBalance: Double = 0.0,
    val monthlyIncome: Double = 0.0,
    val monthlyExpenses: Double = 0.0,
    val pendingDebtsOwedByMe: Double = 0.0,
    val pendingDebtsOwedToMe: Double = 0.0
)

/**
 * Computes the active monthly billing cycle [startInclusiveMillis, endExclusiveMillis)
 * anchored to the user's configured Payday (day of month, clamped to each month's actual length).
 */
fun computeSalaryCycleBoundsMillis(
    referenceMillis: Long,
    paydayOfMonth: Int,
    timeZone: java.util.TimeZone = java.util.TimeZone.getDefault()
): Pair<Long, Long> {
    val safePayday = paydayOfMonth.coerceIn(1, 31)

    fun startOfCycleDay(year: Int, month: Int): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        cal.set(Calendar.DAY_OF_MONTH, safePayday.coerceIn(1, maxDay))
        return cal.timeInMillis
    }

    val nowCal = Calendar.getInstance(timeZone).apply { timeInMillis = referenceMillis }
    val year = nowCal.get(Calendar.YEAR)
    val month = nowCal.get(Calendar.MONTH)
    val day = nowCal.get(Calendar.DAY_OF_MONTH)
    val thisMonthPayday = safePayday.coerceIn(1, nowCal.getActualMaximum(Calendar.DAY_OF_MONTH))

    val startYear: Int
    val startMonth: Int
    val endYear: Int
    val endMonth: Int

    if (day >= thisMonthPayday) {
        startYear = year
        startMonth = month
        if (month == Calendar.DECEMBER) {
            endYear = year + 1
            endMonth = Calendar.JANUARY
        } else {
            endYear = year
            endMonth = month + 1
        }
    } else {
        endYear = year
        endMonth = month
        if (month == Calendar.JANUARY) {
            startYear = year - 1
            startMonth = Calendar.DECEMBER
        } else {
            startYear = year
            startMonth = month - 1
        }
    }

    return startOfCycleDay(startYear, startMonth) to startOfCycleDay(endYear, endMonth)
}

enum class BackupRestoreOutcome {
    SUCCESS,
    WRONG_PASSWORD_OR_TAMPERED,
    INVALID_FORMAT
}

internal fun isTaxAnomalyAlreadyLoggedInTransactions(
    anomaly: SmsTaxAnomalyEntry,
    existingTransactions: List<TransactionEntity>
): Boolean = TaxExpenseAutoLogger.isTaxAnomalyAlreadyLogged(anomaly, existingTransactions)

internal fun findUnloggedTaxAnomaliesForExpenses(
    anomalies: List<SmsTaxAnomalyEntry>,
    existingTransactions: List<TransactionEntity>,
    minTimestampMillis: Long = 0L
): List<SmsTaxAnomalyEntry> = TaxExpenseAutoLogger.findUnloggedTaxAnomalies(
    anomalies = anomalies,
    existingTransactions = existingTransactions,
    minTimestampMillis = minTimestampMillis
)

internal fun computeSavingsBalanceAfterTransactionDelete(
    transaction: TransactionEntity,
    currentSavings: Double
): Double {
    val safeSavings = if (currentSavings.isFinite()) currentSavings.coerceAtLeast(0.0) else 0.0
    return if (
        transaction.type == TransactionType.EXPENSE &&
        transaction.isPaidFromSavings &&
        transaction.amount.isFinite() &&
        transaction.amount > 0.0
    ) {
        safeSavings + transaction.amount
    } else {
        safeSavings
    }
}

enum class AuthTransitionKind {
    SIGN_IN,
    SIGN_UP
}

sealed interface AuthTransitionState {
    data object None : AuthTransitionState
    data class Active(
        val kind: AuthTransitionKind,
        val displayName: String,
        val isCompleted: Boolean = false
    ) : AuthTransitionState
}

enum class StorageRealm {
    GUEST,
    CLOUD_MEMORY,
    SIGNED_OUT
}

enum class SyncState {
    SYNCED,
    SYNCING,
    NO_SYNC_OFFLINE
}

internal data class HomeSyncUiFlags(
    val isSyncing: Boolean,
    val isSynced: Boolean,
    val syncState: SyncState
)

internal fun resolveHomeSyncUiFlags(
    realm: StorageRealm,
    initialPending: Boolean,
    restoring: Boolean,
    retrySyncing: Boolean,
    cloudState: CloudSyncUiState,
    snapshotSynced: Boolean
): HomeSyncUiFlags {
    if (realm == StorageRealm.GUEST) {
        return HomeSyncUiFlags(
            isSyncing = false,
            isSynced = true,
            syncState = SyncState.SYNCED
        )
    }
    if (realm == StorageRealm.SIGNED_OUT) {
        return HomeSyncUiFlags(
            isSyncing = false,
            isSynced = false,
            syncState = SyncState.NO_SYNC_OFFLINE
        )
    }
    val initialPullSyncing = initialPending ||
        restoring ||
        retrySyncing ||
        (cloudState is CloudSyncUiState.Syncing && !snapshotSynced)
    // Once a Cloud snapshot for this session is loaded in RAM, background push errors/retries
    // must never wipe the loaded Home screen back to a loading/offline skeleton.
    val synced = snapshotSynced && !restoring
    val syncState = when {
        synced -> SyncState.SYNCED
        initialPullSyncing -> SyncState.SYNCING
        else -> SyncState.NO_SYNC_OFFLINE
    }
    return HomeSyncUiFlags(
        isSyncing = initialPullSyncing && !synced,
        isSynced = synced,
        syncState = syncState
    )
}

data class SavedAuthAccount(
    val displayName: String,
    val email: String = "",
    val photoUrl: String? = null,
    val isCloudLinked: Boolean = false
)

internal fun buildTransactionDedupeKey(
    typeName: String,
    amount: Double,
    category: String,
    title: String,
    dateMillis: Long,
    sourceSmsId: String = ""
): String {
    val cleanSmsId = sourceSmsId.trim()
    if (cleanSmsId.isNotEmpty()) return "sms:$cleanSmsId"
    val cents = (amount.coerceAtLeast(0.0) * 100.0).roundToLong()
    return "$typeName|$cents|${category.trim().lowercase(Locale.US)}|${title.trim().lowercase(Locale.US)}|$dateMillis"
}

internal fun buildDebtDedupeKey(
    typeName: String,
    personName: String,
    amount: Double,
    createdDateMillis: Long
): String {
    val cents = (amount.coerceAtLeast(0.0) * 100.0).roundToLong()
    return "$typeName|${personName.trim().lowercase(Locale.US)}|$cents|$createdDateMillis"
}

internal fun applyCloudVaultSettingsSafely(
    current: UserSettings,
    cloud: CloudVaultSettings,
    overwritePreferences: Boolean = true,
    cloudAssets: CloudVaultAssets? = null,
    cloudSmsSync: CloudVaultSmsSync? = null,
    cloudSecrets: DecryptedCloudVaultSecrets? = null
): UserSettings {
    if (!overwritePreferences) return current
    val resolvedFirstName = cloud.firstName?.trim() ?: current.firstName
    val resolvedLastName = cloud.lastName?.trim() ?: current.lastName
    val resolvedUsername = cloud.localUsername?.trim() ?: current.localUsername
    val resolvedWilayaCode = cloud.localWilayaCode?.trim() ?: current.localWilayaCode
    val resolvedWilayaName = cloud.localWilayaName?.trim() ?: current.localWilayaName
    val resolvedCommuneName = cloud.localCommuneName?.trim() ?: current.localCommuneName

    return current.copy(
        hasLocalAccount = true,
        firstName = resolvedFirstName,
        lastName = resolvedLastName,
        salaryAmount = cloud.salaryAmount.takeIf { it.isFinite() && it >= 0.0 } ?: current.salaryAmount,
        salaryPayday = cloud.salaryPayday.coerceIn(1, 31),
        salaryEmployer = cloud.salaryEmployer.ifBlank { current.salaryEmployer },
        salaryAutoCredit = cloud.salaryAutoCredit,
        lastCreditedMonthYear = cloud.lastCreditedMonthYear.ifBlank { current.lastCreditedMonthYear },
        biometricEnabled = cloud.biometricEnabled,
        autoLockTimeoutSeconds = cloud.autoLockTimeoutSeconds.coerceIn(-1, 3600),
        hasCompletedPermissionsOnboarding = cloud.hasCompletedPermissionsOnboarding || current.hasCompletedPermissionsOnboarding,
        savingsWalletBalance = cloud.savingsWalletBalance.takeIf { it.isFinite() && it >= 0.0 }
            ?: current.savingsWalletBalance,
        savingsExternalBalance = cloud.savingsExternalBalance.takeIf { it.isFinite() && it >= 0.0 }
            ?: current.savingsExternalBalance,
        savingsGoalAmount = cloud.savingsGoalAmount.takeIf { it.isFinite() && it >= 0.0 }
            ?: current.savingsGoalAmount,
        savingsHistoryJson = cloud.savingsHistoryJson.ifBlank { current.savingsHistoryJson },
        includeAssetsInSavingsTotal = cloud.includeAssetsInSavingsTotal,
        goldAssetHoldingsJson = cloudAssets?.goldAssetHoldingsJson?.ifBlank { null }
            ?: cloud.goldAssetHoldingsJson.ifBlank { current.goldAssetHoldingsJson },
        binanceHoldingsJson = cloudAssets?.binanceHoldingsJson?.ifBlank { null }
            ?: cloud.binanceHoldingsJson.ifBlank { current.binanceHoldingsJson },
        binancePricesJson = cloudAssets?.binancePricesJson?.ifBlank { null } ?: current.binancePricesJson,
        binanceLastPriceSyncMillis = cloudAssets?.binanceLastPriceSyncMillis?.takeIf { it > 0L }
            ?: current.binanceLastPriceSyncMillis,
        squareMarketSnapshotJson = cloudAssets?.squareMarketSnapshotJson?.ifBlank { null }
            ?: current.squareMarketSnapshotJson,
        squareLastPriceSyncMillis = cloudAssets?.squareLastPriceSyncMillis?.takeIf { it > 0L }
            ?: current.squareLastPriceSyncMillis,
        squareDailyBaselineJson = cloudAssets?.squareDailyBaselineJson?.ifBlank { null }
            ?: current.squareDailyBaselineJson,
        squarePinnedIdsJson = cloudAssets?.squarePinnedIdsJson?.ifBlank { null }
            ?: current.squarePinnedIdsJson,
        squareSyncIntervalMinutes = cloudAssets?.squareSyncIntervalMinutes?.coerceIn(0, 1440)
            ?: current.squareSyncIntervalMinutes,
        squareEnabledSourceIdsJson = cloudAssets?.squareEnabledSourceIdsJson?.ifBlank { null }
            ?: current.squareEnabledSourceIdsJson,
        baridiMobSmsSyncEnabled = cloudSmsSync?.baridiMobSmsSyncEnabled ?: current.baridiMobSmsSyncEnabled,
        pendingSmsSuggestionsJson = cloudSmsSync?.pendingSmsSuggestionsJson?.ifBlank { null }
            ?: current.pendingSmsSuggestionsJson,
        processedSmsKeysJson = cloudSmsSync?.processedSmsKeysJson?.ifBlank { null }
            ?: current.processedSmsKeysJson,
        smsSyncBaselineTimestampMillis = cloudSmsSync?.smsSyncBaselineTimestampMillis?.coerceAtLeast(0L)
            ?: current.smsSyncBaselineTimestampMillis,
        latestSmsBalanceAmount = cloudSmsSync?.latestSmsBalanceAmount?.takeIf {
            it.isFinite() && (cloudSmsSync.latestSmsBalanceUpdatedAt > 0L || it >= 0.0)
        } ?: current.latestSmsBalanceAmount,
        latestSmsBalanceUpdatedAt = cloudSmsSync?.latestSmsBalanceUpdatedAt?.coerceAtLeast(0L)
            ?: current.latestSmsBalanceUpdatedAt,
        smsBalanceHistoryJson = cloudSmsSync?.smsBalanceHistoryJson?.ifBlank { null }
            ?: current.smsBalanceHistoryJson,
        detectedSmsTaxesJson = cloudSmsSync?.detectedSmsTaxesJson?.ifBlank { null }
            ?: current.detectedSmsTaxesJson,
        detectedFailedSmsTransactionsJson = cloudSmsSync?.detectedFailedSmsTransactionsJson?.ifBlank { null }
            ?: current.detectedFailedSmsTransactionsJson,
        dismissedFailedSmsIdsJson = cloudSmsSync?.dismissedFailedSmsIdsJson?.ifBlank { null }
            ?: current.dismissedFailedSmsIdsJson,
        autoAddTaxesEnabled = cloudSmsSync?.autoAddTaxesEnabled ?: current.autoAddTaxesEnabled,
        autoAddTaxesBaselineMillis = cloudSmsSync?.autoAddTaxesBaselineMillis?.coerceAtLeast(0L)
            ?: current.autoAddTaxesBaselineMillis,
        cardHubOrderJson = cloud.cardHubOrderJson.ifBlank { current.cardHubOrderJson },
        classicCardBankStyle = cloud.classicCardBankStyle.ifBlank { current.classicCardBankStyle },
        classicCardHolderName = cloud.classicCardHolderName.ifBlank { current.classicCardHolderName },
        classicCardExpiry = cloud.classicCardExpiry.ifBlank { current.classicCardExpiry },
        visaCardProvider = cloud.visaCardProvider.ifBlank { current.visaCardProvider },
        visaCardHolderName = cloud.visaCardHolderName.ifBlank { current.visaCardHolderName },
        visaCardExpiry = cloud.visaCardExpiry.ifBlank { current.visaCardExpiry },
        visaCardBalance = cloud.visaCardBalance.takeIf { it.isFinite() && it >= 0.0 } ?: current.visaCardBalance,
        thirdCardEnabled = cloud.thirdCardEnabled,
        thirdCardProvider = cloud.thirdCardProvider.ifBlank { current.thirdCardProvider },
        thirdCardHolderName = cloud.thirdCardHolderName.ifBlank { current.thirdCardHolderName },
        thirdCardExpiry = cloud.thirdCardExpiry.ifBlank { current.thirdCardExpiry },
        thirdCardBalance = cloud.thirdCardBalance.takeIf { it.isFinite() && it >= 0.0 } ?: current.thirdCardBalance,
        localUsername = resolvedUsername,
        localWilayaCode = resolvedWilayaCode,
        localWilayaName = resolvedWilayaName,
        localCommuneName = resolvedCommuneName,
        language = if (cloud.language == "ar") "ar" else "en",
        themeMode = cloud.themeMode.takeIf { it in setOf("DARK", "LIGHT", "SYSTEM") } ?: current.themeMode,
        designStyle = cloud.designStyle.ifBlank { current.designStyle },
        stealthMode = cloud.stealthMode,
        breathingGlowEnabled = cloud.breathingGlowEnabled,
        screenshotProtectionEnabled = cloud.screenshotProtectionEnabled,
        amoledBlackEnabled = cloud.amoledBlackEnabled,
        glassIntensity = cloud.glassIntensity.takeIf { it in setOf("TRANSLUCENT", "BALANCED", "SOLID") } ?: current.glassIntensity,
        cornerStyle = cloud.cornerStyle.takeIf { it in setOf("SHARP", "MEDIUM", "ROUNDED", "PILL") } ?: current.cornerStyle,
        fontStylePreference = cloud.fontStylePreference.takeIf { it in setOf("DEFAULT", "MODERN", "ROUNDED", "MONO") } ?: current.fontStylePreference,
        tabularNumbersEnabled = cloud.tabularNumbersEnabled,
        layoutDensity = cloud.layoutDensity.takeIf { it in setOf("COMPACT", "COMFORTABLE", "LARGE") } ?: current.layoutDensity,
        reduceMotionEnabled = cloud.reduceMotionEnabled,
        powerSavingModeEnabled = cloud.powerSavingModeEnabled,
        hapticFeedbackEnabled = cloud.hapticFeedbackEnabled,
        stealthOnLaunch = cloud.stealthOnLaunch,
        liquidGlassLabEnabled = cloud.liquidGlassLabEnabled,
        liquidGlassCornerRadiusDp = cloud.liquidGlassCornerRadiusDp.takeIf { it.isFinite() }?.toFloat()?.coerceIn(8f, 36f) ?: current.liquidGlassCornerRadiusDp,
        liquidGlassBlurRadiusDp = cloud.liquidGlassBlurRadiusDp.takeIf { it.isFinite() }?.toFloat()?.coerceIn(0f, 34f) ?: current.liquidGlassBlurRadiusDp,
        liquidGlassRefractionStrength = cloud.liquidGlassRefractionStrength.takeIf { it.isFinite() }?.toFloat()?.coerceIn(0f, 28f) ?: current.liquidGlassRefractionStrength,
        liquidGlassEdgeFalloff = cloud.liquidGlassEdgeFalloff.takeIf { it.isFinite() }?.toFloat()?.coerceIn(0.10f, 0.60f) ?: current.liquidGlassEdgeFalloff,
        liquidGlassLensZoom = cloud.liquidGlassLensZoom.takeIf { it.isFinite() }?.toFloat()?.coerceIn(0.90f, 1.15f) ?: current.liquidGlassLensZoom,
        liquidGlassRefractionCurve = cloud.liquidGlassRefractionCurve.takeIf { it.isFinite() }?.toFloat()?.coerceIn(1.0f, 4.0f) ?: current.liquidGlassRefractionCurve,
        liquidGlassChromaticDispersion = cloud.liquidGlassChromaticDispersion.takeIf { it.isFinite() }?.toFloat()?.coerceIn(0.0f, 0.30f) ?: current.liquidGlassChromaticDispersion,
        liquidGlassSpecularStrength = cloud.liquidGlassSpecularStrength.takeIf { it.isFinite() }?.toFloat()?.coerceIn(0f, 1.4f) ?: current.liquidGlassSpecularStrength,
        liquidGlassTintAlpha = cloud.liquidGlassTintAlpha.takeIf { it.isFinite() }?.toFloat()?.coerceIn(0.12f, 0.78f) ?: current.liquidGlassTintAlpha,
        liquidGlassAccentGlowAlpha = cloud.liquidGlassAccentGlowAlpha.takeIf { it.isFinite() }?.toFloat()?.coerceIn(0f, 0.50f) ?: current.liquidGlassAccentGlowAlpha,
        lastBackupTimestamp = if (cloud.lastBackupTimestamp > 0L) cloud.lastBackupTimestamp else current.lastBackupTimestamp,
        classicCardNumber = cloudSecrets?.classicCardNumber ?: current.classicCardNumber,
        classicCardCvc = cloudSecrets?.classicCardCvc ?: current.classicCardCvc,
        visaCardNumber = cloudSecrets?.visaCardNumber ?: current.visaCardNumber,
        visaCardCvc = cloudSecrets?.visaCardCvc ?: current.visaCardCvc,
        thirdCardNumber = cloudSecrets?.thirdCardNumber ?: current.thirdCardNumber,
        thirdCardCvc = cloudSecrets?.thirdCardCvc ?: current.thirdCardCvc,
        vaultKeysJson = cloudSecrets?.vaultKeysJson ?: current.vaultKeysJson,
        ccpAccountsJson = cloudSecrets?.ccpAccountsJson ?: current.ccpAccountsJson,
        latestSmsBalanceRawSnippet = cloudSecrets?.latestSmsBalanceRawSnippet ?: current.latestSmsBalanceRawSnippet
    )
}

internal fun computeCloudSyncedSettingsFingerprint(s: UserSettings): Long {
    var h = 1125899906842597L
    fun mix(v: Any?) {
        h = 31L * h + (v?.hashCode()?.toLong() ?: 0L)
    }
    mix(s.salaryAmount)
    mix(s.salaryPayday)
    mix(s.salaryEmployer)
    mix(s.salaryAutoCredit)
    mix(s.lastCreditedMonthYear)
    mix(s.biometricEnabled)
    mix(s.autoLockTimeoutSeconds)
    mix(s.language)
    mix(s.themeMode)
    mix(s.designStyle)
    mix(s.lastBackupTimestamp)
    mix(s.stealthMode)
    mix(s.savingsWalletBalance)
    mix(s.savingsExternalBalance)
    mix(s.savingsGoalAmount)
    mix(s.savingsHistoryJson)
    mix(s.includeAssetsInSavingsTotal)
    mix(s.goldAssetHoldingsJson)
    mix(s.classicCardBankStyle)
    mix(s.classicCardHolderName)
    mix(s.classicCardNumber)
    mix(s.classicCardExpiry)
    mix(s.classicCardCvc)
    mix(s.breathingGlowEnabled)
    mix(s.screenshotProtectionEnabled)
    mix(s.amoledBlackEnabled)
    mix(s.glassIntensity)
    mix(s.cornerStyle)
    mix(s.fontStylePreference)
    mix(s.tabularNumbersEnabled)
    mix(s.layoutDensity)
    mix(s.reduceMotionEnabled)
    mix(s.powerSavingModeEnabled)
    mix(s.hapticFeedbackEnabled)
    mix(s.stealthOnLaunch)
    mix(s.liquidGlassLabEnabled)
    mix(s.liquidGlassCornerRadiusDp)
    mix(s.liquidGlassBlurRadiusDp)
    mix(s.liquidGlassRefractionStrength)
    mix(s.liquidGlassEdgeFalloff)
    mix(s.liquidGlassLensZoom)
    mix(s.liquidGlassRefractionCurve)
    mix(s.liquidGlassChromaticDispersion)
    mix(s.liquidGlassSpecularStrength)
    mix(s.liquidGlassTintAlpha)
    mix(s.liquidGlassAccentGlowAlpha)
    mix(s.vaultKeysJson)
    mix(s.ccpAccountsJson)
    mix(s.visaCardProvider)
    mix(s.visaCardHolderName)
    mix(s.visaCardNumber)
    mix(s.visaCardExpiry)
    mix(s.visaCardCvc)
    mix(s.visaCardBalance)
    mix(s.thirdCardEnabled)
    mix(s.thirdCardProvider)
    mix(s.thirdCardHolderName)
    mix(s.thirdCardNumber)
    mix(s.thirdCardExpiry)
    mix(s.thirdCardCvc)
    mix(s.thirdCardBalance)
    mix(s.binanceHoldingsJson)
    mix(s.binancePricesJson)
    mix(s.binanceLastPriceSyncMillis)
    mix(s.squareMarketSnapshotJson)
    mix(s.squareLastPriceSyncMillis)
    mix(s.squareDailyBaselineJson)
    mix(s.squarePinnedIdsJson)
    mix(s.squareSyncIntervalMinutes)
    mix(s.squareEnabledSourceIdsJson)
    mix(s.baridiMobSmsSyncEnabled)
    mix(s.pendingSmsSuggestionsJson)
    mix(s.processedSmsKeysJson)
    mix(s.smsSyncBaselineTimestampMillis)
    mix(s.latestSmsBalanceAmount)
    mix(s.latestSmsBalanceUpdatedAt)
    mix(s.latestSmsBalanceRawSnippet)
    mix(s.smsBalanceHistoryJson)
    mix(s.detectedSmsTaxesJson)
    mix(s.detectedFailedSmsTransactionsJson)
    mix(s.dismissedFailedSmsIdsJson)
    mix(s.autoAddTaxesEnabled)
    mix(s.autoAddTaxesBaselineMillis)
    mix(s.hasCompletedPermissionsOnboarding)
    mix(s.firstName)
    mix(s.lastName)
    mix(s.localUsername)
    mix(s.localWilayaCode)
    mix(s.localWilayaName)
    mix(s.localCommuneName)
    mix(s.cardHubOrderJson)
    mix(s.profileAvatarPath)
    return h
}

internal fun computeCloudSyncedAppearanceFingerprint(s: UserSettings): Long {
    var h = 1125899906842597L
    fun mix(v: Any?) {
        h = 31L * h + (v?.hashCode()?.toLong() ?: 0L)
    }
    mix(s.language)
    mix(s.themeMode)
    mix(s.designStyle)
    mix(s.stealthMode)
    mix(s.breathingGlowEnabled)
    mix(s.screenshotProtectionEnabled)
    mix(s.amoledBlackEnabled)
    mix(s.glassIntensity)
    mix(s.cornerStyle)
    mix(s.fontStylePreference)
    mix(s.tabularNumbersEnabled)
    mix(s.layoutDensity)
    mix(s.reduceMotionEnabled)
    mix(s.powerSavingModeEnabled)
    mix(s.hapticFeedbackEnabled)
    mix(s.stealthOnLaunch)
    mix(s.liquidGlassLabEnabled)
    mix(s.liquidGlassCornerRadiusDp)
    mix(s.liquidGlassBlurRadiusDp)
    mix(s.liquidGlassRefractionStrength)
    mix(s.liquidGlassEdgeFalloff)
    mix(s.liquidGlassLensZoom)
    mix(s.liquidGlassRefractionCurve)
    mix(s.liquidGlassChromaticDispersion)
    mix(s.liquidGlassSpecularStrength)
    mix(s.liquidGlassTintAlpha)
    mix(s.liquidGlassAccentGlowAlpha)
    return h
}

internal fun computeCloudSyncedTransactionsFingerprint(items: List<TransactionEntity>): Long {
    var h = 1125899906842597L
    fun mix(v: Any?) {
        h = 31L * h + (v?.hashCode()?.toLong() ?: 0L)
    }
    mix(items.size)
    val sorted = items.sortedWith(
        compareBy<TransactionEntity> { it.id }
            .thenBy { it.dateMillis }
            .thenBy { it.type.name }
            .thenBy { it.amount }
            .thenBy { it.title }
    )
    for (tx in sorted) {
        mix(tx.id)
        mix(tx.type.name)
        mix(tx.amount.toBits())
        mix(tx.category)
        mix(tx.title)
        mix(tx.note)
        mix(tx.dateMillis)
        mix(tx.isSalaryCredit)
        mix(tx.isPaidFromSavings)
    }
    return h
}

internal fun computeCloudSyncedDebtsFingerprint(items: List<DebtEntity>): Long {
    var h = 1125899906842597L
    fun mix(v: Any?) {
        h = 31L * h + (v?.hashCode()?.toLong() ?: 0L)
    }
    mix(items.size)
    val sorted = items.sortedWith(
        compareBy<DebtEntity> { it.id }
            .thenBy { it.createdDateMillis }
            .thenBy { it.type.name }
            .thenBy { it.personName }
            .thenBy { it.amount }
    )
    for (debt in sorted) {
        mix(debt.id)
        mix(debt.type.name)
        mix(debt.personName)
        mix(debt.amount.toBits())
        mix(debt.note)
        mix(debt.dueDateMillis)
        mix(debt.autoPayOnDueDate)
        mix(debt.isPaid)
        mix(debt.paidDateMillis)
        mix(debt.createdDateMillis)
        mix(debt.isRecurringMonthlyInstallment)
        mix(debt.monthlyInstallmentAmount.toBits())
        mix(debt.installmentDayOfMonth)
        mix(debt.remainingAmount.toBits())
        mix(debt.lastInstallmentCreditedMonth)
    }
    return h
}

internal fun computeCloudSyncedArchivedSmsFingerprint(items: List<ArchivedAlgPosteSmsEntity>): Long {
    var h = 1125899906842597L
    fun mix(v: Any?) {
        h = 31L * h + (v?.hashCode()?.toLong() ?: 0L)
    }
    mix(items.size)
    val sorted = items.sortedWith(compareBy<ArchivedAlgPosteSmsEntity> { it.id }.thenBy { it.receivedAtMillis })
    for (sms in sorted) {
        mix(sms.id)
        mix(sms.sender)
        mix(sms.rawBody)
        mix(sms.receivedAtMillis)
        mix(sms.capturedAtMillis)
        mix(sms.captureSource)
        mix(sms.extractedBalance?.toBits())
        mix(sms.extractedTxAmount?.toBits())
        mix(sms.extractedIsExpense)
        mix(sms.hasExplicitFeeKeyword)
        mix(sms.matchedRule)
        mix(sms.studyStatus)
    }
    return h
}

internal data class CloudVaultSnapshotForSync(
    val settings: UserSettings,
    val transactions: List<TransactionEntity>,
    val debts: List<DebtEntity>,
    val archivedSms: List<ArchivedAlgPosteSmsEntity>
)

internal data class GuestMigrationPayload(
    val settings: UserSettings,
    val transactions: List<TransactionEntity>,
    val debts: List<DebtEntity>,
    val archivedSms: List<ArchivedAlgPosteSmsEntity>
)

internal class CloudPullInProgressException : IllegalStateException("Cloud pull in progress")

internal fun checkNetworkConnected(app: Application): Boolean {
    return runCatching {
        val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return@runCatching true
        val active = cm.activeNetwork
        val activeCaps = active?.let { cm.getNetworkCapabilities(it) }
        if (activeCaps != null &&
            activeCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            activeCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        ) {
            return@runCatching true
        }
        @Suppress("DEPRECATION")
        cm.allNetworks.any { network ->
            val caps = cm.getNetworkCapabilities(network) ?: return@any false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }
    }.getOrDefault(false)
}
