package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.VaultDisplayStateStore
import com.example.market.SquareMarketCatalog
import com.example.market.SquareMarketCodec
import com.example.market.SquareMarketSnapshot
import com.example.ui.components.AuraCompactPeekingStrip
import com.example.ui.components.AuraHubTopAction
import com.example.ui.components.AuraStackedHeroPagerDeck
import com.example.ui.components.AuraUnifiedHeroMetricDisplay
import com.example.ui.components.AuraUnifiedHubScaffold
import com.example.ui.components.AuraUnifiedHubTopBar
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.SquareCategoryTabStrip
import com.example.ui.components.SquareExchangeTickerRow
import com.example.ui.components.SquareGoldAccent
import com.example.ui.components.SquarePrimaryTab
import com.example.ui.components.SquareQuickConverterCard
import com.example.ui.components.SquareSortColumn
import com.example.ui.components.SquareSortDirection
import com.example.ui.components.SquareSyncIntervalSettingsDialog
import com.example.ui.components.SquareTableHeaderRow
import com.example.ui.components.SquareTickerRowModel
import com.example.ui.components.SquareTopAnchoredPullToRefresh
import com.example.ui.components.SquareVenueFilter
import com.example.ui.components.SquareVenueSubFilterStrip
import com.example.ui.components.buildSquareTickerRows
import com.example.ui.components.hubDisplayFont
import com.example.ui.components.rememberCardHubPalette
import com.example.ui.components.sortSquareTickerRows
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveLayoutInfo
import com.example.ui.theme.LocalAdaptiveTypography
import com.example.ui.theme.adaptiveContentWidth
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private data class SquareHeroSlide(
    val id: String,
    val code: String,
    val title: String,
    val mainPriceDzd: Double,
    val buyPriceDzd: Double,
    val sellPriceDzd: Double,
    val bankRateDzd: Double,
    val unitSuffix: String,
    val accentColor: Color,
    val isGold: Boolean,
    val goldKarat: Int = 24,
    val isUsedGold: Boolean = false
)

