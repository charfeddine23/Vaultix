package com.example.market

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.Locale

internal object SquareMarketParsers {
    private val jsonMoshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val anyMapAdapter by lazy {
        val type = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
        jsonMoshi.adapter<Map<String, Any?>>(type)
    }

    private fun parseJsonMap(jsonBody: String): Map<String, Any?>? {
        if (jsonBody.isBlank()) return null
        return runCatching { anyMapAdapter.fromJson(jsonBody) }.getOrNull()
    }

    private fun Any?.asDouble(): Double? = when (this) {
        is Number -> this.toDouble().takeIf { !it.isNaN() && it.isFinite() }
        is String -> this.replace(",", "").trim().toDoubleOrNull()?.takeIf { !it.isNaN() && it.isFinite() }
        else -> null
    }

    @Suppress("UNCHECKED_CAST")
    private fun Any?.asStringAnyMap(): Map<String, Any?>? = this as? Map<String, Any?>

    @Suppress("UNCHECKED_CAST")
    private fun Any?.asList(): List<Any?>? = this as? List<Any?>

    fun parseGoldApiResponse(jsonBody: String): GoldSpotQuote? {
        val obj = parseJsonMap(jsonBody) ?: return null
        val price = obj["price"].asDouble() ?: return null
        if (price <= 100.0) return null
        val change = obj["chp"].asDouble() ?: 0.0
        return GoldSpotQuote(priceOzUsd = price, change24hPercent = change, source = "Gold-API")
    }

    fun parseBinancePaxgResponse(jsonBody: String): GoldSpotQuote? {
        val obj = parseJsonMap(jsonBody) ?: return null
        val price = obj["lastPrice"].asDouble() ?: return null
        if (price <= 100.0) return null
        val change = obj["priceChangePercent"].asDouble() ?: 0.0
        return GoldSpotQuote(priceOzUsd = price, change24hPercent = change, source = "Binance PAXG")
    }

    fun parseGoldPriceOrgResponse(jsonBody: String): GoldSpotQuote? {
        val obj = parseJsonMap(jsonBody) ?: return null
        val items = obj["items"].asList() ?: return null
        val first = items.firstOrNull().asStringAnyMap() ?: return null
        val price = first["xauPrice"].asDouble() ?: return null
        if (price <= 100.0) return null
        val change = first["pcXau"].asDouble() ?: 0.0
        return GoldSpotQuote(priceOzUsd = price, change24hPercent = change, source = "GoldPrice.org")
    }

    fun parseCoinGeckoGoldResponse(jsonBody: String): GoldSpotQuote? {
        val obj = parseJsonMap(jsonBody) ?: return null
        val coin = (obj["pax-gold"] ?: obj["tether-gold"]).asStringAnyMap() ?: return null
        val price = coin["usd"].asDouble() ?: return null
        if (price <= 100.0) return null
        val change = coin["usd_24h_change"].asDouble() ?: 0.0
        return GoldSpotQuote(priceOzUsd = price, change24hPercent = change, source = "CoinGecko")
    }

    fun parseYahooGoldChartResponse(jsonBody: String): GoldSpotQuote? {
        val obj = parseJsonMap(jsonBody) ?: return null
        val chart = obj["chart"].asStringAnyMap() ?: return null
        val result = chart["result"].asList()?.firstOrNull().asStringAnyMap() ?: return null
        val meta = result["meta"].asStringAnyMap() ?: return null
        val price = meta["regularMarketPrice"].asDouble() ?: return null
        if (price <= 100.0) return null
        val prevClose = meta["chartPreviousClose"].asDouble() ?: meta["previousClose"].asDouble()
        val change = if (prevClose != null && prevClose > 0.0) {
            ((price - prevClose) / prevClose) * 100.0
        } else 0.0
        return GoldSpotQuote(priceOzUsd = price, change24hPercent = change, source = "Yahoo Finance")
    }

