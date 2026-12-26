package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.data.ArchivedAlgPosteSmsEntity
import com.example.data.TransactionType
import com.example.data.UserSettings
import com.example.data.VaultDisplayStateStore
import com.example.sms.AlgPosteSmsAnalyzer
import com.example.sms.AlgPosteSmsCodec
import com.example.sms.ArchivedSmsStudyReport
import com.example.sms.SmsBalanceSnapshot
import com.example.sms.SmsFailedTransactionEntry
import com.example.sms.SmsSuggestionEntry
import com.example.sms.SmsTaxAnomalyEntry
import com.example.ui.components.GlassCard
import com.example.ui.components.LiquidEmptyStateCard
import com.example.ui.components.SafeCenteredDialogBackdrop
import com.example.ui.components.edgeFadeVerticalContentPadding
import com.example.ui.components.SmsAnnualTaxSummaryCard
import com.example.ui.components.SmsCleanArchiveRow
import com.example.ui.components.SmsCleanBalanceTimelineRow
import com.example.ui.components.SmsFailedTransactionCard
import com.example.ui.components.SmsFailedTransactionsSummaryCard
import com.example.ui.components.SmsHeroBalanceCard
import com.example.ui.components.SmsManualTestAccordion
import com.example.ui.components.SmsSuggestionReasonCatalog
import com.example.ui.components.SmsSuggestionReasonPicker
import com.example.ui.components.SmsTaxFeeCompactCard
import com.example.ui.components.SmsWorkspaceSegmentedTabs
import com.example.ui.components.SmsWorkspaceTab
import com.example.ui.components.VaultixEdgeToEdgeDialog
import kotlin.math.abs
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.LocalStealthMode
import com.example.ui.i18n.formatDate
import com.example.ui.i18n.formatDzd
import com.example.ui.i18n.formatDzdAmount
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveLayoutInfo
import com.example.ui.theme.LocalAdaptiveTypography

