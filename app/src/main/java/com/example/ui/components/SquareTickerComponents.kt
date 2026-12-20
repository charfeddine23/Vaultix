package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.market.CurrencySquareRate
import com.example.market.GoldKaratPrice
import com.example.market.SquareMarketCatalog
import com.example.market.SquareMarketSnapshot
import com.example.market.TROY_OUNCE_IN_GRAMS
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassColors
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveLayoutInfo
import com.example.ui.theme.LocalAdaptiveTypography
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

private val SquareGoldDeep = Color(0xFFD97706)
private val TickerGreenPill = Color(0xFF2EBD85)
private val TickerRedPill = Color(0xFFF6465D)
private val TickerNeutralPill = Color(0xFF475569)
private val PinHighlightColor = Color(0xFFF97316)
private val PinHighlightLight = Color(0xFFC2410C)

@Composable
fun SquareCategoryTabStrip(
    selectedTab: SquarePrimaryTab,
    favoritesCount: Int,
    onSelectTab: (SquarePrimaryTab) -> Unit,
    isArabic: Boolean,
    colors: LiquidGlassColors
) {
    val tabs = listOf(
        Triple(SquarePrimaryTab.ALL, if (isArabic) "الكل" else "All", "square_filter_all"),
        Triple(
            SquarePrimaryTab.FAVORITES,
            if (isArabic) "المفضلة ($favoritesCount)" else "Favorites ($favoritesCount)",
            "square_filter_favorites"
        ),
        Triple(SquarePrimaryTab.GOLD, if (isArabic) "الذهب" else "Gold", "square_filter_gold"),
        Triple(SquarePrimaryTab.USED_GOLD, if (isArabic) "الذهب المستعمل" else "Used Gold", "square_filter_used_gold"),
        Triple(SquarePrimaryTab.CURRENCIES, if (isArabic) "العملات" else "Currencies", "square_filter_currencies"),
        Triple(SquarePrimaryTab.CALC, if (isArabic) "الحاسبة" else "Converter", "square_filter_calc")
    )

    val tabFont = hubDisplayFont(isArabic)
    val goldAccent = if (colors.isDark) SquareGoldAccent else colors.adaptiveAmber
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { (tab, label, tag) ->
                val isSelected = selectedTab == tab
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = goldAccent),
                            onClick = { onSelectTab(tab) }
                        )
                        .padding(horizontal = 4.dp, vertical = 8.dp)
                        .testTag(tag)
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) colors.textPrimary else colors.textMuted,
                        fontFamily = tabFont,
                        fontSize = 14.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) goldAccent else Color.Transparent)
                    )
                }
            }
        }
        HorizontalDivider(
            color = colors.glassBorderSubtle.copy(alpha = 0.45f),
            thickness = 0.8.dp
        )
    }
}