    fun parseFawazXauResponse(jsonBody: String): GoldSpotQuote? {
        val obj = parseJsonMap(jsonBody) ?: return null
        val xauObj = obj["xau"].asStringAnyMap() ?: return null
        val price = xauObj["usd"].asDouble() ?: return null
        if (price <= 100.0) return null
        return GoldSpotQuote(priceOzUsd = price, change24hPercent = 0.0, source = "Currency-API")
    }

    fun parseOpenErRatesResponse(jsonBody: String): Map<String, Double> {
        val obj = parseJsonMap(jsonBody) ?: return emptyMap()
        if (obj["result"] != "success") return emptyMap()
        val rates = obj["rates"].asStringAnyMap() ?: return emptyMap()
        val dzdPerUsd = rates["DZD"].asDouble() ?: return emptyMap()
        if (dzdPerUsd <= 0.0) return emptyMap()

        val result = LinkedHashMap<String, Double>()
        for (spec in SquareMarketCatalog.trackedCurrencies) {
            val perUsd = if (spec.code == "USD") 1.0 else (rates[spec.code].asDouble() ?: -1.0)
            if (perUsd > 0.0) {
                result[spec.code] = dzdPerUsd / perUsd
            }
        }
        return result
    }

    fun parseFawazCurrencyResponse(jsonBody: String): Map<String, Double> {
        val obj = parseJsonMap(jsonBody) ?: return emptyMap()
        val usdObj = obj["usd"].asStringAnyMap() ?: return emptyMap()
        val dzdPerUsd = usdObj["dzd"].asDouble() ?: return emptyMap()
        if (dzdPerUsd <= 0.0) return emptyMap()

        val result = LinkedHashMap<String, Double>()
        for (spec in SquareMarketCatalog.trackedCurrencies) {
            val lower = spec.code.lowercase(Locale.US)
            val perUsd = if (spec.code == "USD") 1.0 else (usdObj[lower].asDouble() ?: -1.0)
            if (perUsd > 0.0) {
                result[spec.code] = dzdPerUsd / perUsd
            }
        }
        return result
    }

    fun parseFloatRatesResponse(jsonBody: String): Map<String, Double> {
        val obj = parseJsonMap(jsonBody) ?: return emptyMap()
        val dzdObj = obj["dzd"].asStringAnyMap() ?: return emptyMap()
        val dzdPerUsd = dzdObj["rate"].asDouble() ?: return emptyMap()
        if (dzdPerUsd <= 0.0) return emptyMap()

        val result = LinkedHashMap<String, Double>()
        for (spec in SquareMarketCatalog.trackedCurrencies) {
            if (spec.code == "USD") {
                result[spec.code] = dzdPerUsd
            } else {
                val entry = obj[spec.code.lowercase(Locale.US)].asStringAnyMap()
                val perUsd = entry?.get("rate").asDouble() ?: -1.0
                if (perUsd > 0.0) {
                    result[spec.code] = dzdPerUsd / perUsd
                }
            }
        }
        return result
    }

    fun parseBinanceP2pMedianDzd(jsonBody: String): Double? {
        val obj = parseJsonMap(jsonBody) ?: return null
        val data = obj["data"].asList() ?: return null
        val normalAds = mutableListOf<Double>()
        val fallbackAds = mutableListOf<Double>()

        for (row in data) {
            val rowMap = row.asStringAnyMap() ?: continue
            val adv = rowMap["adv"].asStringAnyMap() ?: continue
            val p = adv["price"].asDouble() ?: continue
            if (p !in 150.0..420.0) continue

            val qty = adv["tradableQuantity"].asDouble() ?: 0.0
            val minOrder = adv["minSingleTransAmount"].asDouble() ?: 0.0
            fallbackAds.add(p)
            // Exclude dust/promo/mega-whale outlier ads when sufficient liquid retail ads exist
            if ((qty <= 0.0 || qty >= 15.0) && minOrder <= 350_000.0) {
                normalAds.add(p)
            }
        }

        val pool = if (normalAds.size >= 3) normalAds else fallbackAds
        if (pool.isEmpty()) return null
        pool.sort()
        val trimmed = if (pool.size >= 5) {
            val cut = (pool.size * 0.2).toInt().coerceAtLeast(1)
            pool.subList(cut, pool.size - cut)
        } else {
            pool
        }
        return SquareMarketCatalog.medianOf(trimmed)
    }

