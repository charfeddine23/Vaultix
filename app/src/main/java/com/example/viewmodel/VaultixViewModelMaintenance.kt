package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.viewModelScope
import com.example.data.DebtEntity
import com.example.data.DebtType
import com.example.data.SessionMetaStore
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.i18n.formatDzdAmount
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Calendar
import com.example.notification.DebtReminderScheduler
import com.example.sms.AlgPosteSmsAnalyzer
import com.example.sms.AlgPosteSmsCodec
import com.example.sms.AlgPosteSmsInboxScanner
import com.example.sms.TaxExpenseAutoLogger
import com.example.cloud.CloudPendingSyncCache
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay


internal fun VaultixViewModel.persistSavedQuickAccount(
    displayName: String,
    email: String = "",
    isCloudLinked: Boolean = false,
    uid: String = ""
) {
    val cleanName = displayName.trim()
    val cleanEmail = email.trim()
    if (cleanName.isBlank() && cleanEmail.isBlank()) return
    val resolvedName = cleanName.ifBlank { cleanEmail.substringBefore('@') }
    _savedQuickAccountName.value = resolvedName
    _savedQuickAccountEmail.value = cleanEmail
    _savedQuickAccountIsCloud.value = isCloudLinked
    _savedQuickAccountUid.value = uid
    _savedQuickAccountActive.value = true
    SessionMetaStore.saveQuickAccount(
        context = getApplication<Application>(),
        displayName = resolvedName,
        email = cleanEmail,
        isCloudLinked = isCloudLinked,
        uid = uid
    )
}

internal fun VaultixViewModel.clearSavedQuickAccount() {
    _savedQuickAccountActive.value = false
    _savedQuickAccountName.value = ""
    _savedQuickAccountEmail.value = ""
    _savedQuickAccountIsCloud.value = false
    _savedQuickAccountUid.value = ""
    SessionMetaStore.clearQuickAccount(getApplication<Application>())
}


internal fun VaultixViewModel.triggerAuthSuccessTransition(
    kind: AuthTransitionKind,
    displayName: String
) {
    authTransitionJob?.cancel()
    val cleanName = displayName.trim()
    _authTransitionState.value = AuthTransitionState.Active(
        kind = kind,
        displayName = cleanName,
        isCompleted = false
    )
    authTransitionJob = viewModelScope.launch {
        delay(2000L)
        _authTransitionState.value = AuthTransitionState.Active(
            kind = kind,
            displayName = cleanName,
            isCompleted = true
        )
        delay(1350L)
        _authTransitionState.value = AuthTransitionState.None
    }
}

internal fun VaultixViewModel.clearAuthTransition() {
    authTransitionJob?.cancel()
    authTransitionJob = null
    _authTransitionState.value = AuthTransitionState.None
}


internal suspend fun VaultixViewModel.syncDebtRemindersForActiveRealm(debtsOverride: List<DebtEntity>? = null) {
    val appCtx = getApplication<Application>()
    val debtsList = debtsOverride ?: withContext(Dispatchers.IO) { activeDao().getAllDebtsList() }
    DebtReminderScheduler.rescheduleAllReminders(appCtx, debtsList)
    if (_storageRealm.value == StorageRealm.CLOUD_MEMORY) {
        val uid = _activeCloudUid.value.ifBlank {
            runCatching { firebaseAuth?.currentUser?.uid }.getOrNull().orEmpty()
        }
        if (uid.isNotBlank()) {
            withContext(Dispatchers.IO) {
                DebtReminderScheduler.saveCloudReminderSnapshot(appCtx, uid, debtsList)
            }
        }
    }
}

