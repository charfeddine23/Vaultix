package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.viewModelScope
import com.example.ui.i18n.APP_VERSION
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import com.example.sms.AlgPosteSmsInboxScanner
import com.example.crypto.BinanceCryptoCatalog
import com.example.crypto.BinanceCryptoCodec
import com.example.crypto.BinanceMarketPriceFetcher
import com.example.crypto.CryptoHoldingEntry
import com.example.market.GoldAssetCodec
import com.example.market.GoldAssetHolding
import com.example.market.SQUARE_SNAPSHOT_VERSION
import com.example.market.SquareMarketCatalog
import com.example.market.SquareMarketCodec
import com.example.market.SquareMarketFetcher
import com.example.telemetry.DeveloperConsoleUiState
import com.example.telemetry.DeveloperTelemetryManager
import com.example.telemetry.ErrorReportStatus
import com.example.telemetry.ErrorSanitizer


fun VaultixViewModel.refreshCryptoMarketPrices(force: Boolean = false, showFeedback: Boolean = false) {
    if (_isRefreshingCryptoPrices.value) return
    val lastSync = settings.value.binanceLastPriceSyncMillis
    if (!force && !BinanceCryptoCatalog.shouldRefreshMarketPrices(lastSync)) {
        return
    }

    viewModelScope.launch {
        _isRefreshingCryptoPrices.value = true
        _cryptoPriceError.value = null
        val result = BinanceMarketPriceFetcher.fetchLivePrices()
        _isRefreshingCryptoPrices.value = false

        val isAr = settings.value.language == "ar"
        result.onSuccess { fetchedMap ->
            val now = System.currentTimeMillis()
            prefsManager.updateSettings { current ->
                val merged = BinanceCryptoCodec.parsePrices(current.binancePricesJson).toMutableMap()
                merged.putAll(fetchedMap)
                current.copy(
                    binancePricesJson = BinanceCryptoCodec.encodePrices(merged),
                    binanceLastPriceSyncMillis = now
                )
            }
            if (showFeedback) {
                _toastEvent.emit(
                    if (isAr) "تم تحديث أسعار العملات الرقمية من السوق ✅"
                    else "Crypto market prices updated ✅"
                )
            }
        }.onFailure {
            val msg = if (isAr) {
                "تعذر الاتصال بالسوق لتحديث الأسعار"
            } else {
                "Unable to fetch live market prices"
            }
            _cryptoPriceError.value = msg
            if (showFeedback) {
                _toastEvent.emit(msg)
            }
        }
    }
}

fun VaultixViewModel.saveCryptoHolding(
    holdingId: String?,
    symbol: String,
    quantity: Double,
    note: String = ""
) {
    val cleanSym = symbol.trim().uppercase()
    val cleanNote = note.trim()
    if (cleanSym.isBlank() || !quantity.isFinite()) return
    val isAr = settings.value.language == "ar"
    val now = System.currentTimeMillis()

    prefsManager.updateSettings(commitSync = true) { current ->
        val currentList = BinanceCryptoCodec.parseHoldings(current.binanceHoldingsJson)
            .toMutableList()
        if (holdingId.isNullOrBlank()) {
            if (quantity > 0.0) {
                currentList.add(
                    0,
                    CryptoHoldingEntry(
                        id = java.util.UUID.randomUUID().toString(),
                        symbol = cleanSym,
                        quantity = quantity,
                        updatedAtMillis = now,
                        note = cleanNote
                    )
                )
            }
        } else {
            val targetIndex = currentList.indexOfFirst { it.id == holdingId }
            if (targetIndex >= 0) {
                if (quantity > 0.0) {
                    currentList[targetIndex] = currentList[targetIndex].copy(
                        symbol = cleanSym,
                        quantity = quantity,
                        updatedAtMillis = now,
                        note = cleanNote
                    )
                } else {
                    currentList.removeAt(targetIndex)
                }
            } else if (quantity > 0.0) {
                currentList.add(
                    0,
                    CryptoHoldingEntry(
                        id = holdingId,
                        symbol = cleanSym,
                        quantity = quantity,
                        updatedAtMillis = now,
                        note = cleanNote
                    )
                )
            }
        }
        current.copy(binanceHoldingsJson = BinanceCryptoCodec.encodeHoldings(currentList))
    }

    // Ensure we have fresh prices if stale or if coin price isn't cached yet
    val currentPrices = BinanceCryptoCodec.parsePrices(settings.value.binancePricesJson)
    if (quantity > 0.0 && (currentPrices[cleanSym] == null ||
            BinanceCryptoCatalog.shouldRefreshMarketPrices(settings.value.binanceLastPriceSyncMillis))
    ) {
        refreshCryptoMarketPrices(force = true, showFeedback = false)
    }

    viewModelScope.launch {
        _toastEvent.emit(
            if (quantity > 0.0) {
                if (isAr) "تم حفظ رصيد $cleanSym في محفظة بينانس ✅"
                else "Saved $cleanSym holding to Binance Wallet ✅"
            } else {
                if (isAr) "تمت إزالة $cleanSym من المحفظة"
                else "Removed $cleanSym from Binance Wallet"
            }
        )
    }
}

