package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.viewModelScope
import com.example.ui.i18n.formatDzdAmount
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.sms.AlgPosteSmsAnalyzer
import com.example.sms.AlgPosteSmsCodec
import com.example.sms.AlgPosteSmsInboxScanner
import com.example.sms.TaxExpenseAutoLogger


// BaridiMob / ALG Poste SMS & Alert Sync Actions
fun VaultixViewModel.setBaridiMobSmsSyncEnabled(enabled: Boolean) {
    prefsManager.updateSettings(commitSync = true) { it.copy(baridiMobSmsSyncEnabled = enabled) }
    if (enabled && AlgPosteSmsInboxScanner.hasSmsPermissions(getApplication<Application>())) {
        scanAlgPosteSmsInbox(getApplication<Application>(), showFeedback = false)
    }
}

/**
 * Skip all historical ALG Poste SMS and start counting from zero.
 * Every future SMS arriving after this timestamp will immediately be suggested
 * in Expense (-) or Income (+), extract balance, and check tax variance.
 */
fun VaultixViewModel.skipOldSmsAndStartFresh() {
    val now = System.currentTimeMillis()
    val hasPerm = AlgPosteSmsInboxScanner.hasSmsPermissions(getApplication<Application>())
    prefsManager.updateSettings(commitSync = true) { current ->
        current.copy(
            smsSyncBaselineTimestampMillis = now,
            baridiMobSmsSyncEnabled = if (hasPerm) true else current.baridiMobSmsSyncEnabled,
            pendingSmsSuggestionsJson = "[]",
            processedSmsKeysJson = "[]"
        )
    }
    viewModelScope.launch {
        val isAr = settings.value.language == "ar"
        _toastEvent.emit(
            if (isAr) "تم تخطي الاقتراحات القديمة والبدء من الصفر — الأرصدة محفوظة وأي رسالة جديدة ستُقترح فوراً"
            else "Skipped old SMS suggestions & started fresh — balances kept and new alerts suggest immediately"
        )
    }
}

fun VaultixViewModel.resetSmsBaselineAndRescan(context: Context = getApplication<Application>()) {
    prefsManager.updateSettings(commitSync = true) {
        it.copy(
            smsSyncBaselineTimestampMillis = 0L,
            dismissedFailedSmsIdsJson = "[]"
        )
    }
    scanAlgPosteSmsInbox(context, showFeedback = true)
}