internal suspend fun VaultixViewModel.drainQueuedCloudSms(uid: String) {
    if (uid.isBlank() || _storageRealm.value != StorageRealm.CLOUD_MEMORY) return
    if (!_hasCloudSessionSnapshotSynced.value || needsInitialCloudPullBeforePushForUid != null) return
    val appCtx = getApplication<Application>()
    val queued = withContext(Dispatchers.IO) {
        CloudPendingSyncCache.drainCloudQueuedSms(appCtx, uid)
    }
    if (queued.isEmpty()) return

    withContext(Dispatchers.IO) {
        val archivedToInsert = queued.mapNotNull { item ->
            AlgPosteSmsAnalyzer.toArchivedEntity(
                sender = item.sender,
                body = item.body,
                timestampMillis = item.timestampMillis,
                captureSource = "RECEIVER",
                allowAnySenderForManualTest = false
            )
        }
        if (archivedToInsert.isNotEmpty()) {
            activeDao().insertArchivedSmsIfMissing(archivedToInsert)
        }
        val permanentSnaps = AlgPosteSmsAnalyzer.reconstructSnapshotsFromArchive(
            activeDao().getAllArchivedAlgPosteSmsList()
        )
        val directSnaps = queued.mapNotNull { item ->
            AlgPosteSmsAnalyzer.parseBalanceSnapshot(
                sender = item.sender,
                body = item.body,
                timestampMillis = item.timestampMillis,
                allowAnySenderForManualTest = false
            )
        }
        val directSuggestions = queued.mapNotNull { item ->
            AlgPosteSmsAnalyzer.parseSms(
                sender = item.sender,
                body = item.body,
                timestampMillis = item.timestampMillis,
                allowAnySenderForManualTest = false
            )
        }

        val addedSourceSmsIds = activeDao().getAllSourceSmsIds()
            .map { AlgPosteSmsCodec.canonicalSmsKey(it) }
            .filter { it.isNotEmpty() }
            .toSet()
        val newSnapIds = directSnaps.map { it.id }.toSet()
        prefsManager.updateSettings { current ->
            if (_storageRealm.value != StorageRealm.CLOUD_MEMORY) return@updateSettings current
            val processed = AlgPosteSmsCodec.parseProcessedKeys(current.processedSmsKeysJson)
            val existing = AlgPosteSmsCodec.parseSuggestions(current.pendingSmsSuggestionsJson)
            val existingHistory = AlgPosteSmsCodec.parseBalanceHistory(current.smsBalanceHistoryJson)
            val mergedHistory = (existingHistory + permanentSnaps + directSnaps)
                .distinctBy { it.id }
                .sortedBy { it.timestampMillis }
            val latestSnap = mergedHistory.maxByOrNull { it.timestampMillis }

            val existingFailed = AlgPosteSmsCodec.parseFailedTransactions(current.detectedFailedSmsTransactionsJson)
            val dismissedFailedIds = AlgPosteSmsCodec.parseProcessedKeys(current.dismissedFailedSmsIdsJson)
            val failedAnalysis = AlgPosteSmsAnalyzer.analyzeFailedTransactions(
                snapshots = mergedHistory,
                existingEntries = existingFailed,
                dismissedIds = dismissedFailedIds
            )
            val excludedIds = failedAnalysis.excludedSuggestionSmsIds
            val cleanedExisting = existing.filterNot {
                it.id.removePrefix("bal_op_") in excludedIds
            }
            val existingBaseIds = cleanedExisting.map { it.id.removePrefix("bal_op_") }.toSet()

            val newPending = if (current.baridiMobSmsSyncEnabled) {
                val baseline = current.smsSyncBaselineTimestampMillis
                val explicitFiltered = directSuggestions.filter { s ->
                    (baseline <= 0L || s.receivedAtMillis > baseline) &&
                        s.id.removePrefix("bal_op_") !in excludedIds
                }
                val deltaOps = AlgPosteSmsAnalyzer.detectBalanceOperationSuggestions(
                    snapshots = mergedHistory,
                    minTimestampMillis = baseline,
                    excludedSmsIds = excludedIds
                ).filter { op ->
                    val baseKey = op.id.removePrefix("bal_op_")
                    baseKey in newSnapIds
                }
                (explicitFiltered + deltaOps)
                    .distinctBy { it.id.removePrefix("bal_op_") }
                    .filter { candidate ->
                        val baseKey = candidate.id.removePrefix("bal_op_")
                        !AlgPosteSmsCodec.isProcessedKey(candidate.id, processed, addedSourceSmsIds) &&
                            baseKey !in existingBaseIds
                    }
            } else {
                emptyList()
            }

            val existingTaxes = AlgPosteSmsCodec.parseTaxAnomalies(current.detectedSmsTaxesJson)
            val updatedTaxes = AlgPosteSmsAnalyzer.detectTaxAnomalies(
                snapshots = mergedHistory,
                existingAnomalies = existingTaxes,
                failedAnalysis = failedAnalysis
            )

            current.copy(
                pendingSmsSuggestionsJson = AlgPosteSmsCodec.encodeSuggestions(
                    (newPending + cleanedExisting).distinctBy { it.id.removePrefix("bal_op_") }
                ),
                smsBalanceHistoryJson = AlgPosteSmsCodec.encodeBalanceHistory(mergedHistory),
                detectedSmsTaxesJson = AlgPosteSmsCodec.encodeTaxAnomalies(updatedTaxes),
                detectedFailedSmsTransactionsJson = AlgPosteSmsCodec.encodeFailedTransactions(failedAnalysis.failedTransactions),
                latestSmsBalanceAmount = latestSnap?.balance ?: current.latestSmsBalanceAmount,
                latestSmsBalanceUpdatedAt = latestSnap?.timestampMillis ?: current.latestSmsBalanceUpdatedAt,
                latestSmsBalanceRawSnippet = latestSnap?.rawBody ?: current.latestSmsBalanceRawSnippet
            )
        }
        TaxExpenseAutoLogger.logFutureTaxesIfEnabled(
            dao = activeDao(),
            prefsManager = prefsManager,
            isArabic = settings.value.language == "ar"
        )
        triggerRealtimeCloudSync()
    }
}

