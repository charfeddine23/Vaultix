package com.example.notification

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppDatabase
import com.example.notification.DebtReminderScheduler.CHANNEL_ID
import com.example.notification.DebtReminderScheduler.EXTRA_DEBT_ID
import com.example.notification.DebtReminderScheduler.EXTRA_IS_OWED_BY_ME
import com.example.notification.DebtReminderScheduler.EXTRA_PERSON_NAME
import com.example.notification.DebtReminderScheduler.EXTRA_REMAINING_AMOUNT
import com.example.ui.i18n.formatDzdAmount
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DebtReminderReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "DebtReminderReceiver"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return

        val realm = com.example.data.SessionMetaStore.getSessionRealm(context)
        if (realm == com.example.data.SessionMetaStore.REALM_NONE) {
            if (com.example.BuildConfig.DEBUG) Log.d(TAG, "User is signed out; suppressing debt reminder notification.")
            return
        }

        val isArabic = com.example.data.PreferencesManager.readLanguageFast(context) == "ar"
        val debtId = intent.getLongExtra(EXTRA_DEBT_ID, -1L)
        val personName = intent.getStringExtra(EXTRA_PERSON_NAME)
            ?: if (isArabic) "جهة اتصال" else "Contact"
        val remainingAmount = intent.getDoubleExtra(EXTRA_REMAINING_AMOUNT, 0.0)
        val isOwedByMe = intent.getBooleanExtra(EXTRA_IS_OWED_BY_ME, true)

        if (com.example.BuildConfig.DEBUG) Log.d(TAG, "Debt reminder received for ID: $debtId")

        // Make sure notification channel exists
        DebtReminderScheduler.createNotificationChannel(context)

        // Check POST_NOTIFICATIONS permission on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permissionStatus = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            )
            if (permissionStatus != PackageManager.PERMISSION_GRANTED) {
                if (com.example.BuildConfig.DEBUG) Log.w(TAG, "Notification permission not granted, skipping notification")
                return
            }
        }

        // Keep BroadcastReceiver alive safely during async DB verification (Guest realm only)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (debtId > 0) {
                    if (realm == com.example.data.SessionMetaStore.REALM_GUEST || realm.isBlank()) {
                        val db = AppDatabase.getDatabase(context)
                        val debt = db.appDao().getDebtById(debtId)
                        if (debt == null || debt.isPaid || debt.remainingAmount <= 0.001) {
                            if (com.example.BuildConfig.DEBUG) Log.d(TAG, "Debt $debtId is missing, paid, or settled. Notification suppressed.")
                            return@launch
                        }
                    } else if (realm == com.example.data.SessionMetaStore.REALM_CLOUD) {
                        val cloudUid = com.example.data.SessionMetaStore.getLastCloudUid(context).trim()
                        if (cloudUid.isNotEmpty()) {
                            val snapshot = DebtReminderScheduler.loadCloudReminderSnapshotOrNull(context, cloudUid)
                            if (snapshot != null) {
                                val debt = snapshot.firstOrNull { it.id == debtId }
                                if (debt == null || debt.isPaid || debt.remainingAmount <= 0.001) {
                                    if (com.example.BuildConfig.DEBUG) Log.d(TAG, "Cloud debt $debtId is missing, paid, or settled. Notification suppressed.")
                                    return@launch
                                }
                            }
                        }
                    }
                }

                postNotification(context, debtId, personName, remainingAmount, isOwedByMe)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (com.example.BuildConfig.DEBUG) Log.e(TAG, "Error handling debt reminder broadcast", e)
            } finally {
                runCatching { pendingResult.finish() }
            }
        }
    }

    private fun postNotification(
        context: Context,
        debtId: Long,
        personName: String,
        amount: Double,
        isOwedByMe: Boolean
    ) {
        val isArabic = com.example.data.PreferencesManager.readLanguageFast(context) == "ar"
        val formattedAmount = formatDzdAmount(amount, if (isArabic) "د.ج" else "DZD")

        val title = if (isArabic) {
            if (isOwedByMe) "موعد سداد دين غداً: $formattedAmount"
            else "موعد تحصيل دين غداً: $formattedAmount"
        } else {
            if (isOwedByMe) "Debt Due Tomorrow: $formattedAmount"
            else "Receivable Due Tomorrow: $formattedAmount"
        }

        val message = if (isArabic) {
            if (isOwedByMe) "تذكير: دفعتك بمبلغ $formattedAmount إلى $personName مستحقة خلال 24 ساعة."
            else "تذكير: مبلغ $formattedAmount المستحق لك من $personName متوقع سداده غداً."
        } else {
            if (isOwedByMe) "Reminder: Your payment of $formattedAmount to $personName is due in 24 hours."
            else "Reminder: Payment of $formattedAmount from $personName is expected tomorrow."
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("NAVIGATE_TO", "DEBTS")
            putExtra("HIGHLIGHT_DEBT_ID", debtId)
        }

        val contentPendingIntent = PendingIntent.getActivity(
            context,
            (debtId and 0x7FFFFFFF).toInt(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val publicNotification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_vaultix)
            .setContentTitle(if (isArabic) "تذكير بموعد مالي" else "Financial Reminder")
            .setContentText(if (isArabic) "افتح التطبيق لعرض تفاصيل التذكير" else "Open app to view reminder details")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .build()

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_vaultix)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotification)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        val notificationId = (debtId and 0x7FFFFFFF).toInt().coerceAtLeast(1001)
        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            if (com.example.BuildConfig.DEBUG) Log.d(TAG, "Successfully posted debt reminder notification for ID: $debtId")
        } catch (e: SecurityException) {
            if (com.example.BuildConfig.DEBUG) Log.e(TAG, "SecurityException while showing notification", e)
        }
    }
}
