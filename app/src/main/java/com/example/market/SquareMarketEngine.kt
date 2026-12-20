package com.example.market

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

object SquareMarketCatalog {
    const val SOURCE_GOLDPRICE_ORG = "goldprice_org"
    const val SOURCE_GOLD_API = "gold_api"
    const val SOURCE_YAHOO_FINANCE = "yahoo_finance"
    const val SOURCE_BINANCE_PAXG = "binance_paxg"
    const val SOURCE_COINGECKO = "coingecko"
    const val SOURCE_KRAKEN_GOLD = "kraken_gold"

    const val SOURCE_OPEN_ER_API = "open_er_api"
    const val SOURCE_FAWAZ_CURRENCY = "fawaz_currency_api"
    const val SOURCE_FLOATRATES = "floatrates"
    const val SOURCE_EXCHANGERATE_API_V4 = "exchangerate_api_v4"
    const val SOURCE_FXRATES_API = "fxrates_api"

    const val SOURCE_BINANCE_P2P = "binance_p2p"
    const val SOURCE_OKX_MARKET = "okx_market"
    const val SOURCE_BYBIT_MARKET = "bybit_market"
    const val SOURCE_DEVISESQUARE = "devisesquare"
    const val SOURCE_FOREXALGERIE = "forexalgerie"
    const val SOURCE_EURODZ = "eurodz"
    const val SOURCE_ALGERIANDINAR = "algeriandinar"

    val availableSources: List<SquareMarketSourceSpec> = listOf(
        // Gold Spot
        SquareMarketSourceSpec(
            id = SOURCE_GOLDPRICE_ORG,
            nameEn = "GoldPrice.org",
            nameAr = "غولد برايس",
            domain = "goldprice.org",
            category = SquareSourceCategory.GOLD
        ),
        SquareMarketSourceSpec(
            id = SOURCE_GOLD_API,
            nameEn = "Gold-API",
            nameAr = "غولد إيه بي آي",
            domain = "api.gold-api.com",
            category = SquareSourceCategory.GOLD
        ),
        SquareMarketSourceSpec(
            id = SOURCE_YAHOO_FINANCE,
            nameEn = "Yahoo Finance",
            nameAr = "ياهو المالية",
            domain = "finance.yahoo.com",
            category = SquareSourceCategory.GOLD
        ),
        SquareMarketSourceSpec(
            id = SOURCE_BINANCE_PAXG,
            nameEn = "Binance Spot (PAXG)",
            nameAr = "بينانس الفوري (ذهب)",
            domain = "api.binance.com",
            category = SquareSourceCategory.GOLD
        ),
        SquareMarketSourceSpec(
            id = SOURCE_COINGECKO,
            nameEn = "CoinGecko",
            nameAr = "كوين غيكو",
            domain = "api.coingecko.com",
            category = SquareSourceCategory.GOLD
        ),
        SquareMarketSourceSpec(
            id = SOURCE_KRAKEN_GOLD,
            nameEn = "Kraken",
            nameAr = "كراكن العالمية",
            domain = "api.kraken.com",
            category = SquareSourceCategory.GOLD,
            isNewMajor = true
        ),

        // Official Bank FX
        SquareMarketSourceSpec(
            id = SOURCE_OPEN_ER_API,
            nameEn = "Open ER-API",
            nameAr = "أوبن إي آر للبنوك",
            domain = "open.er-api.com",
            category = SquareSourceCategory.BANK
        ),
        SquareMarketSourceSpec(
            id = SOURCE_FAWAZ_CURRENCY,
            nameEn = "Currency-API",
            nameAr = "شبكة العملات المفتوحة",
            domain = "currency-api.pages.dev",
            category = SquareSourceCategory.BANK,
            secondaryTagEn = "Bank + Gold",
            secondaryTagAr = "بنك + ذهب"
        ),
        SquareMarketSourceSpec(
            id = SOURCE_FLOATRATES,
            nameEn = "FloatRates",
            nameAr = "فلوت ريتس",
            domain = "floatrates.com",
            category = SquareSourceCategory.BANK
        ),
        SquareMarketSourceSpec(
            id = SOURCE_EXCHANGERATE_API_V4,
            nameEn = "ExchangeRate-API",
            nameAr = "إكستشينج ريت الدولية",
            domain = "api.exchangerate-api.com",
            category = SquareSourceCategory.BANK,
            isNewMajor = true
        ),
        SquareMarketSourceSpec(
            id = SOURCE_FXRATES_API,
            nameEn = "FXRatesAPI",
            nameAr = "أف إكس ريتس",
            domain = "api.fxratesapi.com",
            category = SquareSourceCategory.BANK,
            isNewMajor = true
        ),

        // Parallel & Algerian Square
        SquareMarketSourceSpec(
            id = SOURCE_BINANCE_P2P,
            nameEn = "Binance P2P",
            nameAr = "بينانس الموازي",
            domain = "p2p.binance.com",
            category = SquareSourceCategory.PARALLEL
        ),
        SquareMarketSourceSpec(
            id = SOURCE_OKX_MARKET,
            nameEn = "OKX",
            nameAr = "أو كيه إكس",
            domain = "okx.com",
            category = SquareSourceCategory.PARALLEL,
            isNewMajor = true,
            secondaryTagEn = "P2P + Gold",
            secondaryTagAr = "موازي + ذهب"
        ),
        SquareMarketSourceSpec(
            id = SOURCE_BYBIT_MARKET,
            nameEn = "Bybit",
            nameAr = "بايبت",
            domain = "bybit.com",
            category = SquareSourceCategory.PARALLEL,
            isNewMajor = true,
            secondaryTagEn = "P2P + Gold",
            secondaryTagAr = "موازي + ذهب"
        ),
        SquareMarketSourceSpec(
            id = SOURCE_DEVISESQUARE,
            nameEn = "DeviseSquare",
            nameAr = "دوفيز سكوار",
            domain = "devisesquare.com",
            category = SquareSourceCategory.PARALLEL
        ),
        SquareMarketSourceSpec(
            id = SOURCE_FOREXALGERIE,
            nameEn = "ForexAlgérie",
            nameAr = "فوركس الجزائر",
            domain = "forexalgerie.com",
            category = SquareSourceCategory.PARALLEL
        ),
        SquareMarketSourceSpec(
            id = SOURCE_EURODZ,
            nameEn = "EuroDZ",
            nameAr = "يورو ديزاد",
            domain = "eurodz.com",
            category = SquareSourceCategory.PARALLEL
        ),
        SquareMarketSourceSpec(
            id = SOURCE_ALGERIANDINAR,
            nameEn = "AlgerianDinar",
            nameAr = "الدينار الجزائري",
            domain = "algerian-dinar.com",
            category = SquareSourceCategory.PARALLEL
        )
    )