@Composable
fun BaridiMobSmsSyncScreen(
    userSettings: UserSettings,
    pendingSuggestions: List<SmsSuggestionEntry>,
    detectedTaxes: List<SmsTaxAnomalyEntry> = emptyList(),
    failedTransactions: List<SmsFailedTransactionEntry> = emptyList(),
    conflictingLedgerIdsByFailedId: Map<String, List<Long>> = emptyMap(),
    balanceHistory: List<SmsBalanceSnapshot> = emptyList(),
    addedSourceSmsIds: Set<String> = emptySet(),
    archivedSmsList: List<ArchivedAlgPosteSmsEntity> = emptyList(),
    archiveStudyReport: ArchivedSmsStudyReport = ArchivedSmsStudyReport(),
    onToggleSyncEnabled: (Boolean) -> Unit,
    onScanInboxNow: () -> Unit,
    onRefreshCurrentBalanceOnly: (showFeedback: Boolean) -> Unit = {},
    onClearBalanceHistory: () -> Unit = {},
    onReanalyzePermanentArchive: () -> Unit = {},
    onSkipOldSmsAndStartFresh: () -> Unit = {},
    onResetBaselineAndRescan: () -> Unit = {},
    onAnalyzeManualSms: (sender: String, body: String) -> Unit,
    onAcceptSuggestion: (suggestionId: String, overrideType: TransactionType?, customCategory: String?, customReasonOrSource: String?) -> Unit,
    onDismissSuggestion: (suggestionId: String) -> Unit,
    onClearAllSuggestions: () -> Unit,
    onAddTransactionFromBalanceLog: (snapshot: SmsBalanceSnapshot, effectiveDelta: Double?, overrideType: TransactionType?, customCategory: String?, customReasonOrSource: String?) -> Unit = { _, _, _, _, _ -> },
    onRecordTaxAsExpense: (anomalyId: String) -> Unit = {},
    onDismissTaxAnomaly: (anomalyId: String) -> Unit = {},
    onClearAllTaxes: () -> Unit = {},
    onToggleAutoAddTaxes: (Boolean) -> Unit = {},
    onResolveFailedTransaction: (failedId: String) -> Unit = {},
    onDismissFailedTransaction: (failedId: String) -> Unit = {},
    onClearAllFailedTransactions: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val strings = AppStrings.current
    val colors = LiquidGlassTheme.colors
    val isArabic = strings is ArabicStrings
    val isStealth = LocalStealthMode.current
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current
    val layoutInfo = LocalAdaptiveLayoutInfo.current

    var hasReadSmsPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasReadSmsPerm = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_SMS
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val smsPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val readGranted = result[Manifest.permission.READ_SMS] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) ==
                PackageManager.PERMISSION_GRANTED
        hasReadSmsPerm = readGranted
        if (readGranted) {
            onToggleSyncEnabled(true)
            onRefreshCurrentBalanceOnly(true)
            onScanInboxNow()
        }
    }

    LaunchedEffect(hasReadSmsPerm, userSettings.baridiMobSmsSyncEnabled) {
        if (hasReadSmsPerm) {
            onRefreshCurrentBalanceOnly(false)
            if (userSettings.baridiMobSmsSyncEnabled) {
                onScanInboxNow()
            }
        }
    }

    val realmKey = LocalVaultRealmKey.current
    var activeTab by remember(realmKey) {
        mutableStateOf(VaultDisplayStateStore.resolveEnum(VaultDisplayStateStore.getSmsActiveTab(context, realmKey), SmsWorkspaceTab.TAXES))
    }
    var controlsExpanded by remember(realmKey) {
        mutableStateOf(VaultDisplayStateStore.getSmsControlsExpanded(context, realmKey))
    }
    var manualSmsText by remember { mutableStateOf("") }
    var showAllBalanceHistory by remember(realmKey) {
        mutableStateOf(VaultDisplayStateStore.getSmsShowAllHistory(context, realmKey))
    }
    var showAllPermanentArchive by remember(realmKey) {
        mutableStateOf(VaultDisplayStateStore.getSmsShowAllArchive(context, realmKey))
    }
    var pendingBalanceLogAddTarget by remember { mutableStateOf<Pair<SmsBalanceSnapshot, Double?>?>(null) }

    LaunchedEffect(realmKey, activeTab) {
        if (realmKey.isNotEmpty()) VaultDisplayStateStore.setSmsActiveTab(context, realmKey, activeTab.name)
    }
    LaunchedEffect(realmKey, controlsExpanded) {
        if (realmKey.isNotEmpty()) VaultDisplayStateStore.setSmsControlsExpanded(context, realmKey, controlsExpanded)
    }
    LaunchedEffect(realmKey, showAllBalanceHistory) {
        if (realmKey.isNotEmpty()) VaultDisplayStateStore.setSmsShowAllHistory(context, realmKey, showAllBalanceHistory)
    }
    LaunchedEffect(realmKey, showAllPermanentArchive) {
        if (realmKey.isNotEmpty()) VaultDisplayStateStore.setSmsShowAllArchive(context, realmKey, showAllPermanentArchive)
    }

    val hasFreshBaseline = userSettings.smsSyncBaselineTimestampMillis > 0L

    val annualTaxesSummary = remember(detectedTaxes) {
        AlgPosteSmsAnalyzer.computeAnnualTaxesSummary(detectedTaxes)
    }
    val archiveTotalCount = archiveStudyReport.totalArchived.takeIf { it > 0 } ?: archivedSmsList.size
    val totalTransactionsCount = pendingSuggestions.size + balanceHistory.size

    val chronologicalHistory = remember(balanceHistory) {
        balanceHistory.sortedBy { it.timestampMillis }
    }
    val deltaBySnapshotId = remember(chronologicalHistory) {
        buildMap {
            for (i in chronologicalHistory.indices) {
                val curr = chronologicalHistory[i]
                val prev = chronologicalHistory.getOrNull(i - 1)
                put(curr.id, prev?.let { curr.balance - it.balance })
            }
        }
    }
    val newestHistoryFirst = remember(chronologicalHistory) {
        chronologicalHistory.asReversed()
    }
    val latestSnapshot = newestHistoryFirst.firstOrNull()
    val effectiveLatestBalance = latestSnapshot?.balance ?: userSettings.latestSmsBalanceAmount
    val effectiveUpdatedAt = latestSnapshot?.timestampMillis ?: userSettings.latestSmsBalanceUpdatedAt
    val latestDelta = latestSnapshot?.let { deltaBySnapshotId[it.id] }

    fun requestPermOrRun(action: () -> Unit) {
        if (!hasReadSmsPerm) {
            smsPermLauncher.launch(
                arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)
            )
        } else {
            action()
        }
    }

    @Composable
    fun HeroControlSection() {
        SmsHeroBalanceCard(
            latestBalance = effectiveLatestBalance,
            latestDelta = latestDelta,
            updatedAtMillis = effectiveUpdatedAt,
            currencyCode = strings.currencyCode,
            isStealth = isStealth,
            hasSmsPerm = hasReadSmsPerm,
            autoSyncEnabled = userSettings.baridiMobSmsSyncEnabled,
            hasFreshBaseline = hasFreshBaseline,
            baselineMillis = userSettings.smsSyncBaselineTimestampMillis,
            controlsExpanded = controlsExpanded,
            isArabic = isArabic,
            colors = colors,
            onUnifiedSyncClick = {
                requestPermOrRun {
                    onRefreshCurrentBalanceOnly(false)
                    onScanInboxNow()
                }
            },
            onToggleControls = { controlsExpanded = !controlsExpanded },
            onToggleAutoSync = { checked ->
                if (checked && !hasReadSmsPerm) {
                    requestPermOrRun { onToggleSyncEnabled(true) }
                } else {
                    onToggleSyncEnabled(checked)
                }
            },
            onSkipOldSms = onSkipOldSmsAndStartFresh,
            onResetBaseline = onResetBaselineAndRescan
        )
    }

    @Composable
    fun SegmentedTabsSection() {
        SmsWorkspaceSegmentedTabs(
            selectedTab = activeTab,
            taxesCount = detectedTaxes.size,
            transactionsCount = totalTransactionsCount,
            failedCount = failedTransactions.size,
            archiveCount = archiveTotalCount,
            isArabic = isArabic,
            colors = colors,
            onSelectTab = { activeTab = it }
        )
    }

    @Composable
    fun TransactionsTimelineCardSection() {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sms_transactions_ledger_card"),
            backgroundColor = colors.glassCard,
            borderColor = colors.glassBorderSubtle,
            shape = RoundedCornerShape(dimens.cornerRadiusLg),
            cornerRadius = dimens.cornerRadiusLg,
            breathingGlow = false
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = dimens.cardPadding, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = colors.adaptiveEmerald,
                            modifier = Modifier.size(dimens.iconSizeSm)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isArabic) "سجل المعاملات والأرصدة (${newestHistoryFirst.size})"
                            else "Transactions & Balance Log (${newestHistoryFirst.size})",
                            color = colors.textPrimary,
                            fontSize = typo.titleSm,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (balanceHistory.isNotEmpty()) {
                        IconButton(
                            onClick = onClearBalanceHistory,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = if (isArabic) "مسح السجل" else "Clear history",
                                tint = colors.textMuted,
                                modifier = Modifier.size(dimens.iconSizeSm)
                            )
                        }
                    }
                }

                if (newestHistoryFirst.isEmpty()) {
                    HorizontalDivider(color = colors.glassBorderSubtle.copy(alpha = 0.45f))
                    Text(
                        text = if (isArabic) "لا توجد أرصدة مسجلة بعد — اضغط تحديث في الأعلى لقراءة رسائلك."
                        else "No balances logged yet — tap Sync above to scan your inbox.",
                        color = colors.textMuted,
                        fontSize = typo.bodySm,
                        modifier = Modifier.padding(dimens.cardPadding)
                    )
                } else {
                    val failedDebitMap = remember(failedTransactions) {
                        failedTransactions.associateBy { it.failedDebitSmsId }
                    }
                    val recoveryMap = remember(failedTransactions) {
                        failedTransactions.groupBy { it.recoverySmsId }
                    }
                    val processedKeysSet = remember(userSettings.processedSmsKeysJson) {
                        AlgPosteSmsCodec.parseProcessedKeys(userSettings.processedSmsKeysJson)
                    }
                    val visible = if (showAllBalanceHistory) newestHistoryFirst else newestHistoryFirst.take(8)
                    visible.forEach { snap ->
                        HorizontalDivider(
                            color = colors.glassBorderSubtle.copy(alpha = 0.4f),
                            thickness = 0.6.dp
                        )
                        val asFailedDebit = failedDebitMap[snap.id]
                        val asRecoveries = recoveryMap[snap.id].orEmpty()
                            .filter { it.failedDebitSmsId != it.recoverySmsId }
                        val statusBadge: Pair<String?, androidx.compose.ui.graphics.Color> = when {
                            asFailedDebit != null -> (
                                if (isArabic) "فاشلة • تم استرجاع المبلغ ✓"
                                else "Failed • Reversed ✓"
                                ) to colors.adaptiveRose
                            asRecoveries.isNotEmpty() -> {
                                val sumRec = asRecoveries.sumOf { it.recoveredAmount }
                                val amtStr = isolateLtr(formatDzdAmount(sumRec, strings.currencyCode, isStealth))
                                (if (isArabic) "استرجاع فاشلة +$amtStr" else "Recovered +$amtStr") to colors.adaptiveEmerald
                            }
                            else -> null to colors.adaptiveRose
                        }
                        val snapBaseKey = AlgPosteSmsCodec.canonicalSmsKey(snap.id)
                        val isAlreadyAdded = snapBaseKey in addedSourceSmsIds ||
                            "added_log_$snapBaseKey" in processedKeysSet
                        SmsCleanBalanceTimelineRow(
                            snapshot = snap,
                            delta = deltaBySnapshotId[snap.id],
                            isArabic = isArabic,
                            isStealth = isStealth,
                            currency = strings.currencyCode,
                            colors = colors,
                            failedStatusLabel = statusBadge.first,
                            failedStatusColor = statusBadge.second,
                            isAlreadyAdded = isAlreadyAdded,
                            onAddToFromLog = { targetSnap, effDelta ->
                                pendingBalanceLogAddTarget = targetSnap to effDelta
                            }
                        )
                    }
                    if (newestHistoryFirst.size > 8) {
                        HorizontalDivider(color = colors.glassBorderSubtle.copy(alpha = 0.4f))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { showAllBalanceHistory = !showAllBalanceHistory }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (showAllBalanceHistory) {
                                    if (isArabic) "عرض أحدث 8 فقط" else "Show Latest 8"
                                } else {
                                    if (isArabic) "عرض الكل (${newestHistoryFirst.size})" else "Show All (${newestHistoryFirst.size})"
                                },
                                color = colors.adaptiveCyan,
                                fontSize = typo.bodySm,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun ArchiveVaultCardSection() {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("permanent_alg_poste_archive_card"),
            backgroundColor = colors.glassCard,
            borderColor = colors.glassBorderSubtle,
            shape = RoundedCornerShape(dimens.cornerRadiusLg),
            cornerRadius = dimens.cornerRadiusLg,
            breathingGlow = false
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = dimens.cardPadding, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = colors.adaptiveCyan,
                            modifier = Modifier.size(dimens.iconSizeSm)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (isArabic) "الخزنة الدائمة للرسائل" else "Permanent SMS Vault",
                                    color = colors.textPrimary,
                                    fontSize = typo.titleSm,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(colors.adaptiveEmerald.copy(alpha = 0.14f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = colors.adaptiveEmerald,
                                            modifier = Modifier.size(9.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "${archivedSmsList.size}",
                                            color = colors.adaptiveEmerald,
                                            fontSize = typo.caption,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (isArabic) "محفوظة بأمان حتى لو حُذفت من الهاتف"
                                else "Safely kept even if deleted from phone",
                                color = colors.textMuted,
                                fontSize = typo.bodyXs,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.adaptiveCyan.copy(alpha = 0.15f))
                            .border(0.8.dp, colors.adaptiveCyan.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            .clickable(onClick = onReanalyzePermanentArchive)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("reanalyze_permanent_archive_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = null,
                                tint = colors.adaptiveCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isArabic) "تحليل" else "Re-study",
                                color = colors.adaptiveCyan,
                                fontSize = typo.bodyXs,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (archivedSmsList.isEmpty()) {
                    HorizontalDivider(color = colors.glassBorderSubtle.copy(alpha = 0.45f))
                    Text(
                        text = if (isArabic) "سيتم حفظ رسائل بريد الجزائر هنا تلقائياً عند فحصها."
                        else "Detected ALG Poste messages are securely archived here.",
                        color = colors.textMuted,
                        fontSize = typo.bodySm,
                        modifier = Modifier.padding(dimens.cardPadding)
                    )
                } else {
                    val visibleArchive = if (showAllPermanentArchive) archivedSmsList else archivedSmsList.take(8)
                    visibleArchive.forEach { entity ->
                        HorizontalDivider(
                            color = colors.glassBorderSubtle.copy(alpha = 0.4f),
                            thickness = 0.6.dp
                        )
                        SmsCleanArchiveRow(
                            item = entity,
                            isArabic = isArabic,
                            isStealth = isStealth,
                            currency = strings.currencyCode,
                            colors = colors
                        )
                    }
                    if (archivedSmsList.size > 8) {
                        HorizontalDivider(color = colors.glassBorderSubtle.copy(alpha = 0.4f))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { showAllPermanentArchive = !showAllPermanentArchive }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (showAllPermanentArchive) {
                                    if (isArabic) "عرض أحدث 8 فقط" else "Show Latest 8"
                                } else {
                                    if (isArabic) "عرض الكل (${archivedSmsList.size})" else "Show All (${archivedSmsList.size})"
                                },
                                color = colors.adaptiveCyan,
                                fontSize = typo.bodySm,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    fun androidx.compose.foundation.lazy.LazyListScope.renderActiveTabItems() {
        when (activeTab) {
            SmsWorkspaceTab.TAXES -> {
                item {
                    SmsAnnualTaxSummaryCard(
                        summary = annualTaxesSummary,
                        currencyCode = strings.currencyCode,
                        isStealth = isStealth,
                        isArabic = isArabic,
                        colors = colors
                    )
                }

                item {
                    AutoAddTaxesPreferenceCard(
                        enabled = userSettings.autoAddTaxesEnabled,
                        baselineMillis = userSettings.autoAddTaxesBaselineMillis,
                        isArabic = isArabic,
                        onToggle = onToggleAutoAddTaxes
                    )
                }

                if (detectedTaxes.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(2.dp))
                        SectionActionHeader(
                            title = if (isArabic) "الضرائب والاقتطاعات المرصودة (${detectedTaxes.size})"
                            else "Detected Fees & Taxes (${detectedTaxes.size})",
                            actionLabel = if (isArabic) "مسح الكل" else "Clear",
                            actionColor = colors.adaptiveAmber,
                            onActionClick = onClearAllTaxes
                        )
                    }

                    items(detectedTaxes, key = { "tax_${it.id}" }) { anomaly ->
                        SmsTaxFeeCompactCard(
                            anomaly = anomaly,
                            isArabic = isArabic,
                            isStealth = isStealth,
                            currency = strings.currencyCode,
                            colors = colors,
                            onRecordAsExpense = { onRecordTaxAsExpense(anomaly.id) },
                            onDismiss = { onDismissTaxAnomaly(anomaly.id) }
                        )
                    }
                } else {
                    item {
                        LiquidEmptyStateCard(
                            icon = Icons.Default.MarkEmailRead,
                            title = if (isArabic) "لا توجد ضرائب أو اقتطاعات مرصودة ✓" else "No Caught Taxes or Fees ✓",
                            description = if (isArabic) {
                                "أي اقتطاع ضريبي أو رسوم بنكية خفية منذ ${annualTaxesSummary.referenceStartDateLabel} ستُحسب تلقائياً في المجموع السنوي وتظهر هنا."
                            } else {
                                "Any hidden fees or bank taxes caught since ${annualTaxesSummary.referenceStartDateLabel} will be tallied above and listed here."
                            },
                            iconColor = colors.adaptiveAmber
                        )
                    }
                }
            }

            SmsWorkspaceTab.TRANSACTIONS -> {
                if (pendingSuggestions.isNotEmpty()) {
                    item {
                        SectionActionHeader(
                            title = if (isArabic) "معاملات بانتظار الإضافة (${pendingSuggestions.size})"
                            else "Pending SMS Transactions (${pendingSuggestions.size})",
                            actionLabel = if (isArabic) "تجاهل الكل" else "Clear All",
                            actionColor = colors.adaptiveRose,
                            onActionClick = onClearAllSuggestions
                        )
                    }

                    items(pendingSuggestions, key = { it.id }) { suggestion ->
                        SmsSuggestionCard(
                            suggestion = suggestion,
                            isArabic = isArabic,
                            onAccept = { chosenType, chosenCategory, chosenReason ->
                                onAcceptSuggestion(suggestion.id, chosenType, chosenCategory, chosenReason)
                            },
                            onDismiss = { onDismissSuggestion(suggestion.id) }
                        )
                    }
                }

                if (newestHistoryFirst.isNotEmpty() || pendingSuggestions.isEmpty()) {
                    item { TransactionsTimelineCardSection() }
                }
            }

            SmsWorkspaceTab.FAILED -> {
                item {
                    SmsFailedTransactionsSummaryCard(
                        failedEntries = failedTransactions,
                        conflictingMap = conflictingLedgerIdsByFailedId,
                        currencyCode = strings.currencyCode,
                        isStealth = isStealth,
                        isArabic = isArabic,
                        colors = colors
                    )
                }

                if (failedTransactions.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(2.dp))
                        SectionActionHeader(
                            title = if (isArabic) "التعاملات الفاشلة المرصودة (${failedTransactions.size})"
                            else "Detected Failed Operations (${failedTransactions.size})",
                            actionLabel = if (isArabic) "مسح الكل" else "Clear",
                            actionColor = colors.adaptiveRose,
                            onActionClick = onClearAllFailedTransactions
                        )
                    }

                    items(failedTransactions, key = { "failed_${it.id}" }) { entry ->
                        val conflictingCount = conflictingLedgerIdsByFailedId[entry.id]?.size ?: 0
                        SmsFailedTransactionCard(
                            entry = entry,
                            conflictingLedgerCount = conflictingCount,
                            isArabic = isArabic,
                            isStealth = isStealth,
                            currency = strings.currencyCode,
                            colors = colors,
                            onResolveConflicting = { onResolveFailedTransaction(entry.id) },
                            onDismiss = { onDismissFailedTransaction(entry.id) }
                        )
                    }
                } else {
                    item {
                        LiquidEmptyStateCard(
                            icon = Icons.Default.Replay,
                            title = if (isArabic) "لا توجد تعاملات فاشلة أو وهمية ✓"
                            else "No Failed or Ghost Transactions ✓",
                            description = if (isArabic) {
                                "عند خصم مبلغ لعملية لم تتم ثم عودته لاحقاً (صامتاً في الرسالة القادمة أو برسالة إلغاء)، سيتم رصده هنا تلقائياً واستبعاده لمنع أي تناقض في حساباتك."
                            } else {
                                "Whenever a failed debit is silently returned on a later SMS or explicitly refunded, it is caught here with balance proof and excluded from expenses/income."
                            },
                            iconColor = colors.adaptiveRose
                        )
                    }
                }
            }

            SmsWorkspaceTab.ARCHIVE -> {
                item { ArchiveVaultCardSection() }
                if (layoutInfo.columns < 2) {
                    item {
                        SmsManualTestAccordion(
                            latestBalance = effectiveLatestBalance,
                            manualSmsText = manualSmsText,
                            onManualSmsTextChange = { manualSmsText = it },
                            onAnalyzeManualSms = onAnalyzeManualSms,
                            isArabic = isArabic,
                            colors = colors
                        )
                    }
                }
            }
        }
    }

    if (layoutInfo.columns >= 2) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = dimens.screenPaddingH),
            horizontalArrangement = Arrangement.spacedBy(dimens.spacingLg)
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(0.92f)
                    .fillMaxHeight(),
                contentPadding = edgeFadeVerticalContentPadding(),
                verticalArrangement = Arrangement.spacedBy(dimens.spacingMd)
            ) {
                item {
                    Spacer(modifier = Modifier.height(dimens.spacingXs))
                    HeroControlSection()
                }
                item { SegmentedTabsSection() }
                item {
                    SmsManualTestAccordion(
                        latestBalance = effectiveLatestBalance,
                        manualSmsText = manualSmsText,
                        onManualSmsTextChange = { manualSmsText = it },
                        onAnalyzeManualSms = onAnalyzeManualSms,
                        isArabic = isArabic,
                        colors = colors
                    )
                }
                item { Spacer(modifier = Modifier.height(dimens.spacingXxl)) }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1.08f)
                    .fillMaxHeight(),
                contentPadding = edgeFadeVerticalContentPadding(),
                verticalArrangement = Arrangement.spacedBy(dimens.spacingMd)
            ) {
                item { Spacer(modifier = Modifier.height(dimens.spacingXs)) }
                renderActiveTabItems()
                item { Spacer(modifier = Modifier.height(dimens.spacingXxl)) }
            }
        }
    } else {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = dimens.screenPaddingH),
            contentPadding = edgeFadeVerticalContentPadding(),
            verticalArrangement = Arrangement.spacedBy(dimens.spacingMd)
        ) {
            item {
                Spacer(modifier = Modifier.height(dimens.spacingXs))
                HeroControlSection()
            }
            item { SegmentedTabsSection() }
            renderActiveTabItems()
            item { Spacer(modifier = Modifier.height(dimens.spacingXxl)) }
        }
    }

    pendingBalanceLogAddTarget?.let { (targetSnap, targetEffectiveDelta) ->
        AddTransactionFromBalanceLogDialog(
            snapshot = targetSnap,
            effectiveDelta = targetEffectiveDelta,
            currency = strings.currencyCode,
            isArabic = isArabic,
            isStealth = isStealth,
            onDismiss = { pendingBalanceLogAddTarget = null },
            onConfirm = { overrideType, customCategory, customReasonOrSource ->
                onAddTransactionFromBalanceLog(
                    targetSnap,
                    targetEffectiveDelta,
                    overrideType,
                    customCategory,
                    customReasonOrSource
                )
                pendingBalanceLogAddTarget = null
            }
        )
    }
}
