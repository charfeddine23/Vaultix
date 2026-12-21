package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.security.VaultCryptoManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PreferencesManager(context: Context) {
    private val appContext: Context = context.applicationContext
    private val guestPrefs: SharedPreferences =
        appContext.getSharedPreferences(GUEST_PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    private var persistenceMode: PrefsPersistenceMode = when (SessionMetaStore.resolveStartupRealm(appContext)) {
        SessionMetaStore.REALM_CLOUD -> PrefsPersistenceMode.CLOUD_MEMORY
        SessionMetaStore.REALM_GUEST -> PrefsPersistenceMode.GUEST_LOCAL
        else -> PrefsPersistenceMode.SIGNED_OUT
    }

    @Volatile
    private var preservedEncryptedBlobs: Map<String, String> = emptyMap()

    @Volatile
    private var secretsWarmed: Boolean = false

    @Volatile
    private var hasExternalPrefChange: Boolean = true

    private val cachedEncryptedSecrets = HashMap<String, Pair<String, String>>()

    private val _settingsFlow = MutableStateFlow(
        when (persistenceMode) {
            PrefsPersistenceMode.GUEST_LOCAL -> loadSettings(decryptSecrets = false)
            PrefsPersistenceMode.CLOUD_MEMORY -> {
                val lastUid = SessionMetaStore.getLastCloudUid(appContext)
                SessionMetaStore.applyCloudAppearanceMirror(
                    appContext,
                    lastUid,
                    UserSettings(
                        hasLocalAccount = true,
                        biometricEnabled = SessionMetaStore.isCloudBiometricGateEnabled(
                            appContext,
                            lastUid
                        ),
                        language = SessionMetaStore.readAuthUiLanguage(appContext),
                        themeMode = SessionMetaStore.readAuthUiThemeMode(appContext)
                    )
                )
            }
            PrefsPersistenceMode.SIGNED_OUT -> buildCleanSignedOutSettings()
        }
    )
    val settingsFlow: StateFlow<UserSettings> = _settingsFlow.asStateFlow()

    @Volatile
    private var isSelfUpdating = false

    @Volatile
    var onCloudMemoryUpdated: ((UserSettings, UserSettings, Boolean) -> Unit)? = null

    private val prefChangeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        if (!isSelfUpdating && persistenceMode == PrefsPersistenceMode.GUEST_LOCAL) {
            hasExternalPrefChange = true
            _settingsFlow.value = loadSettings(decryptSecrets = secretsWarmed)
        }
    }

    init {
        guestPrefs.registerOnSharedPreferenceChangeListener(prefChangeListener)
    }

    @Synchronized
    fun snapshotGuestSettingsDecrypted(): UserSettings {
        secretsWarmed = true
        return loadSettings(decryptSecrets = true)
    }

    private fun buildCleanSignedOutSettings(): UserSettings {
        return UserSettings(
            hasLocalAccount = false,
            language = SessionMetaStore.readAuthUiLanguage(appContext),
            themeMode = SessionMetaStore.readAuthUiThemeMode(appContext)
        )
    }

    @Synchronized
    fun switchToGuestMode(activateAccount: Boolean? = null) {
        persistenceMode = PrefsPersistenceMode.GUEST_LOCAL
        secretsWarmed = true
        hasExternalPrefChange = true
        cachedEncryptedSecrets.clear()
        val loaded = loadSettings(decryptSecrets = true)
        if (activateAccount != null && loaded.hasLocalAccount != activateAccount) {
            writeGuestSettings(loaded.copy(hasLocalAccount = activateAccount), commitSync = true)
        } else {
            _settingsFlow.value = loaded
        }
    }

    @Synchronized
    fun switchToCloudMemoryMode(initialSettings: UserSettings) {
        persistenceMode = PrefsPersistenceMode.CLOUD_MEMORY
        secretsWarmed = true
        hasExternalPrefChange = false
        preservedEncryptedBlobs = emptyMap()
        cachedEncryptedSecrets.clear()
        SessionMetaStore.writeAuthUiPreferences(
            context = appContext,
            language = initialSettings.language,
            themeMode = initialSettings.themeMode
        )
        val activeUid = SessionMetaStore.getLastCloudUid(appContext)
        if (activeUid.isNotBlank()) {
            SessionMetaStore.saveCloudAppearanceMirror(appContext, activeUid, initialSettings)
        }
        _settingsFlow.value = initialSettings
    }

    @Synchronized
    fun switchToSignedOutMode(resetAuthUiPreferences: Boolean = true) {
        persistenceMode = PrefsPersistenceMode.SIGNED_OUT
        secretsWarmed = true
        hasExternalPrefChange = false
        preservedEncryptedBlobs = emptyMap()
        cachedEncryptedSecrets.clear()
        if (resetAuthUiPreferences) {
            SessionMetaStore.resetAuthUiPreferences(appContext)
        }
        _settingsFlow.value = buildCleanSignedOutSettings()
    }

    /**
     * Decrypts Android Keystore-protected secrets off the Main Thread after Frame 1 completes
     * (only applicable for Guest local storage; Cloud sessions hold secrets strictly in RAM).
     */
    @Synchronized
    fun warmDecryptedSecrets() {
        if (secretsWarmed) return
        secretsWarmed = true
        if (persistenceMode == PrefsPersistenceMode.GUEST_LOCAL && preservedEncryptedBlobs.isNotEmpty()) {
            _settingsFlow.value = loadSettings(decryptSecrets = true)
        }
    }

    private fun safeDouble(all: Map<String, *>, key: String, default: Double): Double {
        return try {
            when (val raw = all[key]) {
                is Double -> raw
                is Number -> raw.toDouble()
                is String -> raw.toDoubleOrNull() ?: default
                else -> default
            }
        } catch (_: Exception) {
            default
        }
    }

    private fun safeInt(all: Map<String, *>, key: String, default: Int): Int {
        return try {
            when (val raw = all[key]) {
                is Int -> raw
                is Number -> raw.toInt()
                is String -> raw.toIntOrNull() ?: default
                else -> default
            }
        } catch (_: Exception) {
            default
        }
    }

    private fun safeLong(all: Map<String, *>, key: String, default: Long): Long {
        return try {
            when (val raw = all[key]) {
                is Long -> raw
                is Number -> raw.toLong()
                is String -> raw.toLongOrNull() ?: default
                else -> default
            }
        } catch (_: Exception) {
            default
        }
    }

    private fun safeFloat(all: Map<String, *>, key: String, default: Float, min: Float, max: Float): Float {
        return try {
            val parsed = when (val raw = all[key]) {
                is Float -> raw
                is Number -> raw.toFloat()
                is String -> raw.toFloatOrNull() ?: default
                else -> default
            }
            if (parsed.isFinite()) parsed.coerceIn(min, max) else default
        } catch (_: Exception) {
            default
        }
    }

    private fun safeBoolean(all: Map<String, *>, key: String, default: Boolean): Boolean {
        return try {
            when (val raw = all[key]) {
                is Boolean -> raw
                is String -> raw.toBooleanStrictOrNull() ?: default
                else -> default
            }
        } catch (_: Exception) {
            default
        }
    }

    private fun safeString(all: Map<String, *>, key: String, default: String): String {
        return try {
            when (val raw = all[key]) {
                is String -> raw
                null -> default
                else -> raw.toString()
            }
        } catch (_: Exception) {
            default
        }
    }

    private fun safeDecryptedString(
        all: Map<String, *>,
        key: String,
        default: String,
        preserved: MutableMap<String, String>,
        decryptSecrets: Boolean
    ): String {
        val raw = safeString(all, key, default)
        if (raw == default && raw.isEmpty()) return default
        if (!decryptSecrets && raw.startsWith("v1_gcm$")) {
            preserved[key] = raw
            return default
        }
        val decrypted = VaultCryptoManager.decryptSensitiveOrNull(raw)
        if (decrypted == null) {
            preserved[key] = raw
            return default
        }
        return decrypted.ifEmpty { default }
    }

    private fun encodeSensitiveOrPreserve(
        key: String,
        value: String,
        default: String,
        preserved: Map<String, String>
    ): String {
        val failedBlob = preserved[key]
        if (failedBlob != null && value == default) {
            return failedBlob
        }
        val cached = cachedEncryptedSecrets[key]
        if (cached != null && cached.first == value && cached.second.isNotBlank()) {
            return cached.second
        }
        val encrypted = VaultCryptoManager.encryptSensitive(value)
        cachedEncryptedSecrets[key] = value to encrypted
        return encrypted
    }

    private fun loadSettings(decryptSecrets: Boolean = true): UserSettings {
        val all = guestPrefs.all
        val vaultFallback = safeDouble(all, "vault_locked_amount", 0.0)
        val savedSavings = safeDouble(all, "savings_wallet_balance", vaultFallback)
        val failedEncrypted = HashMap<String, String>()
        val loaded = UserSettings(
            salaryAmount = safeDouble(all, "salary_amount", 85000.0),
            salaryPayday = safeInt(all, "salary_payday", 25),
            salaryEmployer = safeString(all, "salary_employer", "Enterprise Algiers"),
            salaryAutoCredit = safeBoolean(all, "salary_auto_credit", true),
            lastCreditedMonthYear = safeString(all, "last_credited_month", ""),
            biometricEnabled = safeBoolean(all, "biometric_enabled", false),
            autoLockTimeoutSeconds = safeInt(all, "auto_lock_timeout_seconds", 30),
            language = safeString(all, "app_language", "en"),
            themeMode = safeString(all, "theme_mode", "DARK"),
            designStyle = safeString(all, "design_style", "AURA_FINTECH"),
            lastBackupTimestamp = safeLong(all, "last_backup_time", 0L),
            stealthMode = safeBoolean(all, "stealth_mode", false),
            savingsWalletBalance = savedSavings,
            savingsExternalBalance = safeDouble(all, "savings_external_balance", 0.0).coerceAtLeast(0.0),
            savingsGoalAmount = safeDouble(all, "savings_goal_amount", 0.0),
            savingsHistoryJson = safeString(all, "savings_history_json", "[]"),
            includeAssetsInSavingsTotal = safeBoolean(all, "include_assets_in_savings_total", false),
            goldAssetHoldingsJson = safeString(all, "gold_asset_holdings_json", "[]"),
            classicCardBankStyle = safeString(all, "classic_card_bank_style", "EDAHABIA"),
            classicCardHolderName = safeString(all, "classic_card_holder", "CARDHOLDER"),
            classicCardNumber = safeDecryptedString(all, "classic_card_number", "", failedEncrypted, decryptSecrets),
            classicCardExpiry = safeString(all, "classic_card_expiry", "11/29"),
            classicCardCvc = safeDecryptedString(all, "classic_card_cvc", "", failedEncrypted, decryptSecrets),
            breathingGlowEnabled = safeBoolean(all, "breathing_glow_enabled", true),
            screenshotProtectionEnabled = safeBoolean(all, "screenshot_protection_enabled", false),
            vaultKeysJson = safeDecryptedString(all, "vault_keys_json", "[]", failedEncrypted, decryptSecrets),
            ccpAccountsJson = safeDecryptedString(all, "ccp_accounts_json", "[]", failedEncrypted, decryptSecrets),
            visaCardProvider = safeString(all, "visa_card_provider", "DEFAULT"),
            visaCardHolderName = safeString(all, "visa_card_holder", "CARDHOLDER"),
            visaCardNumber = safeDecryptedString(all, "visa_card_number", "", failedEncrypted, decryptSecrets),
            visaCardExpiry = safeString(all, "visa_card_expiry", "08/28"),
            visaCardCvc = safeDecryptedString(all, "visa_card_cvc", "", failedEncrypted, decryptSecrets),
            visaCardBalance = safeDouble(all, "visa_card_balance", 0.0).coerceAtLeast(0.0),
            thirdCardEnabled = safeBoolean(all, "third_card_enabled", false),
            thirdCardProvider = safeString(all, "third_card_provider", "BINANCE"),
            thirdCardHolderName = safeString(all, "third_card_holder", "CARDHOLDER"),
            thirdCardNumber = safeDecryptedString(all, "third_card_number", "", failedEncrypted, decryptSecrets),
            thirdCardExpiry = safeString(all, "third_card_expiry", "08/28"),
            thirdCardCvc = safeDecryptedString(all, "third_card_cvc", "", failedEncrypted, decryptSecrets),
            thirdCardBalance = safeDouble(all, "third_card_balance", 0.0).coerceAtLeast(0.0),
            binanceHoldingsJson = safeString(all, "binance_holdings_json", "[]"),
            binancePricesJson = safeString(all, "binance_prices_json", "[]"),
            binanceLastPriceSyncMillis = safeLong(all, "binance_last_price_sync_millis", 0L),
            squareMarketSnapshotJson = safeString(all, "square_market_snapshot_json", ""),
            squareLastPriceSyncMillis = safeLong(all, "square_last_price_sync_millis", 0L),
            squareDailyBaselineJson = safeString(all, "square_daily_baseline_json", ""),
            squarePinnedIdsJson = safeString(all, "square_pinned_ids_json", "[\"XAU_SPOT\",\"XAU_24K\",\"XAU_18K\",\"EUR\",\"USD\"]"),
            squareSyncIntervalMinutes = safeInt(all, "square_sync_interval_minutes", 60).coerceIn(0, 1440),
            squareEnabledSourceIdsJson = safeString(all, "square_enabled_source_ids_json", ""),
            baridiMobSmsSyncEnabled = safeBoolean(all, "baridimob_sms_sync_enabled", true),
            pendingSmsSuggestionsJson = safeString(all, "pending_sms_suggestions_json", "[]"),
            processedSmsKeysJson = safeString(all, "processed_sms_keys_json", "[]"),
            smsSyncBaselineTimestampMillis = safeLong(all, "sms_sync_baseline_millis", 0L),
            latestSmsBalanceAmount = safeDouble(all, "latest_sms_balance_amount", -1.0),
            latestSmsBalanceUpdatedAt = safeLong(all, "latest_sms_balance_updated_at", 0L),
            latestSmsBalanceRawSnippet = safeString(all, "latest_sms_balance_snippet", ""),
            smsBalanceHistoryJson = safeString(all, "sms_balance_history_json", "[]"),
            detectedSmsTaxesJson = safeString(all, "detected_sms_taxes_json", "[]"),
            detectedFailedSmsTransactionsJson = safeString(all, "detected_failed_sms_transactions_json", "[]"),
            dismissedFailedSmsIdsJson = safeString(all, "dismissed_failed_sms_ids_json", "[]"),
            autoAddTaxesEnabled = safeBoolean(all, "auto_add_taxes_enabled", false),
            autoAddTaxesBaselineMillis = safeLong(all, "auto_add_taxes_baseline_millis", 0L),
            hasCompletedPermissionsOnboarding = safeBoolean(all, "has_completed_permissions_onboarding", false),
            hasLocalAccount = safeBoolean(all, "has_local_account_v1", false),
            localUsername = safeString(all, "local_username_v1", ""),
            localWilayaCode = safeString(all, "local_wilaya_code_v1", ""),
            localWilayaName = safeString(all, "local_wilaya_name_v1", ""),
            localCommuneName = safeString(all, "local_commune_name_v1", ""),
            cardHubOrderJson = safeString(all, "card_hub_order_json_v1", CardHubOrder.DEFAULT_JSON),
            firstName = safeString(all, "local_first_name_v1", ""),
            lastName = safeString(all, "local_last_name_v1", ""),
            profileAvatarPath = safeString(all, "profile_avatar_path_v1", ""),
            amoledBlackEnabled = safeBoolean(all, "amoled_black_enabled", false),
            glassIntensity = safeString(all, "glass_intensity", "BALANCED")
                .takeIf { it in setOf("TRANSLUCENT", "BALANCED", "SOLID") } ?: "BALANCED",
            cornerStyle = safeString(all, "corner_style", "ROUNDED")
                .takeIf { it in setOf("SHARP", "MEDIUM", "ROUNDED", "PILL") } ?: "ROUNDED",
            fontStylePreference = safeString(all, "font_style_preference", "DEFAULT")
                .takeIf { it in setOf("DEFAULT", "MODERN", "ROUNDED", "MONO") } ?: "DEFAULT",
            tabularNumbersEnabled = safeBoolean(all, "tabular_numbers_enabled", false),
            layoutDensity = safeString(all, "layout_density", "COMFORTABLE")
                .takeIf { it in setOf("COMPACT", "COMFORTABLE", "LARGE") } ?: "COMFORTABLE",
            reduceMotionEnabled = safeBoolean(all, "reduce_motion_enabled", false),
            powerSavingModeEnabled = safeBoolean(all, "power_saving_mode_enabled", false),
            hapticFeedbackEnabled = safeBoolean(all, "haptic_feedback_enabled", true),
            stealthOnLaunch = safeBoolean(all, "stealth_on_launch", false),
            liquidGlassLabEnabled = safeBoolean(all, "liquid_glass_lab_enabled", false),
            liquidGlassCornerRadiusDp = safeFloat(all, "liquid_glass_corner_radius_dp", 26f, 8f, 36f),
            liquidGlassBlurRadiusDp = safeFloat(all, "liquid_glass_blur_radius_dp", 22f, 0f, 34f),
            liquidGlassRefractionStrength = safeFloat(all, "liquid_glass_refraction_strength", 16f, 0f, 28f),
            liquidGlassEdgeFalloff = safeFloat(all, "liquid_glass_edge_falloff", 0.28f, 0.10f, 0.60f),
            liquidGlassLensZoom = safeFloat(all, "liquid_glass_lens_zoom", 1.04f, 0.90f, 1.15f),
            liquidGlassRefractionCurve = safeFloat(all, "liquid_glass_refraction_curve", 2.2f, 1.0f, 4.0f),
            liquidGlassChromaticDispersion = safeFloat(all, "liquid_glass_chromatic_dispersion", 0.08f, 0.0f, 0.30f),
            liquidGlassSpecularStrength = safeFloat(all, "liquid_glass_specular_strength", 0.85f, 0f, 1.4f),
            liquidGlassTintAlpha = safeFloat(all, "liquid_glass_tint_alpha", 0.40f, 0.12f, 0.78f),
            liquidGlassAccentGlowAlpha = safeFloat(all, "liquid_glass_accent_glow_alpha", 0.24f, 0f, 0.50f)
        )
        preservedEncryptedBlobs = failedEncrypted
        if (decryptSecrets) {
            hasExternalPrefChange = false
        }
        return loaded
    }

    @Synchronized
    fun updateSettings(
        commitSync: Boolean = false,
        transform: (UserSettings) -> UserSettings
    ) {
        when (persistenceMode) {
            PrefsPersistenceMode.GUEST_LOCAL -> {
                val currentLatest = if (secretsWarmed && !hasExternalPrefChange) {
                    _settingsFlow.value
                } else {
                    secretsWarmed = true
                    loadSettings(decryptSecrets = true)
                }
                val finalUpdated = transform(currentLatest)
                writeGuestSettings(finalUpdated, commitSync = commitSync)
            }
            PrefsPersistenceMode.CLOUD_MEMORY -> {
                // Strictly in-memory for vault secrets; Cloud accounts only mirror
                // non-sensitive UI preferences (theme, language, Liquid Glass Lab optics) locally.
                val prev = _settingsFlow.value
                val finalUpdated = transform(prev)
                if (finalUpdated.language != prev.language || finalUpdated.themeMode != prev.themeMode) {
                    SessionMetaStore.writeAuthUiPreferences(
                        context = appContext,
                        language = finalUpdated.language,
                        themeMode = finalUpdated.themeMode
                    )
                }
                val activeUid = SessionMetaStore.getLastCloudUid(appContext)
                if (activeUid.isNotBlank()) {
                    SessionMetaStore.saveCloudAppearanceMirror(
                        context = appContext,
                        uid = activeUid,
                        settings = finalUpdated,
                        commitSync = commitSync
                    )
                }
                _settingsFlow.value = finalUpdated
                onCloudMemoryUpdated?.invoke(prev, finalUpdated, commitSync)
            }
            PrefsPersistenceMode.SIGNED_OUT -> {
                val prev = _settingsFlow.value
                val finalUpdated = transform(prev)
                if (finalUpdated.language != prev.language || finalUpdated.themeMode != prev.themeMode) {
                    SessionMetaStore.writeAuthUiPreferences(
                        context = appContext,
                        language = finalUpdated.language,
                        themeMode = finalUpdated.themeMode
                    )
                }
                _settingsFlow.value = finalUpdated
            }
        }
    }

    @Synchronized
    fun flushPendingToDisk(cloudUid: String = "") {
        when (persistenceMode) {
            PrefsPersistenceMode.GUEST_LOCAL -> {
                writeGuestSettings(_settingsFlow.value, commitSync = true)
            }
            PrefsPersistenceMode.CLOUD_MEMORY -> {
                val resolvedUid = cloudUid.ifBlank { SessionMetaStore.getLastCloudUid(appContext) }
                if (resolvedUid.isNotBlank()) {
                    SessionMetaStore.saveCloudAppearanceMirror(
                        context = appContext,
                        uid = resolvedUid,
                        settings = _settingsFlow.value,
                        commitSync = true
                    )
                }
            }
            PrefsPersistenceMode.SIGNED_OUT -> Unit
        }
    }

    private fun writeGuestSettings(
        finalUpdated: UserSettings,
        commitSync: Boolean = false
    ) {
        val preserved = preservedEncryptedBlobs
        isSelfUpdating = true
        try {
            val editor = guestPrefs.edit()
                .putString("salary_amount", finalUpdated.salaryAmount.toString())
                .putInt("salary_payday", finalUpdated.salaryPayday)
                .putString("salary_employer", finalUpdated.salaryEmployer)
                .putBoolean("salary_auto_credit", finalUpdated.salaryAutoCredit)
                .putString("last_credited_month", finalUpdated.lastCreditedMonthYear)
                .remove("pattern_lock_enabled")
                .remove("pattern_lock_hash")
                .putBoolean("biometric_enabled", finalUpdated.biometricEnabled)
                .putInt("auto_lock_timeout_seconds", finalUpdated.autoLockTimeoutSeconds)
                .putString("app_language", finalUpdated.language)
                .putString("theme_mode", finalUpdated.themeMode)
                .putString("design_style", finalUpdated.designStyle)
                .putLong("last_backup_time", finalUpdated.lastBackupTimestamp)
                .putBoolean("stealth_mode", finalUpdated.stealthMode)
                .putString("savings_wallet_balance", finalUpdated.savingsWalletBalance.toString())
                .putString("savings_external_balance", finalUpdated.savingsExternalBalance.coerceAtLeast(0.0).toString())
                .putString("savings_goal_amount", finalUpdated.savingsGoalAmount.toString())
                .putString("savings_history_json", finalUpdated.savingsHistoryJson)
                .putBoolean("include_assets_in_savings_total", finalUpdated.includeAssetsInSavingsTotal)
                .putString("gold_asset_holdings_json", finalUpdated.goldAssetHoldingsJson)
                .putString("classic_card_bank_style", finalUpdated.classicCardBankStyle)
                .putString("classic_card_holder", finalUpdated.classicCardHolderName)
                .putString(
                    "classic_card_number",
                    encodeSensitiveOrPreserve("classic_card_number", finalUpdated.classicCardNumber, "", preserved)
                )
                .putString("classic_card_expiry", finalUpdated.classicCardExpiry)
                .putString(
                    "classic_card_cvc",
                    encodeSensitiveOrPreserve("classic_card_cvc", finalUpdated.classicCardCvc, "", preserved)
                )
                .putBoolean("breathing_glow_enabled", finalUpdated.breathingGlowEnabled)
                .putBoolean("screenshot_protection_enabled", finalUpdated.screenshotProtectionEnabled)
                .putString(
                    "vault_keys_json",
                    encodeSensitiveOrPreserve("vault_keys_json", finalUpdated.vaultKeysJson, "[]", preserved)
                )
                .putString(
                    "ccp_accounts_json",
                    encodeSensitiveOrPreserve("ccp_accounts_json", finalUpdated.ccpAccountsJson, "[]", preserved)
                )
                .putString("visa_card_provider", finalUpdated.visaCardProvider)
                .putString("visa_card_holder", finalUpdated.visaCardHolderName)
                .putString(
                    "visa_card_number",
                    encodeSensitiveOrPreserve("visa_card_number", finalUpdated.visaCardNumber, "", preserved)
                )
                .putString("visa_card_expiry", finalUpdated.visaCardExpiry)
                .putString(
                    "visa_card_cvc",
                    encodeSensitiveOrPreserve("visa_card_cvc", finalUpdated.visaCardCvc, "", preserved)
                )
                .putString("visa_card_balance", finalUpdated.visaCardBalance.toString())
                .putBoolean("third_card_enabled", finalUpdated.thirdCardEnabled)
                .putString("third_card_provider", finalUpdated.thirdCardProvider)
                .putString("third_card_holder", finalUpdated.thirdCardHolderName)
                .putString(
                    "third_card_number",
                    encodeSensitiveOrPreserve("third_card_number", finalUpdated.thirdCardNumber, "", preserved)
                )
                .putString("third_card_expiry", finalUpdated.thirdCardExpiry)
                .putString(
                    "third_card_cvc",
                    encodeSensitiveOrPreserve("third_card_cvc", finalUpdated.thirdCardCvc, "", preserved)
                )
                .putString("third_card_balance", finalUpdated.thirdCardBalance.toString())
                .putString("binance_holdings_json", finalUpdated.binanceHoldingsJson)
                .putString("binance_prices_json", finalUpdated.binancePricesJson)
                .putLong("binance_last_price_sync_millis", finalUpdated.binanceLastPriceSyncMillis)
                .putString("square_market_snapshot_json", finalUpdated.squareMarketSnapshotJson)
                .putLong("square_last_price_sync_millis", finalUpdated.squareLastPriceSyncMillis)
                .putString("square_daily_baseline_json", finalUpdated.squareDailyBaselineJson)
                .putString("square_pinned_ids_json", finalUpdated.squarePinnedIdsJson)
                .putInt("square_sync_interval_minutes", finalUpdated.squareSyncIntervalMinutes.coerceIn(0, 1440))
                .putString("square_enabled_source_ids_json", finalUpdated.squareEnabledSourceIdsJson)
                .putBoolean("baridimob_sms_sync_enabled", finalUpdated.baridiMobSmsSyncEnabled)
                .putString("pending_sms_suggestions_json", finalUpdated.pendingSmsSuggestionsJson)
                .putString("processed_sms_keys_json", finalUpdated.processedSmsKeysJson)
                .putLong("sms_sync_baseline_millis", finalUpdated.smsSyncBaselineTimestampMillis)
                .putString("latest_sms_balance_amount", finalUpdated.latestSmsBalanceAmount.toString())
                .putLong("latest_sms_balance_updated_at", finalUpdated.latestSmsBalanceUpdatedAt)
                .putString("latest_sms_balance_snippet", finalUpdated.latestSmsBalanceRawSnippet)
                .putString("sms_balance_history_json", finalUpdated.smsBalanceHistoryJson)
                .putString("detected_sms_taxes_json", finalUpdated.detectedSmsTaxesJson)
                .putString("detected_failed_sms_transactions_json", finalUpdated.detectedFailedSmsTransactionsJson)
                .putString("dismissed_failed_sms_ids_json", finalUpdated.dismissedFailedSmsIdsJson)
                .putBoolean("auto_add_taxes_enabled", finalUpdated.autoAddTaxesEnabled)
                .putLong("auto_add_taxes_baseline_millis", finalUpdated.autoAddTaxesBaselineMillis)
                .putBoolean("has_completed_permissions_onboarding", finalUpdated.hasCompletedPermissionsOnboarding)
                .putBoolean("has_local_account_v1", finalUpdated.hasLocalAccount)
                .putString("local_username_v1", finalUpdated.localUsername)
                .putString("local_wilaya_code_v1", finalUpdated.localWilayaCode)
                .putString("local_wilaya_name_v1", finalUpdated.localWilayaName)
                .putString("local_commune_name_v1", finalUpdated.localCommuneName)
                .putString("card_hub_order_json_v1", finalUpdated.cardHubOrderJson)
                .putString("local_first_name_v1", finalUpdated.firstName)
                .putString("local_last_name_v1", finalUpdated.lastName)
                .putString("profile_avatar_path_v1", finalUpdated.profileAvatarPath)
                .putBoolean("amoled_black_enabled", finalUpdated.amoledBlackEnabled)
                .putString("glass_intensity", finalUpdated.glassIntensity)
                .putString("corner_style", finalUpdated.cornerStyle)
                .putString("font_style_preference", finalUpdated.fontStylePreference)
                .putBoolean("tabular_numbers_enabled", finalUpdated.tabularNumbersEnabled)
                .putString("layout_density", finalUpdated.layoutDensity)
                .putBoolean("reduce_motion_enabled", finalUpdated.reduceMotionEnabled)
                .putBoolean("power_saving_mode_enabled", finalUpdated.powerSavingModeEnabled)
                .putBoolean("haptic_feedback_enabled", finalUpdated.hapticFeedbackEnabled)
                .putBoolean("stealth_on_launch", finalUpdated.stealthOnLaunch)
                .putBoolean("liquid_glass_lab_enabled", finalUpdated.liquidGlassLabEnabled)
                .putFloat("liquid_glass_corner_radius_dp", finalUpdated.liquidGlassCornerRadiusDp.coerceIn(8f, 36f))
                .putFloat("liquid_glass_blur_radius_dp", finalUpdated.liquidGlassBlurRadiusDp.coerceIn(0f, 34f))
                .putFloat("liquid_glass_refraction_strength", finalUpdated.liquidGlassRefractionStrength.coerceIn(0f, 28f))
                .putFloat("liquid_glass_edge_falloff", finalUpdated.liquidGlassEdgeFalloff.coerceIn(0.10f, 0.60f))
                .putFloat("liquid_glass_lens_zoom", finalUpdated.liquidGlassLensZoom.coerceIn(0.90f, 1.15f))
                .putFloat("liquid_glass_refraction_curve", finalUpdated.liquidGlassRefractionCurve.coerceIn(1.0f, 4.0f))
                .putFloat("liquid_glass_chromatic_dispersion", finalUpdated.liquidGlassChromaticDispersion.coerceIn(0.0f, 0.30f))
                .putFloat("liquid_glass_specular_strength", finalUpdated.liquidGlassSpecularStrength.coerceIn(0f, 1.4f))
                .putFloat("liquid_glass_tint_alpha", finalUpdated.liquidGlassTintAlpha.coerceIn(0.12f, 0.78f))
                .putFloat("liquid_glass_accent_glow_alpha", finalUpdated.liquidGlassAccentGlowAlpha.coerceIn(0f, 0.50f))
            if (commitSync) {
                editor.commit()
            } else {
                editor.apply()
            }
            _settingsFlow.value = finalUpdated
        } finally {
            isSelfUpdating = false
        }
    }

    companion object {
        private const val GUEST_PREFS_NAME = "vaultix_guest_prefs"

        fun readLanguageFast(context: Context): String {
            return runCatching {
                val appCtx = context.applicationContext
                when (SessionMetaStore.resolveStartupRealm(appCtx)) {
                    SessionMetaStore.REALM_GUEST -> {
                        appCtx.getSharedPreferences(GUEST_PREFS_NAME, Context.MODE_PRIVATE)
                            .getString("app_language", null)
                            ?: SessionMetaStore.readAuthUiLanguage(appCtx)
                    }
                    SessionMetaStore.REALM_CLOUD -> {
                        val lastUid = SessionMetaStore.getLastCloudUid(appCtx)
                        SessionMetaStore.readCloudMirroredLanguage(appCtx, lastUid)
                            ?: SessionMetaStore.readAuthUiLanguage(appCtx)
                    }
                    else -> SessionMetaStore.readAuthUiLanguage(appCtx)
                }
            }.getOrDefault("en")
        }
    }
}
