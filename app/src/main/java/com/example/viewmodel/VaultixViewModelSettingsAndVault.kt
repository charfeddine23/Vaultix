package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.example.data.CcpAccountEntry
import com.example.data.HubVaultCodec
import com.example.data.SavingsHistoryCodec
import com.example.data.SavingsMovementEntry
import com.example.data.SavingsMovementType
import com.example.data.SessionMetaStore
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.data.VaultAppPresets
import com.example.data.VaultDisplayStateStore
import com.example.data.VaultKeyEntry
import com.example.ui.i18n.formatDzdAmount
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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

fun VaultixViewModel.addVaultKey(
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

fun VaultixViewModel.updateVaultKey(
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

fun VaultixViewModel.togglePinVaultKey(keyId: String) {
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

fun VaultixViewModel.deleteVaultKey(keyId: String) {
    _expandedKeyIds.value = _expandedKeyIds.value - keyId
    _revealedKeyIds.value = _revealedKeyIds.value - keyId
    prefsManager.updateSettings(commitSync = true) { current ->
        val updated = HubVaultCodec.parseVaultKeys(current.vaultKeysJson).filterNot { it.id == keyId }
        current.copy(vaultKeysJson = HubVaultCodec.encodeVaultKeys(updated))
    }
}

fun VaultixViewModel.addCcpAccount(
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

fun VaultixViewModel.updateCcpAccount(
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

fun VaultixViewModel.togglePinCcpAccount(accountId: String) {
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

fun VaultixViewModel.deleteCcpAccount(accountId: String) {
    _expandedCcpIds.value = _expandedCcpIds.value - accountId
    val nextHidden = _hiddenCcpIds.value - accountId
    _hiddenCcpIds.value = nextHidden
    VaultDisplayStateStore.setHiddenCcpIds(getApplication<Application>(), activeVaultSessionKey.value, nextHidden)
    prefsManager.updateSettings(commitSync = true) { current ->
        val updated = HubVaultCodec.parseCcpAccounts(current.ccpAccountsJson).filterNot { it.id == accountId }
        current.copy(ccpAccountsJson = HubVaultCodec.encodeCcpAccounts(updated))
    }
}

// Stealth Mode (Privacy / Shake to Hide)
fun VaultixViewModel.toggleStealthMode(): Boolean {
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
fun VaultixViewModel.transferToSavings(amount: Double, note: String = "") =
    depositToSavings(amount = amount, note = note, fromExternal = false)

fun VaultixViewModel.depositToSavings(amount: Double, note: String = "", fromExternal: Boolean = false) {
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

fun VaultixViewModel.withdrawFromSavings(amount: Double, note: String = "") {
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

fun VaultixViewModel.spendFromSavings(amount: Double, title: String, category: String, note: String) {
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
    val savingsTagNote = if (isAr) {
        if (note.isNotBlank()) "تم الصرف من محفظة الادخار • $note" else "تم الصرف مباشرة من محفظة الادخار"
    } else {
        if (note.isNotBlank()) "Paid from Savings Wallet • $note" else "Paid directly from Savings Wallet"
    }

    viewModelScope.launch {
        // 1. Record in Expenses page first so the savings ledger entry stores the linked transaction ID
        val insertedTxId = withContext(Dispatchers.IO) {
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
        }.takeIf { it > 0L }

        val entry = SavingsMovementEntry(
            type = SavingsMovementType.SPEND,
            amount = amount,
            title = resolvedTitle,
            note = note,
            linkedTransactionId = insertedTxId
        )

        // 2. Deduct directly from savings balance & record in history
        prefsManager.updateSettings(commitSync = true) { current ->
            val updated = (current.savingsWalletBalance - amount).coerceAtLeast(0.0)
            current.copy(
                savingsWalletBalance = updated,
                savingsHistoryJson = SavingsHistoryCodec.prepend(current.savingsHistoryJson, entry)
            )
        }
        triggerRealtimeCloudSync()

        _toastEvent.emit(
            if (isAr) "تم تسجيل المصروف بنجاح (${formatDzdAmount(amount)} دج) وخصمه من محفظة الادخار 💳"
            else "Expense of ${formatDzdAmount(amount)} DZD recorded and deducted from Savings Wallet 💳"
        )
    }
}

fun VaultixViewModel.setSavingsGoal(goalAmount: Double) {
    val safe = goalAmount.coerceAtLeast(0.0)
    prefsManager.updateSettings(commitSync = true) { it.copy(savingsGoalAmount = safe) }
}

fun VaultixViewModel.deleteSavingsMovement(entryId: String) {
    if (entryId.isBlank()) return
    val isAr = settings.value.language == "ar"
    viewModelScope.launch {
        val snapshotEntry = SavingsHistoryCodec.parse(settings.value.savingsHistoryJson)
            .firstOrNull { it.id == entryId } ?: return@launch

        // For linked SPEND entries, remove the expense first so deleting an already-refunded expense never double-refunds.
        val shouldRestoreBalance = if (
            snapshotEntry.type == SavingsMovementType.SPEND &&
            snapshotEntry.linkedTransactionId != null
        ) {
            withContext(Dispatchers.IO) {
                activeDao().deleteTransactionById(snapshotEntry.linkedTransactionId) > 0
            }
        } else {
            true
        }

        var removedEntry: SavingsMovementEntry? = null
        var actualDelta = 0.0
        prefsManager.updateSettings(commitSync = true) { current ->
            val (removed, updatedJson) = SavingsHistoryCodec.removeById(current.savingsHistoryJson, entryId)
            if (removed == null) return@updateSettings current
            removedEntry = removed
            val amount = removed.amount.takeIf { it.isFinite() && it > 0.0 } ?: 0.0
            val (newWalletBalance, newExternalBalance) = when (removed.type) {
                SavingsMovementType.DEPOSIT -> {
                    val updatedWallet = (current.savingsWalletBalance - amount).coerceAtLeast(0.0)
                    actualDelta = (current.savingsWalletBalance - updatedWallet).coerceAtLeast(0.0)
                    val updatedExternal = if (removed.fromExternal) {
                        (current.savingsExternalBalance.coerceAtLeast(0.0) - amount).coerceAtLeast(0.0)
                    } else {
                        current.savingsExternalBalance.coerceAtLeast(0.0)
                    }
                    updatedWallet to updatedExternal
                }
                SavingsMovementType.WITHDRAW,
                SavingsMovementType.SPEND -> {
                    if (shouldRestoreBalance) {
                        actualDelta = amount
                        (current.savingsWalletBalance + amount) to current.savingsExternalBalance.coerceAtLeast(0.0)
                    } else {
                        actualDelta = 0.0
                        current.savingsWalletBalance to current.savingsExternalBalance.coerceAtLeast(0.0)
                    }
                }
            }
            current.copy(
                savingsWalletBalance = newWalletBalance,
                savingsExternalBalance = newExternalBalance,
                savingsHistoryJson = updatedJson
            )
        }
        val removed = removedEntry ?: return@launch
        triggerRealtimeCloudSync()
        val message = when (removed.type) {
            SavingsMovementType.DEPOSIT -> {
                if (isAr) "تم حذف الرصيد وخصم ${formatDzdAmount(actualDelta)} دج من مجموع الادخار ✓"
                else "Deleted entry and subtracted ${formatDzdAmount(actualDelta)} DZD from savings total ✓"
            }
            SavingsMovementType.WITHDRAW,
            SavingsMovementType.SPEND -> {
                if (actualDelta > 0.0) {
                    if (isAr) "تم حذف الحركة وإرجاع ${formatDzdAmount(actualDelta)} دج إلى مجموع الادخار ✓"
                    else "Deleted movement and restored ${formatDzdAmount(actualDelta)} DZD to savings total ✓"
                } else {
                    if (isAr) "تم حذف الحركة من سجل الادخار (المصروف المرتبط محذوف ومُسترجع مسبقاً) ✓"
                    else "Deleted movement from savings history (linked expense was already removed and refunded) ✓"
                }
            }
        }
        _toastEvent.emit(message)
    }
}

fun VaultixViewModel.resetReservedSavings() {
    val isAr = settings.value.language == "ar"
    val previousWallet = settings.value.savingsWalletBalance
    val previousExternal = settings.value.savingsExternalBalance.coerceAtLeast(0.0)
    if (previousWallet <= 0.0 && previousExternal <= 0.0 && settings.value.savingsHistoryJson.trim() in setOf("", "[]")) {
        return
    }
    prefsManager.updateSettings(commitSync = true) { current ->
        current.copy(
            savingsWalletBalance = 0.0,
            savingsExternalBalance = 0.0,
            savingsHistoryJson = "[]"
        )
    }
    viewModelScope.launch {
        _toastEvent.emit(
            if (isAr) "تم تصفير إجمالي الرصيد المدّخر بنجاح ✓"
            else "Total Reserved Savings reset to 0 ✓"
        )
    }
}

// Keep vault aliases for dashboard compatibility
fun VaultixViewModel.lockToVault(amount: Double) = transferToSavings(amount)
fun VaultixViewModel.unlockFromVault(amount: Double) = withdrawFromSavings(amount)

// Backup & Restore (Supports both sanitized JSON and AES-256-GCM passphrase-encrypted backups)

