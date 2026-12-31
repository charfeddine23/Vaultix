package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.example.data.CcpAccountEntry
import com.example.data.HubVaultCodec
import com.example.data.VaultAppPresets
import com.example.data.VaultDisplayStateStore
import com.example.data.VaultKeyEntry
import kotlinx.coroutines.launch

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