@Composable
fun SquareVenueSubFilterStrip(
    selectedVenue: SquareVenueFilter,
    onSelectVenue: (SquareVenueFilter) -> Unit,
    searchExpanded: Boolean,
    onToggleSearch: () -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    isArabic: Boolean,
    colors: LiquidGlassColors
) {
    val venues = listOf(
        SquareVenueFilter.ALL to if (isArabic) "الكل" else "All",
        SquareVenueFilter.SQUARE to if (isArabic) "سكوار" else "Square",
        SquareVenueFilter.BANK to if (isArabic) "البنك" else "Bank",
        SquareVenueFilter.USD to if (isArabic) "دولار $" else "USD"
    )

    val goldAccent = if (colors.isDark) SquareGoldAccent else colors.adaptiveAmber
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                venues.forEach { (venue, label) ->
                    val active = venue == selectedVenue
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = colors.primaryNeon),
                                onClick = { onSelectVenue(venue) }
                            )
                            .padding(horizontal = 4.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val typo = LocalAdaptiveTypography.current
                        Text(
                            text = label,
                            color = if (active) colors.textPrimary else colors.textMuted,
                            fontSize = typo.body,
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            IconButton(
                onClick = onToggleSearch,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("square_search_toggle")
            ) {
                Icon(
                    imageVector = if (searchExpanded) Icons.Default.Close else Icons.Default.Search,
                    contentDescription = if (isArabic) "بحث" else "Search",
                    tint = if (searchExpanded || searchQuery.isNotBlank()) goldAccent else colors.textSecondary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = searchExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.glassSurface)
                    .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("square_currency_search")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = if (isArabic) "ابحث عن عيار، مستعمل أو عملة (عيار 18، كاسر، يورو...)" else "Filter gold, used gold or currency (18K, used, EUR...)",
                                color = colors.textMuted,
                                fontSize = 12.sp
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                color = colors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(goldAccent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isArabic) "مسح البحث" else "Clear search",
                            tint = colors.textMuted,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { onSearchQueryChange("") }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SquareTableHeaderRow(
    sortColumn: SquareSortColumn,
    sortDirection: SquareSortDirection,
    selectedVenue: SquareVenueFilter,
    onToggleSort: (SquareSortColumn) -> Unit,
    isArabic: Boolean,
    colors: LiquidGlassColors
) {
    val nameLabel = if (isArabic) "الأصل / المصدر" else "Name / Source"
    val priceLabel = when (selectedVenue) {
        SquareVenueFilter.BANK -> if (isArabic) "سعر البنك" else "Bank Price"
        SquareVenueFilter.USD -> if (isArabic) "السعر $" else "Price USD"
        else -> if (isArabic) "آخر سعر" else "Last Price"
    }
    val changeLabel = if (isArabic) "التغير (24سا)" else "Change(%)"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SortableHeaderCell(
            text = nameLabel,
            active = sortColumn == SquareSortColumn.NAME,
            direction = if (sortColumn == SquareSortColumn.NAME) sortDirection else SquareSortDirection.NONE,
            alignment = Alignment.CenterStart,
            modifier = Modifier.weight(1.42f),
            colors = colors,
            onClick = { onToggleSort(SquareSortColumn.NAME) }
        )
        SortableHeaderCell(
            text = priceLabel,
            active = sortColumn == SquareSortColumn.PRICE,
            direction = if (sortColumn == SquareSortColumn.PRICE) sortDirection else SquareSortDirection.NONE,
            alignment = Alignment.CenterEnd,
            modifier = Modifier.weight(1.05f),
            colors = colors,
            onClick = { onToggleSort(SquareSortColumn.PRICE) }
        )
        Spacer(modifier = Modifier.width(8.dp))
        SortableHeaderCell(
            text = changeLabel,
            active = sortColumn == SquareSortColumn.CHANGE,
            direction = if (sortColumn == SquareSortColumn.CHANGE) sortDirection else SquareSortDirection.NONE,
            alignment = Alignment.CenterEnd,
            modifier = Modifier.widthIn(min = 72.dp, max = 94.dp),
            colors = colors,
            onClick = { onToggleSort(SquareSortColumn.CHANGE) }
        )
    }
}

@Composable
private fun SortableHeaderCell(
    text: String,
    active: Boolean,
    direction: SquareSortDirection,
    alignment: Alignment,
    modifier: Modifier,
    colors: LiquidGlassColors,
    onClick: () -> Unit
) {
    val typo = LocalAdaptiveTypography.current
    val goldAccent = if (colors.isDark) SquareGoldAccent else colors.adaptiveAmber
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 36.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        contentAlignment = alignment
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = text,
                color = if (active) goldAccent else colors.textMuted,
                fontSize = typo.bodyXs,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            SortTrianglesGlyph(
                activeDirection = if (active) direction else SquareSortDirection.NONE,
                activeColor = goldAccent,
                idleColor = colors.textMuted.copy(alpha = 0.65f)
            )
        }
    }
}

@Composable
private fun SortTrianglesGlyph(
    activeDirection: SquareSortDirection,
    activeColor: Color,
    idleColor: Color
) {
    Canvas(modifier = Modifier.size(width = 7.dp, height = 11.dp)) {
        val w = size.width
        val h = size.height
        val upColor = if (activeDirection == SquareSortDirection.ASC) activeColor else idleColor
        val downColor = if (activeDirection == SquareSortDirection.DESC) activeColor else idleColor

        val upPath = Path().apply {
            moveTo(w / 2f, 0.5f)
            lineTo(w, h * 0.40f)
            lineTo(0f, h * 0.40f)
            close()
        }
        drawPath(path = upPath, color = upColor)

        val downPath = Path().apply {
            moveTo(0f, h * 0.60f)
            lineTo(w, h * 0.60f)
            lineTo(w / 2f, h - 0.5f)
            close()
        }
        drawPath(path = downPath, color = downColor)
    }
}

