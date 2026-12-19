package com.example.telemetry

import android.content.Context
import android.os.Build
import com.example.ui.i18n.APP_VERSION
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Local crash queue + throttled sanitized error reporter.
 * Uncaught exceptions are written synchronously to noBackupFilesDir and flushed
 * on the next signed-in app session. Zero PII or vault secrets are ever stored or sent.
 */
object DeveloperTelemetryManager {
    private const val QUEUE_DIR_NAME = "telemetry_error_queue"
    private const val MAX_QUEUED_FILES = 5
    private const val MAX_HANDLED_PER_PROCESS = 10
    private const val FINGERPRINT_COOLDOWN_MS = 10L * 60L * 1000L
    private const val GLOBAL_HANDLED_MIN_INTERVAL_MS = 15_000L

    private val installed = AtomicBoolean(false)
    private val handledSentCount = AtomicInteger(0)
    private val lastHandledByFingerprint = ConcurrentHashMap<String, Long>()
    private val flushMutex = Mutex()

    @Volatile
    private var lastAnyHandledAtMs: Long = 0L

    @Volatile
    var currentScreen: String = "app"

    fun installUncaughtExceptionHandler(context: Context) {
        if (!installed.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val report = buildSanitizedReport(
                    errorType = throwable.javaClass.simpleName.ifBlank { throwable.javaClass.name },
                    throwable = throwable,
                    source = ErrorReportSource.CRASH,
                    screen = currentScreen
                )
                persistReportLocally(appContext, report)
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    fun recordHandledError(
        context: Context,
        errorType: String,
        throwable: Throwable?,
        source: ErrorReportSource = ErrorReportSource.HANDLED,
        screen: String = currentScreen
    ) {
        if (throwable is CancellationException) return
        if (throwable is FirebaseFirestoreException &&
            throwable.code == FirebaseFirestoreException.Code.PERMISSION_DENIED &&
            screen == "app_config"
        ) {
            return
        }
        val now = System.currentTimeMillis()
        if (handledSentCount.get() >= MAX_HANDLED_PER_PROCESS) return
        if (now - lastAnyHandledAtMs < GLOBAL_HANDLED_MIN_INTERVAL_MS) return

        val report = buildSanitizedReport(
            errorType = errorType,
            throwable = throwable,
            source = source,
            screen = screen
        )
        val lastForFp = lastHandledByFingerprint[report.fingerprint] ?: 0L
        if (now - lastForFp < FINGERPRINT_COOLDOWN_MS) return

        lastAnyHandledAtMs = now
        lastHandledByFingerprint[report.fingerprint] = now
        handledSentCount.incrementAndGet()

        runCatching {
            persistReportLocally(context.applicationContext, report)
        }
    }

    suspend fun flushQueuedReportsIfSignedIn(
        context: Context,
        repository: DeveloperTelemetryRepository
    ) {
        flushMutex.withLock {
            withContext(Dispatchers.IO) {
                val dir = queueDir(context.applicationContext)
                if (!dir.exists()) return@withContext
                val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
                    ?.sortedBy { it.lastModified() }
                    ?: return@withContext
                for (file in files) {
                    val report = runCatching { readReport(file) }.getOrNull()
                    if (report == null) {
                        runCatching { file.delete() }
                        continue
                    }
                    val result = repository.submitErrorReport(report)
                    if (result.isSuccess) {
                        runCatching { file.delete() }
                    } else {
                        val err = result.exceptionOrNull()
                        if (err is CancellationException) throw err
                        // Stop flushing this cycle if offline/unauthenticated; keep file for retry.
                        if (err is IllegalStateException) break
                        if (err is FirebaseFirestoreException &&
                            (err.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                                err.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ||
                                err.code == FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED)
                        ) {
                            break
                        }
                        // Drop malformed/rejected reports so they never loop forever.
                        runCatching { file.delete() }
                    }
                }
            }
        }
    }

    private fun buildSanitizedReport(
        errorType: String,
        throwable: Throwable?,
        source: ErrorReportSource,
        screen: String
    ): QueuedErrorReport {
        val rawStack = throwable?.stackTraceToString().orEmpty()
        val cleanType = ErrorSanitizer.sanitizeErrorType(
            errorType.ifBlank { throwable?.javaClass?.simpleName }
        )
        val cleanMessage = ErrorSanitizer.sanitizeMessage(
            throwable?.message ?: errorType
        )
        val cleanStack = ErrorSanitizer.sanitizeStackTrace(rawStack)
        val cleanScreen = ErrorSanitizer.sanitizeScreen(screen)
        val topFrame = ErrorSanitizer.extractTopAppFrame(cleanStack)
        val fp = ErrorSanitizer.computeFingerprint(cleanType, topFrame, cleanScreen)
        val deviceLabel = listOfNotNull(
            Build.MANUFACTURER?.trim()?.takeIf { it.isNotEmpty() },
            Build.MODEL?.trim()?.takeIf { it.isNotEmpty() }
        ).joinToString(" ").ifBlank { "Android" }

        return QueuedErrorReport(
            id = "err_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(8)}",
            errorType = cleanType,
            message = cleanMessage,
            stackTrace = cleanStack,
            source = source,
            screen = cleanScreen,
            appVersion = ErrorSanitizer.sanitizeShortField(APP_VERSION, ErrorSanitizer.MAX_VERSION_LEN, "1.0.0"),
            androidVersion = ErrorSanitizer.sanitizeShortField(Build.VERSION.RELEASE ?: Build.VERSION.SDK_INT.toString(), ErrorSanitizer.MAX_VERSION_LEN, "unknown"),
            deviceModel = ErrorSanitizer.sanitizeShortField(deviceLabel, ErrorSanitizer.MAX_DEVICE_LEN, "Android"),
            fingerprint = fp,
            createdAtMillis = System.currentTimeMillis()
        )
    }

    private fun queueDir(context: Context): File = File(context.noBackupFilesDir, QUEUE_DIR_NAME)

    private fun persistReportLocally(context: Context, report: QueuedErrorReport) {
        val dir = queueDir(context)
        if (!dir.exists() && !dir.mkdirs()) return
        val existing = dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
            ?.sortedBy { it.lastModified() }
            .orEmpty()
        if (existing.size >= MAX_QUEUED_FILES) {
            existing.take(existing.size - MAX_QUEUED_FILES + 1).forEach { runCatching { it.delete() } }
        }
        val json = JSONObject().apply {
            put("id", report.id)
            put("errorType", report.errorType)
            put("message", report.message)
            put("stackTrace", report.stackTrace)
            put("source", report.source.wireValue)
            put("screen", report.screen)
            put("appVersion", report.appVersion)
            put("androidVersion", report.androidVersion)
            put("deviceModel", report.deviceModel)
            put("fingerprint", report.fingerprint)
            put("createdAtMillis", report.createdAtMillis)
        }
        File(dir, "${report.id}.json").writeText(json.toString(), Charsets.UTF_8)
    }

    private fun readReport(file: File): QueuedErrorReport {
        val json = JSONObject(file.readText(Charsets.UTF_8))
        return QueuedErrorReport(
            id = json.optString("id"),
            errorType = json.optString("errorType"),
            message = json.optString("message"),
            stackTrace = json.optString("stackTrace"),
            source = ErrorReportSource.fromWire(json.optString("source")),
            screen = json.optString("screen"),
            appVersion = json.optString("appVersion"),
            androidVersion = json.optString("androidVersion"),
            deviceModel = json.optString("deviceModel"),
            fingerprint = json.optString("fingerprint"),
            createdAtMillis = json.optLong("createdAtMillis", System.currentTimeMillis())
        )
    }
}
