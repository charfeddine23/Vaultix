package com.example.viewmodel

import android.app.Application
import com.example.data.SessionMetaStore
import com.example.data.VaultDisplayStateStore
import com.example.cloud.CloudPendingSyncCache


fun VaultixViewModel.suppressNextAutoLockForExternalFlow() {
    suppressNextAutoLockOnce = true
}

fun VaultixViewModel.onAppBackgrounded() {
    collapseAllVaultContainersForSecurity()
    backgroundedAtMillis = System.currentTimeMillis()
    flushPendingSettingsSync()
    flushPendingCloudChangesAsync()
}

internal fun VaultixViewModel.flushPendingSettingsSync() {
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
                context = getApplication<Application>(),
                uid = uid,
                settings = currentCfg,
                markAppearanceDirty = appDirty,
                commitSync = true,
                dirtyFields = snapshotDirty
            )
        }
    }
}

fun VaultixViewModel.onAppForegrounded() {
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

fun VaultixViewModel.lockApp() {
    collapseAllVaultContainersForSecurity()
    com.example.security.ClipboardSecurityHelper.clearIfSensitiveActive(getApplication<Application>())
    val cfg = settings.value
    if (cfg.stealthOnLaunch && !cfg.stealthMode) {
        prefsManager.updateSettings { it.copy(stealthMode = true) }
    }
    if (cfg.biometricEnabled) {
        _isAppLocked.value = true
    }
}

fun VaultixViewModel.toggleKeyExpanded(keyId: String) {
    _expandedKeyIds.value = if (keyId in _expandedKeyIds.value) {
        _expandedKeyIds.value - keyId
    } else {
        _expandedKeyIds.value + keyId
    }
}

fun VaultixViewModel.collapseAllKeys() {
    _expandedKeyIds.value = emptySet()
    _revealedKeyIds.value = emptySet()
}

fun VaultixViewModel.toggleKeyRevealed(keyId: String) {
    _revealedKeyIds.value = if (keyId in _revealedKeyIds.value) {
        _revealedKeyIds.value - keyId
    } else {
        _revealedKeyIds.value + keyId
    }
}

fun VaultixViewModel.toggleCcpExpanded(accountId: String) {
    _expandedCcpIds.value = if (accountId in _expandedCcpIds.value) {
        _expandedCcpIds.value - accountId
    } else {
        _expandedCcpIds.value + accountId
    }
}

fun VaultixViewModel.collapseAllCcps() {
    _expandedCcpIds.value = emptySet()
}

fun VaultixViewModel.toggleCcpHidden(accountId: String) {
    val next = if (accountId in _hiddenCcpIds.value) {
        _hiddenCcpIds.value - accountId
    } else {
        _hiddenCcpIds.value + accountId
    }
    _hiddenCcpIds.value = next
    VaultDisplayStateStore.setHiddenCcpIds(getApplication<Application>(), activeVaultSessionKey.value, next)
}

fun VaultixViewModel.collapseAllVaultContainersForSecurity() {
    _expandedKeyIds.value = emptySet()
    _revealedKeyIds.value = emptySet()
    _expandedCcpIds.value = emptySet()
}

fun VaultixViewModel.setBiometricEnabled(enabled: Boolean) {
    prefsManager.updateSettings(commitSync = true) { it.copy(biometricEnabled = enabled) }
    val uid = _activeCloudUid.value
    if (_storageRealm.value == StorageRealm.CLOUD_MEMORY && uid.isNotBlank()) {
        SessionMetaStore.setCloudBiometricGate(getApplication<Application>(), uid, enabled)
    }
}

fun VaultixViewModel.setAutoLockTimeoutSeconds(seconds: Int) {
    val normalized = when (seconds) {
        -1, 0, 30, 60, 300 -> seconds
        else -> 30
    }
    prefsManager.updateSettings(commitSync = true) { it.copy(autoLockTimeoutSeconds = normalized) }
}

fun VaultixViewModel.unlockAppByBiometrics() {
    userInteractedWithLockThisLaunch = true
    backgroundedAtMillis = 0L
    val cfg = settings.value
    if (cfg.stealthOnLaunch && !cfg.stealthMode) {
        prefsManager.updateSettings(commitSync = true) { it.copy(stealthMode = true) }
    }
    _isAppLocked.value = false
}

fun VaultixViewModel.disableBiometricsAndUnlock() {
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
        SessionMetaStore.setCloudBiometricGate(getApplication<Application>(), uid, false)
    }
    _isAppLocked.value = false
}

