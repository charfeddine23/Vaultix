package com.example.data

import android.content.Context
import android.content.SharedPreferences

data class UserSettings(
    val salaryAmount: Double = 85000.0,
    val salaryPayday: Int = 25,
    val salaryEmployer: String = "Enterprise Algiers",
    val salaryAutoCredit: Boolean = true,
    val lastCreditedMonthYear: String = "",
    val biometricEnabled: Boolean = false,
    val autoLockTimeoutSeconds: Int = 30,
    val language: String = "en", // "en" or "ar"
    val themeMode: String = "DARK", // "DARK", "LIGHT", or "SYSTEM"
    val designStyle: String = "AURA_FINTECH", // "AURA_FINTECH", "LIQUID_GLASS", "NEUMORPHISM", etc.
    val lastBackupTimestamp: Long = 0L,
    val stealthMode: Boolean = false,
    val savingsWalletBalance: Double = 0.0,
    val savingsExternalBalance: Double = 0.0,
    val savingsGoalAmount: Double = 0.0,
    val savingsHistoryJson: String = "[]",
    val includeAssetsInSavingsTotal: Boolean = false,
    val goldAssetHoldingsJson: String = "[]",
    val classicCardBankStyle: String = "EDAHABIA",
    val classicCardHolderName: String = "CARDHOLDER",
    val classicCardNumber: String = "",
    val classicCardExpiry: String = "11/29",
    val classicCardCvc: String = "",
    val breathingGlowEnabled: Boolean = true,
    val screenshotProtectionEnabled: Boolean = false,
    val vaultKeysJson: String = "[]",
    val ccpAccountsJson: String = "[]",
    val visaCardProvider: String = "DEFAULT", // "DEFAULT", "REDOTPAY", "BYBIT", "BINANCE"
    val visaCardHolderName: String = "CARDHOLDER",
    val visaCardNumber: String = "",
    val visaCardExpiry: String = "08/28",
    val visaCardCvc: String = "",
    val visaCardBalance: Double = 0.0,
    val thirdCardEnabled: Boolean = false,
    val thirdCardProvider: String = "BINANCE", // "DEFAULT", "REDOTPAY", "BYBIT", "BINANCE"
    val thirdCardHolderName: String = "CARDHOLDER",
    val thirdCardNumber: String = "",
    val thirdCardExpiry: String = "08/28",
    val thirdCardCvc: String = "",
    val thirdCardBalance: Double = 0.0,
    val binanceHoldingsJson: String = "[]",
    val binancePricesJson: String = "[]",
    val binanceLastPriceSyncMillis: Long = 0L,
    val squareMarketSnapshotJson: String = "",
    val squareLastPriceSyncMillis: Long = 0L,
    val squareDailyBaselineJson: String = "",
    val squarePinnedIdsJson: String = "[\"XAU_SPOT\",\"XAU_24K\",\"XAU_18K\",\"EUR\",\"USD\"]",
    val squareSyncIntervalMinutes: Int = 60,
    val squareEnabledSourceIdsJson: String = "",
    val baridiMobSmsSyncEnabled: Boolean = true,
    val pendingSmsSuggestionsJson: String = "[]",
    val processedSmsKeysJson: String = "[]",
    val smsSyncBaselineTimestampMillis: Long = 0L,
    val latestSmsBalanceAmount: Double = -1.0,
    val latestSmsBalanceUpdatedAt: Long = 0L,
    val latestSmsBalanceRawSnippet: String = "",
    val smsBalanceHistoryJson: String = "[]",
    val detectedSmsTaxesJson: String = "[]",
    val detectedFailedSmsTransactionsJson: String = "[]",
    val dismissedFailedSmsIdsJson: String = "[]",
    val autoAddTaxesEnabled: Boolean = false,
    val autoAddTaxesBaselineMillis: Long = 0L,
    val hasCompletedPermissionsOnboarding: Boolean = false,
    val hasLocalAccount: Boolean = false,
    val localUsername: String = "",
    val localWilayaCode: String = "",
    val localWilayaName: String = "",
    val localCommuneName: String = "",
    val cardHubOrderJson: String = CardHubOrder.DEFAULT_JSON,
    val firstName: String = "",
    val lastName: String = "",
    val profileAvatarPath: String = "",
    val amoledBlackEnabled: Boolean = false,
    val glassIntensity: String = "BALANCED", // "TRANSLUCENT", "BALANCED", "SOLID"
    val cornerStyle: String = "ROUNDED", // "SHARP", "MEDIUM", "ROUNDED", "PILL"
    val fontStylePreference: String = "DEFAULT", // "DEFAULT", "MODERN", "ROUNDED", "MONO"
    val tabularNumbersEnabled: Boolean = false,
    val layoutDensity: String = "COMFORTABLE", // "COMPACT", "COMFORTABLE", "LARGE"
    val reduceMotionEnabled: Boolean = false,
    val powerSavingModeEnabled: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true,
    val stealthOnLaunch: Boolean = false,
    val liquidGlassLabEnabled: Boolean = false,
    val liquidGlassCornerRadiusDp: Float = 26f,
    val liquidGlassBlurRadiusDp: Float = 22f,
    val liquidGlassRefractionStrength: Float = 16f,
    val liquidGlassEdgeFalloff: Float = 0.28f,
    val liquidGlassLensZoom: Float = 1.04f,
    val liquidGlassRefractionCurve: Float = 2.2f,
    val liquidGlassChromaticDispersion: Float = 0.08f,
    val liquidGlassSpecularStrength: Float = 0.85f,
    val liquidGlassTintAlpha: Float = 0.40f,
    val liquidGlassAccentGlowAlpha: Float = 0.24f
)