@Composable
fun SquareExchangeTickerRow(
    row: SquareTickerRowModel,
    venueFilter: SquareVenueFilter,
    isPinned: Boolean,
    isExpanded: Boolean,
    isArabic: Boolean,
    colors: LiquidGlassColors,
    onRowClick: () -> Unit,
    onTogglePin: () -> Unit,
    onOpenInCalculator: () -> Unit
) {
    val typo = LocalAdaptiveTypography.current
    val layoutInfo = LocalAdaptiveLayoutInfo.current
    val tnumStyle = TextStyle(fontFeatureSettings = "tnum")
    val goldAccent = if (colors.isDark) SquareGoldAccent else colors.adaptiveAmber
    val usedGoldAccent = if (colors.isDark) UsedGoldAccent else UsedGoldLight
    val pinAccent = if (colors.isDark) PinHighlightColor else PinHighlightLight

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = goldAccent),
                onClick = onRowClick
            )
            .padding(horizontal = if (layoutInfo.isCompactPhone) 10.dp else 12.dp, vertical = 11.dp)
            .testTag(row.testTagId)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Icon + Symbol / Quote / Tag + Pin & Subtitle
            Row(
                modifier = Modifier.weight(1.42f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TickerLeadingEmblem(row = row, isArabic = isArabic, colors = colors)
                Spacer(modifier = Modifier.width(if (layoutInfo.isCompactPhone) 8.dp else 10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val (baseText, quoteText, tagText) = when (row) {
                            is SquareTickerRowModel.SpotGold -> Triple(
                                if (isArabic) "ذهب" else "XAU",
                                if (isArabic) "/ دولار" else "/USD",
                                if (isArabic) "فوري" else "Spot"
                            )
                            is SquareTickerRowModel.GoldKarat -> Triple(
                                if (row.item.isUsed) {
                                    if (isArabic) "مستعمل ${row.item.karat}" else "${row.item.karat}K Used"
                                } else {
                                    if (isArabic) "عيار ${row.item.karat}" else "${row.item.karat}K"
                                },
                                if (isArabic) {
                                    if (venueFilter == SquareVenueFilter.USD) "/ دولار" else "/ دج"
                                } else {
                                    if (venueFilter == SquareVenueFilter.USD) "/USD" else "/DZD"
                                },
                                if (row.item.isUsed) {
                                    when (venueFilter) {
                                        SquareVenueFilter.BANK -> if (isArabic) "كاسر • بنك" else "Scrap • Bank"
                                        SquareVenueFilter.USD -> if (isArabic) "الكاسر 1غ" else "Scrap 1g"
                                        else -> if (isArabic) "الكاسر" else "Scrap"
                                    }
                                } else {
                                    when (venueFilter) {
                                        SquareVenueFilter.BANK -> if (isArabic) "بنك" else "Bank"
                                        SquareVenueFilter.USD -> if (isArabic) "1 غ" else "1g"
                                        else -> if (isArabic) "سكوار" else "Square"
                                    }
                                }
                            )
                            is SquareTickerRowModel.CurrencyFx -> Triple(
                                if (isArabic) row.rate.nameAr else row.rate.code,
                                if (isArabic) "" else "/DZD",
                                when {
                                    venueFilter == SquareVenueFilter.BANK -> if (isArabic) "بنك" else "Bank"
                                    row.rate.parallelSellDzd > 0.0 -> if (isArabic) "سكوار" else "Square"
                                    else -> if (isArabic) "بنك" else "Bank"
                                }
                            )
                        }

                        val isUsedGoldRow = row is SquareTickerRowModel.GoldKarat && row.item.isUsed

                        Text(
                            text = baseText,
                            color = colors.textPrimary,
                            fontSize = typo.bodyLg,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (quoteText.isNotEmpty()) {
                            Text(
                                text = quoteText,
                                color = colors.textMuted,
                                fontSize = typo.bodyXs,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (isUsedGoldRow) usedGoldAccent.copy(alpha = 0.16f)
                                    else colors.glassSurface.copy(alpha = 0.9f)
                                )
                                .border(
                                    0.6.dp,
                                    if (isUsedGoldRow) usedGoldAccent.copy(alpha = 0.55f) else colors.glassBorderSubtle,
                                    RoundedCornerShape(4.dp)
                                )
                                .padding(horizontal = 5.dp, vertical = 1.5.dp)
                        ) {
                            Text(
                                text = tagText,
                                color = if (isUsedGoldRow) usedGoldAccent else colors.textSecondary,
                                fontSize = typo.caption,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isPinned) {
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = if (isArabic) "مثبت" else "Pinned",
                                tint = pinAccent,
                                modifier = Modifier
                                    .size(11.dp)
                                    .rotate(35f)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        val subtitle = when (row) {
                            is SquareTickerRowModel.SpotGold -> {
                                val label = if (isArabic) "أونصة ذهب" else "Gold Oz"
                                val src = if (isArabic) {
                                    row.sourceName.ifBlank { "سوق عالمي" }
                                        .replace("Yahoo Finance", "ياهو المالية", ignoreCase = true)
                                        .replace("ExchangeRate-API", "أسعار الصرف", ignoreCase = true)
                                } else {
                                    row.sourceName.ifBlank { "Global" }
                                }
                                "$label | $src"
                            }
                            is SquareTickerRowModel.GoldKarat -> {
                                val bankShort = if (row.item.pricePerGramDzdBank > 0.0) {
                                    isolateLtr(formatTickerCompact(row.item.pricePerGramDzdBank))
                                } else "--"
                                if (row.item.isUsed) {
                                    if (isArabic) "${isolateLtr(row.item.purityLabel)} | ذهب مستعمل • بنك $bankShort"
                                    else "${row.item.purityLabel} | Used Scrap • Bank $bankShort"
                                } else {
                                    if (isArabic) "${isolateLtr(row.item.purityLabel)} | بنك $bankShort"
                                    else "${row.item.purityLabel} | Bank $bankShort"
                                }
                            }
                            is SquareTickerRowModel.CurrencyFx -> {
                                val localizedLabel = if (isArabic) "مقابل الدينار" else row.rate.nameEn
                                if (row.rate.sourceCount > 0) {
                                    if (isArabic) "$localizedLabel | ${isolateLtr("${row.rate.sourceCount}×")}"
                                    else "$localizedLabel | ${row.rate.sourceCount}×"
                                } else {
                                    localizedLabel
                                }
                            }
                        }
                        Text(
                            text = subtitle,
                            color = colors.textMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Center-right: Last Price & Secondary Line (tabular)
            Column(
                modifier = Modifier.weight(1.05f),
                horizontalAlignment = Alignment.End
            ) {
                val perGramSuffix = if (isArabic) "/غ" else "/g"
                val dzdSuffix = if (isArabic) "دج" else "DZD"
                val (mainPriceText, subPriceText) = when (row) {
                    is SquareTickerRowModel.SpotGold -> {
                        val main = isolateLtr(formatTickerPrice(row.goldOzUsd))
                        val sub = isolateLtr("$${formatTickerPrice(row.usdPerGram24K)}$perGramSuffix")
                        main to sub
                    }
                    is SquareTickerRowModel.GoldKarat -> {
                        when (venueFilter) {
                            SquareVenueFilter.BANK -> {
                                val main = if (row.item.pricePerGramDzdBank > 0.0) {
                                    isolateLtr(formatTickerPrice(row.item.pricePerGramDzdBank))
                                } else "---"
                                val sub = isolateLtr("$${formatTickerPrice(row.item.pricePerGramUsd)}$perGramSuffix")
                                main to sub
                            }
                            SquareVenueFilter.USD -> {
                                val main = isolateLtr("$${formatTickerPrice(row.item.pricePerGramUsd)}")
                                val sub = "${isolateLtr(formatTickerCompact(row.item.pricePerGramDzdParallel))} $dzdSuffix"
                                main to sub
                            }
                            else -> {
                                val main = if (row.item.pricePerGramDzdParallel > 0.0) {
                                    isolateLtr(formatTickerPrice(row.item.pricePerGramDzdParallel))
                                } else "---"
                                val sub = isolateLtr("$${formatTickerPrice(row.item.pricePerGramUsd)}$perGramSuffix")
                                main to sub
                            }
                        }
                    }
                    is SquareTickerRowModel.CurrencyFx -> {
                        when (venueFilter) {
                            SquareVenueFilter.BANK -> {
                                val main = if (row.rate.bankRateDzd > 0.0) isolateLtr(formatTickerPrice(row.rate.bankRateDzd)) else "---"
                                val sub = if (row.rate.parallelSellDzd > 0.0) {
                                    "${if (isArabic) "سكوار" else "Sq"} ${isolateLtr(formatTickerCompact(row.rate.parallelSellDzd))}"
                                } else "---"
                                main to sub
                            }
                            else -> {
                                val main = when {
                                    row.rate.parallelSellDzd > 0.0 -> isolateLtr(formatTickerPrice(row.rate.parallelSellDzd))
                                    row.rate.bankRateDzd > 0.0 -> isolateLtr(formatTickerPrice(row.rate.bankRateDzd))
                                    else -> "---"
                                }
                                val sub = when {
                                    row.rate.parallelBuyDzd > 0.0 && row.rate.bankRateDzd > 0.0 -> {
                                        if (isArabic) "شراء ${isolateLtr(formatTickerCompact(row.rate.parallelBuyDzd))}"
                                        else "Buy ${formatTickerCompact(row.rate.parallelBuyDzd)}"
                                    }
                                    row.rate.bankRateDzd > 0.0 -> "${if (isArabic) "بنك" else "Bank"} ${isolateLtr(formatTickerCompact(row.rate.bankRateDzd))}"
                                    else -> "---"
                                }
                                main to sub
                            }
                        }
                    }
                }

                Text(
                    text = mainPriceText,
                    color = colors.textPrimary,
                    fontSize = typo.bodyLg,
                    fontWeight = FontWeight.ExtraBold,
                    style = tnumStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subPriceText,
                    color = colors.textMuted,
                    fontSize = typo.bodyXs,
                    fontWeight = FontWeight.Medium,
                    style = tnumStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Far-right: 24h % price change vs previous day's closing price
            val pillValue = row.changeOrSpreadValue
            val hasValidMetric = when (row) {
                is SquareTickerRowModel.SpotGold -> row.goldOzUsd > 0.0
                is SquareTickerRowModel.GoldKarat -> row.primaryNumericPrice > 0.0
                is SquareTickerRowModel.CurrencyFx -> row.primaryNumericPrice > 0.0 && (row.hasBaseline || abs(pillValue) > 0.0001)
            }

            val isPositive = pillValue > 0.005
            val isNegative = pillValue < -0.005
            val pillColor = when {
                !hasValidMetric -> colors.glassSurface
                isPositive -> TickerGreenPill
                isNegative -> TickerRedPill
                else -> TickerNeutralPill
            }
            val pctChar = if (isArabic) "٪" else "%"
            val pillLabel = when {
                !hasValidMetric -> "--"
                !isPositive && !isNegative -> isolateLtr("0.00$pctChar")
                else -> {
                    val sign = if (isPositive) "+" else ""
                    val decimals = if (abs(pillValue) >= 100.0) 1 else 2
                    isolateLtr("$sign${String.format(Locale.US, "%.${decimals}f", pillValue)}$pctChar")
                }
            }

            Box(
                modifier = Modifier
                    .widthIn(min = 72.dp, max = 94.dp)
                    .defaultMinSize(minHeight = 32.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(pillColor)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = pillLabel,
                    color = if (hasValidMetric) Color.White else colors.textMuted,
                    fontSize = typo.bodySm,
                    fontWeight = FontWeight.Bold,
                    style = tnumStyle,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Smooth expandable breakdown & actions tray
        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            TickerExpandedTray(
                row = row,
                isPinned = isPinned,
                isArabic = isArabic,
                colors = colors,
                onTogglePin = onTogglePin,
                onOpenInCalculator = onOpenInCalculator
            )
        }
    }
}

@Composable
private fun TickerLeadingEmblem(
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
private fun TickerExpandedTray(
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