    fun parseKrakenPaxgResponse(jsonBody: String): GoldSpotQuote? {
        val obj = parseJsonMap(jsonBody) ?: return null
        val errors = obj["error"].asList()
        if (!errors.isNullOrEmpty()) return null
        val resultMap = obj["result"].asStringAnyMap() ?: return null
        val pairObj = (resultMap["PAXGUSD"] ?: resultMap.values.firstOrNull()).asStringAnyMap() ?: return null
        val lastPrice = pairObj["c"].asList()?.firstOrNull().asDouble() ?: return null
        if (lastPrice <= 100.0) return null
        val openPrice = pairObj["o"].asDouble()
        val change = if (openPrice != null && openPrice > 0.0) {
            ((lastPrice - openPrice) / openPrice) * 100.0
        } else 0.0
        return GoldSpotQuote(priceOzUsd = lastPrice, change24hPercent = change, source = "Kraken")
    }

    fun parseBybitPaxgResponse(jsonBody: String): GoldSpotQuote? {
        val obj = parseJsonMap(jsonBody) ?: return null
        if ((obj["retCode"].asDouble()?.toInt() ?: -1) != 0) return null
        val list = obj["result"].asStringAnyMap()?.get("list").asList() ?: return null
        val first = list.firstOrNull().asStringAnyMap() ?: return null
        val price = first["lastPrice"].asDouble() ?: return null
        if (price <= 100.0) return null
        val ratioChange = first["price24hPcnt"].asDouble() ?: 0.0
        return GoldSpotQuote(priceOzUsd = price, change24hPercent = ratioChange * 100.0, source = "Bybit PAXG")
    }

    fun parseOkxXautResponse(jsonBody: String): GoldSpotQuote? {
        val obj = parseJsonMap(jsonBody) ?: return null
        val codeStr = obj["code"]?.toString()?.trim()
        if (codeStr != null && codeStr != "0") return null
        val first = obj["data"].asList()?.firstOrNull().asStringAnyMap() ?: return null
        val lastPrice = first["last"].asDouble() ?: return null
        if (lastPrice <= 100.0) return null
        val open24h = first["open24h"].asDouble()
        val change = if (open24h != null && open24h > 0.0) {
            ((lastPrice - open24h) / open24h) * 100.0
        } else 0.0
        return GoldSpotQuote(priceOzUsd = lastPrice, change24hPercent = change, source = "OKX XAUT")
    }

    fun parseExchangeRateApiV4Response(jsonBody: String): Map<String, Double> {
        val obj = parseJsonMap(jsonBody) ?: return emptyMap()
        val rates = obj["rates"].asStringAnyMap() ?: return emptyMap()
        val dzdPerUsd = rates["DZD"].asDouble() ?: return emptyMap()
        if (dzdPerUsd <= 0.0) return emptyMap()

        val result = LinkedHashMap<String, Double>()
        for (spec in SquareMarketCatalog.trackedCurrencies) {
            val perUsd = if (spec.code == "USD") 1.0 else (rates[spec.code].asDouble() ?: -1.0)
            if (perUsd > 0.0) {
                result[spec.code] = dzdPerUsd / perUsd
            }
        }
        return result
    }

    fun parseFxRatesApiResponse(jsonBody: String): Map<String, Double> {
        val obj = parseJsonMap(jsonBody) ?: return emptyMap()
        if (obj["success"] == false) return emptyMap()
        val rates = obj["rates"].asStringAnyMap() ?: return emptyMap()
        val dzdPerUsd = rates["DZD"].asDouble() ?: return emptyMap()
        if (dzdPerUsd <= 0.0) return emptyMap()

        val result = LinkedHashMap<String, Double>()
        for (spec in SquareMarketCatalog.trackedCurrencies) {
            val perUsd = if (spec.code == "USD") 1.0 else (rates[spec.code].asDouble() ?: -1.0)
            if (perUsd > 0.0) {
                result[spec.code] = dzdPerUsd / perUsd
            }
        }
        return result
    }

