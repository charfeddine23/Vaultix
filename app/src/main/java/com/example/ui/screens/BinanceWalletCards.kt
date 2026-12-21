package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CurrencyBitcoin
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crypto.BinanceCryptoCatalog
import com.example.crypto.CryptoAssetSpec
import com.example.crypto.CryptoHoldingEntry
import com.example.crypto.CryptoMarketPriceEntry
import com.example.ui.components.GlassCard
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveTypography
import java.util.Locale

@Composable
internal fun BinanceHeaderActionBar(
    isArabic: Boolean,
    goldAccent: Color,
    binanceGold: Color,
    onAddClick: () -> Unit
) {
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = if (isArabic) "تحديث الأسعار تلقائياً كل ساعة" else "Live hourly market sync • Crypto Portfolio",
            color = goldAccent,
            fontSize = typo.bodySm,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(dimens.spacingSm))
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(14.dp))
                .background(binanceGold)
                .clickable(onClick = onAddClick)
                .testTag("binance_add_crypto_btn")
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = if (isArabic) "إضافة عملة" else "Add Coin",
                    tint = Color(0xFF0B0E11),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isArabic) "إضافة عملة" else "Add Coin",
                    color = Color(0xFF0B0E11),
                    fontSize = typo.bodySm,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun BinancePortfolioHeroCard(
    isArabic: Boolean,
    isStealth: Boolean,
    holdingsCount: Int,
    totalPortfolioUsd: Double,
    isRefreshingPrices: Boolean,
    spinAngle: Float,
    priceSource: String,
    lastSyncFormatted: String,
    lastSyncMillis: Long,
    nextSyncRemainingMins: Long,
    priceError: String?,
    binanceGold: Color,
    binanceBrightGold: Color,
    onRefreshClick: () -> Unit
) {
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("binance_portfolio_hero_card"),
        backgroundColor = Color(0xFF12151B),
        borderColor = binanceGold.copy(alpha = 0.55f),
        shape = RoundedCornerShape(dimens.cornerRadiusLg),
        cornerRadius = dimens.cornerRadiusLg,
        isHero = true
    ) {
        val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        Canvas(modifier = Modifier.matchParentSize()) {
            val cx = size.width * (if (isRtl) 0.15f else 0.85f)
            val cy = size.height * 0.35f
            val r = size.height * 0.45f
            val outer = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r, cy)
                lineTo(cx, cy + r)
                lineTo(cx - r, cy)
                close()
            }
            drawPath(outer, binanceGold.copy(alpha = 0.14f), style = Stroke(width = 6f))
            val inner = Path().apply {
                moveTo(cx, cy - r * 0.45f)
                lineTo(cx + r * 0.45f, cy)
                lineTo(cx, cy + r * 0.45f)
                lineTo(cx - r * 0.45f, cy)
                close()
            }
            drawPath(inner, binanceBrightGold.copy(alpha = 0.12f))
        }

        Column(modifier = Modifier.padding(dimens.cardPaddingLarge)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(binanceGold.copy(alpha = 0.18f))
                            .border(1.dp, binanceGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CurrencyBitcoin,
                            contentDescription = null,
                            tint = binanceGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "إجمالي قيمة المحفظة الرقمية" else "Estimated Portfolio Value",
                            color = Color(0xFFCBD5E1),
                            fontSize = typo.bodyXs,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isArabic) "$holdingsCount عملات مضافة" else "$holdingsCount Assets Held",
                            color = binanceGold,
                            fontSize = typo.caption,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(binanceGold.copy(alpha = 0.16f))
                        .border(1.dp, binanceGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .clickable(enabled = !isRefreshingPrices, onClick = onRefreshClick)
                        .testTag("binance_refresh_prices_btn")
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = if (isArabic) "تحديث الأسعار" else "Refresh Prices",
                            tint = binanceGold,
                            modifier = Modifier
                                .size(16.dp)
                                .rotate(spinAngle)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isArabic) "تحديث الآن" else "Sync",
                            color = binanceGold,
                            fontSize = typo.caption,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(dimens.spacingMd))

            Text(
                text = if (isStealth) (if (isArabic) "•••• دولار" else "$ ••••••") else isolateLtr(formatUsdCurrency(totalPortfolioUsd)),
                color = Color.White,
                fontSize = typo.hero,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (isRefreshingPrices) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = binanceGold,
                    trackColor = Color.White.copy(alpha = 0.12f)
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = binanceGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isArabic) {
                            "تحديث كل ساعة ($priceSource) • $lastSyncFormatted"
                        } else {
                            "Hourly sync ($priceSource) • $lastSyncFormatted"
                        },
                        color = Color(0xFFE2E8F0),
                        fontSize = typo.caption,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (lastSyncMillis > 0L) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isArabic) "التالي: ${isolateLtr(nextSyncRemainingMins.toString())} د" else "Next: ${nextSyncRemainingMins}m",
                        color = Color(0xFF34D399),
                        fontSize = typo.caption,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            if (!priceError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = priceError,
                    color = Color(0xFFFB7185),
                    fontSize = typo.caption,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
internal fun BinanceStablecoinsSection(
    isArabic: Boolean,
    isStealth: Boolean,
    holdings: List<CryptoHoldingEntry>,
    prices: Map<String, CryptoMarketPriceEntry>,
    onSelectSymbol: (String) -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val typo = LocalAdaptiveTypography.current

    val usdtSpec = remember { BinanceCryptoCatalog.findBySymbol("USDT") }
    val usdcSpec = remember { BinanceCryptoCatalog.findBySymbol("USDC") }
    val stableSpecs = remember(usdtSpec, usdcSpec) { listOfNotNull(usdtSpec, usdcSpec) }
    if (stableSpecs.isEmpty()) return

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = if (isArabic) "العملات الرقمية المستقرة (USDT & USDC)" else "Dollar Stablecoins (USDT & USDC)",
            color = colors.textPrimary,
            fontSize = typo.body,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            stableSpecs.forEach { spec ->
                val accent = adaptiveCoinAccent(Color(spec.accentHex), colors.isDark)
                val livePrice = prices[spec.symbol]
                val unitPrice = livePrice?.priceUsd ?: 1.0
                val heldQty = holdings
                    .filter { it.symbol.equals(spec.symbol, ignoreCase = true) }
                    .sumOf { it.quantity }
                GlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("crypto_stablecoin_${spec.symbol.lowercase()}_card"),
                    backgroundColor = colors.glassCard,
                    borderColor = accent.copy(alpha = if (heldQty > 0.0) 0.72f else 0.42f),
                    shape = RoundedCornerShape(16.dp),
                    cornerRadius = 16.dp,
                    onClick = { onSelectSymbol(spec.symbol) }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.22f))
                                        .border(1.dp, accent.copy(alpha = 0.65f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$",
                                        color = accent,
                                        fontSize = typo.body,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                                Column {
                                    Text(
                                        text = spec.symbol,
                                        color = colors.textPrimary,
                                        fontSize = typo.body,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (spec.symbol == "USDT") "Tether" else "USD Coin",
                                        color = colors.textMuted,
                                        fontSize = typo.caption,
                                        maxLines = 1
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(accent.copy(alpha = 0.18f))
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "+",
                                    color = accent,
                                    fontSize = typo.bodySm,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = isolateLtr(formatCryptoUnitPrice(unitPrice)),
                                color = accent,
                                fontSize = typo.bodySm,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1
                            )
                            Text(
                                text = if (isStealth) {
                                    "••••"
                                } else if (heldQty > 0.0) {
                                    isolateLtr("${formatCryptoQuantity(heldQty)} ${spec.symbol}")
                                } else {
                                    if (isArabic) "إضافة رصيد" else "Add balance"
                                },
                                color = if (heldQty > 0.0) colors.textPrimary else colors.textMuted,
                                fontSize = typo.caption,
                                fontWeight = if (heldQty > 0.0) FontWeight.Bold else FontWeight.Medium,
                                fontFamily = if (heldQty > 0.0) FontFamily.Monospace else FontFamily.Default,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun BinanceQuickAddCarousel(
    isArabic: Boolean,
    goldAccent: Color,
    prices: Map<String, CryptoMarketPriceEntry>,
    symbolCounts: Map<String, Int>,
    onSelectSymbol: (String) -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val typo = LocalAdaptiveTypography.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = if (isArabic) "العملات الرقمية الأساسية (اضغط لإضافة الكمية)" else "Major Cryptocurrencies (Tap to Add Quantity)",
            color = colors.textPrimary,
            fontSize = typo.body,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(BinanceCryptoCatalog.majorAssets, key = { it.symbol }) { asset ->
                val livePrice = prices[asset.symbol]
                val ownedCount = symbolCounts[asset.symbol.uppercase(Locale.US)] ?: 0
                val accent = adaptiveCoinAccent(Color(asset.accentHex), colors.isDark)
                GlassCard(
                    modifier = Modifier
                        .width(136.dp)
                        .testTag("crypto_quick_card_${asset.symbol.lowercase()}"),
                    backgroundColor = colors.glassCard,
                    borderColor = if (ownedCount > 0) accent.copy(alpha = 0.7f) else colors.glassBorderSubtle,
                    shape = RoundedCornerShape(16.dp),
                    cornerRadius = 16.dp,
                    onClick = { onSelectSymbol(asset.symbol) }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.20f))
                                    .border(1.dp, accent.copy(alpha = 0.65f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = asset.symbol,
                                    color = accent,
                                    fontSize = if (asset.symbol.length >= 4) 8.5.sp else typo.caption,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (ownedCount > 0) colors.adaptiveEmerald.copy(alpha = 0.16f)
                                        else goldAccent.copy(alpha = 0.16f)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (ownedCount > 0) "×$ownedCount +" else "+",
                                    color = if (ownedCount > 0) colors.adaptiveEmerald else goldAccent,
                                    fontSize = typo.caption,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = asset.symbol,
                            color = colors.textPrimary,
                            fontSize = typo.body,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Text(
                            text = if (isArabic) asset.nameAr else asset.nameEn,
                            color = colors.textMuted,
                            fontSize = typo.caption,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        val priceText = when {
                            livePrice != null -> formatCryptoUnitPrice(livePrice.priceUsd)
                            asset.isStablecoin -> "$1.00"
                            else -> "---"
                        }
                        Text(
                            text = isolateLtr(priceText),
                            color = colors.textPrimary,
                            fontSize = typo.bodySm,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun BinanceEmptyHoldingsCard(
    isArabic: Boolean,
    goldAccent: Color,
    onAddClick: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val typo = LocalAdaptiveTypography.current

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = colors.glassCard,
        borderColor = goldAccent.copy(alpha = 0.35f),
        shape = RoundedCornerShape(18.dp),
        onClick = onAddClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(goldAccent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = goldAccent,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (isArabic) "لم تضف أي عملة رقمية بعد" else "No Crypto Holdings Yet",
                color = colors.textPrimary,
                fontSize = typo.bodyLg,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isArabic) {
                    "اضغط لإضافة أي عملة رقمية أساسية وتحديد الكمية التي تملكها لمتابعة قيمتها كل ساعة"
                } else {
                    "Tap to add XRP, BTC, ETH or other major coins and track live hourly market value"
                },
                color = colors.textMuted,
                fontSize = typo.caption
            )
        }
    }
}

@Composable
internal fun BinanceHoldingCard(
    holding: CryptoHoldingEntry,
    marketPrice: CryptoMarketPriceEntry?,
    totalSameCoin: Int,
    entryIndex: Int,
    isArabic: Boolean,
    isStealth: Boolean,
    showConvertFooter: Boolean,
    onEditClick: (CryptoAssetSpec) -> Unit,
    onDeleteClick: () -> Unit,
    onConvertClick: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current

    val spec = BinanceCryptoCatalog.findBySymbol(holding.symbol)
        ?: CryptoAssetSpec(
            symbol = holding.symbol,
            nameEn = holding.symbol,
            nameAr = holding.symbol,
            binancePair = "${holding.symbol}USDT",
            coingeckoId = holding.symbol.lowercase(Locale.US),
            accentHex = 0xFFF0B90B
        )
    val unitPrice = if (spec.isStablecoin) marketPrice?.priceUsd ?: 1.0 else marketPrice?.priceUsd ?: 0.0
    val totalUsd = holding.quantity * unitPrice
    val changePct = marketPrice?.change24hPercent ?: 0.0
    val accent = adaptiveCoinAccent(Color(spec.accentHex), colors.isDark)

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("crypto_holding_row_${spec.symbol.lowercase()}_${holding.id}"),
        backgroundColor = colors.glassCard,
        borderColor = accent.copy(alpha = 0.40f),
        shape = RoundedCornerShape(18.dp),
        onClick = { onEditClick(spec) }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (showConvertFooter) 14.dp else dimens.cardPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent.copy(alpha = 0.18f))
                            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = spec.symbol,
                            color = accent,
                            fontSize = if (showConvertFooter) {
                                if (spec.symbol.length >= 4) 11.sp else 13.sp
                            } else {
                                if (spec.symbol.length >= 4) typo.caption else typo.bodySm
                            },
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isArabic) spec.nameAr else spec.nameEn,
                                color = colors.textPrimary,
                                fontSize = if (showConvertFooter) 14.sp else typo.body,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            val tagLabel = when {
                                holding.note.isNotBlank() -> holding.note
                                totalSameCoin > 1 -> "#$entryIndex"
                                else -> null
                            }
                            if (tagLabel != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(accent.copy(alpha = 0.16f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = tagLabel,
                                        color = accent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isStealth) {
                                if (isArabic) "•••••• ${spec.nameAr}" else "•••••• ${spec.symbol}"
                            } else {
                                isolateLtr("${formatCryptoQuantity(holding.quantity)} ${spec.symbol}")
                            },
                            color = colors.textSecondary,
                            fontSize = if (showConvertFooter) 12.sp else typo.bodySm,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (unitPrice > 0.0) isolateLtr("1 ${spec.symbol} = ${formatCryptoUnitPrice(unitPrice)}")
                                else if (isArabic) "بانتظار السعر..." else "Fetching price...",
                                color = colors.textMuted,
                                fontSize = if (showConvertFooter) 10.5.sp else typo.caption,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = if (showConvertFooter) Modifier else Modifier.weight(1f, fill = false)
                            )
                            if (marketPrice != null && !spec.isStablecoin) {
                                Spacer(modifier = Modifier.width(6.dp))
                                val isPositive = changePct >= 0.0
                                val pctColor = if (isPositive) colors.adaptiveEmerald else colors.adaptiveRose
                                Icon(
                                    imageVector = if (isPositive) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                                    contentDescription = null,
                                    tint = pctColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = isolateLtr(String.format(Locale.US, "%+.2f", changePct) + if (isArabic) "٪" else "%"),
                                    color = pctColor,
                                    fontSize = if (showConvertFooter) 10.sp else typo.caption,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                if (!showConvertFooter) {
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (isStealth) (if (isArabic) "•••• دولار" else "$ ••••") else if (unitPrice > 0.0) isolateLtr(formatUsdCurrency(totalUsd)) else "---",
                        color = if (unitPrice > 0.0) colors.adaptiveEmerald else colors.textMuted,
                        fontSize = if (showConvertFooter) 15.sp else typo.bodyLg,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onEditClick(spec) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = if (isArabic) "تعديل الكمية" else "Edit Quantity",
                                tint = colors.adaptiveCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("delete_crypto_${spec.symbol.lowercase()}_${holding.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = if (isArabic) "حذف العملة" else "Delete Coin",
                                tint = colors.adaptiveRose,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            if (showConvertFooter) {
                val targetConvertLabel = when {
                    spec.symbol.equals("USDT", ignoreCase = true) -> "USDC"
                    spec.symbol.equals("USDC", ignoreCase = true) -> "USDT"
                    else -> "USDT / USDC"
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.adaptiveEmerald.copy(alpha = 0.12f))
                        .border(1.dp, colors.adaptiveEmerald.copy(alpha = 0.34f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onConvertClick)
                        .testTag("convert_crypto_${spec.symbol.lowercase()}_${holding.id}")
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CurrencyExchange,
                                contentDescription = null,
                                tint = colors.adaptiveEmerald,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (isArabic) "تحويل إلى $targetConvertLabel بالسعر اللحظي" else "Convert to $targetConvertLabel",
                                color = colors.adaptiveEmerald,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (!isStealth && unitPrice > 0.0) {
                            Text(
                                text = isolateLtr("≈ ${formatCryptoQuantity(totalUsd)} $"),
                                color = colors.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}