fun VaultixViewModel.removeCryptoHoldingById(holdingId: String) {
    if (holdingId.isBlank()) return
    val isAr = settings.value.language == "ar"
    var removedSymbol: String? = null

    prefsManager.updateSettings(commitSync = true) { current ->
        val currentList = BinanceCryptoCodec.parseHoldings(current.binanceHoldingsJson)
        val target = currentList.firstOrNull { it.id == holdingId }
        removedSymbol = target?.symbol
        val filtered = currentList.filterNot { it.id == holdingId }
        current.copy(binanceHoldingsJson = BinanceCryptoCodec.encodeHoldings(filtered))
    }

    val symLabel = removedSymbol ?: ""
    if (symLabel.isNotBlank()) {
        viewModelScope.launch {
            _toastEvent.emit(
                if (isAr) "تمت إزالة $symLabel من المحفظة"
                else "Removed $symLabel from Binance Wallet"
            )
        }
    }
}

fun VaultixViewModel.convertCryptoHoldingToUsdt(
    holdingId: String,
    convertQuantity: Double,
    targetStablecoin: String = "USDT"
) {
    if (holdingId.isBlank() || !convertQuantity.isFinite() || convertQuantity <= 0.0) return
    val targetSym = targetStablecoin.trim().uppercase(Locale.US).let {
        if (it == "USDC") "USDC" else "USDT"
    }
    val isAr = settings.value.language == "ar"
    val currentPrices = BinanceCryptoCodec.parsePrices(settings.value.binancePricesJson)
    val currentList = BinanceCryptoCodec.parseHoldings(settings.value.binanceHoldingsJson)
    val sourceEntry = currentList.firstOrNull { it.id == holdingId } ?: return
    val sourceSym = sourceEntry.symbol.trim().uppercase(Locale.US)
    if (sourceSym == targetSym) return

    val unitPriceUsd = when {
        sourceSym == "USDT" || sourceSym == "USDC" -> currentPrices[sourceSym]?.priceUsd ?: 1.0
        else -> currentPrices[sourceSym]?.priceUsd ?: 0.0
    }
    val targetPriceUsd = (currentPrices[targetSym]?.priceUsd ?: 1.0).takeIf { it > 0.0 } ?: 1.0
    if (unitPriceUsd <= 0.0 || !unitPriceUsd.isFinite()) {
        viewModelScope.launch {
            _toastEvent.emit(
                if (isAr) "يرجى تحديث السعر اللحظي لـ $sourceSym قبل التحويل"
                else "Please sync live $sourceSym price before converting"
            )
        }
        return
    }

    val actualConvertQty = convertQuantity.coerceAtMost(sourceEntry.quantity)
    val targetReceived = (actualConvertQty * unitPriceUsd) / targetPriceUsd
    if (actualConvertQty <= 0.0 || targetReceived <= 0.0 || !targetReceived.isFinite()) return

    val now = System.currentTimeMillis()
    var convertedFully = false

    prefsManager.updateSettings(commitSync = true) { current ->
        val mutable = BinanceCryptoCodec.parseHoldings(current.binanceHoldingsJson).toMutableList()
        val srcIdx = mutable.indexOfFirst { it.id == holdingId }
        if (srcIdx < 0) return@updateSettings current
        val latestSource = mutable[srcIdx]
        val clampedQty = actualConvertQty.coerceAtMost(latestSource.quantity)
        val remainingQty = latestSource.quantity - clampedQty

        if (remainingQty <= 1e-9 || remainingQty <= latestSource.quantity * 1e-7) {
            mutable.removeAt(srcIdx)
            convertedFully = true
        } else {
            mutable[srcIdx] = latestSource.copy(
                quantity = remainingQty,
                updatedAtMillis = now
            )
        }

        // Credit target stablecoin (USDT/USDC) received into existing general holding or create a new entry
        val generalTargetIdx = mutable.indexOfFirst {
            it.symbol.equals(targetSym, ignoreCase = true) && it.note.isBlank()
        }
        val targetIdx = if (generalTargetIdx >= 0) {
            generalTargetIdx
        } else {
            mutable.indexOfFirst { it.symbol.equals(targetSym, ignoreCase = true) }
        }

        if (targetIdx >= 0) {
            val existingTarget = mutable[targetIdx]
            mutable[targetIdx] = existingTarget.copy(
                quantity = existingTarget.quantity + targetReceived,
                updatedAtMillis = now
            )
        } else {
            mutable.add(
                0,
                CryptoHoldingEntry(
                    id = java.util.UUID.randomUUID().toString(),
                    symbol = targetSym,
                    quantity = targetReceived,
                    updatedAtMillis = now,
                    note = ""
                )
            )
        }

        current.copy(binanceHoldingsJson = BinanceCryptoCodec.encodeHoldings(mutable))
    }

    val qtyLabel = String.format(Locale.US, "%.4f", actualConvertQty).trimEnd('0').trimEnd('.')
    val receivedLabel = String.format(Locale.US, "%,.2f", targetReceived)
    viewModelScope.launch {
        _toastEvent.emit(
            if (isAr) {
                if (convertedFully) "تم تحويل كامل رصيد $sourceSym ($qtyLabel) إلى $receivedLabel $targetSym ✅"
                else "تم تحويل $qtyLabel $sourceSym إلى $receivedLabel $targetSym ✅"
            } else {
                if (convertedFully) "Converted all $qtyLabel $sourceSym to $receivedLabel $targetSym ✅"
                else "Converted $qtyLabel $sourceSym to $receivedLabel $targetSym ✅"
            }
        )
    }
}

