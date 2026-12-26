package com.example.cloud

import android.content.Context
import android.content.SharedPreferences
import com.example.data.CardHubOrder
import com.example.data.CcpAccountEntry
import com.example.data.HubVaultCodec
import com.example.data.UserSettings
import com.example.data.VaultKeyEntry
import com.example.security.VaultCryptoManager
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * UID-scoped AES-256-GCM encrypted pending sync cache for Cloud sessions.
 *
 * Ensures cards (PAN/CVC/metadata), vault passwords/keys, CCP postal accounts, and settings
 * added or edited while offline or prior to network flush survive app restarts and failed syncs,
 * without ever writing plaintext secrets or mixing records across accounts.
 */
object CloudPendingSyncCache {

    private const val PREFS_NAME = "vaultix_cloud_pending_v1"
    private const val KEY_PREFIX = "pending_envelope_"
    private const val APPEARANCE_DIRTY_PREFIX = "pending_appearance_dirty_"

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val settingsAdapter by lazy {
        moshi.adapter(UserSettings::class.java)
    }

    data class CloudSmsConfigSnapshot(
        val baridiMobSmsSyncEnabled: Boolean = false,
        val smsSyncBaselineTimestampMillis: Long = 0L,
        val language: String = "en",
        val processedSmsKeysJson: String = "[]"
    )

    data class CloudQueuedSmsItem(
        val sender: String,
        val body: String,
        val timestampMillis: Long
    )

    data class PendingCloudEnvelope(
        val settings: UserSettings,
        val dirtyFields: Set<String> = emptySet(),
        val deletedVaultKeyIds: Set<String> = emptySet(),
        val deletedCcpIds: Set<String> = emptySet()
    )

    private data class StoredPendingPayload(
        val settings: UserSettings? = null,
        val dirtyFields: List<String> = emptyList(),
        val deletedVaultKeyIds: List<String> = emptyList(),
        val deletedCcpIds: List<String> = emptyList()
    )

    private val storedPayloadAdapter by lazy {
        moshi.adapter(StoredPendingPayload::class.java)
    }

    private val smsConfigAdapter by lazy {
        moshi.adapter(CloudSmsConfigSnapshot::class.java)
    }

    private val smsQueueAdapter by lazy {
        val listType = Types.newParameterizedType(List::class.java, CloudQueuedSmsItem::class.java)
        moshi.adapter<List<CloudQueuedSmsItem>>(listType)
    }

    private const val SMS_CFG_PREFIX = "cloud_sms_cfg_"
    private const val SMS_QUEUE_PREFIX = "cloud_sms_queue_"
    private const val MAX_CLOUD_QUEUED_SMS = 250

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    internal fun serializeSettings(settings: UserSettings): String =
        settingsAdapter.toJson(settings)

    internal fun deserializeSettings(json: String): UserSettings? {
        if (json.isBlank()) return null
        return runCatching { settingsAdapter.fromJson(json) }.getOrNull()
    }

    internal fun serializeEnvelope(envelope: PendingCloudEnvelope): String =
        storedPayloadAdapter.toJson(
            StoredPendingPayload(
                settings = envelope.settings,
                dirtyFields = envelope.dirtyFields.sorted(),
                deletedVaultKeyIds = envelope.deletedVaultKeyIds.sorted(),
                deletedCcpIds = envelope.deletedCcpIds.sorted()
            )
        )

    internal fun deserializeEnvelope(json: String): PendingCloudEnvelope? {
        if (json.isBlank()) return null
        val wrapped = runCatching { storedPayloadAdapter.fromJson(json) }.getOrNull()
        if (wrapped?.settings != null) {
            return PendingCloudEnvelope(
                settings = wrapped.settings,
                dirtyFields = wrapped.dirtyFields.toSet(),
                deletedVaultKeyIds = wrapped.deletedVaultKeyIds.toSet(),
                deletedCcpIds = wrapped.deletedCcpIds.toSet()
            )
        }
        val legacy = deserializeSettings(json) ?: return null
        return PendingCloudEnvelope(settings = legacy, dirtyFields = emptySet())
    }

    fun computeDeletedVaultKeyIds(prevJson: String, nextJson: String): Set<String> {
        if (prevJson == nextJson) return emptySet()
        val prevIds = HubVaultCodec.parseVaultKeys(prevJson).mapNotNull { it.id.takeIf(String::isNotBlank) }.toSet()
        if (prevIds.isEmpty()) return emptySet()
        val nextIds = HubVaultCodec.parseVaultKeys(nextJson).mapNotNull { it.id.takeIf(String::isNotBlank) }.toSet()
        return prevIds - nextIds
    }

    fun computeDeletedCcpIds(prevJson: String, nextJson: String): Set<String> {
        if (prevJson == nextJson) return emptySet()
        val prevIds = HubVaultCodec.parseCcpAccounts(prevJson).mapNotNull { it.id.takeIf(String::isNotBlank) }.toSet()
        if (prevIds.isEmpty()) return emptySet()
        val nextIds = HubVaultCodec.parseCcpAccounts(nextJson).mapNotNull { it.id.takeIf(String::isNotBlank) }.toSet()
        return prevIds - nextIds
    }