enum class PrefsPersistenceMode {
    GUEST_LOCAL,
    CLOUD_MEMORY,
    SIGNED_OUT
}

object SessionMetaStore {
    private const val META_PREFS_NAME = "vaultix_session_meta"
    private const val AUTH_UI_PREFS_NAME = "vaultix_auth_ui_prefs"
    private const val CLOUD_APPEARANCE_PREFS_NAME = "vaultix_cloud_appearance_mirror"
    private const val LEGACY_SHARED_PREFS_NAME = "salerypelse_prefs"

    const val REALM_NONE = "NONE"
    const val REALM_GUEST = "GUEST"
    const val REALM_CLOUD = "CLOUD"

    private fun metaPrefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(META_PREFS_NAME, Context.MODE_PRIVATE)

    private fun authUiPrefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(AUTH_UI_PREFS_NAME, Context.MODE_PRIVATE)

    private fun cloudAppearancePrefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(CLOUD_APPEARANCE_PREFS_NAME, Context.MODE_PRIVATE)

    fun getSessionRealm(context: Context): String =
        metaPrefs(context).getString("session_realm", "").orEmpty()

    fun setSessionRealm(context: Context, realm: String, cloudUid: String = "") {
        metaPrefs(context).edit()
            .putString("session_realm", realm)
            .putString("cloud_uid", if (realm == REALM_CLOUD) cloudUid else "")
            .commit()
    }

    fun getLastCloudUid(context: Context): String =
        metaPrefs(context).getString("cloud_uid", "").orEmpty()

    fun isExplicitGoogleSignedOut(context: Context): Boolean =
        metaPrefs(context).getBoolean("google_explicit_signed_out", false)

    fun setExplicitGoogleSignedOut(context: Context, value: Boolean) {
        metaPrefs(context).edit().putBoolean("google_explicit_signed_out", value).commit()
    }

    fun getLastCloudSyncMillis(context: Context): Long =
        metaPrefs(context).getLong("last_cloud_sync_millis", 0L)

    fun setLastCloudSyncMillis(context: Context, millis: Long) {
        metaPrefs(context).edit().putLong("last_cloud_sync_millis", millis).commit()
    }

    fun hasCloudBiometricGate(context: Context, uid: String): Boolean {
        if (uid.isBlank()) return false
        return metaPrefs(context).contains("cloud_biometric_gate_$uid")
    }