// ==================== Square Market (Gold Karats + Bank/Parallel FX, Hourly) ====================

fun VaultixViewModel.refreshSquareMarketData(force: Boolean = false, showFeedback: Boolean = false) {
    if (_isRefreshingSquareMarket.value) return
    val currentSettings = settings.value
    val lastSync = currentSettings.squareLastPriceSyncMillis
    val syncIntervalMinutes = currentSettings.squareSyncIntervalMinutes.coerceIn(0, 1440)
    val cachedSnapshot = SquareMarketCodec.parseSnapshot(currentSettings.squareMarketSnapshotJson)
    val hasCurrentVersionCache = cachedSnapshot != null && cachedSnapshot.version >= SQUARE_SNAPSHOT_VERSION
    if (!force && hasCurrentVersionCache && syncIntervalMinutes <= 0) {
        return
    }
    val needsDailyRollover = SquareMarketCatalog.needsDailyRollover(
        storedBaselineJson = currentSettings.squareDailyBaselineJson
    )
    if (!force && hasCurrentVersionCache && !needsDailyRollover && !SquareMarketCatalog.shouldRefresh(
            lastSyncMillis = lastSync,
            intervalMinutes = syncIntervalMinutes
        )
    ) {
        return
    }

    val enabledSourceIds = SquareMarketCodec.parseEnabledSourceIds(currentSettings.squareEnabledSourceIdsJson)

    viewModelScope.launch {
        _isRefreshingSquareMarket.value = true
        _squareMarketError.value = null
        val result = SquareMarketFetcher.fetchLiveSnapshot(enabledSourceIds)
        _isRefreshingSquareMarket.value = false

        val isAr = settings.value.language == "ar"
        result.onSuccess { rawSnapshot ->
            val now = rawSnapshot.updatedAtMillis
            withContext(Dispatchers.IO) {
                prefsManager.updateSettings { current ->
                    val (comparedSnapshot, nextBaselineJson) = SquareMarketCatalog.apply24hPriceComparison(
                        fetched = rawSnapshot,
                        storedBaselineJson = current.squareDailyBaselineJson,
                        nowMillis = now
                    )
                    val encoded = SquareMarketCodec.encodeSnapshot(comparedSnapshot)
                    if (encoded.isNotBlank()) {
                        current.copy(
                            squareMarketSnapshotJson = encoded,
                            squareDailyBaselineJson = nextBaselineJson,
                            squareLastPriceSyncMillis = now
                        )
                    } else {
                        current
                    }
                }
            }
            if (showFeedback) {
                _toastEvent.emit(
                    if (isAr) "تم تحديث أسعار الذهب والعملة الصعبة ✅"
                    else "Square gold & currency rates updated ✅"
                )
            }
        }.onFailure {
            val msg = if (isAr) {
                "تعذر تحديث أسعار الذهب والعملة حالياً"
            } else {
                "Unable to fetch live Square market rates"
            }
            _squareMarketError.value = msg
            if (showFeedback) {
                _toastEvent.emit(msg)
            }
        }
    }
}

