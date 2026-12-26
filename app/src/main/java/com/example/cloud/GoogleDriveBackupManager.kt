package com.example.cloud

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.AppDatabase
import com.example.data.ArchivedAlgPosteSmsEntity
import com.example.data.BackupPayload
import com.example.data.DebtEntity
import com.example.data.DebtType
import com.example.data.PreferencesManager
import com.example.data.SessionMetaStore
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.data.UserSettings
import com.example.security.VaultCryptoManager
import com.example.ui.i18n.APP_VERSION
import com.example.ui.i18n.DEVELOPER_NAME
import com.example.viewmodel.applyCloudVaultSettingsSafely
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class DriveBackupFileEntry(
    val id: String,
    val name: String,
    val modifiedTimeMillis: Long,
    val sizeBytes: Long,
    val isAutoBackup: Boolean,
    val isEncrypted: Boolean
)

sealed interface DriveAuthResult {
    data class Authorized(val accessToken: String) : DriveAuthResult
    data class NeedsUserConsent(val pendingIntent: PendingIntent) : DriveAuthResult
    data class Failed(val message: String, val needsSignIn: Boolean = false) : DriveAuthResult
}

class DriveUnauthorizedException(message: String) : Exception(message)

class DriveApiDisabledException(
    val projectId: String,
    val enableUrl: String,
    message: String
) : Exception(message)

object GoogleDriveBackupManager {
    private const val TAG = "GDriveBackupMgr"
    const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
    private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
    private const val DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"
    private const val BACKUP_FOLDER_NAME = "Vaultix Backups"
    private const val MAX_AUTO_BACKUPS_KEPT = 5
    private const val MAX_DOWNLOAD_BYTES = 10 * 1024 * 1024

    private val httpClient: OkHttpClient by lazy {
        com.example.network.SharedHttpClient.newClientBuilder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .writeTimeout(35, TimeUnit.SECONDS)
            .build()
    }

    private fun buildAuthorizationRequest(accountEmail: String?): AuthorizationRequest {
        val builder = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
        val cleanEmail = accountEmail?.trim().orEmpty()
        if (cleanEmail.isNotEmpty()) {
            builder.setAccount(android.accounts.Account(cleanEmail, "com.google"))
        }
        return builder.build()
    }