fun VaultixViewModel.refreshCurrentBalanceOnlyFromInbox(
    context: Context = getApplication<Application>(),
    showFeedback: Boolean = true
) {
    viewModelScope.launch {
        val isAr = settings.value.language == "ar"
        if (!AlgPosteSmsInboxScanner.hasSmsPermissions(context)) {
            if (showFeedback) {
                _toastEvent.emit(
                    if (isAr) "يرجى منح صلاحية قراءة الرسائل النصية أولاً"
                    else "Please grant SMS read permission first"
                )
            }
            return@launch
        }
        val (snapshots, archivedSnapshots) = withContext(Dispatchers.IO) {
            val rawList = AlgPosteSmsInboxScanner.scanAllRawAlgPosteSms(context)
            val toArchive = rawList.mapNotNull { raw ->
                AlgPosteSmsAnalyzer.toArchivedEntity(
                    sender = raw.sender,
                    body = raw.body,
                    timestampMillis = raw.dateMillis,
                    captureSource = "INBOX",
                    allowAnySenderForManualTest = false
                )
            }
            if (toArchive.isNotEmpty()) {
                activeDao().insertArchivedSmsIfMissing(toArchive)
            }
            val liveSnaps = AlgPosteSmsInboxScanner.scanAllBalanceSnapshots(context)
            val permanentSnaps = AlgPosteSmsAnalyzer.reconstructSnapshotsFromArchive(
                activeDao().getAllArchivedAlgPosteSmsList()
            )
            liveSnaps to permanentSnaps
        }
        if (snapshots.isEmpty() && archivedSnapshots.isEmpty()) {
            if (showFeedback) {
                _toastEvent.emit(
                    if (isAr) "لم يتم العثور على أرصدة في رسائل بريد الجزائر أو بريدي موب"
                    else "No balances found in ALG Poste / BaridiMob SMS inbox"
                )
            }
            return@launch
        }

        var totalHistoryCount = 0
        var latestBalance: Double? = null
        withContext(Dispatchers.IO) {
            val addedSourceSmsIds = activeDao().getAllSourceSmsIds()
                .map { AlgPosteSmsCodec.canonicalSmsKey(it) }
                .filter { it.isNotEmpty() }
                .toSet()
            prefsManager.updateSettings { current ->
                val existingHistory = AlgPosteSmsCodec.parseBalanceHistory(current.smsBalanceHistoryJson)
                val mergedHistory = (existingHistory + archivedSnapshots + snapshots)
                    .distinctBy { it.id }
                    .sortedBy { it.timestampMillis }
                val latestSnap = mergedHistory.maxByOrNull { it.timestampMillis }
                totalHistoryCount = mergedHistory.size
                latestBalance = latestSnap?.balance ?: current.latestSmsBalanceAmount.takeIf {
                    current.latestSmsBalanceUpdatedAt > 0L || it >= 0.0
                }

                val existingFailed = AlgPosteSmsCodec.parseFailedTransactions(current.detectedFailedSmsTransactionsJson)
                val dismissedFailedIds = AlgPosteSmsCodec.parseProcessedKeys(current.dismissedFailedSmsIdsJson)
                val failedAnalysis = AlgPosteSmsAnalyzer.analyzeFailedTransactions(
                    snapshots = mergedHistory,
                    existingEntries = existingFailed,
                    dismissedIds = dismissedFailedIds
                )
                val excludedIds = failedAnalysis.excludedSuggestionSmsIds

                val existingTaxes = AlgPosteSmsCodec.parseTaxAnomalies(current.detectedSmsTaxesJson)
                val updatedTaxes = AlgPosteSmsAnalyzer.detectTaxAnomalies(
                    snapshots = mergedHistory,
                    existingAnomalies = existingTaxes,
                    failedAnalysis = failedAnalysis
                )

                val existingPending = AlgPosteSmsCodec.parseSuggestions(current.pendingSmsSuggestionsJson)
                val cleanedExistingPending = existingPending.filterNot {
                    it.id.removePrefix("bal_op_") in excludedIds
                }
                val canGenerateSuggestions = _storageRealm.value != StorageRealm.CLOUD_MEMORY ||
                    (_hasCloudSessionSnapshotSynced.value && needsInitialCloudPullBeforePushForUid == null)
                val updatedPendingJson = if (canGenerateSuggestions && current.baridiMobSmsSyncEnabled) {
                    val processed = AlgPosteSmsCodec.parseProcessedKeys(current.processedSmsKeysJson)
                    val existingBaseIds = cleanedExistingPending.map { it.id.removePrefix("bal_op_") }.toSet()
                    val existingHistoryBaseIds = existingHistory.map { it.id.removePrefix("bal_op_") }.toSet()
                    val deltaOps = AlgPosteSmsAnalyzer.detectBalanceOperationSuggestions(
                        snapshots = mergedHistory,
                        minTimestampMillis = current.smsSyncBaselineTimestampMillis,
                        excludedSmsIds = excludedIds
                    ).filter { op ->
                        val baseKey = op.id.removePrefix("bal_op_")
                        !AlgPosteSmsCodec.isProcessedKey(op.id, processed, addedSourceSmsIds) &&
                            baseKey !in existingBaseIds &&
                            baseKey !in existingHistoryBaseIds
                    }
                    AlgPosteSmsCodec.encodeSuggestions(
                        (deltaOps + cleanedExistingPending).distinctBy { it.id.removePrefix("bal_op_") }
                    )
                } else if (canGenerateSuggestions) {
                    AlgPosteSmsCodec.encodeSuggestions(cleanedExistingPending)
                } else {
                    current.pendingSmsSuggestionsJson
                }

                current.copy(
                    pendingSmsSuggestionsJson = updatedPendingJson,
                    latestSmsBalanceAmount = latestSnap?.balance ?: current.latestSmsBalanceAmount,
                    latestSmsBalanceUpdatedAt = latestSnap?.timestampMillis ?: current.latestSmsBalanceUpdatedAt,
                    latestSmsBalanceRawSnippet = latestSnap?.rawBody ?: current.latestSmsBalanceRawSnippet,
                    smsBalanceHistoryJson = AlgPosteSmsCodec.encodeBalanceHistory(mergedHistory),
                    detectedSmsTaxesJson = AlgPosteSmsCodec.encodeTaxAnomalies(updatedTaxes),
                    detectedFailedSmsTransactionsJson = AlgPosteSmsCodec.encodeFailedTransactions(failedAnalysis.failedTransactions)
                )
            }
            TaxExpenseAutoLogger.logFutureTaxesIfEnabled(
                dao = activeDao(),
                prefsManager = prefsManager,
                isArabic = isAr
            )
        }
        triggerRealtimeCloudSync()
        val extractedBal = latestBalance
        if (showFeedback && extractedBal != null) {
            val formatted = formatDzdAmount(extractedBal, if (isAr) "دج" else "DA")
            _toastEvent.emit(
                if (isAr) "تم استخراج $totalHistoryCount أرصدة • الحالي: $formatted"
                else "Extracted $totalHistoryCount balances • Latest: $formatted"
            )
        }
    }
}

