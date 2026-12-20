package com.example.ui.components

import androidx.compose.ui.graphics.Color
import com.example.market.CurrencySquareRate
import com.example.market.GoldKaratPrice
import com.example.market.SquareMarketCatalog
import com.example.market.SquareMarketSnapshot
import com.example.market.TROY_OUNCE_IN_GRAMS
import java.text.NumberFormat
import java.util.Locale

enum class SquarePrimaryTab {
    ALL,
    FAVORITES,
    GOLD,
    USED_GOLD,
    CURRENCIES,
    CALC
}

enum class SquareVenueFilter {
    ALL,
    SQUARE,
    BANK,
    USD
}

enum class SquareSortColumn {
    DEFAULT,
    NAME,
    PRICE,
    CHANGE
}

enum class SquareSortDirection {
    NONE,
    DESC,
    ASC
}

sealed interface SquareTickerRowModel {
    val id: String
    val sortName: String
    val primaryNumericPrice: Double
    val changeOrSpreadValue: Double
    val testTagId: String

    data class SpotGold(
        override val id: String = "XAU_SPOT",
        val goldOzUsd: Double,
        val change24hPct: Double,
        val previousGoldOzUsd: Double = 0.0,
        val hasBaseline: Boolean = false,
        val usdPerGram24K: Double,
        val dzdPerGram24KParallel: Double,
        val dzdPerGram24KBank: Double,
        val sourceName: String,
        val sourceCount: Int,
        override val primaryNumericPrice: Double,
        override val changeOrSpreadValue: Double,
        override val sortName: String = "XAU",
        override val testTagId: String = "square_spot_xau"
    ) : SquareTickerRowModel

    data class GoldKarat(
        override val id: String,
        val item: GoldKaratPrice,
        val change24hPct: Double,
        val previousPrice: Double = 0.0,
        val hasBaseline: Boolean = false,
        val sourceName: String,
        override val primaryNumericPrice: Double,
        override val changeOrSpreadValue: Double,
        override val sortName: String,
        override val testTagId: String = if (item.isUsed) "square_used_karat_${item.karat}" else "square_karat_${item.karat}"
    ) : SquareTickerRowModel

    data class CurrencyFx(
        override val id: String,
        val rate: CurrencySquareRate,
        val spreadPct: Double,
        val spreadDzd: Double,
        val change24hPct: Double = 0.0,
        val previousPriceDzd: Double = 0.0,
        val hasBaseline: Boolean = false,
        val accentColor: Color,
        override val primaryNumericPrice: Double,
        override val changeOrSpreadValue: Double,
        override val sortName: String = rate.code,
        override val testTagId: String = "square_currency_${rate.code}"
    ) : SquareTickerRowModel
}

val SquareGoldAccent = Color(0xFFF5B700)
internal val UsedGoldAccent = Color(0xFFE08E26)
internal val UsedGoldLight = Color(0xFF9A3412)

