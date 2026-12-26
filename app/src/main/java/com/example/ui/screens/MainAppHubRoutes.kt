package com.example.ui.screens

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.example.cloud.GoogleAuthUiState
import com.example.crypto.CryptoHoldingEntry
import com.example.crypto.CryptoMarketPriceEntry
import com.example.data.ArchivedAlgPosteSmsEntity
import com.example.data.CcpAccountEntry
import com.example.data.DebtEntity
import com.example.data.DebtType
import com.example.data.SavingsMovementEntry
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.data.UserSettings
import com.example.data.VaultAppPresets
import com.example.data.VaultKeyEntry
import com.example.market.GoldAssetHolding
import com.example.market.SquareMarketSnapshot
import com.example.sms.ArchivedSmsStudyReport
import com.example.sms.SmsBalanceSnapshot
import com.example.sms.SmsFailedTransactionEntry
import com.example.sms.SmsSuggestionEntry
import com.example.sms.SmsTaxAnomalyEntry
import com.example.ui.components.AddDebtDialog
import com.example.ui.components.AddTransactionDialog
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.PermissionsOnboardingDialog
import com.example.ui.components.SalarySchedulerDialog
import com.example.ui.components.ScreenshotProtectionDialog
import com.example.update.AppUpdateManager
import com.example.update.AppUpdateUiState
import com.example.viewmodel.FinancialSummary
import com.example.viewmodel.SyncState
import com.example.viewmodel.*