// Appearance & Localization
fun VaultixViewModel.setLanguage(lang: String) {
    prefsManager.updateSettings(commitSync = false) { it.copy(language = lang) }
}

fun VaultixViewModel.setThemeMode(mode: String) {
    prefsManager.updateSettings(commitSync = false) { it.copy(themeMode = mode) }
}

fun VaultixViewModel.setDesignStyle(style: String) {
    prefsManager.updateSettings(commitSync = false) { it.copy(designStyle = style) }
}

fun VaultixViewModel.setBreathingGlowEnabled(enabled: Boolean) {
    prefsManager.updateSettings(commitSync = false) { it.copy(breathingGlowEnabled = enabled) }
}

fun VaultixViewModel.setAmoledBlackEnabled(enabled: Boolean) {
    prefsManager.updateSettings(commitSync = false) { it.copy(amoledBlackEnabled = enabled) }
}

fun VaultixViewModel.setGlassIntensity(intensity: String) {
    val valid = intensity.takeIf { it in setOf("TRANSLUCENT", "BALANCED", "SOLID") } ?: "BALANCED"
    prefsManager.updateSettings(commitSync = false) { it.copy(glassIntensity = valid) }
}

fun VaultixViewModel.setCornerStyle(style: String) {
    val valid = style.takeIf { it in setOf("SHARP", "MEDIUM", "ROUNDED", "PILL") } ?: "ROUNDED"
    prefsManager.updateSettings(commitSync = false) { it.copy(cornerStyle = valid) }
}

fun VaultixViewModel.setFontStylePreference(fontStyle: String) {
    val valid = fontStyle.takeIf { it in setOf("DEFAULT", "MODERN", "ROUNDED", "MONO") } ?: "DEFAULT"
    prefsManager.updateSettings(commitSync = false) { it.copy(fontStylePreference = valid) }
}

fun VaultixViewModel.setTabularNumbersEnabled(enabled: Boolean) {
    prefsManager.updateSettings(commitSync = false) { it.copy(tabularNumbersEnabled = enabled) }
}

fun VaultixViewModel.setLayoutDensity(density: String) {
    val valid = density.takeIf { it in setOf("COMPACT", "COMFORTABLE", "LARGE") } ?: "COMFORTABLE"
    prefsManager.updateSettings(commitSync = false) { it.copy(layoutDensity = valid) }
}

fun VaultixViewModel.setReduceMotionEnabled(enabled: Boolean) {
    prefsManager.updateSettings(commitSync = false) { it.copy(reduceMotionEnabled = enabled) }
}

fun VaultixViewModel.setPowerSavingModeEnabled(enabled: Boolean) {
    prefsManager.updateSettings(commitSync = false) { it.copy(powerSavingModeEnabled = enabled) }
}

fun VaultixViewModel.setHapticFeedbackEnabled(enabled: Boolean) {
    prefsManager.updateSettings(commitSync = false) { it.copy(hapticFeedbackEnabled = enabled) }
}

fun VaultixViewModel.setStealthOnLaunch(enabled: Boolean) {
    prefsManager.updateSettings(commitSync = false) { it.copy(stealthOnLaunch = enabled) }
}

fun VaultixViewModel.setLiquidGlassLabEnabled(enabled: Boolean) {
    prefsManager.updateSettings(commitSync = true) { it.copy(liquidGlassLabEnabled = enabled) }
}

fun VaultixViewModel.updateLiquidGlassLabOptics(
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

fun VaultixViewModel.resetLiquidGlassLabOptics() {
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

fun VaultixViewModel.resetAppearanceSettings() {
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

fun VaultixViewModel.setScreenshotProtectionEnabled(enabled: Boolean) {
    prefsManager.updateSettings(commitSync = true) { it.copy(screenshotProtectionEnabled = enabled) }
}