fun VaultixViewModel.updateSquareSyncIntervalMinutes(minutes: Int) {
    val safeMinutes = minutes.coerceIn(0, 1440)
    prefsManager.updateSettings(commitSync = true) { current ->
        current.copy(squareSyncIntervalMinutes = safeMinutes)
    }
    val isAr = settings.value.language == "ar"
    viewModelScope.launch {
        val label = when {
            safeMinutes <= 0 -> if (isAr) "يدوي فقط" else "Manual only"
            safeMinutes < 60 -> if (isAr) "كل $safeMinutes دقيقة" else "Every $safeMinutes min"
            else -> {
                val hours = safeMinutes / 60
                if (isAr) "كل $hours ساعة" else "Every ${hours}h"
            }
        }
        _toastEvent.emit(
            if (isAr) "تم حفظ وقت مزامنة سكوار: $label ⏱️"
            else "Square sync interval saved: $label ⏱️"
        )
    }
}

fun VaultixViewModel.toggleSquarePinnedId(tickerId: String) {
    val cleanId = tickerId.trim()
    if (cleanId.isEmpty()) return
    prefsManager.updateSettings(commitSync = true) { current ->
        val currentPins = SquareMarketCodec.parsePinnedIds(current.squarePinnedIdsJson).toMutableSet()
        if (!currentPins.add(cleanId)) {
            currentPins.remove(cleanId)
        }
        current.copy(squarePinnedIdsJson = SquareMarketCodec.encodePinnedIds(currentPins))
    }
    triggerRealtimeCloudSync()
}

fun VaultixViewModel.updateSquareEnabledSourceIds(sourceIds: Set<String>) {
    val cleanIds = sourceIds.filter { it in SquareMarketCatalog.ALL_SOURCE_IDS }.toSet()
    if (cleanIds.isEmpty()) return
    val encoded = SquareMarketCodec.encodeEnabledSourceIds(cleanIds)
    prefsManager.updateSettings(commitSync = true) { current ->
        current.copy(squareEnabledSourceIdsJson = encoded)
    }
    val isAr = settings.value.language == "ar"
    viewModelScope.launch {
        _toastEvent.emit(
            if (isAr) "تم اعتماد ${cleanIds.size} موقع لتحديث الأسعار ✓"
            else "Saved ${cleanIds.size} price update websites ✓"
        )
    }
    refreshSquareMarketData(force = true, showFeedback = false)
}

// ==================== Assets & Saving (Gold via Square + Crypto via Binance) ====================