internal suspend fun VaultixViewModel.runActiveRealmMaintenanceAndSmsScan() {
    if (_storageRealm.value == StorageRealm.SIGNED_OUT) return
    try {
        checkAndApplySalaryScheduler()
        checkAndExecuteAutoPayDebts()
        val currentDebts = activeDao().getAllDebtsList()
        syncDebtRemindersForActiveRealm(currentDebts)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
    }
    val isCloudSyncedReady = _storageRealm.value != StorageRealm.CLOUD_MEMORY ||
        (_hasCloudSessionSnapshotSynced.value && needsInitialCloudPullBeforePushForUid == null)
    if (!isCloudSyncedReady) return
    if (_storageRealm.value == StorageRealm.CLOUD_MEMORY) {
        val uid = _activeCloudUid.value.ifBlank {
            runCatching { firebaseAuth?.currentUser?.uid }.getOrNull().orEmpty()
        }
        if (uid.isNotBlank()) {
            runCatching { drainQueuedCloudSms(uid) }
        }
    }
    val cfg = settings.value
    if (cfg.hasCompletedPermissionsOnboarding && AlgPosteSmsInboxScanner.hasSmsPermissions(getApplication<Application>())) {
        if (cfg.baridiMobSmsSyncEnabled) {
            scanAlgPosteSmsInbox(getApplication<Application>(), showFeedback = false)
        } else {
            refreshCurrentBalanceOnlyFromInbox(getApplication<Application>(), showFeedback = false)
        }
    }
    triggerRealtimeCloudSync()
}

internal suspend fun VaultixViewModel.cleanExistingMockDataIfPresent() {
    val prefs = getApplication<Application>().getSharedPreferences("vaultix_guest_prefs", Context.MODE_PRIVATE)
    val cleaned = prefs.getBoolean("mock_data_cleaned_permanent_v2", false)
    if (!cleaned) {
        val guestDao = guestDatabase.appDao()
        val allTrans = guestDao.getAllTransactionsList()
        val mockTitles = setOf(
            "Monthly Salary Deposit",
            "Supermarket & Groceries",
            "Sonelgaz Electricity & Gas",
            "UI/UX Mobile Design"
        )
        for (t in allTrans) {
            if (t.title in mockTitles) {
                guestDao.deleteTransaction(t)
            }
        }

        val allDebts = guestDao.getAllDebtsList()
        val mockPersons = setOf("Mohamed Lamine", "Karim Benali")
        for (d in allDebts) {
            if (d.personName in mockPersons && (d.note.contains("spare parts") || d.note.contains("Laptop sale"))) {
                guestDao.deleteDebt(d)
            }
        }
        prefs.edit().putBoolean("mock_data_cleaned_permanent_v2", true).apply()
    }
}