    fun computeChangedSettingFields(prev: UserSettings, next: UserSettings): Set<String> {
        if (prev == next) return emptySet()
        val dirty = HashSet<String>(16)
        if (prev.salaryAmount != next.salaryAmount) dirty.add("salaryAmount")
        if (prev.salaryPayday != next.salaryPayday) dirty.add("salaryPayday")
        if (prev.salaryEmployer != next.salaryEmployer) dirty.add("salaryEmployer")
        if (prev.salaryAutoCredit != next.salaryAutoCredit) dirty.add("salaryAutoCredit")
        if (prev.lastCreditedMonthYear != next.lastCreditedMonthYear) dirty.add("lastCreditedMonthYear")
        if (prev.biometricEnabled != next.biometricEnabled) dirty.add("biometricEnabled")
        if (prev.autoLockTimeoutSeconds != next.autoLockTimeoutSeconds) dirty.add("autoLockTimeoutSeconds")
        if (prev.language != next.language) dirty.add("language")
        if (prev.themeMode != next.themeMode) dirty.add("themeMode")
        if (prev.designStyle != next.designStyle) dirty.add("designStyle")
        if (prev.lastBackupTimestamp != next.lastBackupTimestamp) dirty.add("lastBackupTimestamp")
        if (prev.stealthMode != next.stealthMode) dirty.add("stealthMode")
        if (prev.savingsWalletBalance != next.savingsWalletBalance) dirty.add("savingsWalletBalance")
        if (prev.savingsExternalBalance != next.savingsExternalBalance) dirty.add("savingsExternalBalance")
        if (prev.savingsGoalAmount != next.savingsGoalAmount) dirty.add("savingsGoalAmount")
        if (prev.savingsHistoryJson != next.savingsHistoryJson) dirty.add("savingsHistoryJson")
        if (prev.includeAssetsInSavingsTotal != next.includeAssetsInSavingsTotal) dirty.add("includeAssetsInSavingsTotal")
        if (prev.goldAssetHoldingsJson != next.goldAssetHoldingsJson) dirty.add("goldAssetHoldingsJson")
        if (prev.classicCardBankStyle != next.classicCardBankStyle) dirty.add("classicCardBankStyle")
        if (prev.classicCardHolderName != next.classicCardHolderName) dirty.add("classicCardHolderName")
        if (prev.classicCardNumber != next.classicCardNumber) dirty.add("classicCardNumber")
        if (prev.classicCardExpiry != next.classicCardExpiry) dirty.add("classicCardExpiry")
        if (prev.classicCardCvc != next.classicCardCvc) dirty.add("classicCardCvc")
        if (prev.breathingGlowEnabled != next.breathingGlowEnabled) dirty.add("breathingGlowEnabled")
        if (prev.screenshotProtectionEnabled != next.screenshotProtectionEnabled) dirty.add("screenshotProtectionEnabled")
        if (prev.vaultKeysJson != next.vaultKeysJson) dirty.add("vaultKeysJson")
        if (prev.ccpAccountsJson != next.ccpAccountsJson) dirty.add("ccpAccountsJson")
        if (prev.visaCardProvider != next.visaCardProvider) dirty.add("visaCardProvider")
        if (prev.visaCardHolderName != next.visaCardHolderName) dirty.add("visaCardHolderName")
        if (prev.visaCardNumber != next.visaCardNumber) dirty.add("visaCardNumber")
        if (prev.visaCardExpiry != next.visaCardExpiry) dirty.add("visaCardExpiry")
        if (prev.visaCardCvc != next.visaCardCvc) dirty.add("visaCardCvc")
        if (prev.visaCardBalance != next.visaCardBalance) dirty.add("visaCardBalance")
        if (prev.thirdCardEnabled != next.thirdCardEnabled) dirty.add("thirdCardEnabled")
        if (prev.thirdCardProvider != next.thirdCardProvider) dirty.add("thirdCardProvider")
        if (prev.thirdCardHolderName != next.thirdCardHolderName) dirty.add("thirdCardHolderName")
        if (prev.thirdCardNumber != next.thirdCardNumber) dirty.add("thirdCardNumber")
        if (prev.thirdCardExpiry != next.thirdCardExpiry) dirty.add("thirdCardExpiry")
        if (prev.thirdCardCvc != next.thirdCardCvc) dirty.add("thirdCardCvc")
        if (prev.thirdCardBalance != next.thirdCardBalance) dirty.add("thirdCardBalance")
        if (prev.binanceHoldingsJson != next.binanceHoldingsJson) dirty.add("binanceHoldingsJson")
        if (prev.binancePricesJson != next.binancePricesJson) dirty.add("binancePricesJson")
        if (prev.binanceLastPriceSyncMillis != next.binanceLastPriceSyncMillis) dirty.add("binanceLastPriceSyncMillis")
        if (prev.squareMarketSnapshotJson != next.squareMarketSnapshotJson) dirty.add("squareMarketSnapshotJson")
        if (prev.squareLastPriceSyncMillis != next.squareLastPriceSyncMillis) dirty.add("squareLastPriceSyncMillis")
        if (prev.squareDailyBaselineJson != next.squareDailyBaselineJson) dirty.add("squareDailyBaselineJson")
        if (prev.squarePinnedIdsJson != next.squarePinnedIdsJson) dirty.add("squarePinnedIdsJson")
        if (prev.squareSyncIntervalMinutes != next.squareSyncIntervalMinutes) dirty.add("squareSyncIntervalMinutes")
        if (prev.squareEnabledSourceIdsJson != next.squareEnabledSourceIdsJson) dirty.add("squareEnabledSourceIdsJson")
        if (prev.baridiMobSmsSyncEnabled != next.baridiMobSmsSyncEnabled) dirty.add("baridiMobSmsSyncEnabled")
        if (prev.pendingSmsSuggestionsJson != next.pendingSmsSuggestionsJson) dirty.add("pendingSmsSuggestionsJson")
        if (prev.processedSmsKeysJson != next.processedSmsKeysJson) dirty.add("processedSmsKeysJson")
        if (prev.smsSyncBaselineTimestampMillis != next.smsSyncBaselineTimestampMillis) dirty.add("smsSyncBaselineTimestampMillis")
        if (prev.latestSmsBalanceAmount != next.latestSmsBalanceAmount) dirty.add("latestSmsBalanceAmount")
        if (prev.latestSmsBalanceUpdatedAt != next.latestSmsBalanceUpdatedAt) dirty.add("latestSmsBalanceUpdatedAt")
        if (prev.latestSmsBalanceRawSnippet != next.latestSmsBalanceRawSnippet) dirty.add("latestSmsBalanceRawSnippet")
        if (prev.smsBalanceHistoryJson != next.smsBalanceHistoryJson) dirty.add("smsBalanceHistoryJson")
        if (prev.detectedSmsTaxesJson != next.detectedSmsTaxesJson) dirty.add("detectedSmsTaxesJson")
        if (prev.detectedFailedSmsTransactionsJson != next.detectedFailedSmsTransactionsJson) dirty.add("detectedFailedSmsTransactionsJson")
        if (prev.dismissedFailedSmsIdsJson != next.dismissedFailedSmsIdsJson) dirty.add("dismissedFailedSmsIdsJson")
        if (prev.autoAddTaxesEnabled != next.autoAddTaxesEnabled) dirty.add("autoAddTaxesEnabled")
        if (prev.autoAddTaxesBaselineMillis != next.autoAddTaxesBaselineMillis) dirty.add("autoAddTaxesBaselineMillis")
        if (prev.hasCompletedPermissionsOnboarding != next.hasCompletedPermissionsOnboarding) dirty.add("hasCompletedPermissionsOnboarding")
        if (prev.firstName != next.firstName) dirty.add("firstName")
        if (prev.lastName != next.lastName) dirty.add("lastName")
        if (prev.localUsername != next.localUsername) dirty.add("localUsername")
        if (prev.localWilayaCode != next.localWilayaCode) dirty.add("localWilayaCode")
        if (prev.localWilayaName != next.localWilayaName) dirty.add("localWilayaName")
        if (prev.localCommuneName != next.localCommuneName) dirty.add("localCommuneName")
        if (prev.cardHubOrderJson != next.cardHubOrderJson) dirty.add("cardHubOrderJson")
        if (prev.profileAvatarPath != next.profileAvatarPath) dirty.add("profileAvatarPath")
        if (prev.amoledBlackEnabled != next.amoledBlackEnabled) dirty.add("amoledBlackEnabled")
        if (prev.glassIntensity != next.glassIntensity) dirty.add("glassIntensity")
        if (prev.cornerStyle != next.cornerStyle) dirty.add("cornerStyle")
        if (prev.fontStylePreference != next.fontStylePreference) dirty.add("fontStylePreference")
        if (prev.tabularNumbersEnabled != next.tabularNumbersEnabled) dirty.add("tabularNumbersEnabled")
        if (prev.layoutDensity != next.layoutDensity) dirty.add("layoutDensity")
        if (prev.reduceMotionEnabled != next.reduceMotionEnabled) dirty.add("reduceMotionEnabled")
        if (prev.powerSavingModeEnabled != next.powerSavingModeEnabled) dirty.add("powerSavingModeEnabled")
        if (prev.hapticFeedbackEnabled != next.hapticFeedbackEnabled) dirty.add("hapticFeedbackEnabled")
        if (prev.stealthOnLaunch != next.stealthOnLaunch) dirty.add("stealthOnLaunch")
        if (prev.liquidGlassLabEnabled != next.liquidGlassLabEnabled) dirty.add("liquidGlassLabEnabled")
        if (kotlin.math.abs(prev.liquidGlassCornerRadiusDp - next.liquidGlassCornerRadiusDp) > 0.0001f) dirty.add("liquidGlassCornerRadiusDp")
        if (kotlin.math.abs(prev.liquidGlassBlurRadiusDp - next.liquidGlassBlurRadiusDp) > 0.0001f) dirty.add("liquidGlassBlurRadiusDp")
        if (kotlin.math.abs(prev.liquidGlassRefractionStrength - next.liquidGlassRefractionStrength) > 0.0001f) dirty.add("liquidGlassRefractionStrength")
        if (kotlin.math.abs(prev.liquidGlassEdgeFalloff - next.liquidGlassEdgeFalloff) > 0.0001f) dirty.add("liquidGlassEdgeFalloff")
        if (kotlin.math.abs(prev.liquidGlassLensZoom - next.liquidGlassLensZoom) > 0.0001f) dirty.add("liquidGlassLensZoom")
        if (kotlin.math.abs(prev.liquidGlassRefractionCurve - next.liquidGlassRefractionCurve) > 0.0001f) dirty.add("liquidGlassRefractionCurve")
        if (kotlin.math.abs(prev.liquidGlassChromaticDispersion - next.liquidGlassChromaticDispersion) > 0.0001f) dirty.add("liquidGlassChromaticDispersion")
        if (kotlin.math.abs(prev.liquidGlassSpecularStrength - next.liquidGlassSpecularStrength) > 0.0001f) dirty.add("liquidGlassSpecularStrength")
        if (kotlin.math.abs(prev.liquidGlassTintAlpha - next.liquidGlassTintAlpha) > 0.0001f) dirty.add("liquidGlassTintAlpha")
        if (kotlin.math.abs(prev.liquidGlassAccentGlowAlpha - next.liquidGlassAccentGlowAlpha) > 0.0001f) dirty.add("liquidGlassAccentGlowAlpha")
        return dirty
    }

