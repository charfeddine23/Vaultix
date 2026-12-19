package com.example.telemetry

import android.content.Context
import com.example.cloud.OperationType
import com.example.cloud.VaultixCloudRepository
import com.example.cloud.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.Date

class DeveloperTelemetryRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    constructor(context: Context) : this(
        db = VaultixCloudRepository.resolveFirestore(context),
        auth = Firebase.auth
    )

    private fun devConfigRef() = db.collection("app_config").document("developer")
    private fun appUsersCollection() = db.collection("app_users")
    private fun errorReportsCollection() = db.collection("app_error_reports")

    /**
     * Checks server-enforced developer access without hardcoding any developer email in the APK.
     * - Returns the active lowercase developer email if Firestore grants access.
     * - If the config document doesn't exist yet and Firestore permits the read (initial bootstrap email only),
     *   initializes app_config/developer atomically.
     * - Returns null for regular users (PERMISSION_DENIED is expected and silently ignored).
     */
    suspend fun checkAndBootstrapDeveloperAccess(): String? {
        val user = auth.currentUser ?: return null
        val userEmail = user.email?.let { ErrorSanitizer.normalizeEmail(it) }.orEmpty()
        if (user.uid.isBlank() || userEmail.isBlank() || !user.isEmailVerified) {
            return null
        }
        return try {
            val snap = devConfigRef().get(Source.SERVER).await()
            if (snap.exists()) {
                val configured = snap.getString("developerEmail")?.let { ErrorSanitizer.normalizeEmail(it) }.orEmpty()
                configured.takeIf { it.isNotBlank() && it == userEmail }
            } else {
                val payload = mapOf<String, Any>(
                    "developerEmail" to userEmail,
                    "updatedByUid" to user.uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                devConfigRef().set(payload).await()
                userEmail
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: FirebaseFirestoreException) {
            // PERMISSION_DENIED is expected for every non-developer account.
            null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun updateDeveloperEmail(newRawEmail: String): Result<String> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("User must be signed in."))
        val normalized = ErrorSanitizer.normalizeEmail(newRawEmail)
        if (!ErrorSanitizer.isValidEmail(normalized)) {
            return Result.failure(IllegalArgumentException("Invalid email address format."))
        }
        return try {
            val payload = mapOf<String, Any>(
                "developerEmail" to normalized,
                "updatedByUid" to user.uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            devConfigRef().update(payload).await()
            Result.success(normalized)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, devConfigRef().path)
            Result.failure(e)
        }
    }

    suspend fun registerUserPresence(
        appVersion: String,
        context: Context? = null
    ): Result<Unit> {
        val user = auth.currentUser ?: return Result.success(Unit)
        val uid = user.uid
        if (uid.isBlank()) return Result.success(Unit)
        val cleanVersion = ErrorSanitizer.sanitizeShortField(appVersion, ErrorSanitizer.MAX_VERSION_LEN, "1.0.0")
        val prefs = context?.applicationContext?.getSharedPreferences(PRESENCE_PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (prefs != null) {
            val lastUid = prefs.getString(KEY_LAST_UID, null)
            val lastVer = prefs.getString(KEY_LAST_VERSION, null)
            val lastAt = prefs.getLong(KEY_LAST_PING_MS, 0L)
            if (lastUid == uid && lastVer == cleanVersion && now - lastAt in 0L until PRESENCE_THROTTLE_MS) {
                return Result.success(Unit)
            }
        }
        val ref = appUsersCollection().document(uid)
        return try {
            val snap = ref.get(Source.SERVER).await()
            if (snap.exists()) {
                ref.update(
                    mapOf<String, Any>(
                        "appVersion" to cleanVersion,
                        "lastSeenAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf<String, Any>(
                        "userId" to uid,
                        "appVersion" to cleanVersion,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "lastSeenAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            prefs?.edit()
                ?.putString(KEY_LAST_UID, uid)
                ?.putString(KEY_LAST_VERSION, cleanVersion)
                ?.putLong(KEY_LAST_PING_MS, now)
                ?.apply()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    companion object {
        private const val PRESENCE_PREFS_NAME = "vaultix_dev_telemetry_presence"
        private const val KEY_LAST_UID = "last_uid"
        private const val KEY_LAST_VERSION = "last_version"
        private const val KEY_LAST_PING_MS = "last_ping_ms"
        private const val PRESENCE_THROTTLE_MS = 6L * 60L * 60L * 1000L
    }

    suspend fun submitErrorReport(report: QueuedErrorReport): Result<Unit> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("User not signed in."))
        val uid = user.uid
        if (uid.isBlank()) {
            return Result.failure(IllegalStateException("Blank user UID."))
        }
        val safeId = report.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
            .ifBlank { "err_${System.currentTimeMillis()}" }
        val ref = errorReportsCollection().document(safeId)
        val payload = mapOf<String, Any>(
            "userId" to uid,
            "errorType" to ErrorSanitizer.sanitizeErrorType(report.errorType),
            "message" to ErrorSanitizer.sanitizeMessage(report.message),
            "stackTrace" to ErrorSanitizer.sanitizeStackTrace(report.stackTrace),
            "source" to report.source.wireValue,
            "screen" to ErrorSanitizer.sanitizeScreen(report.screen),
            "appVersion" to ErrorSanitizer.sanitizeShortField(report.appVersion, ErrorSanitizer.MAX_VERSION_LEN, "1.0.0"),
            "androidVersion" to ErrorSanitizer.sanitizeShortField(report.androidVersion, ErrorSanitizer.MAX_VERSION_LEN, "unknown"),
            "deviceModel" to ErrorSanitizer.sanitizeShortField(report.deviceModel, ErrorSanitizer.MAX_DEVICE_LEN, "unknown"),
            "fingerprint" to report.fingerprint.replace(Regex("[^a-fA-F0-9]"), "").take(64).ifBlank { "00000000" },
            "status" to ErrorReportStatus.OPEN.wireValue,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Do not feed telemetry failures back into telemetry to prevent infinite loops.
            Result.failure(e)
        }
    }

    suspend fun fetchDeveloperStats(): Result<DeveloperConsoleStats> {
        return try {
            val sevenDaysAgo = Timestamp(Date(System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L))
            val total = appUsersCollection()
                .count()
                .get(AggregateSource.SERVER)
                .await()
                .count
            val active7d = appUsersCollection()
                .whereGreaterThanOrEqualTo("lastSeenAt", sevenDaysAgo)
                .count()
                .get(AggregateSource.SERVER)
                .await()
                .count
            val new7d = appUsersCollection()
                .whereGreaterThanOrEqualTo("createdAt", sevenDaysAgo)
                .count()
                .get(AggregateSource.SERVER)
                .await()
                .count
            val openErrors = errorReportsCollection()
                .whereEqualTo("status", ErrorReportStatus.OPEN.wireValue)
                .count()
                .get(AggregateSource.SERVER)
                .await()
                .count
            val resolvedErrors = errorReportsCollection()
                .whereEqualTo("status", ErrorReportStatus.RESOLVED.wireValue)
                .count()
                .get(AggregateSource.SERVER)
                .await()
                .count
            Result.success(
                DeveloperConsoleStats(
                    totalUsers = total,
                    activeUsers7d = active7d,
                    newUsers7d = new7d,
                    openErrorsCount = openErrors,
                    resolvedErrorsCount = resolvedErrors
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, appUsersCollection().path)
            Result.failure(e)
        }
    }

    suspend fun fetchErrorReports(limit: Long = 50L): Result<List<AppErrorReport>> {
        return try {
            val snapshot = errorReportsCollection()
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit.coerceIn(1L, 100L))
                .get(Source.SERVER)
                .await()
            val items = snapshot.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                AppErrorReport(
                    id = doc.id,
                    userId = (data["userId"] as? String).orEmpty(),
                    errorType = (data["errorType"] as? String).orEmpty(),
                    message = (data["message"] as? String).orEmpty(),
                    stackTrace = (data["stackTrace"] as? String).orEmpty(),
                    source = (data["source"] as? String) ?: ErrorReportSource.HANDLED.wireValue,
                    screen = (data["screen"] as? String).orEmpty(),
                    appVersion = (data["appVersion"] as? String).orEmpty(),
                    androidVersion = (data["androidVersion"] as? String).orEmpty(),
                    deviceModel = (data["deviceModel"] as? String).orEmpty(),
                    fingerprint = (data["fingerprint"] as? String).orEmpty(),
                    status = (data["status"] as? String) ?: ErrorReportStatus.OPEN.wireValue,
                    createdAt = doc.getTimestamp("createdAt"),
                    updatedAt = doc.getTimestamp("updatedAt")
                )
            }
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, errorReportsCollection().path)
            Result.failure(e)
        }
    }

    suspend fun updateReportStatus(reportId: String, newStatus: ErrorReportStatus): Result<Unit> {
        val ref = errorReportsCollection().document(reportId)
        return try {
            ref.update(
                mapOf<String, Any>(
                    "status" to newStatus.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteErrorReport(reportId: String): Result<Unit> {
        val ref = errorReportsCollection().document(reportId)
        return try {
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteResolvedReports(reportIds: List<String>): Result<Int> {
        if (reportIds.isEmpty()) return Result.success(0)
        return try {
            var deleted = 0
            reportIds.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id -> batch.delete(errorReportsCollection().document(id)) }
                batch.commit().await()
                deleted += chunk.size
            }
            Result.success(deleted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, errorReportsCollection().path)
            Result.failure(e)
        }
    }
}