    fun isCloudBiometricGateEnabled(context: Context, uid: String): Boolean {
        if (uid.isBlank()) return false
        return metaPrefs(context).getBoolean("cloud_biometric_gate_$uid", false)
    }

    fun setCloudBiometricGate(context: Context, uid: String, enabled: Boolean) {
        if (uid.isBlank()) return
        metaPrefs(context).edit().putBoolean("cloud_biometric_gate_$uid", enabled).commit()
    }

    fun clearCloudBiometricGate(context: Context, uid: String) {
        if (uid.isBlank()) return
        metaPrefs(context).edit().remove("cloud_biometric_gate_$uid").commit()
    }

    fun getQuickAccountActive(context: Context): Boolean =
        metaPrefs(context).getBoolean("saved_quick_account_active", false)

    fun getQuickAccountName(context: Context): String =
        metaPrefs(context).getString("saved_quick_account_name", "").orEmpty()

    fun getQuickAccountEmail(context: Context): String =
        metaPrefs(context).getString("saved_quick_account_email", "").orEmpty()

    fun getQuickAccountIsCloud(context: Context): Boolean =
        metaPrefs(context).getBoolean("saved_quick_account_is_cloud", false)

    fun getQuickAccountUid(context: Context): String =
        metaPrefs(context).getString("saved_quick_account_uid", "").orEmpty()

    fun saveQuickAccount(
        context: Context,
        displayName: String,
        email: String = "",
        isCloudLinked: Boolean = false,
        uid: String = ""
    ) {
        metaPrefs(context).edit()
            .putBoolean("saved_quick_account_active", true)
            .putString("saved_quick_account_name", displayName)
            .putString("saved_quick_account_email", email)
            .putBoolean("saved_quick_account_is_cloud", isCloudLinked)
            .putString("saved_quick_account_uid", uid)
            .commit()
    }

    fun clearQuickAccount(context: Context) {
        metaPrefs(context).edit()
            .putBoolean("saved_quick_account_active", false)
            .remove("saved_quick_account_name")
            .remove("saved_quick_account_email")
            .remove("saved_quick_account_is_cloud")
            .remove("saved_quick_account_uid")
            .commit()
    }

    fun readAuthUiLanguage(context: Context): String =
        authUiPrefs(context).getString("auth_ui_language", "en") ?: "en"

    fun readAuthUiThemeMode(context: Context): String =
        authUiPrefs(context).getString("auth_ui_theme_mode", "DARK") ?: "DARK"

    fun writeAuthUiPreferences(context: Context, language: String? = null, themeMode: String? = null) {
        authUiPrefs(context).edit().apply {
            if (language != null) putString("auth_ui_language", language)
            if (themeMode != null) putString("auth_ui_theme_mode", themeMode)
        }.commit()
    }

    fun resetAuthUiPreferences(context: Context) {
        authUiPrefs(context).edit().clear().commit()
    }