/**
 * Smart Salary Scheduler:
 * Checks if current day >= salary payday for the current month.
 * If not already credited this month (or forced manually), credits wallet balance
 * and immediately triggers real-time Cloud sync.
 */
suspend fun VaultixViewModel.checkAndApplySalaryScheduler(force: Boolean = false) {
    val attributed = withContext(Dispatchers.IO) {
        salarySchedulerMutex.withLock {
            if (_storageRealm.value == StorageRealm.SIGNED_OUT) return@withLock false
            val userConfig = settings.value
            if (!userConfig.hasLocalAccount) return@withLock false
            if (!userConfig.salaryAutoCredit && !force) return@withLock false

            val isAr = userConfig.language == "ar"
            if (!userConfig.salaryAmount.isFinite() || userConfig.salaryAmount <= 0.0) {
                if (force) {
                    _toastEvent.emit(
                        if (isAr) "يرجى إدخال قيمة راتب صالحة أكبر من 0"
                        else "Please enter a valid salary amount greater than 0"
                    )
                }
                return@withLock false
            }

            val cal = Calendar.getInstance()
            val currentYear = cal.get(Calendar.YEAR)
            val currentMonth = cal.get(Calendar.MONTH) + 1 // 1-12
            val currentDay = cal.get(Calendar.DAY_OF_MONTH)
            val maxDayInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val effectivePayday = userConfig.salaryPayday.coerceIn(1, maxDayInMonth)
            val monthYearKey = "$currentYear-$currentMonth"

            if (force || (currentDay >= effectivePayday && userConfig.lastCreditedMonthYear != monthYearKey)) {
                val cleanEmployer = userConfig.salaryEmployer.trim()
                val title = if (isAr) {
                    if (cleanEmployer.isNotBlank()) "راتب $cleanEmployer" else "إيداع الراتب"
                } else {
                    if (cleanEmployer.isNotBlank()) "$cleanEmployer Salary" else "Salary Deposit"
                }.take(160)
                val note = if (force) {
                    if (isAr) "إيداع يدوي فوري للراتب ($monthYearKey)"
                    else "Manual Salary Deposit ($monthYearKey)"
                } else {
                    if (isAr) "إيداع تلقائي من مجدول الراتب الذكي ($monthYearKey)"
                    else "Smart Salary Scheduler automatic deposit ($monthYearKey)"
                }.take(500)
                val formattedSalary = formatDzdAmount(userConfig.salaryAmount, if (isAr) "د.ج" else "DZD")

                activeDao().insertTransaction(
                    TransactionEntity(
                        type = TransactionType.INCOME,
                        amount = userConfig.salaryAmount,
                        category = "salary",
                        title = title,
                        note = note,
                        dateMillis = System.currentTimeMillis(),
                        isSalaryCredit = true
                    )
                )
                prefsManager.updateSettings(commitSync = true) {
                    it.copy(lastCreditedMonthYear = monthYearKey)
                }
                _toastEvent.emit(
                    if (force) {
                        if (isAr) "تم إيداع راتب $formattedSalary في المحفظة ومزامنته!"
                        else "Salary of $formattedSalary deposited and synced!"
                    } else {
                        if (isAr) "تم إيداع راتب $formattedSalary تلقائياً!"
                        else "Salary of $formattedSalary credited automatically!"
                    }
                )
                true
            } else {
                false
            }
        }
    }
    if (attributed) {
        triggerRealtimeCloudSync()
    }
}

/**
 * Debt Management with Auto-Payment:
 * Scans for pending debts with autoPayOnDueDate = true whose due date has arrived.
 */
/**
 * Debt Management with Auto-Payment:
 * Handles both one-time due date settlements and recurring monthly installments.
 */