fun VaultixViewModel.setIncludeAssetsInSavingsTotal(enabled: Boolean) {
    val isAr = settings.value.language == "ar"
    prefsManager.updateSettings(commitSync = true) { current ->
        current.copy(includeAssetsInSavingsTotal = enabled)
    }
    if (enabled) {
        syncAssetsMarketPrices(force = false, showFeedback = false)
    }
    viewModelScope.launch {
        _toastEvent.emit(
            if (enabled) {
                if (isAr) "تم دمج الأصول (الذهب والعملات الرقمية) مع إجمالي المدخرات ✓"
                else "Combined Gold & Crypto assets into Total Reserved Savings ✓"
            } else {
                if (isAr) "عرض الرصيد النقدي المدّخر فقط"
                else "Showing Cash Savings balance only"
            }
        )
    }
}

fun VaultixViewModel.syncAssetsMarketPrices(force: Boolean = true, showFeedback: Boolean = true) {
    refreshSquareMarketData(force = force, showFeedback = showFeedback)
    refreshCryptoMarketPrices(force = force, showFeedback = false)
}

/**
 * Triggered every time the user enters the Assets & Saving screen:
 * forces a fresh background sync across Square (Gold + FX), Binance Crypto,
 * BaridiMob / ALG Poste SMS Inbox, Salary Scheduler, Auto-Pay Debts, and App Updates.
 */
fun VaultixViewModel.syncEverythingOnAssetsSavingEnter(context: Context = getApplication<Application>()) {
    refreshSquareMarketData(force = true, showFeedback = false)
    refreshCryptoMarketPrices(force = true, showFeedback = false)
    if (AlgPosteSmsInboxScanner.hasSmsPermissions(context)) {
        if (settings.value.baridiMobSmsSyncEnabled) {
            scanAlgPosteSmsInbox(context = context, showFeedback = false)
        } else {
            refreshCurrentBalanceOnlyFromInbox(context = context, showFeedback = false)
        }
    }
    viewModelScope.launch {
        checkAndApplySalaryScheduler(force = false)
        checkAndExecuteAutoPayDebts()
    }
    checkForUpdates(manual = false)
}

fun VaultixViewModel.upsertGoldHolding(
    karat: Int,
    grams: Double,
    label: String = "",
    existingId: String? = null
) {
    if (grams <= 0.0 || !grams.isFinite()) return
    val allowedKarats = SquareMarketCatalog.karats.map { it.first }.toSet()
    val safeKarat = if (karat in allowedKarats) karat else 18
    val cleanLabel = label.trim()
    val now = System.currentTimeMillis()
    val isAr = settings.value.language == "ar"

    prefsManager.updateSettings(commitSync = true) { current ->
        val existingList = GoldAssetCodec.parseHoldings(current.goldAssetHoldingsJson)
        val updatedList = if (!existingId.isNullOrBlank() && existingList.any { it.id == existingId }) {
            existingList.map { item ->
                if (item.id == existingId) {
                    item.copy(
                        karat = safeKarat,
                        grams = grams,
                        label = cleanLabel,
                        updatedAtMillis = now
                    )
                } else item
            }
        } else {
            listOf(
                GoldAssetHolding(
                    karat = safeKarat,
                    grams = grams,
                    label = cleanLabel,
                    updatedAtMillis = now
                )
            ) + existingList
        }
        current.copy(goldAssetHoldingsJson = GoldAssetCodec.encodeHoldings(updatedList))
    }

    if (squareSnapshot.value == null || SquareMarketCatalog.shouldRefresh(
            lastSyncMillis = settings.value.squareLastPriceSyncMillis,
            intervalMinutes = settings.value.squareSyncIntervalMinutes
        )
    ) {
        refreshSquareMarketData(force = true, showFeedback = false)
    }

    viewModelScope.launch {
        val formattedGrams = String.format(java.util.Locale.US, "%.2f", grams).trimEnd('0').trimEnd('.')
        _toastEvent.emit(
            if (isAr) "تم حفظ $formattedGrams غ ذهب عيار $safeKarat وتحديث التقييم ✓"
            else "Saved ${formattedGrams}g of ${safeKarat}K gold ✓"
        )
    }
}

fun VaultixViewModel.removeGoldHolding(id: String) {
    if (id.isBlank()) return
    val isAr = settings.value.language == "ar"
    prefsManager.updateSettings(commitSync = true) { current ->
        val filtered = GoldAssetCodec.parseHoldings(current.goldAssetHoldingsJson)
            .filterNot { it.id == id }
        current.copy(goldAssetHoldingsJson = GoldAssetCodec.encodeHoldings(filtered))
    }
    viewModelScope.launch {
        _toastEvent.emit(
            if (isAr) "تمت إزالة سجل الذهب"
            else "Gold entry removed"
        )
    }
}

