package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.example.crypto.BinanceCryptoCatalog
import com.example.crypto.CRYPTO_PRICE_REFRESH_INTERVAL_MILLIS
import com.example.crypto.CryptoAssetSpec
import com.example.crypto.CryptoHoldingEntry
import com.example.crypto.CryptoMarketPriceEntry
import com.example.data.UserSettings
import com.example.ui.components.edgeFadeVerticalContentPadding
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.LocalStealthMode
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveLayoutInfo
import com.example.ui.theme.LocalAdaptiveTypography
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BinanceWalletScreen(
    userSettings: UserSettings,
    holdings: List<CryptoHoldingEntry>,
    prices: Map<String, CryptoMarketPriceEntry>,
    isRefreshingPrices: Boolean,
    priceError: String?,
    onBackClick: () -> Unit,
    onRefreshPrices: (force: Boolean) -> Unit,
    onSaveHolding: (holdingId: String?, symbol: String, quantity: Double, note: String) -> Unit,
    onRemoveHolding: (holdingId: String) -> Unit,
    onConvertHoldingToUsdt: (holdingId: String, convertQuantity: Double, targetSymbol: String) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    BackHandler { onBackClick() }

    val strings = AppStrings.current
    val colors = LiquidGlassTheme.colors
    val isArabic = strings is ArabicStrings
    val isStealth = LocalStealthMode.current
    val layoutInfo = LocalAdaptiveLayoutInfo.current
    var deletingHolding by remember { mutableStateOf<CryptoHoldingEntry?>(null) }
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current

    val binanceGold = Color(0xFFF0B90B)
    val binanceBrightGold = Color(0xFFFCD535)
    val goldAccent = if (colors.isDark) binanceGold else colors.adaptiveAmber

    // Auto-check hourly price freshness on entering the Binance card
    LaunchedEffect(Unit) {
        onRefreshPrices(false)
    }

    var dialogTarget by remember { mutableStateOf<CryptoDialogTarget?>(null) }
    var convertTarget by remember { mutableStateOf<CryptoHoldingEntry?>(null) }
    var refreshSpins by remember { mutableIntStateOf(0) }
    val spinAngle by animateFloatAsState(
        targetValue = refreshSpins * 360f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "binance_price_refresh_spin"
    )

    val symbolCounts = remember(holdings) {
        holdings.groupingBy { it.symbol.uppercase(Locale.US) }.eachCount()
    }
    val holdingPositionsById = remember(holdings) {
        val counters = HashMap<String, Int>()
        val result = HashMap<String, Int>(holdings.size)
        for (item in holdings) {
            val sym = item.symbol.uppercase(Locale.US)
            val next = (counters[sym] ?: 0) + 1
            counters[sym] = next
            result[item.id] = next
        }
        result
    }

    val totalPortfolioUsd = remember(holdings, prices) {
        BinanceCryptoCatalog.calculatePortfolioTotalUsd(holdings, prices)
    }

    val lastSyncFormatted = remember(userSettings.binanceLastPriceSyncMillis, isArabic) {
        if (userSettings.binanceLastPriceSyncMillis > 0L) {
            isolateLtr(
                SimpleDateFormat("dd/MM • HH:mm", if (isArabic) Locale.forLanguageTag("ar") else Locale.US)
                    .format(Date(userSettings.binanceLastPriceSyncMillis))
            )
        } else {
            if (isArabic) "لم يتم التحديث بعد" else "Not synced yet"
        }
    }

    val nextSyncRemainingMins = remember(userSettings.binanceLastPriceSyncMillis, prices) {
        if (userSettings.binanceLastPriceSyncMillis <= 0L) 0L
        else {
            val remaining = (userSettings.binanceLastPriceSyncMillis + CRYPTO_PRICE_REFRESH_INTERVAL_MILLIS) -
                System.currentTimeMillis()
            (remaining / 60_000L).coerceAtLeast(0L)
        }
    }

    val priceSource = remember(prices, isArabic) {
        val raw = prices.values.firstOrNull { it.source.isNotBlank() }?.source ?: "Binance"
        if (!isArabic) raw
        else raw
            .replace("Binance", "بينانس", ignoreCase = true)
            .replace("CoinGecko", "كوين غيكو", ignoreCase = true)
            .replace("CryptoCompare", "كريبتو كومبير", ignoreCase = true)
    }

    dialogTarget?.let { target ->
        val matchingHolding = remember(target.holdingId, holdings) {
            target.holdingId?.let { id -> holdings.firstOrNull { it.id == id } }
        }
        AddOrEditCryptoDialog(
            isEditing = target.holdingId != null,
            initialSymbol = target.symbol,
            initialQuantity = target.initialQuantity,
            initialNote = target.initialNote,
            existingSymbolCounts = symbolCounts,
            prices = prices,
            secureScreenshots = userSettings.screenshotProtectionEnabled,
            onDismiss = { dialogTarget = null },
            onSave = { sym, qty, note ->
                onSaveHolding(target.holdingId, sym, qty, note)
                dialogTarget = null
            },
            onDelete = if (matchingHolding != null) {
                {
                    dialogTarget = null
                    deletingHolding = matchingHolding
                }
            } else null,
            onConvertToUsdt = if (matchingHolding != null) {
                {
                    dialogTarget = null
                    convertTarget = matchingHolding
                }
            } else null
        )
    }

    deletingHolding?.let { targetHolding ->
        ContextualVaultItemDeleteDialog(
            title = targetHolding.symbol.uppercase(Locale.US),
            subtitle = "${targetHolding.quantity} ${targetHolding.symbol.uppercase(Locale.US)}",
            preset = null,
            isArabic = isArabic,
            onConfirmDelete = {
                deletingHolding = null
                onRemoveHolding(targetHolding.id)
            },
            onDismiss = { deletingHolding = null }
        )
    }

    convertTarget?.let { targetHolding ->
        val latestHolding = remember(targetHolding.id, holdings) {
            holdings.firstOrNull { it.id == targetHolding.id } ?: targetHolding
        }
        val assetSpec = remember(latestHolding.symbol) {
            BinanceCryptoCatalog.findBySymbol(latestHolding.symbol)
                ?: CryptoAssetSpec(
                    symbol = latestHolding.symbol,
                    nameEn = latestHolding.symbol,
                    nameAr = latestHolding.symbol,
                    binancePair = "${latestHolding.symbol}USDT",
                    coingeckoId = latestHolding.symbol.lowercase(Locale.US),
                    accentHex = 0xFFF0B90B
                )
        }
        ConvertCryptoToUsdtDialog(
            holding = latestHolding,
            asset = assetSpec,
            prices = prices,
            isRefreshingPrices = isRefreshingPrices,
            secureScreenshots = userSettings.screenshotProtectionEnabled,
            onRefreshLivePrice = { onRefreshPrices(true) },
            onDismiss = { convertTarget = null },
            onConfirmConvert = { convertQty, targetSym ->
                onConvertHoldingToUsdt(latestHolding.id, convertQty, targetSym)
                convertTarget = null
            }
        )
    }

    val openAddSymbolDialog: (String) -> Unit = { symbol ->
        dialogTarget = CryptoDialogTarget(
            holdingId = null,
            symbol = symbol,
            initialQuantity = 0.0,
            initialNote = ""
        )
    }

    val onRefreshHeroClick = {
        refreshSpins += 1
        onRefreshPrices(true)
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
                    .weight(0.95f)
                    .fillMaxHeight(),
                contentPadding = edgeFadeVerticalContentPadding(),
                verticalArrangement = Arrangement.spacedBy(dimens.spacingMd)
            ) {
                item {
                    Spacer(modifier = Modifier.height(dimens.spacingXs))
                    BinanceHeaderActionBar(
                        isArabic = isArabic,
                        goldAccent = goldAccent,
                        binanceGold = binanceGold,
                        onAddClick = { openAddSymbolDialog("XRP") }
                    )
                }
                item {
                    BinancePortfolioHeroCard(
                        isArabic = isArabic,
                        isStealth = isStealth,
                        holdingsCount = holdings.size,
                        totalPortfolioUsd = totalPortfolioUsd,
                        isRefreshingPrices = isRefreshingPrices,
                        spinAngle = spinAngle,
                        priceSource = priceSource,
                        lastSyncFormatted = lastSyncFormatted,
                        lastSyncMillis = userSettings.binanceLastPriceSyncMillis,
                        nextSyncRemainingMins = nextSyncRemainingMins,
                        priceError = priceError,
                        binanceGold = binanceGold,
                        binanceBrightGold = binanceBrightGold,
                        onRefreshClick = onRefreshHeroClick
                    )
                }
                item {
                    BinanceStablecoinsSection(
                        isArabic = isArabic,
                        isStealth = isStealth,
                        holdings = holdings,
                        prices = prices,
                        onSelectSymbol = openAddSymbolDialog
                    )
                }
                item {
                    BinanceQuickAddCarousel(
                        isArabic = isArabic,
                        goldAccent = goldAccent,
                        prices = prices,
                        symbolCounts = symbolCounts,
                        onSelectSymbol = openAddSymbolDialog
                    )
                }
                item { Spacer(modifier = Modifier.height(dimens.spacingXl)) }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight(),
                contentPadding = edgeFadeVerticalContentPadding(),
                verticalArrangement = Arrangement.spacedBy(dimens.spacingMd)
            ) {
                item {
                    Spacer(modifier = Modifier.height(dimens.spacingXs))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isArabic) "رصيدي من العملات الرقمية" else "My Crypto Holdings",
                            color = colors.textPrimary,
                            fontSize = typo.titleSm,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (holdings.isNotEmpty()) {
                            Text(
                                text = if (isArabic) "اضغط للتعديل" else "Tap to edit",
                                color = colors.textMuted,
                                fontSize = typo.caption,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
                if (holdings.isEmpty()) {
                    item {
                        BinanceEmptyHoldingsCard(
                            isArabic = isArabic,
                            goldAccent = goldAccent,
                            onAddClick = { openAddSymbolDialog("XRP") }
                        )
                    }
                } else {
                    items(holdings, key = { it.id }) { holding ->
                        val symUpper = holding.symbol.uppercase(Locale.US)
                        BinanceHoldingCard(
                            holding = holding,
                            marketPrice = prices[symUpper],
                            totalSameCoin = symbolCounts[symUpper] ?: 1,
                            entryIndex = holdingPositionsById[holding.id] ?: 1,
                            isArabic = isArabic,
                            isStealth = isStealth,
                            showConvertFooter = false,
                            onEditClick = { spec ->
                                dialogTarget = CryptoDialogTarget(
                                    holdingId = holding.id,
                                    symbol = spec.symbol,
                                    initialQuantity = holding.quantity,
                                    initialNote = holding.note
                                )
                            },
                            onDeleteClick = { deletingHolding = holding },
                            onConvertClick = { convertTarget = holding }
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(dimens.spacingXl)) }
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
                BinanceHeaderActionBar(
                    isArabic = isArabic,
                    goldAccent = goldAccent,
                    binanceGold = binanceGold,
                    onAddClick = { openAddSymbolDialog("XRP") }
                )
            }
            item {
                BinancePortfolioHeroCard(
                    isArabic = isArabic,
                    isStealth = isStealth,
                    holdingsCount = holdings.size,
                    totalPortfolioUsd = totalPortfolioUsd,
                    isRefreshingPrices = isRefreshingPrices,
                    spinAngle = spinAngle,
                    priceSource = priceSource,
                    lastSyncFormatted = lastSyncFormatted,
                    lastSyncMillis = userSettings.binanceLastPriceSyncMillis,
                    nextSyncRemainingMins = nextSyncRemainingMins,
                    priceError = priceError,
                    binanceGold = binanceGold,
                    binanceBrightGold = binanceBrightGold,
                    onRefreshClick = onRefreshHeroClick
                )
            }
            item {
                BinanceStablecoinsSection(
                    isArabic = isArabic,
                    isStealth = isStealth,
                    holdings = holdings,
                    prices = prices,
                    onSelectSymbol = openAddSymbolDialog
                )
            }
            item {
                BinanceQuickAddCarousel(
                    isArabic = isArabic,
                    goldAccent = goldAccent,
                    prices = prices,
                    symbolCounts = symbolCounts,
                    onSelectSymbol = openAddSymbolDialog
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "رصيدي من العملات الرقمية" else "My Crypto Holdings",
                        color = colors.textPrimary,
                        fontSize = typo.titleSm,
                        fontWeight = FontWeight.Bold
                    )
                    if (holdings.isNotEmpty()) {
                        Text(
                            text = if (isArabic) "اضغط على العملة للتعديل" else "Tap asset to edit",
                            color = colors.textMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (holdings.isEmpty()) {
                item {
                    BinanceEmptyHoldingsCard(
                        isArabic = isArabic,
                        goldAccent = goldAccent,
                        onAddClick = { openAddSymbolDialog("XRP") }
                    )
                }
            } else {
                items(holdings, key = { it.id }) { holding ->
                    val symUpper = holding.symbol.uppercase(Locale.US)
                    BinanceHoldingCard(
                        holding = holding,
                        marketPrice = prices[symUpper],
                        totalSameCoin = symbolCounts[symUpper] ?: 1,
                        entryIndex = holdingPositionsById[holding.id] ?: 1,
                        isArabic = isArabic,
                        isStealth = isStealth,
                        showConvertFooter = true,
                        onEditClick = { spec ->
                            dialogTarget = CryptoDialogTarget(
                                holdingId = holding.id,
                                symbol = spec.symbol,
                                initialQuantity = holding.quantity,
                                initialNote = holding.note
                            )
                        },
                        onDeleteClick = { deletingHolding = holding },
                        onConvertClick = { convertTarget = holding }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(dimens.spacingXl))
            }
        }
    }
}
