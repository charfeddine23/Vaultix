package com.example.telemetry

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ErrorReportSource(val wireValue: String) {
    CRASH("CRASH"),
    HANDLED("HANDLED"),
    CLOUD_SYNC("CLOUD_SYNC");

    companion object {
        fun fromWire(raw: String?): ErrorReportSource =
            entries.firstOrNull { it.wireValue == raw } ?: HANDLED
    }
}

enum class ErrorReportStatus(val wireValue: String) {
    OPEN("OPEN"),
    RESOLVED("RESOLVED");

    companion object {
        fun fromWire(raw: String?): ErrorReportStatus =
            entries.firstOrNull { it.wireValue == raw } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class AppErrorReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val errorType: String = "",
    val message: String = "",
    val stackTrace: String = "",
    val source: String = ErrorReportSource.HANDLED.wireValue,
    val screen: String = "",
    val appVersion: String = "",
    val androidVersion: String = "",
    val deviceModel: String = "",
    val fingerprint: String = "",
    val status: String = ErrorReportStatus.OPEN.wireValue,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedSource: ErrorReportSource get() = ErrorReportSource.fromWire(source)
    val parsedStatus: ErrorReportStatus get() = ErrorReportStatus.fromWire(status)
    val isResolved: Boolean get() = parsedStatus == ErrorReportStatus.RESOLVED
}

data class QueuedErrorReport(
    val id: String,
    val errorType: String,
    val message: String,
    val stackTrace: String,
    val source: ErrorReportSource,
    val screen: String,
    val appVersion: String,
    val androidVersion: String,
    val deviceModel: String,
    val fingerprint: String,
    val createdAtMillis: Long
)

data class DeveloperConsoleStats(
    val totalUsers: Long = 0L,
    val activeUsers7d: Long = 0L,
    val newUsers7d: Long = 0L,
    val openErrorsCount: Long = 0L,
    val resolvedErrorsCount: Long = 0L
)

data class DeveloperConsoleUiState(
    val isCheckingAccess: Boolean = false,
    val isDeveloper: Boolean = false,
    val developerEmail: String = "",
    val isLoadingConsole: Boolean = false,
    val isUpdatingEmail: Boolean = false,
    val stats: DeveloperConsoleStats = DeveloperConsoleStats(),
    val reports: List<AppErrorReport> = emptyList(),
    val errorMessage: String? = null,
    val emailTransferSuccessToken: Int = 0
)
