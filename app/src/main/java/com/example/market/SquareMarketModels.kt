package com.example.market

import com.squareup.moshi.JsonClass

const val DEFAULT_SQUARE_SYNC_INTERVAL_MINUTES = 60
const val SQUARE_REFRESH_INTERVAL_MILLIS = DEFAULT_SQUARE_SYNC_INTERVAL_MINUTES * 60_000L // 1 hour
val SQUARE_SYNC_INTERVAL_OPTIONS_MINUTES = listOf(5, 15, 30, 60, 180, 360, 720, 1440, 0)
const val SQUARE_SNAPSHOT_VERSION = 4
const val TROY_OUNCE_IN_GRAMS = 31.1034768
const val USED_GOLD_MELT_FACTOR = 0.95

data class HardCurrencySpec(
    val code: String,
    val nameEn: String,
    val nameAr: String,
    val flag: String,
    val symbol: String,
    val accentHex: Long
)

@JsonClass(generateAdapter = true)
data class GoldKaratPrice(
    val karat: Int,
    val purityLabel: String,
    val titleEn: String,
    val titleAr: String,
    val pricePerGramUsd: Double,
    val pricePerGramDzdParallel: Double,
    val pricePerGramDzdBank: Double,
    val change24hParallelPercent: Double = 0.0,
    val change24hBankPercent: Double = 0.0,
    val change24hUsdPercent: Double = 0.0,
    val previousGramDzdParallel: Double = 0.0,
    val previousGramDzdBank: Double = 0.0,
    val previousGramUsd: Double = 0.0,
    val has24hBaseline: Boolean = false,
    val isUsed: Boolean = false
)

@JsonClass(generateAdapter = true)
data class CurrencySquareRate(
    val code: String,
    val nameEn: String,
    val nameAr: String,
    val flag: String,
    val symbol: String,
    val bankRateDzd: Double,
    val parallelBuyDzd: Double,
    val parallelSellDzd: Double,
    val parallelSource: String = "",
    val sourceCount: Int = 0,
    val change24hParallelPercent: Double = 0.0,
    val change24hBankPercent: Double = 0.0,
    val previousParallelSellDzd: Double = 0.0,
    val previousBankRateDzd: Double = 0.0,
    val has24hBaseline: Boolean = false
)

@JsonClass(generateAdapter = true)
data class SquareMarketSnapshot(
    val version: Int = SQUARE_SNAPSHOT_VERSION,
    val goldOzUsd: Double = 0.0,
    val gold24hChangePercent: Double = 0.0,
    val goldSource: String = "",
    val bankSource: String = "",
    val parallelSource: String = "",
    val goldSourceCount: Int = 0,
    val bankSourceCount: Int = 0,
    val parallelSourceCount: Int = 0,
    val goldKarats: List<GoldKaratPrice> = emptyList(),
    val usedGoldKarats: List<GoldKaratPrice> = emptyList(),
    val currencies: List<CurrencySquareRate> = emptyList(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val previousGoldOzUsd: Double = 0.0,
    val hasGold24hBaseline: Boolean = false,
    val baselinePreviousDateKey: String = ""
)

@JsonClass(generateAdapter = true)
data class SquareAssetPricePoint(
    val primaryPrice: Double = 0.0,
    val secondaryPrice: Double = 0.0,
    val usdPrice: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class SquareDailyBaselineState(
    val previousDayDate: String = "",
    val previousDayPrices: Map<String, SquareAssetPricePoint> = emptyMap(),
    val isPreviousDayFromPriorDate: Boolean = false,
    val currentDayDate: String = "",
    val currentDayLatestPrices: Map<String, SquareAssetPricePoint> = emptyMap(),
    val currentDayUpdatedAtMillis: Long = 0L
)

data class GoldSpotQuote(
    val priceOzUsd: Double,
    val change24hPercent: Double,
    val source: String
)

data class ParallelPairQuote(
    val buyDzd: Double,
    val sellDzd: Double,
    val source: String = ""
)

enum class SquareSourceCategory {
    GOLD,
    BANK,
    PARALLEL
}

data class SquareMarketSourceSpec(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val domain: String,
    val category: SquareSourceCategory,
    val isNewMajor: Boolean = false,
    val secondaryTagEn: String = "",
    val secondaryTagAr: String = ""
)