    val ALL_SOURCE_IDS: Set<String> = availableSources.map { it.id }.toSet()

    val DEFAULT_REFERENCE_BANK_RATES: Map<String, Double> = mapOf(
        "EUR" to 145.0,
        "USD" to 134.0,
        "GBP" to 170.0,
        "CAD" to 96.0,
        "CHF" to 152.0,
        "TRY" to 4.0,
        "AED" to 36.5,
        "SAR" to 35.7,
        "TND" to 43.0,
        "MAD" to 13.5
    )

    fun localizeSquareSourceLabel(source: String, isArabic: Boolean): String {
        if (!isArabic || source.isBlank()) return source
        return source
            .replace("Binance P2P USDT", "بينانس الموازي (تيثر)", ignoreCase = true)
            .replace("Binance P2P USDC", "بينانس الموازي (دولار رقمي)", ignoreCase = true)
            .replace("Binance P2P", "بينانس الموازي", ignoreCase = true)
            .replace("Binance PAXG", "بينانس الفوري", ignoreCase = true)
            .replace("Binance", "بينانس", ignoreCase = true)
            .replace("OKX P2P USDT", "أو كيه إكس الموازي", ignoreCase = true)
            .replace("OKX XAUT", "أو كيه إكس للذهب", ignoreCase = true)
            .replace("OKX", "أو كيه إكس", ignoreCase = true)
            .replace("Bybit P2P USDT", "بايبت الموازي", ignoreCase = true)
            .replace("Bybit PAXG", "بايبت للذهب", ignoreCase = true)
            .replace("Bybit", "بايبت", ignoreCase = true)
            .replace("Kraken", "كراكن", ignoreCase = true)
            .replace("ExchangeRate-API", "إكستشينج ريت", ignoreCase = true)
            .replace("FXRatesAPI", "أف إكس ريتس", ignoreCase = true)
            .replace("Open ER-API", "أوبن إي آر", ignoreCase = true)
            .replace("Currency-Pages", "شبكة العملات", ignoreCase = true)
            .replace("Currency-API", "شبكة العملات", ignoreCase = true)
            .replace("FloatRates", "فلوت ريتس", ignoreCase = true)
            .replace("GoldPrice.org", "غولد برايس", ignoreCase = true)
            .replace("Gold-API", "غولد إيه بي آي", ignoreCase = true)
            .replace("Yahoo Finance", "ياهو المالية", ignoreCase = true)
            .replace("CoinGecko", "كوين غيكو", ignoreCase = true)
            .replace("DeviseSquare", "دوفيز سكوار", ignoreCase = true)
            .replace("ForexAlgérie", "فوركس الجزائر", ignoreCase = true)
            .replace("EuroDZ", "يورو ديزاد", ignoreCase = true)
            .replace("AlgerianDinar", "الدينار الجزائري", ignoreCase = true)
            .replace("FX Cross", "معادلة الصرف", ignoreCase = true)
            .replace("P2P/Square", "الموازي/السكوار", ignoreCase = true)
            .replace("sites", "مواقع", ignoreCase = true)
    }