internal fun VaultixViewModel.runTelemetryBootstrapForUser() {
    val repo = developerTelemetryRepository ?: return
    val expectedUid = firebaseAuth?.currentUser?.uid ?: return
    _developerConsoleState.value = _developerConsoleState.value.copy(isCheckingAccess = true)
    viewModelScope.launch(Dispatchers.IO) {
        repo.registerUserPresence(APP_VERSION, getApplication<Application>())
        DeveloperTelemetryManager.flushQueuedReportsIfSignedIn(getApplication<Application>(), repo)
        val verifiedEmail = repo.checkAndBootstrapDeveloperAccess()
        if (firebaseAuth?.currentUser?.uid != expectedUid) return@launch
        if (verifiedEmail != null) {
            _developerConsoleState.value = _developerConsoleState.value.copy(
                isCheckingAccess = false,
                isDeveloper = true,
                developerEmail = verifiedEmail,
                errorMessage = null
            )
        } else {
            _developerConsoleState.value = DeveloperConsoleUiState(
                isCheckingAccess = false,
                isDeveloper = false
            )
        }
    }
}

fun VaultixViewModel.refreshDeveloperConsole() {
    val repo = developerTelemetryRepository ?: return
    if (!_developerConsoleState.value.isDeveloper) return
    val isAr = settings.value.language == "ar"
    _developerConsoleState.value = _developerConsoleState.value.copy(
        isLoadingConsole = true,
        errorMessage = null
    )
    viewModelScope.launch(Dispatchers.IO) {
        val verifiedEmail = repo.checkAndBootstrapDeveloperAccess()
        if (verifiedEmail == null) {
            _developerConsoleState.value = DeveloperConsoleUiState(
                isDeveloper = false,
                isLoadingConsole = false
            )
            return@launch
        }
        val statsRes = repo.fetchDeveloperStats()
        val reportsRes = repo.fetchErrorReports(limit = 50L)
        val failure = statsRes.exceptionOrNull() ?: reportsRes.exceptionOrNull()
        _developerConsoleState.value = _developerConsoleState.value.copy(
            isDeveloper = true,
            developerEmail = verifiedEmail,
            isLoadingConsole = false,
            stats = statsRes.getOrDefault(_developerConsoleState.value.stats),
            reports = reportsRes.getOrDefault(_developerConsoleState.value.reports),
            errorMessage = failure?.let {
                if (isAr) "تعذّر تحديث بيانات وحدة المطور. تحقق من الاتصال."
                else "Could not refresh developer console data. Check your connection."
            }
        )
    }
}

fun VaultixViewModel.setErrorReportStatus(reportId: String, status: ErrorReportStatus) {
    val repo = developerTelemetryRepository ?: return
    if (!_developerConsoleState.value.isDeveloper) return
    val isAr = settings.value.language == "ar"
    viewModelScope.launch(Dispatchers.IO) {
        val result = repo.updateReportStatus(reportId, status)
        if (result.isSuccess) {
            val current = _developerConsoleState.value
            val previous = current.reports.firstOrNull { it.id == reportId }
            val updatedList = current.reports.map { item ->
                if (item.id == reportId) item.copy(status = status.wireValue) else item
            }
            val updatedStats = if (previous != null && previous.parsedStatus != status) {
                val deltaResolved = if (status == ErrorReportStatus.RESOLVED) 1L else -1L
                current.stats.copy(
                    openErrorsCount = (current.stats.openErrorsCount - deltaResolved).coerceAtLeast(0L),
                    resolvedErrorsCount = (current.stats.resolvedErrorsCount + deltaResolved).coerceAtLeast(0L)
                )
            } else {
                current.stats
            }
            _developerConsoleState.value = current.copy(
                reports = updatedList,
                stats = updatedStats
            )
        } else {
            _toastEvent.emit(
                if (isAr) "تعذّر تحديث حالة التقرير" else "Could not update report status"
            )
        }
    }
}