    /**
     * Checks or silently retrieves a Google Drive OAuth2 access token using Google Identity AuthorizationClient.
     * If user consent is required, returns [DriveAuthResult.NeedsUserConsent] containing the PendingIntent.
     */
    suspend fun authorizeDrive(
        context: Context,
        accountEmailOverride: String? = null
    ): DriveAuthResult {
        val appCtx = context.applicationContext
        val savedEmail = GoogleDriveBackupPrefs.readConfig(appCtx).driveAccountEmail.trim()
        val firebaseEmail = runCatching {
            if (FirebaseApp.getApps(appCtx).isEmpty()) {
                FirebaseApp.initializeApp(appCtx)
            }
            Firebase.auth.currentUser?.email?.trim().orEmpty()
        }.getOrDefault("")
        val resolvedEmail = accountEmailOverride?.trim()?.takeIf { it.isNotEmpty() }
            ?: savedEmail.takeIf { it.isNotEmpty() }
            ?: firebaseEmail.takeIf { it.isNotEmpty() }
        val request = buildAuthorizationRequest(resolvedEmail)
        return try {
            val result = Identity.getAuthorizationClient(appCtx)
                .authorize(request)
                .await()
            if (result.hasResolution()) {
                val pendingIntent = result.pendingIntent
                GoogleDriveBackupPrefs.updateConfig(appCtx) {
                    it.copy(
                        drivePermissionGranted = false,
                        driveAccountEmail = resolvedEmail ?: it.driveAccountEmail
                    )
                }
                if (pendingIntent != null) {
                    DriveAuthResult.NeedsUserConsent(pendingIntent)
                } else {
                    DriveAuthResult.Failed("Google Drive consent dialog unavailable.")
                }
            } else {
                val token = result.accessToken
                if (!token.isNullOrBlank()) {
                    GoogleDriveBackupPrefs.updateConfig(appCtx) {
                        it.copy(
                            drivePermissionGranted = true,
                            driveAccountEmail = resolvedEmail ?: it.driveAccountEmail
                        )
                    }
                    DriveAuthResult.Authorized(token)
                } else {
                    DriveAuthResult.Failed("No Google Drive access token returned.")
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApiException) {
            if (com.example.BuildConfig.DEBUG) Log.w(TAG, "Drive authorization failed with statusCode=${e.statusCode}: ${e.message}", e)
            GoogleDriveBackupPrefs.updateConfig(appCtx) {
                it.copy(drivePermissionGranted = false)
            }
            DriveAuthResult.Failed(
                message = e.localizedMessage ?: "Google Drive authorization failed (${e.statusCode})",
                needsSignIn = e.statusCode == 4 || e.statusCode == 16
            )
        } catch (e: Exception) {
            if (com.example.BuildConfig.DEBUG) Log.e(TAG, "Drive authorization error", e)
            DriveAuthResult.Failed(e.localizedMessage ?: "Google Drive authorization error")
        }
    }

    /**
     * Extracts the granted Google Drive access token from an IntentSender ActivityResult callback.
     */
    fun extractAccessTokenFromIntent(context: Context, data: Intent?): Result<String> {
        val appCtx = context.applicationContext
        return try {
            val authResult = Identity.getAuthorizationClient(appCtx)
                .getAuthorizationResultFromIntent(data)
            val token = authResult.accessToken
            if (!token.isNullOrBlank()) {
                GoogleDriveBackupPrefs.updateConfig(appCtx) {
                    it.copy(drivePermissionGranted = true, lastAutoBackupError = "")
                }
                Result.success(token)
            } else {
                Result.failure(IllegalStateException("Google Drive permission was not granted."))
            }
        } catch (e: ApiException) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Authorization cancelled (${e.statusCode})"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Finds or creates the dedicated "Vaultix Backups" folder in the user's Google Drive.
     */
    private suspend fun ensureVaultixFolderId(accessToken: String): String = withContext(Dispatchers.IO) {
        val query = "name = '$BACKUP_FOLDER_NAME' and mimeType = 'application/vnd.google-apps.folder' and trashed = false"
        val encodedQ = URLEncoder.encode(query, "UTF-8")
        val listUrl = "$DRIVE_FILES_URL?q=$encodedQ&spaces=drive&fields=files(id,name)&pageSize=5"
        val listReq = Request.Builder()
            .url(listUrl)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        httpClient.newCall(listReq).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throwForDriveHttpError("Drive folder lookup failed", resp.code, bodyStr)
            }
            val files = JSONObject(bodyStr).optJSONArray("files")
            if (files != null && files.length() > 0) {
                val existingId = files.optJSONObject(0)?.optString("id").orEmpty()
                if (existingId.isNotBlank()) return@withContext existingId
            }
        }

        // Create "Vaultix Backups" folder
        val createMeta = JSONObject().apply {
            put("name", BACKUP_FOLDER_NAME)
            put("mimeType", "application/vnd.google-apps.folder")
            put("appProperties", JSONObject().put("vaultixBackupFolder", "true"))
        }.toString()

        val createReq = Request.Builder()
            .url("$DRIVE_FILES_URL?fields=id,name")
            .header("Authorization", "Bearer $accessToken")
            .post(createMeta.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        httpClient.newCall(createReq).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throwForDriveHttpError("Drive folder creation failed", resp.code, bodyStr)
            }
            val id = JSONObject(bodyStr).optString("id")
            if (id.isBlank()) throw IllegalStateException("Created Google Drive folder returned empty ID")
            id
        }
    }

