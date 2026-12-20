package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.AppDatabase
import com.example.update.AppUpdateManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DebtBootReceiver : BroadcastReceiver() {
    companion object {
        private const val TAG = "DebtBootReceiver"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            if (com.example.BuildConfig.DEBUG) Log.d(TAG, "Boot or package update detected ($action). Rescheduling debt reminders & cleaning updates.")
            try {
                DebtReminderScheduler.createNotificationChannel(context)
            } catch (e: Exception) {
                if (com.example.BuildConfig.DEBUG) Log.e(TAG, "Failed creating notification channel", e)
            }

            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    if (action == Intent.ACTION_MY_PACKAGE_REPLACED) {
                        AppUpdateManager.cleanupObsoleteUpdates(context)
                    }
                    val realm = com.example.data.SessionMetaStore.getSessionRealm(context)
                    when {
                        realm == com.example.data.SessionMetaStore.REALM_GUEST || realm.isBlank() -> {
                            val db = AppDatabase.getDatabase(context)
                            val allDebts = db.appDao().getAllDebtsList()
                            DebtReminderScheduler.rescheduleAllReminders(context, allDebts)
                        }
                        realm == com.example.data.SessionMetaStore.REALM_CLOUD -> {
                            val cloudUid = com.example.data.SessionMetaStore.getLastCloudUid(context).trim()
                            if (cloudUid.isNotEmpty()) {
                                val cachedDebts = DebtReminderScheduler.loadCloudReminderSnapshot(context, cloudUid)
                                if (cachedDebts.isNotEmpty()) {
                                    DebtReminderScheduler.rescheduleAllReminders(context, cachedDebts)
                                }
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (com.example.BuildConfig.DEBUG) Log.e(TAG, "Error handling boot/package-replace broadcast", e)
                } finally {
                    try {
                        pendingResult.finish()
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }
}
