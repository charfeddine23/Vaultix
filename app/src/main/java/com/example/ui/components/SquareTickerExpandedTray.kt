package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.market.SquareMarketCatalog
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassColors
import java.util.Locale

@Composable
internal fun TickerLeadingEmblem(
    row: SquareTickerRowModel,
    isArabic: Boolean,
    colors: LiquidGlassColors
) {
    when (row) {
        is SquareTickerRowModel.SpotGold -> {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFFFDE047), SquareGoldAccent, SquareGoldDeep))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Diamond,
                    contentDescription = if (isArabic) "ذهب" else "XAU",
                    tint = Color(0xFF1F1600),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        is SquareTickerRowModel.GoldKarat -> {
            val isPrime = row.item.karat == 24 || row.item.karat == 18
            val accentTint = if (row.item.isUsed) {
                if (colors.isDark) UsedGoldAccent else UsedGoldLight
            } else {
                if (colors.isDark) SquareGoldAccent else colors.adaptiveAmber
            }
            val deepTint = if (row.item.isUsed) Color(0xFF9A3412) else SquareGoldDeep
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                accentTint.copy(alpha = if (isPrime) 0.24f else 0.14f),
                                deepTint.copy(alpha = if (colors.isDark) 0.20f else 0.12f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = accentTint.copy(alpha = if (isPrime || row.item.isUsed) 0.65f else 0.35f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isArabic) "ع${row.item.karat}" else "${row.item.karat}K",
                    color = accentTint,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        is SquareTickerRowModel.CurrencyFx -> {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(row.accentColor.copy(alpha = 0.16f))
                    .border(1.dp, row.accentColor.copy(alpha = 0.38f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = row.rate.flag,
                    fontSize = 18.sp
                )
            }
        }
    }
}