fun VaultixViewModel.clearSmsBalanceHistory() {
    // Clears only the display timeline; the permanent ALG Poste archive in Room is NEVER deleted.
    prefsManager.updateSettings(commitSync = true) { current ->
        current.copy(
            smsBalanceHistoryJson = "[]",
            latestSmsBalanceAmount = -1.0,
            latestSmsBalanceUpdatedAt = 0L,
            latestSmsBalanceRawSnippet = ""
        )
    }
    triggerRealtimeCloudSync()
}

fun VaultixViewModel.reanalyzePermanentSmsArchive(showFeedback: Boolean = true) {
    viewModelScope.launch {
        val isAr = settings.value.language == "ar"
        val reanalyzed = withContext(Dispatchers.IO) {
            val existing = activeDao().getAllArchivedAlgPosteSmsList()
            val updated = existing.map { AlgPosteSmsAnalyzer.reanalyzeArchivedEntity(it) }
            if (updated.isNotEmpty()) {
                activeDao().updateArchivedSmsAnalysis(updated)
            }
            updated
        }
        if (reanalyzed.isEmpty()) {
            if (showFeedback) {
                _toastEvent.emit(
                    if (isAr) "السجل الدائم لرسائل بريد الجزائر فارغ حالياً"
                    else "Permanent ALG Poste SMS archive is currently empty"
                )
            }
            return@launch
        }

        val (totalTaxes, totalFailed) = withContext(Dispatchers.IO) {
            val reconstructedSnaps = AlgPosteSmsAnalyzer.reconstructSnapshotsFromArchive(reanalyzed)
            var taxesCount = 0
            var failedCount = 0
            prefsManager.updateSettings { current ->
                val existingHistory = AlgPosteSmsCodec.parseBalanceHistory(current.smsBalanceHistoryJson)
                val mergedHistory = (existingHistory + reconstructedSnaps)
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
                failedCount = failedAnalysis.failedTransactions.size

                val existingTaxes = AlgPosteSmsCodec.parseTaxAnomalies(current.detectedSmsTaxesJson)
                val updatedTaxes = AlgPosteSmsAnalyzer.detectTaxAnomalies(
                    snapshots = mergedHistory,
                    existingAnomalies = existingTaxes,
                    failedAnalysis = failedAnalysis
                )
                taxesCount = updatedTaxes.size

                val cleanedPending = AlgPosteSmsCodec.parseSuggestions(current.pendingSmsSuggestionsJson)
                    .filterNot { it.id.removePrefix("bal_op_") in failedAnalysis.excludedSuggestionSmsIds }

                current.copy(
                    pendingSmsSuggestionsJson = AlgPosteSmsCodec.encodeSuggestions(cleanedPending),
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
                isArabic = isAr
            )
            taxesCount to failedCount
        }
        triggerRealtimeCloudSync()

        if (showFeedback) {
            _toastEvent.emit(
                if (isAr) "تمت إعادة دراسة ${reanalyzed.size} رسالة دائمة • $totalTaxes ضرائب • $totalFailed تعاملات فاشلة"
                else "Re-studied ${reanalyzed.size} permanent SMS • $totalTaxes taxes • $totalFailed failed ops"
            )
        }
    }
}

fun VaultixViewModel.scanAlgPosteSmsInbox(context: Context = getApplication<Application>(), showFeedback: Boolean = true) {
    viewModelScope.launch {
        val realmAtStart = _storageRealm.value
        val uidAtStart = runCatching { firebaseAuth?.currentUser?.uid }.getOrNull()
        if (realmAtStart == StorageRealm.SIGNED_OUT) return@launch
        val isAr = settings.value.language == "ar"
        if (!AlgPosteSmsInboxScanner.hasSmsPermissions(context)) {
            if (showFeedback) {
                _toastEvent.emit(
                    if (isAr) "يرجى منح صلاحية قراءة الرسائل النصية أولاً"
                    else "Please grant SMS read permission first"
                )
            }
            return@launch
        }

        val baselineMillis = settings.value.smsSyncBaselineTimestampMillis
        val (scanResult, archivedSnapshots) = withContext(Dispatchers.IO) {
            val res = AlgPosteSmsInboxScanner.scanInboxWithBalances(
                context = context,
                minTimestampMillis = baselineMillis,
                applyMinTimestampToSnapshots = false
            )
            if (_storageRealm.value != realmAtStart ||
                (realmAtStart == StorageRealm.CLOUD_MEMORY && firebaseAuth?.currentUser?.uid != uidAtStart)
            ) {
                return@withContext res to emptyList()
            }
            val toArchive = res.rawMessages.mapNotNull { raw ->
                AlgPosteSmsAnalyzer.toArchivedEntity(
                    sender = raw.sender,
                    body = raw.body,
                    timestampMillis = raw.dateMillis,
                    captureSource = "INBOX",
                    allowAnySenderForManualTest = false
                )
            }
            if (toArchive.isNotEmpty()) {
                activeDao().insertArchivedSmsIfMissing(toArchive)
            }
            val permanentSnaps = AlgPosteSmsAnalyzer.reconstructSnapshotsFromArchive(
                activeDao().getAllArchivedAlgPosteSmsList()
            )
            res to permanentSnaps
        }
        if (_storageRealm.value != realmAtStart ||
            (realmAtStart == StorageRealm.CLOUD_MEMORY && firebaseAuth?.currentUser?.uid != uidAtStart)
        ) {
            return@launch
        }

        var addedCount = 0
        var newTaxCount = 0
        var newFailedCount = 0
        var newSnapshotCount = 0
        var autoLoggedTaxCount = 0
        withContext(Dispatchers.IO) {
            val addedSourceSmsIds = activeDao().getAllSourceSmsIds()
                .map { AlgPosteSmsCodec.canonicalSmsKey(it) }
                .filter { it.isNotEmpty() }
                .toSet()
            prefsManager.updateSettings { current ->
                if (_storageRealm.value != realmAtStart) return@updateSettings current
                val processed = AlgPosteSmsCodec.parseProcessedKeys(current.processedSmsKeysJson)
                val existing = AlgPosteSmsCodec.parseSuggestions(current.pendingSmsSuggestionsJson)

                val existingHistory = AlgPosteSmsCodec.parseBalanceHistory(current.smsBalanceHistoryJson)
                val mergedHistory = (existingHistory + archivedSnapshots + scanResult.snapshots)
                    .distinctBy { it.id }
                    .sortedBy { it.timestampMillis }
                newSnapshotCount = (mergedHistory.size - existingHistory.size).coerceAtLeast(0)
                val latestSnap = mergedHistory.maxByOrNull { it.timestampMillis }

                val existingFailed = AlgPosteSmsCodec.parseFailedTransactions(current.detectedFailedSmsTransactionsJson)
                val dismissedFailedIds = AlgPosteSmsCodec.parseProcessedKeys(current.dismissedFailedSmsIdsJson)
                val failedAnalysis = AlgPosteSmsAnalyzer.analyzeFailedTransactions(
                    snapshots = mergedHistory,
                    existingEntries = existingFailed,
                    dismissedIds = dismissedFailedIds
                )
                newFailedCount = (failedAnalysis.failedTransactions.size - existingFailed.size).coerceAtLeast(0)
                val excludedIds = failedAnalysis.excludedSuggestionSmsIds
                val cleanedExisting = existing.filterNot {
                    it.id.removePrefix("bal_op_") in excludedIds
                }
                val existingBaseIds = cleanedExisting.map { it.id.removePrefix("bal_op_") }.toSet()

                val existingHistoryBaseIds = existingHistory.map { it.id.removePrefix("bal_op_") }.toSet()
                val canGenerateSuggestions = realmAtStart != StorageRealm.CLOUD_MEMORY ||
                    (_hasCloudSessionSnapshotSynced.value && needsInitialCloudPullBeforePushForUid == null)
                val newPending = if (canGenerateSuggestions && current.baridiMobSmsSyncEnabled) {
                    val deltaOperations = AlgPosteSmsAnalyzer.detectBalanceOperationSuggestions(
                        snapshots = mergedHistory,
                        minTimestampMillis = current.smsSyncBaselineTimestampMillis,
                        excludedSmsIds = excludedIds
                    )
                    (scanResult.suggestions.filterNot { it.id.removePrefix("bal_op_") in excludedIds } + deltaOperations)
                        .distinctBy { it.id.removePrefix("bal_op_") }
                        .filter { candidate ->
                            val baseKey = candidate.id.removePrefix("bal_op_")
                            !AlgPosteSmsCodec.isProcessedKey(candidate.id, processed, addedSourceSmsIds) &&
                                baseKey !in existingBaseIds &&
                                baseKey !in existingHistoryBaseIds
                        }
                } else {
                    emptyList()
                }
                addedCount = newPending.size

                val existingTaxes = AlgPosteSmsCodec.parseTaxAnomalies(current.detectedSmsTaxesJson)
                val updatedTaxes = AlgPosteSmsAnalyzer.detectTaxAnomalies(
                    snapshots = mergedHistory,
                    existingAnomalies = existingTaxes,
                    failedAnalysis = failedAnalysis
                )
                newTaxCount = (updatedTaxes.size - existingTaxes.size).coerceAtLeast(0)

                val nextPendingJson = if (canGenerateSuggestions) {
                    AlgPosteSmsCodec.encodeSuggestions(
                        (newPending + cleanedExisting).distinctBy { it.id.removePrefix("bal_op_") }
                    )
                } else {
                    current.pendingSmsSuggestionsJson
                }

                current.copy(
                    pendingSmsSuggestionsJson = nextPendingJson,
                    smsBalanceHistoryJson = AlgPosteSmsCodec.encodeBalanceHistory(mergedHistory),
                    detectedSmsTaxesJson = AlgPosteSmsCodec.encodeTaxAnomalies(updatedTaxes),
                    detectedFailedSmsTransactionsJson = AlgPosteSmsCodec.encodeFailedTransactions(failedAnalysis.failedTransactions),
                    latestSmsBalanceAmount = latestSnap?.balance ?: current.latestSmsBalanceAmount,
                    latestSmsBalanceUpdatedAt = latestSnap?.timestampMillis ?: current.latestSmsBalanceUpdatedAt,
                    latestSmsBalanceRawSnippet = latestSnap?.rawBody ?: current.latestSmsBalanceRawSnippet
                )
            }
            autoLoggedTaxCount = TaxExpenseAutoLogger.logFutureTaxesIfEnabled(
                dao = activeDao(),
                prefsManager = prefsManager,
                isArabic = isAr
            ).addedCount
        }
        triggerRealtimeCloudSync()

        if (showFeedback) {
            val msg = when {
                newFailedCount > 0 && addedCount > 0 -> if (isAr) {
                    "تم اكتشاف $addedCount معاملة و رصد $newFailedCount تعاملات فاشلة!"
                } else {
                    "Found $addedCount transactions & detected $newFailedCount failed/reversed ops!"
                }
                newFailedCount > 0 -> if (isAr) {
                    "⚠ تم رصد $newFailedCount تعاملات فاشلة واستبعادها لمنع خلط الحساب!"
                } else {
                    "⚠ Detected $newFailedCount failed/reversed transactions & excluded from ledger!"
                }
                addedCount > 0 && newTaxCount > 0 -> if (isAr) {
                    "تم اكتشاف $addedCount معاملة و $newTaxCount فارق ضرائب/رسوم!"
                } else {
                    "Found $addedCount transactions & $newTaxCount tax/fee discrepancies!"
                }
                autoLoggedTaxCount > 0 -> if (isAr) {
                    "تم تسجيل $autoLoggedTaxCount ضرائب مستقبلية تلقائياً في المصاريف ✓"
                } else {
                    "Auto-added $autoLoggedTaxCount future taxes to Expenses ✓"
                }
                addedCount > 0 -> if (isAr) {
                    "تم اكتشاف $addedCount معاملة جديدة من رسائل بريد الجزائر"
                } else {
                    "Found $addedCount new ALG Poste transaction suggestions"
                }
                newSnapshotCount > 0 -> if (isAr) {
                    "تم تحويل $newSnapshotCount رصيد جديد إلى سجل بريدي موب"
                } else {
                    "Logged $newSnapshotCount new SMS balances into BaridiMob history"
                }
                newTaxCount > 0 -> if (isAr) {
                    "تم رصد $newTaxCount فارق ضرائب أو رسوم من الرصيد"
                } else {
                    "Detected $newTaxCount balance tax/fee discrepancies"
                }
                scanResult.suggestions.isEmpty() && scanResult.snapshots.isEmpty() -> if (isAr) {
                    if (baselineMillis > 0L) "لا توجد رسائل جديدة منذ البدء من الصفر"
                    else "لم يتم العثور على رسائل معاملات من بريد الجزائر في صندوق الوارد"
                } else {
                    if (baselineMillis > 0L) "No new ALG Poste SMS since Fresh Start"
                    else "No ALG Poste transaction messages found in SMS inbox"
                }
                else -> if (isAr) {
                    "جميع رسائل وأرصدة بريد الجزائر محدثة بالفعل"
                } else {
                    "All ALG Poste SMS & balances are already synced"
                }
            }
            _toastEvent.emit(msg)
        }
    }
}

fun VaultixViewModel.analyzeManualSmsSample(sender: String, body: String) {
    viewModelScope.launch {
        val isAr = settings.value.language == "ar"
        val now = System.currentTimeMillis()
        val effectiveSender = sender.ifBlank { "ALG Poste" }
        val (parsed, snapshot) = withContext(Dispatchers.IO) {
            val p = AlgPosteSmsAnalyzer.parseSms(
                sender = effectiveSender,
                body = body,
                timestampMillis = now,
                allowAnySenderForManualTest = true
            )
            val s = AlgPosteSmsAnalyzer.parseBalanceSnapshot(
                sender = effectiveSender,
                body = body,
                timestampMillis = now,
                allowAnySenderForManualTest = true
            )
            // Always archive into the permanent study log even if unrecognized so algorithm can learn it
            val archivedEntity = AlgPosteSmsAnalyzer.toArchivedEntity(
                sender = effectiveSender,
                body = body,
                timestampMillis = now,
                captureSource = "MANUAL",
                allowAnySenderForManualTest = true
            )
            if (archivedEntity != null) {
                activeDao().insertArchivedSmsIfMissing(listOf(archivedEntity))
            }
            p to s
        }
        if (parsed == null && snapshot == null) {
            _toastEvent.emit(
                if (isAr) "تم حفظ الرسالة في السجل الدائم لدراسة الخوارزمية (تعذر استخراج مبلغ تلقائياً)"
                else "Archived SMS for algorithm study (could not auto-extract amount or balance)"
            )
            return@launch
        }

        val (caughtNewTaxAmount, caughtFailedRecoveredAmt, autoAddedFutureTaxCount) = withContext(Dispatchers.IO) {
            var taxAmt = 0.0
            var failedRecAmt = 0.0
            prefsManager.updateSettings { current ->
                val existing = AlgPosteSmsCodec.parseSuggestions(current.pendingSmsSuggestionsJson)
                val existingHistory = AlgPosteSmsCodec.parseBalanceHistory(current.smsBalanceHistoryJson)
                val mergedHistory = if (snapshot != null) {
                    (existingHistory + snapshot).distinctBy { it.id }.sortedBy { it.timestampMillis }
                } else existingHistory
                val latestSnap = mergedHistory.maxByOrNull { it.timestampMillis }

                val existingFailed = AlgPosteSmsCodec.parseFailedTransactions(current.detectedFailedSmsTransactionsJson)
                val dismissedFailedIds = AlgPosteSmsCodec.parseProcessedKeys(current.dismissedFailedSmsIdsJson)
                val failedAnalysis = AlgPosteSmsAnalyzer.analyzeFailedTransactions(
                    snapshots = mergedHistory,
                    existingEntries = existingFailed,
                    dismissedIds = dismissedFailedIds
                )
                val prevFailedIds = existingFailed.map { it.id }.toSet()
                failedRecAmt = failedAnalysis.failedTransactions
                    .firstOrNull { it.id !in prevFailedIds }
                    ?.recoveredAmount ?: 0.0

                val excludedIds = failedAnalysis.excludedSuggestionSmsIds
                val manualDeltaSuggestion = if (parsed == null && snapshot != null && snapshot.id !in excludedIds) {
                    AlgPosteSmsAnalyzer.detectBalanceOperationSuggestions(
                        snapshots = mergedHistory,
                        excludedSmsIds = excludedIds
                    ).firstOrNull { it.id.removePrefix("bal_op_") == snapshot.id }
                } else null
                val parsedIfNotExcluded = parsed?.takeIf {
                    it.id.removePrefix("bal_op_") !in excludedIds
                }
                val effectiveSuggestion = parsedIfNotExcluded ?: manualDeltaSuggestion

                val cleanedExisting = existing.filterNot {
                    it.id.removePrefix("bal_op_") in excludedIds
                }
                val updatedPending = if (effectiveSuggestion != null) {
                    val base = effectiveSuggestion.id.removePrefix("bal_op_")
                    listOf(effectiveSuggestion) + cleanedExisting.filterNot { it.id.removePrefix("bal_op_") == base }
                } else cleanedExisting

                val existingTaxes = AlgPosteSmsCodec.parseTaxAnomalies(current.detectedSmsTaxesJson)
                val updatedTaxes = AlgPosteSmsAnalyzer.detectTaxAnomalies(
                    snapshots = mergedHistory,
                    existingAnomalies = existingTaxes,
                    failedAnalysis = failedAnalysis
                )
                val prevTaxIds = existingTaxes.map { it.id }.toSet()
                taxAmt = updatedTaxes.firstOrNull { it.id !in prevTaxIds }?.taxAmount ?: 0.0

                current.copy(
                    pendingSmsSuggestionsJson = AlgPosteSmsCodec.encodeSuggestions(updatedPending),
                    smsBalanceHistoryJson = AlgPosteSmsCodec.encodeBalanceHistory(mergedHistory),
                    detectedSmsTaxesJson = AlgPosteSmsCodec.encodeTaxAnomalies(updatedTaxes),
                    detectedFailedSmsTransactionsJson = AlgPosteSmsCodec.encodeFailedTransactions(failedAnalysis.failedTransactions),
                    latestSmsBalanceAmount = latestSnap?.balance ?: current.latestSmsBalanceAmount,
                    latestSmsBalanceUpdatedAt = latestSnap?.timestampMillis ?: current.latestSmsBalanceUpdatedAt,
                    latestSmsBalanceRawSnippet = latestSnap?.rawBody ?: current.latestSmsBalanceRawSnippet
                )
            }
            val autoResult = TaxExpenseAutoLogger.logFutureTaxesIfEnabled(
                dao = activeDao(),
                prefsManager = prefsManager,
                isArabic = isAr
            )
            Triple(taxAmt, failedRecAmt, autoResult.addedCount)
        }
        triggerRealtimeCloudSync()

        val msg = buildString {
            if (parsed != null) {
                val kindLabel = if (parsed.isExpense) {
                    if (isAr) "مصروف" else "Expense"
                } else {
                    if (isAr) "دخل" else "Income"
                }
                val amtLabel = formatDzdAmount(parsed.amount, if (isAr) "دج" else "DA")
                append(if (isAr) "$kindLabel: $amtLabel" else "$kindLabel: $amtLabel")
            } else if (snapshot != null) {
                val balLabel = formatDzdAmount(snapshot.balance, if (isAr) "دج" else "DA")
                append(if (isAr) "الرصيد المستخرج: $balLabel" else "Balance extracted: $balLabel")
            }
            if (caughtFailedRecoveredAmt > 0.0) {
                val recLabel = formatDzdAmount(caughtFailedRecoveredAmt, if (isAr) "دج" else "DA")
                append(
                    if (isAr) " • ⚠ معاملة فاشلة مسترجعة: $recLabel!"
                    else " • ⚠ Caught Failed Op Reversal: $recLabel!"
                )
            }
            if (caughtNewTaxAmount > 0.0) {
                val taxLabel = formatDzdAmount(caughtNewTaxAmount, if (isAr) "دج" else "DA")
                append(if (isAr) " • تم تصيّد ضرائب/فارق: $taxLabel!" else " • Caught fee/tax: $taxLabel!")
            }
            if (autoAddedFutureTaxCount > 0) {
                append(
                    if (isAr) " • أُضيفت للمصاريف تلقائياً ✓"
                    else " • Auto-added to Expenses ✓"
                )
            }
        }
        _toastEvent.emit(msg)
    }
}

/**
 * Enables or disables automatic logging of detected BaridiMob/ALG Poste taxes into Expenses.
 * When enabled, records a fresh activation baseline timestamp so ONLY future detected taxes
 * are automatically added — previously detected/historical taxes are never swept in.
 */