    val karats: List<Triple<Int, String, Pair<String, String>>> = listOf(
        Triple(24, "99.9%", "24K Pure Gold" to "عيار 24 (ذهب خالص)"),
        Triple(22, "91.6%", "22K Gold" to "عيار 22"),
        Triple(21, "87.5%", "21K Gold" to "عيار 21"),
        Triple(18, "75.0%", "18K Local Jewelry" to "عيار 18 (الذهب المحلي)"),
        Triple(14, "58.3%", "14K Gold" to "عيار 14"),
        Triple(9, "37.5%", "9K Gold" to "عيار 9")
    )

    val usedKarats: List<Triple<Int, String, Pair<String, String>>> = listOf(
        Triple(24, "99.9%", "24K Used / Scrap" to "ذهب مستعمل عيار 24 (الكاسر)"),
        Triple(22, "91.6%", "22K Used Gold" to "ذهب مستعمل عيار 22"),
        Triple(21, "87.5%", "21K Used Gold" to "ذهب مستعمل عيار 21"),
        Triple(18, "75.0%", "18K Used Jewelry (Scrap)" to "ذهب مستعمل عيار 18 (الكاسر)"),
        Triple(14, "58.3%", "14K Used Gold" to "ذهب مستعمل عيار 14"),
        Triple(9, "37.5%", "9K Used Gold" to "ذهب مستعمل عيار 9")
    )

    val trackedCurrencies: List<HardCurrencySpec> = listOf(
        HardCurrencySpec("EUR", "Euro", "اليورو الأوروبي", "🇪🇺", "€", 0xFF38BDF8),
        HardCurrencySpec("USD", "US Dollar", "الدولار الأمريكي", "🇺🇸", "$", 0xFF10B981),
        HardCurrencySpec("GBP", "British Pound", "الجنيه الإسترليني", "🇬🇧", "£", 0xFF818CF8),
        HardCurrencySpec("CAD", "Canadian Dollar", "الدولار الكندي", "🇨🇦", "C$", 0xFFF43F5E),
        HardCurrencySpec("CHF", "Swiss Franc", "الفرنك السويسري", "🇨🇭", "CHF", 0xFFFB7185),
        HardCurrencySpec("TRY", "Turkish Lira", "الليرة التركية", "🇹🇷", "₺", 0xFFF59E0B),
        HardCurrencySpec("AED", "UAE Dirham", "الدرهم الإماراتي", "🇦🇪", "د.إ", 0xFF34D399),
        HardCurrencySpec("SAR", "Saudi Riyal", "الريال السعودي", "🇸🇦", "ر.س", 0xFF22C55E),
        HardCurrencySpec("TND", "Tunisian Dinar", "الدينار التونسي", "🇹🇳", "د.ت", 0xFFEF4444),
        HardCurrencySpec("MAD", "Moroccan Dirham", "الدرهم المغربي", "🇲🇦", "د.م", 0xFFF97316)
    )