suspend fun VaultixViewModel.checkAndExecuteAutoPayDebts() {
    val now = System.currentTimeMillis()
    val cal = Calendar.getInstance()
    val currentYear = cal.get(Calendar.YEAR)
    val currentMonth = cal.get(Calendar.MONTH) + 1
    val currentDay = cal.get(Calendar.DAY_OF_MONTH)
    val maxDayInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val monthYearKey = "$currentYear-$currentMonth"

    val autoDebts = activeDao().getPendingAutoPayDebts()
    val isAr = settings.value.language == "ar"

    for (debt in autoDebts) {
        if (debt.isRecurringMonthlyInstallment) {
            // Monthly recurring installment check (clamp 29-31 to shorter months)
            val effectiveInstallmentDay = debt.installmentDayOfMonth.coerceIn(1, maxDayInMonth)
            if (currentDay >= effectiveInstallmentDay && debt.lastInstallmentCreditedMonth != monthYearKey) {
                val payNow = if (debt.monthlyInstallmentAmount > 0) {
                    minOf(debt.monthlyInstallmentAmount, debt.remainingAmount)
                } else debt.remainingAmount

                val newRemaining = (debt.remainingAmount - payNow).coerceAtLeast(0.0)
                val isFullySettled = newRemaining <= 0.001

                activeDao().updateDebt(
                    debt.copy(
                        remainingAmount = newRemaining,
                        lastInstallmentCreditedMonth = monthYearKey,
                        isPaid = isFullySettled,
                        paidDateMillis = if (isFullySettled) now else null
                    )
                )

                if (debt.type == DebtType.OWED_BY_ME) {
                    activeDao().insertTransaction(
                        TransactionEntity(
                            type = TransactionType.EXPENSE,
                            amount = payNow,
                            category = "debt_payment",
                            title = if (isAr) "قسط تلقائي: ${debt.personName}" else "Auto-Installment: ${debt.personName}",
                            note = if (isAr) "قسط شهري تلقائي ($monthYearKey) - المتبقي: ${newRemaining.toLong()} د.ج"
                            else "Monthly auto-installment ($monthYearKey) - Rem: ${newRemaining.toLong()} DZD",
                            dateMillis = now
                        )
                    )
                } else {
                    activeDao().insertTransaction(
                        TransactionEntity(
                            type = TransactionType.INCOME,
                            amount = payNow,
                            category = "debt_collection",
                            title = if (isAr) "تحصيل قسط تلقائي: ${debt.personName}" else "Auto-Collected Installment: ${debt.personName}",
                            note = if (isAr) "قسط شهري تلقائي ($monthYearKey) - المتبقي: ${newRemaining.toLong()} د.ج"
                            else "Monthly auto-installment ($monthYearKey) - Rem: ${newRemaining.toLong()} DZD",
                            dateMillis = now
                        )
                    )
                }
                _toastEvent.emit(
                    if (isAr) "تمت معالجة قسط تلقائي بقيمة ${formatDzdAmount(payNow, "د.ج")} لـ ${debt.personName}"
                    else "Auto-installment of $payNow DZD processed for ${debt.personName}"
                )
            }
        } else {
            // One-time full debt settlement on due date
            if (debt.dueDateMillis <= now) {
                val payAmount = if (debt.remainingAmount > 0) debt.remainingAmount else debt.amount
                activeDao().updateDebt(
                    debt.copy(
                        remainingAmount = 0.0,
                        isPaid = true,
                        paidDateMillis = now
                    )
                )
                if (debt.type == DebtType.OWED_BY_ME) {
                    activeDao().insertTransaction(
                        TransactionEntity(
                            type = TransactionType.EXPENSE,
                            amount = payAmount,
                            category = "debt_payment",
                            title = if (isAr) "سداد دين تلقائي: ${debt.personName}" else "Auto-Paid Debt: ${debt.personName}",
                            note = if (isAr) "تنفيذ تلقائي لسداد الدين عند الاستحقاق (${debt.note})"
                            else "Automatic debt execution on due date (${debt.note})",
                            dateMillis = now
                        )
                    )
                } else {
                    activeDao().insertTransaction(
                        TransactionEntity(
                            type = TransactionType.INCOME,
                            amount = payAmount,
                            category = "debt_collection",
                            title = if (isAr) "تحصيل دين تلقائي: ${debt.personName}" else "Auto-Received Debt: ${debt.personName}",
                            note = if (isAr) "تحصيل تلقائي للدين عند الاستحقاق (${debt.note})"
                            else "Automatic debt collection on due date (${debt.note})",
                            dateMillis = now
                        )
                    )
                }
            }
        }
    }
    syncDebtRemindersForActiveRealm()
    triggerRealtimeCloudSync()
}

// Transaction Actions

