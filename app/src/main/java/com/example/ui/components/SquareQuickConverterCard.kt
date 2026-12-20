package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.market.SquareMarketCatalog
import com.example.market.SquareMarketSnapshot
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassColors
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveTypography

@Composable
fun SquareQuickConverterCard(
    snapshot: SquareMarketSnapshot,
    isGoldMode: Boolean,
    onModeChange: (Boolean) -> Unit,
    isUsedGold: Boolean = false,
    onUsedGoldChange: (Boolean) -> Unit = {},
    amountInput: String,
    onAmountChange: (String) -> Unit,
    selectedKarat: Int,
    onSelectKarat: (Int) -> Unit,
    selectedCurrencyCode: String,
    onSelectCurrency: (String) -> Unit,
    isArabic: Boolean,
    colors: LiquidGlassColors
) {
    val qty = amountInput.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val unitDzd = if (isArabic) "دج" else "DZD"
    val parallelAccent = colors.adaptiveCyan
    val goldAccent = if (colors.isDark) SquareGoldAccent else colors.adaptiveAmber
    val usedGoldAccent = if (colors.isDark) UsedGoldAccent else UsedGoldLight
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current
    val activeGoldKarats = remember(snapshot, isUsedGold) {
        if (isUsedGold) {
            snapshot.usedGoldKarats.ifEmpty { SquareMarketCatalog.deriveUsedGoldKarats(snapshot.goldKarats) }
        } else {
            snapshot.goldKarats
        }
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("square_quick_converter"),
        backgroundColor = colors.glassCard,
        borderColor = (if (isGoldMode && isUsedGold) usedGoldAccent else goldAccent).copy(alpha = 0.35f),
        shape = RoundedCornerShape(dimens.cornerRadiusLg),
        cornerRadius = dimens.cornerRadiusLg
    ) {
        Column(modifier = Modifier.padding(dimens.cardPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Calculate,
                        contentDescription = null,
                        tint = if (isGoldMode && isUsedGold) usedGoldAccent else goldAccent,
                        modifier = Modifier.size(dimens.iconSizeSm)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isArabic) "حاسبة الذهب والعملات" else "Gold & FX Market Converter",
                        color = colors.textPrimary,
                        fontSize = typo.bodyLg,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isGoldMode) goldAccent.copy(alpha = 0.22f) else colors.glassSurface)
                            .clickable { onModeChange(true) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isArabic) "ذهب" else "Gold",
                            color = if (isGoldMode) goldAccent else colors.textMuted,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (!isGoldMode) parallelAccent.copy(alpha = 0.22f) else colors.glassSurface)
                            .clickable { onModeChange(false) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isArabic) "عملة" else "FX",
                            color = if (!isGoldMode) parallelAccent else colors.textMuted,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (isGoldMode) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (!isUsedGold) goldAccent.copy(alpha = 0.20f) else colors.glassSurface)
                            .border(
                                0.8.dp,
                                if (!isUsedGold) goldAccent.copy(alpha = 0.55f) else colors.glassBorderSubtle,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onUsedGoldChange(false) }
                            .testTag("square_converter_new_gold")
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isArabic) "ذهب خام / جديد" else "Raw / New Gold",
                            color = if (!isUsedGold) goldAccent else colors.textSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isUsedGold) usedGoldAccent.copy(alpha = 0.20f) else colors.glassSurface)
                            .border(
                                0.8.dp,
                                if (isUsedGold) usedGoldAccent.copy(alpha = 0.65f) else colors.glassBorderSubtle,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onUsedGoldChange(true) }
                            .testTag("square_converter_used_gold")
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isArabic) "ذهب مستعمل (كاسر)" else "Used Gold (Scrap)",
                            color = if (isUsedGold) usedGoldAccent else colors.textSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Option Selector Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isGoldMode) {
                    activeGoldKarats.forEach { k ->
                        val active = k.karat == selectedKarat
                        val chipAccent = if (isUsedGold) usedGoldAccent else goldAccent
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) chipAccent.copy(alpha = 0.22f) else colors.glassSurface)
                                .border(
                                    0.8.dp,
                                    if (active) chipAccent.copy(alpha = 0.6f) else colors.glassBorderSubtle,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onSelectKarat(k.karat) }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isArabic) {
                                    if (isUsedGold) "مستعمل ${k.karat}" else "عيار ${k.karat}"
                                } else {
                                    if (isUsedGold) "${k.karat}K Used" else "${k.karat}K"
                                },
                                color = if (active) chipAccent else colors.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    snapshot.currencies.forEach { fx ->
                        val active = fx.code == selectedCurrencyCode
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) parallelAccent.copy(alpha = 0.22f) else colors.glassSurface)
                                .border(
                                    0.8.dp,
                                    if (active) parallelAccent.copy(alpha = 0.6f) else colors.glassBorderSubtle,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onSelectCurrency(fx.code) }
                                .padding(horizontal = 11.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isArabic) "${fx.flag} ${fx.nameAr}" else "${fx.flag} ${fx.code}",
                                color = if (active) parallelAccent else colors.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick amount presets
            val presets = if (isGoldMode) listOf("1", "5", "10", "31.1", "100") else listOf("10", "50", "100", "500", "1000")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presets.forEach { preset ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.glassSurface)
                            .border(0.6.dp, colors.glassBorderSubtle, RoundedCornerShape(8.dp))
                            .clickable { onAmountChange(preset) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (isGoldMode) (if (isArabic) "${isolateLtr(preset)} غ" else "${preset}g") else isolateLtr(preset),
                            color = colors.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Input Field
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.glassSurface)
                    .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 11.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicTextField(
                        value = amountInput,
                        onValueChange = { raw ->
                            if (raw.length <= 12) onAmountChange(raw)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = TextStyle(
                            color = colors.textPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum",
                            textDirection = TextDirection.Ltr
                        ),
                        cursorBrush = SolidColor(goldAccent),
                        modifier = Modifier.weight(1f)
                    )
                    val selectedCurrencyLabel = if (isArabic) {
                        snapshot.currencies.firstOrNull { it.code == selectedCurrencyCode }?.nameAr ?: selectedCurrencyCode
                    } else {
                        selectedCurrencyCode
                    }
                    Text(
                        text = if (isGoldMode) (if (isArabic) "غرام" else "Grams (g)") else selectedCurrencyLabel,
                        color = colors.textMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Breakdown Result Boxes
            if (isGoldMode) {
                val k = activeGoldKarats.firstOrNull { it.karat == selectedKarat }
                    ?: activeGoldKarats.firstOrNull()
                val totalSquare = (k?.pricePerGramDzdParallel ?: 0.0) * qty
                val totalBank = (k?.pricePerGramDzdBank ?: 0.0) * qty
                val totalUsd = (k?.pricePerGramUsd ?: 0.0) * qty

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrayMetricBox(
                        label = if (isArabic) "القيمة (سكوار)" else "Square Value",
                        value = if (totalSquare > 0.0) "${formatTickerCompact(totalSquare)} $unitDzd" else "---",
                        valueColor = if (isUsedGold) usedGoldAccent else goldAccent,
                        modifier = Modifier.weight(1.1f),
                        colors = colors
                    )
                    TrayMetricBox(
                        label = if (isArabic) "القيمة (البنك)" else "Bank Value",
                        value = if (totalBank > 0.0) "${formatTickerCompact(totalBank)} $unitDzd" else "---",
                        valueColor = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                        colors = colors
                    )
                    TrayMetricBox(
                        label = if (isArabic) "بالدولار $" else "USD Spot",
                        value = "$${formatTickerPrice(totalUsd)}",
                        valueColor = colors.adaptiveEmerald,
                        modifier = Modifier.weight(0.95f),
                        colors = colors
                    )
                }
            } else {
                val fx = snapshot.currencies.firstOrNull { it.code == selectedCurrencyCode }
                    ?: snapshot.currencies.firstOrNull()
                val totalSell = (fx?.parallelSellDzd ?: 0.0) * qty
                val totalBuy = (fx?.parallelBuyDzd ?: 0.0) * qty
                val totalBank = (fx?.bankRateDzd ?: 0.0) * qty

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrayMetricBox(
                        label = if (isArabic) "بيع سكوار" else "Square Sell",
                        value = if (totalSell > 0.0) "${formatTickerCompact(totalSell)} $unitDzd" else "---",
                        valueColor = parallelAccent,
                        modifier = Modifier.weight(1.05f),
                        colors = colors
                    )
                    TrayMetricBox(
                        label = if (isArabic) "شراء سكوار" else "Square Buy",
                        value = if (totalBuy > 0.0) "${formatTickerCompact(totalBuy)} $unitDzd" else "---",
                        valueColor = colors.adaptiveEmerald,
                        modifier = Modifier.weight(1f),
                        colors = colors
                    )
                    TrayMetricBox(
                        label = if (isArabic) "البنك الرسمي" else "Bank Official",
                        value = if (totalBank > 0.0) "${formatTickerCompact(totalBank)} $unitDzd" else "---",
                        valueColor = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                        colors = colors
                    )
                }
            }
        }
    }
}