@Composable
internal fun MainAppHubAndInnerRouteContent(
    activeRoute: String,
    viewModel: VaultixViewModel,
    context: Context,
    userSettings: UserSettings,
    googleAuthState: GoogleAuthUiState,
    summary: FinancialSummary,
    transactions: List<TransactionEntity>,
    debts: List<DebtEntity>,
    resolvedHubAvatar: String?,
    updateUiState: AppUpdateUiState,
    isInitialCloudLaunchSyncPending: Boolean,
    isHomeSyncing: Boolean,
    homeSyncState: SyncState,
    isHomeOnline: Boolean,
    isHomeSynced: Boolean,
    hubAddCardRequestToken: Int,
    onConsumeAddCardRequest: () -> Unit,
    hubAddKeyRequestToken: Int,
    onConsumeAddKeyRequest: () -> Unit,
    hubAddCcpRequestToken: Int,
    onConsumeAddCcpRequest: () -> Unit,
    binancePortfolioTotalUsd: Double,
    binanceHoldings: List<CryptoHoldingEntry>,
    binancePrices: Map<String, CryptoMarketPriceEntry>,
    isRefreshingCryptoPrices: Boolean,
    cryptoPriceError: String?,
    squareSnapshot: SquareMarketSnapshot?,
    savingsHistory: List<SavingsMovementEntry>,
    goldHoldings: List<GoldAssetHolding>,
    isRefreshingSquareMarket: Boolean,
    squareMarketError: String?,
    pendingSmsSuggestions: List<SmsSuggestionEntry>,
    detectedSmsTaxes: List<SmsTaxAnomalyEntry>,
    detectedFailedSmsTransactions: List<SmsFailedTransactionEntry>,
    conflictingFailedLedgerIds: Map<String, List<Long>>,
    smsBalanceHistory: List<SmsBalanceSnapshot>,
    archivedAlgPosteSms: List<ArchivedAlgPosteSmsEntity>,
    archiveStudyReport: ArchivedSmsStudyReport,
    expandedKeyIds: Set<String>,
    revealedKeyIds: Set<String>,
    expandedCcpIds: Set<String>,
    hiddenCcpIds: Set<String>,
    selectedKeyIdForActions: String?,
    onSelectKeyForActions: (String?) -> Unit,
    selectedKeyEntry: VaultKeyEntry?,
    editRequestedKeyId: String?,
    onEditRequestedKeyIdChange: (String?) -> Unit,
    onDeleteConfirmTargetKey: (VaultKeyEntry?) -> Unit,
    selectedCcpIdForActions: String?,
    onSelectCcpForActions: (String?) -> Unit,
    selectedCcpEntry: CcpAccountEntry?,
    editRequestedCcpId: String?,
    onEditRequestedCcpIdChange: (String?) -> Unit,
    onDeleteConfirmTargetCcp: (CcpAccountEntry?) -> Unit,
    activeVisaDetailsIsThirdCard: Boolean,
    onActiveVisaDetailsIsThirdCardChange: (Boolean) -> Unit,
    editingGoldHoldingForRoute: GoldAssetHolding?,
    onEditingGoldHoldingChange: (GoldAssetHolding?) -> Unit,
    onRestoredGoldHoldingIdChange: (String?) -> Unit,
    highlightedDebtId: Long?,
    onConsumeHighlightedDebt: () -> Unit,
    isArabic: Boolean,
    onNavigateRoute: (String) -> Unit,
    onNavigateBack: () -> Unit,
    onSetInsightsReturnRoute: (String) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenScreenshotShield: () -> Unit,
    onOpenAddTransaction: (TransactionType, TransactionEntity?) -> Unit,
    onOpenAddDebt: (DebtType) -> Unit,
    onOpenSalaryScheduler: () -> Unit
) {
    val resolvedDisplayName = (googleAuthState as? GoogleAuthUiState.SignedIn)?.displayName
        ?: userSettings.localUsername.ifBlank {
            listOf(userSettings.firstName, userSettings.lastName)
                .filter { it.isNotBlank() }
                .joinToString(" ")
        }
    val hasAppUpdate = updateUiState is AppUpdateUiState.Available ||
        updateUiState is AppUpdateUiState.ReadyToInstall

    when (activeRoute) {
        "cards" -> CardsHubScreen(
            summary = summary,
            userSettings = userSettings,
            transactions = transactions,
            userAvatarUrl = resolvedHubAvatar,
            userDisplayName = resolvedDisplayName,
            hasAppUpdateAvailable = hasAppUpdate,
            isCloudSyncPending = isInitialCloudLaunchSyncPending,
            isSyncing = isHomeSyncing,
            syncState = homeSyncState,
            isOnline = isHomeOnline,
            isSynced = isHomeSynced,
            onRetrySync = { viewModel.retryHomeCloudSync() },
            externalAddCardRequestToken = hubAddCardRequestToken,
            onConsumeAddCardRequest = onConsumeAddCardRequest,
            binancePortfolioTotalUsd = binancePortfolioTotalUsd,
            binanceHoldingsCount = binanceHoldings.size,
            onOpenDashboard = { onNavigateRoute("dashboard_details") },
            onOpenVisaDetails = { isThirdCard ->
                onActiveVisaDetailsIsThirdCardChange(isThirdCard)
                onNavigateRoute("visa_coming_soon")
            },
            onOpenBinanceWallet = { onNavigateRoute("binance_wallet") },
            onUpdateClassicCard = { name, number, expiry, cvc, bankStyle ->
                viewModel.updateClassicCardDetails(name, number, expiry, cvc, bankStyle)
            },
            onUpdateVisaCard = { provider, name, number, expiry, cvc, balance ->
                viewModel.updateVisaCardDetails(provider, name, number, expiry, cvc, balance)
            },
            onUpdateThirdCard = { provider, name, number, expiry, cvc, balance ->
                viewModel.updateThirdCardDetails(provider, name, number, expiry, cvc, balance)
            },
            onRemoveThirdCard = { viewModel.removeThirdCard() },
            onUpdateCardOrder = { newOrder -> viewModel.updateCardHubOrder(newOrder) },
            latestSmsBalance = if (userSettings.latestSmsBalanceUpdatedAt > 0L || userSettings.latestSmsBalanceAmount >= 0.0) {
                userSettings.latestSmsBalanceAmount
            } else null,
            pendingSmsCount = pendingSmsSuggestions.size,
            onOpenBaridiMobSync = { onNavigateRoute("baridimob_sync") },
            onOpenInsights = {
                onSetInsightsReturnRoute("cards")
                onNavigateRoute("insights")
            },
            onOpenDrawer = onOpenDrawer,
            onOpenUpdateDialog = { viewModel.openUpdateDialogFromIndicator() },
            onToggleStealth = { viewModel.toggleStealthMode() },
            onToggleScreenshotShield = onOpenScreenshotShield,
            onQuickDeposit = { onOpenAddTransaction(TransactionType.INCOME, null) },
            onQuickWithdraw = { onOpenAddTransaction(TransactionType.EXPENSE, null) },
            onEditTransaction = { tx -> onOpenAddTransaction(tx.type, tx) },
            onDeleteTransaction = { tx -> viewModel.deleteTransaction(tx) }
        )
        "keys" -> KeysScreen(
            userSettings = userSettings,
            expandedKeyIds = expandedKeyIds,
            revealedKeyIds = revealedKeyIds,
            selectedKeyId = selectedKeyIdForActions,
            onSelectKeyForActions = onSelectKeyForActions,
            editRequestedKeyId = editRequestedKeyId,
            onConsumeEditRequest = { onEditRequestedKeyIdChange(null) },
            externalAddKeyRequestToken = hubAddKeyRequestToken,
            onConsumeAddKeyRequest = onConsumeAddKeyRequest,
            onToggleExpandKey = { viewModel.toggleKeyExpanded(it) },
            onToggleRevealKey = { viewModel.toggleKeyRevealed(it) },
            onCollapseAllKeys = { viewModel.collapseAllKeys() },
            onAddKey = { label, username, secret, category, note, pinned, appPresetId ->
                viewModel.addVaultKey(label, username, secret, category, note, pinned, appPresetId)
            },
            onUpdateKey = { id, label, username, secret, category, note, pinned, appPresetId ->
                viewModel.updateVaultKey(id, label, username, secret, category, note, pinned, appPresetId)
            },
            onTogglePinKey = { id -> viewModel.togglePinVaultKey(id) },
            onDeleteKey = { id -> viewModel.deleteVaultKey(id) },
            onRequestDeleteKey = { entry -> onDeleteConfirmTargetKey(entry) },
            userAvatarUrl = resolvedHubAvatar,
            userDisplayName = resolvedDisplayName,
            hasAppUpdateAvailable = hasAppUpdate,
            onOpenDrawer = onOpenDrawer,
            onOpenUpdateDialog = { viewModel.openUpdateDialogFromIndicator() },
            onToggleStealth = { viewModel.toggleStealthMode() },
            onContextualEdit = {
                selectedKeyEntry?.let { entry ->
                    onEditRequestedKeyIdChange(entry.id)
                    onSelectKeyForActions(null)
                }
            },
            onContextualDelete = {
                selectedKeyEntry?.let { entry -> onDeleteConfirmTargetKey(entry) }
            },
            onClearContextualActions = { onSelectKeyForActions(null) }
        )
        "ccps" -> CcpsScreen(
            userSettings = userSettings,
            expandedCcpIds = expandedCcpIds,
            hiddenCcpIds = hiddenCcpIds,
            selectedCcpId = selectedCcpIdForActions,
            onSelectCcpForActions = onSelectCcpForActions,
            editRequestedCcpId = editRequestedCcpId,
            onConsumeEditRequest = { onEditRequestedCcpIdChange(null) },
            externalAddCcpRequestToken = hubAddCcpRequestToken,
            onConsumeAddCcpRequest = onConsumeAddCcpRequest,
            onToggleExpandCcp = { viewModel.toggleCcpExpanded(it) },
            onToggleHideCcp = { viewModel.toggleCcpHidden(it) },
            onCollapseAllCcps = { viewModel.collapseAllCcps() },
            onAddCcpAccount = { first, last, ccp, key, rip, note, cName, cUri, cPhone, pinned, appPresetId ->
                viewModel.addCcpAccount(first, last, ccp, key, rip, note, cName, cUri, cPhone, pinned, appPresetId)
            },
            onUpdateCcpAccount = { id, first, last, ccp, key, rip, note, cName, cUri, cPhone, pinned, appPresetId ->
                viewModel.updateCcpAccount(id, first, last, ccp, key, rip, note, cName, cUri, cPhone, pinned, appPresetId)
            },
            onTogglePinCcpAccount = { id -> viewModel.togglePinCcpAccount(id) },
            onDeleteCcpAccount = { id -> viewModel.deleteCcpAccount(id) },
            onRequestDeleteCcp = { acc -> onDeleteConfirmTargetCcp(acc) },
            userAvatarUrl = resolvedHubAvatar,
            userDisplayName = resolvedDisplayName,
            hasAppUpdateAvailable = hasAppUpdate,
            onOpenDrawer = onOpenDrawer,
            onOpenUpdateDialog = { viewModel.openUpdateDialogFromIndicator() },
            onToggleStealth = { viewModel.toggleStealthMode() },
            onContextualEdit = {
                selectedCcpEntry?.let { acc ->
                    onEditRequestedCcpIdChange(acc.id)
                    onSelectCcpForActions(null)
                }
            },
            onContextualDelete = {
                selectedCcpEntry?.let { acc -> onDeleteConfirmTargetCcp(acc) }
            },
            onClearContextualActions = { onSelectCcpForActions(null) }
        )
        "square" -> SquareScreen(
            snapshot = squareSnapshot,
            lastSyncMillis = userSettings.squareLastPriceSyncMillis,
            syncIntervalMinutes = userSettings.squareSyncIntervalMinutes,
            pinnedIdsJson = userSettings.squarePinnedIdsJson,
            enabledSourceIdsJson = userSettings.squareEnabledSourceIdsJson,
            isRefreshing = isRefreshingSquareMarket,
            errorMessage = squareMarketError,
            onRefresh = { force ->
                viewModel.refreshSquareMarketData(force = force, showFeedback = force)
            },
            onUpdateSyncIntervalMinutes = { mins -> viewModel.updateSquareSyncIntervalMinutes(mins) },
            onUpdateEnabledSourceIds = { ids -> viewModel.updateSquareEnabledSourceIds(ids) },
            onTogglePin = { tickerId -> viewModel.toggleSquarePinnedId(tickerId) },
            userAvatarUrl = resolvedHubAvatar,
            userDisplayName = resolvedDisplayName,
            hasAppUpdateAvailable = hasAppUpdate,
            onOpenDrawer = onOpenDrawer,
            onOpenUpdateDialog = { viewModel.openUpdateDialogFromIndicator() }
        )
        "baridimob_sync" -> BaridiMobSmsSyncScreen(
            userSettings = userSettings,
            pendingSuggestions = pendingSmsSuggestions,
            detectedTaxes = detectedSmsTaxes,
            failedTransactions = detectedFailedSmsTransactions,
            conflictingLedgerIdsByFailedId = conflictingFailedLedgerIds,
            balanceHistory = smsBalanceHistory,
            addedSourceSmsIds = androidx.compose.runtime.remember(transactions) {
                transactions
                    .mapNotNull { it.sourceSmsId.trim().takeIf { id -> id.isNotEmpty() } }
                    .map { com.example.sms.AlgPosteSmsCodec.canonicalSmsKey(it) }
                    .toSet()
            },
            archivedSmsList = archivedAlgPosteSms,
            archiveStudyReport = archiveStudyReport,
            onToggleSyncEnabled = { enabled -> viewModel.setBaridiMobSmsSyncEnabled(enabled) },
            onScanInboxNow = { viewModel.scanAlgPosteSmsInbox(context, showFeedback = true) },
            onRefreshCurrentBalanceOnly = { showFeedback ->
                viewModel.refreshCurrentBalanceOnlyFromInbox(context, showFeedback)
            },
            onClearBalanceHistory = { viewModel.clearSmsBalanceHistory() },
            onReanalyzePermanentArchive = { viewModel.reanalyzePermanentSmsArchive(showFeedback = true) },
            onSkipOldSmsAndStartFresh = { viewModel.skipOldSmsAndStartFresh() },
            onResetBaselineAndRescan = { viewModel.resetSmsBaselineAndRescan(context) },
            onAnalyzeManualSms = { sender, body -> viewModel.analyzeManualSmsSample(sender, body) },
            onAcceptSuggestion = { id, overrideType, customCategory, customReasonOrSource ->
                viewModel.acceptSmsSuggestion(
                    suggestionId = id,
                    overrideType = overrideType,
                    customCategory = customCategory,
                    customReasonOrSource = customReasonOrSource
                )
            },
            onDismissSuggestion = { id -> viewModel.dismissSmsSuggestion(id) },
            onClearAllSuggestions = { viewModel.clearAllSmsSuggestions() },
            onAddTransactionFromBalanceLog = { snapshot, effectiveDelta, overrideType, customCategory, customReasonOrSource ->
                viewModel.addTransactionFromBalanceLog(
                    snapshot = snapshot,
                    effectiveDelta = effectiveDelta,
                    overrideType = overrideType,
                    customCategory = customCategory,
                    customReasonOrSource = customReasonOrSource
                )
            },
            onRecordTaxAsExpense = { anomalyId -> viewModel.recordTaxAnomalyAsExpense(anomalyId) },
            onDismissTaxAnomaly = { anomalyId -> viewModel.dismissTaxAnomaly(anomalyId) },
            onClearAllTaxes = { viewModel.clearAllTaxAnomalies() },
            onToggleAutoAddTaxes = { enabled -> viewModel.setAutoAddTaxesEnabled(enabled) },
            onResolveFailedTransaction = { failedId ->
                viewModel.resolveFailedTransactionAndDeleteConflictingLedgerEntries(failedId)
            },
            onDismissFailedTransaction = { failedId -> viewModel.dismissFailedSmsTransaction(failedId) },
            onClearAllFailedTransactions = { viewModel.clearAllFailedSmsTransactions() }
        )
        "dashboard_details" -> DashboardScreen(
            summary = summary,
            transactions = transactions,
            debts = debts,
            userSettings = userSettings,
            pendingSmsSuggestions = pendingSmsSuggestions,
            onAddIncomeClick = { onOpenAddTransaction(TransactionType.INCOME, null) },
            onAddExpenseClick = { onOpenAddTransaction(TransactionType.EXPENSE, null) },
            onAddDebtClick = { onOpenAddDebt(DebtType.OWED_BY_ME) },
            onAddTransactionClick = { onOpenAddTransaction(TransactionType.EXPENSE, null) },
            onSeeAllClick = { onNavigateRoute("expenses") },
            onOpenSalaryScheduler = onOpenSalaryScheduler,
            goldValueDzd = remember(goldHoldings, squareSnapshot) {
                com.example.market.GoldValuationEngine
                    .evaluatePortfolio(goldHoldings, squareSnapshot)
                    .totalValueDzdParallel
            },
            cryptoDzdApprox = remember(binancePortfolioTotalUsd, squareSnapshot) {
                val usdParallel = squareSnapshot?.currencies?.firstOrNull {
                    it.code.equals("USD", ignoreCase = true)
                }?.parallelSellDzd ?: 0.0
                if (binancePortfolioTotalUsd > 0.0 && usdParallel > 0.0) {
                    binancePortfolioTotalUsd * usdParallel
                } else 0.0
            },
            onDeleteTransaction = { viewModel.deleteTransaction(it) },
            onUpdateTransaction = { viewModel.updateTransaction(it) },
            onRestoreTransaction = { viewModel.restoreTransaction(it) },
            onLockToVault = { viewModel.lockToVault(it) },
            onUnlockFromVault = { viewModel.unlockFromVault(it) },
            onAcceptSmsSuggestion = { id, overrideType, customCategory, customReasonOrSource ->
                viewModel.acceptSmsSuggestion(
                    suggestionId = id,
                    overrideType = overrideType,
                    customCategory = customCategory,
                    customReasonOrSource = customReasonOrSource
                )
            },
            onDismissSmsSuggestion = { id -> viewModel.dismissSmsSuggestion(id) },
            onOpenBaridiMobSync = { onNavigateRoute("baridimob_sync") },
            onRefreshCcpBalanceFromSms = { showFeedback ->
                if (userSettings.baridiMobSmsSyncEnabled) {
                    viewModel.scanAlgPosteSmsInbox(context = context, showFeedback = showFeedback)
                } else {
                    viewModel.refreshCurrentBalanceOnlyFromInbox(context = context, showFeedback = showFeedback)
                }
            }
        )
        "visa_coming_soon" -> VisaComingSoonScreen(
            provider = if (activeVisaDetailsIsThirdCard) userSettings.thirdCardProvider else userSettings.visaCardProvider,
            holderName = if (activeVisaDetailsIsThirdCard) {
                userSettings.thirdCardHolderName.ifBlank { userSettings.localUsername.ifBlank { "CARDHOLDER" } }
            } else {
                userSettings.visaCardHolderName.ifBlank { userSettings.localUsername.ifBlank { "CARDHOLDER" } }
            },
            cardNumber = if (activeVisaDetailsIsThirdCard) userSettings.thirdCardNumber else userSettings.visaCardNumber,
            onBackClick = { onNavigateRoute("cards") }
        )
        "binance_wallet" -> BinanceWalletScreen(
            userSettings = userSettings,
            holdings = binanceHoldings,
            prices = binancePrices,
            isRefreshingPrices = isRefreshingCryptoPrices,
            priceError = cryptoPriceError,
            onBackClick = { onNavigateRoute("cards") },
            onRefreshPrices = { force -> viewModel.refreshCryptoMarketPrices(force = force, showFeedback = force) },
            onSaveHolding = { holdingId, symbol, qty, note -> viewModel.saveCryptoHolding(holdingId, symbol, qty, note) },
            onRemoveHolding = { holdingId -> viewModel.removeCryptoHoldingById(holdingId) },
            onConvertHoldingToUsdt = { holdingId, convertQuantity, targetSymbol ->
                viewModel.convertCryptoHoldingToUsdt(holdingId, convertQuantity, targetSymbol)
            }
        )
        "income" -> IncomeScreen(
            transactions = transactions,
            onAddIncomeClick = { onOpenAddTransaction(TransactionType.INCOME, null) },
            onDeleteTransaction = { viewModel.deleteTransaction(it) },
            onUpdateTransaction = { viewModel.updateTransaction(it) },
            onRestoreTransaction = { viewModel.restoreTransaction(it) }
        )
        "expenses" -> ExpenseScreen(
            transactions = transactions,
            autoAddTaxesEnabled = userSettings.autoAddTaxesEnabled,
            autoAddTaxesBaselineMillis = userSettings.autoAddTaxesBaselineMillis,
            onToggleAutoAddTaxes = { enabled -> viewModel.setAutoAddTaxesEnabled(enabled) },
            unloggedTaxesCount = remember(
                detectedSmsTaxes,
                userSettings.autoAddTaxesEnabled,
                userSettings.autoAddTaxesBaselineMillis
            ) {
                if (userSettings.autoAddTaxesEnabled && userSettings.autoAddTaxesBaselineMillis > 0L) {
                    detectedSmsTaxes.count {
                        !it.isRecordedAsExpense &&
                            it.taxAmount > 0.0 &&
                            it.detectedAtMillis >= userSettings.autoAddTaxesBaselineMillis
                    }
                } else 0
            },
            onAddExpenseClick = { onOpenAddTransaction(TransactionType.EXPENSE, null) },
            onDeleteTransaction = { viewModel.deleteTransaction(it) },
            onUpdateTransaction = { viewModel.updateTransaction(it) },
            onRestoreTransaction = { viewModel.restoreTransaction(it) }
        )
        "debts" -> DebtScreen(
            debts = debts,
            onAddDebtClick = onOpenAddDebt,
            onEditDebt = { viewModel.updateDebt(it) },
            onPartialPay = { debt, amount, recordInWallet ->
                viewModel.makePartialPayment(debt, amount, recordInWallet)
            },
            onAddToExistingDebt = { debt, addedAmount, extraNote, updatedDueDateMillis ->
                viewModel.addAmountToExistingDebt(debt, addedAmount, extraNote, updatedDueDateMillis)
            },
            onPayDebtNow = { viewModel.markDebtAsPaid(it) },
            onDeleteDebt = { viewModel.deleteDebt(it) },
            onClearSettledDebts = { viewModel.clearSettledDebts() },
            highlightedDebtId = highlightedDebtId,
            onConsumeHighlightedDebt = onConsumeHighlightedDebt
        )
        "insights" -> FinancialInsightsScreen(
            summary = summary,
            transactions = transactions,
            debts = debts,
            userSettings = userSettings,
            savingsHistory = savingsHistory,
            goldHoldings = goldHoldings,
            squareSnapshot = squareSnapshot,
            binanceHoldings = binanceHoldings,
            binancePrices = binancePrices,
            onBackClick = onNavigateBack,
            onTransferToSavings = { amount, fromExternal ->
                viewModel.depositToSavings(amount = amount, fromExternal = fromExternal)
            },
            onWithdrawFromSavings = { viewModel.withdrawFromSavings(it) },
            onSpendFromSavings = { amount, title, category, note ->
                viewModel.spendFromSavings(amount, title, category, note)
            },
            onSetSavingsGoal = { viewModel.setSavingsGoal(it) },
            onDeleteSavingsEntry = { entryId -> viewModel.deleteSavingsMovement(entryId) },
            onResetSavings = { viewModel.resetReservedSavings() },
            onToggleIncludeAssets = { enabled -> viewModel.setIncludeAssetsInSavingsTotal(enabled) },
            onOpenAssetsScreen = { onNavigateRoute("assets_vault") },
            onSyncEverythingOnEnter = { viewModel.syncEverythingOnAssetsSavingEnter(context) }
        )
        "assets_vault" -> AssetsManagementScreen(
            userSettings = userSettings,
            goldHoldings = goldHoldings,
            squareSnapshot = squareSnapshot,
            binanceHoldings = binanceHoldings,
            binancePrices = binancePrices,
            isRefreshingSquare = isRefreshingSquareMarket,
            isRefreshingCrypto = isRefreshingCryptoPrices,
            onBackClick = { onNavigateRoute("insights") },
            onSyncPricesNow = { force -> viewModel.syncAssetsMarketPrices(force = force, showFeedback = force) },
            onOpenAddGold = {
                onEditingGoldHoldingChange(null)
                onRestoredGoldHoldingIdChange(null)
                onNavigateRoute("gold_asset_editor")
            },
            onOpenEditGold = { holding ->
                onEditingGoldHoldingChange(holding)
                onRestoredGoldHoldingIdChange(holding.id)
                onNavigateRoute("gold_asset_editor")
            },
            onRemoveGoldHolding = { id ->
                if (editingGoldHoldingForRoute?.id == id) {
                    onEditingGoldHoldingChange(null)
                    onRestoredGoldHoldingIdChange(null)
                }
                viewModel.removeGoldHolding(id)
            }
        )
        "gold_asset_editor" -> GoldAssetEditorScreen(
            editingHolding = editingGoldHoldingForRoute,
            squareSnapshot = squareSnapshot,
            isRefreshingSquare = isRefreshingSquareMarket,
            isArabic = isArabic,
            onBackClick = {
                onEditingGoldHoldingChange(null)
                onRestoredGoldHoldingIdChange(null)
                onNavigateRoute("assets_vault")
            },
            onRequestSyncSquare = { viewModel.syncAssetsMarketPrices(force = true, showFeedback = true) },
            onSaveGold = { karat, grams, label, existingId ->
                viewModel.upsertGoldHolding(karat, grams, label, existingId)
            }
        )
    }
}