fun VaultixViewModel.deleteErrorReport(reportId: String) {
    val repo = developerTelemetryRepository ?: return
    if (!_developerConsoleState.value.isDeveloper) return
    val isAr = settings.value.language == "ar"
    viewModelScope.launch(Dispatchers.IO) {
        val result = repo.deleteErrorReport(reportId)
        if (result.isSuccess) {
            val current = _developerConsoleState.value
            val removed = current.reports.firstOrNull { it.id == reportId }
            val updatedStats = if (removed != null) {
                if (removed.isResolved) {
                    current.stats.copy(resolvedErrorsCount = (current.stats.resolvedErrorsCount - 1L).coerceAtLeast(0L))
                } else {
                    current.stats.copy(openErrorsCount = (current.stats.openErrorsCount - 1L).coerceAtLeast(0L))
                }
            } else {
                current.stats
            }
            _developerConsoleState.value = current.copy(
                reports = current.reports.filterNot { it.id == reportId },
                stats = updatedStats
            )
            _toastEvent.emit(if (isAr) "تم حذف التقرير" else "Report deleted")
        } else {
            _toastEvent.emit(if (isAr) "تعذّر حذف التقرير" else "Could not delete report")
        }
    }
}

fun VaultixViewModel.clearResolvedErrorReports() {
    val repo = developerTelemetryRepository ?: return
    if (!_developerConsoleState.value.isDeveloper) return
    val resolvedIds = _developerConsoleState.value.reports.filter { it.isResolved }.map { it.id }
    if (resolvedIds.isEmpty()) return
    val isAr = settings.value.language == "ar"
    viewModelScope.launch(Dispatchers.IO) {
        val result = repo.deleteResolvedReports(resolvedIds)
        if (result.isSuccess) {
            val current = _developerConsoleState.value
            val removedSet = resolvedIds.toSet()
            _developerConsoleState.value = current.copy(
                reports = current.reports.filterNot { it.id in removedSet },
                stats = current.stats.copy(
                    resolvedErrorsCount = (current.stats.resolvedErrorsCount - removedSet.size.toLong()).coerceAtLeast(0L)
                )
            )
            _toastEvent.emit(
                if (isAr) "تم مسح التقارير المحلولة" else "Cleared resolved reports"
            )
        } else {
            _toastEvent.emit(
                if (isAr) "تعذّر مسح التقارير" else "Could not clear reports"
            )
        }
    }
}

fun VaultixViewModel.updateDeveloperEmail(newEmail: String, confirmEmail: String) {
    val repo = developerTelemetryRepository ?: return
    if (!_developerConsoleState.value.isDeveloper) return
    val isAr = settings.value.language == "ar"
    val normalizedNew = ErrorSanitizer.normalizeEmail(newEmail)
    val normalizedConfirm = ErrorSanitizer.normalizeEmail(confirmEmail)
    if (!ErrorSanitizer.isValidEmail(normalizedNew) || normalizedNew != normalizedConfirm) {
        viewModelScope.launch {
            _toastEvent.emit(
                if (isAr) "تأكد من صحة وتطابق البريدين" else "Please verify both emails match and are valid"
            )
        }
        return
    }
    _developerConsoleState.value = _developerConsoleState.value.copy(isUpdatingEmail = true)
    viewModelScope.launch(Dispatchers.IO) {
        val res = repo.updateDeveloperEmail(normalizedNew)
        if (res.isSuccess) {
            val prevToken = _developerConsoleState.value.emailTransferSuccessToken
            _developerConsoleState.value = DeveloperConsoleUiState(
                isDeveloper = false,
                developerEmail = "",
                isUpdatingEmail = false,
                emailTransferSuccessToken = prevToken + 1
            )
            _toastEvent.emit(
                if (isAr) "تم نقل صلاحية المطور إلى $normalizedNew ✓"
                else "Developer access transferred to $normalizedNew ✓"
            )
        } else {
            _developerConsoleState.value = _developerConsoleState.value.copy(isUpdatingEmail = false)
            _toastEvent.emit(
                if (isAr) "تعذّر تحديث إيميل المطور" else "Could not update developer email"
            )
        }
    }
}