@Composable
fun SquareScreen(
    snapshot: SquareMarketSnapshot?,
    lastSyncMillis: Long,
    syncIntervalMinutes: Int = 60,
    pinnedIdsJson: String = SquareMarketCodec.DEFAULT_PINNED_JSON,
    enabledSourceIdsJson: String = "",
    isRefreshing: Boolean,
    errorMessage: String?,
    onRefresh: (force: Boolean) -> Unit,
    onUpdateSyncIntervalMinutes: (Int) -> Unit = {},
    onUpdateEnabledSourceIds: (Set<String>) -> Unit = {},
    onTogglePin: (String) -> Unit = {},
    userAvatarUrl: String? = null,
    userDisplayName: String = "V",
    hasAppUpdateAvailable: Boolean = false,
    onOpenDrawer: () -> Unit = {},
    onOpenUpdateDialog: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = AppStrings.current
    val colors = LiquidGlassTheme.colors
    val isArabic = strings is ArabicStrings
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current
    val layoutInfo = LocalAdaptiveLayoutInfo.current

    val powerSaving = com.example.ui.theme.LocalPowerSavingMode.current

    var showSyncSettingsDialog by remember { mutableStateOf(false) }

    // Initial check & continuous configurable auto-refresh timer while viewing Square
    LaunchedEffect(Unit) {
        onRefresh(false)
    }

    LaunchedEffect(lastSyncMillis, syncIntervalMinutes, powerSaving) {
        if (syncIntervalMinutes <= 0 || powerSaving) return@LaunchedEffect
        val intervalMillis = syncIntervalMinutes.toLong() * 60_000L
        while (isActive) {
            val now = System.currentTimeMillis()
            val waitMillis = if (lastSyncMillis <= 0L) {
                intervalMillis
            } else {
                val elapsed = now - lastSyncMillis
                if (elapsed >= intervalMillis) 1_000L
                else (intervalMillis - elapsed).coerceAtLeast(1_000L)
            }
            delay(waitMillis)
            onRefresh(false)
        }
    }

    val context = LocalContext.current
    val realmKey = LocalVaultRealmKey.current
    var primaryTab by remember(realmKey) {
        mutableStateOf(VaultDisplayStateStore.resolveEnum(VaultDisplayStateStore.getSquarePrimaryTab(context, realmKey), SquarePrimaryTab.ALL))
    }
    var venueFilter by remember(realmKey) {
        mutableStateOf(VaultDisplayStateStore.resolveEnum(VaultDisplayStateStore.getSquareVenueFilter(context, realmKey), SquareVenueFilter.ALL))
    }
    var sortColumn by remember(realmKey) {
        mutableStateOf(VaultDisplayStateStore.resolveEnum(VaultDisplayStateStore.getSquareSortColumn(context, realmKey), SquareSortColumn.DEFAULT))
    }
    var sortDirection by remember(realmKey) {
        mutableStateOf(VaultDisplayStateStore.resolveEnum(VaultDisplayStateStore.getSquareSortDirection(context, realmKey), SquareSortDirection.NONE))
    }
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var expandedRowId by remember(realmKey) {
        mutableStateOf(VaultDisplayStateStore.getSquareExpandedRowId(context, realmKey))
    }

    // Converter state
    var converterIsGold by remember(realmKey) {
        mutableStateOf(VaultDisplayStateStore.getSquareConverterIsGold(context, realmKey))
    }
    var converterUsedGold by remember(realmKey) {
        mutableStateOf(VaultDisplayStateStore.getSquareConverterUsedGold(context, realmKey))
    }
    var converterInput by remember(realmKey) {
        mutableStateOf(VaultDisplayStateStore.getSquareConverterInput(context, realmKey))
    }
    var selectedKarat by remember(realmKey) {
        mutableIntStateOf(VaultDisplayStateStore.getSquareSelectedKarat(context, realmKey))
    }
    var selectedCurrencyCode by remember(realmKey) {
        mutableStateOf(VaultDisplayStateStore.getSquareSelectedCurrencyCode(context, realmKey))
    }

    LaunchedEffect(realmKey, primaryTab) {
        if (realmKey.isNotEmpty()) VaultDisplayStateStore.setSquarePrimaryTab(context, realmKey, primaryTab.name)
    }
    LaunchedEffect(realmKey, venueFilter) {
        if (realmKey.isNotEmpty()) VaultDisplayStateStore.setSquareVenueFilter(context, realmKey, venueFilter.name)
    }
    LaunchedEffect(realmKey, sortColumn) {
        if (realmKey.isNotEmpty()) VaultDisplayStateStore.setSquareSortColumn(context, realmKey, sortColumn.name)
    }
    LaunchedEffect(realmKey, sortDirection) {
        if (realmKey.isNotEmpty()) VaultDisplayStateStore.setSquareSortDirection(context, realmKey, sortDirection.name)
    }
    LaunchedEffect(realmKey, expandedRowId) {
        if (realmKey.isNotEmpty()) VaultDisplayStateStore.setSquareExpandedRowId(context, realmKey, expandedRowId)
    }
    LaunchedEffect(realmKey, converterIsGold) {
        if (realmKey.isNotEmpty()) VaultDisplayStateStore.setSquareConverterIsGold(context, realmKey, converterIsGold)
    }
    LaunchedEffect(realmKey, converterUsedGold) {
        if (realmKey.isNotEmpty()) VaultDisplayStateStore.setSquareConverterUsedGold(context, realmKey, converterUsedGold)
    }
    LaunchedEffect(realmKey, converterInput) {
        if (realmKey.isNotEmpty()) VaultDisplayStateStore.setSquareConverterInput(context, realmKey, converterInput)
    }
    LaunchedEffect(realmKey, selectedKarat) {
        if (realmKey.isNotEmpty()) VaultDisplayStateStore.setSquareSelectedKarat(context, realmKey, selectedKarat)
    }
    LaunchedEffect(realmKey, selectedCurrencyCode) {
        if (realmKey.isNotEmpty()) VaultDisplayStateStore.setSquareSelectedCurrencyCode(context, realmKey, selectedCurrencyCode)
    }

    val pinnedIds = remember(pinnedIdsJson) {
        SquareMarketCodec.parsePinnedIds(pinnedIdsJson)
    }
    val enabledSourceIds = remember(enabledSourceIdsJson) {
        SquareMarketCodec.parseEnabledSourceIds(enabledSourceIdsJson)
    }

    val effectiveLastSync = remember(lastSyncMillis, snapshot) {
        maxOf(lastSyncMillis, snapshot?.updatedAtMillis ?: 0L)
    }
    val lastSyncLabel = remember(effectiveLastSync, isArabic) {
        if (effectiveLastSync > 0L) {
            isolateLtr(
                SimpleDateFormat("dd/MM • HH:mm", if (isArabic) Locale.forLanguageTag("ar") else Locale.US)
                    .format(Date(effectiveLastSync))
            )
        } else {
            if (isArabic) "بانتظار أول مزامنة" else "Pending initial sync"
        }
    }

    val effectiveTabForTable = if (layoutInfo.columns >= 2 && primaryTab == SquarePrimaryTab.CALC) {
        SquarePrimaryTab.ALL
    } else {
        primaryTab
    }

    val tickerRows = remember(snapshot, effectiveTabForTable, venueFilter, pinnedIds, searchQuery, sortColumn, sortDirection) {
        if (snapshot == null || effectiveTabForTable == SquarePrimaryTab.CALC) {
            emptyList()
        } else {
            val base = buildSquareTickerRows(
                snapshot = snapshot,
                primaryTab = effectiveTabForTable,
                venueFilter = venueFilter,
                pinnedIds = pinnedIds,
                searchQuery = searchQuery
            )
            sortSquareTickerRows(
                rows = base,
                sortColumn = sortColumn,
                sortDirection = sortDirection,
                pinnedIds = pinnedIds
            )
        }
    }

    val onToggleSortColumn: (SquareSortColumn) -> Unit = { clickedCol ->
        if (sortColumn != clickedCol) {
            sortColumn = clickedCol
            sortDirection = if (clickedCol == SquareSortColumn.NAME) {
                SquareSortDirection.ASC
            } else {
                SquareSortDirection.DESC
            }
        } else {
            when (sortDirection) {
                SquareSortDirection.DESC -> sortDirection = SquareSortDirection.ASC
                SquareSortDirection.ASC -> {
                    sortColumn = SquareSortColumn.DEFAULT
                    sortDirection = SquareSortDirection.NONE
                }
                SquareSortDirection.NONE -> sortDirection = SquareSortDirection.DESC
            }
        }
    }

    @Composable
    fun InlineSyncErrorNotice() {
        if (errorMessage != null && snapshot != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = colors.adaptiveAmber,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = errorMessage,
                    color = colors.adaptiveAmber,
                    fontSize = typo.bodyXs
                )
            }
        }
    }

    @Composable
    fun ConverterSection() {
        if (snapshot == null) return
        SquareQuickConverterCard(
            snapshot = snapshot,
            isGoldMode = converterIsGold,
            onModeChange = { converterIsGold = it },
            isUsedGold = converterUsedGold,
            onUsedGoldChange = { converterUsedGold = it },
            amountInput = converterInput,
            onAmountChange = { converterInput = it },
            selectedKarat = selectedKarat,
            onSelectKarat = { selectedKarat = it },
            selectedCurrencyCode = selectedCurrencyCode,
            onSelectCurrency = { selectedCurrencyCode = it },
            isArabic = isArabic,
            colors = colors
        )
    }

    @Composable
    fun TickerSheetSection() {
        if (tickerRows.isEmpty()) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = colors.glassCard,
                shape = RoundedCornerShape(dimens.cornerRadiusLg),
                cornerRadius = dimens.cornerRadiusLg
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(dimens.cardPaddingLarge),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.SearchOff,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(dimens.iconSizeXl)
                    )
                    Spacer(modifier = Modifier.height(dimens.spacingSm))
                    Text(
                        text = if (effectiveTabForTable == SquarePrimaryTab.FAVORITES) {
                            if (isArabic) "لا توجد عناصر مثبتة في المفضلة بعد — اضغط على أي سطر لتثبيته" else "No favorites pinned yet — tap any row to pin"
                        } else {
                            if (isArabic) "لا توجد نتائج مطابقة للبحث" else "No matching gold or currency tickers"
                        },
                        color = colors.textSecondary,
                        fontSize = typo.body,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = colors.glassCard,
                borderColor = colors.glassBorderSubtle,
                shape = RoundedCornerShape(dimens.cornerRadiusLg),
                cornerRadius = dimens.cornerRadiusLg,
                breathingGlow = false
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    tickerRows.forEachIndexed { index, row ->
                        SquareExchangeTickerRow(
                            row = row,
                            venueFilter = venueFilter,
                            isPinned = row.id in pinnedIds,
                            isExpanded = expandedRowId == row.id,
                            isArabic = isArabic,
                            colors = colors,
                            onRowClick = {
                                expandedRowId = if (expandedRowId == row.id) null else row.id
                            },
                            onTogglePin = { onTogglePin(row.id) },
                            onOpenInCalculator = {
                                when (row) {
                                    is SquareTickerRowModel.SpotGold -> {
                                        converterIsGold = true
                                        converterUsedGold = false
                                        selectedKarat = 24
                                    }
                                    is SquareTickerRowModel.GoldKarat -> {
                                        converterIsGold = true
                                        converterUsedGold = row.item.isUsed
                                        selectedKarat = row.item.karat
                                    }
                                    is SquareTickerRowModel.CurrencyFx -> {
                                        converterIsGold = false
                                        selectedCurrencyCode = row.rate.code
                                    }
                                }
                                if (layoutInfo.columns < 2) {
                                    primaryTab = SquarePrimaryTab.CALC
                                }
                            }
                        )
                        if (index < tickerRows.lastIndex) {
                            HorizontalDivider(
                                color = colors.glassBorderSubtle.copy(alpha = 0.42f),
                                thickness = 0.6.dp,
                                modifier = Modifier.padding(horizontal = dimens.cardPaddingSmall)
                            )
                        }
                    }
                }
            }
        }
    }

    val font = hubDisplayFont(isArabic)
    val scope = rememberCoroutineScope()
    val statusBarTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val heroSlides = remember(snapshot, isArabic) {
        if (snapshot == null) {
            emptyList()
        } else {
            buildList {
                val fxPriority = listOf("EUR", "USD", "GBP", "CAD")
                fxPriority.forEach { code ->
                    snapshot.currencies.find { it.code.equals(code, ignoreCase = true) }?.let { rate ->
                        val mainRate = if (rate.parallelSellDzd > 0.0) rate.parallelSellDzd else rate.bankRateDzd
                        val accent = when (rate.code.uppercase()) {
                            "EUR" -> Color(0xFF60A5FA)
                            "USD" -> Color(0xFF34D399)
                            "GBP" -> Color(0xFFA78BFA)
                            else -> Color(0xFF38BDF8)
                        }
                        add(
                            SquareHeroSlide(
                                id = "fx_${rate.code}",
                                code = "${rate.flag} ${rate.code}".trim(),
                                title = if (isArabic) rate.nameAr else rate.nameEn,
                                mainPriceDzd = mainRate,
                                buyPriceDzd = rate.parallelBuyDzd,
                                sellPriceDzd = rate.parallelSellDzd,
                                bankRateDzd = rate.bankRateDzd,
                                unitSuffix = "DZD",
                                accentColor = accent,
                                isGold = false
                            )
                        )
                    }
                }
                listOf(24, 18).forEach { karat ->
                    snapshot.goldKarats.find { it.karat == karat }?.let { g ->
                        add(
                            SquareHeroSlide(
                                id = "gold_$karat",
                                code = "${karat}K",
                                title = if (isArabic) g.titleAr else g.titleEn,
                                mainPriceDzd = g.pricePerGramDzdParallel,
                                buyPriceDzd = g.pricePerGramDzdParallel,
                                sellPriceDzd = g.pricePerGramDzdParallel,
                                bankRateDzd = g.pricePerGramDzdBank,
                                unitSuffix = "DZD/g",
                                accentColor = SquareGoldAccent,
                                isGold = true,
                                goldKarat = karat,
                                isUsedGold = false
                            )
                        )
                    }
                }
            }
        }
    }

    val heroSlideIds = remember(heroSlides) { heroSlides.map { it.id } }
    val initialHeroPage = remember(realmKey, heroSlideIds) {
        if (realmKey.isNotEmpty() && heroSlideIds.isNotEmpty()) {
            VaultDisplayStateStore.resolveStickyWindowIndex(
                itemIds = heroSlideIds,
                savedItemId = VaultDisplayStateStore.getSquareHeroSlideId(context, realmKey),
                savedIndex = VaultDisplayStateStore.getSquareHeroPageIndex(context, realmKey)
            )
        } else 0
    }
    val heroPagerState = key(realmKey) {
        rememberPagerState(
            initialPage = initialHeroPage,
            pageCount = { heroSlides.size.coerceAtLeast(1) }
        )
    }
    var restoredHeroToken by remember { mutableStateOf<Pair<String, List<String>>?>(null) }
    LaunchedEffect(realmKey, heroSlideIds) {
        if (heroSlideIds.isEmpty()) {
            restoredHeroToken = null
            return@LaunchedEffect
        }
        val target = if (realmKey.isNotEmpty()) {
            VaultDisplayStateStore.resolveStickyWindowIndex(
                itemIds = heroSlideIds,
                savedItemId = VaultDisplayStateStore.getSquareHeroSlideId(context, realmKey),
                savedIndex = VaultDisplayStateStore.getSquareHeroPageIndex(context, realmKey)
            )
        } else 0
        if (heroPagerState.currentPage != target) {
            heroPagerState.scrollToPage(target)
        }
        restoredHeroToken = realmKey to heroSlideIds
    }
    LaunchedEffect(realmKey, heroSlideIds, restoredHeroToken) {
        if (realmKey.isEmpty() || heroSlideIds.size <= 1 || restoredHeroToken != (realmKey to heroSlideIds)) {
            return@LaunchedEffect
        }
        snapshotFlow { heroPagerState.currentPage.coerceIn(0, heroSlideIds.lastIndex) }
            .distinctUntilChanged()
            .collect { page ->
                VaultDisplayStateStore.setSquareHeroPageIndex(context, realmKey, page)
                VaultDisplayStateStore.setSquareHeroSlideId(context, realmKey, heroSlideIds[page])
            }
    }

    fun formatCompactPrice(amount: Double): String {
        val symbols = DecimalFormatSymbols(Locale.US).apply { groupingSeparator = ',' }
        return if (amount >= 1000.0) {
            DecimalFormat("#,##0", symbols).format(amount.roundToInt())
        } else {
            DecimalFormat("#,##0.00", symbols).format(amount)
        }
    }

    SquareTopAnchoredPullToRefresh(
        isRefreshing = isRefreshing,
        isArabic = isArabic,
        onRefresh = { onRefresh(true) },
        onOpenSyncSettings = { showSyncSettingsDialog = true },
        modifier = modifier,
        topAnchorPadding = statusBarTopPadding,
        contentTopOffset = 0.dp,
        showIdleHint = false
    ) {
        AuraUnifiedHubScaffold(
            backdropInvalidationKey = listOf(
                heroPagerState.currentPage,
                primaryTab,
                venueFilter,
                snapshot?.updatedAtMillis ?: 0L,
                isRefreshing
            ),
            topBar = {
                val actions = buildList {
                    if (hasAppUpdateAvailable) {
                        add(
                            AuraHubTopAction(
                                icon = Icons.Default.SystemUpdate,
                                contentDescription = if (isArabic) "تحديث متاح" else "Update available",
                                hasBadgeDot = true,
                                testTag = "square_top_update_btn",
                                onClick = onOpenUpdateDialog
                            )
                        )
                    }
                    add(
                        AuraHubTopAction(
                            icon = Icons.Default.Tune,
                            contentDescription = if (isArabic) "إعدادات المزامنة والمصادر" else "Sync & source settings",
                            testTag = "square_top_sync_settings_btn",
                            onClick = { showSyncSettingsDialog = true }
                        )
                    )
                }
                AuraUnifiedHubTopBar(
                    title = if (isArabic) "السكوار" else "Square",
                    avatarUrl = userAvatarUrl,
                    displayName = userDisplayName,
                    isArabic = isArabic,
                    actions = actions,
                    onAvatarClick = onOpenDrawer
                )
            },
            heroMetric = { collapseFraction ->
                val activeSlide = heroSlides.getOrNull(
                    heroPagerState.currentPage.coerceIn(0, (heroSlides.size - 1).coerceAtLeast(0))
                )
                if (activeSlide == null) {
                    AuraUnifiedHeroMetricDisplay(
                        topLabel = if (isArabic) "السكوار المباشر" else "Live Square Market",
                        primaryValue = "—",
                        unitSuffix = "DZD",
                        isArabic = isArabic,
                        collapseFraction = collapseFraction,
                        statusPillText = if (isRefreshing) {
                            if (isArabic) "جاري جلب الأسعار..." else "Syncing live rates..."
                        } else {
                            lastSyncLabel
                        },
                        statusPillIcon = Icons.Default.Refresh,
                        onStatusPillClick = { onRefresh(true) }
                    )
                } else {
                    val intVal = activeSlide.mainPriceDzd.toLong()
                    val decVal = ((abs(activeSlide.mainPriceDzd) - abs(intVal).toDouble()) * 100.0)
                        .roundToInt().coerceIn(0, 99)
                    val formattedInt = remember(intVal) {
                        val symbols = DecimalFormatSymbols(Locale.US).apply { groupingSeparator = ',' }
                        DecimalFormat("#,##0", symbols).format(intVal)
                    }
                    val formattedDec = if (activeSlide.mainPriceDzd < 1000.0 && decVal > 0) {
                        String.format(Locale.US, ".%02d", decVal)
                    } else ""

                    AuraUnifiedHeroMetricDisplay(
                        topLabel = if (isArabic) {
                            "${activeSlide.title} (${activeSlide.code}) • السكوار"
                        } else {
                            "${activeSlide.title} (${activeSlide.code}) • Square"
                        },
                        primaryValue = formattedInt,
                        decimalSuffix = formattedDec,
                        unitSuffix = activeSlide.unitSuffix,
                        isArabic = isArabic,
                        collapseFraction = collapseFraction,
                        statusPillText = if (isRefreshing) {
                            if (isArabic) "جاري تحديث الأسعار..." else "Refreshing rates..."
                        } else {
                            if (isArabic) "آخر مزامنة: $lastSyncLabel" else "Last sync: $lastSyncLabel"
                        },
                        statusPillIcon = Icons.Default.Tune,
                        statusPillTint = activeSlide.accentColor,
                        onStatusPillClick = { showSyncSettingsDialog = true },
                        onSwipeStep = if (heroSlides.size > 1) { step ->
                            val next = (heroPagerState.currentPage + step).coerceIn(0, heroSlides.lastIndex)
                            if (next != heroPagerState.currentPage) {
                                if (realmKey.isNotEmpty()) {
                                    VaultDisplayStateStore.setSquareHeroPageIndex(context, realmKey, next)
                                    VaultDisplayStateStore.setSquareHeroSlideId(context, realmKey, heroSlideIds[next])
                                }
                                scope.launch { heroPagerState.animateScrollToPage(next) }
                            }
                        } else null
                    )
                }
            },
            overlappingDeck = {
                AuraStackedHeroPagerDeck(
                    pagerState = heroPagerState,
                    cardAccentForPage = { page ->
                        heroSlides.getOrNull(page)?.accentColor ?: Color(0xFF8368FC)
                    },
                    onPageClick = { page ->
                        heroSlides.getOrNull(page)?.let { slide ->
                            if (slide.isGold) {
                                converterIsGold = true
                                converterUsedGold = slide.isUsedGold
                                selectedKarat = slide.goldKarat
                            } else {
                                converterIsGold = false
                                selectedCurrencyCode = slide.id.removePrefix("fx_")
                            }
                            if (layoutInfo.columns < 2) {
                                primaryTab = SquarePrimaryTab.CALC
                            }
                        } ?: onRefresh(true)
                    }
                ) { page ->
                    val slide = heroSlides.getOrNull(page)
                    if (slide == null) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isArabic) "سوق السكوار والذهب" else "Live Square & Gold",
                                color = Color.White,
                                fontFamily = font,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isRefreshing) {
                                    if (isArabic) "جاري مزامنة أحدث الأسعار..." else "Syncing live market rates..."
                                } else {
                                    if (isArabic) "اضغط للمزامنة وعرض الأسعار" else "Tap to sync market rates"
                                },
                                color = Color.White.copy(alpha = 0.82f),
                                fontFamily = font,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${slide.code} • ${slide.title}",
                                    color = Color.White,
                                    fontFamily = font,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Calculate,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = if (isArabic) "الحاسبة" else "Convert",
                                            color = Color.White,
                                            fontFamily = font,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = if (slide.isGold) {
                                            if (isArabic) "سوق السكوار" else "Parallel"
                                        } else {
                                            if (isArabic) "شراء" else "Buy"
                                        },
                                        color = Color.White.copy(alpha = 0.74f),
                                        fontFamily = font,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = "${formatCompactPrice(slide.buyPriceDzd)} DZD",
                                            color = Color(0xFF6EE7B7),
                                            fontFamily = font,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            style = TextStyle(fontFeatureSettings = "tnum")
                                        )
                                    }
                                }

                                if (!slide.isGold) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = if (isArabic) "بيع" else "Sell",
                                            color = Color.White.copy(alpha = 0.74f),
                                            fontFamily = font,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = "${formatCompactPrice(slide.sellPriceDzd)} DZD",
                                                color = Color.White,
                                                fontFamily = font,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                style = TextStyle(fontFeatureSettings = "tnum")
                                            )
                                        }
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (isArabic) "الرسمي (البنك)" else "Official",
                                        color = Color.White.copy(alpha = 0.74f),
                                        fontFamily = font,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = "${formatCompactPrice(slide.bankRateDzd)} DZD",
                                            color = Color.White.copy(alpha = 0.90f),
                                            fontFamily = font,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            style = TextStyle(fontFeatureSettings = "tnum")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            peekingStrip = heroSlides.getOrNull(
                heroPagerState.currentPage.coerceIn(0, (heroSlides.size - 1).coerceAtLeast(0))
            )?.let { slide ->
                {
                    AuraCompactPeekingStrip(
                        leadingLabel = "${slide.code} • ${slide.title}",
                        trailingLabel = isolateLtr("${formatCompactPrice(slide.mainPriceDzd)} ${slide.unitSuffix}"),
                        gradientColors = listOf(Color(0xFF4B21EA), Color(0xFF7B4DFF)),
                        isArabic = isArabic,
                        onClick = { showSyncSettingsDialog = true }
                    )
                }
            }
        ) { sheetTopPadding, sheetBottomPadding ->
            if (snapshot == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = dimens.contentMaxWidth),
                        contentPadding = PaddingValues(top = sheetTopPadding, bottom = sheetBottomPadding),
                        verticalArrangement = Arrangement.spacedBy(dimens.spacingMd)
                    ) {
                        item {
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                backgroundColor = colors.glassCard,
                                shape = RoundedCornerShape(dimens.cornerRadiusLg),
                                cornerRadius = dimens.cornerRadiusLg
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(dimens.cardPaddingLarge),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = if (isRefreshing) Icons.Default.AutoGraph else Icons.Default.WarningAmber,
                                        contentDescription = null,
                                        tint = if (isRefreshing && colors.isDark) SquareGoldAccent else colors.adaptiveAmber,
                                        modifier = Modifier.size(dimens.iconSizeXl)
                                    )
                                    Spacer(modifier = Modifier.height(dimens.spacingSm))
                                    Text(
                                        text = when {
                                            isRefreshing -> if (isArabic) "جاري جلب أسعار الذهب والعملات المباشرة..." else "Fetching live gold & FX market rates..."
                                            errorMessage != null -> errorMessage
                                            else -> if (isArabic) "لا توجد بيانات سوق مخزنة بعد" else "No market data cached yet"
                                        },
                                        color = colors.textPrimary,
                                        fontSize = typo.bodyLg,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(dimens.spacingMd))
                                    GlassButton(
                                        text = if (isArabic) "إعادة المحاولة" else "Retry Sync",
                                        onClick = { onRefresh(true) },
                                        modifier = Modifier.testTag("square_retry_button")
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (layoutInfo.columns >= 2) {
                // Adaptive 2-column Tablet Layout: Live Market Table + Always-Docked Converter
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .adaptiveContentWidth(dimens.contentMaxWidth)
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(dimens.spacingLg)
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1.22f)
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(top = sheetTopPadding, bottom = sheetBottomPadding),
                        verticalArrangement = Arrangement.spacedBy(dimens.spacingSm)
                    ) {
                        item {
                            InlineSyncErrorNotice()
                            SquareCategoryTabStrip(
                                selectedTab = primaryTab,
                                favoritesCount = pinnedIds.size,
                                onSelectTab = { nextTab ->
                                    primaryTab = nextTab
                                    expandedRowId = null
                                },
                                isArabic = isArabic,
                                colors = colors
                            )
                        }

                        item {
                            SquareVenueSubFilterStrip(
                                selectedVenue = venueFilter,
                                onSelectVenue = { venueFilter = it },
                                searchExpanded = searchExpanded,
                                onToggleSearch = {
                                    searchExpanded = !searchExpanded
                                    if (!searchExpanded) searchQuery = ""
                                },
                                searchQuery = searchQuery,
                                onSearchQueryChange = { searchQuery = it },
                                isArabic = isArabic,
                                colors = colors
                            )
                        }

                        item {
                            SquareTableHeaderRow(
                                sortColumn = sortColumn,
                                sortDirection = sortDirection,
                                selectedVenue = venueFilter,
                                onToggleSort = onToggleSortColumn,
                                isArabic = isArabic,
                                colors = colors
                            )
                        }

                        item { TickerSheetSection() }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(0.78f)
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(top = sheetTopPadding, bottom = sheetBottomPadding),
                        verticalArrangement = Arrangement.spacedBy(dimens.spacingMd)
                    ) {
                        item { ConverterSection() }
                    }
                }
            } else {
                // Single-column smooth vertical flow for Phones
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .adaptiveContentWidth(dimens.contentMaxWidth),
                    contentPadding = PaddingValues(
                        start = 18.dp,
                        end = 18.dp,
                        top = sheetTopPadding,
                        bottom = sheetBottomPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(dimens.spacingSm)
                ) {
                    item {
                        InlineSyncErrorNotice()
                        SquareCategoryTabStrip(
                            selectedTab = primaryTab,
                            favoritesCount = pinnedIds.size,
                            onSelectTab = { nextTab ->
                                primaryTab = nextTab
                                expandedRowId = null
                            },
                            isArabic = isArabic,
                            colors = colors
                        )
                    }

                    if (primaryTab == SquarePrimaryTab.CALC) {
                        item { ConverterSection() }
                    } else {
                        item {
                            SquareVenueSubFilterStrip(
                                selectedVenue = venueFilter,
                                onSelectVenue = { venueFilter = it },
                                searchExpanded = searchExpanded,
                                onToggleSearch = {
                                    searchExpanded = !searchExpanded
                                    if (!searchExpanded) searchQuery = ""
                                },
                                searchQuery = searchQuery,
                                onSearchQueryChange = { searchQuery = it },
                                isArabic = isArabic,
                                colors = colors
                            )
                        }

                        item {
                            SquareTableHeaderRow(
                                sortColumn = sortColumn,
                                sortDirection = sortDirection,
                                selectedVenue = venueFilter,
                                onToggleSort = onToggleSortColumn,
                                isArabic = isArabic,
                                colors = colors
                            )
                        }

                        item { TickerSheetSection() }
                    }
                }
            }
        }
    }

    if (showSyncSettingsDialog) {
        SquareSyncIntervalSettingsDialog(
            currentIntervalMinutes = syncIntervalMinutes,
            initialSelectedSourceIds = enabledSourceIds,
            lastSyncLabel = lastSyncLabel,
            isArabic = isArabic,
            onSaveInterval = onUpdateSyncIntervalMinutes,
            onSaveSelectedSourceIds = onUpdateEnabledSourceIds,
            onSyncNow = { onRefresh(true) },
            onDismiss = { showSyncSettingsDialog = false }
        )
    }
}