fun buildSquareTickerRows(
    snapshot: SquareMarketSnapshot,
    primaryTab: SquarePrimaryTab,
    venueFilter: SquareVenueFilter,
    pinnedIds: Set<String>,
    searchQuery: String
): List<SquareTickerRowModel> {
    val rows = mutableListOf<SquareTickerRowModel>()

    val goldOz = snapshot.goldOzUsd
    if (goldOz > 0.0 && (primaryTab == SquarePrimaryTab.ALL || primaryTab == SquarePrimaryTab.FAVORITES || primaryTab == SquarePrimaryTab.GOLD)) {
        val pure24 = snapshot.goldKarats.firstOrNull { it.karat == 24 }
        val usdPerGram = pure24?.pricePerGramUsd ?: (goldOz / TROY_OUNCE_IN_GRAMS)
        rows.add(
            SquareTickerRowModel.SpotGold(
                goldOzUsd = goldOz,
                change24hPct = snapshot.gold24hChangePercent,
                previousGoldOzUsd = snapshot.previousGoldOzUsd,
                hasBaseline = snapshot.hasGold24hBaseline,
                usdPerGram24K = usdPerGram,
                dzdPerGram24KParallel = pure24?.pricePerGramDzdParallel ?: 0.0,
                dzdPerGram24KBank = pure24?.pricePerGramDzdBank ?: 0.0,
                sourceName = snapshot.goldSource,
                sourceCount = snapshot.goldSourceCount,
                primaryNumericPrice = goldOz,
                changeOrSpreadValue = snapshot.gold24hChangePercent
            )
        )
    }

    if (primaryTab == SquarePrimaryTab.ALL || primaryTab == SquarePrimaryTab.FAVORITES || primaryTab == SquarePrimaryTab.GOLD) {
        snapshot.goldKarats.forEach { k ->
            val numericPrice = when (venueFilter) {
                SquareVenueFilter.BANK -> k.pricePerGramDzdBank
                SquareVenueFilter.USD -> k.pricePerGramUsd
                else -> if (k.pricePerGramDzdParallel > 0.0) k.pricePerGramDzdParallel else k.pricePerGramDzdBank
            }
            val (changePct, prevKaratPrice, hasKaratBase) = when (venueFilter) {
                SquareVenueFilter.BANK -> if (k.has24hBaseline && k.previousGramDzdBank > 0.0) {
                    Triple(k.change24hBankPercent, k.previousGramDzdBank, true)
                } else {
                    Triple(snapshot.gold24hChangePercent, 0.0, false)
                }
                SquareVenueFilter.USD -> if (k.has24hBaseline && k.previousGramUsd > 0.0) {
                    Triple(k.change24hUsdPercent, k.previousGramUsd, true)
                } else {
                    Triple(snapshot.gold24hChangePercent, 0.0, false)
                }
                else -> if (k.has24hBaseline && k.previousGramDzdParallel > 0.0 && k.pricePerGramDzdParallel > 0.0) {
                    Triple(k.change24hParallelPercent, k.previousGramDzdParallel, true)
                } else if (k.has24hBaseline && k.previousGramDzdBank > 0.0) {
                    Triple(k.change24hBankPercent, k.previousGramDzdBank, true)
                } else {
                    Triple(snapshot.gold24hChangePercent, 0.0, false)
                }
            }
            rows.add(
                SquareTickerRowModel.GoldKarat(
                    id = "XAU_${k.karat}K",
                    item = k,
                    change24hPct = changePct,
                    previousPrice = prevKaratPrice,
                    hasBaseline = hasKaratBase,
                    sourceName = snapshot.goldSource,
                    primaryNumericPrice = numericPrice,
                    changeOrSpreadValue = changePct,
                    sortName = "XAU${k.karat.toString().padStart(2, '0')}K"
                )
            )
        }
    }

    if (primaryTab == SquarePrimaryTab.ALL || primaryTab == SquarePrimaryTab.FAVORITES || primaryTab == SquarePrimaryTab.GOLD || primaryTab == SquarePrimaryTab.USED_GOLD) {
        val usedList = if (primaryTab == SquarePrimaryTab.USED_GOLD) {
            snapshot.usedGoldKarats.ifEmpty { SquareMarketCatalog.deriveUsedGoldKarats(snapshot.goldKarats) }
        } else {
            snapshot.usedGoldKarats
        }
        usedList.forEach { rawK ->
            val k = if (rawK.isUsed) rawK else rawK.copy(isUsed = true)
            val numericPrice = when (venueFilter) {
                SquareVenueFilter.BANK -> k.pricePerGramDzdBank
                SquareVenueFilter.USD -> k.pricePerGramUsd
                else -> if (k.pricePerGramDzdParallel > 0.0) k.pricePerGramDzdParallel else k.pricePerGramDzdBank
            }
            val (changePct, prevKaratPrice, hasKaratBase) = when (venueFilter) {
                SquareVenueFilter.BANK -> if (k.has24hBaseline && k.previousGramDzdBank > 0.0) {
                    Triple(k.change24hBankPercent, k.previousGramDzdBank, true)
                } else {
                    Triple(snapshot.gold24hChangePercent, 0.0, false)
                }
                SquareVenueFilter.USD -> if (k.has24hBaseline && k.previousGramUsd > 0.0) {
                    Triple(k.change24hUsdPercent, k.previousGramUsd, true)
                } else {
                    Triple(snapshot.gold24hChangePercent, 0.0, false)
                }
                else -> if (k.has24hBaseline && k.previousGramDzdParallel > 0.0 && k.pricePerGramDzdParallel > 0.0) {
                    Triple(k.change24hParallelPercent, k.previousGramDzdParallel, true)
                } else if (k.has24hBaseline && k.previousGramDzdBank > 0.0) {
                    Triple(k.change24hBankPercent, k.previousGramDzdBank, true)
                } else {
                    Triple(snapshot.gold24hChangePercent, 0.0, false)
                }
            }
            rows.add(
                SquareTickerRowModel.GoldKarat(
                    id = "XAU_USED_${k.karat}K",
                    item = k,
                    change24hPct = changePct,
                    previousPrice = prevKaratPrice,
                    hasBaseline = hasKaratBase,
                    sourceName = snapshot.goldSource,
                    primaryNumericPrice = numericPrice,
                    changeOrSpreadValue = changePct,
                    sortName = "XAU_USED_${k.karat.toString().padStart(2, '0')}K"
                )
            )
        }
    }

    if (primaryTab == SquarePrimaryTab.ALL || primaryTab == SquarePrimaryTab.FAVORITES || primaryTab == SquarePrimaryTab.CURRENCIES) {
        snapshot.currencies.forEach { fx ->
            val hasBoth = fx.parallelSellDzd > 0.0 && fx.bankRateDzd > 0.0
            val spreadDzd = if (hasBoth) fx.parallelSellDzd - fx.bankRateDzd else 0.0
            val spreadPct = if (hasBoth && fx.bankRateDzd > 0.0) (spreadDzd / fx.bankRateDzd) * 100.0 else 0.0
            val isBankVenue = venueFilter == SquareVenueFilter.BANK
            val numericPrice = if (isBankVenue) {
                fx.bankRateDzd
            } else {
                if (fx.parallelSellDzd > 0.0) fx.parallelSellDzd else fx.bankRateDzd
            }
            val (changePct, prevFxPrice) = when {
                isBankVenue -> fx.change24hBankPercent to fx.previousBankRateDzd
                fx.parallelSellDzd > 0.0 -> fx.change24hParallelPercent to fx.previousParallelSellDzd
                else -> fx.change24hBankPercent to fx.previousBankRateDzd
            }
            val hasFxBaseline = fx.has24hBaseline && prevFxPrice > 0.0
            val accentHex = SquareMarketCatalog.findCurrencySpec(fx.code)?.accentHex ?: 0xFF38BDF8
            rows.add(
                SquareTickerRowModel.CurrencyFx(
                    id = fx.code,
                    rate = fx,
                    spreadPct = spreadPct,
                    spreadDzd = spreadDzd,
                    change24hPct = changePct,
                    previousPriceDzd = prevFxPrice,
                    hasBaseline = hasFxBaseline,
                    accentColor = Color(accentHex),
                    primaryNumericPrice = numericPrice,
                    changeOrSpreadValue = changePct
                )
            )
        }
    }

    val afterFavFilter = if (primaryTab == SquarePrimaryTab.FAVORITES) {
        rows.filter { it.id in pinnedIds }
    } else {
        rows
    }

    val cleanQuery = searchQuery.trim().lowercase(Locale.US)
    if (cleanQuery.isEmpty()) return afterFavFilter

    return afterFavFilter.filter { row ->
        when (row) {
            is SquareTickerRowModel.SpotGold ->
                "xau".contains(cleanQuery) || "gold".contains(cleanQuery) || "ذهب".contains(cleanQuery) || "اونصة".contains(cleanQuery)
            is SquareTickerRowModel.GoldKarat ->
                "${row.item.karat}k".contains(cleanQuery) ||
                    row.item.titleEn.lowercase(Locale.US).contains(cleanQuery) ||
                    row.item.titleAr.contains(cleanQuery) ||
                    (row.item.isUsed && ("used".contains(cleanQuery) || "scrap".contains(cleanQuery) || "مستعمل".contains(cleanQuery) || "كاسر".contains(cleanQuery)))
            is SquareTickerRowModel.CurrencyFx ->
                row.rate.code.lowercase(Locale.US).contains(cleanQuery) ||
                    row.rate.nameEn.lowercase(Locale.US).contains(cleanQuery) ||
                    row.rate.nameAr.contains(cleanQuery)
        }
    }
}

