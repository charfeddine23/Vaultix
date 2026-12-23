package com.example.market

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import kotlin.math.abs

object SquareMarketFetcher {
    private val client: OkHttpClient by lazy {
        com.example.network.SharedHttpClient.newClientBuilder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun getString(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json, text/html, */*")
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) Vaultix/1.0")
            .build()
        return client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code} for $url")
            resp.body?.string().orEmpty()
        }
    }

    private fun postJson(url: String, bodyJson: String): String {
        val request = Request.Builder()
            .url(url)
            .post(bodyJson.toRequestBody(jsonMediaType))
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) Vaultix/1.0")
            .build()
        return client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code} for $url")
            resp.body?.string().orEmpty()
        }
    }

    suspend fun fetchLiveSnapshot(
        enabledSourceIds: Set<String> = SquareMarketCatalog.ALL_SOURCE_IDS
    ): Result<SquareMarketSnapshot> = withContext(Dispatchers.IO) {
        val activeSources = if (enabledSourceIds.isEmpty()) {
            SquareMarketCatalog.ALL_SOURCE_IDS
        } else {
            enabledSourceIds.filterTo(mutableSetOf()) { it in SquareMarketCatalog.ALL_SOURCE_IDS }
                .ifEmpty { SquareMarketCatalog.ALL_SOURCE_IDS }
        }
        val now = System.currentTimeMillis()
        coroutineScope {
            val goldDeferred = async { fetchGoldSpotMultiSource(activeSources) }
            val bankDeferred = async { fetchOfficialBankMultiSource(activeSources) }
            val binanceP2pDeferred = async {
                if (SquareMarketCatalog.SOURCE_BINANCE_P2P in activeSources) fetchAllBinanceP2pDzd()
                else emptyList()
            }
            val okxP2pDeferred = async {
                if (SquareMarketCatalog.SOURCE_OKX_MARKET in activeSources) listOfNotNull(fetchOkxP2pDzd())
                else emptyList()
            }
            val bybitP2pDeferred = async {
                if (SquareMarketCatalog.SOURCE_BYBIT_MARKET in activeSources) listOfNotNull(fetchBybitP2pDzd())
                else emptyList()
            }

            val bankConsensus = bankDeferred.await()
            val bankRates = bankConsensus?.first.orEmpty()
            val bankSource = bankConsensus?.second.orEmpty()
            val bankSourceCount = bankConsensus?.third ?: 0

            val goldConsensus = goldDeferred.await()
            val goldQuote = goldConsensus?.first
            val goldSourceCount = goldConsensus?.second ?: 0

            val boundsForParsing = bankRates.ifEmpty { SquareMarketCatalog.DEFAULT_REFERENCE_BANK_RATES }
            // Query selected direct Algerian Square websites concurrently
            val portalQuotesBySource = fetchAllSquarePortals(boundsForParsing, activeSources)

            val p2pQuotes = binanceP2pDeferred.await() + okxP2pDeferred.await() + bybitP2pDeferred.await()

            val hasBank = bankRates.isNotEmpty()
            val hasParallel = portalQuotesBySource.isNotEmpty() || p2pQuotes.isNotEmpty()
            if (goldQuote == null && !hasBank && !hasParallel) {
                return@coroutineScope Result.failure(
                    IllegalStateException("All selected market websites are currently unreachable")
                )
            }

            val usdBank = bankRates["USD"] ?: boundsForParsing["USD"] ?: 134.0

            // 1. Multi-site consensus for USD Parallel (direct Square sites + Binance/OKX/Bybit P2P)
            val usdSamples = mutableListOf<ParallelPairQuote>()
            portalQuotesBySource.forEach { (siteName, map) ->
                map["USD"]?.let { usdSamples.add(it.copy(source = siteName)) }
            }
            usdSamples.addAll(p2pQuotes)

            val usdConsensus: ParallelPairQuote? = if (usdSamples.isNotEmpty()) {
                val filteredSell = SquareMarketCatalog.filterOutliersAroundMedian(
                    usdSamples.map { it.sellDzd },
                    maxDeviationRatio = 0.10
                )
                val filteredBuy = SquareMarketCatalog.filterOutliersAroundMedian(
                    usdSamples.map { it.buyDzd },
                    maxDeviationRatio = 0.10
                )
                val medSell = SquareMarketCatalog.medianOf(filteredSell)
                val medBuy = minOf(SquareMarketCatalog.medianOf(filteredBuy), medSell)
                val srcNames = usdSamples.map { it.source }.filter { it.isNotBlank() }.distinct()
                ParallelPairQuote(
                    buyDzd = medBuy,
                    sellDzd = medSell,
                    source = srcNames.joinToString(" + ")
                )
            } else null

            val usdParallelRef = usdConsensus?.sellDzd ?: 0.0

            // 2. Per-currency parallel consensus across direct Square sites + USD cross-parity verification
            val allParallelSources = mutableSetOf<String>()
            usdSamples.map { it.source }.filter { it.isNotBlank() }.forEach { allParallelSources.add(it) }
            portalQuotesBySource.forEach { (siteName, _) -> allParallelSources.add(siteName) }

            val currencies = if (hasBank || hasParallel) {
                SquareMarketCatalog.trackedCurrencies.mapNotNull { spec ->
                    val actualBankRate = bankRates[spec.code] ?: 0.0
                    val parityBankRef = if (actualBankRate > 0.0) actualBankRate else (boundsForParsing[spec.code] ?: 0.0)

                    val parallelResult: Pair<ParallelPairQuote, Int> = if (spec.code == "USD") {
                        if (usdConsensus != null) {
                            usdConsensus to usdSamples.map { it.source }.distinct().size
                        } else {
                            ParallelPairQuote(0.0, 0.0) to 0
                        }
                    } else {
                        val crossParity = if (usdBank > 0.0 && parityBankRef > 0.0 && usdConsensus != null) {
                            val ratio = parityBankRef / usdBank
                            ParallelPairQuote(
                                buyDzd = usdConsensus.buyDzd * ratio,
                                sellDzd = usdConsensus.sellDzd * ratio,
                                source = "FX Cross (${usdSamples.size} P2P/Square)"
                            )
                        } else null

                        val directSamples = portalQuotesBySource.mapNotNull { (siteName, map) ->
                            map[spec.code]?.takeIf { q ->
                                // Reject rogue scrape if it deviates >18% from live international cross parity
                                crossParity == null || abs(q.sellDzd - crossParity.sellDzd) / crossParity.sellDzd <= 0.18
                            }?.copy(source = siteName)
                        }

                        when {
                            directSamples.size >= 2 -> {
                                val buys = SquareMarketCatalog.filterOutliersAroundMedian(directSamples.map { it.buyDzd }, 0.10)
                                val sells = SquareMarketCatalog.filterOutliersAroundMedian(directSamples.map { it.sellDzd }, 0.10)
                                val sellMed = SquareMarketCatalog.medianOf(sells)
                                val buyMed = minOf(SquareMarketCatalog.medianOf(buys), sellMed)
                                val srcNames = directSamples.map { it.source }.distinct()
                                ParallelPairQuote(
                                    buyDzd = buyMed,
                                    sellDzd = sellMed,
                                    source = srcNames.joinToString(" + ")
                                ) to srcNames.size
                            }
                            directSamples.size == 1 && crossParity != null -> {
                                val single = directSamples.first()
                                val sellBlend = (single.sellDzd + crossParity.sellDzd) / 2.0
                                val buyBlend = minOf((single.buyDzd + crossParity.buyDzd) / 2.0, sellBlend)
                                ParallelPairQuote(
                                    buyDzd = buyBlend,
                                    sellDzd = sellBlend,
                                    source = "${single.source} + FX Cross"
                                ) to (1 + usdSamples.map { it.source }.distinct().size)
                            }
                            directSamples.size == 1 -> {
                                directSamples.first() to 1
                            }
                            crossParity != null -> {
                                crossParity to usdSamples.map { it.source }.distinct().size
                            }
                            else -> ParallelPairQuote(0.0, 0.0) to 0
                        }
                    }

                    if (actualBankRate <= 0.0 && parallelResult.first.sellDzd <= 0.0) {
                        return@mapNotNull null
                    }

                    CurrencySquareRate(
                        code = spec.code,
                        nameEn = spec.nameEn,
                        nameAr = spec.nameAr,
                        flag = spec.flag,
                        symbol = spec.symbol,
                        bankRateDzd = actualBankRate,
                        parallelBuyDzd = parallelResult.first.buyDzd,
                        parallelSellDzd = parallelResult.first.sellDzd,
                        parallelSource = parallelResult.first.source,
                        sourceCount = parallelResult.second
                    )
                }
            } else {
                emptyList()
            }

            val goldKarats = if (goldQuote != null) {
                SquareMarketCatalog.buildGoldKarats(
                    goldOzUsd = goldQuote.priceOzUsd,
                    usdBankDzd = bankRates["USD"] ?: 0.0,
                    usdParallelDzd = usdParallelRef
                )
            } else {
                emptyList()
            }
            val usedGoldKarats = if (goldQuote != null) {
                SquareMarketCatalog.buildUsedGoldKarats(
                    goldOzUsd = goldQuote.priceOzUsd,
                    usdBankDzd = bankRates["USD"] ?: 0.0,
                    usdParallelDzd = usdParallelRef
                )
            } else {
                emptyList()
            }

            if (goldKarats.isEmpty() && currencies.isEmpty()) {
                return@coroutineScope Result.failure(IllegalStateException("Empty market snapshot"))
            }

            val parallelSourceCount = allParallelSources.size
            val parallelSourceLabel = if (parallelSourceCount > 0) {
                "${parallelSourceCount} sites (${allParallelSources.take(3).joinToString(", ")})"
            } else ""

            Result.success(
                SquareMarketSnapshot(
                    version = SQUARE_SNAPSHOT_VERSION,
                    goldOzUsd = goldQuote?.priceOzUsd ?: 0.0,
                    gold24hChangePercent = goldQuote?.change24hPercent ?: 0.0,
                    goldSource = goldQuote?.source.orEmpty(),
                    bankSource = bankSource,
                    parallelSource = parallelSourceLabel,
                    goldSourceCount = goldSourceCount,
                    bankSourceCount = bankSourceCount,
                    parallelSourceCount = parallelSourceCount,
                    goldKarats = goldKarats,
                    usedGoldKarats = usedGoldKarats,
                    currencies = currencies,
                    updatedAtMillis = now
                )
            )
        }
    }

    private suspend fun fetchGoldSpotMultiSource(
        enabledSourceIds: Set<String>
    ): Pair<GoldSpotQuote, Int>? = coroutineScope {
        val jobs = buildList {
            if (SquareMarketCatalog.SOURCE_GOLDPRICE_ORG in enabledSourceIds) {
                add(async {
                    runCatching {
                        SquareMarketCatalog.parseGoldPriceOrgResponse(
                            getString("https://data-asg.goldprice.org/dbXRates/USD")
                        )
                    }.getOrNull()
                })
            }
            if (SquareMarketCatalog.SOURCE_GOLD_API in enabledSourceIds) {
                add(async {
                    runCatching {
                        SquareMarketCatalog.parseGoldApiResponse(
                            getString("https://api.gold-api.com/price/XAU")
                        )
                    }.getOrNull()
                })
            }
            if (SquareMarketCatalog.SOURCE_YAHOO_FINANCE in enabledSourceIds) {
                add(async {
                    runCatching {
                        SquareMarketCatalog.parseYahooGoldChartResponse(
                            getString("https://query1.finance.yahoo.com/v8/finance/chart/GC=F?interval=1d&range=2d")
                        )
                    }.getOrNull()
                })
            }
            if (SquareMarketCatalog.SOURCE_FAWAZ_CURRENCY in enabledSourceIds) {
                add(async {
                    runCatching {
                        SquareMarketCatalog.parseFawazXauResponse(
                            getString("https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/xau.json")
                        )
                    }.getOrNull() ?: runCatching {
                        SquareMarketCatalog.parseFawazXauResponse(
                            getString("https://latest.currency-api.pages.dev/v1/currencies/xau.json")
                        )
                    }.getOrNull()
                })
            }
            if (SquareMarketCatalog.SOURCE_BINANCE_PAXG in enabledSourceIds) {
                add(async {
                    runCatching {
                        SquareMarketCatalog.parseBinancePaxgResponse(
                            getString("https://api.binance.com/api/v3/ticker/24hr?symbol=PAXGUSDT")
                        )
                    }.getOrNull()
                })
            }
            if (SquareMarketCatalog.SOURCE_COINGECKO in enabledSourceIds) {
                add(async {
                    runCatching {
                        SquareMarketCatalog.parseCoinGeckoGoldResponse(
                            getString("https://api.coingecko.com/api/v3/simple/price?ids=pax-gold,tether-gold&vs_currencies=usd&include_24hr_change=true")
                        )
                    }.getOrNull()
                })
            }
            if (SquareMarketCatalog.SOURCE_KRAKEN_GOLD in enabledSourceIds) {
                add(async {
                    runCatching {
                        SquareMarketCatalog.parseKrakenPaxgResponse(
                            getString("https://api.kraken.com/0/public/Ticker?pair=PAXGUSD")
                        )
                    }.getOrNull()
                })
            }
            if (SquareMarketCatalog.SOURCE_BYBIT_MARKET in enabledSourceIds) {
                add(async {
                    runCatching {
                        SquareMarketCatalog.parseBybitPaxgResponse(
                            getString("https://api.bybit.com/v5/market/tickers?category=spot&symbol=PAXGUSDT")
                        )
                    }.getOrNull()
                })
            }
            if (SquareMarketCatalog.SOURCE_OKX_MARKET in enabledSourceIds) {
                add(async {
                    runCatching {
                        SquareMarketCatalog.parseOkxXautResponse(
                            getString("https://www.okx.com/api/v5/market/ticker?instId=XAUT-USDT")
                        )
                    }.getOrNull()
                })
            }
        }
        val quotes = jobs.awaitAll().filterNotNull()
        SquareMarketCatalog.computeGoldConsensus(quotes)
    }

    private suspend fun fetchOfficialBankMultiSource(
        enabledSourceIds: Set<String>
    ): Triple<Map<String, Double>, String, Int>? = coroutineScope {
        val jobs = buildList {
            if (SquareMarketCatalog.SOURCE_OPEN_ER_API in enabledSourceIds) {
                add(async {
                    "Open ER-API" to runCatching {
                        SquareMarketCatalog.parseOpenErRatesResponse(
                            getString("https://open.er-api.com/v6/latest/USD")
                        )
                    }.getOrDefault(emptyMap())
                })
            }
            if (SquareMarketCatalog.SOURCE_FAWAZ_CURRENCY in enabledSourceIds) {
                add(async {
                    "Currency-API" to runCatching {
                        SquareMarketCatalog.parseFawazCurrencyResponse(
                            getString("https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/usd.json")
                        )
                    }.getOrDefault(emptyMap())
                })
                add(async {
                    "Currency-Pages" to runCatching {
                        SquareMarketCatalog.parseFawazCurrencyResponse(
                            getString("https://latest.currency-api.pages.dev/v1/currencies/usd.json")
                        )
                    }.getOrDefault(emptyMap())
                })
            }
            if (SquareMarketCatalog.SOURCE_FLOATRATES in enabledSourceIds) {
                add(async {
                    "FloatRates" to runCatching {
                        SquareMarketCatalog.parseFloatRatesResponse(
                            getString("https://www.floatrates.com/daily/usd.json")
                        )
                    }.getOrDefault(emptyMap())
                })
            }
            if (SquareMarketCatalog.SOURCE_EXCHANGERATE_API_V4 in enabledSourceIds) {
                add(async {
                    "ExchangeRate-API" to runCatching {
                        SquareMarketCatalog.parseExchangeRateApiV4Response(
                            getString("https://api.exchangerate-api.com/v4/latest/USD")
                        )
                    }.getOrDefault(emptyMap())
                })
            }
            if (SquareMarketCatalog.SOURCE_FXRATES_API in enabledSourceIds) {
                add(async {
                    "FXRatesAPI" to runCatching {
                        SquareMarketCatalog.parseFxRatesApiResponse(
                            getString("https://api.fxratesapi.com/latest?base=USD")
                        )
                    }.getOrDefault(emptyMap())
                })
            }
        }
        val results = jobs.awaitAll()
        SquareMarketCatalog.computeBankRatesConsensus(results)
    }

    private suspend fun fetchAllBinanceP2pDzd(): List<ParallelPairQuote> = coroutineScope {
        fun queryAsset(asset: String, label: String): ParallelPairQuote? {
            fun querySide(tradeType: String): Double? {
                val payload = """{"fiat":"DZD","page":1,"rows":20,"tradeType":"$tradeType","asset":"$asset","countries":[],"proMerchantAds":false,"shieldMerchantAds":false,"publisherType":null,"payTypes":[]}"""
                return runCatching {
                    val body = postJson("https://p2p.binance.com/bapi/c2c/v2/friendly/c2c/adv/search", payload)
                    SquareMarketCatalog.parseBinanceP2pMedianDzd(body)
                }.getOrNull()
            }

            // tradeType=BUY returns taker-buy / maker-sell ads (ask / street sell)
            // tradeType=SELL returns taker-sell / maker-buy ads (bid / street buy)
            val sellSide = querySide("BUY")
            val buySide = querySide("SELL")
            return when {
                buySide != null && sellSide != null -> ParallelPairQuote(
                    buyDzd = minOf(buySide, sellSide),
                    sellDzd = maxOf(buySide, sellSide),
                    source = label
                )
                sellSide != null -> ParallelPairQuote(
                    buyDzd = sellSide - 2.0,
                    sellDzd = sellSide,
                    source = label
                )
                buySide != null -> ParallelPairQuote(
                    buyDzd = buySide,
                    sellDzd = buySide + 2.0,
                    source = label
                )
                else -> null
            }
        }

        val usdtDeferred = async { queryAsset("USDT", "Binance P2P USDT") }
        val usdcDeferred = async { queryAsset("USDC", "Binance P2P USDC") }
        listOfNotNull(usdtDeferred.await(), usdcDeferred.await())
    }

    private fun fetchOkxP2pDzd(): ParallelPairQuote? {
        fun querySide(side: String): Double? {
            return runCatching {
                val url = "https://www.okx.com/v3/c2c/tradingOrders/books?quoteCurrency=dzd&baseCurrency=usdt&side=$side&paymentMethod=all&userType=all&showTrade=false&receivingAds=false&noAds=false&limit=20"
                val body = getString(url)
                SquareMarketCatalog.parseOkxP2pMedianDzd(body, side)
            }.getOrNull()
        }
        val sellSide = querySide("sell")
        val buySide = querySide("buy")
        return when {
            buySide != null && sellSide != null -> ParallelPairQuote(
                buyDzd = minOf(buySide, sellSide),
                sellDzd = maxOf(buySide, sellSide),
                source = "OKX P2P USDT"
            )
            sellSide != null -> ParallelPairQuote(
                buyDzd = sellSide - 2.0,
                sellDzd = sellSide,
                source = "OKX P2P USDT"
            )
            buySide != null -> ParallelPairQuote(
                buyDzd = buySide,
                sellDzd = buySide + 2.0,
                source = "OKX P2P USDT"
            )
            else -> null
        }
    }

    private fun fetchBybitP2pDzd(): ParallelPairQuote? {
        fun querySide(sideCode: String): Double? {
            val payload = """{"userId":"","tokenId":"USDT","currencyId":"DZD","payment":[],"side":"$sideCode","size":"20","page":"1","amount":"","authMaker":false,"canTrade":false}"""
            return runCatching {
                val body = postJson("https://api2.bybit.com/fiat/otc/item/online", payload)
                SquareMarketCatalog.parseBybitP2pMedianDzd(body)
            }.getOrNull()
        }
        val sellSide = querySide("1")
        val buySide = querySide("0")
        return when {
            buySide != null && sellSide != null -> ParallelPairQuote(
                buyDzd = minOf(buySide, sellSide),
                sellDzd = maxOf(buySide, sellSide),
                source = "Bybit P2P USDT"
            )
            sellSide != null -> ParallelPairQuote(
                buyDzd = sellSide - 2.0,
                sellDzd = sellSide,
                source = "Bybit P2P USDT"
            )
            buySide != null -> ParallelPairQuote(
                buyDzd = buySide,
                sellDzd = buySide + 2.0,
                source = "Bybit P2P USDT"
            )
            else -> null
        }
    }

    private suspend fun fetchAllSquarePortals(
        bankRates: Map<String, Double>,
        enabledSourceIds: Set<String>
    ): List<Pair<String, Map<String, ParallelPairQuote>>> = coroutineScope {
        val portals = listOf(
            Triple(SquareMarketCatalog.SOURCE_DEVISESQUARE, "https://devisesquare.com/", "DeviseSquare"),
            Triple(SquareMarketCatalog.SOURCE_FOREXALGERIE, "https://www.forexalgerie.com/", "ForexAlgérie"),
            Triple(SquareMarketCatalog.SOURCE_EURODZ, "https://eurodz.com/", "EuroDZ"),
            Triple(SquareMarketCatalog.SOURCE_ALGERIANDINAR, "https://www.algerian-dinar.com/", "AlgerianDinar")
        ).filter { it.first in enabledSourceIds }
        portals.map { (_, url, label) ->
            async {
                val parsed = runCatching {
                    val html = getString(url)
                    SquareMarketCatalog.parseSquareHtmlQuotes(html, bankRates, label)
                }.getOrDefault(emptyMap())
                label to parsed
            }
        }.awaitAll().filter { it.second.isNotEmpty() }
    }
}
