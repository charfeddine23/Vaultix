package com.example.cloud

import com.example.data.ArchivedAlgPosteSmsEntity
import com.example.data.UserSettings
import com.example.security.VaultCryptoManager
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import org.json.JSONObject

internal suspend fun VaultixCloudRepository.pushPrimarySettings(
    uid: String,
    settings: UserSettings
): Result<Unit> {
    val settingsRef = userDocRef(uid).collection("vault_settings").document("primary")
    return try {
        val mutableFields = buildMap<String, Any> {
            put("salaryAmount", settings.salaryAmount.coerceAtLeast(0.0).let { if (it.isFinite()) it else 0.0 })
            put("salaryPayday", settings.salaryPayday.coerceIn(1, 31))
            put("salaryEmployer", settings.salaryEmployer.take(120))
            put("salaryAutoCredit", settings.salaryAutoCredit)
            put("lastCreditedMonthYear", settings.lastCreditedMonthYear.take(20))
            put("biometricEnabled", settings.biometricEnabled)
            put("autoLockTimeoutSeconds", settings.autoLockTimeoutSeconds.coerceIn(-1, 3600))
            put("hasCompletedPermissionsOnboarding", settings.hasCompletedPermissionsOnboarding)
            put("savingsWalletBalance", settings.savingsWalletBalance.coerceAtLeast(0.0).let { if (it.isFinite()) it else 0.0 })
            put("savingsExternalBalance", settings.savingsExternalBalance.coerceAtLeast(0.0).let { if (it.isFinite()) it else 0.0 })
            put("savingsGoalAmount", settings.savingsGoalAmount.coerceAtLeast(0.0).let { if (it.isFinite()) it else 0.0 })
            put("savingsHistoryJson", boundedJson(settings.savingsHistoryJson, 200_000, "[]"))
            put("includeAssetsInSavingsTotal", settings.includeAssetsInSavingsTotal)
            put("goldAssetHoldingsJson", boundedJson(settings.goldAssetHoldingsJson, 100_000, "[]"))
            put("binanceHoldingsJson", boundedJson(settings.binanceHoldingsJson, 100_000, "[]"))
            put("cardHubOrderJson", boundedJson(settings.cardHubOrderJson, 2_000, "[\"CLASSIC\",\"VISA\",\"THIRD\"]"))
            put("classicCardBankStyle", settings.classicCardBankStyle.take(40))
            put("classicCardHolderName", settings.classicCardHolderName.take(80))
            put("classicCardExpiry", settings.classicCardExpiry.take(16))
            put("visaCardProvider", settings.visaCardProvider.take(40))
            put("visaCardHolderName", settings.visaCardHolderName.take(80))
            put("visaCardExpiry", settings.visaCardExpiry.take(16))
            put("visaCardBalance", settings.visaCardBalance.coerceAtLeast(0.0).let { if (it.isFinite()) it else 0.0 })
            put("thirdCardEnabled", settings.thirdCardEnabled)
            put("thirdCardProvider", settings.thirdCardProvider.take(40))
            put("thirdCardHolderName", settings.thirdCardHolderName.take(80))
            put("thirdCardExpiry", settings.thirdCardExpiry.take(16))
            put("thirdCardBalance", settings.thirdCardBalance.coerceAtLeast(0.0).let { if (it.isFinite()) it else 0.0 })
            put("firstName", settings.firstName.trim().take(80))
            put("lastName", settings.lastName.trim().take(80))
            put("localUsername", settings.localUsername.trim().take(80))
            put("localWilayaCode", settings.localWilayaCode.trim().take(10))
            put("localWilayaName", settings.localWilayaName.trim().take(100))
            put("localCommuneName", settings.localCommuneName.trim().take(100))
            put("language", if (settings.language == "ar") "ar" else "en")
            put("themeMode", settings.themeMode.takeIf { it in setOf("DARK", "LIGHT", "SYSTEM") } ?: "DARK")
            put("designStyle", settings.designStyle.take(64).ifBlank { "LIQUID_GLASS" })
            put("stealthMode", settings.stealthMode)
            put("breathingGlowEnabled", settings.breathingGlowEnabled)
            put("screenshotProtectionEnabled", settings.screenshotProtectionEnabled)
            put("amoledBlackEnabled", settings.amoledBlackEnabled)
            put("glassIntensity", settings.glassIntensity.takeIf { it in setOf("TRANSLUCENT", "BALANCED", "SOLID") } ?: "BALANCED")
            put("cornerStyle", settings.cornerStyle.takeIf { it in setOf("SHARP", "MEDIUM", "ROUNDED", "PILL") } ?: "ROUNDED")
            put("fontStylePreference", settings.fontStylePreference.takeIf { it in setOf("DEFAULT", "MODERN", "ROUNDED", "MONO") } ?: "DEFAULT")
            put("tabularNumbersEnabled", settings.tabularNumbersEnabled)
            put("layoutDensity", settings.layoutDensity.takeIf { it in setOf("COMPACT", "COMFORTABLE", "LARGE") } ?: "COMFORTABLE")
            put("reduceMotionEnabled", settings.reduceMotionEnabled)
            put("powerSavingModeEnabled", settings.powerSavingModeEnabled)
            put("hapticFeedbackEnabled", settings.hapticFeedbackEnabled)
            put("stealthOnLaunch", settings.stealthOnLaunch)
            put("liquidGlassLabEnabled", settings.liquidGlassLabEnabled)
            put("liquidGlassCornerRadiusDp", roundedFloatToDouble(settings.liquidGlassCornerRadiusDp, 8.0, 36.0))
            put("liquidGlassBlurRadiusDp", roundedFloatToDouble(settings.liquidGlassBlurRadiusDp, 0.0, 34.0))
            put("liquidGlassRefractionStrength", roundedFloatToDouble(settings.liquidGlassRefractionStrength, 0.0, 28.0))
            put("liquidGlassEdgeFalloff", roundedFloatToDouble(settings.liquidGlassEdgeFalloff, 0.10, 0.60))
            put("liquidGlassLensZoom", roundedFloatToDouble(settings.liquidGlassLensZoom, 0.90, 1.15))
            put("liquidGlassRefractionCurve", roundedFloatToDouble(settings.liquidGlassRefractionCurve, 1.0, 4.0))
            put("liquidGlassChromaticDispersion", roundedFloatToDouble(settings.liquidGlassChromaticDispersion, 0.0, 0.30))
            put("liquidGlassSpecularStrength", roundedFloatToDouble(settings.liquidGlassSpecularStrength, 0.0, 1.4))
            put("liquidGlassTintAlpha", roundedFloatToDouble(settings.liquidGlassTintAlpha, 0.12, 0.78))
            put("liquidGlassAccentGlowAlpha", roundedFloatToDouble(settings.liquidGlassAccentGlowAlpha, 0.0, 0.50))
            put("lastBackupTimestamp", settings.lastBackupTimestamp.coerceAtLeast(0L))
            put("updatedAt", FieldValue.serverTimestamp())
        }
        upsertDocSafely(settingsRef, uid, mutableFields)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, settingsRef.path)
        Result.failure(e)
    }
}

