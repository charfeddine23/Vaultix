package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.crypto.BinanceCryptoCatalog
import com.example.crypto.CryptoAssetSpec
import com.example.crypto.CryptoHoldingEntry
import com.example.crypto.CryptoMarketPriceEntry
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.ProvideFullBlurDialogSurface
import com.example.ui.components.SafeCenteredDialogBackdrop
import com.example.ui.components.VaultixEdgeToEdgeDialog
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.contrastInk
import com.example.ui.theme.solidOver
import java.util.Locale
import kotlin.math.abs

@Composable
internal fun ConvertCryptoToUsdtDialog(
    holding: CryptoHoldingEntry,
    asset: CryptoAssetSpec,
    prices: Map<String, CryptoMarketPriceEntry>,
    isRefreshingPrices: Boolean,
    secureScreenshots: Boolean,
    onRefreshLivePrice: () -> Unit,
    onDismiss: () -> Unit,
    onConfirmConvert: (convertQuantity: Double, targetSymbol: String) -> Unit
) {
    val strings = AppStrings.current
    val isArabic = strings is ArabicStrings
    val binanceGold = Color(0xFFF0B90B)

    // Automatically fetch live spot price when conversion dialog opens
    LaunchedEffect(holding.id) {
        onRefreshLivePrice()
    }

    val availableTargets = remember(asset.symbol) {
        when (asset.symbol.uppercase(Locale.US)) {
            "USDT" -> listOf("USDC")
            "USDC" -> listOf("USDT")
            else -> listOf("USDT", "USDC")
        }
    }
    var targetSymbol by remember(asset.symbol) { mutableStateOf(availableTargets.first()) }

    val marketEntry = prices[asset.symbol.uppercase(Locale.US)]
    val unitPrice = when {
        asset.isStablecoin -> marketEntry?.priceUsd ?: 1.0
        else -> marketEntry?.priceUsd ?: 0.0
    }
    val targetUnitPrice = (prices[targetSymbol]?.priceUsd ?: 1.0).takeIf { it > 0.0 } ?: 1.0
    val changePct = marketEntry?.change24hPercent ?: 0.0

    var convertAmountText by remember(holding.id, holding.quantity) {
        mutableStateOf(formatCryptoQuantityInput(holding.quantity))
    }

    val parsedConvertQty = convertAmountText.replace(',', '.').trim().toDoubleOrNull()
    val balanceTolerance = maxOf(1e-8, holding.quantity * 1e-6)
    val exceedsBalance = parsedConvertQty != null && parsedConvertQty > holding.quantity + balanceTolerance
    val validConvertQty = parsedConvertQty?.takeIf {
        it > 0.0 &&
            it <= holding.quantity + balanceTolerance &&
            !it.isNaN() &&
            !it.isInfinite()
    }
    val isValidQty = validConvertQty != null

    val clampedConvertQty = validConvertQty?.coerceAtMost(holding.quantity) ?: 0.0
    val sliderFraction = if (holding.quantity > 0.0) {
        (clampedConvertQty / holding.quantity).toFloat().coerceIn(0f, 1f)
    } else 0f
    val remainingQty = (holding.quantity - clampedConvertQty).let {
        if (it <= 1e-9 || it <= holding.quantity * 1e-7) 0.0 else it
    }
    val targetReceived = (clampedConvertQty * unitPrice) / targetUnitPrice
    val canConvert = isValidQty && unitPrice > 0.0

    VaultixEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        securePolicy = if (secureScreenshots) SecureFlagPolicy.SecureOn else SecureFlagPolicy.SecureOff
    ) {
        ProvideFullBlurDialogSurface {
            val colors = LiquidGlassTheme.colors
            val goldAccent = if (colors.isDark) binanceGold else colors.adaptiveAmber
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                SafeCenteredDialogBackdrop(
                    onDismiss = onDismiss,
                    horizontalPadding = 16.dp,
                    verticalPadding = 16.dp,
                    maxWidth = 500.dp
                ) { _ ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        backgroundColor = colors.dialogBackground
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isArabic) "تحويل ${asset.nameAr} إلى $targetSymbol" else "Convert ${asset.symbol} to $targetSymbol",
                                        color = colors.textPrimary,
                                        fontSize = 16.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isArabic) {
                                            "تحويل كلي أو جزئي حسب السعر اللحظي في السوق"
                                        } else {
                                            "Convert full or partial balance at live spot price"
                                        },
                                        color = colors.textMuted,
                                        fontSize = 11.sp
                                    )
                                }
                                IconButton(
                                    onClick = onRefreshLivePrice,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("convert_usdt_refresh_price_btn")
                                ) {
                                    if (isRefreshingPrices) {
                                        CircularProgressIndicator(
                                            color = colors.adaptiveEmerald,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = if (isArabic) "تحديث السعر اللحظي" else "Refresh Live Price",
                                            tint = colors.adaptiveEmerald
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = strings.cancel,
                                        tint = colors.textSecondary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Live Spot Price Pill
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.glassCard)
                                    .border(1.dp, colors.adaptiveEmerald.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = if (isArabic) "السعر اللحظي الآن" else "Live Spot Price",
                                        color = colors.textSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (marketEntry != null) {
                                        Text(
                                            text = if (isArabic) "المصدر: ${marketEntry.source}" else "Source: ${marketEntry.source}",
                                            color = colors.textMuted,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (unitPrice > 0.0) {
                                            isolateLtr("1 ${asset.symbol} = ${formatCryptoUnitPrice(unitPrice)}")
                                        } else {
                                            if (isArabic) "جاري جلب السعر..." else "Syncing price..."
                                        },
                                        color = if (unitPrice > 0.0) goldAccent else colors.textMuted,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    if (marketEntry != null) {
                                        val pctPositive = changePct >= 0.0
                                        Text(
                                            text = isolateLtr(String.format(Locale.US, "%+.2f%% (24h)", changePct)),
                                            color = if (pctPositive) colors.adaptiveEmerald else colors.adaptiveRose,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Available Coin Balance
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isArabic) "الرصيد المتاح للتحويل" else "Available Balance",
                                    color = colors.textSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = isolateLtr("${formatCryptoQuantity(holding.quantity)} ${asset.symbol}"),
                                    color = colors.textPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Quantity to Convert Input + MAX pill + Slider + Percentage Chips
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.glassCard)
                                    .border(
                                        width = 1.dp,
                                        color = if (exceedsBalance) colors.adaptiveRose.copy(alpha = 0.7f) else colors.glassBorderSubtle,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isArabic) "الكمية المراد تحويلها (${asset.symbol})" else "Amount to Convert (${asset.symbol})",
                                        color = colors.textSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(goldAccent.copy(alpha = 0.18f).solidOver(colors.glassCard))
                                            .clickable {
                                                convertAmountText = formatCryptoQuantityInput(holding.quantity)
                                            }
                                            .testTag("convert_usdt_max_btn")
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (isArabic) "الكل MAX" else "MAX",
                                            color = goldAccent,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (convertAmountText.isEmpty()) {
                                        Text(
                                            text = "0.00",
                                            color = colors.textMuted.copy(alpha = 0.55f),
                                            fontSize = 16.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    BasicTextField(
                                        value = convertAmountText,
                                        onValueChange = { raw ->
                                            val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }
                                            if (filtered.length <= 18) {
                                                convertAmountText = filtered
                                            }
                                        },
                                        textStyle = TextStyle(
                                            color = if (exceedsBalance) colors.adaptiveRose else colors.textPrimary,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = FontFamily.Monospace,
                                            textDirection = TextDirection.Ltr
                                        ),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("convert_usdt_amount_input"),
                                        cursorBrush = SolidColor(colors.adaptiveEmerald)
                                    )
                                }

                                if (exceedsBalance) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (isArabic) "الكمية المطلوبة أكبر من الرصيد المتاح" else "Amount exceeds available coin balance",
                                        color = colors.adaptiveRose,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Slider(
                                    value = sliderFraction,
                                    onValueChange = { fraction ->
                                        val target = if (fraction >= 0.995f) {
                                            holding.quantity
                                        } else {
                                            holding.quantity * fraction.toDouble()
                                        }
                                        convertAmountText = if (target <= 0.0) "" else formatCryptoQuantityInput(target)
                                    },
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = colors.adaptiveEmerald,
                                        activeTrackColor = colors.adaptiveEmerald,
                                        inactiveTrackColor = colors.textMuted.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("convert_usdt_slider")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(0.25, 0.50, 0.75, 1.0).forEach { pct ->
                                        val pctLabel = "${(pct * 100).toInt()}%"
                                        val isExactPct = holding.quantity > 0.0 &&
                                            abs(clampedConvertQty - holding.quantity * pct) <= holding.quantity * 0.005
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (isExactPct) colors.adaptiveEmerald.copy(alpha = 0.22f).solidOver(colors.glassCard)
                                                    else colors.glassSurface
                                                )
                                                .border(
                                                    width = 1.dp,
                                                    color = if (isExactPct) colors.adaptiveEmerald.copy(alpha = 0.7f) else colors.glassBorderSubtle,
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .clickable {
                                                    val qty = if (pct >= 1.0) holding.quantity else holding.quantity * pct
                                                    convertAmountText = formatCryptoQuantityInput(qty)
                                                }
                                                .testTag("convert_pct_${(pct * 100).toInt()}")
                                                .padding(vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = isolateLtr(pctLabel),
                                                color = if (isExactPct) colors.adaptiveEmerald else colors.textSecondary,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            if (availableTargets.size > 1) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    availableTargets.forEach { sym ->
                                        val selected = targetSymbol == sym
                                        val accent = adaptiveCoinAccent(
                                            Color(BinanceCryptoCatalog.findBySymbol(sym)?.accentHex ?: 0xFF26A17B),
                                            colors.isDark
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (selected) accent.copy(alpha = 0.22f).solidOver(colors.glassSurface) else colors.glassCard)
                                                .border(
                                                    width = if (selected) 1.5.dp else 1.dp,
                                                    color = if (selected) accent else colors.glassBorderSubtle,
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .clickable { targetSymbol = sym }
                                                .testTag("convert_target_${sym.lowercase()}")
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (isArabic) "تحويل إلى $sym" else "To $sym",
                                                color = if (selected) accent else colors.textSecondary,
                                                fontSize = 12.5.sp,
                                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Live Conversion Output Preview
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.adaptiveEmerald.copy(alpha = 0.11f).solidOver(colors.glassSurface))
                                    .border(1.dp, colors.adaptiveEmerald.copy(alpha = 0.36f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isArabic) "ستحصل على ($targetSymbol)" else "You Receive ($targetSymbol)",
                                        color = colors.textSecondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (unitPrice > 0.0) {
                                            isolateLtr("+${formatCryptoQuantity(targetReceived)} $targetSymbol")
                                        } else "---",
                                        color = colors.adaptiveEmerald,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isArabic) "المتبقي من ${asset.nameAr}" else "Remaining ${asset.symbol}",
                                        color = colors.textSecondary,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = if (remainingQty <= 0.0 && isValidQty) {
                                            if (isArabic) "0 ${asset.symbol} (تحويل كامل)" else "0 ${asset.symbol} (Full)"
                                        } else {
                                            isolateLtr("${formatCryptoQuantity(remainingQty)} ${asset.symbol}")
                                        },
                                        color = colors.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GlassButton(
                                    text = strings.cancel,
                                    containerColor = colors.textMuted.copy(alpha = 0.25f).solidOver(colors.glassSurface),
                                    contentColor = colors.textPrimary,
                                    modifier = Modifier.weight(1f),
                                    onClick = onDismiss
                                )
                                GlassButton(
                                    text = if (isArabic) "تأكيد التحويل" else "Convert",
                                    enabled = canConvert,
                                    containerColor = colors.adaptiveEmerald,
                                    contentColor = colors.adaptiveEmerald.contrastInk(),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .testTag("confirm_convert_to_usdt_btn"),
                                    onClick = {
                                        if (canConvert) {
                                            onConfirmConvert(clampedConvertQty, targetSymbol)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
