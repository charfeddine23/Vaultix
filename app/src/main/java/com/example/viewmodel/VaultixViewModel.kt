package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.data.AppDatabase
import com.example.data.ArchivedAlgPosteSmsEntity
import com.example.data.BackupPayload
import com.example.data.CcpAccountEntry
import com.example.data.DebtEntity
import com.example.data.DebtType
import com.example.data.HubVaultCodec
import com.example.data.PreferencesManager
import com.example.data.SavingsHistoryCodec
import com.example.data.SavingsMovementEntry
import com.example.data.SavingsMovementType
import com.example.data.SessionMetaStore
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.data.UserSettings
import com.example.data.VaultAppPresets
import com.example.data.VaultDisplayStateStore
import com.example.data.VaultKeyEntry
import com.example.security.VaultCryptoManager
import com.example.ui.i18n.APP_VERSION
import com.example.ui.i18n.DEVELOPER_NAME
import com.example.ui.i18n.formatDzdAmount
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Calendar
import java.util.Locale
import com.example.notification.DebtReminderScheduler
import com.example.sms.AlgPosteSmsAnalyzer
import com.example.sms.AlgPosteSmsCodec
import com.example.sms.AlgPosteSmsInboxScanner
import com.example.sms.ArchivedSmsStudyReport
import com.example.sms.SmsBalanceSnapshot
import com.example.sms.SmsFailedTransactionEntry
import com.example.sms.SmsSuggestionEntry
import com.example.sms.SmsTaxAnomalyEntry
import com.example.sms.TaxExpenseAutoLogger
import com.example.update.AppUpdateManager
import com.example.update.AppUpdateUiState
import com.example.update.DownloadState
import com.example.update.GitHubReleaseInfo
import com.example.update.compareVersionTags
import com.example.crypto.BinanceCryptoCatalog
import com.example.crypto.BinanceCryptoCodec
import com.example.crypto.BinanceMarketPriceFetcher
import com.example.crypto.CRYPTO_PRICE_REFRESH_INTERVAL_MILLIS
import com.example.crypto.CryptoHoldingEntry
import com.example.crypto.CryptoMarketPriceEntry
import com.example.market.GoldAssetCodec
import com.example.market.GoldAssetHolding
import com.example.market.SQUARE_SNAPSHOT_VERSION
import com.example.market.SquareMarketCatalog
import com.example.market.SquareMarketCodec
import com.example.market.SquareMarketFetcher
import com.example.market.SquareMarketSnapshot
import com.example.cloud.CloudDebt
import com.example.cloud.CloudPendingSyncCache
import com.example.cloud.CloudPulledVault
import com.example.cloud.CloudSyncUiState
import com.example.cloud.CloudTransaction
import com.example.cloud.CloudUserProfile
import com.example.cloud.CloudVaultAssets
import com.example.telemetry.DeveloperConsoleUiState
import com.example.telemetry.DeveloperTelemetryManager
import com.example.telemetry.DeveloperTelemetryRepository
import com.example.telemetry.ErrorReportSource
import com.example.telemetry.ErrorReportStatus
import com.example.telemetry.ErrorSanitizer
import com.example.cloud.CloudVaultSettings
import com.example.cloud.CloudVaultSmsSync
import com.example.cloud.DecryptedCloudVaultSecrets
import com.example.cloud.DriveAuthResult
import com.example.cloud.DriveBackupFileEntry
import com.example.cloud.EmailAuthResult
import com.example.cloud.GoogleAuthHelper
import com.example.cloud.GoogleAuthUiState
import com.example.cloud.GoogleDriveAutoBackupConfig
import com.example.cloud.GoogleDriveBackupManager
import com.example.cloud.GoogleDriveBackupPrefs
import com.example.cloud.GoogleDriveBackupScheduler
import com.example.cloud.VaultixCloudRepository
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.tasks.await
import java.io.File
import java.io.FileOutputStream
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
    dateMillis: Long
): String {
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
        latestSmsBalanceAmount = cloudSmsSync?.latestSmsBalanceAmount?.takeIf { it.isFinite() && it >= -1.0 }
            ?: current.latestSmsBalanceAmount,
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

@OptIn(ExperimentalCoroutinesApi::class)
class VaultixViewModel(application: Application) : AndroidViewModel(application) {
    private val guestDatabase = AppDatabase.getDatabase(application)
    private val cloudSessionDatabase = AppDatabase.getCloudSessionDatabase(application)
    private val prefsManager = PreferencesManager(application)

    private val _storageRealm = MutableStateFlow(
        when (SessionMetaStore.resolveStartupRealm(application)) {
            SessionMetaStore.REALM_CLOUD -> StorageRealm.CLOUD_MEMORY
            SessionMetaStore.REALM_GUEST -> StorageRealm.GUEST
            else -> StorageRealm.SIGNED_OUT
        }
    )

    private val _activeCloudUid = MutableStateFlow(
        if (_storageRealm.value == StorageRealm.CLOUD_MEMORY) {
            SessionMetaStore.getLastCloudUid(application)
        } else {
            ""
        }
    )

    val activeVaultSessionKey: StateFlow<String> = combine(_storageRealm, _activeCloudUid) { realm, uid ->
        when (realm) {
            StorageRealm.CLOUD_MEMORY -> "cloud_${uid.ifBlank { "session" }}"
            StorageRealm.GUEST -> "guest_local"
            StorageRealm.SIGNED_OUT -> "signed_out"
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        when (_storageRealm.value) {
            StorageRealm.CLOUD_MEMORY -> "cloud_${SessionMetaStore.getLastCloudUid(application).ifBlank { "session" }}"
            StorageRealm.GUEST -> "guest_local"
            StorageRealm.SIGNED_OUT -> "signed_out"
        }
    )

    private fun activeDatabase(): AppDatabase =
        if (_storageRealm.value == StorageRealm.GUEST) guestDatabase else cloudSessionDatabase

    private fun activeDao() = activeDatabase().appDao()

    val settings: StateFlow<UserSettings> = prefsManager.settingsFlow

    val allTransactions: StateFlow<List<TransactionEntity>> = _storageRealm
        .flatMapLatest { realm ->
            when (realm) {
                StorageRealm.GUEST -> guestDatabase.appDao().getAllTransactions()
                StorageRealm.CLOUD_MEMORY -> cloudSessionDatabase.appDao().getAllTransactions()
                StorageRealm.SIGNED_OUT -> flowOf(emptyList())
            }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allDebts: StateFlow<List<DebtEntity>> = _storageRealm
        .flatMapLatest { realm ->
            when (realm) {
                StorageRealm.GUEST -> guestDatabase.appDao().getAllDebts()
                StorageRealm.CLOUD_MEMORY -> cloudSessionDatabase.appDao().getAllDebts()
                StorageRealm.SIGNED_OUT -> flowOf(emptyList())
            }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Live financial calculations: Balance = Total Income - Total Expenses - Savings Wallet
    val financialSummary: StateFlow<FinancialSummary> = combine(
        allTransactions,
        allDebts,
        settings
    ) { transactions, debts, userSettings ->
        val (cycleStartMillis, cycleEndMillis) = computeSalaryCycleBoundsMillis(
            referenceMillis = System.currentTimeMillis(),
            paydayOfMonth = userSettings.salaryPayday
        )

        var totalInc = 0.0
        var totalExp = 0.0
        var monthInc = 0.0
        var monthExp = 0.0

        for (t in transactions) {
            val isCurrentCycle = t.dateMillis in cycleStartMillis until cycleEndMillis

            if (t.type == TransactionType.INCOME) {
                totalInc += t.amount
                if (isCurrentCycle) monthInc += t.amount
            } else {
                totalExp += t.amount
                if (isCurrentCycle) monthExp += t.amount
            }
        }

        var owedByMe = 0.0
        var owedToMe = 0.0
        for (d in debts) {
            if (!d.isPaid) {
                val rem = if (d.remainingAmount > 0) d.remainingAmount else d.amount
                if (d.type == DebtType.OWED_BY_ME) owedByMe += rem
                else owedToMe += rem
            }
        }

        val savings = userSettings.savingsWalletBalance
        val externalSavings = userSettings.savingsExternalBalance.coerceAtLeast(0.0)
        val grossBalance = totalInc - totalExp
        // Dashboard Balance reflects available spendable funds after wallet-funded Savings;
        // outside-wallet deposits offset savings without reducing Wallet balance or adding Income.
        val availableBalance = grossBalance - savings + externalSavings

        FinancialSummary(
            totalBalance = availableBalance,
            grossBalance = grossBalance,
            savingsBalance = savings,
            monthlyIncome = monthInc,
            monthlyExpenses = monthExp,
            pendingDebtsOwedByMe = owedByMe,
            pendingDebtsOwedToMe = owedToMe
        )
    }.flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, FinancialSummary())

    private val initialStartupRealm: StorageRealm = _storageRealm.value
    private val initialStartupCloudUid: String = if (initialStartupRealm == StorageRealm.CLOUD_MEMORY) {
        SessionMetaStore.getLastCloudUid(application)
    } else {
        ""
    }
    private val hasStartupCloudBiometricGate: Boolean =
        initialStartupRealm != StorageRealm.CLOUD_MEMORY ||
            SessionMetaStore.hasCloudBiometricGate(application, initialStartupCloudUid)

    @Volatile
    private var userInteractedWithLockThisLaunch: Boolean = false

    // App lock state (resolved synchronously on Frame 0 for BOTH Guest and Cloud sessions)
    private val _isAppLocked = MutableStateFlow(
        when (initialStartupRealm) {
            StorageRealm.GUEST -> settings.value.biometricEnabled
            StorageRealm.CLOUD_MEMORY -> SessionMetaStore.isCloudBiometricGateEnabled(application, initialStartupCloudUid)
            StorageRealm.SIGNED_OUT -> false
        }
    )
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

    private val _isAwaitingUnknownCloudLockGate = MutableStateFlow(
        initialStartupRealm == StorageRealm.CLOUD_MEMORY && !hasStartupCloudBiometricGate
    )
    val isAwaitingUnknownCloudLockGate: StateFlow<Boolean> = _isAwaitingUnknownCloudLockGate.asStateFlow()

    // Session-scoped expand & reveal states for Keys and CCPs:
    // Preserved across screen switches inside the app, and auto-collapsed when exiting the app.
    private val _expandedKeyIds = MutableStateFlow<Set<String>>(emptySet())
    val expandedKeyIds: StateFlow<Set<String>> = _expandedKeyIds.asStateFlow()

    private val _revealedKeyIds = MutableStateFlow<Set<String>>(emptySet())
    val revealedKeyIds: StateFlow<Set<String>> = _revealedKeyIds.asStateFlow()

    private val _expandedCcpIds = MutableStateFlow<Set<String>>(emptySet())
    val expandedCcpIds: StateFlow<Set<String>> = _expandedCcpIds.asStateFlow()

    private val _hiddenCcpIds = MutableStateFlow(
        if (initialStartupRealm != StorageRealm.SIGNED_OUT) {
            VaultDisplayStateStore.getHiddenCcpIds(application, activeVaultSessionKey.value)
        } else {
            emptySet()
        }
    )
    val hiddenCcpIds: StateFlow<Set<String>> = _hiddenCcpIds.asStateFlow()

    // In-App GitHub Update state
    private val _updateUiState = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
    val updateUiState: StateFlow<AppUpdateUiState> = _updateUiState.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private var downloadJob: Job? = null

    // Pending BaridiMob / ALG Poste SMS transaction suggestions
    val pendingSmsSuggestions: StateFlow<List<SmsSuggestionEntry>> = settings
        .map { AlgPosteSmsCodec.parseSuggestions(it.pendingSmsSuggestionsJson) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Caught hidden bank fees / tax discrepancies from ALG Poste SMS balance diffs
    val detectedSmsTaxes: StateFlow<List<SmsTaxAnomalyEntry>> = settings
        .map { AlgPosteSmsCodec.parseTaxAnomalies(it.detectedSmsTaxesJson) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Caught Failed / Ghost Transactions ("التعاملات الفاشلة") reversed silently or via cancellation SMS
    val detectedFailedSmsTransactions: StateFlow<List<SmsFailedTransactionEntry>> = settings
        .map { AlgPosteSmsCodec.parseFailedTransactions(it.detectedFailedSmsTransactionsJson) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Room ledger TransactionEntity IDs that contradict a detected Failed Transaction (if already logged prior to reversal)
    val conflictingLedgerTransactionIdsByFailedId: StateFlow<Map<String, List<Long>>> = combine(
        detectedFailedSmsTransactions,
        allTransactions
    ) { failedList, transactions ->
        buildMap {
            for (entry in failedList) {
                val matchedIds = findMatchingConflictingTransactions(entry, transactions).map { it.id }
                if (matchedIds.isNotEmpty()) {
                    put(entry.id, matchedIds)
                }
            }
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Extracted balance history timeline from ALG Poste / BaridiMob SMS messages
    val smsBalanceHistory: StateFlow<List<SmsBalanceSnapshot>> = settings
        .map { AlgPosteSmsCodec.parseBalanceHistory(it.smsBalanceHistoryJson) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Permanent non-deletable archive of every ALG Poste SMS (survives phone SMS deletion)
    val archivedAlgPosteSms: StateFlow<List<ArchivedAlgPosteSmsEntity>> = _storageRealm
        .flatMapLatest { realm ->
            when (realm) {
                StorageRealm.GUEST -> guestDatabase.appDao().getAllArchivedAlgPosteSms()
                StorageRealm.CLOUD_MEMORY -> cloudSessionDatabase.appDao().getAllArchivedAlgPosteSms()
                StorageRealm.SIGNED_OUT -> flowOf(emptyList())
            }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Live algorithm study metrics computed from the permanent archive & caught taxes
    val archiveStudyReport: StateFlow<ArchivedSmsStudyReport> = combine(
        archivedAlgPosteSms,
        detectedSmsTaxes
    ) { archived, taxes ->
        AlgPosteSmsAnalyzer.buildStudyReport(archived, taxes)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ArchivedSmsStudyReport())

    // Binance Card Crypto Portfolio & Live Hourly Market Prices
    val binanceHoldings: StateFlow<List<CryptoHoldingEntry>> = settings
        .map { BinanceCryptoCodec.parseHoldings(it.binanceHoldingsJson) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val binancePrices: StateFlow<Map<String, CryptoMarketPriceEntry>> = settings
        .map { BinanceCryptoCodec.parsePrices(it.binancePricesJson) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _isRefreshingCryptoPrices = MutableStateFlow(false)
    val isRefreshingCryptoPrices: StateFlow<Boolean> = _isRefreshingCryptoPrices.asStateFlow()

    private val _cryptoPriceError = MutableStateFlow<String?>(null)
    val cryptoPriceError: StateFlow<String?> = _cryptoPriceError.asStateFlow()

    // Square Market (Gold All Karats in DZD & USD + Hard Currencies Bank vs Parallel)
    val squareSnapshot: StateFlow<SquareMarketSnapshot?> = settings
        .map { SquareMarketCodec.parseSnapshot(it.squareMarketSnapshotJson) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Savings Wallet Movement History
    val savingsHistory: StateFlow<List<SavingsMovementEntry>> = settings
        .map { SavingsHistoryCodec.parse(it.savingsHistoryJson) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Stored Physical Gold Assets (paired with live Square rates)
    val goldHoldings: StateFlow<List<GoldAssetHolding>> = settings
        .map { GoldAssetCodec.parseHoldings(it.goldAssetHoldingsJson) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isRefreshingSquareMarket = MutableStateFlow(false)
    val isRefreshingSquareMarket: StateFlow<Boolean> = _isRefreshingSquareMarket.asStateFlow()

    private val _squareMarketError = MutableStateFlow<String?>(null)
    val squareMarketError: StateFlow<String?> = _squareMarketError.asStateFlow()

    // Notification events for UI banners
    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    // Firebase Auth & Cloud-Only vs Guest-Only Session Metadata
    private val _googleAuthState = MutableStateFlow<GoogleAuthUiState>(GoogleAuthUiState.SignedOut)
    val googleAuthState: StateFlow<GoogleAuthUiState> = _googleAuthState.asStateFlow()

    private val _developerConsoleState = MutableStateFlow(DeveloperConsoleUiState())
    val developerConsoleState: StateFlow<DeveloperConsoleUiState> = _developerConsoleState.asStateFlow()
    private var lastVerifiedTelemetryUid: String? = null

    val googleDriveConfig: StateFlow<GoogleDriveAutoBackupConfig> = GoogleDriveBackupPrefs.observe(application)

    private val _savedQuickAccountActive = MutableStateFlow(
        SessionMetaStore.getQuickAccountActive(application)
    )
    private val _savedQuickAccountName = MutableStateFlow(
        SessionMetaStore.getQuickAccountName(application)
    )
    private val _savedQuickAccountEmail = MutableStateFlow(
        SessionMetaStore.getQuickAccountEmail(application)
    )
    private val _savedQuickAccountIsCloud = MutableStateFlow(
        SessionMetaStore.getQuickAccountIsCloud(application)
    )
    private val _savedQuickAccountUid = MutableStateFlow(
        SessionMetaStore.getQuickAccountUid(application)
    )

    val savedAuthAccount: StateFlow<SavedAuthAccount?> = combine(
        googleAuthState,
        settings,
        _savedQuickAccountActive,
        _savedQuickAccountName,
        _savedQuickAccountEmail,
        _savedQuickAccountIsCloud
    ) { values ->
        val googleState = values[0] as GoogleAuthUiState
        val userSettings = values[1] as UserSettings
        val quickActive = values[2] as Boolean
        val quickName = values[3] as String
        val quickEmail = values[4] as String
        val quickIsCloud = values[5] as Boolean
        when (googleState) {
            is GoogleAuthUiState.SignedIn -> {
                val fullLocalName = listOf(userSettings.firstName, userSettings.lastName)
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                    .ifBlank { userSettings.localUsername }
                SavedAuthAccount(
                    displayName = googleState.displayName.ifBlank { fullLocalName },
                    email = googleState.email,
                    photoUrl = googleState.photoUrl,
                    isCloudLinked = true
                )
            }
            else -> {
                if (!quickActive) {
                    null
                } else {
                    val settingsName = listOf(userSettings.firstName, userSettings.lastName)
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                        .ifBlank { userSettings.localUsername }
                    val resolvedName = quickName.ifBlank { settingsName }
                        .ifBlank { quickEmail.substringBefore('@') }
                    if (resolvedName.isBlank()) {
                        null
                    } else {
                        SavedAuthAccount(
                            displayName = resolvedName,
                            email = quickEmail,
                            photoUrl = null,
                            isCloudLinked = quickIsCloud
                        )
                    }
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private fun persistSavedQuickAccount(
        displayName: String,
        email: String = "",
        isCloudLinked: Boolean = false,
        uid: String = ""
    ) {
        val cleanName = displayName.trim()
        val cleanEmail = email.trim()
        if (cleanName.isBlank() && cleanEmail.isBlank()) return
        val resolvedName = cleanName.ifBlank { cleanEmail.substringBefore('@') }
        _savedQuickAccountName.value = resolvedName
        _savedQuickAccountEmail.value = cleanEmail
        _savedQuickAccountIsCloud.value = isCloudLinked
        _savedQuickAccountUid.value = uid
        _savedQuickAccountActive.value = true
        SessionMetaStore.saveQuickAccount(
            context = getApplication(),
            displayName = resolvedName,
            email = cleanEmail,
            isCloudLinked = isCloudLinked,
            uid = uid
        )
    }

    private fun clearSavedQuickAccount() {
        _savedQuickAccountActive.value = false
        _savedQuickAccountName.value = ""
        _savedQuickAccountEmail.value = ""
        _savedQuickAccountIsCloud.value = false
        _savedQuickAccountUid.value = ""
        SessionMetaStore.clearQuickAccount(getApplication())
    }

    private val _authTransitionState = MutableStateFlow<AuthTransitionState>(AuthTransitionState.None)
    val authTransitionState: StateFlow<AuthTransitionState> = _authTransitionState.asStateFlow()
    private var authTransitionJob: Job? = null

    private val _isSigningOutWithCloudSync = MutableStateFlow(false)
    val isSigningOutWithCloudSync: StateFlow<Boolean> = _isSigningOutWithCloudSync.asStateFlow()

    private fun triggerAuthSuccessTransition(
        kind: AuthTransitionKind,
        displayName: String
    ) {
        authTransitionJob?.cancel()
        val cleanName = displayName.trim()
        _authTransitionState.value = AuthTransitionState.Active(
            kind = kind,
            displayName = cleanName,
            isCompleted = false
        )
        authTransitionJob = viewModelScope.launch {
            delay(2000L)
            _authTransitionState.value = AuthTransitionState.Active(
                kind = kind,
                displayName = cleanName,
                isCompleted = true
            )
            delay(1350L)
            _authTransitionState.value = AuthTransitionState.None
        }
    }

    private fun clearAuthTransition() {
        authTransitionJob?.cancel()
        authTransitionJob = null
        _authTransitionState.value = AuthTransitionState.None
    }

    private val _cloudSyncState = MutableStateFlow<CloudSyncUiState>(CloudSyncUiState.Idle)
    val cloudSyncState: StateFlow<CloudSyncUiState> = _cloudSyncState.asStateFlow()

    // Shown ONLY once during explicit sign-in / sign-up, never on normal cold app opens
    private val _isRestoringCloudSession = MutableStateFlow(false)
    val isRestoringCloudSession: StateFlow<Boolean> = _isRestoringCloudSession.asStateFlow()

    // Quiet background pull flag for cold launches in an existing Cloud session (prevents onboarding dialog flash)
    private val _isInitialCloudLaunchSyncPending = MutableStateFlow(
        _storageRealm.value == StorageRealm.CLOUD_MEMORY
    )
    val isInitialCloudLaunchSyncPending: StateFlow<Boolean> = _isInitialCloudLaunchSyncPending.asStateFlow()

    private val _hasCloudSessionSnapshotSynced = MutableStateFlow(false)
    private val _isHomeRetrySyncing = MutableStateFlow(false)

    private fun checkNetworkConnected(app: Application): Boolean {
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

    private val _isOnline = MutableStateFlow(checkNetworkConnected(application))
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private var connectivityManagerRef: ConnectivityManager? = null
    private var networkCallbackRef: ConnectivityManager.NetworkCallback? = null

    private val homeSyncUiFlags: StateFlow<HomeSyncUiFlags> = combine(
        _storageRealm,
        _isInitialCloudLaunchSyncPending,
        _isRestoringCloudSession,
        _isHomeRetrySyncing,
        _cloudSyncState,
        _hasCloudSessionSnapshotSynced
    ) { values ->
        resolveHomeSyncUiFlags(
            realm = values[0] as StorageRealm,
            initialPending = values[1] as Boolean,
            restoring = values[2] as Boolean,
            retrySyncing = values[3] as Boolean,
            cloudState = values[4] as CloudSyncUiState,
            snapshotSynced = values[5] as Boolean
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        resolveHomeSyncUiFlags(
            realm = _storageRealm.value,
            initialPending = _storageRealm.value == StorageRealm.CLOUD_MEMORY,
            restoring = false,
            retrySyncing = false,
            cloudState = _cloudSyncState.value,
            snapshotSynced = false
        )
    )

    val isSyncing: StateFlow<Boolean> = homeSyncUiFlags
        .map { it.isSyncing }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            _storageRealm.value == StorageRealm.CLOUD_MEMORY
        )

    val isSynced: StateFlow<Boolean> = homeSyncUiFlags
        .map { it.isSynced }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            _storageRealm.value == StorageRealm.GUEST
        )

    val syncState: StateFlow<SyncState> = homeSyncUiFlags
        .map { it.syncState }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            if (_storageRealm.value == StorageRealm.CLOUD_MEMORY) SyncState.SYNCING else SyncState.SYNCED
        )

    private val _lastCloudSyncMillis = MutableStateFlow(
        SessionMetaStore.getLastCloudSyncMillis(application)
    )
    val lastCloudSyncMillis: StateFlow<Long> = _lastCloudSyncMillis.asStateFlow()

    private val cloudSessionMutex = Mutex()
    private val cloudSyncPushMutex = Mutex()
    private val salarySchedulerMutex = Mutex()
    private val cloudSyncTriggerFlow = MutableSharedFlow<Unit>(
        replay = 0,
        extraBufferCapacity = 32,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    @Volatile
    private var activeCloudTransitionJob: Job? = null
    private var cloudAutoSyncJob: Job? = null
    @Volatile
    private var activeAutoSyncUid: String? = null
    @Volatile
    private var silentGoogleSignInAttempted = false
    @Volatile
    private var isApplyingCloudPull: Boolean = false
    @Volatile
    private var hasLocalCloudSettingEdits: Boolean = false
    @Volatile
    private var hasLocalCloudAppearanceEdits: Boolean = false
    @Volatile
    private var lastPendingCacheSaveAtMillis: Long = 0L
    @Volatile
    private var initialCloudHandshakeDoneForUid: String? = null
    @Volatile
    private var needsInitialCloudPullBeforePushForUid: String? = null
    @Volatile
    private var lastSyncedSettingsHash: Long = 0L
    @Volatile
    private var lastSyncedAppearanceHash: Long = 0L
    @Volatile
    private var lastSyncedTxHash: Long = 0L
    @Volatile
    private var lastSyncedDebtHash: Long = 0L
    @Volatile
    private var lastSyncedArchivedSmsHash: Long = 0L
    @Volatile
    private var lastSyncedAvatarBase64: String = ""
    @Volatile
    private var hasPendingRoomSyncWork: Boolean = false
    @Volatile
    private var secretsDecryptionBlockedUid: String? = null
    private val localCloudMutationVersion = java.util.concurrent.atomic.AtomicLong(0L)
    private val avatarCacheLock = Any()
    private var cachedAvatarPath: String = ""
    private var cachedAvatarLastModifiedMs: Long = -1L
    private var cachedAvatarFileSize: Long = -1L
    private var cachedAvatarBase64: String = ""
    private val pendingDirtyFieldsLock = Any()
    private val pendingDirtySettingFields = HashSet<String>()
    private val pendingDeletedVaultKeyIds = HashSet<String>()
    private val pendingDeletedCcpIds = HashSet<String>()
    private val lastGoogleCredentialPhotoUrlByUid = java.util.concurrent.ConcurrentHashMap<String, String>()

    private data class GuestMigrationPayload(
        val settings: UserSettings,
        val transactions: List<TransactionEntity>,
        val debts: List<DebtEntity>,
        val archivedSms: List<ArchivedAlgPosteSmsEntity>
    )

    private val firebaseAuth: FirebaseAuth? by lazy {
        runCatching {
            val appCtx = getApplication<Application>()
            if (FirebaseApp.getApps(appCtx).isEmpty()) {
                FirebaseApp.initializeApp(appCtx)
            }
            Firebase.auth
        }.getOrNull()
    }

    private val cloudRepository: VaultixCloudRepository? by lazy {
        val auth = firebaseAuth ?: return@lazy null
        runCatching {
            VaultixCloudRepository(
                db = VaultixCloudRepository.resolveFirestore(getApplication()),
                auth = auth
            )
        }.getOrNull()
    }

    private val developerTelemetryRepository: DeveloperTelemetryRepository? by lazy {
        val auth = firebaseAuth ?: return@lazy null
        runCatching {
            DeveloperTelemetryRepository(
                db = VaultixCloudRepository.resolveFirestore(getApplication()),
                auth = auth
            )
        }.getOrNull()
    }

    private val firebaseAuthStateListener = FirebaseAuth.AuthStateListener { auth ->
        updateGoogleAuthFromFirebaseUser(auth.currentUser)
    }

    init {
        val initialRealm = initialStartupRealm

        prefsManager.onCloudMemoryUpdated = { prev, updated, commitSync ->
            if (!isApplyingCloudPull && _storageRealm.value == StorageRealm.CLOUD_MEMORY) {
                val uid = _activeCloudUid.value.ifBlank {
                    runCatching { firebaseAuth?.currentUser?.uid }.getOrNull().orEmpty()
                }
                if (uid.isNotBlank() && updated.hasLocalAccount) {
                    CloudPendingSyncCache.saveCloudSmsConfig(
                        context = getApplication(),
                        uid = uid,
                        baridiMobSmsSyncEnabled = updated.baridiMobSmsSyncEnabled,
                        smsSyncBaselineTimestampMillis = updated.smsSyncBaselineTimestampMillis,
                        language = updated.language
                    )
                    val deltaFields = CloudPendingSyncCache.computeChangedSettingFields(prev, updated)
                    val deletedKeyDelta = CloudPendingSyncCache.computeDeletedVaultKeyIds(prev.vaultKeysJson, updated.vaultKeysJson)
                    val deletedCcpDelta = CloudPendingSyncCache.computeDeletedCcpIds(prev.ccpAccountsJson, updated.ccpAccountsJson)
                    val presentKeyIds = if (prev.vaultKeysJson != updated.vaultKeysJson) {
                        HubVaultCodec.parseVaultKeys(updated.vaultKeysJson).mapNotNull { it.id.takeIf(String::isNotBlank) }.toSet()
                    } else emptySet()
                    val presentCcpIds = if (prev.ccpAccountsJson != updated.ccpAccountsJson) {
                        HubVaultCodec.parseCcpAccounts(updated.ccpAccountsJson).mapNotNull { it.id.takeIf(String::isNotBlank) }.toSet()
                    } else emptySet()

                    val (allAccumulatedDirty, allDeletedKeyIds, allDeletedCcpIds) = synchronized(pendingDirtyFieldsLock) {
                        localCloudMutationVersion.incrementAndGet()
                        if (deltaFields.isNotEmpty()) {
                            pendingDirtySettingFields.addAll(deltaFields)
                        }
                        if (presentKeyIds.isNotEmpty()) {
                            pendingDeletedVaultKeyIds.removeAll(presentKeyIds)
                        }
                        if (deletedKeyDelta.isNotEmpty()) {
                            pendingDeletedVaultKeyIds.addAll(deletedKeyDelta)
                        }
                        if (presentCcpIds.isNotEmpty()) {
                            pendingDeletedCcpIds.removeAll(presentCcpIds)
                        }
                        if (deletedCcpDelta.isNotEmpty()) {
                            pendingDeletedCcpIds.addAll(deletedCcpDelta)
                        }
                        Triple(
                            pendingDirtySettingFields.toSet(),
                            pendingDeletedVaultKeyIds.toSet(),
                            pendingDeletedCcpIds.toSet()
                        )
                    }
                    val fp = computeCloudSyncedSettingsFingerprint(updated)
                    val appFp = computeCloudSyncedAppearanceFingerprint(updated)
                    val appearanceDirty = lastSyncedAppearanceHash == 0L || appFp != lastSyncedAppearanceHash
                    if (appearanceDirty) {
                        hasLocalCloudAppearanceEdits = true
                    }
                    if (lastSyncedSettingsHash == 0L || fp != lastSyncedSettingsHash || deltaFields.isNotEmpty() || deletedKeyDelta.isNotEmpty() || deletedCcpDelta.isNotEmpty()) {
                        hasLocalCloudSettingEdits = true
                        val nowMs = System.currentTimeMillis()
                        val isPureSliderScrub = !commitSync &&
                            deltaFields.isNotEmpty() &&
                            deltaFields.all { it != "liquidGlassLabEnabled" && it.startsWith("liquidGlass") }
                        if (commitSync || !isPureSliderScrub || nowMs - lastPendingCacheSaveAtMillis >= 250L) {
                            lastPendingCacheSaveAtMillis = nowMs
                            CloudPendingSyncCache.savePending(
                                context = getApplication(),
                                uid = uid,
                                settings = updated,
                                markAppearanceDirty = appearanceDirty || hasLocalCloudAppearanceEdits,
                                commitSync = commitSync || !isPureSliderScrub,
                                dirtyFields = allAccumulatedDirty,
                                deletedVaultKeyIds = allDeletedKeyIds,
                                deletedCcpIds = allDeletedCcpIds
                            )
                        }
                        if (!isPureSliderScrub) {
                            if (!_isInitialCloudLaunchSyncPending.value && !_isRestoringCloudSession.value) {
                                triggerRealtimeCloudSync()
                            } else {
                                cloudSyncTriggerFlow.tryEmit(Unit)
                            }
                        }
                    }
                }
            }
        }

        // Safely clean legacy shared storage, warm Guest secrets, or silently sync Cloud-only RAM session off Main Thread
        viewModelScope.launch {
            kotlinx.coroutines.yield()
            val appCtx = getApplication<Application>()
            withContext(Dispatchers.IO) {
                runCatching { SessionMetaStore.purgeLegacySharedStorageOnce(appCtx) }
                if (initialRealm == StorageRealm.GUEST) {
                    runCatching { prefsManager.warmDecryptedSecrets() }
                }
            }
            val auth = withContext(Dispatchers.IO) {
                runCatching { firebaseAuth }.getOrNull()
            }
            if (initialRealm == StorageRealm.CLOUD_MEMORY) {
                val user = auth?.currentUser
                if (user != null) {
                    _activeCloudUid.value = user.uid
                    _hiddenCcpIds.value = VaultDisplayStateStore.getHiddenCcpIds(appCtx, "cloud_${user.uid}")
                    updateGoogleAuthFromFirebaseUser(user)
                    val (cachedEnvelope, pendingAppearanceDirty) = withContext(Dispatchers.IO) {
                        CloudPendingSyncCache.loadPendingWithDirtyFields(appCtx, user.uid) to
                            CloudPendingSyncCache.hasPendingAppearanceDirty(appCtx, user.uid)
                    }
                    val cachedPending = cachedEnvelope?.settings
                    if (cachedEnvelope != null && (cachedEnvelope.dirtyFields.isNotEmpty() || cachedEnvelope.deletedVaultKeyIds.isNotEmpty() || cachedEnvelope.deletedCcpIds.isNotEmpty())) {
                        synchronized(pendingDirtyFieldsLock) {
                            pendingDirtySettingFields.addAll(cachedEnvelope.dirtyFields)
                            pendingDeletedVaultKeyIds.addAll(cachedEnvelope.deletedVaultKeyIds)
                            pendingDeletedCcpIds.addAll(cachedEnvelope.deletedCcpIds)
                        }
                    }
                    if (cachedPending != null) {
                        isApplyingCloudPull = true
                        try {
                            prefsManager.switchToCloudMemoryMode(cachedPending.copy(hasLocalAccount = true))
                            hasLocalCloudSettingEdits = true
                            if (pendingAppearanceDirty) {
                                hasLocalCloudAppearanceEdits = true
                            }
                        } finally {
                            isApplyingCloudPull = false
                        }
                    }
                    try {
                        val completed = withTimeoutOrNull(8_000L) {
                            restoreCloudSessionOnLaunch(user)
                            true
                        }
                        if (completed == null) {
                            needsInitialCloudPullBeforePushForUid = user.uid
                            if (!_hasCloudSessionSnapshotSynced.value) {
                                val isAr = settings.value.language == "ar"
                                _cloudSyncState.value = CloudSyncUiState.Error(
                                    if (isAr) "انتهت مهلة الاتصال بالسحابة" else "Cloud connection timed out"
                                )
                            }
                            if (!_isHomeRetrySyncing.value) {
                                startCloudProfileListener(user.uid)
                            }
                        }
                    } finally {
                        val currentCfg = settings.value
                        if (currentCfg.stealthOnLaunch && !currentCfg.stealthMode) {
                            prefsManager.updateSettings { it.copy(stealthMode = true) }
                        }
                        val resolvedBio = settings.value.biometricEnabled
                        SessionMetaStore.setCloudBiometricGate(appCtx, user.uid, resolvedBio)
                        _isInitialCloudLaunchSyncPending.value = false
                        _isAwaitingUnknownCloudLockGate.value = false
                        if (!userInteractedWithLockThisLaunch) {
                            _isAppLocked.value = resolvedBio
                        }
                        updateGoogleAuthFromFirebaseUser(user)
                    }
                    viewModelScope.launch(Dispatchers.IO) {
                        runActiveRealmMaintenanceAndSmsScan()
                    }
                } else {
                    clearCloudSessionInMemoryStorage(appCtx)
                    SessionMetaStore.clearCloudBiometricGate(appCtx, initialStartupCloudUid)
                    SessionMetaStore.clearCloudAppearanceMirror(appCtx, initialStartupCloudUid)
                    VaultDisplayStateStore.clearCloudRealm(appCtx, initialStartupCloudUid)
                    SessionMetaStore.setSessionRealm(appCtx, SessionMetaStore.REALM_NONE)
                    _activeCloudUid.value = ""
                    _storageRealm.value = StorageRealm.SIGNED_OUT
                    _hasCloudSessionSnapshotSynced.value = false
                    prefsManager.switchToSignedOutMode(resetAuthUiPreferences = true)
                    _isAppLocked.value = false
                    _isAwaitingUnknownCloudLockGate.value = false
                    _isInitialCloudLaunchSyncPending.value = false
                }
            } else {
                val currentCfg = settings.value
                if (initialRealm == StorageRealm.GUEST && currentCfg.stealthOnLaunch && !currentCfg.stealthMode) {
                    prefsManager.updateSettings { it.copy(stealthMode = true) }
                }
                _isAwaitingUnknownCloudLockGate.value = false
                _isInitialCloudLaunchSyncPending.value = false
            }

            runCatching {
                val cm = appCtx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                if (cm != null && networkCallbackRef == null) {
                    val callback = object : ConnectivityManager.NetworkCallback() {
                        override fun onAvailable(network: Network) {
                            val wasOnline = _isOnline.value
                            val nowOnline = checkNetworkConnected(appCtx)
                            _isOnline.value = nowOnline
                            handleNetworkConnectivityChange(
                                wasOnline = wasOnline,
                                nowOnline = nowOnline,
                                allowRetryWhenAlreadyOnline = true
                            )
                        }

                        override fun onLost(network: Network) {
                            _isOnline.value = checkNetworkConnected(appCtx)
                        }

                        override fun onCapabilitiesChanged(
                            network: Network,
                            networkCapabilities: NetworkCapabilities
                        ) {
                            val wasOnline = _isOnline.value
                            val nowOnline = checkNetworkConnected(appCtx)
                            _isOnline.value = nowOnline
                            handleNetworkConnectivityChange(
                                wasOnline = wasOnline,
                                nowOnline = nowOnline,
                                allowRetryWhenAlreadyOnline = false
                            )
                        }
                    }
                    cm.registerDefaultNetworkCallback(callback)
                    connectivityManagerRef = cm
                    networkCallbackRef = callback
                    _isOnline.value = checkNetworkConnected(appCtx)
                }
            }

            if (auth != null) {
                runCatching {
                    updateGoogleAuthFromFirebaseUser(auth.currentUser)
                    auth.addAuthStateListener(firebaseAuthStateListener)
                }
            }
        }

        // Check Smart Salary Scheduler, Debt Auto-Payments, clean obsolete update APKs, and scan ALG Poste SMS
        // off the Main Thread after a brief yield so Frame 1 completes within the SurfaceSyncGroup budget.
        viewModelScope.launch(Dispatchers.IO) {
            delay(350L)
            try {
                DebtReminderScheduler.createNotificationChannel(getApplication())
            } catch (_: Exception) {
            }
            try {
                AppUpdateManager.cleanupObsoleteUpdates(getApplication())
            } catch (_: Exception) {
            }
            if (_storageRealm.value == StorageRealm.GUEST) {
                try {
                    cleanExistingMockDataIfPresent()
                    runActiveRealmMaintenanceAndSmsScan()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }
            try {
                val appCtx = getApplication<Application>()
                val driveCfg = GoogleDriveBackupPrefs.readConfig(appCtx)
                GoogleDriveBackupScheduler.syncSchedule(appCtx, driveCfg)
                GoogleDriveBackupManager.authorizeDrive(appCtx)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
            delay(900L)
            // Silent background check for newer release on GitHub (skipped in Power Saving Mode)
            if (!settings.value.powerSavingModeEnabled) {
                checkForUpdates(manual = false)
            }
        }

        // Hourly market price synchronization loop for Binance Crypto Card
        viewModelScope.launch(Dispatchers.IO) {
            delay(800L)
            while (isActive) {
                val cfg = settings.value
                if (_storageRealm.value != StorageRealm.SIGNED_OUT && !cfg.powerSavingModeEnabled) {
                    val hasGoldHoldings = GoldAssetCodec.parseHoldings(cfg.goldAssetHoldingsJson).isNotEmpty()
                    val usesBinance = cfg.visaCardProvider.equals("BINANCE", ignoreCase = true) ||
                        (cfg.thirdCardEnabled && cfg.thirdCardProvider.equals("BINANCE", ignoreCase = true)) ||
                        BinanceCryptoCodec.parseHoldings(cfg.binanceHoldingsJson).isNotEmpty() ||
                        hasGoldHoldings ||
                        cfg.includeAssetsInSavingsTotal
                    if (usesBinance) {
                        refreshCryptoMarketPrices(force = false, showFeedback = false)
                    }
                    if (hasGoldHoldings || cfg.includeAssetsInSavingsTotal) {
                        refreshSquareMarketData(force = false, showFeedback = false)
                    }
                }
                delay(CRYPTO_PRICE_REFRESH_INTERVAL_MILLIS)
            }
        }

        // Observe live incoming ALG Poste SMS notifications while a Cloud session is active in memory
        viewModelScope.launch(Dispatchers.IO) {
            com.example.sms.AlgPosteSmsLiveEvents.incomingCloudSmsUid.collect { targetUid ->
                val currentUid = _activeCloudUid.value.ifBlank {
                    runCatching { firebaseAuth?.currentUser?.uid }.getOrNull().orEmpty()
                }
                if (_storageRealm.value == StorageRealm.CLOUD_MEMORY &&
                    targetUid.isNotBlank() &&
                    targetUid == currentUid
                ) {
                    drainQueuedCloudSms(targetUid)
                }
            }
        }
    }

    private suspend fun syncDebtRemindersForActiveRealm(debtsOverride: List<DebtEntity>? = null) {
        val appCtx = getApplication<Application>()
        val debtsList = debtsOverride ?: withContext(Dispatchers.IO) { activeDao().getAllDebtsList() }
        DebtReminderScheduler.rescheduleAllReminders(appCtx, debtsList)
        if (_storageRealm.value == StorageRealm.CLOUD_MEMORY) {
            val uid = _activeCloudUid.value.ifBlank {
                runCatching { firebaseAuth?.currentUser?.uid }.getOrNull().orEmpty()
            }
            if (uid.isNotBlank()) {
                withContext(Dispatchers.IO) {
                    DebtReminderScheduler.saveCloudReminderSnapshot(appCtx, uid, debtsList)
                }
            }
        }
    }

    private suspend fun drainQueuedCloudSms(uid: String) {
        if (uid.isBlank() || _storageRealm.value != StorageRealm.CLOUD_MEMORY) return
        val appCtx = getApplication<Application>()
        val queued = withContext(Dispatchers.IO) {
            CloudPendingSyncCache.drainCloudQueuedSms(appCtx, uid)
        }
        if (queued.isEmpty()) return

        withContext(Dispatchers.IO) {
            val archivedToInsert = queued.mapNotNull { item ->
                AlgPosteSmsAnalyzer.toArchivedEntity(
                    sender = item.sender,
                    body = item.body,
                    timestampMillis = item.timestampMillis,
                    captureSource = "RECEIVER",
                    allowAnySenderForManualTest = false
                )
            }
            if (archivedToInsert.isNotEmpty()) {
                activeDao().insertArchivedSmsIfMissing(archivedToInsert)
            }
            val permanentSnaps = AlgPosteSmsAnalyzer.reconstructSnapshotsFromArchive(
                activeDao().getAllArchivedAlgPosteSmsList()
            )
            val directSnaps = queued.mapNotNull { item ->
                AlgPosteSmsAnalyzer.parseBalanceSnapshot(
                    sender = item.sender,
                    body = item.body,
                    timestampMillis = item.timestampMillis,
                    allowAnySenderForManualTest = false
                )
            }
            val directSuggestions = queued.mapNotNull { item ->
                AlgPosteSmsAnalyzer.parseSms(
                    sender = item.sender,
                    body = item.body,
                    timestampMillis = item.timestampMillis,
                    allowAnySenderForManualTest = false
                )
            }

            val newSnapIds = directSnaps.map { it.id }.toSet()
            prefsManager.updateSettings { current ->
                if (_storageRealm.value != StorageRealm.CLOUD_MEMORY) return@updateSettings current
                val processed = AlgPosteSmsCodec.parseProcessedKeys(current.processedSmsKeysJson)
                val existing = AlgPosteSmsCodec.parseSuggestions(current.pendingSmsSuggestionsJson)
                val existingHistory = AlgPosteSmsCodec.parseBalanceHistory(current.smsBalanceHistoryJson)
                val mergedHistory = (existingHistory + permanentSnaps + directSnaps)
                    .distinctBy { it.id }
                    .sortedBy { it.timestampMillis }
                val latestSnap = mergedHistory.maxByOrNull { it.timestampMillis }

                val existingFailed = AlgPosteSmsCodec.parseFailedTransactions(current.detectedFailedSmsTransactionsJson)
                val dismissedFailedIds = AlgPosteSmsCodec.parseProcessedKeys(current.dismissedFailedSmsIdsJson)
                val failedAnalysis = AlgPosteSmsAnalyzer.analyzeFailedTransactions(
                    snapshots = mergedHistory,
                    existingEntries = existingFailed,
                    dismissedIds = dismissedFailedIds
                )
                val excludedIds = failedAnalysis.excludedSuggestionSmsIds
                val cleanedExisting = existing.filterNot {
                    it.id.removePrefix("bal_op_") in excludedIds
                }
                val existingBaseIds = cleanedExisting.map { it.id.removePrefix("bal_op_") }.toSet()

                val newPending = if (current.baridiMobSmsSyncEnabled) {
                    val baseline = current.smsSyncBaselineTimestampMillis
                    val explicitFiltered = directSuggestions.filter { s ->
                        (baseline <= 0L || s.receivedAtMillis > baseline) &&
                            s.id.removePrefix("bal_op_") !in excludedIds
                    }
                    val deltaOps = AlgPosteSmsAnalyzer.detectBalanceOperationSuggestions(
                        snapshots = mergedHistory,
                        minTimestampMillis = baseline,
                        excludedSmsIds = excludedIds
                    ).filter { op ->
                        val baseKey = op.id.removePrefix("bal_op_")
                        baseKey in newSnapIds
                    }
                    (explicitFiltered + deltaOps)
                        .distinctBy { it.id.removePrefix("bal_op_") }
                        .filter { candidate ->
                            val baseKey = candidate.id.removePrefix("bal_op_")
                            candidate.id !in processed &&
                                baseKey !in processed &&
                                "bal_op_$baseKey" !in processed &&
                                baseKey !in existingBaseIds
                        }
                } else {
                    emptyList()
                }

                val existingTaxes = AlgPosteSmsCodec.parseTaxAnomalies(current.detectedSmsTaxesJson)
                val updatedTaxes = AlgPosteSmsAnalyzer.detectTaxAnomalies(
                    snapshots = mergedHistory,
                    existingAnomalies = existingTaxes,
                    failedAnalysis = failedAnalysis
                )

                current.copy(
                    pendingSmsSuggestionsJson = AlgPosteSmsCodec.encodeSuggestions(
                        (newPending + cleanedExisting).distinctBy { it.id.removePrefix("bal_op_") }
                    ),
                    smsBalanceHistoryJson = AlgPosteSmsCodec.encodeBalanceHistory(mergedHistory),
                    detectedSmsTaxesJson = AlgPosteSmsCodec.encodeTaxAnomalies(updatedTaxes),
                    detectedFailedSmsTransactionsJson = AlgPosteSmsCodec.encodeFailedTransactions(failedAnalysis.failedTransactions),
                    latestSmsBalanceAmount = latestSnap?.balance ?: current.latestSmsBalanceAmount,
                    latestSmsBalanceUpdatedAt = latestSnap?.timestampMillis ?: current.latestSmsBalanceUpdatedAt,
                    latestSmsBalanceRawSnippet = latestSnap?.rawBody ?: current.latestSmsBalanceRawSnippet
                )
            }
            TaxExpenseAutoLogger.logFutureTaxesIfEnabled(
                dao = activeDao(),
                prefsManager = prefsManager,
                isArabic = settings.value.language == "ar"
            )
            triggerRealtimeCloudSync()
        }
    }

    private suspend fun runActiveRealmMaintenanceAndSmsScan() {
        if (_storageRealm.value == StorageRealm.SIGNED_OUT) return
        try {
            checkAndApplySalaryScheduler()
            checkAndExecuteAutoPayDebts()
            val currentDebts = activeDao().getAllDebtsList()
            syncDebtRemindersForActiveRealm(currentDebts)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
        if (_storageRealm.value == StorageRealm.CLOUD_MEMORY) {
            val uid = _activeCloudUid.value.ifBlank {
                runCatching { firebaseAuth?.currentUser?.uid }.getOrNull().orEmpty()
            }
            if (uid.isNotBlank()) {
                runCatching { drainQueuedCloudSms(uid) }
            }
        }
        val cfg = settings.value
        if (cfg.hasCompletedPermissionsOnboarding && AlgPosteSmsInboxScanner.hasSmsPermissions(getApplication())) {
            if (cfg.baridiMobSmsSyncEnabled) {
                scanAlgPosteSmsInbox(getApplication(), showFeedback = false)
            } else {
                refreshCurrentBalanceOnlyFromInbox(getApplication(), showFeedback = false)
            }
        }
        triggerRealtimeCloudSync()
    }

    private suspend fun cleanExistingMockDataIfPresent() {
        val prefs = getApplication<Application>().getSharedPreferences("vaultix_guest_prefs", Context.MODE_PRIVATE)
        val cleaned = prefs.getBoolean("mock_data_cleaned_permanent_v2", false)
        if (!cleaned) {
            val guestDao = guestDatabase.appDao()
            val allTrans = guestDao.getAllTransactionsList()
            val mockTitles = setOf(
                "Monthly Salary Deposit",
                "Supermarket & Groceries",
                "Sonelgaz Electricity & Gas",
                "UI/UX Mobile Design"
            )
            for (t in allTrans) {
                if (t.title in mockTitles) {
                    guestDao.deleteTransaction(t)
                }
            }

            val allDebts = guestDao.getAllDebtsList()
            val mockPersons = setOf("Mohamed Lamine", "Karim Benali")
            for (d in allDebts) {
                if (d.personName in mockPersons && (d.note.contains("spare parts") || d.note.contains("Laptop sale"))) {
                    guestDao.deleteDebt(d)
                }
            }
            prefs.edit().putBoolean("mock_data_cleaned_permanent_v2", true).apply()
        }
    }

    /**
     * Smart Salary Scheduler:
     * Checks if current day >= salary payday for the current month.
     * If not already credited this month (or forced manually), credits wallet balance
     * and immediately triggers real-time Cloud sync.
     */
    suspend fun checkAndApplySalaryScheduler(force: Boolean = false) {
        val attributed = withContext(Dispatchers.IO) {
            salarySchedulerMutex.withLock {
                if (_storageRealm.value == StorageRealm.SIGNED_OUT) return@withLock false
                val userConfig = settings.value
                if (!userConfig.hasLocalAccount) return@withLock false
                if (!userConfig.salaryAutoCredit && !force) return@withLock false

                val isAr = userConfig.language == "ar"
                if (!userConfig.salaryAmount.isFinite() || userConfig.salaryAmount <= 0.0) {
                    if (force) {
                        _toastEvent.emit(
                            if (isAr) "يرجى إدخال قيمة راتب صالحة أكبر من 0"
                            else "Please enter a valid salary amount greater than 0"
                        )
                    }
                    return@withLock false
                }

                val cal = Calendar.getInstance()
                val currentYear = cal.get(Calendar.YEAR)
                val currentMonth = cal.get(Calendar.MONTH) + 1 // 1-12
                val currentDay = cal.get(Calendar.DAY_OF_MONTH)
                val maxDayInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val effectivePayday = userConfig.salaryPayday.coerceIn(1, maxDayInMonth)
                val monthYearKey = "$currentYear-$currentMonth"

                if (force || (currentDay >= effectivePayday && userConfig.lastCreditedMonthYear != monthYearKey)) {
                    val cleanEmployer = userConfig.salaryEmployer.trim()
                    val title = if (isAr) {
                        if (cleanEmployer.isNotBlank()) "راتب $cleanEmployer" else "إيداع الراتب"
                    } else {
                        if (cleanEmployer.isNotBlank()) "$cleanEmployer Salary" else "Salary Deposit"
                    }.take(160)
                    val note = if (force) {
                        if (isAr) "إيداع يدوي فوري للراتب ($monthYearKey)"
                        else "Manual Salary Deposit ($monthYearKey)"
                    } else {
                        if (isAr) "إيداع تلقائي من مجدول الراتب الذكي ($monthYearKey)"
                        else "Smart Salary Scheduler automatic deposit ($monthYearKey)"
                    }.take(500)
                    val formattedSalary = formatDzdAmount(userConfig.salaryAmount, if (isAr) "د.ج" else "DZD")

                    activeDao().insertTransaction(
                        TransactionEntity(
                            type = TransactionType.INCOME,
                            amount = userConfig.salaryAmount,
                            category = "salary",
                            title = title,
                            note = note,
                            dateMillis = System.currentTimeMillis(),
                            isSalaryCredit = true
                        )
                    )
                    prefsManager.updateSettings(commitSync = true) {
                        it.copy(lastCreditedMonthYear = monthYearKey)
                    }
                    _toastEvent.emit(
                        if (force) {
                            if (isAr) "تم إيداع راتب $formattedSalary في المحفظة ومزامنته!"
                            else "Salary of $formattedSalary deposited and synced!"
                        } else {
                            if (isAr) "تم إيداع راتب $formattedSalary تلقائياً!"
                            else "Salary of $formattedSalary credited automatically!"
                        }
                    )
                    true
                } else {
                    false
                }
            }
        }
        if (attributed) {
            triggerRealtimeCloudSync()
        }
    }

    /**
     * Debt Management with Auto-Payment:
     * Scans for pending debts with autoPayOnDueDate = true whose due date has arrived.
     */
    /**
     * Debt Management with Auto-Payment:
     * Handles both one-time due date settlements and recurring monthly installments.
     */
    suspend fun checkAndExecuteAutoPayDebts() {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        val currentYear = cal.get(Calendar.YEAR)
        val currentMonth = cal.get(Calendar.MONTH) + 1
        val currentDay = cal.get(Calendar.DAY_OF_MONTH)
        val maxDayInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val monthYearKey = "$currentYear-$currentMonth"

        val autoDebts = activeDao().getPendingAutoPayDebts()
        val isAr = settings.value.language == "ar"

        for (debt in autoDebts) {
            if (debt.isRecurringMonthlyInstallment) {
                // Monthly recurring installment check (clamp 29-31 to shorter months)
                val effectiveInstallmentDay = debt.installmentDayOfMonth.coerceIn(1, maxDayInMonth)
                if (currentDay >= effectiveInstallmentDay && debt.lastInstallmentCreditedMonth != monthYearKey) {
                    val payNow = if (debt.monthlyInstallmentAmount > 0) {
                        minOf(debt.monthlyInstallmentAmount, debt.remainingAmount)
                    } else debt.remainingAmount

                    val newRemaining = (debt.remainingAmount - payNow).coerceAtLeast(0.0)
                    val isFullySettled = newRemaining <= 0.001

                    activeDao().updateDebt(
                        debt.copy(
                            remainingAmount = newRemaining,
                            lastInstallmentCreditedMonth = monthYearKey,
                            isPaid = isFullySettled,
                            paidDateMillis = if (isFullySettled) now else null
                        )
                    )

                    if (debt.type == DebtType.OWED_BY_ME) {
                        activeDao().insertTransaction(
                            TransactionEntity(
                                type = TransactionType.EXPENSE,
                                amount = payNow,
                                category = "debt_payment",
                                title = if (isAr) "قسط تلقائي: ${debt.personName}" else "Auto-Installment: ${debt.personName}",
                                note = if (isAr) "قسط شهري تلقائي ($monthYearKey) - المتبقي: ${newRemaining.toLong()} د.ج"
                                else "Monthly auto-installment ($monthYearKey) - Rem: ${newRemaining.toLong()} DZD",
                                dateMillis = now
                            )
                        )
                    } else {
                        activeDao().insertTransaction(
                            TransactionEntity(
                                type = TransactionType.INCOME,
                                amount = payNow,
                                category = "debt_collection",
                                title = if (isAr) "تحصيل قسط تلقائي: ${debt.personName}" else "Auto-Collected Installment: ${debt.personName}",
                                note = if (isAr) "قسط شهري تلقائي ($monthYearKey) - المتبقي: ${newRemaining.toLong()} د.ج"
                                else "Monthly auto-installment ($monthYearKey) - Rem: ${newRemaining.toLong()} DZD",
                                dateMillis = now
                            )
                        )
                    }
                    _toastEvent.emit(
                        if (isAr) "تمت معالجة قسط تلقائي بقيمة ${formatDzdAmount(payNow, "د.ج")} لـ ${debt.personName}"
                        else "Auto-installment of $payNow DZD processed for ${debt.personName}"
                    )
                }
            } else {
                // One-time full debt settlement on due date
                if (debt.dueDateMillis <= now) {
                    val payAmount = if (debt.remainingAmount > 0) debt.remainingAmount else debt.amount
                    activeDao().updateDebt(
                        debt.copy(
                            remainingAmount = 0.0,
                            isPaid = true,
                            paidDateMillis = now
                        )
                    )
                    if (debt.type == DebtType.OWED_BY_ME) {
                        activeDao().insertTransaction(
                            TransactionEntity(
                                type = TransactionType.EXPENSE,
                                amount = payAmount,
                                category = "debt_payment",
                                title = if (isAr) "سداد دين تلقائي: ${debt.personName}" else "Auto-Paid Debt: ${debt.personName}",
                                note = if (isAr) "تنفيذ تلقائي لسداد الدين عند الاستحقاق (${debt.note})"
                                else "Automatic debt execution on due date (${debt.note})",
                                dateMillis = now
                            )
                        )
                    } else {
                        activeDao().insertTransaction(
                            TransactionEntity(
                                type = TransactionType.INCOME,
                                amount = payAmount,
                                category = "debt_collection",
                                title = if (isAr) "تحصيل دين تلقائي: ${debt.personName}" else "Auto-Received Debt: ${debt.personName}",
                                note = if (isAr) "تحصيل تلقائي للدين عند الاستحقاق (${debt.note})"
                                else "Automatic debt collection on due date (${debt.note})",
                                dateMillis = now
                            )
                        )
                    }
                }
            }
        }
        syncDebtRemindersForActiveRealm()
        triggerRealtimeCloudSync()
    }

    // Transaction Actions
    fun addTransaction(type: TransactionType, amount: Double, category: String, title: String, note: String, dateMillis: Long) {
        if (!amount.isFinite() || amount <= 0.0) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                activeDao().insertTransaction(
                    TransactionEntity(
                        type = type,
                        amount = amount,
                        category = category,
                        title = title,
                        note = note,
                        dateMillis = dateMillis
                    )
                )
            }
            triggerRealtimeCloudSync()
        }
    }

    fun updateTransaction(transaction: TransactionEntity) {
        if (!transaction.amount.isFinite() || transaction.amount <= 0.0) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                activeDao().updateTransaction(transaction)
            }
            triggerRealtimeCloudSync()
            val isAr = settings.value.language == "ar"
            _toastEvent.emit(
                if (isAr) "تم تحديث المعاملة بنجاح ✓" else "Transaction updated ✓"
            )
        }
    }

    fun restoreTransaction(transaction: TransactionEntity) {
        if (!transaction.amount.isFinite() || transaction.amount <= 0.0) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                activeDao().insertTransaction(transaction)
            }
            if (
                transaction.type == TransactionType.EXPENSE &&
                transaction.isPaidFromSavings
            ) {
                prefsManager.updateSettings(commitSync = true) { current ->
                    val deducted = (current.savingsWalletBalance - transaction.amount).coerceAtLeast(0.0)
                    current.copy(savingsWalletBalance = deducted)
                }
            }
            triggerRealtimeCloudSync()
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                activeDao().deleteTransaction(transaction)
            }
            if (
                transaction.type == TransactionType.EXPENSE &&
                transaction.isPaidFromSavings &&
                transaction.amount.isFinite() &&
                transaction.amount > 0.0
            ) {
                val isAr = settings.value.language == "ar"
                val refundTitle = if (isAr) {
                    "استرجاع مصروف ملغى: ${transaction.title}".take(80)
                } else {
                    "Refunded Deleted Expense: ${transaction.title}".take(80)
                }
                val entry = SavingsMovementEntry(
                    type = SavingsMovementType.DEPOSIT,
                    amount = transaction.amount,
                    title = refundTitle,
                    note = transaction.note
                )
                prefsManager.updateSettings(commitSync = true) { current ->
                    val updated = computeSavingsBalanceAfterTransactionDelete(transaction, current.savingsWalletBalance)
                    current.copy(
                        savingsWalletBalance = updated,
                        savingsHistoryJson = SavingsHistoryCodec.prepend(current.savingsHistoryJson, entry)
                    )
                }
                _toastEvent.emit(
                    if (isAr) "تم حذف المصروف وإرجاع ${formatDzdAmount(transaction.amount)} دج إلى محفظة الادخار ✓"
                    else "Deleted expense and refunded ${formatDzdAmount(transaction.amount)} DZD to Savings Wallet ✓"
                )
            }
            triggerRealtimeCloudSync()
        }
    }

    // Debt Actions
    fun addDebt(
        type: DebtType,
        personName: String,
        amount: Double,
        note: String,
        dueDateMillis: Long,
        autoPay: Boolean,
        isRecurring: Boolean = false,
        monthlyInstallment: Double = 0.0,
        installmentDay: Int = 1,
        initialPaidAmount: Double = 0.0
    ) {
        if (!amount.isFinite() || amount <= 0.0) return
        viewModelScope.launch {
            val safePaidInput = if (initialPaidAmount.isFinite()) initialPaidAmount else 0.0
            val validPaid = safePaidInput.coerceIn(0.0, amount)
            val remaining = (amount - validPaid).coerceAtLeast(0.0)
            val isSettled = remaining <= 0.001
            val now = System.currentTimeMillis()

            val newEntity = DebtEntity(
                type = type,
                personName = personName,
                amount = amount,
                remainingAmount = remaining,
                note = note,
                dueDateMillis = dueDateMillis,
                autoPayOnDueDate = autoPay,
                isRecurringMonthlyInstallment = isRecurring,
                monthlyInstallmentAmount = monthlyInstallment,
                installmentDayOfMonth = installmentDay,
                isPaid = isSettled,
                paidDateMillis = if (isSettled) now else null
            )
            withContext(Dispatchers.IO) {
                activeDao().insertDebt(newEntity)
            }
            syncDebtRemindersForActiveRealm()
            triggerRealtimeCloudSync()
            val isAr = settings.value.language == "ar"
            _toastEvent.emit(
                if (isAr) "تم تسجيل الدين بنجاح" else "Debt recorded successfully"
            )
        }
    }

    fun markDebtAsPaid(debt: DebtEntity) {
        viewModelScope.launch {
            val isAr = settings.value.language == "ar"
            val now = System.currentTimeMillis()
            val payAmount = if (debt.remainingAmount > 0) debt.remainingAmount else debt.amount
            withContext(Dispatchers.IO) {
                activeDao().updateDebt(
                    debt.copy(
                        remainingAmount = 0.0,
                        isPaid = true,
                        paidDateMillis = now
                    )
                )
                // Record wallet impact
                if (debt.type == DebtType.OWED_BY_ME) {
                    activeDao().insertTransaction(
                        TransactionEntity(
                            type = TransactionType.EXPENSE,
                            amount = payAmount,
                            category = "debt_payment",
                            title = if (isAr) "دين مسدّد: ${debt.personName}" else "Paid Debt: ${debt.personName}",
                            note = if (isAr) "تسوية يدوية: ${debt.note}" else "Manual settlement: ${debt.note}",
                            dateMillis = now
                        )
                    )
                } else {
                    activeDao().insertTransaction(
                        TransactionEntity(
                            type = TransactionType.INCOME,
                            amount = payAmount,
                            category = "debt_collection",
                            title = if (isAr) "دين محصّل: ${debt.personName}" else "Collected Debt: ${debt.personName}",
                            note = if (isAr) "تسوية يدوية: ${debt.note}" else "Manual settlement: ${debt.note}",
                            dateMillis = now
                        )
                    )
                }
            }
            DebtReminderScheduler.cancelDebtReminder(getApplication(), debt.id)
            syncDebtRemindersForActiveRealm()
            triggerRealtimeCloudSync()
            _toastEvent.emit(
                if (isAr) "تم تحديد الدين كمدفوع وتحديث المحفظة"
                else "Debt marked as paid and wallet updated"
            )
        }
    }

    fun updateDebt(debt: DebtEntity) {
        viewModelScope.launch {
            val isAr = settings.value.language == "ar"
            withContext(Dispatchers.IO) {
                activeDao().updateDebt(debt)
            }
            syncDebtRemindersForActiveRealm()
            triggerRealtimeCloudSync()
            _toastEvent.emit(
                if (isAr) "تم تحديث الدين بنجاح" else "Debt updated successfully"
            )
        }
    }

    fun addAmountToExistingDebt(
        debt: DebtEntity,
        addedAmount: Double,
        extraNote: String = "",
        updatedDueDateMillis: Long? = null
    ) {
        if (!addedAmount.isFinite() || addedAmount <= 0.0) return
        viewModelScope.launch {
            val isAr = settings.value.language == "ar"
            val newTotal = debt.amount + addedAmount
            val newRemaining = debt.remainingAmount.coerceAtLeast(0.0) + addedAmount
            val cleanExtra = extraNote.trim()
            val mergedNote = when {
                cleanExtra.isBlank() -> debt.note
                debt.note.isBlank() -> cleanExtra
                else -> "${debt.note}\n+ ${addedAmount.toLong()}: $cleanExtra"
            }
            val nextDue = updatedDueDateMillis ?: debt.dueDateMillis
            val updatedDebt = debt.copy(
                amount = newTotal,
                remainingAmount = newRemaining,
                isPaid = false,
                paidDateMillis = null,
                dueDateMillis = nextDue,
                note = mergedNote
            )
            withContext(Dispatchers.IO) {
                activeDao().updateDebt(updatedDebt)
            }
            syncDebtRemindersForActiveRealm()
            triggerRealtimeCloudSync()
            _toastEvent.emit(
                if (isAr) {
                    "تمت إضافة ${addedAmount.toLong()} د.ج إلى دين ${debt.personName} • المتبقي: ${newRemaining.toLong()} د.ج"
                } else {
                    "Added ${addedAmount.toLong()} DZD to ${debt.personName} • Remaining: ${newRemaining.toLong()} DZD"
                }
            )
        }
    }

    fun makePartialPayment(debt: DebtEntity, paymentAmount: Double, recordTransaction: Boolean = true) {
        viewModelScope.launch {
            if (!paymentAmount.isFinite() || paymentAmount <= 0.0) return@launch
            val isAr = settings.value.language == "ar"
            val now = System.currentTimeMillis()
            val actualPay = minOf(paymentAmount, debt.remainingAmount)
            val newRemaining = (debt.remainingAmount - actualPay).coerceAtLeast(0.0)
            val isFullySettled = newRemaining <= 0.001

            val updatedDebt = debt.copy(
                remainingAmount = newRemaining,
                isPaid = isFullySettled,
                paidDateMillis = if (isFullySettled) now else debt.paidDateMillis
            )
            withContext(Dispatchers.IO) {
                activeDao().updateDebt(updatedDebt)
                if (recordTransaction) {
                    if (debt.type == DebtType.OWED_BY_ME) {
                        activeDao().insertTransaction(
                            TransactionEntity(
                                type = TransactionType.EXPENSE,
                                amount = actualPay,
                                category = "debt_payment",
                                title = if (isAr) "دفعة جزئية: ${debt.personName}" else "Partial Payment: ${debt.personName}",
                                note = if (isAr) {
                                    if (isFullySettled) "تسوية نهائية (${debt.note})"
                                    else "دفعة جزئية - المتبقي: ${newRemaining.toLong()} د.ج (${debt.note})"
                                } else {
                                    if (isFullySettled) "Final settlement (${debt.note})"
                                    else "Partial payment - Rem: ${newRemaining.toLong()} DZD (${debt.note})"
                                },
                                dateMillis = now
                            )
                        )
                    } else {
                        activeDao().insertTransaction(
                            TransactionEntity(
                                type = TransactionType.INCOME,
                                amount = actualPay,
                                category = "debt_collection",
                                title = if (isAr) "تحصيل جزئي: ${debt.personName}" else "Partial Collection: ${debt.personName}",
                                note = if (isAr) {
                                    if (isFullySettled) "تحصيل نهائي (${debt.note})"
                                    else "تحصيل جزئي - المتبقي: ${newRemaining.toLong()} د.ج (${debt.note})"
                                } else {
                                    if (isFullySettled) "Final collection (${debt.note})"
                                    else "Partial collection - Rem: ${newRemaining.toLong()} DZD (${debt.note})"
                                },
                                dateMillis = now
                            )
                        )
                    }
                }
            }
            syncDebtRemindersForActiveRealm()
            triggerRealtimeCloudSync()

            if (isFullySettled) {
                _toastEvent.emit(
                    if (isAr) "تمت تسوية الدين مع ${debt.personName} بالكامل!"
                    else "Debt with ${debt.personName} fully settled!"
                )
            } else {
                _toastEvent.emit(
                    if (isAr) "تم تسجيل دفعة بقيمة ${actualPay.toLong()} د.ج • المتبقي: ${newRemaining.toLong()} د.ج"
                    else "Payment of ${actualPay.toLong()} DZD recorded. Remaining: ${newRemaining.toLong()} DZD"
                )
            }
        }
    }

    fun deleteDebt(debt: DebtEntity) {
        viewModelScope.launch {
            val isAr = settings.value.language == "ar"
            withContext(Dispatchers.IO) {
                activeDao().deleteDebt(debt)
            }
            DebtReminderScheduler.cancelDebtReminder(getApplication(), debt.id)
            syncDebtRemindersForActiveRealm()
            triggerRealtimeCloudSync()
            _toastEvent.emit(
                if (isAr) "تم حذف سجل الدين" else "Debt record removed"
            )
        }
    }

    fun clearSettledDebts() {
        viewModelScope.launch {
            val isAr = settings.value.language == "ar"
            val count = withContext(Dispatchers.IO) {
                activeDao().clearSettledDebts()
            }
            syncDebtRemindersForActiveRealm()
            triggerRealtimeCloudSync()
            _toastEvent.emit(
                if (isAr) "تم حذف $count ديون مسددة" else "$count settled debts deleted"
            )
        }
    }

    // Salary Settings Actions
    fun updateSalarySettings(amount: Double, payday: Int, employer: String, autoCredit: Boolean) {
        if (!amount.isFinite() || amount < 0.0) return
        val cleanEmployer = employer.trim().take(120)
        prefsManager.updateSettings(commitSync = true) { current ->
            current.copy(
                salaryAmount = amount,
                salaryPayday = payday.coerceIn(1, 31),
                salaryEmployer = cleanEmployer,
                salaryAutoCredit = autoCredit
            )
        }
        triggerRealtimeCloudSync()
        viewModelScope.launch {
            checkAndApplySalaryScheduler(force = false)
        }
    }

    fun depositSalaryNowManually(
        amount: Double? = null,
        payday: Int? = null,
        employer: String? = null,
        autoCredit: Boolean? = null
    ) {
        if (amount != null || payday != null || employer != null || autoCredit != null) {
            val safeAmount = amount?.takeIf { it.isFinite() && it > 0.0 }
            val cleanEmployer = employer?.trim()?.take(120)
            prefsManager.updateSettings(commitSync = true) { current ->
                current.copy(
                    salaryAmount = safeAmount ?: current.salaryAmount,
                    salaryPayday = (payday ?: current.salaryPayday).coerceIn(1, 31),
                    salaryEmployer = cleanEmployer?.ifBlank { current.salaryEmployer } ?: current.salaryEmployer,
                    salaryAutoCredit = autoCredit ?: current.salaryAutoCredit
                )
            }
            triggerRealtimeCloudSync()
        }
        viewModelScope.launch {
            checkAndApplySalaryScheduler(force = true)
        }
    }

    // Classic Card Info Update
    fun updateClassicCardDetails(
        holderName: String,
        cardNumber: String,
        expiryDate: String,
        cvc: String,
        bankStyle: String = settings.value.classicCardBankStyle
    ) {
        val cleanName = holderName.trim().ifBlank {
            settings.value.localUsername.trim().ifBlank { "CARDHOLDER" }
        }
        val cleanDigits = cardNumber.filter { it.isDigit() }.take(16)
        val cleanExpiryDigits = expiryDate.filter { it.isDigit() }.take(4)
        val formattedExpiry = if (cleanExpiryDigits.length == 4) {
            "${cleanExpiryDigits.substring(0, 2)}/${cleanExpiryDigits.substring(2, 4)}"
        } else {
            expiryDate.trim().ifBlank { "11/29" }
        }
        val cleanCvc = cvc.filter { it.isDigit() }.take(4)
        val cleanBankStyle = com.example.data.AlgerianBankCardCatalog.findById(bankStyle).id

        prefsManager.updateSettings(commitSync = true) {
            it.copy(
                classicCardBankStyle = cleanBankStyle,
                classicCardHolderName = cleanName,
                classicCardNumber = cleanDigits,
                classicCardExpiry = formattedExpiry,
                classicCardCvc = cleanCvc
            )
        }
        viewModelScope.launch {
            val isAr = settings.value.language == "ar"
            _toastEvent.emit(
                if (isAr) "تم تحديث معلومات البطاقة بنجاح 💳"
                else "Card details updated successfully 💳"
            )
        }
    }

    fun updateVisaCardDetails(
        provider: String,
        holderName: String,
        cardNumber: String,
        expiryDate: String,
        cvc: String,
        balance: Double = settings.value.visaCardBalance
    ) {
        val cleanProvider = when (provider.uppercase()) {
            "REDOTPAY" -> "REDOTPAY"
            "BYBIT" -> "BYBIT"
            "BINANCE" -> "BINANCE"
            else -> "DEFAULT"
        }
        val cleanName = holderName.trim().ifBlank {
            settings.value.localUsername.trim().ifBlank { "CARDHOLDER" }
        }.uppercase()
        val cleanDigits = cardNumber.filter { it.isDigit() }.take(16)
        val cleanExpiryDigits = expiryDate.filter { it.isDigit() }.take(4)
        val formattedExpiry = if (cleanExpiryDigits.length == 4) {
            "${cleanExpiryDigits.substring(0, 2)}/${cleanExpiryDigits.substring(2, 4)}"
        } else {
            expiryDate.trim().ifBlank { "08/28" }
        }
        val cleanCvc = cvc.filter { it.isDigit() }.take(4)
        val cleanBalance = balance.takeIf { it.isFinite() && it >= 0.0 } ?: settings.value.visaCardBalance

        prefsManager.updateSettings(commitSync = true) {
            it.copy(
                visaCardProvider = cleanProvider,
                visaCardHolderName = cleanName,
                visaCardNumber = cleanDigits,
                visaCardExpiry = formattedExpiry,
                visaCardCvc = cleanCvc,
                visaCardBalance = cleanBalance
            )
        }
        viewModelScope.launch {
            val isAr = settings.value.language == "ar"
            val label = when (cleanProvider) {
                "REDOTPAY" -> if (isAr) "ريدوت باي" else "RedotPay"
                "BYBIT" -> if (isAr) "بايبت" else "Bybit"
                "BINANCE" -> if (isAr) "بينانس" else "Binance"
                else -> if (isAr) "فيزا" else "Visa"
            }
            _toastEvent.emit(
                if (isAr) "تم حفظ بطاقة $label بنجاح 💳"
                else "$label card saved successfully 💳"
            )
        }
    }

    fun updateThirdCardDetails(
        provider: String,
        holderName: String,
        cardNumber: String,
        expiryDate: String,
        cvc: String,
        balance: Double = settings.value.thirdCardBalance
    ) {
        val cleanProvider = when (provider.uppercase()) {
            "REDOTPAY" -> "REDOTPAY"
            "BYBIT" -> "BYBIT"
            "BINANCE" -> "BINANCE"
            else -> "DEFAULT"
        }
        val cleanName = holderName.trim().ifBlank {
            settings.value.localUsername.trim().ifBlank { "CARDHOLDER" }
        }.uppercase()
        val cleanDigits = cardNumber.filter { it.isDigit() }.take(16)
        val cleanExpiryDigits = expiryDate.filter { it.isDigit() }.take(4)
        val formattedExpiry = if (cleanExpiryDigits.length == 4) {
            "${cleanExpiryDigits.substring(0, 2)}/${cleanExpiryDigits.substring(2, 4)}"
        } else {
            expiryDate.trim().ifBlank { "08/28" }
        }
        val cleanCvc = cvc.filter { it.isDigit() }.take(4)
        val cleanBalance = balance.takeIf { it.isFinite() && it >= 0.0 } ?: settings.value.thirdCardBalance

        prefsManager.updateSettings(commitSync = true) {
            it.copy(
                thirdCardEnabled = true,
                thirdCardProvider = cleanProvider,
                thirdCardHolderName = cleanName,
                thirdCardNumber = cleanDigits,
                thirdCardExpiry = formattedExpiry,
                thirdCardCvc = cleanCvc,
                thirdCardBalance = cleanBalance
            )
        }
        viewModelScope.launch {
            val isAr = settings.value.language == "ar"
            val label = when (cleanProvider) {
                "REDOTPAY" -> if (isAr) "ريدوت باي" else "RedotPay"
                "BYBIT" -> if (isAr) "بايبت" else "Bybit"
                "BINANCE" -> if (isAr) "بينانس" else "Binance"
                else -> if (isAr) "فيزا" else "Visa"
            }
            _toastEvent.emit(
                if (isAr) "تم حفظ البطاقة الثالثة ($label) بنجاح 💳"
                else "Third card ($label) saved successfully 💳"
            )
        }
    }

    fun removeThirdCard() {
        prefsManager.updateSettings(commitSync = true) {
            it.copy(
                thirdCardEnabled = false,
                thirdCardNumber = "",
                thirdCardCvc = "",
                thirdCardBalance = 0.0
            )
        }
        viewModelScope.launch {
            val isAr = settings.value.language == "ar"
            _toastEvent.emit(
                if (isAr) "تمت إزالة البطاقة الثالثة 💳"
                else "Third card removed 💳"
            )
        }
    }

    fun updateCardHubOrder(order: List<com.example.data.CardHubSlot>) {
        val encoded = com.example.data.CardHubOrder.encode(order)
        prefsManager.updateSettings(commitSync = true) {
            it.copy(cardHubOrderJson = encoded)
        }
    }

    // App Lock & Auto-Lock Lifecycle Security
    private var backgroundedAtMillis: Long = 0L
    @Volatile
    private var suppressNextAutoLockOnce: Boolean = false

    fun suppressNextAutoLockForExternalFlow() {
        suppressNextAutoLockOnce = true
    }

    fun onAppBackgrounded() {
        collapseAllVaultContainersForSecurity()
        backgroundedAtMillis = System.currentTimeMillis()
        flushPendingSettingsSync()
        flushPendingCloudChangesAsync()
    }

    private fun flushPendingSettingsSync() {
        val uid = _activeCloudUid.value.ifBlank {
            runCatching { firebaseAuth?.currentUser?.uid }.getOrNull().orEmpty()
        }
        prefsManager.flushPendingToDisk(uid)
        if (_storageRealm.value == StorageRealm.CLOUD_MEMORY && uid.isNotBlank()) {
            val currentCfg = settings.value
            val fp = computeCloudSyncedSettingsFingerprint(currentCfg)
            if (hasLocalCloudSettingEdits || (lastSyncedSettingsHash != 0L && fp != lastSyncedSettingsHash)) {
                val appFp = computeCloudSyncedAppearanceFingerprint(currentCfg)
                val appDirty = hasLocalCloudAppearanceEdits || (lastSyncedAppearanceHash != 0L && appFp != lastSyncedAppearanceHash)
                if (appDirty) hasLocalCloudAppearanceEdits = true
                hasLocalCloudSettingEdits = true
                lastPendingCacheSaveAtMillis = System.currentTimeMillis()
                val snapshotDirty = synchronized(pendingDirtyFieldsLock) {
                    pendingDirtySettingFields.toSet()
                }
                CloudPendingSyncCache.savePending(
                    context = getApplication(),
                    uid = uid,
                    settings = currentCfg,
                    markAppearanceDirty = appDirty,
                    commitSync = true,
                    dirtyFields = snapshotDirty
                )
            }
        }
    }

    fun onAppForegrounded() {
        if (suppressNextAutoLockOnce) {
            suppressNextAutoLockOnce = false
            backgroundedAtMillis = 0L
            return
        }
        val cfg = settings.value
        val hasActiveLock = cfg.biometricEnabled
        val timeoutSeconds = cfg.autoLockTimeoutSeconds
        val bgAt = backgroundedAtMillis
        backgroundedAtMillis = 0L
        if (hasActiveLock && timeoutSeconds >= 0 && bgAt > 0L) {
            val elapsedMs = System.currentTimeMillis() - bgAt
            if (elapsedMs >= timeoutSeconds * 1000L) {
                lockApp()
            }
        }
        if (_storageRealm.value == StorageRealm.CLOUD_MEMORY && cfg.hasLocalAccount) {
            triggerRealtimeCloudSync()
        }
    }

    fun lockApp() {
        collapseAllVaultContainersForSecurity()
        com.example.security.ClipboardSecurityHelper.clearIfSensitiveActive(getApplication())
        val cfg = settings.value
        if (cfg.stealthOnLaunch && !cfg.stealthMode) {
            prefsManager.updateSettings { it.copy(stealthMode = true) }
        }
        if (cfg.biometricEnabled) {
            _isAppLocked.value = true
        }
    }

    fun toggleKeyExpanded(keyId: String) {
        _expandedKeyIds.value = if (keyId in _expandedKeyIds.value) {
            _expandedKeyIds.value - keyId
        } else {
            _expandedKeyIds.value + keyId
        }
    }

    fun collapseAllKeys() {
        _expandedKeyIds.value = emptySet()
        _revealedKeyIds.value = emptySet()
    }

    fun toggleKeyRevealed(keyId: String) {
        _revealedKeyIds.value = if (keyId in _revealedKeyIds.value) {
            _revealedKeyIds.value - keyId
        } else {
            _revealedKeyIds.value + keyId
        }
    }

    fun toggleCcpExpanded(accountId: String) {
        _expandedCcpIds.value = if (accountId in _expandedCcpIds.value) {
            _expandedCcpIds.value - accountId
        } else {
            _expandedCcpIds.value + accountId
        }
    }

    fun collapseAllCcps() {
        _expandedCcpIds.value = emptySet()
    }

    fun toggleCcpHidden(accountId: String) {
        val next = if (accountId in _hiddenCcpIds.value) {
            _hiddenCcpIds.value - accountId
        } else {
            _hiddenCcpIds.value + accountId
        }
        _hiddenCcpIds.value = next
        VaultDisplayStateStore.setHiddenCcpIds(getApplication(), activeVaultSessionKey.value, next)
    }

    fun collapseAllVaultContainersForSecurity() {
        _expandedKeyIds.value = emptySet()
        _revealedKeyIds.value = emptySet()
        _expandedCcpIds.value = emptySet()
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefsManager.updateSettings(commitSync = true) { it.copy(biometricEnabled = enabled) }
        val uid = _activeCloudUid.value
        if (_storageRealm.value == StorageRealm.CLOUD_MEMORY && uid.isNotBlank()) {
            SessionMetaStore.setCloudBiometricGate(getApplication(), uid, enabled)
        }
    }

    fun setAutoLockTimeoutSeconds(seconds: Int) {
        val normalized = when (seconds) {
            -1, 0, 30, 60, 300 -> seconds
            else -> 30
        }
        prefsManager.updateSettings(commitSync = true) { it.copy(autoLockTimeoutSeconds = normalized) }
    }

    fun unlockAppByBiometrics() {
        userInteractedWithLockThisLaunch = true
        backgroundedAtMillis = 0L
        val cfg = settings.value
        if (cfg.stealthOnLaunch && !cfg.stealthMode) {
            prefsManager.updateSettings(commitSync = true) { it.copy(stealthMode = true) }
        }
        _isAppLocked.value = false
    }

    fun disableBiometricsAndUnlock() {
        userInteractedWithLockThisLaunch = true
        backgroundedAtMillis = 0L
        prefsManager.updateSettings(commitSync = true) {
            it.copy(
                biometricEnabled = false,
                stealthMode = if (it.stealthOnLaunch) true else it.stealthMode
            )
        }
        val uid = _activeCloudUid.value
        if (_storageRealm.value == StorageRealm.CLOUD_MEMORY && uid.isNotBlank()) {
            SessionMetaStore.setCloudBiometricGate(getApplication(), uid, false)
        }
        _isAppLocked.value = false
    }

    // Appearance & Localization
    fun setLanguage(lang: String) {
        prefsManager.updateSettings(commitSync = false) { it.copy(language = lang) }
    }

    fun setThemeMode(mode: String) {
        prefsManager.updateSettings(commitSync = false) { it.copy(themeMode = mode) }
    }

    fun setDesignStyle(style: String) {
        prefsManager.updateSettings(commitSync = false) { it.copy(designStyle = style) }
    }

    fun setBreathingGlowEnabled(enabled: Boolean) {
        prefsManager.updateSettings(commitSync = false) { it.copy(breathingGlowEnabled = enabled) }
    }

    fun setAmoledBlackEnabled(enabled: Boolean) {
        prefsManager.updateSettings(commitSync = false) { it.copy(amoledBlackEnabled = enabled) }
    }

    fun setGlassIntensity(intensity: String) {
        val valid = intensity.takeIf { it in setOf("TRANSLUCENT", "BALANCED", "SOLID") } ?: "BALANCED"
        prefsManager.updateSettings(commitSync = false) { it.copy(glassIntensity = valid) }
    }

    fun setCornerStyle(style: String) {
        val valid = style.takeIf { it in setOf("SHARP", "MEDIUM", "ROUNDED", "PILL") } ?: "ROUNDED"
        prefsManager.updateSettings(commitSync = false) { it.copy(cornerStyle = valid) }
    }

    fun setFontStylePreference(fontStyle: String) {
        val valid = fontStyle.takeIf { it in setOf("DEFAULT", "MODERN", "ROUNDED", "MONO") } ?: "DEFAULT"
        prefsManager.updateSettings(commitSync = false) { it.copy(fontStylePreference = valid) }
    }

    fun setTabularNumbersEnabled(enabled: Boolean) {
        prefsManager.updateSettings(commitSync = false) { it.copy(tabularNumbersEnabled = enabled) }
    }

    fun setLayoutDensity(density: String) {
        val valid = density.takeIf { it in setOf("COMPACT", "COMFORTABLE", "LARGE") } ?: "COMFORTABLE"
        prefsManager.updateSettings(commitSync = false) { it.copy(layoutDensity = valid) }
    }

    fun setReduceMotionEnabled(enabled: Boolean) {
        prefsManager.updateSettings(commitSync = false) { it.copy(reduceMotionEnabled = enabled) }
    }

    fun setPowerSavingModeEnabled(enabled: Boolean) {
        prefsManager.updateSettings(commitSync = false) { it.copy(powerSavingModeEnabled = enabled) }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        prefsManager.updateSettings(commitSync = false) { it.copy(hapticFeedbackEnabled = enabled) }
    }

    fun setStealthOnLaunch(enabled: Boolean) {
        prefsManager.updateSettings(commitSync = false) { it.copy(stealthOnLaunch = enabled) }
    }

    fun setLiquidGlassLabEnabled(enabled: Boolean) {
        prefsManager.updateSettings(commitSync = true) { it.copy(liquidGlassLabEnabled = enabled) }
    }

    fun updateLiquidGlassLabOptics(
        cornerRadiusDp: Float? = null,
        blurRadiusDp: Float? = null,
        refractionStrength: Float? = null,
        edgeFalloff: Float? = null,
        lensZoom: Float? = null,
        refractionCurve: Float? = null,
        chromaticDispersion: Float? = null,
        specularStrength: Float? = null,
        tintAlpha: Float? = null,
        accentGlowAlpha: Float? = null,
        commitSync: Boolean = false
    ) {
        prefsManager.updateSettings(commitSync = commitSync) { cur ->
            cur.copy(
                liquidGlassCornerRadiusDp = (cornerRadiusDp ?: cur.liquidGlassCornerRadiusDp).coerceIn(8f, 36f),
                liquidGlassBlurRadiusDp = (blurRadiusDp ?: cur.liquidGlassBlurRadiusDp).coerceIn(0f, 34f),
                liquidGlassRefractionStrength = (refractionStrength ?: cur.liquidGlassRefractionStrength).coerceIn(0f, 28f),
                liquidGlassEdgeFalloff = (edgeFalloff ?: cur.liquidGlassEdgeFalloff).coerceIn(0.10f, 0.60f),
                liquidGlassLensZoom = (lensZoom ?: cur.liquidGlassLensZoom).coerceIn(0.90f, 1.15f),
                liquidGlassRefractionCurve = (refractionCurve ?: cur.liquidGlassRefractionCurve).coerceIn(1.0f, 4.0f),
                liquidGlassChromaticDispersion = (chromaticDispersion ?: cur.liquidGlassChromaticDispersion).coerceIn(0.0f, 0.30f),
                liquidGlassSpecularStrength = (specularStrength ?: cur.liquidGlassSpecularStrength).coerceIn(0f, 1.4f),
                liquidGlassTintAlpha = (tintAlpha ?: cur.liquidGlassTintAlpha).coerceIn(0.12f, 0.78f),
                liquidGlassAccentGlowAlpha = (accentGlowAlpha ?: cur.liquidGlassAccentGlowAlpha).coerceIn(0f, 0.50f)
            )
        }
    }

    fun resetLiquidGlassLabOptics() {
        prefsManager.updateSettings(commitSync = true) {
            it.copy(
                liquidGlassCornerRadiusDp = 26f,
                liquidGlassBlurRadiusDp = 22f,
                liquidGlassRefractionStrength = 16f,
                liquidGlassEdgeFalloff = 0.28f,
                liquidGlassLensZoom = 1.04f,
                liquidGlassRefractionCurve = 2.2f,
                liquidGlassChromaticDispersion = 0.08f,
                liquidGlassSpecularStrength = 0.85f,
                liquidGlassTintAlpha = 0.40f,
                liquidGlassAccentGlowAlpha = 0.24f
            )
        }
    }

    fun resetAppearanceSettings() {
        prefsManager.updateSettings(commitSync = true) {
            it.copy(
                amoledBlackEnabled = false,
                glassIntensity = "BALANCED",
                cornerStyle = "ROUNDED",
                fontStylePreference = "DEFAULT",
                tabularNumbersEnabled = false,
                layoutDensity = "COMFORTABLE",
                reduceMotionEnabled = false,
                powerSavingModeEnabled = false,
                hapticFeedbackEnabled = true,
                stealthOnLaunch = false,
                breathingGlowEnabled = true,
                liquidGlassLabEnabled = false,
                liquidGlassCornerRadiusDp = 26f,
                liquidGlassBlurRadiusDp = 22f,
                liquidGlassRefractionStrength = 16f,
                liquidGlassEdgeFalloff = 0.28f,
                liquidGlassLensZoom = 1.04f,
                liquidGlassRefractionCurve = 2.2f,
                liquidGlassChromaticDispersion = 0.08f,
                liquidGlassSpecularStrength = 0.85f,
                liquidGlassTintAlpha = 0.40f,
                liquidGlassAccentGlowAlpha = 0.24f
            )
        }
    }

    fun setScreenshotProtectionEnabled(enabled: Boolean) {
        prefsManager.updateSettings(commitSync = true) { it.copy(screenshotProtectionEnabled = enabled) }
    }

    fun addVaultKey(
        label: String,
        username: String,
        secretValue: String,
        category: String,
        note: String,
        isPinned: Boolean = false,
        appPresetId: String = "custom"
    ) {
        val cleanLabel = label.trim()
        val cleanSecret = secretValue.trim()
        if (cleanLabel.isEmpty() || cleanSecret.isEmpty()) return
        val resolvedPreset = appPresetId.trim().ifBlank {
            VaultAppPresets.detectFromLabel(cleanLabel)?.id ?: "custom"
        }
        val now = System.currentTimeMillis()
        prefsManager.updateSettings(commitSync = true) { current ->
            val updated = HubVaultCodec.parseVaultKeys(current.vaultKeysJson) + VaultKeyEntry(
                label = cleanLabel,
                username = username.trim(),
                secretValue = cleanSecret,
                category = category.ifBlank { "APP" },
                note = note.trim(),
                isPinned = isPinned,
                pinnedAt = if (isPinned) now else 0L,
                createdAt = now,
                appPresetId = resolvedPreset
            )
            current.copy(vaultKeysJson = HubVaultCodec.encodeVaultKeys(updated))
        }
    }

    fun updateVaultKey(
        keyId: String,
        label: String,
        username: String,
        secretValue: String,
        category: String,
        note: String,
        isPinned: Boolean = false,
        appPresetId: String = "custom"
    ) {
        val cleanLabel = label.trim()
        val cleanSecret = secretValue.trim()
        if (cleanLabel.isEmpty() || cleanSecret.isEmpty()) return
        val resolvedPreset = appPresetId.trim().ifBlank {
            VaultAppPresets.detectFromLabel(cleanLabel)?.id ?: "custom"
        }
        val now = System.currentTimeMillis()
        prefsManager.updateSettings(commitSync = true) { current ->
            val updated = HubVaultCodec.parseVaultKeys(current.vaultKeysJson).map { item ->
                if (item.id == keyId) {
                    item.copy(
                        label = cleanLabel,
                        username = username.trim(),
                        secretValue = cleanSecret,
                        category = category.ifBlank { "APP" },
                        note = note.trim(),
                        isPinned = isPinned,
                        pinnedAt = when {
                            isPinned && !item.isPinned -> now
                            isPinned -> item.pinnedAt.takeIf { it > 0L } ?: now
                            else -> 0L
                        },
                        appPresetId = resolvedPreset
                    )
                } else {
                    item
                }
            }
            current.copy(vaultKeysJson = HubVaultCodec.encodeVaultKeys(updated))
        }
    }

    fun togglePinVaultKey(keyId: String) {
        val now = System.currentTimeMillis()
        prefsManager.updateSettings(commitSync = true) { current ->
            val updated = HubVaultCodec.parseVaultKeys(current.vaultKeysJson).map { item ->
                if (item.id == keyId) {
                    val nextPinned = !item.isPinned
                    item.copy(
                        isPinned = nextPinned,
                        pinnedAt = if (nextPinned) now else 0L
                    )
                } else {
                    item
                }
            }
            current.copy(vaultKeysJson = HubVaultCodec.encodeVaultKeys(updated))
        }
    }

    fun deleteVaultKey(keyId: String) {
        _expandedKeyIds.value = _expandedKeyIds.value - keyId
        _revealedKeyIds.value = _revealedKeyIds.value - keyId
        prefsManager.updateSettings(commitSync = true) { current ->
            val updated = HubVaultCodec.parseVaultKeys(current.vaultKeysJson).filterNot { it.id == keyId }
            current.copy(vaultKeysJson = HubVaultCodec.encodeVaultKeys(updated))
        }
    }

    fun addCcpAccount(
        firstName: String,
        lastName: String,
        ccpNumber: String,
        ccpKey: String,
        ripNumber: String,
        agencyNote: String,
        contactName: String = "",
        contactUri: String = "",
        contactPhone: String = "",
        isPinned: Boolean = false,
        appPresetId: String = "algerie_poste"
    ) {
        val cleanFirst = firstName.trim()
        val cleanLast = lastName.trim()
        val fullName = listOf(cleanFirst, cleanLast).filter { it.isNotEmpty() }.joinToString(" ")
        val cleanCcp = ccpNumber.filter { it.isDigit() }
        val cleanRip = ripNumber.filter { it.isDigit() }.take(20)
        if (fullName.isEmpty() || (cleanCcp.isEmpty() && cleanRip.isEmpty())) return

        val existing = HubVaultCodec.parseCcpAccounts(settings.value.ccpAccountsJson)
        if (existing.size >= HubVaultCodec.MAX_CCP_PROFILES) {
            viewModelScope.launch {
                val isAr = settings.value.language == "ar"
                _toastEvent.emit(
                    if (isAr) "تم بلوغ الحد الأقصى (${HubVaultCodec.MAX_CCP_PROFILES} ملف)"
                    else "Maximum limit reached (${HubVaultCodec.MAX_CCP_PROFILES} profiles)"
                )
            }
            return
        }

        val resolvedPreset = appPresetId.trim().ifBlank { "algerie_poste" }
        val now = System.currentTimeMillis()
        prefsManager.updateSettings(commitSync = true) { current ->
            val currentList = HubVaultCodec.parseCcpAccounts(current.ccpAccountsJson)
            if (currentList.size >= HubVaultCodec.MAX_CCP_PROFILES) return@updateSettings current
            val updated = currentList + CcpAccountEntry(
                firstName = cleanFirst,
                lastName = cleanLast,
                holderName = fullName,
                ccpNumber = cleanCcp,
                ccpKey = ccpKey.filter { it.isDigit() }.take(2),
                ripFull = cleanRip,
                agencyNote = agencyNote.trim(),
                contactName = contactName.trim(),
                contactUri = contactUri.trim(),
                contactPhone = contactPhone.trim(),
                isPinned = isPinned,
                pinnedAt = if (isPinned) now else 0L,
                createdAt = now,
                appPresetId = resolvedPreset
            )
            current.copy(ccpAccountsJson = HubVaultCodec.encodeCcpAccounts(updated))
        }
    }

    fun updateCcpAccount(
        accountId: String,
        firstName: String,
        lastName: String,
        ccpNumber: String,
        ccpKey: String,
        ripNumber: String,
        agencyNote: String,
        contactName: String = "",
        contactUri: String = "",
        contactPhone: String = "",
        isPinned: Boolean = false,
        appPresetId: String = "algerie_poste"
    ) {
        val cleanFirst = firstName.trim()
        val cleanLast = lastName.trim()
        val fullName = listOf(cleanFirst, cleanLast).filter { it.isNotEmpty() }.joinToString(" ")
        val cleanCcp = ccpNumber.filter { it.isDigit() }
        val cleanRip = ripNumber.filter { it.isDigit() }.take(20)
        if (fullName.isEmpty() || (cleanCcp.isEmpty() && cleanRip.isEmpty())) return
        val resolvedPreset = appPresetId.trim().ifBlank { "algerie_poste" }
        val now = System.currentTimeMillis()

        prefsManager.updateSettings(commitSync = true) { current ->
            val updated = HubVaultCodec.parseCcpAccounts(current.ccpAccountsJson).map { item ->
                if (item.id == accountId) {
                    item.copy(
                        firstName = cleanFirst,
                        lastName = cleanLast,
                        holderName = fullName,
                        ccpNumber = cleanCcp,
                        ccpKey = ccpKey.filter { it.isDigit() }.take(2),
                        ripFull = cleanRip,
                        agencyNote = agencyNote.trim(),
                        contactName = contactName.trim(),
                        contactUri = contactUri.trim(),
                        contactPhone = contactPhone.trim(),
                        isPinned = isPinned,
                        pinnedAt = when {
                            isPinned && !item.isPinned -> now
                            isPinned -> item.pinnedAt.takeIf { it > 0L } ?: now
                            else -> 0L
                        },
                        appPresetId = resolvedPreset
                    )
                } else {
                    item
                }
            }
            current.copy(ccpAccountsJson = HubVaultCodec.encodeCcpAccounts(updated))
        }
    }

    fun togglePinCcpAccount(accountId: String) {
        val now = System.currentTimeMillis()
        prefsManager.updateSettings(commitSync = true) { current ->
            val updated = HubVaultCodec.parseCcpAccounts(current.ccpAccountsJson).map { item ->
                if (item.id == accountId) {
                    val nextPinned = !item.isPinned
                    item.copy(
                        isPinned = nextPinned,
                        pinnedAt = if (nextPinned) now else 0L
                    )
                } else {
                    item
                }
            }
            current.copy(ccpAccountsJson = HubVaultCodec.encodeCcpAccounts(updated))
        }
    }

    fun deleteCcpAccount(accountId: String) {
        _expandedCcpIds.value = _expandedCcpIds.value - accountId
        val nextHidden = _hiddenCcpIds.value - accountId
        _hiddenCcpIds.value = nextHidden
        VaultDisplayStateStore.setHiddenCcpIds(getApplication(), activeVaultSessionKey.value, nextHidden)
        prefsManager.updateSettings(commitSync = true) { current ->
            val updated = HubVaultCodec.parseCcpAccounts(current.ccpAccountsJson).filterNot { it.id == accountId }
            current.copy(ccpAccountsJson = HubVaultCodec.encodeCcpAccounts(updated))
        }
    }

    // Stealth Mode (Privacy / Shake to Hide)
    fun toggleStealthMode(): Boolean {
        val current = settings.value.stealthMode
        val next = !current
        val isAr = settings.value.language == "ar"
        prefsManager.updateSettings(commitSync = false) { it.copy(stealthMode = next) }
        viewModelScope.launch {
            if (next) {
                _toastEvent.emit(
                    if (isAr) "وضع التخفي نشط • المبالغ المالية مخفية"
                    else "Stealth Mode Active • Financial amounts masked"
                )
            } else {
                _toastEvent.emit(
                    if (isAr) "تم إيقاف وضع التخفي • المبالغ ظاهرة"
                    else "Stealth Mode Disabled • Amounts revealed"
                )
            }
        }
        return next
    }

    // Savings Wallet (محفظة الادخار) Actions
    fun transferToSavings(amount: Double, note: String = "") =
        depositToSavings(amount = amount, note = note, fromExternal = false)

    fun depositToSavings(amount: Double, note: String = "", fromExternal: Boolean = false) {
        if (!amount.isFinite() || amount <= 0.0) return
        val isAr = settings.value.language == "ar"
        if (!fromExternal) {
            val currentAvailable = financialSummary.value.totalBalance
            if (amount > currentAvailable && currentAvailable > 0) {
                viewModelScope.launch {
                    _toastEvent.emit(
                        if (isAr) "تنبيه: المبلغ المراد تحويله أكبر من الرصيد المتاح (${formatDzdAmount(currentAvailable)} دج)"
                        else "Notice: Amount exceeds available balance (${formatDzdAmount(currentAvailable)} DZD)"
                    )
                }
            }
        }
        val entry = SavingsMovementEntry(
            type = SavingsMovementType.DEPOSIT,
            amount = amount,
            title = if (fromExternal) {
                if (isAr) "إيداع خارجي إلى الادخار" else "External Deposit to Savings"
            } else {
                if (isAr) "إيداع إلى الادخار" else "Deposit to Savings"
            },
            note = note,
            fromExternal = fromExternal
        )
        prefsManager.updateSettings(commitSync = true) { current ->
            val updated = current.savingsWalletBalance + amount
            val updatedExternal = if (fromExternal) {
                current.savingsExternalBalance.coerceAtLeast(0.0) + amount
            } else {
                current.savingsExternalBalance.coerceAtLeast(0.0)
            }
            current.copy(
                savingsWalletBalance = updated,
                savingsExternalBalance = updatedExternal,
                savingsHistoryJson = SavingsHistoryCodec.prepend(current.savingsHistoryJson, entry)
            )
        }
        viewModelScope.launch {
            _toastEvent.emit(
                if (fromExternal) {
                    if (isAr) "تمت إضافة ${formatDzdAmount(amount)} دج من خارج المحفظة إلى الادخار دون المساس برصيدك أو الدخل 💰"
                    else "Savings Wallet: +${formatDzdAmount(amount)} DZD added from outside wallet (balance & Income unchanged) 💰"
                } else {
                    if (isAr) "تم تحويل ${formatDzdAmount(amount)} دج إلى محفظة الادخار بنجاح 💰"
                    else "Savings Wallet: ${formatDzdAmount(amount)} DZD transferred to savings 💰"
                }
            )
        }
    }

    fun withdrawFromSavings(amount: Double, note: String = "") {
        if (!amount.isFinite() || amount <= 0.0) return
        val isAr = settings.value.language == "ar"
        val currentSavings = settings.value.savingsWalletBalance
        val actualWithdraw = amount.coerceAtMost(currentSavings)
        if (actualWithdraw <= 0.0) return
        val entry = SavingsMovementEntry(
            type = SavingsMovementType.WITHDRAW,
            amount = actualWithdraw,
            title = if (isAr) "سحب إلى الرصيد المتاح" else "Withdraw to Available",
            note = note
        )
        prefsManager.updateSettings(commitSync = true) { current ->
            val updated = (current.savingsWalletBalance - actualWithdraw).coerceAtLeast(0.0)
            current.copy(
                savingsWalletBalance = updated,
                savingsHistoryJson = SavingsHistoryCodec.prepend(current.savingsHistoryJson, entry)
            )
        }
        viewModelScope.launch {
            _toastEvent.emit(
                if (isAr) "تم استرجاع ${formatDzdAmount(actualWithdraw)} دج إلى الرصيد المتاح بنجاح 🔄"
                else "Savings Wallet: ${formatDzdAmount(actualWithdraw)} DZD withdrawn back to available balance 🔄"
            )
        }
    }

    fun spendFromSavings(amount: Double, title: String, category: String, note: String) {
        if (!amount.isFinite() || amount <= 0.0) return
        val currentSavings = settings.value.savingsWalletBalance
        if (amount > currentSavings) {
            viewModelScope.launch {
                val isAr = settings.value.language == "ar"
                _toastEvent.emit(
                    if (isAr) "رصيد محفظة الادخار غير كافٍ (${formatDzdAmount(currentSavings)} دج)"
                    else "Insufficient savings wallet balance (${formatDzdAmount(currentSavings)} DZD)"
                )
            }
            return
        }

        val isAr = settings.value.language == "ar"
        val resolvedTitle = title.ifBlank { if (isAr) "مصروف من محفظة الادخار" else "Savings Expense" }
        val entry = SavingsMovementEntry(
            type = SavingsMovementType.SPEND,
            amount = amount,
            title = resolvedTitle,
            note = note
        )

        // 1. Deduct directly from savings balance & record in history
        prefsManager.updateSettings(commitSync = true) { current ->
            val updated = (current.savingsWalletBalance - amount).coerceAtLeast(0.0)
            current.copy(
                savingsWalletBalance = updated,
                savingsHistoryJson = SavingsHistoryCodec.prepend(current.savingsHistoryJson, entry)
            )
        }

        // 2. Automatically record in Expenses page (صفحة المصاريف)
        viewModelScope.launch {
            val savingsTagNote = if (isAr) {
                if (note.isNotBlank()) "تم الصرف من محفظة الادخار • $note" else "تم الصرف مباشرة من محفظة الادخار"
            } else {
                if (note.isNotBlank()) "Paid from Savings Wallet • $note" else "Paid directly from Savings Wallet"
            }

            withContext(Dispatchers.IO) {
                activeDao().insertTransaction(
                    TransactionEntity(
                        type = TransactionType.EXPENSE,
                        amount = amount,
                        category = category.ifBlank { "savings_expense" },
                        title = resolvedTitle,
                        note = savingsTagNote,
                        dateMillis = System.currentTimeMillis(),
                        isPaidFromSavings = true
                    )
                )
            }
            triggerRealtimeCloudSync()

            _toastEvent.emit(
                if (isAr) "تم تسجيل المصروف بنجاح (${formatDzdAmount(amount)} دج) وخصمه من محفظة الادخار 💳"
                else "Expense of ${formatDzdAmount(amount)} DZD recorded and deducted from Savings Wallet 💳"
            )
        }
    }

    fun setSavingsGoal(goalAmount: Double) {
        val safe = goalAmount.coerceAtLeast(0.0)
        prefsManager.updateSettings(commitSync = true) { it.copy(savingsGoalAmount = safe) }
    }

    fun clearSavingsHistory() {
        prefsManager.updateSettings(commitSync = true) { it.copy(savingsHistoryJson = "[]") }
    }

    // Keep vault aliases for dashboard compatibility
    fun lockToVault(amount: Double) = transferToSavings(amount)
    fun unlockFromVault(amount: Double) = withdrawFromSavings(amount)

    // Backup & Restore (Supports both sanitized JSON and AES-256-GCM passphrase-encrypted backups)
    suspend fun exportBackupJson(passphrase: String = ""): String {
        val trans = activeDao().getAllTransactionsList()
        val debts = activeDao().getAllDebtsList()
        val archivedSms = activeDao().getAllArchivedAlgPosteSmsList()
        val userConfig = settings.value
        val usePassphraseEncryption = passphrase.isNotBlank()

        val payload = BackupPayload(
            exportTimestamp = System.currentTimeMillis(),
            appVersion = APP_VERSION,
            developer = DEVELOPER_NAME,
            transactions = trans,
            debts = debts,
            salaryAmount = userConfig.salaryAmount,
            salaryPayday = userConfig.salaryPayday,
            salaryEmployer = userConfig.salaryEmployer,
            classicCardHolderName = userConfig.classicCardHolderName,
            classicCardNumber = userConfig.classicCardNumber,
            classicCardExpiry = userConfig.classicCardExpiry,
            classicCardCvc = userConfig.classicCardCvc,
            archivedAlgPosteSms = archivedSms,
            classicCardBankStyle = userConfig.classicCardBankStyle,
            visaCardProvider = userConfig.visaCardProvider,
            visaCardHolderName = userConfig.visaCardHolderName,
            visaCardNumber = userConfig.visaCardNumber,
            visaCardExpiry = userConfig.visaCardExpiry,
            visaCardCvc = userConfig.visaCardCvc,
            visaCardBalance = userConfig.visaCardBalance,
            thirdCardEnabled = userConfig.thirdCardEnabled,
            thirdCardProvider = userConfig.thirdCardProvider,
            thirdCardHolderName = userConfig.thirdCardHolderName,
            thirdCardNumber = userConfig.thirdCardNumber,
            thirdCardExpiry = userConfig.thirdCardExpiry,
            thirdCardCvc = userConfig.thirdCardCvc,
            thirdCardBalance = userConfig.thirdCardBalance,
            vaultKeysJson = userConfig.vaultKeysJson,
            ccpAccountsJson = userConfig.ccpAccountsJson,
            savingsWalletBalance = userConfig.savingsWalletBalance,
            savingsExternalBalance = userConfig.savingsExternalBalance,
            savingsGoalAmount = userConfig.savingsGoalAmount,
            savingsHistoryJson = userConfig.savingsHistoryJson,
            includeAssetsInSavingsTotal = userConfig.includeAssetsInSavingsTotal,
            goldAssetHoldingsJson = userConfig.goldAssetHoldingsJson,
            binanceHoldingsJson = userConfig.binanceHoldingsJson,
            cardHubOrderJson = userConfig.cardHubOrderJson,
            localUsername = userConfig.localUsername,
            localWilayaCode = userConfig.localWilayaCode,
            localWilayaName = userConfig.localWilayaName,
            localCommuneName = userConfig.localCommuneName,
            amoledBlackEnabled = userConfig.amoledBlackEnabled,
            glassIntensity = userConfig.glassIntensity,
            cornerStyle = userConfig.cornerStyle,
            fontStylePreference = userConfig.fontStylePreference,
            tabularNumbersEnabled = userConfig.tabularNumbersEnabled,
            layoutDensity = userConfig.layoutDensity,
            reduceMotionEnabled = userConfig.reduceMotionEnabled,
            powerSavingModeEnabled = userConfig.powerSavingModeEnabled,
            hapticFeedbackEnabled = userConfig.hapticFeedbackEnabled,
            stealthOnLaunch = userConfig.stealthOnLaunch,
            breathingGlowEnabled = userConfig.breathingGlowEnabled,
            liquidGlassLabEnabled = userConfig.liquidGlassLabEnabled,
            liquidGlassCornerRadiusDp = userConfig.liquidGlassCornerRadiusDp,
            liquidGlassBlurRadiusDp = userConfig.liquidGlassBlurRadiusDp,
            liquidGlassRefractionStrength = userConfig.liquidGlassRefractionStrength,
            liquidGlassEdgeFalloff = userConfig.liquidGlassEdgeFalloff,
            liquidGlassLensZoom = userConfig.liquidGlassLensZoom,
            liquidGlassRefractionCurve = userConfig.liquidGlassRefractionCurve,
            liquidGlassChromaticDispersion = userConfig.liquidGlassChromaticDispersion,
            liquidGlassSpecularStrength = userConfig.liquidGlassSpecularStrength,
            liquidGlassTintAlpha = userConfig.liquidGlassTintAlpha,
            liquidGlassAccentGlowAlpha = userConfig.liquidGlassAccentGlowAlpha
        )

        val output = if (usePassphraseEncryption) {
            withContext(Dispatchers.Default) {
                val fullJson = payload.toJsonString(includeSensitiveCardFields = true)
                VaultCryptoManager.encryptBackupWithPassphrase(fullJson, passphrase)
            }
        } else {
            payload.toJsonString(includeSensitiveCardFields = false)
        }

        prefsManager.updateSettings(commitSync = true) {
            it.copy(lastBackupTimestamp = System.currentTimeMillis())
        }
        return output
    }

    suspend fun restoreFromBackupWithOutcome(
        rawContent: String,
        passphrase: String = ""
    ): BackupRestoreOutcome {
        val plainJson = if (VaultCryptoManager.isEncryptedBackupEnvelope(rawContent)) {
            if (passphrase.isBlank()) return BackupRestoreOutcome.WRONG_PASSWORD_OR_TAMPERED
            val decrypted = withContext(Dispatchers.Default) {
                VaultCryptoManager.decryptBackupWithPassphrase(rawContent, passphrase)
            } ?: return BackupRestoreOutcome.WRONG_PASSWORD_OR_TAMPERED
            decrypted
        } else {
            rawContent
        }

        val payload = BackupPayload.fromJsonString(plainJson)
            ?: return BackupRestoreOutcome.INVALID_FORMAT

        activeDatabase().withTransaction {
            activeDao().clearAllTransactions()
            activeDao().clearAllDebts()

            activeDao().insertTransactions(payload.transactions)
            activeDao().insertDebts(payload.debts)
            if (payload.archivedAlgPosteSms.isNotEmpty()) {
                // Merge into permanent archive without deleting existing permanent SMS records
                activeDao().insertArchivedSmsIfMissing(payload.archivedAlgPosteSms)
            }
        }

        prefsManager.updateSettings(commitSync = true) {
            it.copy(
                salaryAmount = payload.salaryAmount,
                salaryPayday = payload.salaryPayday,
                salaryEmployer = payload.salaryEmployer,
                classicCardBankStyle = payload.classicCardBankStyle.ifBlank { it.classicCardBankStyle },
                classicCardHolderName = payload.classicCardHolderName,
                classicCardNumber = payload.classicCardNumber.ifBlank { it.classicCardNumber },
                classicCardExpiry = payload.classicCardExpiry,
                classicCardCvc = payload.classicCardCvc.ifBlank { it.classicCardCvc },
                visaCardProvider = payload.visaCardProvider.ifBlank { it.visaCardProvider },
                visaCardHolderName = payload.visaCardHolderName.ifBlank { it.visaCardHolderName },
                visaCardNumber = payload.visaCardNumber.ifBlank { it.visaCardNumber },
                visaCardExpiry = payload.visaCardExpiry.ifBlank { it.visaCardExpiry },
                visaCardCvc = payload.visaCardCvc.ifBlank { it.visaCardCvc },
                visaCardBalance = payload.visaCardBalance ?: it.visaCardBalance,
                thirdCardEnabled = payload.thirdCardEnabled || it.thirdCardEnabled,
                thirdCardProvider = payload.thirdCardProvider.ifBlank { it.thirdCardProvider },
                thirdCardHolderName = payload.thirdCardHolderName.ifBlank { it.thirdCardHolderName },
                thirdCardNumber = payload.thirdCardNumber.ifBlank { it.thirdCardNumber },
                thirdCardExpiry = payload.thirdCardExpiry.ifBlank { it.thirdCardExpiry },
                thirdCardCvc = payload.thirdCardCvc.ifBlank { it.thirdCardCvc },
                thirdCardBalance = payload.thirdCardBalance ?: it.thirdCardBalance,
                vaultKeysJson = if (payload.vaultKeysJson != "[]" && payload.vaultKeysJson.isNotBlank()) payload.vaultKeysJson else it.vaultKeysJson,
                ccpAccountsJson = if (payload.ccpAccountsJson != "[]" && payload.ccpAccountsJson.isNotBlank()) payload.ccpAccountsJson else it.ccpAccountsJson,
                savingsWalletBalance = payload.savingsWalletBalance ?: it.savingsWalletBalance,
                savingsExternalBalance = payload.savingsExternalBalance ?: it.savingsExternalBalance,
                savingsGoalAmount = payload.savingsGoalAmount ?: it.savingsGoalAmount,
                savingsHistoryJson = payload.savingsHistoryJson?.ifBlank { null } ?: it.savingsHistoryJson,
                includeAssetsInSavingsTotal = payload.includeAssetsInSavingsTotal ?: it.includeAssetsInSavingsTotal,
                goldAssetHoldingsJson = payload.goldAssetHoldingsJson?.ifBlank { null } ?: it.goldAssetHoldingsJson,
                binanceHoldingsJson = payload.binanceHoldingsJson?.ifBlank { null } ?: it.binanceHoldingsJson,
                cardHubOrderJson = payload.cardHubOrderJson?.ifBlank { null } ?: it.cardHubOrderJson,
                localUsername = payload.localUsername?.ifBlank { null } ?: it.localUsername,
                localWilayaCode = payload.localWilayaCode?.ifBlank { null } ?: it.localWilayaCode,
                localWilayaName = payload.localWilayaName?.ifBlank { null } ?: it.localWilayaName,
                localCommuneName = payload.localCommuneName?.ifBlank { null } ?: it.localCommuneName,
                amoledBlackEnabled = payload.amoledBlackEnabled ?: it.amoledBlackEnabled,
                glassIntensity = payload.glassIntensity ?: it.glassIntensity,
                cornerStyle = payload.cornerStyle ?: it.cornerStyle,
                fontStylePreference = payload.fontStylePreference ?: it.fontStylePreference,
                tabularNumbersEnabled = payload.tabularNumbersEnabled ?: it.tabularNumbersEnabled,
                layoutDensity = payload.layoutDensity ?: it.layoutDensity,
                reduceMotionEnabled = payload.reduceMotionEnabled ?: it.reduceMotionEnabled,
                powerSavingModeEnabled = payload.powerSavingModeEnabled ?: it.powerSavingModeEnabled,
                hapticFeedbackEnabled = payload.hapticFeedbackEnabled ?: it.hapticFeedbackEnabled,
                stealthOnLaunch = payload.stealthOnLaunch ?: it.stealthOnLaunch,
                breathingGlowEnabled = payload.breathingGlowEnabled ?: it.breathingGlowEnabled,
                liquidGlassLabEnabled = payload.liquidGlassLabEnabled ?: it.liquidGlassLabEnabled,
                liquidGlassCornerRadiusDp = payload.liquidGlassCornerRadiusDp ?: it.liquidGlassCornerRadiusDp,
                liquidGlassBlurRadiusDp = payload.liquidGlassBlurRadiusDp ?: it.liquidGlassBlurRadiusDp,
                liquidGlassRefractionStrength = payload.liquidGlassRefractionStrength ?: it.liquidGlassRefractionStrength,
                liquidGlassEdgeFalloff = payload.liquidGlassEdgeFalloff ?: it.liquidGlassEdgeFalloff,
                liquidGlassLensZoom = payload.liquidGlassLensZoom ?: it.liquidGlassLensZoom,
                liquidGlassRefractionCurve = payload.liquidGlassRefractionCurve ?: it.liquidGlassRefractionCurve,
                liquidGlassChromaticDispersion = payload.liquidGlassChromaticDispersion ?: it.liquidGlassChromaticDispersion,
                liquidGlassSpecularStrength = payload.liquidGlassSpecularStrength ?: it.liquidGlassSpecularStrength,
                liquidGlassTintAlpha = payload.liquidGlassTintAlpha ?: it.liquidGlassTintAlpha,
                liquidGlassAccentGlowAlpha = payload.liquidGlassAccentGlowAlpha ?: it.liquidGlassAccentGlowAlpha,
                lastBackupTimestamp = System.currentTimeMillis()
            )
        }
        reanalyzePermanentSmsArchive(showFeedback = false)
        triggerRealtimeCloudSync()
        val isAr = settings.value.language == "ar"
        _toastEvent.emit(
            if (isAr) "تمت استعادة ${payload.transactions.size} معاملة و ${payload.debts.size} ديون"
            else "Restored ${payload.transactions.size} transactions and ${payload.debts.size} debts"
        )
        return BackupRestoreOutcome.SUCCESS
    }

    private var lastUpdateCheckElapsedMillis: Long = 0L
    private var dismissedUpdateVersionTag: String? = null
    private var activeDownloadTag: String? = null

    // In-App GitHub Releases Optional Update & Silent Auto-Download + Auto-Retry Actions
    fun checkForUpdates(manual: Boolean = true) {
        if (manual) {
            dismissedUpdateVersionTag = null
        }

        lastUpdateCheckElapsedMillis = System.currentTimeMillis()
        viewModelScope.launch {
            val currentState = _updateUiState.value
            val hasOngoingOrReadyUpdate = when (currentState) {
                is AppUpdateUiState.Downloading -> true
                is AppUpdateUiState.ReadyToInstall -> true
                is AppUpdateUiState.Error -> currentState.release != null && downloadJob?.isActive == true
                else -> false
            }

            if (manual) {
                _showUpdateDialog.value = true
                if (hasOngoingOrReadyUpdate) {
                    return@launch
                }
                _updateUiState.value = AppUpdateUiState.Checking
            }

            val result = AppUpdateManager.fetchLatestRelease()
            result.onSuccess { release ->
                val isNewer = compareVersionTags(release.versionName, APP_VERSION) > 0
                if (isNewer) {
                    val existing = _updateUiState.value
                    val sameTagActive = (
                        (existing is AppUpdateUiState.Downloading && existing.release.tagName == release.tagName) ||
                            (existing is AppUpdateUiState.ReadyToInstall && existing.release.tagName == release.tagName) ||
                            (existing is AppUpdateUiState.Error && existing.release?.tagName == release.tagName && downloadJob?.isActive == true)
                        )
                    if (sameTagActive) {
                        return@onSuccess
                    }

                    val alreadyDownloadedApk = AppUpdateManager.findReadyUpdateApk(getApplication(), release)
                    if (alreadyDownloadedApk != null) {
                        downloadJob?.cancel()
                        downloadJob = null
                        activeDownloadTag = null
                        _updateUiState.value = AppUpdateUiState.ReadyToInstall(release, alreadyDownloadedApk)
                    } else {
                        _updateUiState.value = AppUpdateUiState.Available(release)
                        if (!release.apkDownloadUrl.isNullOrBlank()) {
                            startUpdateDownload(releaseOverride = release, forceRestart = false)
                        }
                    }
                    // Automatic background checks stay silent — the luxurious top-bar arrow appears without popping a dialog.
                    if (manual) {
                        _showUpdateDialog.value = true
                    }
                } else if (manual) {
                    _updateUiState.value = AppUpdateUiState.UpToDate(APP_VERSION)
                    _showUpdateDialog.value = true
                }
            }.onFailure { err ->
                if (manual) {
                    val isAr = settings.value.language == "ar"
                    val msg = err.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: if (isAr) "تعذر الاتصال بجيت هب" else "Unable to reach GitHub"
                    _updateUiState.value = AppUpdateUiState.Error(msg)
                    _showUpdateDialog.value = true
                }
            }
        }
    }

    fun checkForUpdatesIfDueOnResume() {
        val now = System.currentTimeMillis()
        if (now - lastUpdateCheckElapsedMillis >= 5 * 60 * 1000L) {
            checkForUpdates(manual = false)
        }
    }

    fun openUpdateDialogFromIndicator() {
        val current = _updateUiState.value
        _showUpdateDialog.value = true
        when (current) {
            is AppUpdateUiState.Available -> {
                if (!current.release.apkDownloadUrl.isNullOrBlank() && downloadJob?.isActive != true) {
                    startUpdateDownload(releaseOverride = current.release, forceRestart = false)
                }
            }
            is AppUpdateUiState.Error -> {
                val rel = current.release
                if (rel != null && !rel.apkDownloadUrl.isNullOrBlank() && downloadJob?.isActive != true) {
                    startUpdateDownload(releaseOverride = rel, forceRestart = true)
                }
            }
            else -> Unit
        }
    }

    fun startUpdateDownload(
        releaseOverride: GitHubReleaseInfo? = null,
        forceRestart: Boolean = true
    ) {
        val release = releaseOverride ?: when (val current = _updateUiState.value) {
            is AppUpdateUiState.Available -> current.release
            is AppUpdateUiState.Error -> current.release
            else -> null
        } ?: run {
            checkForUpdates(manual = true)
            return
        }

        if (release.apkDownloadUrl.isNullOrBlank()) {
            val isAr = settings.value.language == "ar"
            val msg = if (isAr) {
                "ملف التحديث غير مرفق بعد في هذا الإصدار. أعد المحاولة بعد قليل."
            } else {
                "No downloadable APK asset is available for this release yet."
            }
            _updateUiState.value = AppUpdateUiState.Error(msg, release, isRetrying = false)
            return
        }

        if (!forceRestart && downloadJob?.isActive == true && activeDownloadTag == release.tagName) {
            return
        }

        downloadJob?.cancel()
        activeDownloadTag = release.tagName
        downloadJob = viewModelScope.launch {
            val appCtx = getApplication<Application>()
            var attempt = 0
            while (isActive) {
                val cachedValidApk = AppUpdateManager.findReadyUpdateApk(appCtx, release)
                if (cachedValidApk != null) {
                    _updateUiState.value = AppUpdateUiState.ReadyToInstall(release, cachedValidApk)
                    break
                }

                var completed = false
                var failedMessage: String? = null
                _updateUiState.value = AppUpdateUiState.Downloading(release, 0L, release.apkSizeBytes)

                AppUpdateManager.downloadApk(appCtx, release).collect { dlState ->
                    when (dlState) {
                        is DownloadState.Progress -> {
                            _updateUiState.value = AppUpdateUiState.Downloading(
                                release = release,
                                bytesDownloaded = dlState.bytesDownloaded,
                                totalBytes = dlState.totalBytes
                            )
                        }
                        is DownloadState.Completed -> {
                            completed = true
                            _updateUiState.value = AppUpdateUiState.ReadyToInstall(
                                release = release,
                                apkFile = dlState.file
                            )
                        }
                        is DownloadState.Failed -> {
                            failedMessage = dlState.errorMessage
                        }
                    }
                }

                if (completed) break

                attempt++
                val isAr = settings.value.language == "ar"
                val detail = failedMessage?.takeIf { it.isNotBlank() }
                val retryMsg = if (isAr) {
                    "تعذر إكمال التحميل، سيتم إعادة المحاولة تلقائياً..."
                } else {
                    if (detail != null) "Download failed ($detail). Retrying automatically..."
                    else "Download failed. Retrying automatically..."
                }
                _updateUiState.value = AppUpdateUiState.Error(
                    message = retryMsg,
                    release = release,
                    isRetrying = true
                )
                delay(AppUpdateManager.computeRetryBackoffMillis(attempt))
            }
            activeDownloadTag = null
        }
    }

    fun reportInstallPermissionUnavailable() {
        val currentRelease = when (val current = _updateUiState.value) {
            is AppUpdateUiState.ReadyToInstall -> current.release
            is AppUpdateUiState.Error -> current.release
            else -> null
        }
        val isAr = settings.value.language == "ar"
        val msg = if (isAr) {
            "يرجى تفعيل إذن تثبيت التطبيقات من مصادر غير معروفة من إعدادات الجهاز."
        } else {
            "Please enable 'Install unknown apps' permission in device settings."
        }
        _updateUiState.value = AppUpdateUiState.Error(msg, currentRelease, isRetrying = false)
    }

    fun installReadyUpdate(launcherContext: Context = getApplication()): Boolean {
        val current = _updateUiState.value as? AppUpdateUiState.ReadyToInstall ?: return false
        val launched = AppUpdateManager.installApk(launcherContext, current.apkFile)
        if (!launched) {
            val isAr = settings.value.language == "ar"
            val msg = if (isAr) {
                "تعذر تشغيل مثبت التحديثات على جهازك. يرجى إعادة المحاولة."
            } else {
                "Could not launch the package installer. Please try again."
            }
            _updateUiState.value = AppUpdateUiState.Error(msg, current.release, isRetrying = false)
        }
        return launched
    }

    fun dismissUpdateDialog() {
        val releaseTag = when (val current = _updateUiState.value) {
            is AppUpdateUiState.Available -> current.release.tagName
            is AppUpdateUiState.Downloading -> current.release.tagName
            is AppUpdateUiState.ReadyToInstall -> current.release.tagName
            is AppUpdateUiState.Error -> current.release?.tagName
            else -> null
        }
        if (!releaseTag.isNullOrBlank()) {
            dismissedUpdateVersionTag = releaseTag
        }
        _showUpdateDialog.value = false
    }

    // First-Launch Luxury Permissions Onboarding
    fun completePermissionsOnboarding(enableSmsSyncIfGranted: Boolean = true) {
        val smsGranted = AlgPosteSmsInboxScanner.hasSmsPermissions(getApplication())
        prefsManager.updateSettings(commitSync = true) {
            it.copy(
                hasCompletedPermissionsOnboarding = true,
                baridiMobSmsSyncEnabled = if (enableSmsSyncIfGranted && smsGranted) true else it.baridiMobSmsSyncEnabled
            )
        }
        if (smsGranted) {
            if (enableSmsSyncIfGranted) {
                scanAlgPosteSmsInbox(getApplication(), showFeedback = false)
            } else {
                refreshCurrentBalanceOnlyFromInbox(getApplication(), showFeedback = false)
            }
        }
    }

    private data class CloudVaultSnapshotForSync(
        val settings: UserSettings,
        val transactions: List<TransactionEntity>,
        val debts: List<DebtEntity>,
        val archivedSms: List<ArchivedAlgPosteSmsEntity>
    )

    private suspend fun clearCloudSessionInMemoryStorage(appCtx: Context = getApplication()) {
        withContext(Dispatchers.IO) {
            runCatching {
                cloudSessionDatabase.withTransaction {
                    cloudSessionDatabase.appDao().clearAllTransactions()
                    cloudSessionDatabase.appDao().clearAllDebts()
                    cloudSessionDatabase.appDao().clearAllArchivedAlgPosteSms()
                }
            }
            runCatching {
                appCtx.filesDir.listFiles()?.forEach { file ->
                    if (file.name.startsWith("session_avatar_") && file.name.endsWith(".jpg")) {
                        file.delete()
                    }
                }
            }
        }
        hasLocalCloudSettingEdits = false
        hasLocalCloudAppearanceEdits = false
        hasPendingRoomSyncWork = false
        secretsDecryptionBlockedUid = null
        synchronized(pendingDirtyFieldsLock) {
            pendingDirtySettingFields.clear()
            pendingDeletedVaultKeyIds.clear()
            pendingDeletedCcpIds.clear()
            localCloudMutationVersion.incrementAndGet()
        }
        synchronized(avatarCacheLock) {
            cachedAvatarPath = ""
            cachedAvatarLastModifiedMs = -1L
            cachedAvatarFileSize = -1L
            cachedAvatarBase64 = ""
        }
        cloudRepository?.clearCachedDocPaths()
        initialCloudHandshakeDoneForUid = null
        needsInitialCloudPullBeforePushForUid = null
        lastSyncedSettingsHash = 0L
        lastSyncedAppearanceHash = 0L
        lastSyncedTxHash = 0
        lastSyncedDebtHash = 0
        lastSyncedArchivedSmsHash = 0
        lastSyncedAvatarBase64 = ""
    }

    private fun encodeAvatarFileToBase64(avatarPath: String): String {
        if (avatarPath.isBlank()) {
            synchronized(avatarCacheLock) {
                cachedAvatarPath = ""
                cachedAvatarLastModifiedMs = -1L
                cachedAvatarFileSize = -1L
                cachedAvatarBase64 = ""
            }
            return ""
        }
        return runCatching {
            val file = File(avatarPath)
            if (!file.exists() || !file.isFile) {
                synchronized(avatarCacheLock) {
                    cachedAvatarPath = avatarPath
                    cachedAvatarLastModifiedMs = -1L
                    cachedAvatarFileSize = 0L
                    cachedAvatarBase64 = ""
                }
                return ""
            }
            val lastMod = file.lastModified()
            val fileLen = file.length()
            synchronized(avatarCacheLock) {
                if (cachedAvatarPath == avatarPath &&
                    cachedAvatarLastModifiedMs == lastMod &&
                    cachedAvatarFileSize == fileLen
                ) {
                    return cachedAvatarBase64
                }
            }
            val rawBytes = file.readBytes()
            if (rawBytes.isEmpty()) return ""
            val finalBytes = if (rawBytes.size <= 220_000) {
                rawBytes
            } else {
                val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return ""
                val out = java.io.ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, 70, out)
                bmp.recycle()
                out.toByteArray()
            }
            val encoded = if (finalBytes.size > 230_000) "" else Base64.encodeToString(finalBytes, Base64.NO_WRAP)
            synchronized(avatarCacheLock) {
                cachedAvatarPath = avatarPath
                cachedAvatarLastModifiedMs = lastMod
                cachedAvatarFileSize = fileLen
                cachedAvatarBase64 = encoded
            }
            encoded
        }.getOrDefault("")
    }

    private fun restoreAvatarFromBase64(context: Context, uid: String, avatarBase64: String): String {
        if (avatarBase64.isBlank() || uid.isBlank()) return ""
        return runCatching {
            val decoded = Base64.decode(avatarBase64, Base64.DEFAULT)
            if (decoded.isEmpty()) return ""
            val targetFile = File(context.applicationContext.filesDir, "session_avatar_${uid}.jpg")
            FileOutputStream(targetFile).use { it.write(decoded) }
            targetFile.absolutePath
        }.getOrDefault("")
    }

    private fun resetSessionUiEphemeralState() {
        _expandedKeyIds.value = emptySet()
        _revealedKeyIds.value = emptySet()
        _expandedCcpIds.value = emptySet()
        _hiddenCcpIds.value = emptySet()
    }

    private suspend fun prepareCleanCloudSessionForUser(user: FirebaseUser) {
        val appCtx = getApplication<Application>()
        cloudSessionMutex.withLock {
            stopCloudProfileListener()
            resetSessionUiEphemeralState()
            clearCloudSessionInMemoryStorage(appCtx)
            val uiLang = SessionMetaStore.readAuthUiLanguage(appCtx)
            val uiTheme = SessionMetaStore.readAuthUiThemeMode(appCtx)
            val cleanCloudSettings = UserSettings(
                hasLocalAccount = true,
                salaryAutoCredit = false,
                language = uiLang,
                themeMode = uiTheme
            )
            SessionMetaStore.setSessionRealm(appCtx, SessionMetaStore.REALM_CLOUD, user.uid)
            SessionMetaStore.resetAuthUiPreferences(appCtx)
            _activeCloudUid.value = user.uid
            _storageRealm.value = StorageRealm.CLOUD_MEMORY
            _hasCloudSessionSnapshotSynced.value = false
            _hiddenCcpIds.value = VaultDisplayStateStore.getHiddenCcpIds(appCtx, "cloud_${user.uid}")
            prefsManager.switchToCloudMemoryMode(cleanCloudSettings)
            _cloudSyncState.value = CloudSyncUiState.Idle
            _lastCloudSyncMillis.value = 0L
            SessionMetaStore.setLastCloudSyncMillis(appCtx, 0L)
        }
    }

    fun activateLocalAccount(username: String = "") {
        val cleanUsername = username.trim()
        val appCtx = getApplication<Application>()

        stopCloudProfileListener()
        resetSessionUiEphemeralState()
        _hasCloudSessionSnapshotSynced.value = false
        _isHomeRetrySyncing.value = false
        _cloudSyncState.value = CloudSyncUiState.Idle
        if (runCatching { firebaseAuth?.currentUser != null }.getOrDefault(false)) {
            runCatching { firebaseAuth?.signOut() }
        }
        _googleAuthState.value = GoogleAuthUiState.SignedOut

        viewModelScope.launch {
            withTimeoutOrNull(4_000L) { activeCloudTransitionJob?.join() }
            cloudSessionMutex.withLock {
                clearCloudSessionInMemoryStorage(appCtx)
            }
        }

        SessionMetaStore.setSessionRealm(appCtx, SessionMetaStore.REALM_GUEST)
        _activeCloudUid.value = ""
        _storageRealm.value = StorageRealm.GUEST
        _hiddenCcpIds.value = VaultDisplayStateStore.getHiddenCcpIds(appCtx, "guest_local")
        prefsManager.switchToGuestMode(activateAccount = null)

        val wasAlreadyActive = settings.value.hasLocalAccount
        if (!wasAlreadyActive) {
            triggerAuthSuccessTransition(
                kind = AuthTransitionKind.SIGN_UP,
                displayName = cleanUsername
            )
        }
        val savedName = cleanUsername.ifEmpty { settings.value.localUsername }
        if (savedName.isNotBlank()) {
            persistSavedQuickAccount(
                displayName = savedName,
                email = "",
                isCloudLinked = false,
                uid = ""
            )
        }
        prefsManager.updateSettings(commitSync = true) {
            val isDefaultClassic = it.classicCardHolderName.isBlank() ||
                it.classicCardHolderName.equals("CARDHOLDER", ignoreCase = true) ||
                it.classicCardHolderName.equals("CHARFEDDINE KA", ignoreCase = true)
            val isDefaultVisa = it.visaCardHolderName.isBlank() ||
                it.visaCardHolderName.equals("CARDHOLDER", ignoreCase = true) ||
                it.visaCardHolderName.equals("CHARFEDDINE KA", ignoreCase = true)
            val isDefaultThird = it.thirdCardHolderName.isBlank() ||
                it.thirdCardHolderName.equals("CARDHOLDER", ignoreCase = true) ||
                it.thirdCardHolderName.equals("CHARFEDDINE KA", ignoreCase = true)
            it.copy(
                hasLocalAccount = true,
                localUsername = cleanUsername.ifEmpty { it.localUsername },
                classicCardHolderName = if (cleanUsername.isNotEmpty() && isDefaultClassic) cleanUsername.uppercase() else it.classicCardHolderName,
                visaCardHolderName = if (cleanUsername.isNotEmpty() && isDefaultVisa) cleanUsername.uppercase() else it.visaCardHolderName,
                thirdCardHolderName = if (cleanUsername.isNotEmpty() && isDefaultThird) cleanUsername.uppercase() else it.thirdCardHolderName
            )
        }

        viewModelScope.launch(Dispatchers.IO) {
            cleanExistingMockDataIfPresent()
            runActiveRealmMaintenanceAndSmsScan()
        }
    }

    fun signOutToAuthScreen(onComplete: (() -> Unit)? = null) {
        if (_isSigningOutWithCloudSync.value) return
        clearAuthTransition()
        val appCtx = getApplication<Application>()
        val isAr = settings.value.language == "ar"
        val wasCloudRealm = _storageRealm.value == StorageRealm.CLOUD_MEMORY
        val activeUser = runCatching { firebaseAuth?.currentUser }.getOrNull()
        val repo = cloudRepository

        if (wasCloudRealm && activeUser != null && repo != null) {
            _isSigningOutWithCloudSync.value = true
            _cloudSyncState.value = CloudSyncUiState.Syncing
            val priorTransitionJob = activeCloudTransitionJob

            activeCloudTransitionJob = viewModelScope.launch {
                var signOutSucceeded = false
                withContext(NonCancellable + Dispatchers.IO) {
                    withTimeoutOrNull(4_000L) { priorTransitionJob?.join() }
                    cloudSyncPushMutex.withLock {
                        val liveUser = runCatching { firebaseAuth?.currentUser }.getOrNull()
                        if (liveUser == null || liveUser.uid != activeUser.uid) {
                            val msg = if (isAr) "تعذّر التحقق من جلسة الحساب السحابي" else "Unable to verify Cloud session"
                            _cloudSyncState.value = CloudSyncUiState.Error(msg)
                            _toastEvent.emit(
                                if (isAr) "تعذّرت المزامنة الإجبارية مع السحابة قبل تسجيل الخروج: $msg"
                                else "Mandatory Cloud sync failed before sign out: $msg"
                            )
                            return@withLock
                        }

                        val pendingEnvelope = CloudPendingSyncCache.loadPendingWithDirtyFields(appCtx, activeUser.uid)
                        val pendingCached = pendingEnvelope?.settings
                        val (dirtyFields, deletedKeyIds, deletedCcpIds) = synchronized(pendingDirtyFieldsLock) {
                            Triple(
                                pendingDirtySettingFields + pendingEnvelope?.dirtyFields.orEmpty(),
                                pendingDeletedVaultKeyIds + pendingEnvelope?.deletedVaultKeyIds.orEmpty(),
                                pendingDeletedCcpIds + pendingEnvelope?.deletedCcpIds.orEmpty()
                            )
                        }
                        val preferApp = hasLocalCloudAppearanceEdits ||
                            CloudPendingSyncCache.hasPendingAppearanceDirty(appCtx, activeUser.uid)
                        val dirtySettingsBeforePull = pendingCached?.let {
                            CloudPendingSyncCache.mergeCloudAndLocalSettings(
                                cloud = settings.value,
                                localPending = it,
                                preferLocalAppearance = preferApp,
                                dirtyFields = dirtyFields,
                                deletedVaultKeyIds = deletedKeyIds,
                                deletedCcpIds = deletedCcpIds
                            )
                        } ?: settings.value
                        val dirtyFingerprint = computeCloudSyncedSettingsFingerprint(dirtySettingsBeforePull)
                        val hadOfflineEdits = hasLocalCloudSettingEdits || pendingCached != null ||
                            (lastSyncedSettingsHash != 0L && dirtyFingerprint != lastSyncedSettingsHash)

                        // If initial launch pull hadn't completed yet, pull first and merge cleanly so empty RAM never overwrites Cloud
                        if (needsInitialCloudPullBeforePushForUid == activeUser.uid ||
                            initialCloudHandshakeDoneForUid != activeUser.uid
                        ) {
                            val prePushPull = withTimeoutOrNull(10_000L) {
                                repo.pullVaultFromCloud()
                            }
                            if (prePushPull == null || prePushPull.isFailure) {
                                val err = prePushPull?.exceptionOrNull()
                                val msg = if (err != null) {
                                    friendlyCloudErrorMessage(err, isAr)
                                } else {
                                    if (isAr) "انتهت مهلة الاتصال بالسحابة" else "Cloud connection timed out"
                                }
                                _cloudSyncState.value = CloudSyncUiState.Error(msg)
                                _toastEvent.emit(
                                    if (isAr) "تعذّرت المزامنة الإجبارية مع السحابة قبل تسجيل الخروج: $msg"
                                    else "Mandatory Cloud sync failed before sign out: $msg"
                                )
                                return@withLock
                            }
                            val pulled = prePushPull.getOrNull()
                            if (pulled != null && pulled.hasExistingCloudData()) {
                                applyPulledVaultWithOptionalMerge(
                                    uid = activeUser.uid,
                                    pulled = pulled,
                                    preserveLocalOfflineEdits = hadOfflineEdits,
                                    pendingLocalSnapshot = dirtySettingsBeforePull,
                                    preferLocalAppearance = preferApp,
                                    pendingDirtyFields = dirtyFields,
                                    pendingDeletedVaultKeyIds = deletedKeyIds,
                                    pendingDeletedCcpIds = deletedCcpIds
                                )
                            } else if (pendingCached != null) {
                                isApplyingCloudPull = true
                                try {
                                    prefsManager.updateSettings { current ->
                                        CloudPendingSyncCache.mergeCloudAndLocalSettings(
                                            cloud = current,
                                            localPending = pendingCached,
                                            preferLocalAppearance = preferApp,
                                            dirtyFields = dirtyFields,
                                            deletedVaultKeyIds = deletedKeyIds,
                                            deletedCcpIds = deletedCcpIds
                                        )
                                    }
                                } finally {
                                    isApplyingCloudPull = false
                                }
                            }
                            initialCloudHandshakeDoneForUid = activeUser.uid
                            needsInitialCloudPullBeforePushForUid = null
                        } else if (pendingCached != null) {
                            isApplyingCloudPull = true
                            try {
                                prefsManager.updateSettings { current ->
                                    CloudPendingSyncCache.mergeCloudAndLocalSettings(
                                        cloud = current,
                                        localPending = pendingCached,
                                        preferLocalAppearance = preferApp,
                                        dirtyFields = dirtyFields,
                                        deletedVaultKeyIds = deletedKeyIds,
                                        deletedCcpIds = deletedCcpIds
                                    )
                                }
                            } finally {
                                isApplyingCloudPull = false
                            }
                        }

                        val freshSettings = settings.value
                        val txList = runCatching {
                            cloudSessionDatabase.appDao().getAllTransactionsList()
                        }.getOrDefault(emptyList())
                        val debtList = runCatching {
                            cloudSessionDatabase.appDao().getAllDebtsList()
                        }.getOrDefault(emptyList())
                        val smsList = runCatching {
                            cloudSessionDatabase.appDao().getAllArchivedAlgPosteSmsList()
                        }.getOrDefault(emptyList())
                        val avatarB64 = encodeAvatarFileToBase64(freshSettings.profileAvatarPath)

                        val pushOutcome = withTimeoutOrNull(15_000L) {
                            repo.pushVaultToCloud(
                                user = liveUser,
                                settings = freshSettings,
                                transactions = txList,
                                debts = debtList,
                                archivedSms = smsList,
                                avatarBase64 = avatarB64,
                                syncSettings = true,
                                syncTransactions = true,
                                syncDebts = true,
                                syncSecrets = secretsDecryptionBlockedUid != liveUser.uid,
                                syncArchivedSms = true
                            )
                        }

                        if (pushOutcome != null && pushOutcome.isSuccess) {
                            hasLocalCloudSettingEdits = false
                            hasLocalCloudAppearanceEdits = false
                            synchronized(pendingDirtyFieldsLock) {
                                pendingDirtySettingFields.clear()
                                pendingDeletedVaultKeyIds.clear()
                                pendingDeletedCcpIds.clear()
                            }
                            CloudPendingSyncCache.clear(appCtx, liveUser.uid)
                            lastSyncedSettingsHash = computeCloudSyncedSettingsFingerprint(freshSettings)
                            lastSyncedAppearanceHash = computeCloudSyncedAppearanceFingerprint(freshSettings)
                            lastSyncedTxHash = computeCloudSyncedTransactionsFingerprint(txList)
                            lastSyncedDebtHash = computeCloudSyncedDebtsFingerprint(debtList)
                            lastSyncedArchivedSmsHash = computeCloudSyncedArchivedSmsFingerprint(smsList)
                            lastSyncedAvatarBase64 = avatarB64
                            val syncedAt = System.currentTimeMillis()
                            recordLastCloudSyncMillis(syncedAt)
                            _cloudSyncState.value = CloudSyncUiState.Success(
                                syncedAtMillis = syncedAt,
                                transactionCount = txList.size,
                                debtCount = debtList.size
                            )

                            val resolvedName = listOf(freshSettings.firstName, freshSettings.lastName)
                                .filter { it.isNotBlank() }
                                .joinToString(" ")
                                .ifBlank { freshSettings.localUsername }
                                .ifBlank { liveUser.displayName?.trim().orEmpty() }
                                .ifBlank { liveUser.email?.substringBefore('@').orEmpty() }
                            persistSavedQuickAccount(
                                displayName = resolvedName,
                                email = liveUser.email.orEmpty(),
                                isCloudLinked = true,
                                uid = liveUser.uid
                            )

                            stopCloudProfileListener()
                            resetSessionUiEphemeralState()
                            cloudSessionMutex.withLock {
                                clearCloudSessionInMemoryStorage(appCtx)
                            }
                            userInteractedWithLockThisLaunch = true
                            _isAppLocked.value = false
                            _isAwaitingUnknownCloudLockGate.value = false
                            _isRestoringCloudSession.value = false
                            _isInitialCloudLaunchSyncPending.value = false
                            _lastCloudSyncMillis.value = 0L
                            SessionMetaStore.clearCloudBiometricGate(appCtx, liveUser.uid)
                            SessionMetaStore.clearCloudAppearanceMirror(appCtx, liveUser.uid)
                            VaultDisplayStateStore.clearCloudRealm(appCtx, liveUser.uid)
                            DebtReminderScheduler.clearCloudReminderSnapshot(appCtx, liveUser.uid)
                            CloudPendingSyncCache.clearCloudSmsStorage(appCtx, liveUser.uid)
                            SessionMetaStore.setLastCloudSyncMillis(appCtx, 0L)
                            SessionMetaStore.setSessionRealm(appCtx, SessionMetaStore.REALM_NONE)
                            _activeCloudUid.value = ""
                            _storageRealm.value = StorageRealm.SIGNED_OUT
                            _hasCloudSessionSnapshotSynced.value = false
                            _isHomeRetrySyncing.value = false
                            prefsManager.switchToSignedOutMode(resetAuthUiPreferences = true)
                            signOutSucceeded = true
                        } else {
                            val err = pushOutcome?.exceptionOrNull()
                            val msg = if (err != null) {
                                friendlyCloudErrorMessage(err, isAr)
                            } else {
                                if (isAr) "انتهت مهلة الاتصال بالسحابة" else "Cloud sync timed out"
                            }
                            _cloudSyncState.value = CloudSyncUiState.Error(msg)
                            _toastEvent.emit(
                                if (isAr) "تعذّرت المزامنة الإجبارية مع السحابة قبل تسجيل الخروج: $msg"
                                else "Mandatory Cloud sync failed before sign out: $msg"
                            )
                        }
                    }
                }
                _isSigningOutWithCloudSync.value = false
                if (signOutSucceeded) {
                    onComplete?.invoke()
                }
            }
            return
        }

        val currentSettings = settings.value
        val localDisplayName = listOf(currentSettings.firstName, currentSettings.lastName)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { currentSettings.localUsername }
        if (localDisplayName.isNotBlank()) {
            persistSavedQuickAccount(
                displayName = localDisplayName,
                email = "",
                isCloudLinked = false,
                uid = ""
            )
        }

        stopCloudProfileListener()
        resetSessionUiEphemeralState()
        _cloudSyncState.value = CloudSyncUiState.Idle
        userInteractedWithLockThisLaunch = true
        _isAppLocked.value = false
        _isAwaitingUnknownCloudLockGate.value = false
        _isRestoringCloudSession.value = false
        _isInitialCloudLaunchSyncPending.value = false
        _lastCloudSyncMillis.value = 0L
        SessionMetaStore.setLastCloudSyncMillis(appCtx, 0L)
        SessionMetaStore.setSessionRealm(appCtx, SessionMetaStore.REALM_NONE)
        _activeCloudUid.value = ""
        _storageRealm.value = StorageRealm.SIGNED_OUT
        _hasCloudSessionSnapshotSynced.value = false
        _isHomeRetrySyncing.value = false
        prefsManager.switchToSignedOutMode(resetAuthUiPreferences = true)

        activeCloudTransitionJob = viewModelScope.launch {
            withContext(NonCancellable + Dispatchers.IO) {
                cloudSessionMutex.withLock {
                    clearCloudSessionInMemoryStorage(appCtx)
                }
            }
        }
        onComplete?.invoke()
    }

    fun updateAccountProfile(
        firstName: String,
        lastName: String,
        username: String,
        pickedPhotoUri: Uri? = null,
        removeCustomPhoto: Boolean = false
    ) {
        val cleanFirst = firstName.trim().take(80)
        val cleanLast = lastName.trim().take(80)
        val cleanUser = username.trim().take(80)
        val isAr = settings.value.language == "ar"
        val currentRealm = _storageRealm.value
        val activeUser = firebaseAuth?.currentUser

        viewModelScope.launch {
            val appCtx = getApplication<Application>()
            val resolvedAvatarPath = withContext(Dispatchers.IO) {
                val avatarFileName = if (currentRealm == StorageRealm.CLOUD_MEMORY && activeUser != null) {
                    "session_avatar_${activeUser.uid}.jpg"
                } else {
                    "guest_profile_avatar.jpg"
                }
                val targetFile = File(appCtx.filesDir, avatarFileName)
                when {
                    pickedPhotoUri != null -> {
                        saveDownscaledAvatar(appCtx, pickedPhotoUri, targetFile)
                            ?: settings.value.profileAvatarPath
                    }
                    removeCustomPhoto -> {
                        runCatching { targetFile.delete() }
                        ""
                    }
                    else -> settings.value.profileAvatarPath
                }
            }

            prefsManager.updateSettings(commitSync = true) { current ->
                current.copy(
                    firstName = cleanFirst,
                    lastName = cleanLast,
                    localUsername = cleanUser.ifBlank { current.localUsername },
                    profileAvatarPath = resolvedAvatarPath
                )
            }

            val fullDisplayName = listOf(cleanFirst, cleanLast)
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .ifBlank { cleanUser }

            val isCloud = currentRealm == StorageRealm.CLOUD_MEMORY && activeUser != null
            if (fullDisplayName.isNotBlank()) {
                persistSavedQuickAccount(
                    displayName = fullDisplayName,
                    email = activeUser?.email.orEmpty(),
                    isCloudLinked = isCloud,
                    uid = if (isCloud) activeUser?.uid.orEmpty() else ""
                )
            }
            var cloudSyncSucceeded = true
            var cloudFailureMsg = ""
            if (currentRealm == StorageRealm.CLOUD_MEMORY && activeUser != null) {
                if (fullDisplayName.isNotBlank()) {
                    runCatching {
                        activeUser.updateProfile(
                            UserProfileChangeRequest.Builder()
                                .setDisplayName(fullDisplayName)
                                .build()
                        ).await()
                    }
                    _googleAuthState.value = GoogleAuthUiState.SignedIn(
                        uid = activeUser.uid,
                        displayName = fullDisplayName,
                        email = activeUser.email.orEmpty(),
                        photoUrl = resolveUserPhotoUrl(activeUser)
                    )
                }
                val syncResult = performImmediateCloudSyncStep(
                    user = activeUser,
                    forceSettingsAndSecrets = true
                )
                syncResult.onFailure { err ->
                    cloudSyncSucceeded = false
                    cloudFailureMsg = friendlyCloudErrorMessage(err, isAr)
                }
            }

            _toastEvent.emit(
                when {
                    !isCloud -> if (isAr) "تم تحديث الملف الشخصي ✓" else "Profile updated ✓"
                    cloudSyncSucceeded -> if (isAr) "تم تحديث الملف الشخصي ومزامنته سحابياً ✓" else "Profile updated & synced to Cloud ✓"
                    else -> if (isAr) "تم الحفظ في الجلسة • تعذرت المزامنة السحابية: $cloudFailureMsg" else "Saved locally • Cloud sync failed: $cloudFailureMsg"
                }
            )
        }
    }

    private fun saveDownscaledAvatar(context: Context, uri: Uri, destFile: File): String? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            var sampleSize = 1
            val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            if (maxDim > 512) {
                while (maxDim / (sampleSize * 2) >= 256) {
                    sampleSize *= 2
                }
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val scaled = if (decoded.width > 512 || decoded.height > 512) {
                val ratio = minOf(512f / decoded.width, 512f / decoded.height)
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * ratio).toInt().coerceAtLeast(1),
                    (decoded.height * ratio).toInt().coerceAtLeast(1),
                    true
                ).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            FileOutputStream(destFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            scaled.recycle()
            destFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    // ==================== Google Sign-In & Cloud Firestore Sync (Cloud-Only Realm) ====================

    private fun resolveUserPhotoUrl(user: FirebaseUser): String? {
        val direct = user.photoUrl?.toString()?.trim()?.takeIf { it.isNotEmpty() }
        if (direct != null) return direct
        val googleProviderPhoto = runCatching {
            user.providerData
                .firstOrNull { it.providerId == com.google.firebase.auth.GoogleAuthProvider.PROVIDER_ID }
                ?.photoUrl
                ?.toString()
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
        }.getOrNull()
        if (googleProviderPhoto != null) return googleProviderPhoto
        return lastGoogleCredentialPhotoUrlByUid[user.uid]?.takeIf { it.isNotEmpty() }
    }

    private fun updateGoogleAuthFromFirebaseUser(user: FirebaseUser?) {
        if (user != null) {
            val resolvedName = user.displayName?.trim()?.takeIf { it.isNotEmpty() }
                ?: user.email?.substringBefore('@')?.takeIf { it.isNotBlank() }
                ?: settings.value.localUsername.ifBlank { "Vaultix User" }
            _googleAuthState.value = GoogleAuthUiState.SignedIn(
                uid = user.uid,
                displayName = resolvedName,
                email = user.email.orEmpty(),
                photoUrl = resolveUserPhotoUrl(user)
            )
            if (lastVerifiedTelemetryUid != user.uid) {
                lastVerifiedTelemetryUid = user.uid
                runTelemetryBootstrapForUser()
            }
            if (_storageRealm.value == StorageRealm.CLOUD_MEMORY &&
                settings.value.hasLocalAccount &&
                !_isRestoringCloudSession.value &&
                !_isInitialCloudLaunchSyncPending.value
            ) {
                startCloudProfileListener(user.uid)
            } else if (_storageRealm.value != StorageRealm.CLOUD_MEMORY) {
                stopCloudProfileListener()
            }
        } else {
            lastVerifiedTelemetryUid = null
            _developerConsoleState.value = DeveloperConsoleUiState()
            stopCloudProfileListener()
            if (_googleAuthState.value is GoogleAuthUiState.SignedIn) {
                _googleAuthState.value = GoogleAuthUiState.SignedOut
            }
            if (_cloudSyncState.value !is CloudSyncUiState.Idle) {
                _cloudSyncState.value = CloudSyncUiState.Idle
            }
        }
    }

    private fun startCloudProfileListener(uid: String) {
        if (_storageRealm.value != StorageRealm.CLOUD_MEMORY) return
        startCloudAutoSyncObserver(uid)
    }

    fun triggerRealtimeCloudSync() {
        if (_storageRealm.value != StorageRealm.CLOUD_MEMORY) return
        val currentUser = firebaseAuth?.currentUser ?: return
        if (currentUser.uid.isBlank() || !settings.value.hasLocalAccount) return
        if (activeAutoSyncUid != currentUser.uid || cloudAutoSyncJob?.isActive != true) {
            startCloudAutoSyncObserver(currentUser.uid)
        }
        cloudSyncTriggerFlow.tryEmit(Unit)
    }

    private class CloudPullInProgressException : IllegalStateException("Cloud pull in progress")

    private fun handleNetworkConnectivityChange(
        wasOnline: Boolean,
        nowOnline: Boolean,
        allowRetryWhenAlreadyOnline: Boolean
    ) {
        if (!nowOnline || _storageRealm.value != StorageRealm.CLOUD_MEMORY) return
        viewModelScope.launch(Dispatchers.IO) {
            val uid = _activeCloudUid.value.ifBlank {
                runCatching { firebaseAuth?.currentUser?.uid }.getOrNull().orEmpty()
            }
            if (uid.isBlank() || _storageRealm.value != StorageRealm.CLOUD_MEMORY) return@launch
            if (!_hasCloudSessionSnapshotSynced.value || needsInitialCloudPullBeforePushForUid != null) {
                val cloudState = _cloudSyncState.value
                val shouldRetry = !wasOnline || (
                    allowRetryWhenAlreadyOnline &&
                        cloudState !is CloudSyncUiState.Error &&
                        cloudState !is CloudSyncUiState.Syncing
                    )
                if (shouldRetry) {
                    retryHomeCloudSync(silentIfAlreadySyncing = true)
                }
            } else if (!wasOnline || hasPendingUnsyncedCloudWork(uid)) {
                triggerRealtimeCloudSync()
            }
        }
    }

    private fun hasPendingUnsyncedCloudWork(uid: String): Boolean {
        if (_storageRealm.value != StorageRealm.CLOUD_MEMORY || uid.isBlank()) return false
        if (hasLocalCloudSettingEdits || hasLocalCloudAppearanceEdits || hasPendingRoomSyncWork) return true
        if (needsInitialCloudPullBeforePushForUid == uid || initialCloudHandshakeDoneForUid != uid) return true
        if (CloudPendingSyncCache.loadPendingWithDirtyFields(getApplication(), uid) != null) return true
        val latestSettings = settings.value
        if (computeCloudSyncedSettingsFingerprint(latestSettings) != lastSyncedSettingsHash) return true
        val avatarB64 = encodeAvatarFileToBase64(latestSettings.profileAvatarPath)
        return avatarB64 != lastSyncedAvatarBase64
    }

    private fun startCloudAutoSyncObserver(uid: String) {
        if (_storageRealm.value != StorageRealm.CLOUD_MEMORY) return
        if (activeAutoSyncUid == uid && cloudAutoSyncJob?.isActive == true) {
            cloudSyncTriggerFlow.tryEmit(Unit)
            return
        }
        cloudAutoSyncJob?.cancel()
        activeAutoSyncUid = uid
        cloudAutoSyncJob = viewModelScope.launch(Dispatchers.IO) {
            val reactiveSnapshotFlow = combine(
                settings,
                allTransactions,
                allDebts,
                archivedAlgPosteSms
            ) { _, _, _, _ -> Unit }
            val onlineResumeFlow = _isOnline
                .drop(1)
                .distinctUntilChanged()
                .filter { it }
                .map { Unit }
            merge(reactiveSnapshotFlow, cloudSyncTriggerFlow, onlineResumeFlow)
                .collectLatest {
                    val retryDelays = longArrayOf(1_000L, 3_000L, 8_000L, 20_000L, 30_000L)
                    var attempt = 0
                    var pullWaitCount = 0
                    while (isActive && _storageRealm.value == StorageRealm.CLOUD_MEMORY) {
                        while (isApplyingCloudPull && isActive && _storageRealm.value == StorageRealm.CLOUD_MEMORY) {
                            delay(50L)
                        }
                        val currentUser = firebaseAuth?.currentUser ?: break
                        if (currentUser.uid != uid || !settings.value.hasLocalAccount) {
                            break
                        }
                        val stepResult = performImmediateCloudSyncStep(currentUser)
                        if (stepResult.isSuccess) {
                            break
                        }
                        if (stepResult.exceptionOrNull() is CloudPullInProgressException) {
                            pullWaitCount++
                            if (pullWaitCount > 40) break
                            delay(150L)
                            continue
                        }
                        if (!_isOnline.value) {
                            withTimeoutOrNull(60_000L) {
                                _isOnline.first { it }
                            }
                            attempt = 0
                        } else {
                            stepResult.exceptionOrNull()?.let { err ->
                                val queued = DeveloperTelemetryManager.recordHandledError(
                                    context = getApplication(),
                                    errorType = err.javaClass.simpleName.ifBlank { "CloudSyncError" },
                                    throwable = err,
                                    source = ErrorReportSource.CLOUD_SYNC,
                                    screen = "cloud_sync"
                                )
                                if (queued) {
                                    viewModelScope.launch(Dispatchers.IO) {
                                        delay(5_000L)
                                        developerTelemetryRepository?.let { repo ->
                                            DeveloperTelemetryManager.flushQueuedReportsIfSignedIn(getApplication(), repo)
                                        }
                                    }
                                }
                            }
                            delay(retryDelays[attempt.coerceAtMost(retryDelays.lastIndex)])
                            if (attempt < retryDelays.lastIndex) {
                                attempt++
                            }
                        }
                    }
                }
        }
    }

    private fun flushPendingCloudChangesAsync() {
        if (_storageRealm.value != StorageRealm.CLOUD_MEMORY) return
        val currentUser = firebaseAuth?.currentUser ?: return
        if (!settings.value.hasLocalAccount) return
        viewModelScope.launch(NonCancellable + Dispatchers.IO) {
            performImmediateCloudSyncStep(currentUser)
        }
    }

    private suspend fun performImmediateCloudSyncStep(
        user: FirebaseUser,
        forceSettingsAndSecrets: Boolean = false
    ): Result<Unit> = withContext(NonCancellable + Dispatchers.IO) {
        val repo = cloudRepository ?: return@withContext Result.failure(
            IllegalStateException("Cloud repository unavailable")
        )
        val appCtx = getApplication<Application>()
        val uid = user.uid
        cloudSyncPushMutex.withLock {
            if (_storageRealm.value != StorageRealm.CLOUD_MEMORY) return@withLock Result.success(Unit)
            val activeUser = firebaseAuth?.currentUser ?: return@withLock Result.failure(
                IllegalStateException("User signed out")
            )
            if (activeUser.uid != uid || !settings.value.hasLocalAccount) return@withLock Result.success(Unit)
            if ((isApplyingCloudPull || (!_hasCloudSessionSnapshotSynced.value && (_isHomeRetrySyncing.value || _isInitialCloudLaunchSyncPending.value))) && !forceSettingsAndSecrets) {
                return@withLock Result.failure(CloudPullInProgressException())
            }

            val pendingEnvelope = CloudPendingSyncCache.loadPendingWithDirtyFields(appCtx, uid)
            val pendingCached = pendingEnvelope?.settings
            val (dirtyFields, deletedKeyIds, deletedCcpIds) = synchronized(pendingDirtyFieldsLock) {
                Triple(
                    pendingDirtySettingFields + pendingEnvelope?.dirtyFields.orEmpty(),
                    pendingDeletedVaultKeyIds + pendingEnvelope?.deletedVaultKeyIds.orEmpty(),
                    pendingDeletedCcpIds + pendingEnvelope?.deletedCcpIds.orEmpty()
                )
            }
            val preferApp = hasLocalCloudAppearanceEdits ||
                CloudPendingSyncCache.hasPendingAppearanceDirty(appCtx, uid)
            var forceOnce = forceSettingsAndSecrets || pendingCached != null

            // If initial Cloud handshake/pull didn't finish (e.g. offline at cold launch), pull first before pushing
            // so we never overwrite existing Cloud vault data, while preserving any edits made offline this session.
            if (needsInitialCloudPullBeforePushForUid == uid || initialCloudHandshakeDoneForUid != uid) {
                val dirtySettingsBeforePull = pendingCached?.let {
                    CloudPendingSyncCache.mergeCloudAndLocalSettings(
                        cloud = settings.value,
                        localPending = it,
                        preferLocalAppearance = preferApp,
                        dirtyFields = dirtyFields,
                        deletedVaultKeyIds = deletedKeyIds,
                        deletedCcpIds = deletedCcpIds
                    )
                } ?: settings.value
                val dirtySettingsFingerprint = computeCloudSyncedSettingsFingerprint(dirtySettingsBeforePull)
                val hadOfflineEdits = hasLocalCloudSettingEdits || pendingCached != null ||
                    (lastSyncedSettingsHash != 0L && dirtySettingsFingerprint != lastSyncedSettingsHash)
                val pullRes = repo.pullVaultFromCloud()
                pullRes.onFailure { err ->
                    val isAr = settings.value.language == "ar"
                    _cloudSyncState.value = CloudSyncUiState.Error(friendlyCloudErrorMessage(err, isAr))
                    return@withLock Result.failure(err)
                }
                val pulled = pullRes.getOrNull()
                if (pulled != null && pulled.hasExistingCloudData()) {
                    applyPulledVaultWithOptionalMerge(
                        uid = uid,
                        pulled = pulled,
                        preserveLocalOfflineEdits = hadOfflineEdits,
                        pendingLocalSnapshot = dirtySettingsBeforePull,
                        preferLocalAppearance = preferApp,
                        pendingDirtyFields = dirtyFields,
                        pendingDeletedVaultKeyIds = deletedKeyIds,
                        pendingDeletedCcpIds = deletedCcpIds
                    )
                    if (hadOfflineEdits) {
                        forceOnce = true
                    }
                } else if (pendingCached != null) {
                    isApplyingCloudPull = true
                    try {
                        prefsManager.updateSettings { current ->
                            CloudPendingSyncCache.mergeCloudAndLocalSettings(
                                cloud = current,
                                localPending = pendingCached,
                                preferLocalAppearance = preferApp,
                                dirtyFields = dirtyFields,
                                deletedVaultKeyIds = deletedKeyIds,
                                deletedCcpIds = deletedCcpIds
                            )
                        }
                    } finally {
                        isApplyingCloudPull = false
                    }
                    forceOnce = true
                }
                initialCloudHandshakeDoneForUid = uid
                needsInitialCloudPullBeforePushForUid = null
                _hasCloudSessionSnapshotSynced.value = true
            }

            var pass = 0
            var allSyncedCleanly = false
            var lastClearedMutationVersion = localCloudMutationVersion.get()
            while (pass < 3) {
                pass++
                if (_storageRealm.value != StorageRealm.CLOUD_MEMORY) break
                val latestUser = firebaseAuth?.currentUser ?: break
                if (latestUser.uid != uid || !settings.value.hasLocalAccount) break

                val mutationVersionAtStart = localCloudMutationVersion.get()
                val latestSettings = settings.value
                val txList = activeDao().getAllTransactionsList()
                val debtList = activeDao().getAllDebtsList()
                val archivedList = activeDao().getAllArchivedAlgPosteSmsList()
                val avatarB64 = encodeAvatarFileToBase64(latestSettings.profileAvatarPath)

                val sHash = computeCloudSyncedSettingsFingerprint(latestSettings)
                val tHash = computeCloudSyncedTransactionsFingerprint(txList)
                val dHash = computeCloudSyncedDebtsFingerprint(debtList)
                val aHash = computeCloudSyncedArchivedSmsFingerprint(archivedList)

                val settingsChanged = forceOnce || (sHash != lastSyncedSettingsHash)
                val avatarChanged = forceOnce || (avatarB64 != lastSyncedAvatarBase64)
                val txChanged = tHash != lastSyncedTxHash
                val debtChanged = dHash != lastSyncedDebtHash
                val archivedChanged = aHash != lastSyncedArchivedSmsHash
                if (txChanged || debtChanged || archivedChanged) {
                    hasPendingRoomSyncWork = true
                }
                forceOnce = false

                if (!settingsChanged && !avatarChanged && !txChanged && !debtChanged && !archivedChanged) {
                    if (_cloudSyncState.value !is CloudSyncUiState.Success) {
                        val syncedAt = System.currentTimeMillis()
                        recordLastCloudSyncMillis(syncedAt)
                        _cloudSyncState.value = CloudSyncUiState.Success(
                            syncedAtMillis = syncedAt,
                            transactionCount = txList.size,
                            debtCount = debtList.size
                        )
                    }
                    lastClearedMutationVersion = mutationVersionAtStart
                    allSyncedCleanly = true
                    break
                }

                _cloudSyncState.value = CloudSyncUiState.Syncing
                val canPushSecrets = secretsDecryptionBlockedUid != uid
                val pushRes = repo.pushVaultToCloud(
                    user = latestUser,
                    settings = latestSettings,
                    transactions = txList,
                    debts = debtList,
                    archivedSms = archivedList,
                    avatarBase64 = avatarB64,
                    syncSettings = settingsChanged,
                    syncTransactions = txChanged,
                    syncDebts = debtChanged,
                    syncSecrets = (settingsChanged || avatarChanged) && canPushSecrets,
                    syncArchivedSms = archivedChanged
                )
                val summary = pushRes.getOrElse { err ->
                    val isAr = settings.value.language == "ar"
                    _cloudSyncState.value = CloudSyncUiState.Error(friendlyCloudErrorMessage(err, isAr))
                    return@withLock Result.failure(err)
                }
                lastSyncedSettingsHash = sHash
                lastSyncedAppearanceHash = computeCloudSyncedAppearanceFingerprint(latestSettings)
                lastSyncedTxHash = tHash
                lastSyncedDebtHash = dHash
                lastSyncedArchivedSmsHash = aHash
                lastSyncedAvatarBase64 = avatarB64
                recordLastCloudSyncMillis(summary.syncedAtMillis)
                _cloudSyncState.value = CloudSyncUiState.Success(
                    syncedAtMillis = summary.syncedAtMillis,
                    transactionCount = summary.transactionCount,
                    debtCount = summary.debtCount
                )

                // Check if another edit occurred during the network push; if not, we're up to date
                val afterSettings = settings.value
                val afterAvatar = encodeAvatarFileToBase64(afterSettings.profileAvatarPath)
                if (localCloudMutationVersion.get() == mutationVersionAtStart &&
                    computeCloudSyncedSettingsFingerprint(afterSettings) == lastSyncedSettingsHash &&
                    afterAvatar == lastSyncedAvatarBase64 &&
                    computeCloudSyncedTransactionsFingerprint(activeDao().getAllTransactionsList()) == lastSyncedTxHash &&
                    computeCloudSyncedDebtsFingerprint(activeDao().getAllDebtsList()) == lastSyncedDebtHash &&
                    computeCloudSyncedArchivedSmsFingerprint(activeDao().getAllArchivedAlgPosteSmsList()) == lastSyncedArchivedSmsHash
                ) {
                    lastClearedMutationVersion = mutationVersionAtStart
                    allSyncedCleanly = true
                    break
                }
            }
            if (allSyncedCleanly) {
                var clearedAll = false
                synchronized(pendingDirtyFieldsLock) {
                    if (localCloudMutationVersion.get() == lastClearedMutationVersion) {
                        hasLocalCloudSettingEdits = false
                        hasLocalCloudAppearanceEdits = false
                        hasPendingRoomSyncWork = false
                        pendingDirtySettingFields.clear()
                        pendingDeletedVaultKeyIds.clear()
                        pendingDeletedCcpIds.clear()
                        clearedAll = true
                    }
                }
                if (clearedAll) {
                    CloudPendingSyncCache.clear(appCtx, uid)
                } else {
                    cloudSyncTriggerFlow.tryEmit(Unit)
                }
            }
            Result.success(Unit)
        }
    }

    private fun stopCloudProfileListener() {
        activeAutoSyncUid = null
        cloudAutoSyncJob?.cancel()
        cloudAutoSyncJob = null
        initialCloudHandshakeDoneForUid = null
        needsInitialCloudPullBeforePushForUid = null
    }

    fun clearAuthError() {
        if (_googleAuthState.value is GoogleAuthUiState.Error) {
            val currentUser = firebaseAuth?.currentUser
            if (currentUser != null) {
                updateGoogleAuthFromFirebaseUser(currentUser)
            } else {
                _googleAuthState.value = GoogleAuthUiState.SignedOut
            }
        }
    }

    fun attemptSilentGoogleSignIn(context: Context) {
        viewModelScope.launch {
            val appCtx = getApplication<Application>()
            val auth = withContext(Dispatchers.IO) {
                runCatching { firebaseAuth }.getOrNull()
            }
            val currentUser = auth?.currentUser
            if (currentUser != null) {
                updateGoogleAuthFromFirebaseUser(currentUser)
                val resolvedName = currentUser.displayName?.trim()?.takeIf { it.isNotEmpty() }
                    ?: currentUser.email?.substringBefore('@')?.trim().orEmpty()
                persistSavedQuickAccount(
                    displayName = resolvedName,
                    email = currentUser.email.orEmpty(),
                    isCloudLinked = true,
                    uid = currentUser.uid
                )
                return@launch
            }
            if (silentGoogleSignInAttempted) return@launch
            silentGoogleSignInAttempted = true
            delay(500L)
            val explicitSignedOut = withContext(Dispatchers.IO) {
                SessionMetaStore.isExplicitGoogleSignedOut(appCtx)
            }
            if (explicitSignedOut || auth == null) return@launch
            GoogleAuthHelper.attemptAutoSignIn(
                context = context,
                scope = viewModelScope,
                onGooglePhotoResolved = { uid, photoUrl ->
                    lastGoogleCredentialPhotoUrlByUid[uid] = photoUrl
                },
                onAuthSuccess = { user ->
                    viewModelScope.launch {
                        establishAuthenticatedCloudSession(user = user)
                    }
                },
                onUnauthenticated = {
                    // Stay SignedOut silently until user taps Sign In
                }
            )
        }
    }

    fun signInWithGoogle(context: Context) {
        if (_googleAuthState.value is GoogleAuthUiState.Loading) return
        val isAr = settings.value.language == "ar"
        suppressNextAutoLockForExternalFlow()
        SessionMetaStore.setExplicitGoogleSignedOut(getApplication(), false)
        _googleAuthState.value = GoogleAuthUiState.Loading

        GoogleAuthHelper.onGoogleSignInClicked(
            context = context,
            scope = viewModelScope,
            isArabic = isAr,
            onGooglePhotoResolved = { uid, photoUrl ->
                lastGoogleCredentialPhotoUrlByUid[uid] = photoUrl
            },
            onAuthSuccess = { user ->
                val resolvedName = user.displayName?.trim()?.takeIf { it.isNotEmpty() }
                    ?: user.email?.substringBefore('@')?.trim().orEmpty()
                if (!settings.value.hasLocalAccount) {
                    triggerAuthSuccessTransition(
                        kind = AuthTransitionKind.SIGN_IN,
                        displayName = resolvedName
                    )
                }
                viewModelScope.launch {
                    establishAuthenticatedCloudSession(user = user)
                }
            },
            onAuthCancelled = {
                val existingUser = firebaseAuth?.currentUser
                if (existingUser != null) {
                    updateGoogleAuthFromFirebaseUser(existingUser)
                } else {
                    _googleAuthState.value = GoogleAuthUiState.SignedOut
                }
                viewModelScope.launch {
                    _toastEvent.emit(
                        if (isAr) "تم إلغاء تسجيل الدخول بحساب Google"
                        else "Google Sign-In cancelled"
                    )
                }
            },
            onAuthError = { errorMsg ->
                _googleAuthState.value = GoogleAuthUiState.Error(errorMsg)
                viewModelScope.launch {
                    _toastEvent.emit(
                        if (isAr) "فشل تسجيل الدخول عبر Google: $errorMsg"
                        else "Google Sign-In failed: $errorMsg"
                    )
                }
            }
        )
    }

    fun signInWithEmailAccount(
        context: Context,
        email: String,
        password: String
    ) {
        if (_googleAuthState.value is GoogleAuthUiState.Loading) return
        val isAr = settings.value.language == "ar"
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@") || password.isEmpty()) {
            _googleAuthState.value = GoogleAuthUiState.Error(
                if (isAr) "يرجى إدخال البريد الإلكتروني وكلمة السر"
                else "Please enter your email and password"
            )
            return
        }

        SessionMetaStore.setExplicitGoogleSignedOut(getApplication(), false)
        _googleAuthState.value = GoogleAuthUiState.Loading

        viewModelScope.launch {
            withTimeoutOrNull(4_000L) { activeCloudTransitionJob?.join() }
            when (val res = GoogleAuthHelper.signInWithEmailPassword(context, cleanEmail, password, isAr)) {
                is EmailAuthResult.Success -> {
                    val resolvedName = res.user.displayName?.trim()?.takeIf { it.isNotEmpty() }
                        ?: res.user.email?.substringBefore('@')?.trim().orEmpty()
                    triggerAuthSuccessTransition(
                        kind = AuthTransitionKind.SIGN_IN,
                        displayName = resolvedName
                    )
                    establishAuthenticatedCloudSession(user = res.user)
                }
                is EmailAuthResult.Error -> {
                    _googleAuthState.value = GoogleAuthUiState.Error(
                        message = res.message,
                        accountNotFound = res.accountNotFound
                    )
                }
            }
        }
    }

    fun signUpWithEmailAccount(
        context: Context,
        firstName: String,
        lastName: String,
        username: String,
        email: String,
        password: String
    ) {
        if (_googleAuthState.value is GoogleAuthUiState.Loading) return
        val isAr = settings.value.language == "ar"
        val cleanFirst = firstName.trim()
        val cleanLast = lastName.trim()
        val cleanUser = username.trim()
        val cleanEmail = email.trim()
        if (cleanFirst.isEmpty() || cleanLast.isEmpty() || cleanUser.isEmpty() || cleanEmail.isEmpty()) {
            _googleAuthState.value = GoogleAuthUiState.Error(
                if (isAr) "يرجى ملء جميع الحقول المطلوبة"
                else "Please complete all required fields"
            )
            return
        }
        if (password.length < 6) {
            _googleAuthState.value = GoogleAuthUiState.Error(
                if (isAr) "كلمة السر يجب أن تتكون من 6 أحرف على الأقل"
                else "Password must be at least 6 characters"
            )
            return
        }

        SessionMetaStore.setExplicitGoogleSignedOut(getApplication(), false)
        _googleAuthState.value = GoogleAuthUiState.Loading

        viewModelScope.launch {
            withTimeoutOrNull(4_000L) { activeCloudTransitionJob?.join() }
            when (
                val res = GoogleAuthHelper.signUpWithEmailPassword(
                    context = context,
                    firstName = cleanFirst,
                    lastName = cleanLast,
                    email = cleanEmail,
                    password = password,
                    isArabic = isAr
                )
            ) {
                is EmailAuthResult.Success -> {
                    val fullName = listOf(cleanFirst, cleanLast)
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                        .ifBlank { cleanUser }
                    triggerAuthSuccessTransition(
                        kind = AuthTransitionKind.SIGN_UP,
                        displayName = fullName
                    )
                    establishAuthenticatedCloudSession(
                        user = res.user,
                        firstName = cleanFirst,
                        lastName = cleanLast,
                        username = cleanUser
                    )
                }
                is EmailAuthResult.Error -> {
                    _googleAuthState.value = GoogleAuthUiState.Error(res.message)
                }
            }
        }
    }

    fun sendPasswordResetEmail(
        context: Context,
        email: String,
        onResult: (success: Boolean, message: String) -> Unit
    ) {
        val isAr = settings.value.language == "ar"
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            onResult(
                false,
                if (isAr) "يرجى إدخال بريد إلكتروني صالح" else "Please enter a valid email address"
            )
            return
        }
        viewModelScope.launch {
            val result = GoogleAuthHelper.sendPasswordResetEmail(context, cleanEmail, isAr)
            result.onSuccess {
                val msg = if (isAr) {
                    "تم إرسال رابط إعادة تعيين كلمة السر إلى $cleanEmail"
                } else {
                    "Password reset link sent to $cleanEmail"
                }
                _toastEvent.emit(msg)
                onResult(true, msg)
            }.onFailure { err ->
                val msg = err.message ?: if (isAr) {
                    "تعذر إرسال رابط إعادة التعيين"
                } else {
                    "Unable to send password reset email"
                }
                onResult(false, msg)
            }
        }
    }

    private fun activateRegisteredCloudProfile(
        user: FirebaseUser,
        firstName: String,
        lastName: String,
        username: String
    ) {
        val fullName = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ")
        val resolvedHolder = (fullName.ifBlank { username }).uppercase()
        persistSavedQuickAccount(
            displayName = fullName.ifBlank { username },
            email = user.email.orEmpty(),
            isCloudLinked = true,
            uid = user.uid
        )
        prefsManager.updateSettings { current ->
            val isDefaultClassic = current.classicCardHolderName.isBlank() ||
                current.classicCardHolderName.equals("CARDHOLDER", ignoreCase = true)
            val isDefaultVisa = current.visaCardHolderName.isBlank() ||
                current.visaCardHolderName.equals("CARDHOLDER", ignoreCase = true)
            val isDefaultThird = current.thirdCardHolderName.isBlank() ||
                current.thirdCardHolderName.equals("CARDHOLDER", ignoreCase = true)
            current.copy(
                hasLocalAccount = true,
                firstName = firstName,
                lastName = lastName,
                localUsername = username,
                classicCardHolderName = if (resolvedHolder.isNotEmpty() && isDefaultClassic) resolvedHolder else current.classicCardHolderName,
                visaCardHolderName = if (resolvedHolder.isNotEmpty() && isDefaultVisa) resolvedHolder else current.visaCardHolderName,
                thirdCardHolderName = if (resolvedHolder.isNotEmpty() && isDefaultThird) resolvedHolder else current.thirdCardHolderName
            )
        }
    }

    fun continueWithSignedInGoogleAccount() {
        val currentUserSnapshot = firebaseAuth?.currentUser
        if (currentUserSnapshot != null) {
            val resolvedName = currentUserSnapshot.displayName?.trim()?.takeIf { it.isNotEmpty() }
                ?: currentUserSnapshot.email?.substringBefore('@')?.trim().orEmpty()
            triggerAuthSuccessTransition(
                kind = AuthTransitionKind.SIGN_IN,
                displayName = resolvedName
            )
            viewModelScope.launch {
                _isRestoringCloudSession.value = true
                try {
                    withTimeoutOrNull(4_000L) { activeCloudTransitionJob?.join() }
                    val activeUser = firebaseAuth?.currentUser
                    if (activeUser != null) {
                        establishAuthenticatedCloudSession(user = activeUser)
                    } else {
                        clearAuthTransition()
                    }
                } finally {
                    _isRestoringCloudSession.value = false
                }
            }
            return
        }

        val saved = savedAuthAccount.value ?: return
        if (!saved.isCloudLinked) {
            activateLocalAccount(saved.displayName)
        } else {
            val isAr = settings.value.language == "ar"
            viewModelScope.launch {
                _toastEvent.emit(
                    if (isAr) "يرجى تسجيل الدخول مجدداً لاستعادة حسابك السحابي"
                    else "Please sign in again to restore your Cloud account"
                )
            }
        }
    }

    private suspend fun establishAuthenticatedCloudSession(
        user: FirebaseUser,
        firstName: String? = null,
        lastName: String? = null,
        username: String? = null
    ) {
        _isRestoringCloudSession.value = true
        try {
            withTimeoutOrNull(4_000L) { activeCloudTransitionJob?.join() }
            val guestMigration: GuestMigrationPayload? = if (_storageRealm.value == StorageRealm.GUEST) {
                withContext(Dispatchers.IO) {
                    val gSettings = prefsManager.snapshotGuestSettingsDecrypted()
                    val gTx = runCatching { guestDatabase.appDao().getAllTransactionsList() }.getOrDefault(emptyList())
                    val gDebts = runCatching { guestDatabase.appDao().getAllDebtsList() }.getOrDefault(emptyList())
                    val gSms = runCatching { guestDatabase.appDao().getAllArchivedAlgPosteSmsList() }.getOrDefault(emptyList())
                    if (CloudPendingSyncCache.hasMeaningfulVaultData(gSettings, gTx.size, gDebts.size) || gSms.isNotEmpty()) {
                        GuestMigrationPayload(
                            settings = gSettings,
                            transactions = gTx,
                            debts = gDebts,
                            archivedSms = gSms
                        )
                    } else {
                        null
                    }
                }
            } else {
                null
            }
            prepareCleanCloudSessionForUser(user)
            updateGoogleAuthFromFirebaseUser(user)
            syncAfterCloudSignIn(
                user = user,
                showFeedback = false,
                registrationFirstName = firstName,
                registrationLastName = lastName,
                registrationUsername = username,
                guestMigration = guestMigration
            )
        } finally {
            _isRestoringCloudSession.value = false
            updateGoogleAuthFromFirebaseUser(user)
        }
        withContext(Dispatchers.IO) {
            runActiveRealmMaintenanceAndSmsScan()
        }
    }

    private fun activateGoogleConnectedAccount(user: FirebaseUser) {
        val googleFullName = user.displayName?.trim().orEmpty()
        val googleFirst = googleFullName.substringBefore(' ').trim()
        val googleLast = googleFullName.substringAfter(' ', "").trim()
        val googleName = googleFullName.takeIf { it.isNotEmpty() }
            ?: user.email?.substringBefore('@')?.trim().orEmpty()
        persistSavedQuickAccount(
            displayName = googleName,
            email = user.email.orEmpty(),
            isCloudLinked = true,
            uid = user.uid
        )
        prefsManager.updateSettings { current ->
            val resolvedFirst = current.firstName.ifBlank { googleFirst }
            val resolvedLast = current.lastName.ifBlank { googleLast }
            val resolvedName = current.localUsername.ifBlank { googleName }
            val isDefaultClassic = current.classicCardHolderName.isBlank() ||
                current.classicCardHolderName.equals("CARDHOLDER", ignoreCase = true)
            val isDefaultVisa = current.visaCardHolderName.isBlank() ||
                current.visaCardHolderName.equals("CARDHOLDER", ignoreCase = true)
            val isDefaultThird = current.thirdCardHolderName.isBlank() ||
                current.thirdCardHolderName.equals("CARDHOLDER", ignoreCase = true)
            current.copy(
                hasLocalAccount = true,
                firstName = resolvedFirst,
                lastName = resolvedLast,
                localUsername = resolvedName,
                classicCardHolderName = if (resolvedName.isNotEmpty() && isDefaultClassic) resolvedName.uppercase() else current.classicCardHolderName,
                visaCardHolderName = if (resolvedName.isNotEmpty() && isDefaultVisa) resolvedName.uppercase() else current.visaCardHolderName,
                thirdCardHolderName = if (resolvedName.isNotEmpty() && isDefaultThird) resolvedName.uppercase() else current.thirdCardHolderName
            )
        }
    }

    fun signOutGoogleAccount(
        context: Context,
        clearQuickResume: Boolean = false
    ) {
        clearAuthTransition()
        val appCtx = getApplication<Application>()
        val isAr = settings.value.language == "ar"
        val wasCloudRealm = _storageRealm.value == StorageRealm.CLOUD_MEMORY
        val activeUser = runCatching { firebaseAuth?.currentUser }.getOrNull()
        val currentSettings = settings.value
        val repo = cloudRepository
        val pendingEnvelopeOnDisk = if (activeUser != null) {
            CloudPendingSyncCache.loadPendingWithDirtyFields(appCtx, activeUser.uid)
        } else null
        val pendingCachedOnDisk = pendingEnvelopeOnDisk?.settings
        val (dirtyFieldsSnapshot, deletedKeysSnapshot, deletedCcpsSnapshot) = synchronized(pendingDirtyFieldsLock) {
            Triple(
                pendingDirtySettingFields + pendingEnvelopeOnDisk?.dirtyFields.orEmpty(),
                pendingDeletedVaultKeyIds + pendingEnvelopeOnDisk?.deletedVaultKeyIds.orEmpty(),
                pendingDeletedCcpIds + pendingEnvelopeOnDisk?.deletedCcpIds.orEmpty()
            )
        }
        val hadPendingAppearanceSnapshot = hasLocalCloudAppearanceEdits || (activeUser != null &&
            CloudPendingSyncCache.hasPendingAppearanceDirty(appCtx, activeUser.uid))
        val effectiveSettings = pendingCachedOnDisk?.let {
            CloudPendingSyncCache.mergeCloudAndLocalSettings(
                cloud = currentSettings,
                localPending = it,
                preferLocalAppearance = hadPendingAppearanceSnapshot,
                dirtyFields = dirtyFieldsSnapshot,
                deletedVaultKeyIds = deletedKeysSnapshot,
                deletedCcpIds = deletedCcpsSnapshot
            )
        } ?: currentSettings
        val hadLocalEditsSnapshot = hasLocalCloudSettingEdits || pendingCachedOnDisk != null
        val handshakeWasDone = activeUser != null &&
            initialCloudHandshakeDoneForUid == activeUser.uid &&
            needsInitialCloudPullBeforePushForUid != activeUser.uid
        val canAttemptCloudFlush = wasCloudRealm && activeUser != null && repo != null
        val prevSettingsHash = lastSyncedSettingsHash
        val prevTxHash = lastSyncedTxHash
        val prevDebtHash = lastSyncedDebtHash
        val prevArchivedHash = lastSyncedArchivedSmsHash
        val prevAvatarB64 = lastSyncedAvatarBase64

        if (clearQuickResume || wasCloudRealm) {
            clearSavedQuickAccount()
        }

        // Immediately stop all listeners & wipe active session UI state before any network call
        stopCloudProfileListener()
        resetSessionUiEphemeralState()
        _cloudSyncState.value = CloudSyncUiState.Idle
        userInteractedWithLockThisLaunch = true
        _isAppLocked.value = false
        _isAwaitingUnknownCloudLockGate.value = false
        _isRestoringCloudSession.value = false
        _isInitialCloudLaunchSyncPending.value = false
        _lastCloudSyncMillis.value = 0L
        hasLocalCloudSettingEdits = false
        hasLocalCloudAppearanceEdits = false
        synchronized(pendingDirtyFieldsLock) {
            pendingDirtySettingFields.clear()
            pendingDeletedVaultKeyIds.clear()
            pendingDeletedCcpIds.clear()
        }
        if (activeUser != null) {
            SessionMetaStore.clearCloudBiometricGate(appCtx, activeUser.uid)
            SessionMetaStore.clearCloudAppearanceMirror(appCtx, activeUser.uid)
            VaultDisplayStateStore.clearCloudRealm(appCtx, activeUser.uid)
            DebtReminderScheduler.clearCloudReminderSnapshot(appCtx, activeUser.uid)
            CloudPendingSyncCache.clearCloudSmsStorage(appCtx, activeUser.uid)
        }
        SessionMetaStore.setLastCloudSyncMillis(appCtx, 0L)
        SessionMetaStore.setSessionRealm(appCtx, SessionMetaStore.REALM_NONE)
        _activeCloudUid.value = ""
        _storageRealm.value = StorageRealm.SIGNED_OUT
        _hasCloudSessionSnapshotSynced.value = false
        _isHomeRetrySyncing.value = false
        prefsManager.switchToSignedOutMode(resetAuthUiPreferences = true)

        if (activeUser == null) {
            _googleAuthState.value = GoogleAuthUiState.SignedOut
            activeCloudTransitionJob = viewModelScope.launch {
                withContext(NonCancellable + Dispatchers.IO) {
                    cloudSessionMutex.withLock {
                        clearCloudSessionInMemoryStorage(appCtx)
                    }
                }
            }
            if (clearQuickResume) {
                viewModelScope.launch {
                    _toastEvent.emit(
                        if (isAr) "تمت إزالة الحساب من شاشة الدخول"
                        else "Account removed from quick login"
                    )
                }
            }
            return
        }

        SessionMetaStore.setExplicitGoogleSignedOut(appCtx, true)
        activeCloudTransitionJob = viewModelScope.launch {
            withContext(NonCancellable + Dispatchers.IO) {
                val txList = if (canAttemptCloudFlush) {
                    runCatching { cloudSessionDatabase.appDao().getAllTransactionsList() }.getOrDefault(emptyList())
                } else emptyList()
                val debtList = if (canAttemptCloudFlush) {
                    runCatching { cloudSessionDatabase.appDao().getAllDebtsList() }.getOrDefault(emptyList())
                } else emptyList()
                val smsList = if (canAttemptCloudFlush) {
                    runCatching { cloudSessionDatabase.appDao().getAllArchivedAlgPosteSmsList() }.getOrDefault(emptyList())
                } else emptyList()
                val avatarB64 = if (canAttemptCloudFlush) {
                    encodeAvatarFileToBase64(effectiveSettings.profileAvatarPath)
                } else ""

                val sChanged = computeCloudSyncedSettingsFingerprint(effectiveSettings) != prevSettingsHash
                val aChanged = avatarB64 != prevAvatarB64
                val tChanged = computeCloudSyncedTransactionsFingerprint(txList) != prevTxHash
                val dChanged = computeCloudSyncedDebtsFingerprint(debtList) != prevDebtHash
                val sSmsChanged = computeCloudSyncedArchivedSmsFingerprint(smsList) != prevArchivedHash
                val needsPush = hadLocalEditsSnapshot || sChanged || aChanged || tChanged || dChanged || sSmsChanged

                if (needsPush && activeUser.uid.isNotBlank()) {
                    CloudPendingSyncCache.savePending(
                        context = appCtx,
                        uid = activeUser.uid,
                        settings = effectiveSettings,
                        commitSync = true,
                        dirtyFields = dirtyFieldsSnapshot,
                        deletedVaultKeyIds = deletedKeysSnapshot,
                        deletedCcpIds = deletedCcpsSnapshot
                    )
                }

                // Clear active Room/avatar files from RAM realm after snapshotting them cleanly above
                cloudSessionMutex.withLock {
                    clearCloudSessionInMemoryStorage(appCtx)
                }

                var pushSucceededOrNotNeeded = !needsPush
                if (wasCloudRealm && repo != null && needsPush) {
                    cloudSyncPushMutex.withLock {
                        val stillSameUser = runCatching {
                            firebaseAuth?.currentUser?.uid == activeUser.uid
                        }.getOrDefault(false)
                        if (stillSameUser) {
                            var finalSettingsForPush = effectiveSettings
                            var finalTx = txList
                            var finalDebts = debtList
                            var finalSms = smsList
                            var finalAvatar = avatarB64

                            if (!handshakeWasDone) {
                                val pullRes = withTimeoutOrNull(8_000L) {
                                    repo.pullVaultFromCloud()
                                }
                                val pulled = pullRes?.getOrNull()
                                if (pullRes == null || pullRes.isFailure) {
                                    return@withLock
                                }
                                if (pulled != null && pulled.hasExistingCloudData()) {
                                    val cloudBase = applyCloudVaultSettingsSafely(
                                        current = UserSettings(hasLocalAccount = true),
                                        cloud = pulled.settings ?: CloudVaultSettings(),
                                        overwritePreferences = true,
                                        cloudAssets = pulled.assets,
                                        cloudSmsSync = pulled.smsSync,
                                        cloudSecrets = pulled.secrets
                                    )
                                    finalSettingsForPush = CloudPendingSyncCache.mergeCloudAndLocalSettings(
                                        cloud = cloudBase,
                                        localPending = effectiveSettings,
                                        preferLocalAppearance = hadPendingAppearanceSnapshot,
                                        dirtyFields = dirtyFieldsSnapshot,
                                        deletedVaultKeyIds = deletedKeysSnapshot,
                                        deletedCcpIds = deletedCcpsSnapshot
                                    )
                                    if (finalAvatar.isBlank()) {
                                        finalAvatar = pulled.secrets?.avatarBase64.orEmpty()
                                    }
                                    val seenSignOutTxIds = HashSet<Long>(pulled.transactions.size.coerceAtLeast(8))
                                    val mergedTxKeys = HashSet<String>()
                                    val combinedTx = mutableListOf<TransactionEntity>()
                                    for (ctx in pulled.transactions) {
                                        val txType = runCatching { TransactionType.valueOf(ctx.type) }.getOrNull() ?: continue
                                        if (!ctx.amount.isFinite() || ctx.amount < 0.0) continue
                                        val entity = TransactionEntity(
                                            id = VaultCryptoManager.stablePositiveEntityId(ctx.id, "tx_", seenSignOutTxIds),
                                            type = txType,
                                            amount = ctx.amount,
                                            category = ctx.category.ifBlank { "other" },
                                            title = ctx.title.ifBlank { ctx.category.ifBlank { "Transaction" } },
                                            note = ctx.note,
                                            dateMillis = ctx.dateMillis.coerceAtLeast(0L),
                                            isSalaryCredit = ctx.salaryCredit,
                                            isPaidFromSavings = ctx.paidFromSavings
                                        )
                                        mergedTxKeys.add(buildTransactionDedupeKey(entity.type.name, entity.amount, entity.category, entity.title, entity.dateMillis))
                                        combinedTx.add(entity)
                                    }
                                    for (ltx in txList) {
                                        val key = buildTransactionDedupeKey(ltx.type.name, ltx.amount, ltx.category, ltx.title, ltx.dateMillis)
                                        if (mergedTxKeys.add(key)) {
                                            combinedTx.add(ltx.copy(id = 0L))
                                        }
                                    }
                                    finalTx = combinedTx

                                    val seenSignOutDebtIds = HashSet<Long>(pulled.debts.size.coerceAtLeast(8))
                                    val mergedDebtKeys = HashSet<String>()
                                    val combinedDebts = mutableListOf<DebtEntity>()
                                    for (cd in pulled.debts) {
                                        val dType = runCatching { DebtType.valueOf(cd.type) }.getOrNull() ?: continue
                                        if (!cd.amount.isFinite() || cd.amount < 0.0) continue
                                        val entity = DebtEntity(
                                            id = VaultCryptoManager.stablePositiveEntityId(cd.id, "debt_", seenSignOutDebtIds),
                                            type = dType,
                                            personName = cd.personName.trim().ifBlank { "Contact" },
                                            amount = cd.amount,
                                            note = cd.note,
                                            dueDateMillis = cd.dueDateMillis.coerceAtLeast(0L),
                                            autoPayOnDueDate = cd.autoPayOnDueDate,
                                            isPaid = cd.paid,
                                            paidDateMillis = cd.paidDateMillis,
                                            createdDateMillis = cd.createdDateMillis.coerceAtLeast(0L),
                                            isRecurringMonthlyInstallment = cd.recurringMonthlyInstallment,
                                            monthlyInstallmentAmount = cd.monthlyInstallmentAmount.coerceAtLeast(0.0),
                                            installmentDayOfMonth = cd.installmentDayOfMonth.coerceIn(1, 31),
                                            remainingAmount = cd.remainingAmount.coerceAtLeast(0.0),
                                            lastInstallmentCreditedMonth = cd.lastInstallmentCreditedMonth
                                        )
                                        mergedDebtKeys.add(buildDebtDedupeKey(entity.type.name, entity.personName, entity.amount, entity.createdDateMillis))
                                        combinedDebts.add(entity)
                                    }
                                    for (ld in debtList) {
                                        val key = buildDebtDedupeKey(ld.type.name, ld.personName, ld.amount, ld.createdDateMillis)
                                        if (mergedDebtKeys.add(key)) {
                                            combinedDebts.add(ld.copy(id = 0L))
                                        }
                                    }
                                    finalDebts = combinedDebts
                                    finalSms = (pulled.archivedSms + smsList).distinctBy { it.id }
                                }
                            }

                            val pushOutcome = withTimeoutOrNull(12_000L) {
                                runCatching {
                                    repo.pushVaultToCloud(
                                        user = activeUser,
                                        settings = finalSettingsForPush,
                                        transactions = finalTx,
                                        debts = finalDebts,
                                        archivedSms = finalSms,
                                        avatarBase64 = finalAvatar,
                                        syncSettings = true,
                                        syncTransactions = tChanged || finalTx.isNotEmpty(),
                                        syncDebts = dChanged || finalDebts.isNotEmpty(),
                                        syncSecrets = secretsDecryptionBlockedUid != activeUser.uid,
                                        syncArchivedSms = sSmsChanged || finalSms.isNotEmpty()
                                    )
                                }.getOrNull()
                            }
                            if (pushOutcome != null && pushOutcome.isSuccess) {
                                pushSucceededOrNotNeeded = true
                                CloudPendingSyncCache.clear(appCtx, activeUser.uid)
                            }
                        }
                    }
                }

                GoogleAuthHelper.signOutSuspend(
                    context = context,
                    beforeFirebaseSignOut = {
                        clearCloudSessionInMemoryStorage(appCtx)
                    },
                    onSignOutComplete = {
                        _googleAuthState.value = GoogleAuthUiState.SignedOut
                        viewModelScope.launch {
                            _toastEvent.emit(
                                when {
                                    pushSucceededOrNotNeeded && isAr ->
                                        "تم تسجيل الخروج بالكامل ومحو الجلسة من الجهاز • بياناتك محفوظة في السحابة فقط"
                                    pushSucceededOrNotNeeded ->
                                        "Signed out & cleared session from device • Data stays safely in Cloud only"
                                    isAr ->
                                        "تم تسجيل الخروج • بقي تعديل غير متزامن محفوظاً مشفراً لهذا الحساب وسيُرفع عند عودة الاتصال"
                                    else ->
                                        "Signed out • Unsynced edits were encrypted for this account and will upload on next sign-in"
                                }
                            )
                        }
                    }
                )
            }
        }
    }

    private suspend fun restoreCloudSessionOnLaunch(user: FirebaseUser) {
        val repo = cloudRepository ?: return
        val appCtx = getApplication<Application>()
        val isAr = settings.value.language == "ar"
        _cloudSyncState.value = CloudSyncUiState.Syncing

        val (pendingEnvelope, pendingAppearanceDirty) = withContext(Dispatchers.IO) {
            CloudPendingSyncCache.loadPendingWithDirtyFields(appCtx, user.uid) to
                CloudPendingSyncCache.hasPendingAppearanceDirty(appCtx, user.uid)
        }
        val pendingCached = pendingEnvelope?.settings
        val diskDirtyFields = pendingEnvelope?.dirtyFields.orEmpty()
        val diskDeletedKeys = pendingEnvelope?.deletedVaultKeyIds.orEmpty()
        val diskDeletedCcps = pendingEnvelope?.deletedCcpIds.orEmpty()
        val (combinedDirtyAtStart, combinedDeletedKeysAtStart, combinedDeletedCcpsAtStart) = synchronized(pendingDirtyFieldsLock) {
            pendingDirtySettingFields.addAll(diskDirtyFields)
            pendingDeletedVaultKeyIds.addAll(diskDeletedKeys)
            pendingDeletedCcpIds.addAll(diskDeletedCcps)
            Triple(
                pendingDirtySettingFields.toSet(),
                pendingDeletedVaultKeyIds.toSet(),
                pendingDeletedCcpIds.toSet()
            )
        }
        val preferLocalApp = hasLocalCloudAppearanceEdits || pendingAppearanceDirty
        val prePullSnapshot = pendingCached?.let {
            CloudPendingSyncCache.mergeCloudAndLocalSettings(
                cloud = settings.value,
                localPending = it,
                preferLocalAppearance = preferLocalApp,
                dirtyFields = combinedDirtyAtStart,
                deletedVaultKeyIds = combinedDeletedKeysAtStart,
                deletedCcpIds = combinedDeletedCcpsAtStart
            )
        } ?: settings.value
        val prePullSettingsHash = computeCloudSyncedSettingsFingerprint(prePullSnapshot)

        val pullResult = withContext(Dispatchers.IO) {
            cloudSyncPushMutex.withLock {
                repo.pullVaultFromCloud()
            }
        }
        pullResult.onSuccess { pulled ->
            val currentSettings = settings.value
            val userEditedDuringPull = computeCloudSyncedSettingsFingerprint(currentSettings) != prePullSettingsHash
            val userEditedAppearanceDuringPull = computeCloudSyncedAppearanceFingerprint(currentSettings) !=
                computeCloudSyncedAppearanceFingerprint(prePullSnapshot)
            val effectivePreferApp = preferLocalApp || userEditedAppearanceDuringPull
            val dirtyDuringPull = CloudPendingSyncCache.computeChangedSettingFields(prePullSnapshot, currentSettings)
            val deletedKeysDuringPull = CloudPendingSyncCache.computeDeletedVaultKeyIds(prePullSnapshot.vaultKeysJson, currentSettings.vaultKeysJson)
            val deletedCcpsDuringPull = CloudPendingSyncCache.computeDeletedCcpIds(prePullSnapshot.ccpAccountsJson, currentSettings.ccpAccountsJson)
            val (mergedDirtyFields, mergedDeletedKeys, mergedDeletedCcps) = synchronized(pendingDirtyFieldsLock) {
                pendingDirtySettingFields.addAll(dirtyDuringPull)
                pendingDeletedVaultKeyIds.addAll(deletedKeysDuringPull)
                pendingDeletedCcpIds.addAll(deletedCcpsDuringPull)
                Triple(
                    pendingDirtySettingFields.toSet(),
                    pendingDeletedVaultKeyIds.toSet(),
                    pendingDeletedCcpIds.toSet()
                )
            }
            val localToPreserve = if (userEditedDuringPull) {
                pendingCached?.let {
                    CloudPendingSyncCache.mergeCloudAndLocalSettings(
                        cloud = it,
                        localPending = currentSettings,
                        preferLocalAppearance = userEditedAppearanceDuringPull,
                        dirtyFields = mergedDirtyFields,
                        deletedVaultKeyIds = mergedDeletedKeys,
                        deletedCcpIds = mergedDeletedCcps
                    )
                } ?: currentSettings
            } else {
                pendingCached
            }
            val hadOfflineEdits = hasLocalCloudSettingEdits || pendingCached != null || userEditedDuringPull ||
                mergedDeletedKeys.isNotEmpty() || mergedDeletedCcps.isNotEmpty()

            if (pulled.hasExistingCloudData()) {
                applyPulledVaultWithOptionalMerge(
                    uid = user.uid,
                    pulled = pulled,
                    preserveLocalOfflineEdits = hadOfflineEdits,
                    pendingLocalSnapshot = localToPreserve,
                    preferLocalAppearance = effectivePreferApp,
                    pendingDirtyFields = mergedDirtyFields,
                    pendingDeletedVaultKeyIds = mergedDeletedKeys,
                    pendingDeletedCcpIds = mergedDeletedCcps
                )
            } else {
                if (localToPreserve != null) {
                    isApplyingCloudPull = true
                    try {
                        prefsManager.updateSettings { current ->
                            CloudPendingSyncCache.mergeCloudAndLocalSettings(
                                cloud = current,
                                localPending = localToPreserve,
                                preferLocalAppearance = effectivePreferApp,
                                dirtyFields = mergedDirtyFields,
                                deletedVaultKeyIds = mergedDeletedKeys,
                                deletedCcpIds = mergedDeletedCcps
                            )
                        }
                    } finally {
                        isApplyingCloudPull = false
                    }
                }
                activateGoogleConnectedAccount(user)
            }
            initialCloudHandshakeDoneForUid = user.uid
            needsInitialCloudPullBeforePushForUid = null
            _hasCloudSessionSnapshotSynced.value = true
            val now = System.currentTimeMillis()
            recordLastCloudSyncMillis(now)
            val txCount = withContext(Dispatchers.IO) { activeDao().getAllTransactionsList().size }
            val debtCount = withContext(Dispatchers.IO) { activeDao().getAllDebtsList().size }
            _cloudSyncState.value = CloudSyncUiState.Success(
                syncedAtMillis = now,
                transactionCount = txCount,
                debtCount = debtCount
            )
            startCloudProfileListener(user.uid)
            if (hadOfflineEdits) {
                hasLocalCloudSettingEdits = true
                if (effectivePreferApp) hasLocalCloudAppearanceEdits = true
                flushPendingCloudChangesAsync()
            } else {
                hasLocalCloudSettingEdits = false
                hasLocalCloudAppearanceEdits = false
                synchronized(pendingDirtyFieldsLock) {
                    pendingDirtySettingFields.clear()
                    pendingDeletedVaultKeyIds.clear()
                    pendingDeletedCcpIds.clear()
                }
                withContext(Dispatchers.IO) {
                    CloudPendingSyncCache.clear(appCtx, user.uid)
                }
            }
        }.onFailure { err ->
            needsInitialCloudPullBeforePushForUid = user.uid
            val msg = friendlyCloudErrorMessage(err, isAr)
            _cloudSyncState.value = CloudSyncUiState.Error(msg)
            startCloudProfileListener(user.uid)
            _toastEvent.emit(
                if (isAr) "تعذّر جلب البيانات السحابية — تحقّق من الاتصال: $msg"
                else "Unable to fetch Cloud data — check connection: $msg"
            )
        }
    }

    private suspend fun syncAfterCloudSignIn(
        user: FirebaseUser,
        showFeedback: Boolean,
        registrationFirstName: String? = null,
        registrationLastName: String? = null,
        registrationUsername: String? = null,
        guestMigration: GuestMigrationPayload? = null
    ) {
        val repo = cloudRepository ?: return
        val appCtx = getApplication<Application>()
        val isAr = settings.value.language == "ar"
        _cloudSyncState.value = CloudSyncUiState.Syncing

        val pendingEnvelope = withContext(Dispatchers.IO) {
            CloudPendingSyncCache.loadPendingWithDirtyFields(appCtx, user.uid)
        }
        val pendingCached = pendingEnvelope?.settings
        val (cachedDirtyFields, cachedDeletedKeys, cachedDeletedCcps) = synchronized(pendingDirtyFieldsLock) {
            Triple(
                pendingDirtySettingFields + pendingEnvelope?.dirtyFields.orEmpty(),
                pendingDeletedVaultKeyIds + pendingEnvelope?.deletedVaultKeyIds.orEmpty(),
                pendingDeletedCcpIds + pendingEnvelope?.deletedCcpIds.orEmpty()
            )
        }

        fun applyDefaultProfileFields() {
            if (!registrationUsername.isNullOrBlank()) {
                activateRegisteredCloudProfile(
                    user = user,
                    firstName = registrationFirstName.orEmpty(),
                    lastName = registrationLastName.orEmpty(),
                    username = registrationUsername
                )
            } else {
                activateGoogleConnectedAccount(user)
            }
        }

        suspend fun insertExtraGuestRecords(migration: GuestMigrationPayload?) {
            if (migration == null) return
            if (migration.transactions.isEmpty() && migration.debts.isEmpty() && migration.archivedSms.isEmpty()) return
            withContext(Dispatchers.IO) {
                val db = activeDatabase()
                val daoRef = activeDao()
                val existingTxKeys = daoRef.getAllTransactionsList().map {
                    buildTransactionDedupeKey(it.type.name, it.amount, it.category, it.title, it.dateMillis)
                }.toHashSet()
                val toInsertTx = migration.transactions.filter { tx ->
                    existingTxKeys.add(buildTransactionDedupeKey(tx.type.name, tx.amount, tx.category, tx.title, tx.dateMillis))
                }.map { it.copy(id = 0L) }

                val existingDebtKeys = daoRef.getAllDebtsList().map {
                    buildDebtDedupeKey(it.type.name, it.personName, it.amount, it.createdDateMillis)
                }.toHashSet()
                val toInsertDebts = migration.debts.filter { debt ->
                    existingDebtKeys.add(buildDebtDedupeKey(debt.type.name, debt.personName, debt.amount, debt.createdDateMillis))
                }.map { it.copy(id = 0L) }

                db.withTransaction {
                    if (toInsertTx.isNotEmpty()) daoRef.insertTransactions(toInsertTx)
                    if (toInsertDebts.isNotEmpty()) daoRef.insertDebts(toInsertDebts)
                    if (migration.archivedSms.isNotEmpty()) daoRef.insertArchivedSmsIfMissing(migration.archivedSms)
                }
            }
        }

        val combinedLocalForMerge: UserSettings? = when {
            guestMigration != null && pendingCached != null ->
                CloudPendingSyncCache.mergeCloudAndLocalSettings(
                    cloud = guestMigration.settings,
                    localPending = pendingCached,
                    dirtyFields = cachedDirtyFields,
                    deletedVaultKeyIds = cachedDeletedKeys,
                    deletedCcpIds = cachedDeletedCcps
                )
            guestMigration != null -> guestMigration.settings
            else -> pendingCached
        }

        cloudSyncPushMutex.withLock {
            val pullResult = withContext(Dispatchers.IO) {
                repo.pullVaultFromCloud()
            }
            pullResult.onFailure { err ->
                applyDefaultProfileFields()
                if (combinedLocalForMerge != null) {
                    isApplyingCloudPull = true
                    try {
                        prefsManager.updateSettings { current ->
                            CloudPendingSyncCache.mergeCloudAndLocalSettings(
                                cloud = current,
                                localPending = combinedLocalForMerge,
                                dirtyFields = cachedDirtyFields,
                                deletedVaultKeyIds = cachedDeletedKeys,
                                deletedCcpIds = cachedDeletedCcps
                            )
                        }
                    } finally {
                        isApplyingCloudPull = false
                    }
                    hasLocalCloudSettingEdits = true
                    withContext(Dispatchers.IO) {
                        CloudPendingSyncCache.savePending(
                            context = appCtx,
                            uid = user.uid,
                            settings = settings.value,
                            commitSync = true,
                            dirtyFields = cachedDirtyFields,
                            deletedVaultKeyIds = cachedDeletedKeys,
                            deletedCcpIds = cachedDeletedCcps
                        )
                    }
                }
                insertExtraGuestRecords(guestMigration)
                needsInitialCloudPullBeforePushForUid = user.uid
                val msg = friendlyCloudErrorMessage(err, isAr)
                _cloudSyncState.value = CloudSyncUiState.Error(msg)
                if (showFeedback) {
                    _toastEvent.emit(
                        if (isAr) "تعذّر الاتصال بالسحابة لجلب بيانات الحساب: $msg"
                        else "Failed to fetch Cloud account data: $msg"
                    )
                }
                return@withLock
            }

            val pulled = pullResult.getOrNull() ?: return@withLock
            if (pulled.hasExistingCloudData()) {
                var (restoredTxCount, restoredDebtCount) = applyPulledVaultWithOptionalMerge(
                    uid = user.uid,
                    pulled = pulled,
                    preserveLocalOfflineEdits = combinedLocalForMerge != null,
                    pendingLocalSnapshot = combinedLocalForMerge,
                    preferLocalAppearance = guestMigration != null ||
                        CloudPendingSyncCache.hasPendingAppearanceDirty(appCtx, user.uid),
                    pendingDirtyFields = cachedDirtyFields,
                    pendingDeletedVaultKeyIds = cachedDeletedKeys,
                    pendingDeletedCcpIds = cachedDeletedCcps
                )
                if (pulled.settings == null) {
                    applyDefaultProfileFields()
                }
                if (guestMigration != null) {
                    insertExtraGuestRecords(guestMigration)
                    val (updatedTxCount, updatedDebtCount) = withContext(Dispatchers.IO) {
                        activeDao().getAllTransactionsList().size to activeDao().getAllDebtsList().size
                    }
                    restoredTxCount = updatedTxCount
                    restoredDebtCount = updatedDebtCount
                }
                initialCloudHandshakeDoneForUid = user.uid
                needsInitialCloudPullBeforePushForUid = null
                _hasCloudSessionSnapshotSynced.value = true

                val hasExtraLocalDataToPush = guestMigration != null || pendingCached != null
                if (hasExtraLocalDataToPush) {
                    val latestSettings = settings.value
                    withContext(Dispatchers.IO) {
                        CloudPendingSyncCache.savePending(
                            context = appCtx,
                            uid = user.uid,
                            settings = latestSettings,
                            commitSync = true,
                            dirtyFields = cachedDirtyFields,
                            deletedVaultKeyIds = cachedDeletedKeys,
                            deletedCcpIds = cachedDeletedCcps
                        )
                    }
                    val (txList, debtList, smsList) = withContext(Dispatchers.IO) {
                        Triple(
                            activeDao().getAllTransactionsList(),
                            activeDao().getAllDebtsList(),
                            activeDao().getAllArchivedAlgPosteSmsList()
                        )
                    }
                    val avatarB64 = withContext(Dispatchers.IO) { encodeAvatarFileToBase64(latestSettings.profileAvatarPath) }
                    val pushMergedRes = withContext(Dispatchers.IO) {
                        repo.pushVaultToCloud(
                            user = user,
                            settings = latestSettings,
                            transactions = txList,
                            debts = debtList,
                            archivedSms = smsList,
                            avatarBase64 = avatarB64,
                            syncSettings = true,
                            syncTransactions = txList.isNotEmpty(),
                            syncDebts = debtList.isNotEmpty(),
                            syncSecrets = secretsDecryptionBlockedUid != user.uid,
                            syncArchivedSms = smsList.isNotEmpty()
                        )
                    }
                    pushMergedRes.onSuccess { summary ->
                        hasLocalCloudSettingEdits = false
                        hasLocalCloudAppearanceEdits = false
                        synchronized(pendingDirtyFieldsLock) {
                            pendingDirtySettingFields.clear()
                            pendingDeletedVaultKeyIds.clear()
                            pendingDeletedCcpIds.clear()
                        }
                        withContext(Dispatchers.IO) { CloudPendingSyncCache.clear(appCtx, user.uid) }
                        lastSyncedSettingsHash = computeCloudSyncedSettingsFingerprint(latestSettings)
                        lastSyncedAppearanceHash = computeCloudSyncedAppearanceFingerprint(latestSettings)
                        lastSyncedTxHash = computeCloudSyncedTransactionsFingerprint(txList)
                        lastSyncedDebtHash = computeCloudSyncedDebtsFingerprint(debtList)
                        lastSyncedArchivedSmsHash = computeCloudSyncedArchivedSmsFingerprint(smsList)
                        lastSyncedAvatarBase64 = avatarB64
                        recordLastCloudSyncMillis(summary.syncedAtMillis)
                    }.onFailure {
                        hasLocalCloudSettingEdits = true
                    }
                } else {
                    hasLocalCloudSettingEdits = false
                    hasLocalCloudAppearanceEdits = false
                    synchronized(pendingDirtyFieldsLock) {
                        pendingDirtySettingFields.clear()
                        pendingDeletedVaultKeyIds.clear()
                        pendingDeletedCcpIds.clear()
                    }
                    withContext(Dispatchers.IO) { CloudPendingSyncCache.clear(appCtx, user.uid) }
                }

                val resolvedDisplayName = listOf(settings.value.firstName, settings.value.lastName)
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                    .ifBlank { settings.value.localUsername }
                    .ifBlank { user.displayName?.trim().orEmpty() }
                if (resolvedDisplayName.isNotBlank()) {
                    persistSavedQuickAccount(
                        displayName = resolvedDisplayName,
                        email = user.email.orEmpty(),
                        isCloudLinked = true,
                        uid = user.uid
                    )
                }
                val now = System.currentTimeMillis()
                recordLastCloudSyncMillis(now)
                _cloudSyncState.value = CloudSyncUiState.Success(
                    syncedAtMillis = now,
                    transactionCount = restoredTxCount,
                    debtCount = restoredDebtCount
                )
                if (showFeedback) {
                    _toastEvent.emit(
                        if (isAr) "تمت استعادة الحساب السحابي بالكامل ($restoredTxCount معاملة) ✓"
                        else "Cloud account restored ($restoredTxCount transactions) ✓"
                    )
                }
                return@withLock
            }

            // Brand-new Cloud account with no remote vault yet -> apply profile defaults + migrate any Guest/pending data cleanly
            clearCloudSessionInMemoryStorage(appCtx)
            applyDefaultProfileFields()
            if (combinedLocalForMerge != null) {
                isApplyingCloudPull = true
                try {
                    prefsManager.updateSettings { current ->
                        CloudPendingSyncCache.mergeCloudAndLocalSettings(
                            cloud = current,
                            localPending = combinedLocalForMerge,
                            dirtyFields = cachedDirtyFields,
                            deletedVaultKeyIds = cachedDeletedKeys,
                            deletedCcpIds = cachedDeletedCcps
                        )
                    }
                } finally {
                    isApplyingCloudPull = false
                }
            }
            insertExtraGuestRecords(guestMigration)

            val latestSettings = settings.value
            val (txList, debtList, smsList) = withContext(Dispatchers.IO) {
                Triple(
                    activeDao().getAllTransactionsList(),
                    activeDao().getAllDebtsList(),
                    activeDao().getAllArchivedAlgPosteSmsList()
                )
            }
            withContext(Dispatchers.IO) {
                CloudPendingSyncCache.savePending(
                    context = appCtx,
                    uid = user.uid,
                    settings = latestSettings,
                    commitSync = true,
                    dirtyFields = cachedDirtyFields,
                    deletedVaultKeyIds = cachedDeletedKeys,
                    deletedCcpIds = cachedDeletedCcps
                )
            }
            // Pull confirmed Firestore is empty, so allow future immediate auto-syncs even if initial push fails transiently
            initialCloudHandshakeDoneForUid = user.uid
            needsInitialCloudPullBeforePushForUid = null
            _hasCloudSessionSnapshotSynced.value = true
            val avatarB64 = withContext(Dispatchers.IO) { encodeAvatarFileToBase64(latestSettings.profileAvatarPath) }
            val pushResult = withContext(Dispatchers.IO) {
                repo.pushVaultToCloud(
                    user = user,
                    settings = latestSettings,
                    transactions = txList,
                    debts = debtList,
                    archivedSms = smsList,
                    avatarBase64 = avatarB64,
                    syncSettings = true,
                    syncTransactions = txList.isNotEmpty(),
                    syncDebts = debtList.isNotEmpty(),
                    syncSecrets = secretsDecryptionBlockedUid != user.uid,
                    syncArchivedSms = smsList.isNotEmpty()
                )
            }
            pushResult.onSuccess { summary ->
                hasLocalCloudSettingEdits = false
                hasLocalCloudAppearanceEdits = false
                synchronized(pendingDirtyFieldsLock) {
                    pendingDirtySettingFields.clear()
                    pendingDeletedVaultKeyIds.clear()
                    pendingDeletedCcpIds.clear()
                }
                withContext(Dispatchers.IO) { CloudPendingSyncCache.clear(appCtx, user.uid) }
                lastSyncedSettingsHash = computeCloudSyncedSettingsFingerprint(latestSettings)
                lastSyncedAppearanceHash = computeCloudSyncedAppearanceFingerprint(latestSettings)
                lastSyncedTxHash = computeCloudSyncedTransactionsFingerprint(txList)
                lastSyncedDebtHash = computeCloudSyncedDebtsFingerprint(debtList)
                lastSyncedArchivedSmsHash = computeCloudSyncedArchivedSmsFingerprint(smsList)
                lastSyncedAvatarBase64 = avatarB64
                recordLastCloudSyncMillis(summary.syncedAtMillis)
                _cloudSyncState.value = CloudSyncUiState.Success(
                    syncedAtMillis = summary.syncedAtMillis,
                    transactionCount = summary.transactionCount,
                    debtCount = summary.debtCount
                )
                if (showFeedback) {
                    _toastEvent.emit(
                        if (isAr) "تم إنشاء ومزامنة الحساب السحابي الجديد ✓"
                        else "New Cloud account initialized & synced ✓"
                    )
                }
            }.onFailure { err ->
                hasLocalCloudSettingEdits = true
                val msg = friendlyCloudErrorMessage(err, isAr)
                _cloudSyncState.value = CloudSyncUiState.Error(msg)
                if (showFeedback) {
                    _toastEvent.emit(
                        if (isAr) "تعذرت المزامنة السحابية: $msg"
                        else "Cloud sync failed: $msg"
                    )
                }
            }
        }
    }

    fun syncNowWithCloud(showFeedback: Boolean = true) {
        val user = firebaseAuth?.currentUser
        val repo = cloudRepository
        val appCtx = getApplication<Application>()
        val isAr = settings.value.language == "ar"
        if (user == null || repo == null || _storageRealm.value != StorageRealm.CLOUD_MEMORY) {
            val msg = if (isAr) "سجّل الدخول بحساب سحابي أولاً للمزامنة" else "Sign in with a Cloud account first to sync"
            _cloudSyncState.value = CloudSyncUiState.Error(msg)
            if (showFeedback) {
                viewModelScope.launch { _toastEvent.emit(msg) }
            }
            return
        }

        viewModelScope.launch {
            cloudSyncPushMutex.withLock {
                val (pendingEnvelope, pendingAppearanceDirty) = withContext(Dispatchers.IO) {
                    CloudPendingSyncCache.loadPendingWithDirtyFields(appCtx, user.uid) to
                        CloudPendingSyncCache.hasPendingAppearanceDirty(appCtx, user.uid)
                }
                val pendingCached = pendingEnvelope?.settings
                val (dirtyFields, deletedKeyIds, deletedCcpIds) = synchronized(pendingDirtyFieldsLock) {
                    Triple(
                        pendingDirtySettingFields + pendingEnvelope?.dirtyFields.orEmpty(),
                        pendingDeletedVaultKeyIds + pendingEnvelope?.deletedVaultKeyIds.orEmpty(),
                        pendingDeletedCcpIds + pendingEnvelope?.deletedCcpIds.orEmpty()
                    )
                }
                val preferLocalApp = hasLocalCloudAppearanceEdits || pendingAppearanceDirty
                if (needsInitialCloudPullBeforePushForUid == user.uid || initialCloudHandshakeDoneForUid != user.uid) {
                    val dirtySettingsBeforePull = pendingCached?.let {
                        CloudPendingSyncCache.mergeCloudAndLocalSettings(
                            cloud = settings.value,
                            localPending = it,
                            preferLocalAppearance = preferLocalApp,
                            dirtyFields = dirtyFields,
                            deletedVaultKeyIds = deletedKeyIds,
                            deletedCcpIds = deletedCcpIds
                        )
                    } ?: settings.value
                    val dirtyFingerprint = computeCloudSyncedSettingsFingerprint(dirtySettingsBeforePull)
                    val hadOfflineEdits = hasLocalCloudSettingEdits || pendingCached != null ||
                        deletedKeyIds.isNotEmpty() || deletedCcpIds.isNotEmpty() ||
                        (lastSyncedSettingsHash != 0L && dirtyFingerprint != lastSyncedSettingsHash)

                    val pullRes = withContext(Dispatchers.IO) { repo.pullVaultFromCloud() }
                    pullRes.onFailure { err ->
                        val msg = friendlyCloudErrorMessage(err, isAr)
                        _cloudSyncState.value = CloudSyncUiState.Error(msg)
                        if (showFeedback) {
                            _toastEvent.emit(
                                if (isAr) "تعذرت المزامنة السحابية: $msg"
                                else "Cloud sync failed: $msg"
                            )
                        }
                        return@withLock
                    }
                    val pulled = pullRes.getOrNull()
                    if (pulled != null && pulled.hasExistingCloudData()) {
                        applyPulledVaultWithOptionalMerge(
                            uid = user.uid,
                            pulled = pulled,
                            preserveLocalOfflineEdits = hadOfflineEdits,
                            pendingLocalSnapshot = dirtySettingsBeforePull,
                            preferLocalAppearance = preferLocalApp,
                            pendingDirtyFields = dirtyFields,
                            pendingDeletedVaultKeyIds = deletedKeyIds,
                            pendingDeletedCcpIds = deletedCcpIds
                        )
                    } else if (pendingCached != null) {
                        isApplyingCloudPull = true
                        try {
                            prefsManager.updateSettings { current ->
                                CloudPendingSyncCache.mergeCloudAndLocalSettings(
                                    cloud = current,
                                    localPending = pendingCached,
                                    preferLocalAppearance = preferLocalApp,
                                    dirtyFields = dirtyFields,
                                    deletedVaultKeyIds = deletedKeyIds,
                                    deletedCcpIds = deletedCcpIds
                                )
                            }
                        } finally {
                            isApplyingCloudPull = false
                        }
                    }
                    initialCloudHandshakeDoneForUid = user.uid
                    needsInitialCloudPullBeforePushForUid = null
                    _hasCloudSessionSnapshotSynced.value = true
                } else {
                    _hasCloudSessionSnapshotSynced.value = true
                }

                _cloudSyncState.value = CloudSyncUiState.Syncing
                val (latestSettings, txList, debtList, smsList) = withContext(Dispatchers.IO) {
                    CloudVaultSnapshotForSync(
                        settings = settings.value,
                        transactions = activeDao().getAllTransactionsList(),
                        debts = activeDao().getAllDebtsList(),
                        archivedSms = activeDao().getAllArchivedAlgPosteSmsList()
                    )
                }
                val avatarB64 = withContext(Dispatchers.IO) { encodeAvatarFileToBase64(latestSettings.profileAvatarPath) }
                val result = withContext(Dispatchers.IO) {
                    repo.pushVaultToCloud(
                        user = user,
                        settings = latestSettings,
                        transactions = txList,
                        debts = debtList,
                        archivedSms = smsList,
                        avatarBase64 = avatarB64,
                        syncSettings = true,
                        syncTransactions = true,
                        syncDebts = true,
                        syncSecrets = secretsDecryptionBlockedUid != user.uid,
                        syncArchivedSms = true
                    )
                }
                result.onSuccess { summary ->
                    hasLocalCloudSettingEdits = false
                    hasLocalCloudAppearanceEdits = false
                    synchronized(pendingDirtyFieldsLock) {
                        pendingDirtySettingFields.clear()
                        pendingDeletedVaultKeyIds.clear()
                        pendingDeletedCcpIds.clear()
                    }
                    withContext(Dispatchers.IO) { CloudPendingSyncCache.clear(appCtx, user.uid) }
                    lastSyncedSettingsHash = computeCloudSyncedSettingsFingerprint(latestSettings)
                    lastSyncedAppearanceHash = computeCloudSyncedAppearanceFingerprint(latestSettings)
                    lastSyncedTxHash = computeCloudSyncedTransactionsFingerprint(txList)
                    lastSyncedDebtHash = computeCloudSyncedDebtsFingerprint(debtList)
                    lastSyncedArchivedSmsHash = computeCloudSyncedArchivedSmsFingerprint(smsList)
                    lastSyncedAvatarBase64 = avatarB64
                    recordLastCloudSyncMillis(summary.syncedAtMillis)
                    _hasCloudSessionSnapshotSynced.value = true
                    _cloudSyncState.value = CloudSyncUiState.Success(
                        syncedAtMillis = summary.syncedAtMillis,
                        transactionCount = summary.transactionCount,
                        debtCount = summary.debtCount
                    )
                    if (showFeedback) {
                        _toastEvent.emit(
                            if (isAr) "تمت المزامنة السحابية الكاملة (${summary.transactionCount} معاملة • ${summary.debtCount} ديون) ☁️"
                            else "Full Cloud sync complete (${summary.transactionCount} tx • ${summary.debtCount} debts) ☁️"
                        )
                    }
                }.onFailure { err ->
                    val msg = friendlyCloudErrorMessage(err, isAr)
                    _cloudSyncState.value = CloudSyncUiState.Error(msg)
                    if (showFeedback) {
                        _toastEvent.emit(
                            if (isAr) "تعذرت المزامنة السحابية: $msg"
                            else "Cloud sync failed: $msg"
                        )
                    }
                }
            }
        }
    }

    fun retryHomeCloudSync(silentIfAlreadySyncing: Boolean = false) {
        val appCtx = getApplication<Application>()
        _isOnline.value = checkNetworkConnected(appCtx)
        if (_storageRealm.value != StorageRealm.CLOUD_MEMORY) return
        val user = firebaseAuth?.currentUser ?: return
        val isAr = settings.value.language == "ar"

        if (_isInitialCloudLaunchSyncPending.value || _isHomeRetrySyncing.value) {
            if (!silentIfAlreadySyncing) {
                viewModelScope.launch {
                    _toastEvent.emit(
                        if (isAr) "المزامنة قيد التنفيذ بالفعل..." else "Sync is already in progress..."
                    )
                }
            }
            return
        }

        if (!_hasCloudSessionSnapshotSynced.value || needsInitialCloudPullBeforePushForUid != null) {
            viewModelScope.launch {
                _isHomeRetrySyncing.value = true
                _cloudSyncState.value = CloudSyncUiState.Syncing
                try {
                    val completed = withTimeoutOrNull(10_000L) {
                        restoreCloudSessionOnLaunch(user)
                        true
                    }
                    if (completed == null) {
                        needsInitialCloudPullBeforePushForUid = user.uid
                        _cloudSyncState.value = CloudSyncUiState.Error(
                            if (isAr) "انتهت مهلة الاتصال بالسحابة" else "Cloud connection timed out"
                        )
                    }
                } finally {
                    _isHomeRetrySyncing.value = false
                    _isOnline.value = checkNetworkConnected(appCtx)
                }
            }
        } else {
            syncNowWithCloud(showFeedback = true)
        }
    }

    suspend fun uploadEncryptedBackupToCloud(passphrase: String): Result<Unit> {
        val isAr = settings.value.language == "ar"
        val repo = cloudRepository ?: return Result.failure(
            IllegalStateException(if (isAr) "الخدمة السحابية غير مهيأة" else "Cloud repository unavailable")
        )
        if (passphrase.length < 6) {
            return Result.failure(
                IllegalArgumentException(
                    if (isAr) "كلمة المرور يجب أن تكون 6 أحرف على الأقل"
                    else "Passphrase must be at least 6 characters"
                )
            )
        }
        val encryptedEnvelope = exportBackupJson(passphrase)
        return withContext(Dispatchers.IO) {
            repo.pushEncryptedBackupEnvelope(encryptedEnvelope)
        }.onSuccess {
            val now = System.currentTimeMillis()
            recordLastCloudSyncMillis(now)
        }
    }

    suspend fun restoreEncryptedBackupFromCloud(passphrase: String): Result<BackupRestoreOutcome> {
        val isAr = settings.value.language == "ar"
        val repo = cloudRepository ?: return Result.failure(
            IllegalStateException(if (isAr) "الخدمة السحابية غير مهيأة" else "Cloud repository unavailable")
        )
        val pullResult = withContext(Dispatchers.IO) {
            repo.pullEncryptedBackupEnvelope()
        }
        return pullResult.mapCatching { envelope ->
            if (envelope.isNullOrBlank()) {
                throw IllegalStateException(
                    if (isAr) "لا توجد نسخة سحابية مشفرة محفوظة بعد"
                    else "No encrypted cloud backup found yet"
                )
            }
            restoreFromBackupWithOutcome(envelope, passphrase)
        }
    }

    suspend fun checkWebSyncPinStatus(): Result<Boolean> {
        val isAr = settings.value.language == "ar"
        val user = firebaseAuth?.currentUser
        val repo = cloudRepository
        if (user == null || repo == null || _storageRealm.value != StorageRealm.CLOUD_MEMORY) {
            return Result.failure(
                IllegalStateException(
                    if (isAr) "سجّل الدخول بحساب سحابي أولاً"
                    else "Sign in with a Cloud account first"
                )
            )
        }
        return withContext(Dispatchers.IO) {
            repo.getWebSyncPinActive()
        }
    }

    suspend fun updateWebSyncPin(newPin: String?): Result<Boolean> {
        val isAr = settings.value.language == "ar"
        val user = firebaseAuth?.currentUser
        val repo = cloudRepository
        if (user == null || repo == null || _storageRealm.value != StorageRealm.CLOUD_MEMORY) {
            return Result.failure(
                IllegalStateException(
                    if (isAr) "سجّل الدخول بحساب سحابي أولاً لتعيين الرقم السري للمزامنة"
                    else "Sign in with a Cloud account first to set the sync password"
                )
            )
        }
        val cleanPin = newPin?.trim()
        if (cleanPin != null) {
            if (cleanPin.length < 4) {
                return Result.failure(
                    IllegalArgumentException(
                        if (isAr) "الرقم السري للمزامنة يجب أن يكون 4 أحرف أو أرقام على الأقل"
                        else "Sync password must be at least 4 characters"
                    )
                )
            }
            if (cleanPin.length > 64) {
                return Result.failure(
                    IllegalArgumentException(
                        if (isAr) "الرقم السري طويل جداً (الحد الأقصى 64)"
                        else "Sync password is too long (max 64 characters)"
                    )
                )
            }
        }
        val currentSettings = settings.value
        val txList = withContext(Dispatchers.IO) { activeDao().getAllTransactionsList() }
        val result = withContext(Dispatchers.IO) {
            repo.updateWebSyncPinState(
                user = user,
                settings = currentSettings,
                transactions = txList,
                newPin = cleanPin
            )
        }
        result.onSuccess { active ->
            _toastEvent.emit(
                if (active) {
                    if (isAr) "تم تحديث الرقم السري للمزامنة ☁️" else "Sync password updated ☁️"
                } else {
                    if (isAr) "تم إزالة قفل الرقم السري للمزامنة" else "Sync password removed"
                }
            )
        }
        return result
    }

    // Real Google Drive Permissions, Scheduled Auto-Backups & Direct Restore Controls
    fun setGoogleDriveAutoBackupEnabled(enabled: Boolean) {
        val appCtx = getApplication<Application>()
        val updated = GoogleDriveBackupPrefs.updateConfig(appCtx) {
            it.copy(
                enabled = enabled,
                lastAutoBackupError = if (enabled) "" else it.lastAutoBackupError
            )
        }
        GoogleDriveBackupScheduler.syncSchedule(appCtx, updated)
    }

    fun setGoogleDriveAutoBackupIntervalHours(hours: Int) {
        val appCtx = getApplication<Application>()
        val updated = GoogleDriveBackupPrefs.updateConfig(appCtx) {
            it.copy(intervalHours = hours)
        }
        GoogleDriveBackupScheduler.syncSchedule(appCtx, updated)
    }

    fun setGoogleDriveAutoBackupWifiOnly(wifiOnly: Boolean) {
        val appCtx = getApplication<Application>()
        val updated = GoogleDriveBackupPrefs.updateConfig(appCtx) {
            it.copy(wifiOnly = wifiOnly)
        }
        GoogleDriveBackupScheduler.syncSchedule(appCtx, updated)
    }

    fun configureGoogleDriveAutoBackupEncryption(enabled: Boolean, passphrase: String) {
        val appCtx = getApplication<Application>()
        val updated = if (enabled && passphrase.trim().length >= 6) {
            GoogleDriveBackupPrefs.saveEncryptedPassphrase(appCtx, passphrase)
        } else {
            GoogleDriveBackupPrefs.clearSavedPassphrase(appCtx)
        }
        GoogleDriveBackupScheduler.syncSchedule(appCtx, updated)
    }

    fun setGoogleDriveSyncAccountEmail(email: String) {
        val appCtx = getApplication<Application>()
        val clean = email.trim()
        if (clean.isEmpty()) return
        val updated = GoogleDriveBackupPrefs.updateConfig(appCtx) { current ->
            val changed = !current.driveAccountEmail.equals(clean, ignoreCase = true)
            current.copy(
                driveAccountEmail = clean,
                drivePermissionGranted = if (changed) false else current.drivePermissionGranted,
                lastAutoBackupError = if (changed) "" else current.lastAutoBackupError
            )
        }
        GoogleDriveBackupScheduler.syncSchedule(appCtx, updated)
    }

    fun handleGoogleDriveConsentResult(data: Intent?): Result<String> {
        val appCtx = getApplication<Application>()
        val result = GoogleDriveBackupManager.extractAccessTokenFromIntent(appCtx, data)
        if (result.isSuccess) {
            val cfg = GoogleDriveBackupPrefs.readConfig(appCtx)
            if (cfg.enabled) {
                GoogleDriveBackupScheduler.syncSchedule(appCtx, cfg)
            }
        }
        return result
    }

    suspend fun checkOrAuthorizeGoogleDrive(accountEmailOverride: String? = null): DriveAuthResult {
        return GoogleDriveBackupManager.authorizeDrive(getApplication(), accountEmailOverride)
    }

    suspend fun backupNowToGoogleDrive(
        accessToken: String,
        passphrase: String = ""
    ): Result<DriveBackupFileEntry> {
        val appCtx = getApplication<Application>()
        val isAr = settings.value.language == "ar"
        val cleanPass = passphrase.trim()
        if (cleanPass.isNotEmpty() && cleanPass.length < 6) {
            return Result.failure(
                IllegalArgumentException(
                    if (isAr) "كلمة مرور التشفير يجب أن تكون 6 أحرف على الأقل"
                    else "Encryption password must be at least 6 characters"
                )
            )
        }
        val exportedJson = exportBackupJson(cleanPass)
        val uploadResult = GoogleDriveBackupManager.uploadBackupToDrive(
            accessToken = accessToken,
            backupContent = exportedJson,
            isAuto = false,
            isEncrypted = cleanPass.isNotEmpty()
        )
        if (uploadResult.isSuccess) {
            val now = System.currentTimeMillis()
            GoogleDriveBackupPrefs.updateConfig(appCtx) {
                it.copy(
                    drivePermissionGranted = true,
                    lastAutoBackupStatus = GoogleDriveBackupPrefs.STATUS_SUCCESS,
                    lastAutoBackupError = ""
                )
            }
            prefsManager.updateSettings(commitSync = true) {
                it.copy(lastBackupTimestamp = now)
            }
            _toastEvent.emit(
                if (isAr) "تم رفع النسخة الاحتياطية إلى جوجل درايف ☁️"
                else "Backup uploaded to Google Drive ☁️"
            )
        }
        return uploadResult
    }

    suspend fun listGoogleDriveBackups(accessToken: String): Result<List<DriveBackupFileEntry>> {
        return GoogleDriveBackupManager.listDriveBackups(accessToken)
    }

    suspend fun downloadGoogleDriveBackup(accessToken: String, fileId: String): Result<String> {
        return GoogleDriveBackupManager.downloadDriveBackupContent(accessToken, fileId)
    }

    suspend fun deleteGoogleDriveBackup(accessToken: String, fileId: String): Result<Unit> {
        return GoogleDriveBackupManager.deleteDriveBackupFile(accessToken, fileId)
    }

    private suspend fun applyPulledVaultWithOptionalMerge(
        uid: String,
        pulled: CloudPulledVault,
        preserveLocalOfflineEdits: Boolean,
        pendingLocalSnapshot: UserSettings?,
        preferLocalAppearance: Boolean = false,
        pendingDirtyFields: Set<String> = emptySet(),
        pendingDeletedVaultKeyIds: Set<String> = emptySet(),
        pendingDeletedCcpIds: Set<String> = emptySet()
    ): Pair<Int, Int> {
        val localForMerge = if (preserveLocalOfflineEdits) {
            pendingLocalSnapshot ?: settings.value
        } else {
            null
        }
        val counts = replaceActiveRealmWithCloudPull(
            uid = uid,
            pulled = pulled,
            forceApplySettings = true,
            preserveLocalRecords = preserveLocalOfflineEdits
        )
        if (localForMerge != null) {
            isApplyingCloudPull = true
            try {
                val (effectiveDirty, effectiveDeletedKeys, effectiveDeletedCcps) = synchronized(pendingDirtyFieldsLock) {
                    Triple(
                        if (pendingDirtyFields.isNotEmpty()) pendingDirtyFields else pendingDirtySettingFields.toSet(),
                        pendingDeletedVaultKeyIds + this@VaultixViewModel.pendingDeletedVaultKeyIds,
                        pendingDeletedCcpIds + this@VaultixViewModel.pendingDeletedCcpIds
                    )
                }
                prefsManager.updateSettings { pulledSettings ->
                    CloudPendingSyncCache.mergeCloudAndLocalSettings(
                        cloud = pulledSettings,
                        localPending = localForMerge,
                        preferLocalAppearance = preferLocalAppearance,
                        dirtyFields = effectiveDirty,
                        deletedVaultKeyIds = effectiveDeletedKeys,
                        deletedCcpIds = effectiveDeletedCcps
                    )
                }
                hasLocalCloudSettingEdits = true
                if (preferLocalAppearance) {
                    hasLocalCloudAppearanceEdits = true
                }
            } finally {
                isApplyingCloudPull = false
            }
        }
        return counts
    }

    private suspend fun replaceActiveRealmWithCloudPull(
        uid: String,
        pulled: CloudPulledVault,
        forceApplySettings: Boolean = true,
        preserveLocalRecords: Boolean = false
    ): Pair<Int, Int> {
        var restoredTxCount = 0
        var restoredDebtCount = 0
        isApplyingCloudPull = true
        try {
            val appCtx = getApplication<Application>()
            val db = activeDatabase()
            val daoRef = activeDao()

            val existingLocalTx = if (preserveLocalRecords) {
                withContext(Dispatchers.IO) { daoRef.getAllTransactionsList() }
            } else emptyList()
            val existingLocalDebts = if (preserveLocalRecords) {
                withContext(Dispatchers.IO) { daoRef.getAllDebtsList() }
            } else emptyList()
            val existingLocalSms = if (preserveLocalRecords) {
                withContext(Dispatchers.IO) { daoRef.getAllArchivedAlgPosteSmsList() }
            } else emptyList()

            val seenTxIds = HashSet<Long>()
            val seenTxKeys = HashSet<String>()
            val txEntities = mutableListOf<TransactionEntity>()
            var mergedExtraLocalTx = false
            for (cloudTx in pulled.transactions) {
                val txType = runCatching { TransactionType.valueOf(cloudTx.type) }.getOrNull() ?: continue
                if (!cloudTx.amount.isFinite() || cloudTx.amount < 0.0) continue
                val parsedId = VaultCryptoManager.stablePositiveEntityId(cloudTx.id, "tx_", seenTxIds)
                val entity = TransactionEntity(
                    id = parsedId,
                    type = txType,
                    amount = cloudTx.amount,
                    category = cloudTx.category.ifBlank { "other" },
                    title = cloudTx.title.ifBlank { cloudTx.category.ifBlank { "Transaction" } },
                    note = cloudTx.note,
                    dateMillis = cloudTx.dateMillis.coerceAtLeast(0L),
                    isSalaryCredit = cloudTx.salaryCredit,
                    isPaidFromSavings = cloudTx.paidFromSavings
                )
                seenTxKeys.add(buildTransactionDedupeKey(entity.type.name, entity.amount, entity.category, entity.title, entity.dateMillis))
                txEntities.add(entity)
            }
            for (localTx in existingLocalTx) {
                val key = buildTransactionDedupeKey(localTx.type.name, localTx.amount, localTx.category, localTx.title, localTx.dateMillis)
                if (seenTxKeys.add(key)) {
                    txEntities.add(localTx.copy(id = 0L))
                    mergedExtraLocalTx = true
                }
            }

            val seenDebtIds = HashSet<Long>()
            val seenDebtKeys = HashSet<String>()
            val debtEntities = mutableListOf<DebtEntity>()
            var mergedExtraLocalDebt = false
            for (cloudDebt in pulled.debts) {
                val debtType = runCatching { DebtType.valueOf(cloudDebt.type) }.getOrNull() ?: continue
                if (!cloudDebt.amount.isFinite() || cloudDebt.amount < 0.0) continue
                val parsedId = VaultCryptoManager.stablePositiveEntityId(cloudDebt.id, "debt_", seenDebtIds)
                val entity = DebtEntity(
                    id = parsedId,
                    type = debtType,
                    personName = cloudDebt.personName.trim().ifBlank { "Contact" },
                    amount = cloudDebt.amount,
                    note = cloudDebt.note,
                    dueDateMillis = cloudDebt.dueDateMillis.coerceAtLeast(0L),
                    autoPayOnDueDate = cloudDebt.autoPayOnDueDate,
                    isPaid = cloudDebt.paid,
                    paidDateMillis = cloudDebt.paidDateMillis,
                    createdDateMillis = cloudDebt.createdDateMillis.coerceAtLeast(0L),
                    isRecurringMonthlyInstallment = cloudDebt.recurringMonthlyInstallment,
                    monthlyInstallmentAmount = cloudDebt.monthlyInstallmentAmount.coerceAtLeast(0.0),
                    installmentDayOfMonth = cloudDebt.installmentDayOfMonth.coerceIn(1, 31),
                    remainingAmount = cloudDebt.remainingAmount.coerceAtLeast(0.0),
                    lastInstallmentCreditedMonth = cloudDebt.lastInstallmentCreditedMonth
                )
                seenDebtKeys.add(buildDebtDedupeKey(entity.type.name, entity.personName, entity.amount, entity.createdDateMillis))
                debtEntities.add(entity)
            }
            for (localDebt in existingLocalDebts) {
                val key = buildDebtDedupeKey(localDebt.type.name, localDebt.personName, localDebt.amount, localDebt.createdDateMillis)
                if (seenDebtKeys.add(key)) {
                    debtEntities.add(localDebt.copy(id = 0L))
                    mergedExtraLocalDebt = true
                }
            }

            val cloudSmsIds = pulled.archivedSms.map { it.id }.toSet()
            val mergedExtraLocalSms = existingLocalSms.any { it.id !in cloudSmsIds }
            val combinedSms = (pulled.archivedSms + existingLocalSms).distinctBy { it.id }

            withContext(Dispatchers.IO) {
                db.withTransaction {
                    daoRef.clearAllTransactions()
                    daoRef.clearAllDebts()
                    daoRef.clearAllArchivedAlgPosteSms()
                    if (txEntities.isNotEmpty()) {
                        daoRef.insertTransactions(txEntities)
                    }
                    if (debtEntities.isNotEmpty()) {
                        daoRef.insertDebts(debtEntities)
                    }
                    if (combinedSms.isNotEmpty()) {
                        daoRef.insertArchivedSmsIfMissing(combinedSms)
                    }
                }
            }

            if (pulled.secretsDecryptionFailed) {
                secretsDecryptionBlockedUid = uid
                val isAr = settings.value.language == "ar"
                _toastEvent.emit(
                    if (isAr) "تعذّر فك تشفير بيانات البطاقات والمفاتيح السحابية — لن يتم استبدالها للحفاظ على أمانها"
                    else "Could not decrypt cloud card/key secrets — kept remote copy protected"
                )
            } else if (secretsDecryptionBlockedUid == uid) {
                secretsDecryptionBlockedUid = null
            }

            val restoredAvatarPath = withContext(Dispatchers.IO) {
                val b64 = pulled.secrets?.avatarBase64.orEmpty()
                if (b64.isNotBlank()) {
                    restoreAvatarFromBase64(appCtx, uid, b64)
                } else {
                    ""
                }
            }

            val currentBeforeMerge = settings.value
            val effectiveCloudSettings = pulled.settings ?: CloudVaultSettings(
                firstName = pulled.profile?.firstName,
                lastName = pulled.profile?.lastName,
                localUsername = pulled.profile?.localUsername,
                localWilayaCode = pulled.profile?.localWilayaCode,
                localWilayaName = pulled.profile?.localWilayaName,
                localCommuneName = pulled.profile?.localCommuneName,
                language = pulled.profile?.language ?: currentBeforeMerge.language,
                themeMode = pulled.profile?.themeMode ?: currentBeforeMerge.themeMode,
                designStyle = pulled.profile?.designStyle ?: currentBeforeMerge.designStyle,
                cardHubOrderJson = currentBeforeMerge.cardHubOrderJson,
                classicCardBankStyle = currentBeforeMerge.classicCardBankStyle,
                classicCardHolderName = currentBeforeMerge.classicCardHolderName,
                classicCardExpiry = currentBeforeMerge.classicCardExpiry,
                visaCardProvider = currentBeforeMerge.visaCardProvider,
                visaCardHolderName = currentBeforeMerge.visaCardHolderName,
                visaCardExpiry = currentBeforeMerge.visaCardExpiry,
                visaCardBalance = currentBeforeMerge.visaCardBalance,
                thirdCardEnabled = currentBeforeMerge.thirdCardEnabled,
                thirdCardProvider = currentBeforeMerge.thirdCardProvider,
                thirdCardHolderName = currentBeforeMerge.thirdCardHolderName,
                thirdCardExpiry = currentBeforeMerge.thirdCardExpiry,
                thirdCardBalance = currentBeforeMerge.thirdCardBalance,
                salaryAutoCredit = currentBeforeMerge.salaryAutoCredit,
                hasCompletedPermissionsOnboarding = false
            )
            prefsManager.updateSettings { current ->
                val merged = applyCloudVaultSettingsSafely(
                    current = current,
                    cloud = effectiveCloudSettings,
                    overwritePreferences = forceApplySettings,
                    cloudAssets = pulled.assets,
                    cloudSmsSync = pulled.smsSync,
                    cloudSecrets = pulled.secrets
                )
                val pFirst = pulled.profile?.firstName?.trim().orEmpty()
                val pLast = pulled.profile?.lastName?.trim().orEmpty()
                val pUser = pulled.profile?.localUsername?.trim().orEmpty()
                val pWilayaCode = pulled.profile?.localWilayaCode?.trim().orEmpty()
                val pWilayaName = pulled.profile?.localWilayaName?.trim().orEmpty()
                val pCommuneName = pulled.profile?.localCommuneName?.trim().orEmpty()
                merged.copy(
                    firstName = merged.firstName.ifBlank { pFirst },
                    lastName = merged.lastName.ifBlank { pLast },
                    localUsername = merged.localUsername.ifBlank { pUser },
                    localWilayaCode = merged.localWilayaCode.ifBlank { pWilayaCode },
                    localWilayaName = merged.localWilayaName.ifBlank { pWilayaName },
                    localCommuneName = merged.localCommuneName.ifBlank { pCommuneName },
                    profileAvatarPath = restoredAvatarPath.ifBlank { merged.profileAvatarPath }
                )
            }

            val (latestTx, latestDebts, latestSms) = withContext(Dispatchers.IO) {
                Triple(
                    daoRef.getAllTransactionsList(),
                    daoRef.getAllDebtsList(),
                    daoRef.getAllArchivedAlgPosteSmsList()
                )
            }
            restoredTxCount = latestTx.size
            restoredDebtCount = latestDebts.size
            lastSyncedSettingsHash = computeCloudSyncedSettingsFingerprint(settings.value)
            lastSyncedAppearanceHash = computeCloudSyncedAppearanceFingerprint(settings.value)
            lastSyncedTxHash = if (mergedExtraLocalTx) 0L else computeCloudSyncedTransactionsFingerprint(latestTx)
            lastSyncedDebtHash = if (mergedExtraLocalDebt) 0L else computeCloudSyncedDebtsFingerprint(latestDebts)
            lastSyncedArchivedSmsHash = if (mergedExtraLocalSms) 0L else computeCloudSyncedArchivedSmsFingerprint(latestSms)
            lastSyncedAvatarBase64 = pulled.secrets?.avatarBase64.orEmpty()
            SessionMetaStore.setCloudBiometricGate(appCtx, uid, settings.value.biometricEnabled)
            CloudPendingSyncCache.saveCloudSmsConfig(
                context = appCtx,
                uid = uid,
                baridiMobSmsSyncEnabled = settings.value.baridiMobSmsSyncEnabled,
                smsSyncBaselineTimestampMillis = settings.value.smsSyncBaselineTimestampMillis,
                language = settings.value.language
            )
            DebtReminderScheduler.saveCloudReminderSnapshot(appCtx, uid, latestDebts)
            DebtReminderScheduler.rescheduleAllReminders(appCtx, latestDebts)
        } finally {
            isApplyingCloudPull = false
        }
        return restoredTxCount to restoredDebtCount
    }

    private fun recordLastCloudSyncMillis(timestamp: Long) {
        _lastCloudSyncMillis.value = timestamp
        SessionMetaStore.setLastCloudSyncMillis(getApplication(), timestamp)
    }

    private fun friendlyCloudErrorMessage(err: Throwable, isAr: Boolean): String {
        val raw = err.localizedMessage?.takeIf { it.isNotBlank() } ?: ""
        return when {
            raw.contains("PERMISSION_DENIED", ignoreCase = true) ->
                if (isAr) "تم رفض الصلاحية في قواعد Firestore" else "Permission denied by Firestore rules"
            raw.contains("UNAVAILABLE", ignoreCase = true) || raw.contains("network", ignoreCase = true) ->
                if (isAr) "لا يوجد اتصال بالسحابة حالياً • البيانات محفوظة محلياً" else "Offline — local vault remains up to date"
            raw.isNotBlank() -> raw
            else -> if (isAr) "خطأ غير متوقع في المزامنة" else "Unexpected cloud sync error"
        }
    }

    override fun onCleared() {
        runCatching { flushPendingSettingsSync() }
        stopCloudProfileListener()
        runCatching {
            val cb = networkCallbackRef
            if (cb != null) {
                connectivityManagerRef?.unregisterNetworkCallback(cb)
            }
            networkCallbackRef = null
            connectivityManagerRef = null
        }
        runCatching {
            firebaseAuth?.removeAuthStateListener(firebaseAuthStateListener)
        }
        super.onCleared()
    }

    // BaridiMob / ALG Poste SMS & Alert Sync Actions
    fun setBaridiMobSmsSyncEnabled(enabled: Boolean) {
        prefsManager.updateSettings(commitSync = true) { it.copy(baridiMobSmsSyncEnabled = enabled) }
        if (enabled && AlgPosteSmsInboxScanner.hasSmsPermissions(getApplication())) {
            scanAlgPosteSmsInbox(getApplication(), showFeedback = false)
        }
    }

    /**
     * Skip all historical ALG Poste SMS and start counting from zero.
     * Every future SMS arriving after this timestamp will immediately be suggested
     * in Expense (-) or Income (+), extract balance, and check tax variance.
     */
    fun skipOldSmsAndStartFresh() {
        val now = System.currentTimeMillis()
        val hasPerm = AlgPosteSmsInboxScanner.hasSmsPermissions(getApplication())
        prefsManager.updateSettings(commitSync = true) { current ->
            current.copy(
                smsSyncBaselineTimestampMillis = now,
                baridiMobSmsSyncEnabled = if (hasPerm) true else current.baridiMobSmsSyncEnabled,
                pendingSmsSuggestionsJson = "[]",
                processedSmsKeysJson = "[]"
            )
        }
        viewModelScope.launch {
            val isAr = settings.value.language == "ar"
            _toastEvent.emit(
                if (isAr) "تم تخطي الاقتراحات القديمة والبدء من الصفر — الأرصدة محفوظة وأي رسالة جديدة ستُقترح فوراً"
                else "Skipped old SMS suggestions & started fresh — balances kept and new alerts suggest immediately"
            )
        }
    }

    fun resetSmsBaselineAndRescan(context: Context = getApplication()) {
        prefsManager.updateSettings(commitSync = true) {
            it.copy(
                smsSyncBaselineTimestampMillis = 0L,
                dismissedFailedSmsIdsJson = "[]"
            )
        }
        scanAlgPosteSmsInbox(context, showFeedback = true)
    }

    fun refreshCurrentBalanceOnlyFromInbox(
        context: Context = getApplication(),
        showFeedback: Boolean = true
    ) {
        viewModelScope.launch {
            val isAr = settings.value.language == "ar"
            if (!AlgPosteSmsInboxScanner.hasSmsPermissions(context)) {
                if (showFeedback) {
                    _toastEvent.emit(
                        if (isAr) "يرجى منح صلاحية قراءة الرسائل النصية أولاً"
                        else "Please grant SMS read permission first"
                    )
                }
                return@launch
            }
            val (snapshots, archivedSnapshots) = withContext(Dispatchers.IO) {
                val rawList = AlgPosteSmsInboxScanner.scanAllRawAlgPosteSms(context)
                val toArchive = rawList.mapNotNull { raw ->
                    AlgPosteSmsAnalyzer.toArchivedEntity(
                        sender = raw.sender,
                        body = raw.body,
                        timestampMillis = raw.dateMillis,
                        captureSource = "INBOX",
                        allowAnySenderForManualTest = false
                    )
                }
                if (toArchive.isNotEmpty()) {
                    activeDao().insertArchivedSmsIfMissing(toArchive)
                }
                val liveSnaps = AlgPosteSmsInboxScanner.scanAllBalanceSnapshots(context)
                val permanentSnaps = AlgPosteSmsAnalyzer.reconstructSnapshotsFromArchive(
                    activeDao().getAllArchivedAlgPosteSmsList()
                )
                liveSnaps to permanentSnaps
            }
            if (snapshots.isEmpty() && archivedSnapshots.isEmpty()) {
                if (showFeedback) {
                    _toastEvent.emit(
                        if (isAr) "لم يتم العثور على أرصدة في رسائل بريد الجزائر أو بريدي موب"
                        else "No balances found in ALG Poste / BaridiMob SMS inbox"
                    )
                }
                return@launch
            }

            var totalHistoryCount = 0
            var latestBalance: Double? = null
            withContext(Dispatchers.IO) {
                prefsManager.updateSettings { current ->
                    val existingHistory = AlgPosteSmsCodec.parseBalanceHistory(current.smsBalanceHistoryJson)
                    val mergedHistory = (existingHistory + archivedSnapshots + snapshots)
                        .distinctBy { it.id }
                        .sortedBy { it.timestampMillis }
                    val latestSnap = mergedHistory.maxByOrNull { it.timestampMillis }
                    totalHistoryCount = mergedHistory.size
                    latestBalance = latestSnap?.balance ?: current.latestSmsBalanceAmount.takeIf {
                        current.latestSmsBalanceUpdatedAt > 0L || it >= 0.0
                    }

                    val existingFailed = AlgPosteSmsCodec.parseFailedTransactions(current.detectedFailedSmsTransactionsJson)
                    val dismissedFailedIds = AlgPosteSmsCodec.parseProcessedKeys(current.dismissedFailedSmsIdsJson)
                    val failedAnalysis = AlgPosteSmsAnalyzer.analyzeFailedTransactions(
                        snapshots = mergedHistory,
                        existingEntries = existingFailed,
                        dismissedIds = dismissedFailedIds
                    )
                    val excludedIds = failedAnalysis.excludedSuggestionSmsIds

                    val existingTaxes = AlgPosteSmsCodec.parseTaxAnomalies(current.detectedSmsTaxesJson)
                    val updatedTaxes = AlgPosteSmsAnalyzer.detectTaxAnomalies(
                        snapshots = mergedHistory,
                        existingAnomalies = existingTaxes,
                        failedAnalysis = failedAnalysis
                    )

                    val existingPending = AlgPosteSmsCodec.parseSuggestions(current.pendingSmsSuggestionsJson)
                    val cleanedExistingPending = existingPending.filterNot {
                        it.id.removePrefix("bal_op_") in excludedIds
                    }
                    val updatedPendingJson = if (current.baridiMobSmsSyncEnabled) {
                        val processed = AlgPosteSmsCodec.parseProcessedKeys(current.processedSmsKeysJson)
                        val existingBaseIds = cleanedExistingPending.map { it.id.removePrefix("bal_op_") }.toSet()
                        val existingHistoryBaseIds = existingHistory.map { it.id.removePrefix("bal_op_") }.toSet()
                        val deltaOps = AlgPosteSmsAnalyzer.detectBalanceOperationSuggestions(
                            snapshots = mergedHistory,
                            minTimestampMillis = current.smsSyncBaselineTimestampMillis,
                            excludedSmsIds = excludedIds
                        ).filter { op ->
                            val baseKey = op.id.removePrefix("bal_op_")
                            op.id !in processed &&
                                baseKey !in processed &&
                                "bal_op_$baseKey" !in processed &&
                                baseKey !in existingBaseIds &&
                                baseKey !in existingHistoryBaseIds
                        }
                        AlgPosteSmsCodec.encodeSuggestions(
                            (deltaOps + cleanedExistingPending).distinctBy { it.id.removePrefix("bal_op_") }
                        )
                    } else {
                        AlgPosteSmsCodec.encodeSuggestions(cleanedExistingPending)
                    }

                    current.copy(
                        pendingSmsSuggestionsJson = updatedPendingJson,
                        latestSmsBalanceAmount = latestSnap?.balance ?: current.latestSmsBalanceAmount,
                        latestSmsBalanceUpdatedAt = latestSnap?.timestampMillis ?: current.latestSmsBalanceUpdatedAt,
                        latestSmsBalanceRawSnippet = latestSnap?.rawBody ?: current.latestSmsBalanceRawSnippet,
                        smsBalanceHistoryJson = AlgPosteSmsCodec.encodeBalanceHistory(mergedHistory),
                        detectedSmsTaxesJson = AlgPosteSmsCodec.encodeTaxAnomalies(updatedTaxes),
                        detectedFailedSmsTransactionsJson = AlgPosteSmsCodec.encodeFailedTransactions(failedAnalysis.failedTransactions)
                    )
                }
                TaxExpenseAutoLogger.logFutureTaxesIfEnabled(
                    dao = activeDao(),
                    prefsManager = prefsManager,
                    isArabic = isAr
                )
            }
            triggerRealtimeCloudSync()
            val extractedBal = latestBalance
            if (showFeedback && extractedBal != null) {
                val formatted = formatDzdAmount(extractedBal, if (isAr) "دج" else "DA")
                _toastEvent.emit(
                    if (isAr) "تم استخراج $totalHistoryCount أرصدة • الحالي: $formatted"
                    else "Extracted $totalHistoryCount balances • Latest: $formatted"
                )
            }
        }
    }

    fun clearSmsBalanceHistory() {
        // Clears only the display timeline; the permanent ALG Poste archive in Room is NEVER deleted.
        prefsManager.updateSettings(commitSync = true) { current ->
            current.copy(
                smsBalanceHistoryJson = "[]",
                latestSmsBalanceAmount = -1.0,
                latestSmsBalanceUpdatedAt = 0L,
                latestSmsBalanceRawSnippet = ""
            )
        }
        triggerRealtimeCloudSync()
    }

    fun reanalyzePermanentSmsArchive(showFeedback: Boolean = true) {
        viewModelScope.launch {
            val isAr = settings.value.language == "ar"
            val reanalyzed = withContext(Dispatchers.IO) {
                val existing = activeDao().getAllArchivedAlgPosteSmsList()
                val updated = existing.map { AlgPosteSmsAnalyzer.reanalyzeArchivedEntity(it) }
                if (updated.isNotEmpty()) {
                    activeDao().updateArchivedSmsAnalysis(updated)
                }
                updated
            }
            if (reanalyzed.isEmpty()) {
                if (showFeedback) {
                    _toastEvent.emit(
                        if (isAr) "السجل الدائم لرسائل بريد الجزائر فارغ حالياً"
                        else "Permanent ALG Poste SMS archive is currently empty"
                    )
                }
                return@launch
            }

            val (totalTaxes, totalFailed) = withContext(Dispatchers.IO) {
                val reconstructedSnaps = AlgPosteSmsAnalyzer.reconstructSnapshotsFromArchive(reanalyzed)
                var taxesCount = 0
                var failedCount = 0
                prefsManager.updateSettings { current ->
                    val existingHistory = AlgPosteSmsCodec.parseBalanceHistory(current.smsBalanceHistoryJson)
                    val mergedHistory = (existingHistory + reconstructedSnaps)
                        .distinctBy { it.id }
                        .sortedBy { it.timestampMillis }
                    val latestSnap = mergedHistory.maxByOrNull { it.timestampMillis }

                    val existingFailed = AlgPosteSmsCodec.parseFailedTransactions(current.detectedFailedSmsTransactionsJson)
                    val dismissedFailedIds = AlgPosteSmsCodec.parseProcessedKeys(current.dismissedFailedSmsIdsJson)
                    val failedAnalysis = AlgPosteSmsAnalyzer.analyzeFailedTransactions(
                        snapshots = mergedHistory,
                        existingEntries = existingFailed,
                        dismissedIds = dismissedFailedIds
                    )
                    failedCount = failedAnalysis.failedTransactions.size

                    val existingTaxes = AlgPosteSmsCodec.parseTaxAnomalies(current.detectedSmsTaxesJson)
                    val updatedTaxes = AlgPosteSmsAnalyzer.detectTaxAnomalies(
                        snapshots = mergedHistory,
                        existingAnomalies = existingTaxes,
                        failedAnalysis = failedAnalysis
                    )
                    taxesCount = updatedTaxes.size

                    val cleanedPending = AlgPosteSmsCodec.parseSuggestions(current.pendingSmsSuggestionsJson)
                        .filterNot { it.id.removePrefix("bal_op_") in failedAnalysis.excludedSuggestionSmsIds }

                    current.copy(
                        pendingSmsSuggestionsJson = AlgPosteSmsCodec.encodeSuggestions(cleanedPending),
                        smsBalanceHistoryJson = AlgPosteSmsCodec.encodeBalanceHistory(mergedHistory),
                        detectedSmsTaxesJson = AlgPosteSmsCodec.encodeTaxAnomalies(updatedTaxes),
                        detectedFailedSmsTransactionsJson = AlgPosteSmsCodec.encodeFailedTransactions(failedAnalysis.failedTransactions),
                        latestSmsBalanceAmount = latestSnap?.balance ?: current.latestSmsBalanceAmount,
                        latestSmsBalanceUpdatedAt = latestSnap?.timestampMillis ?: current.latestSmsBalanceUpdatedAt,
                        latestSmsBalanceRawSnippet = latestSnap?.rawBody ?: current.latestSmsBalanceRawSnippet
                    )
                }
                TaxExpenseAutoLogger.logFutureTaxesIfEnabled(
                    dao = activeDao(),
                    prefsManager = prefsManager,
                    isArabic = isAr
                )
                taxesCount to failedCount
            }
            triggerRealtimeCloudSync()

            if (showFeedback) {
                _toastEvent.emit(
                    if (isAr) "تمت إعادة دراسة ${reanalyzed.size} رسالة دائمة • $totalTaxes ضرائب • $totalFailed تعاملات فاشلة"
                    else "Re-studied ${reanalyzed.size} permanent SMS • $totalTaxes taxes • $totalFailed failed ops"
                )
            }
        }
    }

    fun scanAlgPosteSmsInbox(context: Context = getApplication(), showFeedback: Boolean = true) {
        viewModelScope.launch {
            val realmAtStart = _storageRealm.value
            val uidAtStart = runCatching { firebaseAuth?.currentUser?.uid }.getOrNull()
            if (realmAtStart == StorageRealm.SIGNED_OUT) return@launch
            val isAr = settings.value.language == "ar"
            if (!AlgPosteSmsInboxScanner.hasSmsPermissions(context)) {
                if (showFeedback) {
                    _toastEvent.emit(
                        if (isAr) "يرجى منح صلاحية قراءة الرسائل النصية أولاً"
                        else "Please grant SMS read permission first"
                    )
                }
                return@launch
            }

            val baselineMillis = settings.value.smsSyncBaselineTimestampMillis
            val (scanResult, archivedSnapshots) = withContext(Dispatchers.IO) {
                val res = AlgPosteSmsInboxScanner.scanInboxWithBalances(
                    context = context,
                    minTimestampMillis = baselineMillis,
                    applyMinTimestampToSnapshots = false
                )
                if (_storageRealm.value != realmAtStart ||
                    (realmAtStart == StorageRealm.CLOUD_MEMORY && firebaseAuth?.currentUser?.uid != uidAtStart)
                ) {
                    return@withContext res to emptyList()
                }
                val toArchive = res.rawMessages.mapNotNull { raw ->
                    AlgPosteSmsAnalyzer.toArchivedEntity(
                        sender = raw.sender,
                        body = raw.body,
                        timestampMillis = raw.dateMillis,
                        captureSource = "INBOX",
                        allowAnySenderForManualTest = false
                    )
                }
                if (toArchive.isNotEmpty()) {
                    activeDao().insertArchivedSmsIfMissing(toArchive)
                }
                val permanentSnaps = AlgPosteSmsAnalyzer.reconstructSnapshotsFromArchive(
                    activeDao().getAllArchivedAlgPosteSmsList()
                )
                res to permanentSnaps
            }
            if (_storageRealm.value != realmAtStart ||
                (realmAtStart == StorageRealm.CLOUD_MEMORY && firebaseAuth?.currentUser?.uid != uidAtStart)
            ) {
                return@launch
            }

            var addedCount = 0
            var newTaxCount = 0
            var newFailedCount = 0
            var newSnapshotCount = 0
            var autoLoggedTaxCount = 0
            withContext(Dispatchers.IO) {
                prefsManager.updateSettings { current ->
                    if (_storageRealm.value != realmAtStart) return@updateSettings current
                    val processed = AlgPosteSmsCodec.parseProcessedKeys(current.processedSmsKeysJson)
                    val existing = AlgPosteSmsCodec.parseSuggestions(current.pendingSmsSuggestionsJson)

                    val existingHistory = AlgPosteSmsCodec.parseBalanceHistory(current.smsBalanceHistoryJson)
                    val mergedHistory = (existingHistory + archivedSnapshots + scanResult.snapshots)
                        .distinctBy { it.id }
                        .sortedBy { it.timestampMillis }
                    newSnapshotCount = (mergedHistory.size - existingHistory.size).coerceAtLeast(0)
                    val latestSnap = mergedHistory.maxByOrNull { it.timestampMillis }

                    val existingFailed = AlgPosteSmsCodec.parseFailedTransactions(current.detectedFailedSmsTransactionsJson)
                    val dismissedFailedIds = AlgPosteSmsCodec.parseProcessedKeys(current.dismissedFailedSmsIdsJson)
                    val failedAnalysis = AlgPosteSmsAnalyzer.analyzeFailedTransactions(
                        snapshots = mergedHistory,
                        existingEntries = existingFailed,
                        dismissedIds = dismissedFailedIds
                    )
                    newFailedCount = (failedAnalysis.failedTransactions.size - existingFailed.size).coerceAtLeast(0)
                    val excludedIds = failedAnalysis.excludedSuggestionSmsIds
                    val cleanedExisting = existing.filterNot {
                        it.id.removePrefix("bal_op_") in excludedIds
                    }
                    val existingBaseIds = cleanedExisting.map { it.id.removePrefix("bal_op_") }.toSet()

                    val existingHistoryBaseIds = existingHistory.map { it.id.removePrefix("bal_op_") }.toSet()
                    val newPending = if (current.baridiMobSmsSyncEnabled) {
                        val deltaOperations = AlgPosteSmsAnalyzer.detectBalanceOperationSuggestions(
                            snapshots = mergedHistory,
                            minTimestampMillis = current.smsSyncBaselineTimestampMillis,
                            excludedSmsIds = excludedIds
                        )
                        (scanResult.suggestions.filterNot { it.id.removePrefix("bal_op_") in excludedIds } + deltaOperations)
                            .distinctBy { it.id.removePrefix("bal_op_") }
                            .filter { candidate ->
                                val baseKey = candidate.id.removePrefix("bal_op_")
                                candidate.id !in processed &&
                                    baseKey !in processed &&
                                    "bal_op_$baseKey" !in processed &&
                                    baseKey !in existingBaseIds &&
                                    baseKey !in existingHistoryBaseIds
                            }
                    } else {
                        emptyList()
                    }
                    addedCount = newPending.size

                    val existingTaxes = AlgPosteSmsCodec.parseTaxAnomalies(current.detectedSmsTaxesJson)
                    val updatedTaxes = AlgPosteSmsAnalyzer.detectTaxAnomalies(
                        snapshots = mergedHistory,
                        existingAnomalies = existingTaxes,
                        failedAnalysis = failedAnalysis
                    )
                    newTaxCount = (updatedTaxes.size - existingTaxes.size).coerceAtLeast(0)

                    current.copy(
                        pendingSmsSuggestionsJson = AlgPosteSmsCodec.encodeSuggestions(
                            (newPending + cleanedExisting).distinctBy { it.id.removePrefix("bal_op_") }
                        ),
                        smsBalanceHistoryJson = AlgPosteSmsCodec.encodeBalanceHistory(mergedHistory),
                        detectedSmsTaxesJson = AlgPosteSmsCodec.encodeTaxAnomalies(updatedTaxes),
                        detectedFailedSmsTransactionsJson = AlgPosteSmsCodec.encodeFailedTransactions(failedAnalysis.failedTransactions),
                        latestSmsBalanceAmount = latestSnap?.balance ?: current.latestSmsBalanceAmount,
                        latestSmsBalanceUpdatedAt = latestSnap?.timestampMillis ?: current.latestSmsBalanceUpdatedAt,
                        latestSmsBalanceRawSnippet = latestSnap?.rawBody ?: current.latestSmsBalanceRawSnippet
                    )
                }
                autoLoggedTaxCount = TaxExpenseAutoLogger.logFutureTaxesIfEnabled(
                    dao = activeDao(),
                    prefsManager = prefsManager,
                    isArabic = isAr
                ).addedCount
            }
            triggerRealtimeCloudSync()

            if (showFeedback) {
                val msg = when {
                    newFailedCount > 0 && addedCount > 0 -> if (isAr) {
                        "تم اكتشاف $addedCount معاملة و رصد $newFailedCount تعاملات فاشلة!"
                    } else {
                        "Found $addedCount transactions & detected $newFailedCount failed/reversed ops!"
                    }
                    newFailedCount > 0 -> if (isAr) {
                        "⚠ تم رصد $newFailedCount تعاملات فاشلة واستبعادها لمنع خلط الحساب!"
                    } else {
                        "⚠ Detected $newFailedCount failed/reversed transactions & excluded from ledger!"
                    }
                    addedCount > 0 && newTaxCount > 0 -> if (isAr) {
                        "تم اكتشاف $addedCount معاملة و $newTaxCount فارق ضرائب/رسوم!"
                    } else {
                        "Found $addedCount transactions & $newTaxCount tax/fee discrepancies!"
                    }
                    autoLoggedTaxCount > 0 -> if (isAr) {
                        "تم تسجيل $autoLoggedTaxCount ضرائب مستقبلية تلقائياً في المصاريف ✓"
                    } else {
                        "Auto-added $autoLoggedTaxCount future taxes to Expenses ✓"
                    }
                    addedCount > 0 -> if (isAr) {
                        "تم اكتشاف $addedCount معاملة جديدة من رسائل بريد الجزائر"
                    } else {
                        "Found $addedCount new ALG Poste transaction suggestions"
                    }
                    newSnapshotCount > 0 -> if (isAr) {
                        "تم تحويل $newSnapshotCount رصيد جديد إلى سجل بريدي موب"
                    } else {
                        "Logged $newSnapshotCount new SMS balances into BaridiMob history"
                    }
                    newTaxCount > 0 -> if (isAr) {
                        "تم رصد $newTaxCount فارق ضرائب أو رسوم من الرصيد"
                    } else {
                        "Detected $newTaxCount balance tax/fee discrepancies"
                    }
                    scanResult.suggestions.isEmpty() && scanResult.snapshots.isEmpty() -> if (isAr) {
                        if (baselineMillis > 0L) "لا توجد رسائل جديدة منذ البدء من الصفر"
                        else "لم يتم العثور على رسائل معاملات من بريد الجزائر في صندوق الوارد"
                    } else {
                        if (baselineMillis > 0L) "No new ALG Poste SMS since Fresh Start"
                        else "No ALG Poste transaction messages found in SMS inbox"
                    }
                    else -> if (isAr) {
                        "جميع رسائل وأرصدة بريد الجزائر محدثة بالفعل"
                    } else {
                        "All ALG Poste SMS & balances are already synced"
                    }
                }
                _toastEvent.emit(msg)
            }
        }
    }

    fun analyzeManualSmsSample(sender: String, body: String) {
        viewModelScope.launch {
            val isAr = settings.value.language == "ar"
            val now = System.currentTimeMillis()
            val effectiveSender = sender.ifBlank { "ALG Poste" }
            val (parsed, snapshot) = withContext(Dispatchers.IO) {
                val p = AlgPosteSmsAnalyzer.parseSms(
                    sender = effectiveSender,
                    body = body,
                    timestampMillis = now,
                    allowAnySenderForManualTest = true
                )
                val s = AlgPosteSmsAnalyzer.parseBalanceSnapshot(
                    sender = effectiveSender,
                    body = body,
                    timestampMillis = now,
                    allowAnySenderForManualTest = true
                )
                // Always archive into the permanent study log even if unrecognized so algorithm can learn it
                val archivedEntity = AlgPosteSmsAnalyzer.toArchivedEntity(
                    sender = effectiveSender,
                    body = body,
                    timestampMillis = now,
                    captureSource = "MANUAL",
                    allowAnySenderForManualTest = true
                )
                if (archivedEntity != null) {
                    activeDao().insertArchivedSmsIfMissing(listOf(archivedEntity))
                }
                p to s
            }
            if (parsed == null && snapshot == null) {
                _toastEvent.emit(
                    if (isAr) "تم حفظ الرسالة في السجل الدائم لدراسة الخوارزمية (تعذر استخراج مبلغ تلقائياً)"
                    else "Archived SMS for algorithm study (could not auto-extract amount or balance)"
                )
                return@launch
            }

            val (caughtNewTaxAmount, caughtFailedRecoveredAmt, autoAddedFutureTaxCount) = withContext(Dispatchers.IO) {
                var taxAmt = 0.0
                var failedRecAmt = 0.0
                prefsManager.updateSettings { current ->
                    val existing = AlgPosteSmsCodec.parseSuggestions(current.pendingSmsSuggestionsJson)
                    val existingHistory = AlgPosteSmsCodec.parseBalanceHistory(current.smsBalanceHistoryJson)
                    val mergedHistory = if (snapshot != null) {
                        (existingHistory + snapshot).distinctBy { it.id }.sortedBy { it.timestampMillis }
                    } else existingHistory
                    val latestSnap = mergedHistory.maxByOrNull { it.timestampMillis }

                    val existingFailed = AlgPosteSmsCodec.parseFailedTransactions(current.detectedFailedSmsTransactionsJson)
                    val dismissedFailedIds = AlgPosteSmsCodec.parseProcessedKeys(current.dismissedFailedSmsIdsJson)
                    val failedAnalysis = AlgPosteSmsAnalyzer.analyzeFailedTransactions(
                        snapshots = mergedHistory,
                        existingEntries = existingFailed,
                        dismissedIds = dismissedFailedIds
                    )
                    val prevFailedIds = existingFailed.map { it.id }.toSet()
                    failedRecAmt = failedAnalysis.failedTransactions
                        .firstOrNull { it.id !in prevFailedIds }
                        ?.recoveredAmount ?: 0.0

                    val excludedIds = failedAnalysis.excludedSuggestionSmsIds
                    val manualDeltaSuggestion = if (parsed == null && snapshot != null && snapshot.id !in excludedIds) {
                        AlgPosteSmsAnalyzer.detectBalanceOperationSuggestions(
                            snapshots = mergedHistory,
                            excludedSmsIds = excludedIds
                        ).firstOrNull { it.id.removePrefix("bal_op_") == snapshot.id }
                    } else null
                    val parsedIfNotExcluded = parsed?.takeIf {
                        it.id.removePrefix("bal_op_") !in excludedIds
                    }
                    val effectiveSuggestion = parsedIfNotExcluded ?: manualDeltaSuggestion

                    val cleanedExisting = existing.filterNot {
                        it.id.removePrefix("bal_op_") in excludedIds
                    }
                    val updatedPending = if (effectiveSuggestion != null) {
                        val base = effectiveSuggestion.id.removePrefix("bal_op_")
                        listOf(effectiveSuggestion) + cleanedExisting.filterNot { it.id.removePrefix("bal_op_") == base }
                    } else cleanedExisting

                    val existingTaxes = AlgPosteSmsCodec.parseTaxAnomalies(current.detectedSmsTaxesJson)
                    val updatedTaxes = AlgPosteSmsAnalyzer.detectTaxAnomalies(
                        snapshots = mergedHistory,
                        existingAnomalies = existingTaxes,
                        failedAnalysis = failedAnalysis
                    )
                    val prevTaxIds = existingTaxes.map { it.id }.toSet()
                    taxAmt = updatedTaxes.firstOrNull { it.id !in prevTaxIds }?.taxAmount ?: 0.0

                    current.copy(
                        pendingSmsSuggestionsJson = AlgPosteSmsCodec.encodeSuggestions(updatedPending),
                        smsBalanceHistoryJson = AlgPosteSmsCodec.encodeBalanceHistory(mergedHistory),
                        detectedSmsTaxesJson = AlgPosteSmsCodec.encodeTaxAnomalies(updatedTaxes),
                        detectedFailedSmsTransactionsJson = AlgPosteSmsCodec.encodeFailedTransactions(failedAnalysis.failedTransactions),
                        latestSmsBalanceAmount = latestSnap?.balance ?: current.latestSmsBalanceAmount,
                        latestSmsBalanceUpdatedAt = latestSnap?.timestampMillis ?: current.latestSmsBalanceUpdatedAt,
                        latestSmsBalanceRawSnippet = latestSnap?.rawBody ?: current.latestSmsBalanceRawSnippet
                    )
                }
                val autoResult = TaxExpenseAutoLogger.logFutureTaxesIfEnabled(
                    dao = activeDao(),
                    prefsManager = prefsManager,
                    isArabic = isAr
                )
                Triple(taxAmt, failedRecAmt, autoResult.addedCount)
            }
            triggerRealtimeCloudSync()

            val msg = buildString {
                if (parsed != null) {
                    val kindLabel = if (parsed.isExpense) {
                        if (isAr) "مصروف" else "Expense"
                    } else {
                        if (isAr) "دخل" else "Income"
                    }
                    val amtLabel = formatDzdAmount(parsed.amount, if (isAr) "دج" else "DA")
                    append(if (isAr) "$kindLabel: $amtLabel" else "$kindLabel: $amtLabel")
                } else if (snapshot != null) {
                    val balLabel = formatDzdAmount(snapshot.balance, if (isAr) "دج" else "DA")
                    append(if (isAr) "الرصيد المستخرج: $balLabel" else "Balance extracted: $balLabel")
                }
                if (caughtFailedRecoveredAmt > 0.0) {
                    val recLabel = formatDzdAmount(caughtFailedRecoveredAmt, if (isAr) "دج" else "DA")
                    append(
                        if (isAr) " • ⚠ معاملة فاشلة مسترجعة: $recLabel!"
                        else " • ⚠ Caught Failed Op Reversal: $recLabel!"
                    )
                }
                if (caughtNewTaxAmount > 0.0) {
                    val taxLabel = formatDzdAmount(caughtNewTaxAmount, if (isAr) "دج" else "DA")
                    append(if (isAr) " • تم تصيّد ضرائب/فارق: $taxLabel!" else " • Caught fee/tax: $taxLabel!")
                }
                if (autoAddedFutureTaxCount > 0) {
                    append(
                        if (isAr) " • أُضيفت للمصاريف تلقائياً ✓"
                        else " • Auto-added to Expenses ✓"
                    )
                }
            }
            _toastEvent.emit(msg)
        }
    }

    /**
     * Enables or disables automatic logging of detected BaridiMob/ALG Poste taxes into Expenses.
     * When enabled, records a fresh activation baseline timestamp so ONLY future detected taxes
     * are automatically added — previously detected/historical taxes are never swept in.
     */
    fun setAutoAddTaxesEnabled(
        enabled: Boolean,
        activationTimestampMillis: Long = System.currentTimeMillis()
    ) {
        val isAr = settings.value.language == "ar"
        prefsManager.updateSettings(commitSync = true) { current ->
            if (enabled) {
                current.copy(
                    autoAddTaxesEnabled = true,
                    autoAddTaxesBaselineMillis = activationTimestampMillis.coerceAtLeast(1L)
                )
            } else {
                current.copy(
                    autoAddTaxesEnabled = false,
                    autoAddTaxesBaselineMillis = 0L
                )
            }
        }
        viewModelScope.launch {
            _toastEvent.emit(
                if (enabled) {
                    if (isAr) "تم تفعيل الإضافة التلقائية للضرائب — المستقبلية فقط (بدون السابقة) ✓"
                    else "Auto Add Taxes enabled — future taxes only (past skipped) ✓"
                } else {
                    if (isAr) "تم تعطيل الإضافة التلقائية للضرائب"
                    else "Auto Add Taxes disabled"
                }
            )
        }
    }

    fun recordTaxAnomalyAsExpense(anomalyId: String) {
        viewModelScope.launch {
            val currentSettings = settings.value
            val isAr = currentSettings.language == "ar"
            val taxes = AlgPosteSmsCodec.parseTaxAnomalies(currentSettings.detectedSmsTaxesJson)
            val target = taxes.firstOrNull { it.id == anomalyId } ?: return@launch
            if (target.isRecordedAsExpense) return@launch
            val existingTransactions = withContext(Dispatchers.IO) { activeDao().getAllTransactionsList() }
            if (isTaxAnomalyAlreadyLoggedInTransactions(target, existingTransactions)) {
                prefsManager.updateSettings { current ->
                    val updated = AlgPosteSmsCodec.parseTaxAnomalies(current.detectedSmsTaxesJson).map { item ->
                        if (item.id == anomalyId) item.copy(isRecordedAsExpense = true) else item
                    }
                    current.copy(detectedSmsTaxesJson = AlgPosteSmsCodec.encodeTaxAnomalies(updated))
                }
                return@launch
            }

            val refTag = "[tax_ref:${target.id}]"
            val explanation = if (isAr) target.explanationAr else target.explanationEn
            val composedNote = if (explanation.isBlank()) {
                refTag
            } else {
                "${explanation.take((240 - refTag.length - 1).coerceAtLeast(0))} $refTag"
            }
            withContext(Dispatchers.IO) {
                activeDao().insertTransaction(
                    TransactionEntity(
                        type = TransactionType.EXPENSE,
                        amount = target.taxAmount,
                        category = "taxes_fees",
                        title = if (isAr) target.titleAr.ifBlank { "ضرائب ورسوم بريدي موب" }
                        else target.titleEn.ifBlank { "BaridiMob Tax / Fee" },
                        note = composedNote.take(240),
                        dateMillis = target.detectedAtMillis
                    )
                )
            }

            prefsManager.updateSettings(commitSync = true) { current ->
                val updated = AlgPosteSmsCodec.parseTaxAnomalies(current.detectedSmsTaxesJson).map { item ->
                    if (item.id == anomalyId) item.copy(isRecordedAsExpense = true) else item
                }
                current.copy(detectedSmsTaxesJson = AlgPosteSmsCodec.encodeTaxAnomalies(updated))
            }
            triggerRealtimeCloudSync()

            val formattedTax = formatDzdAmount(target.taxAmount, if (isAr) "دج" else "DA")
            _toastEvent.emit(
                if (isAr) "تم تسجيل الضريبة/الفارق ($formattedTax) في المصاريف ✓"
                else "Recorded caught tax/fee ($formattedTax) to Expenses ✓"
            )
        }
    }

    fun dismissTaxAnomaly(anomalyId: String) {
        prefsManager.updateSettings(commitSync = true) { current ->
            val updated = AlgPosteSmsCodec.parseTaxAnomalies(current.detectedSmsTaxesJson)
                .filterNot { it.id == anomalyId }
            current.copy(detectedSmsTaxesJson = AlgPosteSmsCodec.encodeTaxAnomalies(updated))
        }
    }

    fun clearAllTaxAnomalies() {
        prefsManager.updateSettings(commitSync = true) { it.copy(detectedSmsTaxesJson = "[]") }
    }

    private fun findMatchingConflictingTransactions(
        entry: SmsFailedTransactionEntry,
        transactions: List<TransactionEntity>
    ): List<TransactionEntity> {
        val debitSnippet = entry.debitRawBody.trim().take(32)
        val recoverySnippet = entry.recoveryRawBody.trim().take(32)
        val isExplicitReversal = entry.detectionKind in setOf(
            "EXPLICIT_REFUND_REVERSAL",
            "EXPLICIT_REVERSAL_UNLINKED"
        )
        return transactions.filter { tx ->
            val matchesFailedDebit = tx.type == TransactionType.EXPENSE &&
                entry.debitAmount > 0.0 &&
                kotlin.math.abs(tx.amount - entry.debitAmount) < 0.01 &&
                kotlin.math.abs(tx.dateMillis - entry.debitTimestampMillis) <= 120_000L &&
                (debitSnippet.isBlank() || tx.note.contains(debitSnippet, ignoreCase = true))

            val matchesExplicitRefundIncome = isExplicitReversal &&
                tx.type == TransactionType.INCOME &&
                entry.recoveredAmount > 0.0 &&
                kotlin.math.abs(tx.amount - entry.recoveredAmount) < 0.01 &&
                kotlin.math.abs(tx.dateMillis - entry.recoveredTimestampMillis) <= 120_000L &&
                (recoverySnippet.isBlank() || tx.note.contains(recoverySnippet, ignoreCase = true))

            matchesFailedDebit || matchesExplicitRefundIncome
        }
    }

    fun dismissFailedSmsTransaction(failedId: String) {
        prefsManager.updateSettings(commitSync = true) { current ->
            val updated = AlgPosteSmsCodec.parseFailedTransactions(current.detectedFailedSmsTransactionsJson)
                .filterNot { it.id == failedId }
            val dismissed = AlgPosteSmsCodec.parseProcessedKeys(current.dismissedFailedSmsIdsJson) + failedId
            current.copy(
                detectedFailedSmsTransactionsJson = AlgPosteSmsCodec.encodeFailedTransactions(updated),
                dismissedFailedSmsIdsJson = AlgPosteSmsCodec.encodeProcessedKeys(dismissed)
            )
        }
    }

    fun clearAllFailedSmsTransactions() {
        prefsManager.updateSettings(commitSync = true) { current ->
            val existingIds = AlgPosteSmsCodec.parseFailedTransactions(current.detectedFailedSmsTransactionsJson)
                .map { it.id }
            val dismissed = AlgPosteSmsCodec.parseProcessedKeys(current.dismissedFailedSmsIdsJson) + existingIds
            current.copy(
                detectedFailedSmsTransactionsJson = "[]",
                dismissedFailedSmsIdsJson = AlgPosteSmsCodec.encodeProcessedKeys(dismissed)
            )
        }
    }

    fun resolveFailedTransactionAndDeleteConflictingLedgerEntries(failedId: String) {
        viewModelScope.launch {
            val isAr = settings.value.language == "ar"
            val failedList = AlgPosteSmsCodec.parseFailedTransactions(
                settings.value.detectedFailedSmsTransactionsJson
            )
            val target = failedList.firstOrNull { it.id == failedId } ?: return@launch
            val deletedCount = withContext(Dispatchers.IO) {
                val allTx = activeDao().getAllTransactionsList()
                val matches = findMatchingConflictingTransactions(target, allTx)
                for (tx in matches) {
                    activeDao().deleteTransaction(tx)
                }
                prefsManager.updateSettings(commitSync = true) { current ->
                    val updated = AlgPosteSmsCodec.parseFailedTransactions(current.detectedFailedSmsTransactionsJson)
                        .map { item -> if (item.id == failedId) item.copy(isResolved = true) else item }
                    current.copy(
                        detectedFailedSmsTransactionsJson = AlgPosteSmsCodec.encodeFailedTransactions(updated)
                    )
                }
                matches.size
            }
            triggerRealtimeCloudSync()
            _toastEvent.emit(
                if (deletedCount > 0) {
                    if (isAr) "تم حذف $deletedCount معاملة وهمية من الحسابات لمنع التناقض ✓"
                    else "Removed $deletedCount ghost entry from ledger to keep balances accurate ✓"
                } else {
                    if (isAr) "تمت معالجة الحالة — لا توجد معاملات متضاربة في السجل ✓"
                    else "Marked resolved — no conflicting ledger entries found ✓"
                }
            )
        }
    }

    fun acceptSmsSuggestion(
        suggestionId: String,
        overrideType: TransactionType? = null,
        customCategory: String? = null,
        customReasonOrSource: String? = null
    ) {
        viewModelScope.launch {
            val currentSettings = settings.value
            val isAr = currentSettings.language == "ar"
            val pending = AlgPosteSmsCodec.parseSuggestions(currentSettings.pendingSmsSuggestionsJson)
            val target = pending.firstOrNull { it.id == suggestionId } ?: return@launch

            val finalType = overrideType ?: target.transactionType
            val cleanCustomCat = customCategory?.trim()?.takeIf { it.isNotBlank() }
            val cleanReasonOrSource = customReasonOrSource?.trim()?.takeIf { it.isNotBlank() }
            val resolvedCategory = when {
                cleanCustomCat != null -> cleanCustomCat
                overrideType != null && overrideType != target.transactionType -> {
                    if (finalType == TransactionType.EXPENSE) "other" else "transfer"
                }
                else -> target.suggestedCategory
            }
            val baseFallbackTitle = if (isAr) {
                if (finalType == TransactionType.EXPENSE) {
                    if (overrideType == TransactionType.EXPENSE && target.transactionType != TransactionType.EXPENSE) {
                        "مصروف بريدي موب (بريد الجزائر)"
                    } else {
                        target.suggestedTitleAr.ifBlank { "مصروف بريدي موب (بريد الجزائر)" }
                    }
                } else {
                    if (overrideType == TransactionType.INCOME && target.transactionType != TransactionType.INCOME) {
                        "دخل بريدي موب (بريد الجزائر)"
                    } else {
                        target.suggestedTitleAr.ifBlank { "دخل بريدي موب (بريد الجزائر)" }
                    }
                }
            } else {
                if (finalType == TransactionType.EXPENSE) {
                    if (overrideType == TransactionType.EXPENSE && target.transactionType != TransactionType.EXPENSE) {
                        "BaridiMob Expense (ALG Poste)"
                    } else {
                        target.suggestedTitleEn.ifBlank { "BaridiMob Expense (ALG Poste)" }
                    }
                } else {
                    if (overrideType == TransactionType.INCOME && target.transactionType != TransactionType.INCOME) {
                        "BaridiMob Income (ALG Poste)"
                    } else {
                        target.suggestedTitleEn.ifBlank { "BaridiMob Income (ALG Poste)" }
                    }
                }
            }
            val title = cleanReasonOrSource ?: baseFallbackTitle
            val composedNote = if (cleanReasonOrSource != null) {
                val prefix = if (finalType == TransactionType.EXPENSE) {
                    if (isAr) "سبب السحب: $cleanReasonOrSource" else "Reason: $cleanReasonOrSource"
                } else {
                    if (isAr) "جهة/سبب الدخل: $cleanReasonOrSource" else "Source/Reason: $cleanReasonOrSource"
                }
                "$prefix • ${target.sender}: ${target.rawBody}".take(240)
            } else {
                "${target.sender}: ${target.rawBody}".take(240)
            }
            withContext(Dispatchers.IO) {
                activeDao().insertTransaction(
                    TransactionEntity(
                        type = finalType,
                        amount = target.amount,
                        category = resolvedCategory,
                        title = title,
                        note = composedNote,
                        dateMillis = target.receivedAtMillis
                    )
                )
            }

            prefsManager.updateSettings(commitSync = true) { current ->
                val baseKey = suggestionId.removePrefix("bal_op_")
                val remaining = AlgPosteSmsCodec.parseSuggestions(current.pendingSmsSuggestionsJson)
                    .filterNot { it.id == suggestionId || it.id.removePrefix("bal_op_") == baseKey }
                val processed = AlgPosteSmsCodec.parseProcessedKeys(current.processedSmsKeysJson) +
                    listOf(suggestionId, baseKey, "bal_op_$baseKey", "added_log_$baseKey")
                current.copy(
                    pendingSmsSuggestionsJson = AlgPosteSmsCodec.encodeSuggestions(remaining),
                    processedSmsKeysJson = AlgPosteSmsCodec.encodeProcessedKeys(processed)
                )
            }
            triggerRealtimeCloudSync()

            val formattedAmt = formatDzdAmount(target.amount, if (isAr) "دج" else "DA")
            _toastEvent.emit(
                if (finalType == TransactionType.EXPENSE) {
                    if (isAr) "تمت إضافة $formattedAmt إلى المصاريف" else "Added $formattedAmt to Expenses"
                } else {
                    if (isAr) "تمت إضافة $formattedAmt إلى الدخل" else "Added $formattedAmt to Income"
                }
            )
        }
    }

    private fun suggestionToBalanceLogSnapshot(
        target: SmsSuggestionEntry,
        existingHistory: List<SmsBalanceSnapshot>,
        fallbackBalance: Double
    ): SmsBalanceSnapshot {
        val baseKey = target.id.removePrefix("bal_op_")
        val refBalance = existingHistory
            .filter { it.timestampMillis <= target.receivedAtMillis }
            .maxByOrNull { it.timestampMillis }
            ?.balance
            ?: fallbackBalance.takeIf { it >= 0.0 }
            ?: 0.0
        return SmsBalanceSnapshot(
            id = baseKey,
            sender = target.sender.ifBlank { "ALG Poste" },
            balance = refBalance,
            transactionAmount = target.amount,
            hasTransaction = true,
            isExpense = target.transactionType == TransactionType.EXPENSE,
            hasExplicitFeeKeyword = false,
            timestampMillis = target.receivedAtMillis,
            rawBody = target.rawBody
        )
    }

    fun dismissSmsSuggestion(suggestionId: String) {
        prefsManager.updateSettings(commitSync = true) { current ->
            val baseKey = suggestionId.removePrefix("bal_op_")
            val pending = AlgPosteSmsCodec.parseSuggestions(current.pendingSmsSuggestionsJson)
            val dismissed = pending.firstOrNull { it.id == suggestionId || it.id.removePrefix("bal_op_") == baseKey }
            val remaining = pending.filterNot { it.id == suggestionId || it.id.removePrefix("bal_op_") == baseKey }
            val existingHistory = AlgPosteSmsCodec.parseBalanceHistory(current.smsBalanceHistoryJson)
            val historyBaseIds = existingHistory.map { it.id.removePrefix("bal_op_") }.toSet()
            val updatedHistory = if (dismissed != null && baseKey !in historyBaseIds) {
                (existingHistory + suggestionToBalanceLogSnapshot(dismissed, existingHistory, current.latestSmsBalanceAmount))
                    .distinctBy { it.id }
                    .sortedBy { it.timestampMillis }
            } else {
                existingHistory
            }
            val processed = AlgPosteSmsCodec.parseProcessedKeys(current.processedSmsKeysJson) +
                listOf(suggestionId, baseKey, "bal_op_$baseKey")
            current.copy(
                pendingSmsSuggestionsJson = AlgPosteSmsCodec.encodeSuggestions(remaining),
                processedSmsKeysJson = AlgPosteSmsCodec.encodeProcessedKeys(processed),
                smsBalanceHistoryJson = AlgPosteSmsCodec.encodeBalanceHistory(updatedHistory)
            )
        }
        triggerRealtimeCloudSync()
    }

    fun clearAllSmsSuggestions() {
        prefsManager.updateSettings(commitSync = true) { current ->
            val pending = AlgPosteSmsCodec.parseSuggestions(current.pendingSmsSuggestionsJson)
            val pendingKeys = pending.flatMap { s ->
                val base = s.id.removePrefix("bal_op_")
                listOf(s.id, base, "bal_op_$base")
            }
            val existingHistory = AlgPosteSmsCodec.parseBalanceHistory(current.smsBalanceHistoryJson)
            val historyBaseIds = existingHistory.map { it.id.removePrefix("bal_op_") }.toSet()
            val additions = pending
                .filter { it.id.removePrefix("bal_op_") !in historyBaseIds }
                .map { s -> suggestionToBalanceLogSnapshot(s, existingHistory, current.latestSmsBalanceAmount) }
            val updatedHistory = if (additions.isNotEmpty()) {
                (existingHistory + additions)
                    .distinctBy { it.id }
                    .sortedBy { it.timestampMillis }
            } else {
                existingHistory
            }
            val processed = AlgPosteSmsCodec.parseProcessedKeys(current.processedSmsKeysJson) + pendingKeys
            current.copy(
                pendingSmsSuggestionsJson = "[]",
                processedSmsKeysJson = AlgPosteSmsCodec.encodeProcessedKeys(processed),
                smsBalanceHistoryJson = AlgPosteSmsCodec.encodeBalanceHistory(updatedHistory)
            )
        }
        triggerRealtimeCloudSync()
    }

    fun addTransactionFromBalanceLog(
        snapshot: SmsBalanceSnapshot,
        effectiveDelta: Double?,
        overrideType: TransactionType? = null,
        customCategory: String? = null,
        customReasonOrSource: String? = null
    ) {
        viewModelScope.launch {
            val currentSettings = settings.value
            val isAr = currentSettings.language == "ar"
            val amount = when {
                snapshot.hasTransaction && snapshot.transactionAmount > 0.0 -> snapshot.transactionAmount
                effectiveDelta != null && kotlin.math.abs(effectiveDelta) > 0.005 -> kotlin.math.abs(effectiveDelta)
                else -> 0.0
            }
            if (amount <= 0.005) {
                _toastEvent.emit(
                    if (isAr) "لا يوجد مبلغ مالي لإضافته من هذا السطر" else "No transaction amount to add from this entry"
                )
                return@launch
            }
            val defaultType = when {
                snapshot.hasTransaction -> if (snapshot.isExpense) TransactionType.EXPENSE else TransactionType.INCOME
                (effectiveDelta ?: 0.0) >= 0.0 -> TransactionType.INCOME
                else -> TransactionType.EXPENSE
            }
            val finalType = overrideType ?: defaultType
            val cleanCustomCat = customCategory?.trim()?.takeIf { it.isNotBlank() }
            val cleanReasonOrSource = customReasonOrSource?.trim()?.takeIf { it.isNotBlank() }
            val resolvedCategory = cleanCustomCat ?: if (finalType == TransactionType.EXPENSE) "other" else "transfer"
            val fallbackTitle = if (isAr) {
                if (finalType == TransactionType.EXPENSE) "مصروف بريدي موب (بريد الجزائر)" else "دخل بريدي موب (بريد الجزائر)"
            } else {
                if (finalType == TransactionType.EXPENSE) "BaridiMob Expense (ALG Poste)" else "BaridiMob Income (ALG Poste)"
            }
            val title = cleanReasonOrSource ?: fallbackTitle
            val composedNote = if (cleanReasonOrSource != null) {
                val prefix = if (finalType == TransactionType.EXPENSE) {
                    if (isAr) "سبب السحب: $cleanReasonOrSource" else "Reason: $cleanReasonOrSource"
                } else {
                    if (isAr) "جهة/سبب الدخل: $cleanReasonOrSource" else "Source/Reason: $cleanReasonOrSource"
                }
                "$prefix • ${snapshot.sender}: ${snapshot.rawBody}".take(240)
            } else {
                "${snapshot.sender}: ${snapshot.rawBody}".take(240)
            }
            withContext(Dispatchers.IO) {
                activeDao().insertTransaction(
                    TransactionEntity(
                        type = finalType,
                        amount = amount,
                        category = resolvedCategory,
                        title = title,
                        note = composedNote,
                        dateMillis = snapshot.timestampMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
                    )
                )
            }
            prefsManager.updateSettings(commitSync = true) { current ->
                val baseKey = snapshot.id.removePrefix("bal_op_")
                val remaining = AlgPosteSmsCodec.parseSuggestions(current.pendingSmsSuggestionsJson)
                    .filterNot { it.id == snapshot.id || it.id.removePrefix("bal_op_") == baseKey }
                val processed = AlgPosteSmsCodec.parseProcessedKeys(current.processedSmsKeysJson) +
                    listOf(snapshot.id, baseKey, "bal_op_$baseKey", "added_log_$baseKey")
                current.copy(
                    pendingSmsSuggestionsJson = AlgPosteSmsCodec.encodeSuggestions(remaining),
                    processedSmsKeysJson = AlgPosteSmsCodec.encodeProcessedKeys(processed)
                )
            }
            triggerRealtimeCloudSync()
            val formattedAmt = formatDzdAmount(amount, if (isAr) "دج" else "DA")
            _toastEvent.emit(
                if (finalType == TransactionType.EXPENSE) {
                    if (isAr) "تمت إضافة $formattedAmt إلى المصاريف" else "Added $formattedAmt to Expenses"
                } else {
                    if (isAr) "تمت إضافة $formattedAmt إلى الدخل" else "Added $formattedAmt to Income"
                }
            )
        }
    }

    // ==================== Binance Crypto Card & Hourly Market Prices ====================

    fun refreshCryptoMarketPrices(force: Boolean = false, showFeedback: Boolean = false) {
        if (_isRefreshingCryptoPrices.value) return
        val lastSync = settings.value.binanceLastPriceSyncMillis
        if (!force && !BinanceCryptoCatalog.shouldRefreshMarketPrices(lastSync)) {
            return
        }

        viewModelScope.launch {
            _isRefreshingCryptoPrices.value = true
            _cryptoPriceError.value = null
            val result = BinanceMarketPriceFetcher.fetchLivePrices()
            _isRefreshingCryptoPrices.value = false

            val isAr = settings.value.language == "ar"
            result.onSuccess { fetchedMap ->
                val now = System.currentTimeMillis()
                prefsManager.updateSettings { current ->
                    val merged = BinanceCryptoCodec.parsePrices(current.binancePricesJson).toMutableMap()
                    merged.putAll(fetchedMap)
                    current.copy(
                        binancePricesJson = BinanceCryptoCodec.encodePrices(merged),
                        binanceLastPriceSyncMillis = now
                    )
                }
                if (showFeedback) {
                    _toastEvent.emit(
                        if (isAr) "تم تحديث أسعار العملات الرقمية من السوق ✅"
                        else "Crypto market prices updated ✅"
                    )
                }
            }.onFailure {
                val msg = if (isAr) {
                    "تعذر الاتصال بالسوق لتحديث الأسعار"
                } else {
                    "Unable to fetch live market prices"
                }
                _cryptoPriceError.value = msg
                if (showFeedback) {
                    _toastEvent.emit(msg)
                }
            }
        }
    }

    fun saveCryptoHolding(
        holdingId: String?,
        symbol: String,
        quantity: Double,
        note: String = ""
    ) {
        val cleanSym = symbol.trim().uppercase()
        val cleanNote = note.trim()
        if (cleanSym.isBlank() || !quantity.isFinite()) return
        val isAr = settings.value.language == "ar"
        val now = System.currentTimeMillis()

        prefsManager.updateSettings(commitSync = true) { current ->
            val currentList = BinanceCryptoCodec.parseHoldings(current.binanceHoldingsJson)
                .toMutableList()
            if (holdingId.isNullOrBlank()) {
                if (quantity > 0.0) {
                    currentList.add(
                        0,
                        CryptoHoldingEntry(
                            id = java.util.UUID.randomUUID().toString(),
                            symbol = cleanSym,
                            quantity = quantity,
                            updatedAtMillis = now,
                            note = cleanNote
                        )
                    )
                }
            } else {
                val targetIndex = currentList.indexOfFirst { it.id == holdingId }
                if (targetIndex >= 0) {
                    if (quantity > 0.0) {
                        currentList[targetIndex] = currentList[targetIndex].copy(
                            symbol = cleanSym,
                            quantity = quantity,
                            updatedAtMillis = now,
                            note = cleanNote
                        )
                    } else {
                        currentList.removeAt(targetIndex)
                    }
                } else if (quantity > 0.0) {
                    currentList.add(
                        0,
                        CryptoHoldingEntry(
                            id = holdingId,
                            symbol = cleanSym,
                            quantity = quantity,
                            updatedAtMillis = now,
                            note = cleanNote
                        )
                    )
                }
            }
            current.copy(binanceHoldingsJson = BinanceCryptoCodec.encodeHoldings(currentList))
        }

        // Ensure we have fresh prices if stale or if coin price isn't cached yet
        val currentPrices = BinanceCryptoCodec.parsePrices(settings.value.binancePricesJson)
        if (quantity > 0.0 && (currentPrices[cleanSym] == null ||
                BinanceCryptoCatalog.shouldRefreshMarketPrices(settings.value.binanceLastPriceSyncMillis))
        ) {
            refreshCryptoMarketPrices(force = true, showFeedback = false)
        }

        viewModelScope.launch {
            _toastEvent.emit(
                if (quantity > 0.0) {
                    if (isAr) "تم حفظ رصيد $cleanSym في محفظة بينانس ✅"
                    else "Saved $cleanSym holding to Binance Wallet ✅"
                } else {
                    if (isAr) "تمت إزالة $cleanSym من المحفظة"
                    else "Removed $cleanSym from Binance Wallet"
                }
            )
        }
    }

    fun removeCryptoHoldingById(holdingId: String) {
        if (holdingId.isBlank()) return
        val isAr = settings.value.language == "ar"
        var removedSymbol: String? = null

        prefsManager.updateSettings(commitSync = true) { current ->
            val currentList = BinanceCryptoCodec.parseHoldings(current.binanceHoldingsJson)
            val target = currentList.firstOrNull { it.id == holdingId }
            removedSymbol = target?.symbol
            val filtered = currentList.filterNot { it.id == holdingId }
            current.copy(binanceHoldingsJson = BinanceCryptoCodec.encodeHoldings(filtered))
        }

        val symLabel = removedSymbol ?: ""
        if (symLabel.isNotBlank()) {
            viewModelScope.launch {
                _toastEvent.emit(
                    if (isAr) "تمت إزالة $symLabel من المحفظة"
                    else "Removed $symLabel from Binance Wallet"
                )
            }
        }
    }

    fun convertCryptoHoldingToUsdt(
        holdingId: String,
        convertQuantity: Double,
        targetStablecoin: String = "USDT"
    ) {
        if (holdingId.isBlank() || !convertQuantity.isFinite() || convertQuantity <= 0.0) return
        val targetSym = targetStablecoin.trim().uppercase(Locale.US).let {
            if (it == "USDC") "USDC" else "USDT"
        }
        val isAr = settings.value.language == "ar"
        val currentPrices = BinanceCryptoCodec.parsePrices(settings.value.binancePricesJson)
        val currentList = BinanceCryptoCodec.parseHoldings(settings.value.binanceHoldingsJson)
        val sourceEntry = currentList.firstOrNull { it.id == holdingId } ?: return
        val sourceSym = sourceEntry.symbol.trim().uppercase(Locale.US)
        if (sourceSym == targetSym) return

        val unitPriceUsd = when {
            sourceSym == "USDT" || sourceSym == "USDC" -> currentPrices[sourceSym]?.priceUsd ?: 1.0
            else -> currentPrices[sourceSym]?.priceUsd ?: 0.0
        }
        val targetPriceUsd = (currentPrices[targetSym]?.priceUsd ?: 1.0).takeIf { it > 0.0 } ?: 1.0
        if (unitPriceUsd <= 0.0 || !unitPriceUsd.isFinite()) {
            viewModelScope.launch {
                _toastEvent.emit(
                    if (isAr) "يرجى تحديث السعر اللحظي لـ $sourceSym قبل التحويل"
                    else "Please sync live $sourceSym price before converting"
                )
            }
            return
        }

        val actualConvertQty = convertQuantity.coerceAtMost(sourceEntry.quantity)
        val targetReceived = (actualConvertQty * unitPriceUsd) / targetPriceUsd
        if (actualConvertQty <= 0.0 || targetReceived <= 0.0 || !targetReceived.isFinite()) return

        val now = System.currentTimeMillis()
        var convertedFully = false

        prefsManager.updateSettings(commitSync = true) { current ->
            val mutable = BinanceCryptoCodec.parseHoldings(current.binanceHoldingsJson).toMutableList()
            val srcIdx = mutable.indexOfFirst { it.id == holdingId }
            if (srcIdx < 0) return@updateSettings current
            val latestSource = mutable[srcIdx]
            val clampedQty = actualConvertQty.coerceAtMost(latestSource.quantity)
            val remainingQty = latestSource.quantity - clampedQty

            if (remainingQty <= 1e-9 || remainingQty <= latestSource.quantity * 1e-7) {
                mutable.removeAt(srcIdx)
                convertedFully = true
            } else {
                mutable[srcIdx] = latestSource.copy(
                    quantity = remainingQty,
                    updatedAtMillis = now
                )
            }

            // Credit target stablecoin (USDT/USDC) received into existing general holding or create a new entry
            val generalTargetIdx = mutable.indexOfFirst {
                it.symbol.equals(targetSym, ignoreCase = true) && it.note.isBlank()
            }
            val targetIdx = if (generalTargetIdx >= 0) {
                generalTargetIdx
            } else {
                mutable.indexOfFirst { it.symbol.equals(targetSym, ignoreCase = true) }
            }

            if (targetIdx >= 0) {
                val existingTarget = mutable[targetIdx]
                mutable[targetIdx] = existingTarget.copy(
                    quantity = existingTarget.quantity + targetReceived,
                    updatedAtMillis = now
                )
            } else {
                mutable.add(
                    0,
                    CryptoHoldingEntry(
                        id = java.util.UUID.randomUUID().toString(),
                        symbol = targetSym,
                        quantity = targetReceived,
                        updatedAtMillis = now,
                        note = ""
                    )
                )
            }

            current.copy(binanceHoldingsJson = BinanceCryptoCodec.encodeHoldings(mutable))
        }

        val qtyLabel = String.format(Locale.US, "%.4f", actualConvertQty).trimEnd('0').trimEnd('.')
        val receivedLabel = String.format(Locale.US, "%,.2f", targetReceived)
        viewModelScope.launch {
            _toastEvent.emit(
                if (isAr) {
                    if (convertedFully) "تم تحويل كامل رصيد $sourceSym ($qtyLabel) إلى $receivedLabel $targetSym ✅"
                    else "تم تحويل $qtyLabel $sourceSym إلى $receivedLabel $targetSym ✅"
                } else {
                    if (convertedFully) "Converted all $qtyLabel $sourceSym to $receivedLabel $targetSym ✅"
                    else "Converted $qtyLabel $sourceSym to $receivedLabel $targetSym ✅"
                }
            )
        }
    }

    // ==================== Square Market (Gold Karats + Bank/Parallel FX, Hourly) ====================

    fun refreshSquareMarketData(force: Boolean = false, showFeedback: Boolean = false) {
        if (_isRefreshingSquareMarket.value) return
        val currentSettings = settings.value
        val lastSync = currentSettings.squareLastPriceSyncMillis
        val syncIntervalMinutes = currentSettings.squareSyncIntervalMinutes.coerceIn(0, 1440)
        val cachedSnapshot = SquareMarketCodec.parseSnapshot(currentSettings.squareMarketSnapshotJson)
        val hasCurrentVersionCache = cachedSnapshot != null && cachedSnapshot.version >= SQUARE_SNAPSHOT_VERSION
        if (!force && hasCurrentVersionCache && syncIntervalMinutes <= 0) {
            return
        }
        val needsDailyRollover = SquareMarketCatalog.needsDailyRollover(
            storedBaselineJson = currentSettings.squareDailyBaselineJson
        )
        if (!force && hasCurrentVersionCache && !needsDailyRollover && !SquareMarketCatalog.shouldRefresh(
                lastSyncMillis = lastSync,
                intervalMinutes = syncIntervalMinutes
            )
        ) {
            return
        }

        val enabledSourceIds = SquareMarketCodec.parseEnabledSourceIds(currentSettings.squareEnabledSourceIdsJson)

        viewModelScope.launch {
            _isRefreshingSquareMarket.value = true
            _squareMarketError.value = null
            val result = SquareMarketFetcher.fetchLiveSnapshot(enabledSourceIds)
            _isRefreshingSquareMarket.value = false

            val isAr = settings.value.language == "ar"
            result.onSuccess { rawSnapshot ->
                val now = rawSnapshot.updatedAtMillis
                withContext(Dispatchers.IO) {
                    prefsManager.updateSettings { current ->
                        val (comparedSnapshot, nextBaselineJson) = SquareMarketCatalog.apply24hPriceComparison(
                            fetched = rawSnapshot,
                            storedBaselineJson = current.squareDailyBaselineJson,
                            nowMillis = now
                        )
                        val encoded = SquareMarketCodec.encodeSnapshot(comparedSnapshot)
                        if (encoded.isNotBlank()) {
                            current.copy(
                                squareMarketSnapshotJson = encoded,
                                squareDailyBaselineJson = nextBaselineJson,
                                squareLastPriceSyncMillis = now
                            )
                        } else {
                            current
                        }
                    }
                }
                if (showFeedback) {
                    _toastEvent.emit(
                        if (isAr) "تم تحديث أسعار الذهب والعملة الصعبة ✅"
                        else "Square gold & currency rates updated ✅"
                    )
                }
            }.onFailure {
                val msg = if (isAr) {
                    "تعذر تحديث أسعار الذهب والعملة حالياً"
                } else {
                    "Unable to fetch live Square market rates"
                }
                _squareMarketError.value = msg
                if (showFeedback) {
                    _toastEvent.emit(msg)
                }
            }
        }
    }

    fun updateSquareSyncIntervalMinutes(minutes: Int) {
        val safeMinutes = minutes.coerceIn(0, 1440)
        prefsManager.updateSettings(commitSync = true) { current ->
            current.copy(squareSyncIntervalMinutes = safeMinutes)
        }
        val isAr = settings.value.language == "ar"
        viewModelScope.launch {
            val label = when {
                safeMinutes <= 0 -> if (isAr) "يدوي فقط" else "Manual only"
                safeMinutes < 60 -> if (isAr) "كل $safeMinutes دقيقة" else "Every $safeMinutes min"
                else -> {
                    val hours = safeMinutes / 60
                    if (isAr) "كل $hours ساعة" else "Every ${hours}h"
                }
            }
            _toastEvent.emit(
                if (isAr) "تم حفظ وقت مزامنة سكوار: $label ⏱️"
                else "Square sync interval saved: $label ⏱️"
            )
        }
    }

    fun toggleSquarePinnedId(tickerId: String) {
        val cleanId = tickerId.trim()
        if (cleanId.isEmpty()) return
        prefsManager.updateSettings(commitSync = true) { current ->
            val currentPins = SquareMarketCodec.parsePinnedIds(current.squarePinnedIdsJson).toMutableSet()
            if (!currentPins.add(cleanId)) {
                currentPins.remove(cleanId)
            }
            current.copy(squarePinnedIdsJson = SquareMarketCodec.encodePinnedIds(currentPins))
        }
        triggerRealtimeCloudSync()
    }

    fun updateSquareEnabledSourceIds(sourceIds: Set<String>) {
        val cleanIds = sourceIds.filter { it in SquareMarketCatalog.ALL_SOURCE_IDS }.toSet()
        if (cleanIds.isEmpty()) return
        val encoded = SquareMarketCodec.encodeEnabledSourceIds(cleanIds)
        prefsManager.updateSettings(commitSync = true) { current ->
            current.copy(squareEnabledSourceIdsJson = encoded)
        }
        val isAr = settings.value.language == "ar"
        viewModelScope.launch {
            _toastEvent.emit(
                if (isAr) "تم اعتماد ${cleanIds.size} موقع لتحديث الأسعار ✓"
                else "Saved ${cleanIds.size} price update websites ✓"
            )
        }
        refreshSquareMarketData(force = true, showFeedback = false)
    }

    // ==================== Assets & Saving (Gold via Square + Crypto via Binance) ====================

    fun setIncludeAssetsInSavingsTotal(enabled: Boolean) {
        val isAr = settings.value.language == "ar"
        prefsManager.updateSettings(commitSync = true) { current ->
            current.copy(includeAssetsInSavingsTotal = enabled)
        }
        if (enabled) {
            syncAssetsMarketPrices(force = false, showFeedback = false)
        }
        viewModelScope.launch {
            _toastEvent.emit(
                if (enabled) {
                    if (isAr) "تم دمج الأصول (الذهب والعملات الرقمية) مع إجمالي المدخرات ✓"
                    else "Combined Gold & Crypto assets into Total Reserved Savings ✓"
                } else {
                    if (isAr) "عرض الرصيد النقدي المدّخر فقط"
                    else "Showing Cash Savings balance only"
                }
            )
        }
    }

    fun syncAssetsMarketPrices(force: Boolean = true, showFeedback: Boolean = true) {
        refreshSquareMarketData(force = force, showFeedback = showFeedback)
        refreshCryptoMarketPrices(force = force, showFeedback = false)
    }

    /**
     * Triggered every time the user enters the Assets & Saving screen:
     * forces a fresh background sync across Square (Gold + FX), Binance Crypto,
     * BaridiMob / ALG Poste SMS Inbox, Salary Scheduler, Auto-Pay Debts, and App Updates.
     */
    fun syncEverythingOnAssetsSavingEnter(context: Context = getApplication()) {
        refreshSquareMarketData(force = true, showFeedback = false)
        refreshCryptoMarketPrices(force = true, showFeedback = false)
        if (AlgPosteSmsInboxScanner.hasSmsPermissions(context)) {
            if (settings.value.baridiMobSmsSyncEnabled) {
                scanAlgPosteSmsInbox(context = context, showFeedback = false)
            } else {
                refreshCurrentBalanceOnlyFromInbox(context = context, showFeedback = false)
            }
        }
        viewModelScope.launch {
            checkAndApplySalaryScheduler(force = false)
            checkAndExecuteAutoPayDebts()
        }
        checkForUpdates(manual = false)
    }

    fun upsertGoldHolding(
        karat: Int,
        grams: Double,
        label: String = "",
        existingId: String? = null
    ) {
        if (grams <= 0.0 || !grams.isFinite()) return
        val allowedKarats = SquareMarketCatalog.karats.map { it.first }.toSet()
        val safeKarat = if (karat in allowedKarats) karat else 18
        val cleanLabel = label.trim()
        val now = System.currentTimeMillis()
        val isAr = settings.value.language == "ar"

        prefsManager.updateSettings(commitSync = true) { current ->
            val existingList = GoldAssetCodec.parseHoldings(current.goldAssetHoldingsJson)
            val updatedList = if (!existingId.isNullOrBlank() && existingList.any { it.id == existingId }) {
                existingList.map { item ->
                    if (item.id == existingId) {
                        item.copy(
                            karat = safeKarat,
                            grams = grams,
                            label = cleanLabel,
                            updatedAtMillis = now
                        )
                    } else item
                }
            } else {
                listOf(
                    GoldAssetHolding(
                        karat = safeKarat,
                        grams = grams,
                        label = cleanLabel,
                        updatedAtMillis = now
                    )
                ) + existingList
            }
            current.copy(goldAssetHoldingsJson = GoldAssetCodec.encodeHoldings(updatedList))
        }

        if (squareSnapshot.value == null || SquareMarketCatalog.shouldRefresh(
                lastSyncMillis = settings.value.squareLastPriceSyncMillis,
                intervalMinutes = settings.value.squareSyncIntervalMinutes
            )
        ) {
            refreshSquareMarketData(force = true, showFeedback = false)
        }

        viewModelScope.launch {
            val formattedGrams = String.format(java.util.Locale.US, "%.2f", grams).trimEnd('0').trimEnd('.')
            _toastEvent.emit(
                if (isAr) "تم حفظ $formattedGrams غ ذهب عيار $safeKarat وتحديث التقييم ✓"
                else "Saved ${formattedGrams}g of ${safeKarat}K gold ✓"
            )
        }
    }

    fun removeGoldHolding(id: String) {
        if (id.isBlank()) return
        val isAr = settings.value.language == "ar"
        prefsManager.updateSettings(commitSync = true) { current ->
            val filtered = GoldAssetCodec.parseHoldings(current.goldAssetHoldingsJson)
                .filterNot { it.id == id }
            current.copy(goldAssetHoldingsJson = GoldAssetCodec.encodeHoldings(filtered))
        }
        viewModelScope.launch {
            _toastEvent.emit(
                if (isAr) "تمت إزالة سجل الذهب"
                else "Gold entry removed"
            )
        }
    }

    private fun runTelemetryBootstrapForUser() {
        val repo = developerTelemetryRepository ?: return
        val expectedUid = firebaseAuth?.currentUser?.uid ?: return
        _developerConsoleState.value = _developerConsoleState.value.copy(isCheckingAccess = true)
        viewModelScope.launch(Dispatchers.IO) {
            repo.registerUserPresence(APP_VERSION, getApplication())
            DeveloperTelemetryManager.flushQueuedReportsIfSignedIn(getApplication(), repo)
            val verifiedEmail = repo.checkAndBootstrapDeveloperAccess()
            if (firebaseAuth?.currentUser?.uid != expectedUid) return@launch
            if (verifiedEmail != null) {
                _developerConsoleState.value = _developerConsoleState.value.copy(
                    isCheckingAccess = false,
                    isDeveloper = true,
                    developerEmail = verifiedEmail,
                    errorMessage = null
                )
            } else {
                _developerConsoleState.value = DeveloperConsoleUiState(
                    isCheckingAccess = false,
                    isDeveloper = false
                )
            }
        }
    }

    fun refreshDeveloperConsole() {
        val repo = developerTelemetryRepository ?: return
        if (!_developerConsoleState.value.isDeveloper) return
        val isAr = settings.value.language == "ar"
        _developerConsoleState.value = _developerConsoleState.value.copy(
            isLoadingConsole = true,
            errorMessage = null
        )
        viewModelScope.launch(Dispatchers.IO) {
            val verifiedEmail = repo.checkAndBootstrapDeveloperAccess()
            if (verifiedEmail == null) {
                _developerConsoleState.value = DeveloperConsoleUiState(
                    isDeveloper = false,
                    isLoadingConsole = false
                )
                return@launch
            }
            val statsRes = repo.fetchDeveloperStats()
            val reportsRes = repo.fetchErrorReports(limit = 50L)
            val failure = statsRes.exceptionOrNull() ?: reportsRes.exceptionOrNull()
            _developerConsoleState.value = _developerConsoleState.value.copy(
                isDeveloper = true,
                developerEmail = verifiedEmail,
                isLoadingConsole = false,
                stats = statsRes.getOrDefault(_developerConsoleState.value.stats),
                reports = reportsRes.getOrDefault(_developerConsoleState.value.reports),
                errorMessage = failure?.let {
                    if (isAr) "تعذّر تحديث بيانات وحدة المطور. تحقق من الاتصال."
                    else "Could not refresh developer console data. Check your connection."
                }
            )
        }
    }

    fun setErrorReportStatus(reportId: String, status: ErrorReportStatus) {
        val repo = developerTelemetryRepository ?: return
        if (!_developerConsoleState.value.isDeveloper) return
        val isAr = settings.value.language == "ar"
        viewModelScope.launch(Dispatchers.IO) {
            val result = repo.updateReportStatus(reportId, status)
            if (result.isSuccess) {
                val current = _developerConsoleState.value
                val previous = current.reports.firstOrNull { it.id == reportId }
                val updatedList = current.reports.map { item ->
                    if (item.id == reportId) item.copy(status = status.wireValue) else item
                }
                val updatedStats = if (previous != null && previous.parsedStatus != status) {
                    val deltaResolved = if (status == ErrorReportStatus.RESOLVED) 1L else -1L
                    current.stats.copy(
                        openErrorsCount = (current.stats.openErrorsCount - deltaResolved).coerceAtLeast(0L),
                        resolvedErrorsCount = (current.stats.resolvedErrorsCount + deltaResolved).coerceAtLeast(0L)
                    )
                } else {
                    current.stats
                }
                _developerConsoleState.value = current.copy(
                    reports = updatedList,
                    stats = updatedStats
                )
            } else {
                _toastEvent.emit(
                    if (isAr) "تعذّر تحديث حالة التقرير" else "Could not update report status"
                )
            }
        }
    }

    fun deleteErrorReport(reportId: String) {
        val repo = developerTelemetryRepository ?: return
        if (!_developerConsoleState.value.isDeveloper) return
        val isAr = settings.value.language == "ar"
        viewModelScope.launch(Dispatchers.IO) {
            val result = repo.deleteErrorReport(reportId)
            if (result.isSuccess) {
                val current = _developerConsoleState.value
                val removed = current.reports.firstOrNull { it.id == reportId }
                val updatedStats = if (removed != null) {
                    if (removed.isResolved) {
                        current.stats.copy(resolvedErrorsCount = (current.stats.resolvedErrorsCount - 1L).coerceAtLeast(0L))
                    } else {
                        current.stats.copy(openErrorsCount = (current.stats.openErrorsCount - 1L).coerceAtLeast(0L))
                    }
                } else {
                    current.stats
                }
                _developerConsoleState.value = current.copy(
                    reports = current.reports.filterNot { it.id == reportId },
                    stats = updatedStats
                )
                _toastEvent.emit(if (isAr) "تم حذف التقرير" else "Report deleted")
            } else {
                _toastEvent.emit(if (isAr) "تعذّر حذف التقرير" else "Could not delete report")
            }
        }
    }

    fun clearResolvedErrorReports() {
        val repo = developerTelemetryRepository ?: return
        if (!_developerConsoleState.value.isDeveloper) return
        val resolvedIds = _developerConsoleState.value.reports.filter { it.isResolved }.map { it.id }
        if (resolvedIds.isEmpty()) return
        val isAr = settings.value.language == "ar"
        viewModelScope.launch(Dispatchers.IO) {
            val result = repo.deleteResolvedReports(resolvedIds)
            if (result.isSuccess) {
                val current = _developerConsoleState.value
                val removedSet = resolvedIds.toSet()
                _developerConsoleState.value = current.copy(
                    reports = current.reports.filterNot { it.id in removedSet },
                    stats = current.stats.copy(
                        resolvedErrorsCount = (current.stats.resolvedErrorsCount - removedSet.size.toLong()).coerceAtLeast(0L)
                    )
                )
                _toastEvent.emit(
                    if (isAr) "تم مسح التقارير المحلولة" else "Cleared resolved reports"
                )
            } else {
                _toastEvent.emit(
                    if (isAr) "تعذّر مسح التقارير" else "Could not clear reports"
                )
            }
        }
    }

    fun updateDeveloperEmail(newEmail: String, confirmEmail: String) {
        val repo = developerTelemetryRepository ?: return
        if (!_developerConsoleState.value.isDeveloper) return
        val isAr = settings.value.language == "ar"
        val normalizedNew = ErrorSanitizer.normalizeEmail(newEmail)
        val normalizedConfirm = ErrorSanitizer.normalizeEmail(confirmEmail)
        if (!ErrorSanitizer.isValidEmail(normalizedNew) || normalizedNew != normalizedConfirm) {
            viewModelScope.launch {
                _toastEvent.emit(
                    if (isAr) "تأكد من صحة وتطابق البريدين" else "Please verify both emails match and are valid"
                )
            }
            return
        }
        _developerConsoleState.value = _developerConsoleState.value.copy(isUpdatingEmail = true)
        viewModelScope.launch(Dispatchers.IO) {
            val res = repo.updateDeveloperEmail(normalizedNew)
            if (res.isSuccess) {
                val prevToken = _developerConsoleState.value.emailTransferSuccessToken
                _developerConsoleState.value = DeveloperConsoleUiState(
                    isDeveloper = false,
                    developerEmail = "",
                    isUpdatingEmail = false,
                    emailTransferSuccessToken = prevToken + 1
                )
                _toastEvent.emit(
                    if (isAr) "تم نقل صلاحية المطور إلى $normalizedNew ✓"
                    else "Developer access transferred to $normalizedNew ✓"
                )
            } else {
                _developerConsoleState.value = _developerConsoleState.value.copy(isUpdatingEmail = false)
                _toastEvent.emit(
                    if (isAr) "تعذّر تحديث إيميل المطور" else "Could not update developer email"
                )
            }
        }
    }
}