internal suspend fun VaultixCloudRepository.pushAssetsSettings(
    uid: String,
    settings: UserSettings
): Result<Unit> {
    val assetsRef = userDocRef(uid).collection("vault_settings").document("assets")
    return try {
        val mutableFields = mapOf<String, Any>(
            "goldAssetHoldingsJson" to boundedJson(settings.goldAssetHoldingsJson, 100_000, "[]"),
            "binanceHoldingsJson" to boundedJson(settings.binanceHoldingsJson, 100_000, "[]"),
            "binancePricesJson" to boundedJson(settings.binancePricesJson, 100_000, "[]"),
            "binanceLastPriceSyncMillis" to settings.binanceLastPriceSyncMillis.coerceAtLeast(0L),
            "squareMarketSnapshotJson" to boundedJson(settings.squareMarketSnapshotJson, 180_000, ""),
            "squareLastPriceSyncMillis" to settings.squareLastPriceSyncMillis.coerceAtLeast(0L),
            "squareDailyBaselineJson" to boundedJson(settings.squareDailyBaselineJson, 100_000, ""),
            "squarePinnedIdsJson" to boundedJson(settings.squarePinnedIdsJson, 5_000, "[]"),
            "squareSyncIntervalMinutes" to settings.squareSyncIntervalMinutes.coerceIn(0, 1440),
            "squareEnabledSourceIdsJson" to boundedJson(settings.squareEnabledSourceIdsJson, 5_000, ""),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        upsertDocSafely(assetsRef, uid, mutableFields)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, assetsRef.path)
        Result.failure(e)
    }
}