    fun saveCloudAppearanceMirror(
        context: Context,
        uid: String,
        settings: UserSettings,
        commitSync: Boolean = false
    ) {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) return
        val editor = cloudAppearancePrefs(context).edit()
            .putBoolean("${cleanUid}_has_mirror", true)
            .putString("${cleanUid}_language", settings.language)
            .putString("${cleanUid}_theme_mode", settings.themeMode)
            .putString("${cleanUid}_design_style", settings.designStyle)
            .putBoolean("${cleanUid}_amoled_black", settings.amoledBlackEnabled)
            .putString("${cleanUid}_glass_intensity", settings.glassIntensity)
            .putString("${cleanUid}_corner_style", settings.cornerStyle)
            .putString("${cleanUid}_font_style", settings.fontStylePreference)
            .putBoolean("${cleanUid}_tabular_numbers", settings.tabularNumbersEnabled)
            .putString("${cleanUid}_layout_density", settings.layoutDensity)
            .putBoolean("${cleanUid}_reduce_motion", settings.reduceMotionEnabled)
            .putBoolean("${cleanUid}_power_saving", settings.powerSavingModeEnabled)
            .putBoolean("${cleanUid}_haptic_feedback", settings.hapticFeedbackEnabled)
            .putBoolean("${cleanUid}_stealth_mode", settings.stealthMode)
            .putBoolean("${cleanUid}_stealth_on_launch", settings.stealthOnLaunch)
            .putBoolean("${cleanUid}_breathing_glow", settings.breathingGlowEnabled)
            .putBoolean("${cleanUid}_screenshot_protection", settings.screenshotProtectionEnabled)
            .putInt("${cleanUid}_auto_lock_timeout", settings.autoLockTimeoutSeconds)
            .putString("${cleanUid}_card_hub_order", settings.cardHubOrderJson)
            .putString("${cleanUid}_classic_card_bank_style", settings.classicCardBankStyle)
            .putString("${cleanUid}_classic_card_expiry", settings.classicCardExpiry)
            .putString("${cleanUid}_visa_card_provider", settings.visaCardProvider)
            .putString("${cleanUid}_visa_card_expiry", settings.visaCardExpiry)
            .putBoolean("${cleanUid}_third_card_enabled", settings.thirdCardEnabled)
            .putString("${cleanUid}_third_card_provider", settings.thirdCardProvider)
            .putString("${cleanUid}_third_card_expiry", settings.thirdCardExpiry)
            .putBoolean("${cleanUid}_include_assets_in_savings", settings.includeAssetsInSavingsTotal)
            .putBoolean("${cleanUid}_sms_sync_enabled", settings.baridiMobSmsSyncEnabled)
            .putBoolean("${cleanUid}_auto_add_taxes_enabled", settings.autoAddTaxesEnabled)
            .putLong("${cleanUid}_auto_add_taxes_baseline", settings.autoAddTaxesBaselineMillis)
            .putLong("${cleanUid}_sms_sync_baseline", settings.smsSyncBaselineTimestampMillis)
            .putString("${cleanUid}_salary_amount", settings.salaryAmount.toString())
            .putInt("${cleanUid}_salary_payday", settings.salaryPayday)
            .putString("${cleanUid}_salary_employer", settings.salaryEmployer)
            .putBoolean("${cleanUid}_salary_auto_credit", settings.salaryAutoCredit)
            .putString("${cleanUid}_square_pinned_ids", settings.squarePinnedIdsJson)
            .putInt("${cleanUid}_square_sync_interval", settings.squareSyncIntervalMinutes.coerceIn(0, 1440))
            .putString("${cleanUid}_square_enabled_sources", settings.squareEnabledSourceIdsJson)
            .putBoolean("${cleanUid}_permissions_onboarded", settings.hasCompletedPermissionsOnboarding)
            .putLong("${cleanUid}_last_backup_ts", settings.lastBackupTimestamp)
            .putBoolean("${cleanUid}_lg_lab_enabled", settings.liquidGlassLabEnabled)
            .putFloat("${cleanUid}_lg_corner_radius", settings.liquidGlassCornerRadiusDp.coerceIn(8f, 36f))
            .putFloat("${cleanUid}_lg_blur_radius", settings.liquidGlassBlurRadiusDp.coerceIn(0f, 34f))
            .putFloat("${cleanUid}_lg_refraction", settings.liquidGlassRefractionStrength.coerceIn(0f, 28f))
            .putFloat("${cleanUid}_lg_edge_falloff", settings.liquidGlassEdgeFalloff.coerceIn(0.10f, 0.60f))
            .putFloat("${cleanUid}_lg_lens_zoom", settings.liquidGlassLensZoom.coerceIn(0.90f, 1.15f))
            .putFloat("${cleanUid}_lg_refraction_curve", settings.liquidGlassRefractionCurve.coerceIn(1.0f, 4.0f))
            .putFloat("${cleanUid}_lg_dispersion", settings.liquidGlassChromaticDispersion.coerceIn(0.0f, 0.30f))
            .putFloat("${cleanUid}_lg_specular", settings.liquidGlassSpecularStrength.coerceIn(0f, 1.4f))
            .putFloat("${cleanUid}_lg_tint_alpha", settings.liquidGlassTintAlpha.coerceIn(0.12f, 0.78f))
            .putFloat("${cleanUid}_lg_accent_glow", settings.liquidGlassAccentGlowAlpha.coerceIn(0f, 0.50f))
        if (commitSync) {
            editor.commit()
        } else {
            editor.apply()
        }
    }

    fun readCloudMirroredLanguage(context: Context, uid: String): String? {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) return null
        val prefs = cloudAppearancePrefs(context)
        if (!prefs.getBoolean("${cleanUid}_has_mirror", false)) return null
        return prefs.getString("${cleanUid}_language", null)?.takeIf { it == "ar" || it == "en" }
    }

    fun applyCloudAppearanceMirror(
        context: Context,
        uid: String,
        base: UserSettings
    ): UserSettings {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) return base
        val prefs = cloudAppearancePrefs(context)
        if (!prefs.getBoolean("${cleanUid}_has_mirror", false)) return base
        fun safeFloat(key: String, default: Float, min: Float, max: Float): Float {
            val v = runCatching { prefs.getFloat(key, default) }.getOrDefault(default)
            return if (v.isFinite()) v.coerceIn(min, max) else default
        }
        val parsedSalaryAmount = prefs.getString("${cleanUid}_salary_amount", null)
            ?.toDoubleOrNull()
            ?.takeIf { it.isFinite() && it >= 0.0 }
            ?: base.salaryAmount
        return base.copy(
            language = prefs.getString("${cleanUid}_language", base.language)
                ?.takeIf { it == "ar" || it == "en" } ?: base.language,
            themeMode = prefs.getString("${cleanUid}_theme_mode", base.themeMode)
                ?.takeIf { it in setOf("DARK", "LIGHT", "SYSTEM") } ?: base.themeMode,
            designStyle = prefs.getString("${cleanUid}_design_style", base.designStyle)
                ?.takeIf { it.isNotBlank() } ?: base.designStyle,
            amoledBlackEnabled = prefs.getBoolean("${cleanUid}_amoled_black", base.amoledBlackEnabled),
            glassIntensity = prefs.getString("${cleanUid}_glass_intensity", base.glassIntensity)
                ?.takeIf { it in setOf("TRANSLUCENT", "BALANCED", "SOLID") } ?: base.glassIntensity,
            cornerStyle = prefs.getString("${cleanUid}_corner_style", base.cornerStyle)
                ?.takeIf { it in setOf("SHARP", "MEDIUM", "ROUNDED", "PILL") } ?: base.cornerStyle,
            fontStylePreference = prefs.getString("${cleanUid}_font_style", base.fontStylePreference)
                ?.takeIf { it in setOf("DEFAULT", "MODERN", "ROUNDED", "MONO") } ?: base.fontStylePreference,
            tabularNumbersEnabled = prefs.getBoolean("${cleanUid}_tabular_numbers", base.tabularNumbersEnabled),
            layoutDensity = prefs.getString("${cleanUid}_layout_density", base.layoutDensity)
                ?.takeIf { it in setOf("COMPACT", "COMFORTABLE", "LARGE") } ?: base.layoutDensity,
            reduceMotionEnabled = prefs.getBoolean("${cleanUid}_reduce_motion", base.reduceMotionEnabled),
            powerSavingModeEnabled = prefs.getBoolean("${cleanUid}_power_saving", base.powerSavingModeEnabled),
            hapticFeedbackEnabled = prefs.getBoolean("${cleanUid}_haptic_feedback", base.hapticFeedbackEnabled),
            stealthMode = prefs.getBoolean("${cleanUid}_stealth_mode", base.stealthMode),
            stealthOnLaunch = prefs.getBoolean("${cleanUid}_stealth_on_launch", base.stealthOnLaunch),
            breathingGlowEnabled = prefs.getBoolean("${cleanUid}_breathing_glow", base.breathingGlowEnabled),
            screenshotProtectionEnabled = prefs.getBoolean("${cleanUid}_screenshot_protection", base.screenshotProtectionEnabled),
            autoLockTimeoutSeconds = prefs.getInt("${cleanUid}_auto_lock_timeout", base.autoLockTimeoutSeconds),
            cardHubOrderJson = prefs.getString("${cleanUid}_card_hub_order", base.cardHubOrderJson)
                ?.takeIf { it.isNotBlank() } ?: base.cardHubOrderJson,
            classicCardBankStyle = prefs.getString("${cleanUid}_classic_card_bank_style", base.classicCardBankStyle)
                ?.takeIf { it.isNotBlank() } ?: base.classicCardBankStyle,
            classicCardExpiry = prefs.getString("${cleanUid}_classic_card_expiry", base.classicCardExpiry)
                ?.takeIf { it.isNotBlank() } ?: base.classicCardExpiry,
            visaCardProvider = prefs.getString("${cleanUid}_visa_card_provider", base.visaCardProvider)
                ?.takeIf { it.isNotBlank() } ?: base.visaCardProvider,
            visaCardExpiry = prefs.getString("${cleanUid}_visa_card_expiry", base.visaCardExpiry)
                ?.takeIf { it.isNotBlank() } ?: base.visaCardExpiry,
            thirdCardEnabled = prefs.getBoolean("${cleanUid}_third_card_enabled", base.thirdCardEnabled),
            thirdCardProvider = prefs.getString("${cleanUid}_third_card_provider", base.thirdCardProvider)
                ?.takeIf { it.isNotBlank() } ?: base.thirdCardProvider,
            thirdCardExpiry = prefs.getString("${cleanUid}_third_card_expiry", base.thirdCardExpiry)
                ?.takeIf { it.isNotBlank() } ?: base.thirdCardExpiry,
            includeAssetsInSavingsTotal = prefs.getBoolean("${cleanUid}_include_assets_in_savings", base.includeAssetsInSavingsTotal),
            baridiMobSmsSyncEnabled = prefs.getBoolean("${cleanUid}_sms_sync_enabled", base.baridiMobSmsSyncEnabled),
            autoAddTaxesEnabled = prefs.getBoolean("${cleanUid}_auto_add_taxes_enabled", base.autoAddTaxesEnabled),
            autoAddTaxesBaselineMillis = prefs.getLong("${cleanUid}_auto_add_taxes_baseline", base.autoAddTaxesBaselineMillis),
            smsSyncBaselineTimestampMillis = prefs.getLong("${cleanUid}_sms_sync_baseline", base.smsSyncBaselineTimestampMillis),
            salaryAmount = parsedSalaryAmount,
            salaryPayday = prefs.getInt("${cleanUid}_salary_payday", base.salaryPayday).coerceIn(1, 31),
            salaryEmployer = prefs.getString("${cleanUid}_salary_employer", base.salaryEmployer)
                ?: base.salaryEmployer,
            salaryAutoCredit = prefs.getBoolean("${cleanUid}_salary_auto_credit", base.salaryAutoCredit),
            squarePinnedIdsJson = prefs.getString("${cleanUid}_square_pinned_ids", base.squarePinnedIdsJson)
                ?.takeIf { it.isNotBlank() } ?: base.squarePinnedIdsJson,
            squareSyncIntervalMinutes = prefs.getInt("${cleanUid}_square_sync_interval", base.squareSyncIntervalMinutes).coerceIn(0, 1440),
            squareEnabledSourceIdsJson = prefs.getString("${cleanUid}_square_enabled_sources", base.squareEnabledSourceIdsJson)
                ?: base.squareEnabledSourceIdsJson,
            hasCompletedPermissionsOnboarding = prefs.getBoolean("${cleanUid}_permissions_onboarded", base.hasCompletedPermissionsOnboarding),
            lastBackupTimestamp = prefs.getLong("${cleanUid}_last_backup_ts", base.lastBackupTimestamp),
            liquidGlassLabEnabled = prefs.getBoolean("${cleanUid}_lg_lab_enabled", base.liquidGlassLabEnabled),
            liquidGlassCornerRadiusDp = safeFloat("${cleanUid}_lg_corner_radius", base.liquidGlassCornerRadiusDp, 8f, 36f),
            liquidGlassBlurRadiusDp = safeFloat("${cleanUid}_lg_blur_radius", base.liquidGlassBlurRadiusDp, 0f, 34f),
            liquidGlassRefractionStrength = safeFloat("${cleanUid}_lg_refraction", base.liquidGlassRefractionStrength, 0f, 28f),
            liquidGlassEdgeFalloff = safeFloat("${cleanUid}_lg_edge_falloff", base.liquidGlassEdgeFalloff, 0.10f, 0.60f),
            liquidGlassLensZoom = safeFloat("${cleanUid}_lg_lens_zoom", base.liquidGlassLensZoom, 0.90f, 1.15f),
            liquidGlassRefractionCurve = safeFloat("${cleanUid}_lg_refraction_curve", base.liquidGlassRefractionCurve, 1.0f, 4.0f),
            liquidGlassChromaticDispersion = safeFloat("${cleanUid}_lg_dispersion", base.liquidGlassChromaticDispersion, 0.0f, 0.30f),
            liquidGlassSpecularStrength = safeFloat("${cleanUid}_lg_specular", base.liquidGlassSpecularStrength, 0f, 1.4f),
            liquidGlassTintAlpha = safeFloat("${cleanUid}_lg_tint_alpha", base.liquidGlassTintAlpha, 0.12f, 0.78f),
            liquidGlassAccentGlowAlpha = safeFloat("${cleanUid}_lg_accent_glow", base.liquidGlassAccentGlowAlpha, 0f, 0.50f)
        )
    }

    fun clearCloudAppearanceMirror(context: Context, uid: String) {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) return
        val prefs = cloudAppearancePrefs(context)
        val prefix = "${cleanUid}_"
        val editor = prefs.edit()
        for (k in prefs.all.keys) {
            if (k.startsWith(prefix)) {
                editor.remove(k)
            }
        }
        editor.commit()
    }

    fun purgeLegacySharedStorageOnce(context: Context) {
        val meta = metaPrefs(context)
        if (meta.getBoolean("legacy_shared_storage_purged_v1", false)) return
        val appCtx = context.applicationContext
        val legacyPrefs = appCtx.getSharedPreferences(LEGACY_SHARED_PREFS_NAME, Context.MODE_PRIVATE)
        if (!meta.contains("google_explicit_signed_out") && legacyPrefs.contains("google_explicit_signed_out")) {
            meta.edit()
                .putBoolean(
                    "google_explicit_signed_out",
                    legacyPrefs.getBoolean("google_explicit_signed_out", false)
                )
                .commit()
        }
        legacyPrefs.edit().clear().commit()
        AppDatabase.deleteLegacySharedDatabaseIfPresent(appCtx)
        runCatching { java.io.File(appCtx.filesDir, "profile_avatar.jpg").delete() }
        meta.edit().putBoolean("legacy_shared_storage_purged_v1", true).commit()
    }

    fun resolveStartupRealm(context: Context): String {
        val appCtx = context.applicationContext
        purgeLegacySharedStorageOnce(appCtx)
        return when (getSessionRealm(appCtx)) {
            REALM_CLOUD -> REALM_CLOUD
            REALM_NONE -> REALM_NONE
            REALM_GUEST -> REALM_GUEST
            else -> {
                val guestHasAccount = appCtx
                    .getSharedPreferences("vaultix_guest_prefs", Context.MODE_PRIVATE)
                    .getBoolean("has_local_account_v1", false)
                if (guestHasAccount) REALM_GUEST else REALM_NONE
            }
        }
    }
}