    fun findCurrencySpec(code: String): HardCurrencySpec? =
        trackedCurrencies.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) }

    fun shouldRefresh(
        lastSyncMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        intervalMinutes: Int = DEFAULT_SQUARE_SYNC_INTERVAL_MINUTES
    ): Boolean {
        if (lastSyncMillis <= 0L) return true
        if (intervalMinutes <= 0) return false
        val intervalMillis = intervalMinutes.toLong() * 60_000L
        return (nowMillis - lastSyncMillis) >= intervalMillis
    }

    fun dayKeyForMillis(
        millis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun needsDailyRollover(
        storedBaselineJson: String,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Boolean {
        if (storedBaselineJson.isBlank()) return true
        val state = SquareMarketCodec.parseBaselineState(storedBaselineJson) ?: return true
        if (state.currentDayDate.isBlank()) return true
        val todayKey = dayKeyForMillis(nowMillis, timeZone)
        return todayKey > state.currentDayDate
    }

    private fun mergeAssetPricePoint(
        older: SquareAssetPricePoint?,
        newer: SquareAssetPricePoint
    ): SquareAssetPricePoint {
        if (older == null) return newer
        return SquareAssetPricePoint(
            primaryPrice = if (newer.primaryPrice > 0.0) newer.primaryPrice else older.primaryPrice,
            secondaryPrice = if (newer.secondaryPrice > 0.0) newer.secondaryPrice else older.secondaryPrice,
            usdPrice = if (newer.usdPrice > 0.0) newer.usdPrice else older.usdPrice
        )
    }

    private fun mergePriceMaps(
        older: Map<String, SquareAssetPricePoint>,
        newer: Map<String, SquareAssetPricePoint>
    ): Map<String, SquareAssetPricePoint> {
        val merged = LinkedHashMap<String, SquareAssetPricePoint>(older)
        newer.forEach { (key, point) ->
            merged[key] = mergeAssetPricePoint(merged[key], point)
        }
        return merged
    }

    private fun pctChange(currentPrice: Double, previousPrice: Double): Double {
        if (currentPrice <= 0.0 || previousPrice <= 0.0) return 0.0
        val raw = ((currentPrice - previousPrice) / previousPrice) * 100.0
        return if (!raw.isFinite() || abs(raw) < 1e-6) 0.0 else raw
    }

    /**
     * Compares today's live Square / Bank / Gold prices against each asset's stored closing price
     * from the previous day, rolling over the latest price of the finished day at midnight so every
     * 24h cycle reflects the true rise/drop percentage.
     */
    fun apply24hPriceComparison(
        fetched: SquareMarketSnapshot,
        storedBaselineJson: String,
        nowMillis: Long = fetched.updatedAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Pair<SquareMarketSnapshot, String> {
        val todayKey = dayKeyForMillis(nowMillis, timeZone)
        val extractedToday = LinkedHashMap<String, SquareAssetPricePoint>()
        if (fetched.goldOzUsd > 0.0) {
            extractedToday["XAU_SPOT"] = SquareAssetPricePoint(
                primaryPrice = fetched.goldOzUsd,
                usdPrice = fetched.goldOzUsd
            )
        }
        val effectiveUsedGold = if (fetched.usedGoldKarats.isNotEmpty()) {
            fetched.usedGoldKarats
        } else {
            deriveUsedGoldKarats(fetched.goldKarats)
        }
        fetched.goldKarats.forEach { k ->
            extractedToday["XAU_${k.karat}K"] = SquareAssetPricePoint(
                primaryPrice = k.pricePerGramDzdParallel,
                secondaryPrice = k.pricePerGramDzdBank,
                usdPrice = k.pricePerGramUsd
            )
        }
        effectiveUsedGold.forEach { k ->
            extractedToday["XAU_USED_${k.karat}K"] = SquareAssetPricePoint(
                primaryPrice = k.pricePerGramDzdParallel,
                secondaryPrice = k.pricePerGramDzdBank,
                usdPrice = k.pricePerGramUsd
            )
        }
        fetched.currencies.forEach { fx ->
            extractedToday[fx.code] = SquareAssetPricePoint(
                primaryPrice = fx.parallelSellDzd,
                secondaryPrice = fx.bankRateDzd
            )
        }

        val existing = SquareMarketCodec.parseBaselineState(storedBaselineJson)
        val nextState: SquareDailyBaselineState = when {
            existing == null || existing.currentDayDate.isBlank() -> {
                // Seed initial Day-1 baseline; if upstream Spot Gold reported 24h %, preserve implied previous USD spot.
                val seededInitialPrev = LinkedHashMap<String, SquareAssetPricePoint>(extractedToday)
                val goldChg = fetched.gold24hChangePercent
                if (fetched.goldOzUsd > 0.0 && abs(goldChg) > 0.0001 && (1.0 + goldChg / 100.0) > 0.05) {
                    val divisor = 1.0 + goldChg / 100.0
                    val impliedPrevSpot = fetched.goldOzUsd / divisor
                    seededInitialPrev["XAU_SPOT"] = SquareAssetPricePoint(
                        primaryPrice = impliedPrevSpot,
                        usdPrice = impliedPrevSpot
                    )
                    fetched.goldKarats.forEach { k ->
                        val key = "XAU_${k.karat}K"
                        val existingPt = seededInitialPrev[key] ?: SquareAssetPricePoint()
                        seededInitialPrev[key] = existingPt.copy(
                            usdPrice = if (k.pricePerGramUsd > 0.0) k.pricePerGramUsd / divisor else existingPt.usdPrice
                        )
                    }
                    effectiveUsedGold.forEach { k ->
                        val key = "XAU_USED_${k.karat}K"
                        val existingPt = seededInitialPrev[key] ?: SquareAssetPricePoint()
                        seededInitialPrev[key] = existingPt.copy(
                            usdPrice = if (k.pricePerGramUsd > 0.0) k.pricePerGramUsd / divisor else existingPt.usdPrice
                        )
                    }
                }
                SquareDailyBaselineState(
                    previousDayDate = todayKey,
                    previousDayPrices = seededInitialPrev,
                    isPreviousDayFromPriorDate = false,
                    currentDayDate = todayKey,
                    currentDayLatestPrices = extractedToday,
                    currentDayUpdatedAtMillis = nowMillis
                )
            }
            todayKey > existing.currentDayDate -> {
                // New calendar day: yesterday's last closing prices become the active 24h comparison baseline.
                val rolledPrev = mergePriceMaps(existing.previousDayPrices, existing.currentDayLatestPrices)
                val completePrev = LinkedHashMap<String, SquareAssetPricePoint>(rolledPrev)
                extractedToday.forEach { (key, pt) ->
                    val prevPt = completePrev[key]
                    completePrev[key] = SquareAssetPricePoint(
                        primaryPrice = prevPt?.primaryPrice?.takeIf { it > 0.0 } ?: pt.primaryPrice,
                        secondaryPrice = prevPt?.secondaryPrice?.takeIf { it > 0.0 } ?: pt.secondaryPrice,
                        usdPrice = prevPt?.usdPrice?.takeIf { it > 0.0 } ?: pt.usdPrice
                    )
                }
                SquareDailyBaselineState(
                    previousDayDate = existing.currentDayDate,
                    previousDayPrices = completePrev,
                    isPreviousDayFromPriorDate = true,
                    currentDayDate = todayKey,
                    currentDayLatestPrices = extractedToday,
                    currentDayUpdatedAtMillis = nowMillis
                )
            }
            else -> {
                // Same day (or backwards clock): keep yesterday's closing baseline frozen, update today's closing candidate.
                val updatedPrev = LinkedHashMap<String, SquareAssetPricePoint>(existing.previousDayPrices)
                extractedToday.forEach { (key, pt) ->
                    val oldPt = updatedPrev[key]
                    updatedPrev[key] = SquareAssetPricePoint(
                        primaryPrice = oldPt?.primaryPrice?.takeIf { it > 0.0 } ?: pt.primaryPrice,
                        secondaryPrice = oldPt?.secondaryPrice?.takeIf { it > 0.0 } ?: pt.secondaryPrice,
                        usdPrice = oldPt?.usdPrice?.takeIf { it > 0.0 } ?: pt.usdPrice
                    )
                }

                SquareDailyBaselineState(
                    previousDayDate = existing.previousDayDate.ifBlank { todayKey },
                    previousDayPrices = updatedPrev,
                    isPreviousDayFromPriorDate = existing.isPreviousDayFromPriorDate,
                    currentDayDate = existing.currentDayDate,
                    currentDayLatestPrices = mergePriceMaps(existing.currentDayLatestPrices, extractedToday),
                    currentDayUpdatedAtMillis = nowMillis
                )
            }
        }

        val prevSpotUsd = nextState.previousDayPrices["XAU_SPOT"]?.usdPrice ?: 0.0
        val spotHasBaseline = fetched.goldOzUsd > 0.0 && prevSpotUsd > 0.0
        val computedSpotChange = if (spotHasBaseline) {
            pctChange(fetched.goldOzUsd, prevSpotUsd)
        } else {
            fetched.gold24hChangePercent
        }

        val updatedKarats = fetched.goldKarats.map { k ->
            val prevK = nextState.previousDayPrices["XAU_${k.karat}K"]
            val prevPar = prevK?.primaryPrice ?: 0.0
            val prevBnk = prevK?.secondaryPrice ?: 0.0
            val prevUsd = prevK?.usdPrice ?: 0.0
            k.copy(
                change24hParallelPercent = pctChange(k.pricePerGramDzdParallel, prevPar),
                change24hBankPercent = pctChange(k.pricePerGramDzdBank, prevBnk),
                change24hUsdPercent = pctChange(k.pricePerGramUsd, prevUsd),
                previousGramDzdParallel = prevPar,
                previousGramDzdBank = prevBnk,
                previousGramUsd = prevUsd,
                has24hBaseline = (k.pricePerGramDzdParallel > 0.0 && prevPar > 0.0) ||
                    (k.pricePerGramDzdBank > 0.0 && prevBnk > 0.0) ||
                    (k.pricePerGramUsd > 0.0 && prevUsd > 0.0)
            )
        }

        val updatedUsedKarats = effectiveUsedGold.map { k ->
            val prevK = nextState.previousDayPrices["XAU_USED_${k.karat}K"]
            val prevPar = prevK?.primaryPrice ?: 0.0
            val prevBnk = prevK?.secondaryPrice ?: 0.0
            val prevUsd = prevK?.usdPrice ?: 0.0
            k.copy(
                change24hParallelPercent = pctChange(k.pricePerGramDzdParallel, prevPar),
                change24hBankPercent = pctChange(k.pricePerGramDzdBank, prevBnk),
                change24hUsdPercent = pctChange(k.pricePerGramUsd, prevUsd),
                previousGramDzdParallel = prevPar,
                previousGramDzdBank = prevBnk,
                previousGramUsd = prevUsd,
                has24hBaseline = (k.pricePerGramDzdParallel > 0.0 && prevPar > 0.0) ||
                    (k.pricePerGramDzdBank > 0.0 && prevBnk > 0.0) ||
                    (k.pricePerGramUsd > 0.0 && prevUsd > 0.0),
                isUsed = true
            )
        }

        val updatedCurrencies = fetched.currencies.map { fx ->
            val prevFx = nextState.previousDayPrices[fx.code]
            val prevPar = prevFx?.primaryPrice ?: 0.0
            val prevBnk = prevFx?.secondaryPrice ?: 0.0
            fx.copy(
                change24hParallelPercent = pctChange(fx.parallelSellDzd, prevPar),
                change24hBankPercent = pctChange(fx.bankRateDzd, prevBnk),
                previousParallelSellDzd = prevPar,
                previousBankRateDzd = prevBnk,
                has24hBaseline = (fx.parallelSellDzd > 0.0 && prevPar > 0.0) ||
                    (fx.bankRateDzd > 0.0 && prevBnk > 0.0)
            )
        }

        val enrichedSnapshot = fetched.copy(
            version = SQUARE_SNAPSHOT_VERSION,
            gold24hChangePercent = computedSpotChange,
            goldKarats = updatedKarats,
            usedGoldKarats = updatedUsedKarats,
            currencies = updatedCurrencies,
            previousGoldOzUsd = prevSpotUsd,
            hasGold24hBaseline = spotHasBaseline,
            baselinePreviousDateKey = if (nextState.isPreviousDayFromPriorDate) nextState.previousDayDate else ""
        )
        return enrichedSnapshot to SquareMarketCodec.encodeBaselineState(nextState)
    }

    fun buildGoldKarats(
        goldOzUsd: Double,
        usdBankDzd: Double,
        usdParallelDzd: Double
    ): List<GoldKaratPrice> {
        if (goldOzUsd <= 0.0) return emptyList()
        val base24kUsd = goldOzUsd / TROY_OUNCE_IN_GRAMS
        return karats.map { (karat, purity, titles) ->
            val factor = karat.toDouble() / 24.0
            val gramUsd = base24kUsd * factor
            GoldKaratPrice(
                karat = karat,
                purityLabel = purity,
                titleEn = titles.first,
                titleAr = titles.second,
                pricePerGramUsd = gramUsd,
                pricePerGramDzdParallel = if (usdParallelDzd > 0.0) gramUsd * usdParallelDzd else 0.0,
                pricePerGramDzdBank = if (usdBankDzd > 0.0) gramUsd * usdBankDzd else 0.0,
                isUsed = false
            )
        }
    }

    fun buildUsedGoldKarats(
        goldOzUsd: Double,
        usdBankDzd: Double,
        usdParallelDzd: Double,
        meltFactor: Double = USED_GOLD_MELT_FACTOR
    ): List<GoldKaratPrice> {
        if (goldOzUsd <= 0.0) return emptyList()
        val base24kUsd = goldOzUsd / TROY_OUNCE_IN_GRAMS
        return usedKarats.map { (karat, purity, titles) ->
            val factor = (karat.toDouble() / 24.0) * meltFactor
            val gramUsd = base24kUsd * factor
            GoldKaratPrice(
                karat = karat,
                purityLabel = purity,
                titleEn = titles.first,
                titleAr = titles.second,
                pricePerGramUsd = gramUsd,
                pricePerGramDzdParallel = if (usdParallelDzd > 0.0) gramUsd * usdParallelDzd else 0.0,
                pricePerGramDzdBank = if (usdBankDzd > 0.0) gramUsd * usdBankDzd else 0.0,
                isUsed = true
            )
        }
    }

    fun deriveUsedGoldKarats(
        goldKarats: List<GoldKaratPrice>,
        meltFactor: Double = USED_GOLD_MELT_FACTOR
    ): List<GoldKaratPrice> {
        if (goldKarats.isEmpty()) return emptyList()
        val titlesByKarat = usedKarats.associateBy({ it.first }, { it.third })
        return goldKarats.map { k ->
            val usedTitles = titlesByKarat[k.karat]
                ?: ("${k.karat}K Used Gold" to "ذهب مستعمل عيار ${k.karat}")
            k.copy(
                titleEn = usedTitles.first,
                titleAr = usedTitles.second,
                pricePerGramUsd = k.pricePerGramUsd * meltFactor,
                pricePerGramDzdParallel = k.pricePerGramDzdParallel * meltFactor,
                pricePerGramDzdBank = k.pricePerGramDzdBank * meltFactor,
                previousGramDzdParallel = k.previousGramDzdParallel * meltFactor,
                previousGramDzdBank = k.previousGramDzdBank * meltFactor,
                previousGramUsd = k.previousGramUsd * meltFactor,
                isUsed = true
            )
        }
    }

    fun medianOf(values: List<Double>): Double {
        if (values.isEmpty()) return 0.0
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2.0
    }

    fun filterOutliersAroundMedian(
        values: List<Double>,
        maxDeviationRatio: Double
    ): List<Double> {
        if (values.size < 3) return values
        val med = medianOf(values)
        if (med <= 0.0) return values
        val filtered = values.filter { abs(it - med) / med <= maxDeviationRatio }
        return if (filtered.size >= 2) filtered else values
    }

    fun computeGoldConsensus(quotes: List<GoldSpotQuote>): Pair<GoldSpotQuote, Int>? {
        val plausible = quotes.filter { it.priceOzUsd in 1000.0..15000.0 }
        if (plausible.isEmpty()) return null

        val med0 = medianOf(plausible.map { it.priceOzUsd })
        val agreed = if (plausible.size >= 3) {
            val tight = plausible.filter { abs(it.priceOzUsd - med0) / med0 <= 0.035 }
            if (tight.size >= 2) tight else plausible
        } else {
            plausible
        }

        val consensusPrice = medianOf(agreed.map { it.priceOzUsd })
        val nonZeroChanges = agreed.map { it.change24hPercent }.filter { abs(it) > 0.0001 }
        val consensusChange = if (nonZeroChanges.isNotEmpty()) medianOf(nonZeroChanges) else 0.0
        val distinctSources = agreed.map { it.source }.distinct()
        val sourceLabel = if (distinctSources.size == 1) {
            distinctSources.first()
        } else {
            "${distinctSources.size} sites (${distinctSources.take(3).joinToString(", ")})"
        }
        return GoldSpotQuote(
            priceOzUsd = consensusPrice,
            change24hPercent = consensusChange,
            source = sourceLabel
        ) to distinctSources.size
    }

    fun computeBankRatesConsensus(
        perSourceRates: List<Pair<String, Map<String, Double>>>
    ): Triple<Map<String, Double>, String, Int>? {
        val validSources = perSourceRates.filter { it.second.isNotEmpty() }
        if (validSources.isEmpty()) return null

        val consensus = LinkedHashMap<String, Double>()
        for (spec in trackedCurrencies) {
            val samples = validSources.mapNotNull { it.second[spec.code] }.filter { it > 0.0 }
            if (samples.isEmpty()) continue
            val filtered = filterOutliersAroundMedian(samples, maxDeviationRatio = 0.08)
            consensus[spec.code] = medianOf(filtered)
        }
        if (consensus.isEmpty()) return null

        val names = validSources.map { it.first }.distinct()
        val label = if (names.size == 1) {
            names.first()
        } else {
            "${names.size} sites (${names.take(3).joinToString(", ")})"
        }
        return Triple(consensus, label, names.size)
    }

    fun parseGoldApiResponse(jsonBody: String): GoldSpotQuote? =
        SquareMarketParsers.parseGoldApiResponse(jsonBody)

    fun parseBinancePaxgResponse(jsonBody: String): GoldSpotQuote? =
        SquareMarketParsers.parseBinancePaxgResponse(jsonBody)

    fun parseGoldPriceOrgResponse(jsonBody: String): GoldSpotQuote? =
        SquareMarketParsers.parseGoldPriceOrgResponse(jsonBody)

    fun parseCoinGeckoGoldResponse(jsonBody: String): GoldSpotQuote? =
        SquareMarketParsers.parseCoinGeckoGoldResponse(jsonBody)

    fun parseYahooGoldChartResponse(jsonBody: String): GoldSpotQuote? =
        SquareMarketParsers.parseYahooGoldChartResponse(jsonBody)

    fun parseFawazXauResponse(jsonBody: String): GoldSpotQuote? =
        SquareMarketParsers.parseFawazXauResponse(jsonBody)

    fun parseOpenErRatesResponse(jsonBody: String): Map<String, Double> =
        SquareMarketParsers.parseOpenErRatesResponse(jsonBody)

    fun parseFawazCurrencyResponse(jsonBody: String): Map<String, Double> =
        SquareMarketParsers.parseFawazCurrencyResponse(jsonBody)

    fun parseFloatRatesResponse(jsonBody: String): Map<String, Double> =
        SquareMarketParsers.parseFloatRatesResponse(jsonBody)

    fun parseBinanceP2pMedianDzd(jsonBody: String): Double? =
        SquareMarketParsers.parseBinanceP2pMedianDzd(jsonBody)

    fun parseKrakenPaxgResponse(jsonBody: String): GoldSpotQuote? =
        SquareMarketParsers.parseKrakenPaxgResponse(jsonBody)

    fun parseBybitPaxgResponse(jsonBody: String): GoldSpotQuote? =
        SquareMarketParsers.parseBybitPaxgResponse(jsonBody)

    fun parseOkxXautResponse(jsonBody: String): GoldSpotQuote? =
        SquareMarketParsers.parseOkxXautResponse(jsonBody)

    fun parseExchangeRateApiV4Response(jsonBody: String): Map<String, Double> =
        SquareMarketParsers.parseExchangeRateApiV4Response(jsonBody)

    fun parseFxRatesApiResponse(jsonBody: String): Map<String, Double> =
        SquareMarketParsers.parseFxRatesApiResponse(jsonBody)

    fun parseOkxP2pMedianDzd(jsonBody: String, sideKey: String): Double? =
        SquareMarketParsers.parseOkxP2pMedianDzd(jsonBody, sideKey)

    fun parseBybitP2pMedianDzd(jsonBody: String): Double? =
        SquareMarketParsers.parseBybitP2pMedianDzd(jsonBody)

    fun parseSquareHtmlQuotes(
        html: String,
        bankRates: Map<String, Double>,
        sourceLabel: String = ""
    ): Map<String, ParallelPairQuote> =
        SquareMarketParsers.parseSquareHtmlQuotes(html, bankRates, sourceLabel)
}