    fun hasPendingAppearanceDirty(context: Context, uid: String): Boolean {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) return false
        return prefs(context).getBoolean("$APPEARANCE_DIRTY_PREFIX$cleanUid", false)
    }

    @Synchronized
    fun savePending(
        context: Context,
        uid: String,
        settings: UserSettings,
        markAppearanceDirty: Boolean = false,
        commitSync: Boolean = false,
        dirtyFields: Set<String> = emptySet(),
        deletedVaultKeyIds: Set<String> = emptySet(),
        deletedCcpIds: Set<String> = emptySet()
    ) {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) return
        runCatching {
            val existing = loadPendingWithDirtyFields(context, cleanUid)
            val existingDirty = existing?.dirtyFields.orEmpty()
            val mergedDirty = if (existingDirty.isEmpty()) dirtyFields else (existingDirty + dirtyFields)

            val currentKeyIds = HubVaultCodec.parseVaultKeys(settings.vaultKeysJson)
                .mapNotNull { it.id.takeIf(String::isNotBlank) }.toSet()
            val currentCcpIds = HubVaultCodec.parseCcpAccounts(settings.ccpAccountsJson)
                .mapNotNull { it.id.takeIf(String::isNotBlank) }.toSet()

            val mergedDeletedKeys = (existing?.deletedVaultKeyIds.orEmpty() + deletedVaultKeyIds) - currentKeyIds
            val mergedDeletedCcps = (existing?.deletedCcpIds.orEmpty() + deletedCcpIds) - currentCcpIds

            val plainJson = serializeEnvelope(
                PendingCloudEnvelope(
                    settings = settings,
                    dirtyFields = mergedDirty,
                    deletedVaultKeyIds = mergedDeletedKeys,
                    deletedCcpIds = mergedDeletedCcps
                )
            )
            val encrypted = VaultCryptoManager.encryptCloudVaultSecrets(plainJson, cleanUid)
            val editor = prefs(context).edit().putString("$KEY_PREFIX$cleanUid", encrypted)
            if (markAppearanceDirty) {
                editor.putBoolean("$APPEARANCE_DIRTY_PREFIX$cleanUid", true)
            }
            if (commitSync) {
                editor.commit()
            } else {
                editor.apply()
            }
        }
    }

    fun loadPendingWithDirtyFields(context: Context, uid: String): PendingCloudEnvelope? {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) return null
        val envelope = prefs(context).getString("$KEY_PREFIX$cleanUid", null)
            ?.takeIf { it.isNotBlank() && VaultCryptoManager.isCloudSecretsEnvelope(it) }
            ?: return null
        val plainJson = VaultCryptoManager.decryptCloudVaultSecrets(envelope, cleanUid) ?: return null
        return deserializeEnvelope(plainJson)
    }

    fun loadPending(context: Context, uid: String): UserSettings? =
        loadPendingWithDirtyFields(context, uid)?.settings

    @Synchronized
    fun clear(context: Context, uid: String) {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) return
        prefs(context).edit()
            .remove("$KEY_PREFIX$cleanUid")
            .remove("$APPEARANCE_DIRTY_PREFIX$cleanUid")
            .commit()
    }

    fun saveCloudSmsConfig(
        context: Context,
        uid: String,
        baridiMobSmsSyncEnabled: Boolean,
        smsSyncBaselineTimestampMillis: Long,
        language: String,
        processedSmsKeysJson: String = "[]"
    ) {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) return
        runCatching {
            val json = smsConfigAdapter.toJson(
                CloudSmsConfigSnapshot(
                    baridiMobSmsSyncEnabled = baridiMobSmsSyncEnabled,
                    smsSyncBaselineTimestampMillis = smsSyncBaselineTimestampMillis,
                    language = language,
                    processedSmsKeysJson = processedSmsKeysJson
                )
            )
            val encrypted = VaultCryptoManager.encryptCloudVaultSecrets(json, cleanUid)
            prefs(context).edit().putString("$SMS_CFG_PREFIX$cleanUid", encrypted).commit()
        }
    }

    fun loadCloudSmsConfig(context: Context, uid: String): CloudSmsConfigSnapshot? {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) return null
        val envelope = prefs(context).getString("$SMS_CFG_PREFIX$cleanUid", null)
            ?.takeIf { it.isNotBlank() && VaultCryptoManager.isCloudSecretsEnvelope(it) }
            ?: return null
        val plainJson = VaultCryptoManager.decryptCloudVaultSecrets(envelope, cleanUid) ?: return null
        return runCatching { smsConfigAdapter.fromJson(plainJson) }.getOrNull()
    }

    @Synchronized
    fun appendCloudQueuedSms(
        context: Context,
        uid: String,
        newItems: List<CloudQueuedSmsItem>
    ) {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty() || newItems.isEmpty()) return
        runCatching {
            val existing = loadCloudQueuedSmsLocked(context, cleanUid)
            val merged = (existing + newItems)
                .distinctBy { "${it.sender.trim()}|${it.timestampMillis}|${it.body.trim()}" }
                .takeLast(MAX_CLOUD_QUEUED_SMS)
            val json = smsQueueAdapter.toJson(merged)
            val encrypted = VaultCryptoManager.encryptCloudVaultSecrets(json, cleanUid)
            prefs(context).edit().putString("$SMS_QUEUE_PREFIX$cleanUid", encrypted).commit()
        }
    }

    @Synchronized
    fun drainCloudQueuedSms(context: Context, uid: String): List<CloudQueuedSmsItem> {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) return emptyList()
        val items = loadCloudQueuedSmsLocked(context, cleanUid)
        if (items.isNotEmpty()) {
            prefs(context).edit().remove("$SMS_QUEUE_PREFIX$cleanUid").commit()
        }
        return items
    }

    private fun loadCloudQueuedSmsLocked(context: Context, cleanUid: String): List<CloudQueuedSmsItem> {
        val envelope = prefs(context).getString("$SMS_QUEUE_PREFIX$cleanUid", null)
            ?.takeIf { it.isNotBlank() && VaultCryptoManager.isCloudSecretsEnvelope(it) }
            ?: return emptyList()
        val plainJson = VaultCryptoManager.decryptCloudVaultSecrets(envelope, cleanUid) ?: return emptyList()
        return runCatching { smsQueueAdapter.fromJson(plainJson) }.getOrNull().orEmpty()
    }

    fun clearCloudSmsStorage(context: Context, uid: String) {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) return
        prefs(context).edit()
            .remove("$SMS_CFG_PREFIX$cleanUid")
            .remove("$SMS_QUEUE_PREFIX$cleanUid")
            .commit()
    }

    private fun isDefaultCardHolder(name: String): Boolean {
        val trimmed = name.trim()
        return trimmed.isEmpty() || trimmed.equals("CARDHOLDER", ignoreCase = true)
    }

    internal fun mergeVaultKeysJson(
        cloudJson: String,
        localJson: String,
        deletedIds: Set<String> = emptySet()
    ): String {
        val cloudList = HubVaultCodec.parseVaultKeys(cloudJson).filterNot { it.id in deletedIds }
        val localList = HubVaultCodec.parseVaultKeys(localJson)
        if (localList.isEmpty()) return if (cloudList.isEmpty()) "[]" else HubVaultCodec.encodeVaultKeys(cloudList)
        if (cloudList.isEmpty()) return HubVaultCodec.encodeVaultKeys(localList)

        val mergedById = LinkedHashMap<String, VaultKeyEntry>(cloudList.size + localList.size)
        val seenContent = HashSet<String>(cloudList.size + localList.size)

        fun contentSig(entry: VaultKeyEntry): String =
            "${entry.label.trim().lowercase()}|${entry.username.trim().lowercase()}|${entry.secretValue.trim()}"

        for (entry in cloudList) {
            mergedById[entry.id] = entry
            seenContent.add(contentSig(entry))
        }
        for (entry in localList) {
            val sig = contentSig(entry)
            if (mergedById.containsKey(entry.id)) {
                mergedById[entry.id] = entry
                seenContent.add(sig)
            } else if (seenContent.add(sig)) {
                mergedById[entry.id] = entry
            }
        }
        return HubVaultCodec.encodeVaultKeys(mergedById.values.toList())
    }

    internal fun mergeCcpAccountsJson(
        cloudJson: String,
        localJson: String,
        deletedIds: Set<String> = emptySet()
    ): String {
        val cloudList = HubVaultCodec.parseCcpAccounts(cloudJson).filterNot { it.id in deletedIds }
        val localList = HubVaultCodec.parseCcpAccounts(localJson)
        if (localList.isEmpty()) return if (cloudList.isEmpty()) "[]" else HubVaultCodec.encodeCcpAccounts(cloudList)
        if (cloudList.isEmpty()) return HubVaultCodec.encodeCcpAccounts(localList)

        val mergedById = LinkedHashMap<String, CcpAccountEntry>(cloudList.size + localList.size)
        val seenContent = HashSet<String>(cloudList.size + localList.size)

        fun contentSig(entry: CcpAccountEntry): String =
            "${entry.holderName.trim().lowercase()}|${entry.ccpNumber.trim()}|${entry.ripFull.trim()}"

        for (entry in cloudList) {
            mergedById[entry.id] = entry
            seenContent.add(contentSig(entry))
        }
        for (entry in localList) {
            val sig = contentSig(entry)
            if (mergedById.containsKey(entry.id)) {
                mergedById[entry.id] = entry
                seenContent.add(sig)
            } else if (seenContent.add(sig) && mergedById.size < HubVaultCodec.MAX_CCP_PROFILES) {
                mergedById[entry.id] = entry
            }
        }
        return HubVaultCodec.encodeCcpAccounts(mergedById.values.toList())
    }

    /**
     * Merges unsynced offline/local [localPending] edits cleanly onto a freshly pulled [cloud] state
     * so neither remote cloud secrets nor offline-created cards, passwords, CCP accounts, or
     * Liquid Glass Lab / appearance settings are lost.
     */
    fun mergeCloudAndLocalSettings(
        cloud: UserSettings,
        localPending: UserSettings,
        preferLocalAppearance: Boolean = false,
        dirtyFields: Set<String> = emptySet(),
        deletedVaultKeyIds: Set<String> = emptySet(),
        deletedCcpIds: Set<String> = emptySet()
    ): UserSettings {
        val mergedClassicHolder = if ("classicCardHolderName" in dirtyFields || !isDefaultCardHolder(localPending.classicCardHolderName)) {
            localPending.classicCardHolderName
        } else {
            cloud.classicCardHolderName
        }
        val mergedVisaHolder = if ("visaCardHolderName" in dirtyFields || !isDefaultCardHolder(localPending.visaCardHolderName)) {
            localPending.visaCardHolderName
        } else {
            cloud.visaCardHolderName
        }
        val mergedThirdHolder = if ("thirdCardHolderName" in dirtyFields || !isDefaultCardHolder(localPending.thirdCardHolderName)) {
            localPending.thirdCardHolderName
        } else {
            cloud.thirdCardHolderName
        }

        val mergedVaultKeys = mergeVaultKeysJson(
            cloudJson = cloud.vaultKeysJson,
            localJson = localPending.vaultKeysJson,
            deletedIds = deletedVaultKeyIds
        )
        val mergedCcpAccounts = mergeCcpAccountsJson(
            cloudJson = cloud.ccpAccountsJson,
            localJson = localPending.ccpAccountsJson,
            deletedIds = deletedCcpIds
        )

        val defaultPrefs = UserSettings()
        fun pickString(fieldKey: String, cloudVal: String, localVal: String, defaultVal: String): String =
            if (preferLocalAppearance || fieldKey in dirtyFields || (localVal.isNotBlank() && localVal != defaultVal)) localVal else cloudVal
        fun pickBool(fieldKey: String, cloudVal: Boolean, localVal: Boolean, defaultVal: Boolean): Boolean =
            if (preferLocalAppearance || fieldKey in dirtyFields || localVal != defaultVal) localVal else cloudVal
        fun pickFloat(fieldKey: String, cloudVal: Float, localVal: Float, defaultVal: Float): Float =
            if (preferLocalAppearance || fieldKey in dirtyFields || kotlin.math.abs(localVal - defaultVal) > 0.0001f) localVal else cloudVal
        fun pickNonAppearanceString(fieldKey: String, cloudVal: String, localVal: String, fallbackBlank: Boolean = true): String =
            when {
                fieldKey in dirtyFields -> localVal
                fallbackBlank -> localVal.ifBlank { cloudVal }
                else -> cloudVal
            }

        return cloud.copy(
            hasLocalAccount = true,
            firstName = pickNonAppearanceString("firstName", cloud.firstName, localPending.firstName),
            lastName = pickNonAppearanceString("lastName", cloud.lastName, localPending.lastName),
            localUsername = pickNonAppearanceString("localUsername", cloud.localUsername, localPending.localUsername),
            localWilayaCode = pickNonAppearanceString("localWilayaCode", cloud.localWilayaCode, localPending.localWilayaCode),
            localWilayaName = pickNonAppearanceString("localWilayaName", cloud.localWilayaName, localPending.localWilayaName),
            localCommuneName = pickNonAppearanceString("localCommuneName", cloud.localCommuneName, localPending.localCommuneName),
            profileAvatarPath = pickNonAppearanceString("profileAvatarPath", cloud.profileAvatarPath, localPending.profileAvatarPath),
            classicCardBankStyle = if ("classicCardBankStyle" in dirtyFields || localPending.classicCardBankStyle != defaultPrefs.classicCardBankStyle || cloud.classicCardBankStyle.isBlank()) {
                localPending.classicCardBankStyle
            } else {
                cloud.classicCardBankStyle
            },
            classicCardHolderName = mergedClassicHolder,
            classicCardNumber = pickNonAppearanceString("classicCardNumber", cloud.classicCardNumber, localPending.classicCardNumber),
            classicCardExpiry = if ("classicCardExpiry" in dirtyFields || (localPending.classicCardExpiry.isNotBlank() && (localPending.classicCardExpiry != defaultPrefs.classicCardExpiry || cloud.classicCardExpiry.isBlank()))) {
                localPending.classicCardExpiry
            } else {
                cloud.classicCardExpiry
            },
            classicCardCvc = pickNonAppearanceString("classicCardCvc", cloud.classicCardCvc, localPending.classicCardCvc),
            visaCardProvider = if ("visaCardProvider" in dirtyFields || localPending.visaCardProvider != defaultPrefs.visaCardProvider || cloud.visaCardProvider.isBlank()) {
                localPending.visaCardProvider
            } else {
                cloud.visaCardProvider
            },
            visaCardHolderName = mergedVisaHolder,
            visaCardNumber = pickNonAppearanceString("visaCardNumber", cloud.visaCardNumber, localPending.visaCardNumber),
            visaCardExpiry = if ("visaCardExpiry" in dirtyFields || (localPending.visaCardExpiry.isNotBlank() && (localPending.visaCardExpiry != defaultPrefs.visaCardExpiry || cloud.visaCardExpiry.isBlank()))) {
                localPending.visaCardExpiry
            } else {
                cloud.visaCardExpiry
            },
            visaCardCvc = pickNonAppearanceString("visaCardCvc", cloud.visaCardCvc, localPending.visaCardCvc),
            visaCardBalance = if ("visaCardBalance" in dirtyFields || (cloud.visaCardBalance == 0.0 && localPending.visaCardBalance > 0.0)) {
                localPending.visaCardBalance
            } else {
                cloud.visaCardBalance
            },
            thirdCardEnabled = if ("thirdCardEnabled" in dirtyFields) localPending.thirdCardEnabled else (cloud.thirdCardEnabled || localPending.thirdCardEnabled),
            thirdCardProvider = if ("thirdCardProvider" in dirtyFields || localPending.thirdCardProvider != defaultPrefs.thirdCardProvider || cloud.thirdCardProvider.isBlank()) {
                localPending.thirdCardProvider
            } else {
                cloud.thirdCardProvider
            },
            thirdCardHolderName = mergedThirdHolder,
            thirdCardNumber = pickNonAppearanceString("thirdCardNumber", cloud.thirdCardNumber, localPending.thirdCardNumber),
            thirdCardExpiry = if ("thirdCardExpiry" in dirtyFields || (localPending.thirdCardExpiry.isNotBlank() && (localPending.thirdCardExpiry != defaultPrefs.thirdCardExpiry || cloud.thirdCardExpiry.isBlank()))) {
                localPending.thirdCardExpiry
            } else {
                cloud.thirdCardExpiry
            },
            thirdCardCvc = pickNonAppearanceString("thirdCardCvc", cloud.thirdCardCvc, localPending.thirdCardCvc),
            thirdCardBalance = if ("thirdCardBalance" in dirtyFields || (cloud.thirdCardBalance == 0.0 && localPending.thirdCardBalance > 0.0)) {
                localPending.thirdCardBalance
            } else {
                cloud.thirdCardBalance
            },
            cardHubOrderJson = if ("cardHubOrderJson" in dirtyFields || (localPending.cardHubOrderJson.isNotBlank() && localPending.cardHubOrderJson != CardHubOrder.DEFAULT_JSON)) {
                localPending.cardHubOrderJson
            } else {
                cloud.cardHubOrderJson
            },
            vaultKeysJson = mergedVaultKeys,
            ccpAccountsJson = mergedCcpAccounts,
            salaryAmount = if ("salaryAmount" in dirtyFields || (localPending.salaryAmount != defaultPrefs.salaryAmount && cloud.salaryAmount == defaultPrefs.salaryAmount)) {
                localPending.salaryAmount
            } else {
                cloud.salaryAmount
            },
            salaryPayday = if ("salaryPayday" in dirtyFields || (localPending.salaryPayday != defaultPrefs.salaryPayday && cloud.salaryPayday == defaultPrefs.salaryPayday)) {
                localPending.salaryPayday
            } else {
                cloud.salaryPayday
            },
            salaryEmployer = if ("salaryEmployer" in dirtyFields || (localPending.salaryEmployer.isNotBlank() && localPending.salaryEmployer != defaultPrefs.salaryEmployer && cloud.salaryEmployer == defaultPrefs.salaryEmployer)) {
                localPending.salaryEmployer
            } else {
                cloud.salaryEmployer
            },
            salaryAutoCredit = if ("salaryAutoCredit" in dirtyFields || localPending.salaryAutoCredit != defaultPrefs.salaryAutoCredit) {
                localPending.salaryAutoCredit
            } else {
                cloud.salaryAutoCredit
            },
            lastCreditedMonthYear = if ("lastCreditedMonthYear" in dirtyFields) {
                localPending.lastCreditedMonthYear
            } else {
                localPending.lastCreditedMonthYear.ifBlank { cloud.lastCreditedMonthYear }
            },
            biometricEnabled = if ("biometricEnabled" in dirtyFields || localPending.biometricEnabled != defaultPrefs.biometricEnabled) {
                localPending.biometricEnabled
            } else {
                cloud.biometricEnabled
            },
            autoLockTimeoutSeconds = if ("autoLockTimeoutSeconds" in dirtyFields || (localPending.autoLockTimeoutSeconds != defaultPrefs.autoLockTimeoutSeconds && cloud.autoLockTimeoutSeconds == defaultPrefs.autoLockTimeoutSeconds)) {
                localPending.autoLockTimeoutSeconds
            } else {
                cloud.autoLockTimeoutSeconds
            },
            lastBackupTimestamp = if ("lastBackupTimestamp" in dirtyFields) {
                localPending.lastBackupTimestamp
            } else {
                maxOf(cloud.lastBackupTimestamp, localPending.lastBackupTimestamp)
            },
            savingsWalletBalance = if ("savingsWalletBalance" in dirtyFields) {
                localPending.savingsWalletBalance
            } else {
                cloud.savingsWalletBalance
            },
            savingsExternalBalance = if ("savingsExternalBalance" in dirtyFields) {
                localPending.savingsExternalBalance
            } else {
                cloud.savingsExternalBalance
            },
            savingsGoalAmount = if ("savingsGoalAmount" in dirtyFields) {
                localPending.savingsGoalAmount
            } else {
                cloud.savingsGoalAmount
            },
            savingsHistoryJson = if ("savingsHistoryJson" in dirtyFields) {
                localPending.savingsHistoryJson
            } else {
                cloud.savingsHistoryJson
            },
            includeAssetsInSavingsTotal = if ("includeAssetsInSavingsTotal" in dirtyFields || localPending.includeAssetsInSavingsTotal != defaultPrefs.includeAssetsInSavingsTotal) {
                localPending.includeAssetsInSavingsTotal
            } else {
                cloud.includeAssetsInSavingsTotal
            },
            goldAssetHoldingsJson = if ("goldAssetHoldingsJson" in dirtyFields) {
                localPending.goldAssetHoldingsJson
            } else {
                cloud.goldAssetHoldingsJson
            },
            binanceHoldingsJson = if ("binanceHoldingsJson" in dirtyFields) {
                localPending.binanceHoldingsJson
            } else {
                cloud.binanceHoldingsJson
            },
            binancePricesJson = if ("binancePricesJson" in dirtyFields || (cloud.binancePricesJson == "[]" && localPending.binancePricesJson != "[]")) {
                localPending.binancePricesJson
            } else {
                cloud.binancePricesJson
            },
            binanceLastPriceSyncMillis = if ("binanceLastPriceSyncMillis" in dirtyFields) {
                localPending.binanceLastPriceSyncMillis
            } else {
                maxOf(cloud.binanceLastPriceSyncMillis, localPending.binanceLastPriceSyncMillis)
            },
            squareMarketSnapshotJson = if ("squareMarketSnapshotJson" in dirtyFields || (cloud.squareMarketSnapshotJson.isBlank() && localPending.squareMarketSnapshotJson.isNotBlank())) {
                localPending.squareMarketSnapshotJson
            } else {
                cloud.squareMarketSnapshotJson
            },
            squareLastPriceSyncMillis = if ("squareLastPriceSyncMillis" in dirtyFields) {
                localPending.squareLastPriceSyncMillis
            } else {
                maxOf(cloud.squareLastPriceSyncMillis, localPending.squareLastPriceSyncMillis)
            },
            squareDailyBaselineJson = if ("squareDailyBaselineJson" in dirtyFields || (cloud.squareDailyBaselineJson.isBlank() && localPending.squareDailyBaselineJson.isNotBlank())) {
                localPending.squareDailyBaselineJson
            } else {
                cloud.squareDailyBaselineJson
            },
            squarePinnedIdsJson = if ("squarePinnedIdsJson" in dirtyFields || (localPending.squarePinnedIdsJson != defaultPrefs.squarePinnedIdsJson && cloud.squarePinnedIdsJson == defaultPrefs.squarePinnedIdsJson)) {
                localPending.squarePinnedIdsJson
            } else {
                cloud.squarePinnedIdsJson
            },
            squareSyncIntervalMinutes = if ("squareSyncIntervalMinutes" in dirtyFields || (localPending.squareSyncIntervalMinutes != defaultPrefs.squareSyncIntervalMinutes && cloud.squareSyncIntervalMinutes == defaultPrefs.squareSyncIntervalMinutes)) {
                localPending.squareSyncIntervalMinutes
            } else {
                cloud.squareSyncIntervalMinutes
            },
            squareEnabledSourceIdsJson = if ("squareEnabledSourceIdsJson" in dirtyFields || (localPending.squareEnabledSourceIdsJson.isNotBlank() && cloud.squareEnabledSourceIdsJson.isBlank())) {
                localPending.squareEnabledSourceIdsJson
            } else {
                cloud.squareEnabledSourceIdsJson
            },
            baridiMobSmsSyncEnabled = if ("baridiMobSmsSyncEnabled" in dirtyFields || (localPending.baridiMobSmsSyncEnabled != defaultPrefs.baridiMobSmsSyncEnabled && cloud.baridiMobSmsSyncEnabled == defaultPrefs.baridiMobSmsSyncEnabled)) {
                localPending.baridiMobSmsSyncEnabled
            } else {
                cloud.baridiMobSmsSyncEnabled
            },
            pendingSmsSuggestionsJson = run {
                val explicitFreshReset = "smsSyncBaselineTimestampMillis" in dirtyFields &&
                    localPending.smsSyncBaselineTimestampMillis > cloud.smsSyncBaselineTimestampMillis &&
                    localPending.processedSmsKeysJson.trim() in setOf("", "[]")
                val rawPendingJson = if ("pendingSmsSuggestionsJson" in dirtyFields || (cloud.pendingSmsSuggestionsJson == "[]" && localPending.pendingSmsSuggestionsJson != "[]")) {
                    localPending.pendingSmsSuggestionsJson
                } else {
                    cloud.pendingSmsSuggestionsJson
                }
                if (explicitFreshReset || rawPendingJson.isBlank() || rawPendingJson == "[]") {
                    rawPendingJson.ifBlank { "[]" }
                } else {
                    val mergedProcessedJson = com.example.sms.AlgPosteSmsCodec.mergeProcessedKeysJson(
                        cloud.processedSmsKeysJson,
                        localPending.processedSmsKeysJson
                    )
                    val processedSet = com.example.sms.AlgPosteSmsCodec.parseProcessedKeys(mergedProcessedJson)
                    val parsedSuggestions = com.example.sms.AlgPosteSmsCodec.parseSuggestions(rawPendingJson)
                    val remaining = parsedSuggestions.filterNot {
                        com.example.sms.AlgPosteSmsCodec.isProcessedKey(it.id, processedSet)
                    }
                    if (remaining.size == parsedSuggestions.size) {
                        rawPendingJson
                    } else {
                        com.example.sms.AlgPosteSmsCodec.encodeSuggestions(remaining)
                    }
                }
            },
            processedSmsKeysJson = run {
                val explicitFreshReset = "smsSyncBaselineTimestampMillis" in dirtyFields &&
                    localPending.smsSyncBaselineTimestampMillis > cloud.smsSyncBaselineTimestampMillis &&
                    localPending.processedSmsKeysJson.trim() in setOf("", "[]")
                if (explicitFreshReset) {
                    "[]"
                } else {
                    com.example.sms.AlgPosteSmsCodec.mergeProcessedKeysJson(
                        cloud.processedSmsKeysJson,
                        localPending.processedSmsKeysJson
                    )
                }
            },
            smsSyncBaselineTimestampMillis = if ("smsSyncBaselineTimestampMillis" in dirtyFields) {
                localPending.smsSyncBaselineTimestampMillis
            } else {
                maxOf(cloud.smsSyncBaselineTimestampMillis, localPending.smsSyncBaselineTimestampMillis)
            },
            latestSmsBalanceAmount = run {
                val cloudHasBalance = cloud.latestSmsBalanceUpdatedAt > 0L || cloud.latestSmsBalanceAmount >= 0.0
                val localHasBalance = localPending.latestSmsBalanceUpdatedAt > 0L || localPending.latestSmsBalanceAmount >= 0.0
                if ("latestSmsBalanceAmount" in dirtyFields || (!cloudHasBalance && localHasBalance)) {
                    localPending.latestSmsBalanceAmount
                } else {
                    cloud.latestSmsBalanceAmount
                }
            },
            latestSmsBalanceUpdatedAt = if ("latestSmsBalanceUpdatedAt" in dirtyFields) {
                localPending.latestSmsBalanceUpdatedAt
            } else {
                maxOf(cloud.latestSmsBalanceUpdatedAt, localPending.latestSmsBalanceUpdatedAt)
            },
            latestSmsBalanceRawSnippet = if ("latestSmsBalanceRawSnippet" in dirtyFields) {
                localPending.latestSmsBalanceRawSnippet
            } else {
                localPending.latestSmsBalanceRawSnippet.ifBlank { cloud.latestSmsBalanceRawSnippet }
            },
            smsBalanceHistoryJson = if ("smsBalanceHistoryJson" in dirtyFields || (cloud.smsBalanceHistoryJson == "[]" && localPending.smsBalanceHistoryJson != "[]")) {
                localPending.smsBalanceHistoryJson
            } else {
                cloud.smsBalanceHistoryJson
            },
            detectedSmsTaxesJson = if ("detectedSmsTaxesJson" in dirtyFields || (cloud.detectedSmsTaxesJson == "[]" && localPending.detectedSmsTaxesJson != "[]")) {
                localPending.detectedSmsTaxesJson
            } else {
                cloud.detectedSmsTaxesJson
            },
            detectedFailedSmsTransactionsJson = if ("detectedFailedSmsTransactionsJson" in dirtyFields || (cloud.detectedFailedSmsTransactionsJson == "[]" && localPending.detectedFailedSmsTransactionsJson != "[]")) {
                localPending.detectedFailedSmsTransactionsJson
            } else {
                cloud.detectedFailedSmsTransactionsJson
            },
            dismissedFailedSmsIdsJson = if ("dismissedFailedSmsIdsJson" in dirtyFields || (cloud.dismissedFailedSmsIdsJson == "[]" && localPending.dismissedFailedSmsIdsJson != "[]")) {
                localPending.dismissedFailedSmsIdsJson
            } else {
                cloud.dismissedFailedSmsIdsJson
            },
            autoAddTaxesEnabled = if ("autoAddTaxesEnabled" in dirtyFields || localPending.autoAddTaxesEnabled != defaultPrefs.autoAddTaxesEnabled) {
                localPending.autoAddTaxesEnabled
            } else {
                cloud.autoAddTaxesEnabled
            },
            autoAddTaxesBaselineMillis = if ("autoAddTaxesBaselineMillis" in dirtyFields) {
                localPending.autoAddTaxesBaselineMillis
            } else {
                maxOf(cloud.autoAddTaxesBaselineMillis, localPending.autoAddTaxesBaselineMillis)
            },
            hasCompletedPermissionsOnboarding = if ("hasCompletedPermissionsOnboarding" in dirtyFields) {
                localPending.hasCompletedPermissionsOnboarding
            } else {
                cloud.hasCompletedPermissionsOnboarding || localPending.hasCompletedPermissionsOnboarding
            },
            language = pickString("language", cloud.language, localPending.language, defaultPrefs.language),
            themeMode = pickString("themeMode", cloud.themeMode, localPending.themeMode, defaultPrefs.themeMode),
            designStyle = pickString("designStyle", cloud.designStyle, localPending.designStyle, defaultPrefs.designStyle),
            stealthMode = pickBool("stealthMode", cloud.stealthMode, localPending.stealthMode, defaultPrefs.stealthMode),
            breathingGlowEnabled = pickBool("breathingGlowEnabled", cloud.breathingGlowEnabled, localPending.breathingGlowEnabled, defaultPrefs.breathingGlowEnabled),
            screenshotProtectionEnabled = pickBool("screenshotProtectionEnabled", cloud.screenshotProtectionEnabled, localPending.screenshotProtectionEnabled, defaultPrefs.screenshotProtectionEnabled),
            amoledBlackEnabled = pickBool("amoledBlackEnabled", cloud.amoledBlackEnabled, localPending.amoledBlackEnabled, defaultPrefs.amoledBlackEnabled),
            glassIntensity = pickString("glassIntensity", cloud.glassIntensity, localPending.glassIntensity, defaultPrefs.glassIntensity),
            cornerStyle = pickString("cornerStyle", cloud.cornerStyle, localPending.cornerStyle, defaultPrefs.cornerStyle),
            fontStylePreference = pickString("fontStylePreference", cloud.fontStylePreference, localPending.fontStylePreference, defaultPrefs.fontStylePreference),
            tabularNumbersEnabled = pickBool("tabularNumbersEnabled", cloud.tabularNumbersEnabled, localPending.tabularNumbersEnabled, defaultPrefs.tabularNumbersEnabled),
            layoutDensity = pickString("layoutDensity", cloud.layoutDensity, localPending.layoutDensity, defaultPrefs.layoutDensity),
            reduceMotionEnabled = pickBool("reduceMotionEnabled", cloud.reduceMotionEnabled, localPending.reduceMotionEnabled, defaultPrefs.reduceMotionEnabled),
            powerSavingModeEnabled = pickBool("powerSavingModeEnabled", cloud.powerSavingModeEnabled, localPending.powerSavingModeEnabled, defaultPrefs.powerSavingModeEnabled),
            hapticFeedbackEnabled = pickBool("hapticFeedbackEnabled", cloud.hapticFeedbackEnabled, localPending.hapticFeedbackEnabled, defaultPrefs.hapticFeedbackEnabled),
            stealthOnLaunch = pickBool("stealthOnLaunch", cloud.stealthOnLaunch, localPending.stealthOnLaunch, defaultPrefs.stealthOnLaunch),
            liquidGlassLabEnabled = pickBool("liquidGlassLabEnabled", cloud.liquidGlassLabEnabled, localPending.liquidGlassLabEnabled, defaultPrefs.liquidGlassLabEnabled),
            liquidGlassCornerRadiusDp = pickFloat("liquidGlassCornerRadiusDp", cloud.liquidGlassCornerRadiusDp, localPending.liquidGlassCornerRadiusDp, defaultPrefs.liquidGlassCornerRadiusDp),
            liquidGlassBlurRadiusDp = pickFloat("liquidGlassBlurRadiusDp", cloud.liquidGlassBlurRadiusDp, localPending.liquidGlassBlurRadiusDp, defaultPrefs.liquidGlassBlurRadiusDp),
            liquidGlassRefractionStrength = pickFloat("liquidGlassRefractionStrength", cloud.liquidGlassRefractionStrength, localPending.liquidGlassRefractionStrength, defaultPrefs.liquidGlassRefractionStrength),
            liquidGlassEdgeFalloff = pickFloat("liquidGlassEdgeFalloff", cloud.liquidGlassEdgeFalloff, localPending.liquidGlassEdgeFalloff, defaultPrefs.liquidGlassEdgeFalloff),
            liquidGlassLensZoom = pickFloat("liquidGlassLensZoom", cloud.liquidGlassLensZoom, localPending.liquidGlassLensZoom, defaultPrefs.liquidGlassLensZoom),
            liquidGlassRefractionCurve = pickFloat("liquidGlassRefractionCurve", cloud.liquidGlassRefractionCurve, localPending.liquidGlassRefractionCurve, defaultPrefs.liquidGlassRefractionCurve),
            liquidGlassChromaticDispersion = pickFloat("liquidGlassChromaticDispersion", cloud.liquidGlassChromaticDispersion, localPending.liquidGlassChromaticDispersion, defaultPrefs.liquidGlassChromaticDispersion),
            liquidGlassSpecularStrength = pickFloat("liquidGlassSpecularStrength", cloud.liquidGlassSpecularStrength, localPending.liquidGlassSpecularStrength, defaultPrefs.liquidGlassSpecularStrength),
            liquidGlassTintAlpha = pickFloat("liquidGlassTintAlpha", cloud.liquidGlassTintAlpha, localPending.liquidGlassTintAlpha, defaultPrefs.liquidGlassTintAlpha),
            liquidGlassAccentGlowAlpha = pickFloat("liquidGlassAccentGlowAlpha", cloud.liquidGlassAccentGlowAlpha, localPending.liquidGlassAccentGlowAlpha, defaultPrefs.liquidGlassAccentGlowAlpha)
        )
    }

    fun hasMeaningfulVaultData(
        settings: UserSettings,
        txCount: Int,
        debtCount: Int
    ): Boolean {
        if (txCount > 0 || debtCount > 0) return true
        if (settings.classicCardNumber.isNotBlank() || settings.classicCardCvc.isNotBlank()) return true
        if (settings.visaCardNumber.isNotBlank() || settings.visaCardCvc.isNotBlank() || settings.visaCardBalance > 0.0) return true
        if (settings.thirdCardEnabled || settings.thirdCardNumber.isNotBlank() || settings.thirdCardCvc.isNotBlank() || settings.thirdCardBalance > 0.0) return true
        if (HubVaultCodec.parseVaultKeys(settings.vaultKeysJson).isNotEmpty()) return true
        if (HubVaultCodec.parseCcpAccounts(settings.ccpAccountsJson).isNotEmpty()) return true
        if (settings.savingsWalletBalance > 0.0 || settings.savingsExternalBalance > 0.0 || settings.savingsGoalAmount > 0.0) return true
        if (settings.goldAssetHoldingsJson != "[]" && settings.goldAssetHoldingsJson.isNotBlank()) return true
        if (settings.binanceHoldingsJson != "[]" && settings.binanceHoldingsJson.isNotBlank()) return true
        return false
    }
}
