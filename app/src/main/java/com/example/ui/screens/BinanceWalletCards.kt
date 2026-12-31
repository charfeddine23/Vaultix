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