    fun parseOkxP2pMedianDzd(jsonBody: String, sideKey: String): Double? {
        val obj = parseJsonMap(jsonBody) ?: return null
        val dataObj = obj["data"].asStringAnyMap() ?: return null
        val rows = dataObj[sideKey].asList()
            ?: dataObj["sell"].asList()
            ?: dataObj["buy"].asList()
            ?: return null
        val prices = rows.mapNotNull { entry ->
            entry.asStringAnyMap()?.get("price").asDouble()?.takeIf { it in 150.0..420.0 }
        }.toMutableList()
        if (prices.isEmpty()) return null
        prices.sort()
        val trimmed = if (prices.size >= 5) {
            val cut = (prices.size * 0.2).toInt().coerceAtLeast(1)
            prices.subList(cut, prices.size - cut)
        } else prices
        return SquareMarketCatalog.medianOf(trimmed)
    }

    fun parseBybitP2pMedianDzd(jsonBody: String): Double? {
        val obj = parseJsonMap(jsonBody) ?: return null
        val resultObj = obj["result"].asStringAnyMap() ?: return null
        val items = resultObj["items"].asList() ?: return null
        val prices = items.mapNotNull { entry ->
            entry.asStringAnyMap()?.get("price").asDouble()?.takeIf { it in 150.0..420.0 }
        }.toMutableList()
        if (prices.isEmpty()) return null
        prices.sort()
        val trimmed = if (prices.size >= 5) {
            val cut = (prices.size * 0.2).toInt().coerceAtLeast(1)
            prices.subList(cut, prices.size - cut)
        } else prices
        return SquareMarketCatalog.medianOf(trimmed)
    }

    private data class CurrencyMatchSpec(
        val code: String,
        val regexes: List<Regex>
    )

    private val currencyMatchSpecs: List<CurrencyMatchSpec> by lazy {
        val aliases = mapOf(
            "EUR" to listOf("EUR", "Euro", "Euros", "اليورو"),
            "USD" to listOf("USD", "Dollar US", "US Dollar", "Dollar", "الدولار"),
            "GBP" to listOf("GBP", "Livre Sterling", "Pound", "Sterling", "الإسترليني", "الاسترليني"),
            "CAD" to listOf("CAD", "Dollar Canadien", "Canadian Dollar", "الكندي"),
            "CHF" to listOf("CHF", "Franc Suisse", "Swiss Franc", "السويسري"),
            "TRY" to listOf("TRY", "Livre Turque", "Turkish Lira", "الليرة التركية"),
            "AED" to listOf("AED", "Dirham EAU", "Dirham des Émirats", "الدرهم الإماراتي"),
            "SAR" to listOf("SAR", "Riyal Saoudien", "Saudi Riyal", "الريال السعودي"),
            "TND" to listOf("TND", "Dinar Tunisien", "Tunisian Dinar", "الدينار التونسي"),
            "MAD" to listOf("MAD", "Dirham Marocain", "Moroccan Dirham", "الدرهم المغربي")
        )
        aliases.map { (code, tokens) ->
            CurrencyMatchSpec(
                code = code,
                regexes = tokens.map { token ->
                    // Strict word boundary across Latin & Arabic letters so "heure" NEVER matches "EUR",
                    // "country" NEVER matches "TRY", "cadre" NEVER matches "CAD".
                    Regex("(?<![A-Za-z\\u0600-\\u06FF])${Regex.escape(token)}(?![A-Za-z\\u0600-\\u06FF])", RegexOption.IGNORE_CASE)
                }
            )
        }
    }