internal suspend fun VaultixCloudRepository.pushSmsSyncSettings(
    uid: String,
    settings: UserSettings
): Result<Unit> {
    val smsRef = userDocRef(uid).collection("vault_settings").document("sms_sync")
    return try {
        val mutableFields = mapOf<String, Any>(
            "baridiMobSmsSyncEnabled" to settings.baridiMobSmsSyncEnabled,
            "pendingSmsSuggestionsJson" to boundedJson(settings.pendingSmsSuggestionsJson, 180_000, "[]"),
            "processedSmsKeysJson" to boundedJson(settings.processedSmsKeysJson, 100_000, "[]"),
            "smsSyncBaselineTimestampMillis" to settings.smsSyncBaselineTimestampMillis.coerceAtLeast(0L),
            "latestSmsBalanceAmount" to settings.latestSmsBalanceAmount.let {
                if (it.isFinite()) it.coerceAtLeast(-1_000_000_000.0) else -1.0
            },
            "latestSmsBalanceUpdatedAt" to settings.latestSmsBalanceUpdatedAt.coerceAtLeast(0L),
            "smsBalanceHistoryJson" to boundedJson(settings.smsBalanceHistoryJson, 180_000, "[]"),
            "detectedSmsTaxesJson" to boundedJson(settings.detectedSmsTaxesJson, 100_000, "[]"),
            "detectedFailedSmsTransactionsJson" to boundedJson(settings.detectedFailedSmsTransactionsJson, 100_000, "[]"),
            "dismissedFailedSmsIdsJson" to boundedJson(settings.dismissedFailedSmsIdsJson, 50_000, "[]"),
            "autoAddTaxesEnabled" to settings.autoAddTaxesEnabled,
            "autoAddTaxesBaselineMillis" to settings.autoAddTaxesBaselineMillis.coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        upsertDocSafely(smsRef, uid, mutableFields)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, smsRef.path)
        Result.failure(e)
    }
}

internal suspend fun VaultixCloudRepository.pushSecretsSettings(
    uid: String,
    settings: UserSettings,
    avatarBase64: String = ""
): Result<Unit> {
    val secretsRef = userDocRef(uid).collection("vault_settings").document("secrets")
    return try {
        val envelope = VaultixCloudRepository.buildEncryptedSecretsEnvelope(uid, settings, avatarBase64)
        val mutableFields = mapOf<String, Any>(
            "format" to "VAULTIX_CLOUD_SECRETS_V1",
            "envelopeJson" to envelope,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        upsertDocSafely(secretsRef, uid, mutableFields)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, secretsRef.path)
        Result.failure(e)
    }
}

internal fun archivedSmsDocId(rawId: String): String =
    "sms_" + VaultCryptoManager.sha256Hex(rawId).take(32)

