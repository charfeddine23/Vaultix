package com.example.cloud

import com.example.data.HubVaultCodec
import com.example.data.TransactionEntity
import com.example.data.UserSettings
import com.example.security.VaultCryptoManager
import com.example.ui.i18n.APP_VERSION
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

suspend fun VaultixCloudRepository.pushEncryptedBackupEnvelope(envelopeJson: String): Result<Unit> {
    val docRef = try {
        val uid = requireUserId()
        require(VaultCryptoManager.isEncryptedBackupEnvelope(envelopeJson)) {
            "Only VAULTIX_ENC_V1 encrypted backup envelopes can be uploaded."
        }
        require(envelopeJson.length <= 750_000) {
            "Encrypted backup exceeds Firestore document safety limit."
        }
        userDocRef(uid).collection("encrypted_backups").document("latest")
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${currentAuthUidOrFallback()}/encrypted_backups/latest")
        return Result.failure(e)
    }

    return try {
        val uid = requireUserId()
        val existingSnap = docRef.get().await()
        val mutableFields = mapOf<String, Any>(
            "format" to "VAULTIX_ENC_V1",
            "envelopeJson" to envelopeJson,
            "appVersion" to APP_VERSION.ifBlank { "1.0.0" }.take(32),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (existingSnap.exists()) {
            val repairFields = buildMap<String, Any> {
                putAll(mutableFields)
                if (existingSnap.getString("userId").isNullOrBlank()) put("userId", uid)
                if (existingSnap.getTimestamp("createdAt") == null) put("createdAt", FieldValue.serverTimestamp())
            }
            docRef.update(repairFields).await()
        } else {
            docRef.set(
                mutableFields + mapOf(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, docRef.path)
        Result.failure(e)
    }
}

suspend fun VaultixCloudRepository.pullEncryptedBackupEnvelope(): Result<String?> {
    val uid = try {
        requireUserId()
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, "users/unauthenticated/encrypted_backups/latest")
        return Result.failure(e)
    }

    val docRef = userDocRef(uid).collection("encrypted_backups").document("latest")
    return try {
        val snap = docRef.get().await()
        val backup = snap.toObject(
            CloudEncryptedBackup::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        )
        val envelope = backup?.envelopeJson?.takeIf {
            it.isNotBlank() && VaultCryptoManager.isEncryptedBackupEnvelope(it)
        }
        Result.success(envelope)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, docRef.path)
        Result.failure(e)
    }
}

suspend fun VaultixCloudRepository.getWebSyncPinActive(): Result<Boolean> {
    val uid = try {
        requireUserId()
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, "users/unauthenticated/vaultix/state")
        return Result.failure(e)
    }

    val stateRef = userDocRef(uid).collection("vaultix").document("state")
    return try {
        val snap = stateRef.get().await()
        val env = snap.get("encryptedSecretsEnvelope") as? Map<*, *>
        val isActive = snap.exists() && env != null && env["format"] == "VAULTIX_WEB_GCM_V1"
        Result.success(isActive)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, stateRef.path)
        Result.failure(e)
    }
}

suspend fun VaultixCloudRepository.updateWebSyncPinState(
    user: FirebaseUser,
    settings: UserSettings,
    transactions: List<TransactionEntity>,
    newPin: String?
): Result<Boolean> {
    val uid = try {
        requireUserId().also {
            check(it == user.uid) { "Signed-in user changed; refusing cross-user Web Sync PIN update." }
        }
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${user.uid}/vaultix/state")
        return Result.failure(e)
    }

    val stateRef = userDocRef(uid).collection("vaultix").document("state")
    return try {
        val cleanPin = newPin?.trim().orEmpty()
        val envelope: Any? = if (cleanPin.isNotEmpty()) {
            VaultCryptoManager.encryptWebPinEnvelope(cleanPin, uid)
        } else {
            null
        }

        val rawProv = settings.visaCardProvider.uppercase()
        val p2 = if (rawProv in setOf("REDOTPAY", "BYBIT", "BINANCE")) rawProv else "VISA"
        val keysCount = HubVaultCodec.parseVaultKeys(settings.vaultKeysJson).size.coerceIn(0, 1000)
        val ccpsCount = HubVaultCodec.parseCcpAccounts(settings.ccpAccountsJson).size.coerceIn(0, 1000)
        val txSummaries = transactions.take(50).map { tx ->
            mapOf(
                "id" to tx.id.toString(),
                "type" to tx.type.name,
                "amount" to tx.amount.let { if (it.isFinite() && it >= 0.0) it else 0.0 },
                "title" to tx.title.take(120),
                "category" to tx.category.take(64),
                "dateMillis" to tx.dateMillis.coerceAtLeast(0L)
            )
        }

        val existing = stateRef.get().await()
        val themeMode = if (settings.themeMode == "LIGHT") "LIGHT" else "DARK"
        val uiLang = if (settings.language == "ar") "ar" else "en"

        if (existing.exists() &&
            existing.get("schemaVersion") != null &&
            existing.get("card1") is Map<*, *> &&
            existing.get("card2") is Map<*, *> &&
            existing.get("vaultSummary") is Map<*, *> &&
            existing.get("transactions") is List<*>
        ) {
            val updateFields = mutableMapOf<String, Any?>(
                "encryptedSecretsEnvelope" to envelope,
                "themeMode" to themeMode,
                "uiLang" to uiLang,
                "stealthMode" to settings.stealthMode,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.getString("userId").isNullOrBlank()) {
                updateFields["userId"] = uid
            }
            if (existing.getTimestamp("createdAt") == null) {
                updateFields["createdAt"] = FieldValue.serverTimestamp()
            }
            stateRef.update(updateFields).await()
        } else {
            val createOrRepairPayload = hashMapOf<String, Any?>(
                "userId" to uid,
                "schemaVersion" to 1,
                "baseBalance" to (settings.latestSmsBalanceAmount.takeIf { it.isFinite() && (settings.latestSmsBalanceUpdatedAt > 0L || it >= 0.0) } ?: 0.0),
                "selectedCard" to "EDAHABIA",
                "card1" to mapOf(
                    "label" to settings.classicCardBankStyle.ifBlank { "Edahabia" }.take(60),
                    "holder" to settings.classicCardHolderName.take(80),
                    "last4" to settings.classicCardNumber.filter { it.isDigit() }.takeLast(4),
                    "expiry" to settings.classicCardExpiry.ifBlank { "12/28" }.take(16)
                ),
                "card2" to mapOf(
                    "provider" to p2,
                    "holder" to settings.visaCardHolderName.take(80),
                    "last4" to settings.visaCardNumber.filter { it.isDigit() }.takeLast(4),
                    "expiry" to settings.visaCardExpiry.ifBlank { "12/28" }.take(16),
                    "currency" to if (p2 == "VISA") "USD" else "USDT"
                ),
                "transactions" to txSummaries,
                "vaultSummary" to mapOf(
                    "keysCount" to keysCount,
                    "ccpsCount" to ccpsCount
                ),
                "encryptedSecretsEnvelope" to envelope,
                "themeMode" to themeMode,
                "uiLang" to uiLang,
                "stealthMode" to settings.stealthMode,
                "createdAt" to (existing.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            stateRef.set(createOrRepairPayload).await()
        }

        Result.success(cleanPin.isNotEmpty())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, stateRef.path)
        Result.failure(e)
    }
}