@Composable
internal fun MainAppGlobalDialogs(
    viewModel: VaultixViewModel,
    context: Context,
    userSettings: UserSettings,
    debts: List<DebtEntity>,
    isArabic: Boolean,
    showAddTransactionDialog: Boolean,
    addTransactionType: TransactionType,
    editingHubTransaction: TransactionEntity?,
    onDismissAddTransaction: () -> Unit,
    showAddDebtDialog: Boolean,
    addDebtType: DebtType,
    onDismissAddDebt: () -> Unit,
    showSalarySchedulerDialog: Boolean,
    onDismissSalaryScheduler: () -> Unit,
    updateDialogVisible: Boolean,
    updateUiState: AppUpdateUiState,
    canInstallPackages: Boolean,
    onUpdateCanInstallPackages: (Boolean) -> Unit,
    onOpenInstallUnknownAppsSettings: (String) -> Unit,
    showScreenshotShieldDialog: Boolean,
    onDismissScreenshotShield: () -> Unit,
    allowOnboardingWindow: Boolean,
    isInitialCloudLaunchSyncPending: Boolean,
    forceShowPermissionsOnboarding: Boolean,
    onDismissPermissionsOnboarding: () -> Unit,
    deleteConfirmTargetKey: VaultKeyEntry?,
    onClearDeleteConfirmTargetKey: () -> Unit,
    onClearSelectedKeyId: () -> Unit,
    deleteConfirmTargetCcp: CcpAccountEntry?,
    onClearDeleteConfirmTargetCcp: () -> Unit,
    onClearSelectedCcpId: () -> Unit
) {
    if (showAddTransactionDialog || editingHubTransaction != null) {
        AddTransactionDialog(
            initialType = addTransactionType,
            existingTransaction = editingHubTransaction,
            onDismiss = onDismissAddTransaction,
            onSave = { type, amount, category, title, note, dateMillis ->
                viewModel.addTransaction(type, amount, category, title, note, dateMillis)
            },
            onUpdate = { updated ->
                viewModel.updateTransaction(updated)
                onDismissAddTransaction()
            }
        )
    }

    if (showAddDebtDialog) {
        AddDebtDialog(
            initialType = addDebtType,
            existingDebts = debts,
            onAddToExistingDebt = { targetDebt, addedAmount, extraNote, updatedDueDateMillis ->
                viewModel.addAmountToExistingDebt(targetDebt, addedAmount, extraNote, updatedDueDateMillis)
            },
            onDismiss = onDismissAddDebt,
            onSave = { type, person, amount, note, dueDateMillis, autoPay, isRecurring, monthlyInstallment, installmentDay, paidAmount ->
                viewModel.addDebt(
                    type = type,
                    personName = person,
                    amount = amount,
                    note = note,
                    dueDateMillis = dueDateMillis,
                    autoPay = autoPay,
                    isRecurring = isRecurring,
                    monthlyInstallment = monthlyInstallment,
                    installmentDay = installmentDay,
                    initialPaidAmount = paidAmount
                )
            }
        )
    }

    if (showSalarySchedulerDialog) {
        SalarySchedulerDialog(
            currentAmount = userSettings.salaryAmount,
            currentPayday = userSettings.salaryPayday,
            currentEmployer = userSettings.salaryEmployer,
            currentAutoCredit = userSettings.salaryAutoCredit,
            onDismiss = onDismissSalaryScheduler,
            onSave = { amount, payday, employer, autoCredit ->
                viewModel.updateSalarySettings(amount, payday, employer, autoCredit)
            },
            onDepositNow = { amount, payday, employer, autoCredit ->
                viewModel.depositSalaryNowManually(
                    amount = amount,
                    payday = payday,
                    employer = employer,
                    autoCredit = autoCredit
                )
            }
        )
    }

    if (updateDialogVisible) {
        LaunchedEffect(updateUiState) {
            onUpdateCanInstallPackages(AppUpdateManager.canRequestPackageInstalls(context))
        }
        AppUpdateDialog(
            state = updateUiState,
            canInstallPackages = canInstallPackages,
            onDismiss = { viewModel.dismissUpdateDialog() },
            onStartDownload = { viewModel.startUpdateDownload(forceRestart = true) },
            onInstallApk = {
                val allowed = AppUpdateManager.canRequestPackageInstalls(context)
                onUpdateCanInstallPackages(allowed)
                if (allowed) {
                    viewModel.installReadyUpdate(context)
                } else {
                    onOpenInstallUnknownAppsSettings("install")
                }
            },
            onRequestInstallPermission = { onOpenInstallUnknownAppsSettings("install") },
            onRetryCheck = { viewModel.checkForUpdates(manual = true) }
        )
    }

    if (showScreenshotShieldDialog && !updateDialogVisible) {
        ScreenshotProtectionDialog(
            isProtected = userSettings.screenshotProtectionEnabled,
            onToggleProtection = { enabled -> viewModel.setScreenshotProtectionEnabled(enabled) },
            onDismiss = onDismissScreenshotShield
        )
    }

    if (allowOnboardingWindow &&
        !isInitialCloudLaunchSyncPending &&
        !updateDialogVisible &&
        (!userSettings.hasCompletedPermissionsOnboarding || forceShowPermissionsOnboarding)
    ) {
        PermissionsOnboardingDialog(
            onRequestInstallSourcesSettings = { onOpenInstallUnknownAppsSettings("onboarding") },
            onCompleted = { enableSms ->
                onDismissPermissionsOnboarding()
                viewModel.completePermissionsOnboarding(enableSms)
            },
            onSkip = {
                onDismissPermissionsOnboarding()
                viewModel.completePermissionsOnboarding(false)
            }
        )
    }

    deleteConfirmTargetKey?.let { targetKey ->
        val preset = remember(targetKey.appPresetId, targetKey.label) {
            VaultAppPresets.resolveForEntry(targetKey)
        }
        ContextualVaultItemDeleteDialog(
            title = targetKey.label,
            subtitle = if (preset.id == "custom") targetKey.category else if (isArabic) preset.nameAr else preset.nameEn,
            preset = preset,
            isArabic = isArabic,
            onConfirmDelete = {
                viewModel.deleteVaultKey(targetKey.id)
                onClearDeleteConfirmTargetKey()
                onClearSelectedKeyId()
            },
            onDismiss = onClearDeleteConfirmTargetKey
        )
    }

    deleteConfirmTargetCcp?.let { targetAcc ->
        val preset = remember(targetAcc.appPresetId, targetAcc.displayFullName, targetAcc.agencyNote) {
            VaultAppPresets.resolveForCcpEntry(targetAcc)
        }
        ContextualVaultItemDeleteDialog(
            title = targetAcc.displayFullName,
            subtitle = buildString {
                append(if (isArabic) preset.nameAr else preset.nameEn)
                if (targetAcc.ccpNumber.isNotBlank()) {
                    append(" • ${targetAcc.ccpNumber}")
                }
            },
            preset = preset,
            isArabic = isArabic,
            onConfirmDelete = {
                viewModel.deleteCcpAccount(targetAcc.id)
                onClearDeleteConfirmTargetCcp()
                onClearSelectedCcpId()
            },
            onDismiss = onClearDeleteConfirmTargetCcp
        )
    }
}