@Composable
internal fun TickerExpandedTray(
    row: SquareTickerRowModel,
    isPinned: Boolean,
    isArabic: Boolean,
    colors: LiquidGlassColors,
    onTogglePin: () -> Unit,
    onOpenInCalculator: () -> Unit
) {
    val unitDzd = if (isArabic) "دج" else "DZD"
    val goldAccent = if (colors.isDark) SquareGoldAccent else colors.adaptiveAmber
    val usedGoldAccent = if (colors.isDark) UsedGoldAccent else UsedGoldLight
    val pinAccent = if (colors.isDark) PinHighlightColor else PinHighlightLight
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.glassSurface.copy(alpha = 0.88f))
            .border(0.8.dp, colors.glassBorderSubtle, RoundedCornerShape(12.dp))
            .padding(10.dp)
    ) {
        when (row) {
            is SquareTickerRowModel.SpotGold -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrayMetricBox(
                        label = if (isArabic) "أونصة (31.1غ)" else "1 Troy Oz",
                        value = "$${formatTickerPrice(row.goldOzUsd)}",
                        valueColor = goldAccent,
                        modifier = Modifier.weight(1f),
                        colors = colors
                    )
                    TrayMetricBox(
                        label = if (isArabic) "إغلاق الأمس $" else "Prev Close $",
                        value = if (row.previousGoldOzUsd > 0.0) "$${formatTickerPrice(row.previousGoldOzUsd)}" else "---",
                        valueColor = colors.adaptiveCyan,
                        modifier = Modifier.weight(1f),
                        colors = colors
                    )
                    TrayMetricBox(
                        label = if (isArabic) "عيار 24 سكوار/غ" else "24K Square/g",
                        value = "${formatTickerCompact(row.dzdPerGram24KParallel)} $unitDzd",
                        valueColor = colors.adaptiveEmerald,
                        modifier = Modifier.weight(1f),
                        colors = colors
                    )
                }
            }
            is SquareTickerRowModel.GoldKarat -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrayMetricBox(
                        label = if (row.item.isUsed) {
                            if (isArabic) "مستعمل (سكوار)" else "1g Used Square"
                        } else {
                            if (isArabic) "غرام (سكوار)" else "1g Square"
                        },
                        value = "${formatTickerCompact(row.item.pricePerGramDzdParallel)} $unitDzd",
                        valueColor = if (row.item.isUsed) usedGoldAccent else goldAccent,
                        modifier = Modifier.weight(1f),
                        colors = colors
                    )
                    TrayMetricBox(
                        label = if (isArabic) "إغلاق الأمس" else "Prev Close",
                        value = if (row.previousPrice > 0.0) "${formatTickerCompact(row.previousPrice)} $unitDzd" else "---",
                        valueColor = colors.adaptiveCyan,
                        modifier = Modifier.weight(1f),
                        colors = colors
                    )
                    TrayMetricBox(
                        label = if (row.item.isUsed) {
                            if (isArabic) "مستعمل (البنك)" else "1g Used Bank"
                        } else {
                            if (isArabic) "غرام (البنك)" else "1g Bank"
                        },
                        value = "${formatTickerCompact(row.item.pricePerGramDzdBank)} $unitDzd",
                        valueColor = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                        colors = colors
                    )
                }
                if (row.item.isUsed) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isArabic) {
                            "سعر تقديري لشراء الذهب المستعمل (الكاسر) بهامش -5٪ عن الذهب الخام"
                        } else {
                            "Estimated used/scrap dealer buyback price (-5% vs raw melt spot)"
                        },
                        color = usedGoldAccent,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            is SquareTickerRowModel.CurrencyFx -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrayMetricBox(
                        label = if (isArabic) "شراء سكوار" else "Square Buy",
                        value = if (row.rate.parallelBuyDzd > 0.0) "${formatTickerPrice(row.rate.parallelBuyDzd)} $unitDzd" else "---",
                        valueColor = colors.adaptiveEmerald,
                        modifier = Modifier.weight(1f),
                        colors = colors
                    )
                    TrayMetricBox(
                        label = if (isArabic) "إغلاق الأمس" else "Prev Close",
                        value = if (row.previousPriceDzd > 0.0) "${formatTickerPrice(row.previousPriceDzd)} $unitDzd" else "---",
                        valueColor = colors.adaptiveCyan,
                        modifier = Modifier.weight(1f),
                        colors = colors
                    )
                    TrayMetricBox(
                        label = if (isArabic) "سعر البنك" else "Bank Rate",
                        value = if (row.rate.bankRateDzd > 0.0) "${formatTickerPrice(row.rate.bankRateDzd)} $unitDzd" else "---",
                        valueColor = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                        colors = colors
                    )
                }
                val gapText = if (row.rate.parallelSellDzd > 0.0 && row.rate.bankRateDzd > 0.0) {
                    val gapSign = if (row.spreadPct >= 0.0) "+" else ""
                    val gapPctStr = isolateLtr("$gapSign${String.format(Locale.US, "%.1f", row.spreadPct)}${if (isArabic) "٪" else "%"}")
                    if (isArabic) "فارق السكوار عن البنك: $gapPctStr" else "Square-Bank Gap: $gapPctStr"
                } else ""
                val srcText = if (row.rate.parallelSource.isNotBlank()) {
                    (if (isArabic) "المصادر: " else "Sources: ") +
                        SquareMarketCatalog.localizeSquareSourceLabel(row.rate.parallelSource, isArabic)
                } else ""
                val footerLine = listOf(gapText, srcText).filter { it.isNotBlank() }.joinToString(" • ")
                if (footerLine.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = footerLine,
                        color = colors.textMuted,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isPinned) pinAccent.copy(alpha = 0.14f) else colors.glassCard)
                    .border(
                        0.8.dp,
                        if (isPinned) pinAccent.copy(alpha = 0.50f) else colors.glassBorderSubtle,
                        RoundedCornerShape(10.dp)
                    )
                    .clickable(onClick = onTogglePin)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = null,
                        tint = if (isPinned) pinAccent else colors.textSecondary,
                        modifier = Modifier
                            .size(14.dp)
                            .rotate(35f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPinned) {
                            if (isArabic) "إزالة من المفضلة" else "Unpin Favorite"
                        } else {
                            if (isArabic) "تثبيت في المفضلة" else "Pin to Favorites"
                        },
                        color = if (isPinned) pinAccent else colors.textPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(goldAccent.copy(alpha = 0.16f))
                    .border(0.8.dp, goldAccent.copy(alpha = 0.48f), RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenInCalculator)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Calculate,
                        contentDescription = null,
                        tint = goldAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isArabic) "احسب في الحاسبة" else "Convert",
                        color = goldAccent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
internal fun TrayMetricBox(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier,
    colors: LiquidGlassColors
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(colors.glassCard)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = colors.textMuted,
            fontSize = 9.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = isolateLtr(value),
            color = valueColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