fun sortSquareTickerRows(
    rows: List<SquareTickerRowModel>,
    sortColumn: SquareSortColumn,
    sortDirection: SquareSortDirection,
    pinnedIds: Set<String>
): List<SquareTickerRowModel> {
    if (sortColumn == SquareSortColumn.DEFAULT || sortDirection == SquareSortDirection.NONE) {
        return rows.sortedByDescending { it.id in pinnedIds }
    }
    return when (sortColumn) {
        SquareSortColumn.NAME -> {
            if (sortDirection == SquareSortDirection.ASC) rows.sortedBy { it.sortName }
            else rows.sortedByDescending { it.sortName }
        }
        SquareSortColumn.PRICE -> {
            if (sortDirection == SquareSortDirection.DESC) rows.sortedByDescending { it.primaryNumericPrice }
            else rows.sortedBy { it.primaryNumericPrice }
        }
        SquareSortColumn.CHANGE -> {
            if (sortDirection == SquareSortDirection.DESC) rows.sortedByDescending { it.changeOrSpreadValue }
            else rows.sortedBy { it.changeOrSpreadValue }
        }
        SquareSortColumn.DEFAULT -> rows
    }
}

fun formatTickerPrice(amount: Double): String {
    if (amount <= 0.0) return "---"
    val nf = NumberFormat.getNumberInstance(Locale.US).apply {
        val decimals = when {
            amount >= 10_000.0 -> 0
            amount >= 100.0 -> 2
            else -> 2
        }
        minimumFractionDigits = decimals
        maximumFractionDigits = decimals
    }
    return nf.format(amount)
}

fun formatTickerCompact(amount: Double): String {
    if (amount <= 0.0) return "---"
    val nf = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = if (amount < 100.0) 2 else 0
        maximumFractionDigits = if (amount < 100.0) 2 else 1
    }
    return nf.format(amount)
}