    /**
     * Parses Algerian Square parallel DZD Buy/Sell rates strictly at row/block level with
     * word-boundary matching so French/Arabic prose never false-triggers currency extraction.
     */
    fun parseSquareHtmlQuotes(
        html: String,
        bankRates: Map<String, Double>,
        sourceLabel: String = ""
    ): Map<String, ParallelPairQuote> {
        if (html.isBlank() || bankRates.isEmpty()) return emptyMap()

        val sanitized = html
            .replace(Regex("<script[^>]*>[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<style[^>]*>[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<!--([\\s\\S]*?)-->"), " ")

        // Extract isolated table rows, list rows, or compact blocks
        val rowBlocks = mutableListOf<String>()
        Regex("<tr\\b[^>]*>([\\s\\S]*?)</tr>", RegexOption.IGNORE_CASE).findAll(sanitized).forEach {
            rowBlocks.add(it.groupValues[1])
        }
        Regex("<li\\b[^>]*>([\\s\\S]*?)</li>", RegexOption.IGNORE_CASE).findAll(sanitized).forEach {
            rowBlocks.add(it.groupValues[1])
        }
        // Fallback for div-based currency rows/cards when no <tr> matches
        if (rowBlocks.isEmpty()) {
            Regex("<div\\b[^>]*>([\\s\\S]{10,420}?)</div>", RegexOption.IGNORE_CASE).findAll(sanitized).forEach {
                if (!it.groupValues[1].contains("<div", ignoreCase = true)) {
                    rowBlocks.add(it.groupValues[1])
                }
            }
        }

        val numRegex = Regex("(?<!\\d)(\\d{1,5}(?:[.,]\\d{1,2})?)(?!\\d)")
        val thousandSpaceRegex = Regex("(?<![\\d.,])(\\d{2,3})\\s+(\\d{3})(?![\\d.,])")
        val thousandCommaRegex = Regex("(?<![\\d.,])(\\d{2,3}),(\\d{3})(?![\\d.,])")
        val results = LinkedHashMap<String, ParallelPairQuote>()

        for (rawBlock in rowBlocks) {
            val plain = rawBlock
                .replace(Regex("<[^>]+>"), " ")
                .replace("&nbsp;", " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (plain.length < 4 || plain.length > 260) continue

            // Identify which tracked currencies appear in this single row; skip multi-currency headers
            val matchedCodes = currencyMatchSpecs.mapNotNull { spec ->
                if (spec.regexes.any { it.containsMatchIn(plain) }) spec.code else null
            }
            if (matchedCodes.size != 1) continue
            val code = matchedCodes.first()
            if (results.containsKey(code)) continue

            val bank = bankRates[code] ?: continue
            val minPlausible = bank * 1.15
            val maxPlausible = bank * 2.45

            // Normalize "25 800" or "25,800" into "25800", remove percentages & calendar years & "100 EUR"
            val normalizedText = plain
                .replace(thousandSpaceRegex, "$1$2")
                .replace(thousandCommaRegex, "$1$2")
                .replace(Regex("\\b20[2-3]\\d\\b"), " ")
                .replace(Regex("\\d+(?:[.,]\\d+)?\\s*%"), " ")
                .replace(Regex("\\b(?:1|10|100)\\s*(?:${Regex.escape(code)}|EUR|USD|GBP|CAD|CHF|TRY|AED|SAR|TND|MAD)\\b", RegexOption.IGNORE_CASE), " ")

            val candidates = numRegex.findAll(normalizedText)
                .mapNotNull { m ->
                    val rawStr = m.groupValues[1].replace(',', '.')
                    rawStr.toDoubleOrNull()
                }
                .map { raw ->
                    // Handle 100-unit quotes commonly displayed in Algiers (e.g. 25800 for 100 EUR -> 258.0)
                    if (raw > maxPlausible && raw / 100.0 in minPlausible..maxPlausible) {
                        raw / 100.0
                    } else {
                        raw
                    }
                }
                .filter { it in minPlausible..maxPlausible }
                .distinct()
                .toList()

            if (candidates.size >= 2) {
                val low = minOf(candidates[0], candidates[1])
                val high = maxOf(candidates[0], candidates[1])
                if ((high - low) <= high * 0.12) {
                    results[code] = ParallelPairQuote(buyDzd = low, sellDzd = high, source = sourceLabel)
                }
            } else if (candidates.size == 1) {
                val v = candidates[0]
                results[code] = ParallelPairQuote(
                    buyDzd = (v - 2.0).coerceAtLeast(minPlausible),
                    sellDzd = v,
                    source = sourceLabel
                )
            }
        }
        return results
    }
}