internal suspend fun VaultixCloudRepository.pushArchivedSms(
    uid: String,
    archivedSms: List<ArchivedAlgPosteSmsEntity>
): Result<Unit> {
    val userRef = userDocRef(uid)
    val existingDocSnaps = try {
        userRef.collection("archived_sms").get().await().documents
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, "users/$uid/archived_sms")
        return Result.failure(e)
    }
    val existingDocMap = existingDocSnaps.associateBy { it.id }

    val pendingOps = mutableListOf<VaultixCloudRepository.BatchOp>()
    val currentDocIds = HashSet<String>(archivedSms.size)
    for (sms in archivedSms) {
        val docId = archivedSmsDocId(sms.id)
        currentDocIds.add(docId)
        val docRef = userRef.collection("archived_sms").document(docId)
        val encryptedBody = VaultCryptoManager.encryptCloudText(sms.rawBody.take(2_000), uid)
        val mutableFields = buildMap<String, Any> {
            put("smsId", sms.id.ifBlank { docId }.take(256))
            put("sender", sms.sender.take(120))
            put("encryptedRawBody", encryptedBody.take(12_000))
            put("receivedAtMillis", sms.receivedAtMillis.coerceAtLeast(0L))
            put("capturedAtMillis", sms.capturedAtMillis.coerceAtLeast(0L))
            put("captureSource", sms.captureSource.ifBlank { "INBOX" }.take(32))
            sms.extractedBalance?.takeIf { it.isFinite() && it >= -1_000_000_000.0 }?.let {
                put("extractedBalance", it)
            }
            sms.extractedTxAmount?.takeIf { it.isFinite() && it >= 0.0 }?.let {
                put("extractedTxAmount", it)
            }
            sms.extractedIsExpense?.let {
                put("extractedExpense", it)
            }
            put("hasExplicitFeeKeyword", sms.hasExplicitFeeKeyword)
            put("matchedRule", sms.matchedRule.ifBlank { "UNRECOGNIZED" }.take(64))
            put("studyStatus", sms.studyStatus.ifBlank { "NEEDS_STUDY" }.take(32))
            put("updatedAt", FieldValue.serverTimestamp())
        }
        val existingSnap = existingDocMap[docId]
        if (existingSnap != null) {
            val repairFields = buildMap<String, Any> {
                putAll(mutableFields)
                if (existingSnap.getString("userId").isNullOrBlank()) put("userId", uid)
                if (existingSnap.getTimestamp("createdAt") == null) put("createdAt", FieldValue.serverTimestamp())
            }
            pendingOps.add(VaultixCloudRepository.BatchOp.Update(docRef, repairFields))
        } else {
            pendingOps.add(
                VaultixCloudRepository.BatchOp.Set(
                    docRef,
                    mutableFields + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            )
        }
    }

    val knownSmsIds = knownRemoteSmsDocIdsByUid[uid].orEmpty()
    for (staleId in existingDocMap.keys) {
        if (staleId !in currentDocIds && staleId in knownSmsIds) {
            pendingOps.add(VaultixCloudRepository.BatchOp.Delete(userRef.collection("archived_sms").document(staleId)))
        }
    }

    val result = commitBatchedOps(pendingOps, "users/$uid/archived_sms")
    if (result.isSuccess) {
        knownRemoteSmsDocIdsByUid[uid] = java.util.Collections.synchronizedSet(HashSet(currentDocIds))
    }
    return result
}

internal fun decryptSecretsEnvelope(
    envelopeDoc: CloudVaultSecrets?,
    uid: String
): DecryptedCloudVaultSecrets? {
    val rawEnvelope = envelopeDoc?.envelopeJson?.takeIf {
        it.isNotBlank() && VaultCryptoManager.isCloudSecretsEnvelope(it)
    } ?: return null
    val plain = VaultCryptoManager.decryptCloudVaultSecrets(rawEnvelope, uid) ?: return null
    return runCatching {
        val json = JSONObject(plain)
        DecryptedCloudVaultSecrets(
            classicCardNumber = json.optString("classicCardNumber", ""),
            classicCardCvc = json.optString("classicCardCvc", ""),
            visaCardNumber = json.optString("visaCardNumber", ""),
            visaCardCvc = json.optString("visaCardCvc", ""),
            thirdCardNumber = json.optString("thirdCardNumber", ""),
            thirdCardCvc = json.optString("thirdCardCvc", ""),
            vaultKeysJson = json.optString("vaultKeysJson", "[]").ifBlank { "[]" },
            ccpAccountsJson = json.optString("ccpAccountsJson", "[]").ifBlank { "[]" },
            latestSmsBalanceRawSnippet = json.optString("latestSmsBalanceRawSnippet", ""),
            avatarBase64 = json.optString("avatarBase64", "")
        )
    }.getOrNull()
}