    /**
     * Uploads a Vaultix backup JSON (or VAULTIX_ENC_V1 encrypted envelope) into the user's Google Drive.
     * When [isAuto] is true, old automatic backups beyond [MAX_AUTO_BACKUPS_KEPT] are cleaned up.
     */
    suspend fun uploadBackupToDrive(
        accessToken: String,
        backupContent: String,
        isAuto: Boolean,
        isEncrypted: Boolean
    ): Result<DriveBackupFileEntry> = withContext(Dispatchers.IO) {
        try {
            val folderId = ensureVaultixFolderId(accessToken)
            val nowMillis = System.currentTimeMillis()
            val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US).format(Date(nowMillis))
            val prefix = if (isAuto) "Vaultix_AutoBackup" else "Vaultix_Backup"
            val encSuffix = if (isEncrypted) "_Encrypted" else ""
            val fileName = "${prefix}${encSuffix}_$stamp.json"

            val metadataJson = JSONObject().apply {
                put("name", fileName)
                put("mimeType", "application/json")
                put("parents", JSONArray().put(folderId))
                put(
                    "appProperties",
                    JSONObject().apply {
                        put("vaultixBackup", "true")
                        put("backupMode", if (isAuto) "auto" else "manual")
                        put("encrypted", if (isEncrypted) "true" else "false")
                        put("createdAtMillis", nowMillis.toString())
                    }
                )
            }.toString()

            val boundary = "vaultix_drive_boundary_${nowMillis}"
            val multipartBody = buildString {
                append("--").append(boundary).append("\r\n")
                append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                append(metadataJson).append("\r\n")
                append("--").append(boundary).append("\r\n")
                append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                append(backupContent).append("\r\n")
                append("--").append(boundary).append("--\r\n")
            }

            val req = Request.Builder()
                .url("$DRIVE_UPLOAD_URL?uploadType=multipart&fields=id,name,modifiedTime,size,appProperties")
                .header("Authorization", "Bearer $accessToken")
                .post(multipartBody.toRequestBody("multipart/related; boundary=$boundary".toMediaType()))
                .build()

            val uploaded = httpClient.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throwForDriveHttpError("Google Drive upload failed", resp.code, bodyStr)
                }
                parseDriveFileEntry(JSONObject(bodyStr))
                    ?: DriveBackupFileEntry(
                        id = JSONObject(bodyStr).optString("id"),
                        name = fileName,
                        modifiedTimeMillis = nowMillis,
                        sizeBytes = backupContent.toByteArray(Charsets.UTF_8).size.toLong(),
                        isAutoBackup = isAuto,
                        isEncrypted = isEncrypted
                    )
            }

            if (isAuto) {
                runCatching { pruneOldAutoBackups(accessToken) }
            }
            Result.success(uploaded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun pruneOldAutoBackups(accessToken: String) {
        val list = listDriveBackups(accessToken).getOrNull().orEmpty()
        val autoFiles = list.filter { it.isAutoBackup }.sortedByDescending { it.modifiedTimeMillis }
        if (autoFiles.size <= MAX_AUTO_BACKUPS_KEPT) return
        autoFiles.drop(MAX_AUTO_BACKUPS_KEPT).forEach { stale ->
            deleteDriveBackupFile(accessToken, stale.id)
        }
    }

    /**
     * Lists all Vaultix backups currently stored in the user's Google Drive, newest first.
     */
    suspend fun listDriveBackups(accessToken: String): Result<List<DriveBackupFileEntry>> = withContext(Dispatchers.IO) {
        try {
            val query = "trashed = false and appProperties has { key='vaultixBackup' and value='true' }"
            val encodedQ = URLEncoder.encode(query, "UTF-8")
            val entries = ArrayList<DriveBackupFileEntry>(64)
            var nextPageToken: String? = null
            var pagesFetched = 0

            do {
                val pageParam = nextPageToken
                    ?.takeIf { it.isNotBlank() }
                    ?.let { "&pageToken=${URLEncoder.encode(it, "UTF-8")}" }
                    .orEmpty()
                val url = "$DRIVE_FILES_URL?q=$encodedQ&spaces=drive&orderBy=modifiedTime%20desc&pageSize=100&fields=nextPageToken,files(id,name,modifiedTime,size,appProperties)$pageParam"
                val req = Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                httpClient.newCall(req).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throwForDriveHttpError("Google Drive list failed", resp.code, bodyStr)
                    }
                    val root = JSONObject(bodyStr)
                    val arr = root.optJSONArray("files") ?: JSONArray()
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        parseDriveFileEntry(obj)?.let { entries.add(it) }
                    }
                    nextPageToken = root.optString("nextPageToken").takeIf { it.isNotBlank() }
                }
                pagesFetched++
            } while (nextPageToken != null && pagesFetched < 10)

            Result.success(entries.distinctBy { it.id }.sortedByDescending { it.modifiedTimeMillis })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Downloads the raw backup payload JSON (or VAULTIX_ENC_V1 envelope) from Google Drive.
     */
    suspend fun downloadDriveBackupContent(
        accessToken: String,
        fileId: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val cleanId = fileId.trim()
            require(cleanId.isNotEmpty()) { "Missing Drive file ID" }
            val req = Request.Builder()
                .url("$DRIVE_FILES_URL/$cleanId?alt=media")
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val errText = resp.body?.string().orEmpty()
                    throwForDriveHttpError("Google Drive download failed", resp.code, errText)
                }
                val stream = resp.body?.byteStream() ?: throw IllegalStateException("Empty Google Drive response")
                val bytes = stream.readNBytesCompat(MAX_DOWNLOAD_BYTES)
                Result.success(String(bytes, Charsets.UTF_8))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteDriveBackupFile(
        accessToken: String,
        fileId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val cleanId = fileId.trim()
            if (cleanId.isEmpty()) return@withContext Result.success(Unit)
            val req = Request.Builder()
                .url("$DRIVE_FILES_URL/$cleanId")
                .header("Authorization", "Bearer $accessToken")
                .delete()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 404) {
                    val errText = resp.body?.string().orEmpty()
                    throwForDriveHttpError("Failed to delete Drive backup", resp.code, errText)
                }
                Result.success(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Builds a complete backup JSON (or VAULTIX_ENC_V1 encrypted envelope if [passphrase] is non-blank)
     * directly from the active storage realm (Cloud Firestore + pending cache, or Guest Room + GuestPrefs).
     * Safe for execution in background WorkManager when the Activity / ViewModel is not running.
     */
    suspend fun buildBackupPayloadFromStorage(
        context: Context,
        passphrase: String = ""
    ): Result<String> {
        val appCtx = context.applicationContext
        return try {
            val realm = SessionMetaStore.resolveStartupRealm(appCtx)
            val transactions: List<TransactionEntity>
            val debts: List<DebtEntity>
            val archivedSms: List<ArchivedAlgPosteSmsEntity>
            val userConfig: UserSettings

            if (realm == SessionMetaStore.REALM_CLOUD) {
                if (FirebaseApp.getApps(appCtx).isEmpty()) {
                    FirebaseApp.initializeApp(appCtx)
                }
                val currentUser = Firebase.auth.currentUser
                    ?: return Result.failure(IllegalStateException("Cloud user session unavailable for background backup"))
                val uid = currentUser.uid
                val repo = VaultixCloudRepository(appCtx)
                val pulled = repo.pullVaultFromCloud().getOrElse { return Result.failure(it) }
                val baseSettings = pulled.settings?.let { cloudSettings ->
                    applyCloudVaultSettingsSafely(
                        current = UserSettings(),
                        cloud = cloudSettings,
                        overwritePreferences = true,
                        cloudAssets = pulled.assets,
                        cloudSmsSync = pulled.smsSync,
                        cloudSecrets = pulled.secrets
                    )
                } ?: UserSettings()
                val pending = CloudPendingSyncCache.loadPending(appCtx, uid)
                userConfig = if (pending != null) {
                    CloudPendingSyncCache.mergeCloudAndLocalSettings(baseSettings, pending)
                } else {
                    baseSettings
                }
                val seenTxIds = HashSet<Long>(pulled.transactions.size.coerceAtLeast(8))
                transactions = pulled.transactions.map { ct ->
                    TransactionEntity(
                        id = VaultCryptoManager.stablePositiveEntityId(ct.id, "tx_", seenTxIds),
                        type = if (ct.type == "INCOME") TransactionType.INCOME else TransactionType.EXPENSE,
                        amount = ct.amount,
                        category = ct.category,
                        title = ct.title,
                        note = ct.note,
                        dateMillis = ct.dateMillis,
                        isSalaryCredit = ct.salaryCredit,
                        isPaidFromSavings = ct.paidFromSavings,
                        sourceSmsId = ct.sourceSmsId.trim().take(128)
                    )
                }
                val seenDebtIds = HashSet<Long>(pulled.debts.size.coerceAtLeast(8))
                debts = pulled.debts.map { cd ->
                    DebtEntity(
                        id = VaultCryptoManager.stablePositiveEntityId(cd.id, "debt_", seenDebtIds),
                        type = if (cd.type == "OWED_TO_ME") DebtType.OWED_TO_ME else DebtType.OWED_BY_ME,
                        personName = cd.personName,
                        amount = cd.amount,
                        note = cd.note,
                        dueDateMillis = cd.dueDateMillis,
                        autoPayOnDueDate = cd.autoPayOnDueDate,
                        isPaid = cd.paid,
                        paidDateMillis = cd.paidDateMillis,
                        createdDateMillis = cd.createdDateMillis,
                        isRecurringMonthlyInstallment = cd.recurringMonthlyInstallment,
                        monthlyInstallmentAmount = cd.monthlyInstallmentAmount,
                        installmentDayOfMonth = cd.installmentDayOfMonth,
                        remainingAmount = cd.remainingAmount,
                        lastInstallmentCreditedMonth = cd.lastInstallmentCreditedMonth
                    )
                }
                archivedSms = pulled.archivedSms
            } else {
                val dao = AppDatabase.getDatabase(appCtx).appDao()
                transactions = dao.getAllTransactionsList()
                debts = dao.getAllDebtsList()
                archivedSms = dao.getAllArchivedAlgPosteSmsList()
                userConfig = PreferencesManager(appCtx).snapshotGuestSettingsDecrypted()
            }

            val payload = BackupPayload(
                exportTimestamp = System.currentTimeMillis(),
                appVersion = APP_VERSION,
                developer = DEVELOPER_NAME,
                transactions = transactions,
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

            val output = withContext(Dispatchers.Default) {
                if (passphrase.isNotBlank()) {
                    val fullJson = payload.toJsonString(includeSensitiveCardFields = true)
                    VaultCryptoManager.encryptBackupWithPassphrase(fullJson, passphrase)
                } else {
                    payload.toJsonString(includeSensitiveCardFields = false)
                }
            }
            Result.success(output)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseDriveFileEntry(obj: JSONObject): DriveBackupFileEntry? {
        val id = obj.optString("id").trim()
        if (id.isEmpty()) return null
        val name = obj.optString("name", "Vaultix_Backup.json")
        val props = obj.optJSONObject("appProperties")
        val isAuto = props?.optString("backupMode") == "auto" ||
            name.contains("AutoBackup", ignoreCase = true)
        val isEnc = props?.optString("encrypted") == "true" ||
            name.contains("Encrypted", ignoreCase = true)
        val modifiedMillis = parseIso8601Millis(obj.optString("modifiedTime"))
            .takeIf { it > 0L }
            ?: props?.optString("createdAtMillis")?.toLongOrNull()
            ?: 0L
        val sizeBytes = obj.optString("size").toLongOrNull() ?: obj.optLong("size", 0L)
        return DriveBackupFileEntry(
            id = id,
            name = name,
            modifiedTimeMillis = modifiedMillis,
            sizeBytes = sizeBytes.coerceAtLeast(0L),
            isAutoBackup = isAuto,
            isEncrypted = isEnc
        )
    }

    private fun parseIso8601Millis(raw: String): Long {
        if (raw.isBlank()) return 0L
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSSX",
            "yyyy-MM-dd'T'HH:mm:ssX"
        )
        for (pattern in patterns) {
            runCatching {
                val fmt = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                return fmt.parse(raw)?.time ?: 0L
            }
        }
        return 0L
    }

    private fun throwForDriveHttpError(
        operationLabel: String,
        statusCode: Int,
        bodyStr: String
    ): Nothing {
        if (statusCode == 401) {
            throw DriveUnauthorizedException("Drive token expired (401)")
        }
        val msg = extractDriveErrorMessage(bodyStr)
        if (statusCode == 403 && isDriveApiDisabledError(bodyStr, msg)) {
            val projectId = extractProjectIdFromDriveError(bodyStr, msg) ?: "214222358174"
            val enableUrl = "https://console.cloud.google.com/apis/library/drive.googleapis.com?project=$projectId"
            throw DriveApiDisabledException(
                projectId = projectId,
                enableUrl = enableUrl,
                message = "$operationLabel (403): Google Drive API is disabled for project $projectId"
            )
        }
        throw IllegalStateException("$operationLabel ($statusCode): $msg")
    }

    private fun isDriveApiDisabledError(bodyStr: String, parsedMsg: String): Boolean {
        val combined = "$bodyStr\n$parsedMsg"
        return combined.contains("accessNotConfigured", ignoreCase = true) ||
            combined.contains("SERVICE_DISABLED", ignoreCase = true) ||
            combined.contains("has not been used in project", ignoreCase = true) ||
            (combined.contains("drive.googleapis.com", ignoreCase = true) &&
                combined.contains("disabled", ignoreCase = true))
    }

    private fun extractProjectIdFromDriveError(bodyStr: String, parsedMsg: String): String? {
        val combined = "$parsedMsg\n$bodyStr"
        val urlMatch = Regex("""[?&]project=([a-zA-Z0-9_-]+)""").find(combined)
        if (urlMatch != null) return urlMatch.groupValues[1]
        val textMatch = Regex("""in project\s+([a-zA-Z0-9_-]+)""", RegexOption.IGNORE_CASE).find(combined)
        return textMatch?.groupValues?.getOrNull(1)
    }

    private fun extractDriveErrorMessage(bodyStr: String): String {
        if (bodyStr.isBlank()) return "Unknown error"
        return runCatching {
            val root = JSONObject(bodyStr)
            val errObj = root.optJSONObject("error")
            errObj?.optString("message")?.takeIf { it.isNotBlank() }
                ?: bodyStr.take(180)
        }.getOrDefault(bodyStr.take(180))
    }

    private fun java.io.InputStream.readNBytesCompat(maxBytes: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val read = read(buf)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                throw IllegalArgumentException("Backup file exceeds maximum allowed size (10 MB)")
            }
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }
}
