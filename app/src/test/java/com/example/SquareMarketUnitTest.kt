package com.example

import com.example.data.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SquareMarketUnitTest {

  @Test
  fun squareMarket_goldAllKarats_bankVsParallelCurrencies_hourlySync_andCodec() {
    val now = 20_000_000L
    assertTrue(com.example.market.SquareMarketCatalog.shouldRefresh(0L, now))
    assertFalse(com.example.market.SquareMarketCatalog.shouldRefresh(now - 1_800_000L, now))
    assertTrue(com.example.market.SquareMarketCatalog.shouldRefresh(now - 3_600_000L, now))

    val goldOzUsd = 3110.34768
    val karats = com.example.market.SquareMarketCatalog.buildGoldKarats(goldOzUsd, 135.0, 240.0)
    assertEquals(listOf(24, 22, 21, 18, 14, 9), karats.map { it.karat })

    val k24 = karats.first { it.karat == 24 }
    assertEquals(100.0, k24.pricePerGramUsd, 0.01)
    assertEquals(24000.0, k24.pricePerGramDzdParallel, 0.1)
    assertEquals(13500.0, k24.pricePerGramDzdBank, 0.1)

    val k18 = karats.first { it.karat == 18 }
    assertEquals(75.0, k18.pricePerGramUsd, 0.01)
    assertEquals(18000.0, k18.pricePerGramDzdParallel, 0.1)
    assertEquals(10125.0, k18.pricePerGramDzdBank, 0.1)

    val goldQuote = com.example.market.SquareMarketCatalog.parseGoldApiResponse("""{"price":2650.5,"chp":1.25}""")
    assertNotNull(goldQuote)
    assertEquals(2650.5, goldQuote!!.priceOzUsd, 0.01)

    val paxgQuote = com.example.market.SquareMarketCatalog.parseBinancePaxgResponse("""{"lastPrice":"2660.00","priceChangePercent":"-0.45"}""")
    assertNotNull(paxgQuote)
    assertEquals(2660.0, paxgQuote!!.priceOzUsd, 0.01)

    val bankRates = com.example.market.SquareMarketCatalog.parseOpenErRatesResponse(
      """{"result":"success","rates":{"DZD":135.0,"EUR":0.90,"GBP":0.75,"CAD":1.35}}"""
    )
    assertEquals(135.0, bankRates["USD"]!!, 0.01)
    assertEquals(150.0, bankRates["EUR"]!!, 0.01)

    val fawazRates = com.example.market.SquareMarketCatalog.parseFawazCurrencyResponse("""{"usd":{"dzd":134.0,"eur":0.92}}""")
    assertEquals(134.0, fawazRates["USD"]!!, 0.01)

    val floatRates = com.example.market.SquareMarketCatalog.parseFloatRatesResponse("""{"dzd":{"rate":134.5},"eur":{"rate":0.91}}""")
    assertEquals(134.5, floatRates["USD"]!!, 0.01)

    val bankConsensus = com.example.market.SquareMarketCatalog.computeBankRatesConsensus(
      listOf("Open ER-API" to bankRates, "Currency-API" to fawazRates, "FloatRates" to floatRates)
    )
    assertNotNull(bankConsensus)
    assertEquals(134.5, bankConsensus!!.first["USD"]!!, 0.01)
    assertEquals(3, bankConsensus.third)

    val yahooGold = com.example.market.SquareMarketCatalog.parseYahooGoldChartResponse(
      """{"chart":{"result":[{"meta":{"regularMarketPrice":2655.0,"chartPreviousClose":2640.0}}]}}"""
    )
    assertNotNull(yahooGold)
    val xauFawaz = com.example.market.SquareMarketCatalog.parseFawazXauResponse("""{"xau":{"usd":2652.0}}""")
    assertNotNull(xauFawaz)
    val rogueGold = com.example.market.GoldSpotQuote(4999.0, 20.0, "RogueSite")
    val goldConsensus = com.example.market.SquareMarketCatalog.computeGoldConsensus(
      listOf(goldQuote, paxgQuote, yahooGold!!, xauFawaz!!, rogueGold)
    )
    assertNotNull(goldConsensus)
    assertEquals(2653.5, goldConsensus!!.first.priceOzUsd, 3.0)
    assertEquals(4, goldConsensus.second)

    val p2pMedian = com.example.market.SquareMarketCatalog.parseBinanceP2pMedianDzd(
      """{"data":[{"adv":{"price":"238.0","tradableQuantity":"100","minSingleTransAmount":"5000"}},{"adv":{"price":"240.0","tradableQuantity":"200","minSingleTransAmount":"5000"}},{"adv":{"price":"242.0","tradableQuantity":"150","minSingleTransAmount":"5000"}}]}"""
    )
    assertEquals(240.0, p2pMedian!!, 0.01)

    val trickyHtml = """
      <header><div>Mise à jour il y a 1 heure - meilleur taux vendeur country cadre 2026 - 199.00</div></header>
      <table>
        <tr><th>Devise</th><th>EUR</th><th>USD</th></tr>
        <tr><td>EUR Euro (100 EUR)</td><td>25 400</td><td>25 700</td></tr>
        <tr><td>USD Dollar US</td><td>236.50</td><td>239.00</td></tr>
      </table>
    """.trimIndent()
    val htmlQuotes = com.example.market.SquareMarketCatalog.parseSquareHtmlQuotes(trickyHtml, bankRates, sourceLabel = "DeviseSquare")
    assertEquals(254.0, htmlQuotes["EUR"]!!.buyDzd, 0.01)
    assertEquals(257.0, htmlQuotes["EUR"]!!.sellDzd, 0.01)
    assertEquals(236.5, htmlQuotes["USD"]!!.buyDzd, 0.01)
    assertEquals(239.0, htmlQuotes["USD"]!!.sellDzd, 0.01)
    assertFalse(htmlQuotes.containsKey("TRY"))
    assertFalse(htmlQuotes.containsKey("CAD"))

    val snapshot = com.example.market.SquareMarketSnapshot(
      version = com.example.market.SQUARE_SNAPSHOT_VERSION,
      goldOzUsd = goldOzUsd, gold24hChangePercent = 1.15,
      goldSource = goldConsensus.first.source, bankSource = bankConsensus.second,
      parallelSource = "2 sites (DeviseSquare, Binance P2P)",
      goldSourceCount = goldConsensus.second, bankSourceCount = bankConsensus.third, parallelSourceCount = 2,
      goldKarats = karats,
      currencies = listOf(
        com.example.market.CurrencySquareRate(
          code = "EUR", nameEn = "Euro", nameAr = "اليورو الأوروبي", flag = "🇪🇺", symbol = "€",
          bankRateDzd = 150.0, parallelBuyDzd = 254.0, parallelSellDzd = 257.0,
          parallelSource = "DeviseSquare", sourceCount = 2
        )
      ),
      updatedAtMillis = now
    )
    val decoded = com.example.market.SquareMarketCodec.parseSnapshot(
      com.example.market.SquareMarketCodec.encodeSnapshot(snapshot)
    )
    assertNotNull(decoded)
    assertEquals(com.example.market.SQUARE_SNAPSHOT_VERSION, decoded!!.version)
    assertEquals(6, decoded.goldKarats.size)
    assertEquals("EUR", decoded.currencies[0].code)
    assertEquals(257.0, decoded.currencies[0].parallelSellDzd, 0.01)
  }

  @Test
  fun squareTicker_filteringSortingAndPinning_workAccurately() {
    val defaultPins = com.example.market.SquareMarketCodec.parsePinnedIds("")
    assertTrue(defaultPins.contains("XAU_SPOT"))
    assertTrue(defaultPins.contains("EUR"))

    val customPins = setOf("XAU_18K", "USD")
    assertEquals(customPins, com.example.market.SquareMarketCodec.parsePinnedIds(com.example.market.SquareMarketCodec.encodePinnedIds(customPins)))

    val karats = com.example.market.SquareMarketCatalog.buildGoldKarats(3869.91, 135.0, 240.0)
    val currencies = listOf(
      com.example.market.CurrencySquareRate("EUR", "Euro", "اليورو", "🇪🇺", "€", 145.0, 260.0, 263.0, "DeviseSquare", 3),
      com.example.market.CurrencySquareRate("USD", "US Dollar", "الدولار", "🇺🇸", "$", 135.0, 238.0, 240.0, "Binance P2P", 2)
    )
    val snapshot = com.example.market.SquareMarketSnapshot(
      goldOzUsd = 3869.91, gold24hChangePercent = 0.14, goldSource = "GoldPrice",
      goldSourceCount = 3, bankSourceCount = 2, parallelSourceCount = 3,
      goldKarats = karats, currencies = currencies
    )
    val allRows = com.example.ui.components.buildSquareTickerRows(snapshot, com.example.ui.components.SquarePrimaryTab.ALL, com.example.ui.components.SquareVenueFilter.ALL, customPins, "")
    assertEquals(1 + karats.size + currencies.size, allRows.size)

    val favRows = com.example.ui.components.buildSquareTickerRows(snapshot, com.example.ui.components.SquarePrimaryTab.FAVORITES, com.example.ui.components.SquareVenueFilter.ALL, customPins, "")
    assertEquals(2, favRows.size)

    val sortedDesc = com.example.ui.components.sortSquareTickerRows(allRows, com.example.ui.components.SquareSortColumn.PRICE, com.example.ui.components.SquareSortDirection.DESC, customPins)
    assertTrue(sortedDesc.first().primaryNumericPrice >= sortedDesc.last().primaryNumericPrice)
  }

  @Test
  fun square24hChange_storesPreviousDayCloseAndComputesRiseDropPercent() {
    val utc = java.util.TimeZone.getTimeZone("UTC")
    val cal = java.util.Calendar.getInstance(utc).apply {
      set(2026, java.util.Calendar.NOVEMBER, 17, 10, 0, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }
    val day1Morning = cal.timeInMillis
    val day1Evening = day1Morning + 11 * 3_600_000L
    val day2Morning = day1Morning + 24 * 3_600_000L
    val day2Afternoon = day2Morning + 4 * 3_600_000L
    val day3Morning = day1Morning + 48 * 3_600_000L

    fun makeSnapshot(goldOz: Double, eurSell: Double, eurBank: Double, usdSell: Double, usdBank: Double, ts: Long) =
      com.example.market.SquareMarketSnapshot(
        goldOzUsd = goldOz, gold24hChangePercent = 0.0,
        goldKarats = com.example.market.SquareMarketCatalog.buildGoldKarats(goldOz, usdBank, usdSell),
        currencies = listOf(
          com.example.market.CurrencySquareRate("EUR", "Euro", "اليورو", "🇪🇺", "€", eurBank, eurSell - 2.0, eurSell, "Test", 1),
          com.example.market.CurrencySquareRate("USD", "US Dollar", "الدولار", "🇺🇸", "$", usdBank, usdSell - 2.0, usdSell, "Test", 1)
        ),
        updatedAtMillis = ts
      )

    val (s1m, base1m) = com.example.market.SquareMarketCatalog.apply24hPriceComparison(makeSnapshot(3000.0, 250.0, 140.0, 230.0, 134.0, day1Morning), "", day1Morning, utc)
    assertEquals(0.0, s1m.currencies[0].change24hParallelPercent, 0.001)

    val (_, base1e) = com.example.market.SquareMarketCatalog.apply24hPriceComparison(makeSnapshot(3060.0, 252.0, 142.0, 232.0, 134.0, day1Evening), base1m, day1Evening, utc)
    val (s2m, base2m) = com.example.market.SquareMarketCatalog.apply24hPriceComparison(makeSnapshot(3090.6, 258.3, 139.16, 234.0, 134.0, day2Morning), base1e, day2Morning, utc)
    assertEquals("2026-11-17", s2m.baselinePreviousDateKey)
    assertEquals(252.0, s2m.currencies.first { it.code == "EUR" }.previousParallelSellDzd, 0.01)
    assertEquals(2.50, s2m.currencies.first { it.code == "EUR" }.change24hParallelPercent, 0.01)
    assertEquals(-2.00, s2m.currencies.first { it.code == "EUR" }.change24hBankPercent, 0.01)
    assertEquals(1.00, s2m.gold24hChangePercent, 0.01)
    assertTrue(s2m.goldKarats.first { it.karat == 18 }.change24hParallelPercent > 0.0)

    val (s2a, base2a) = com.example.market.SquareMarketCatalog.apply24hPriceComparison(makeSnapshot(3029.4, 249.48, 140.0, 230.0, 134.0, day2Afternoon), base2m, day2Afternoon, utc)
    assertEquals(-1.00, s2a.currencies.first { it.code == "EUR" }.change24hParallelPercent, 0.01)
    assertEquals(-1.00, s2a.gold24hChangePercent, 0.01)

    val parallelRows = com.example.ui.components.buildSquareTickerRows(s2a, com.example.ui.components.SquarePrimaryTab.CURRENCIES, com.example.ui.components.SquareVenueFilter.SQUARE, emptySet(), "")
    assertEquals(-1.00, parallelRows.first { it.id == "EUR" }.changeOrSpreadValue, 0.01)

    val (s3m, _) = com.example.market.SquareMarketCatalog.apply24hPriceComparison(makeSnapshot(3059.694, 254.4696, 140.0, 230.0, 134.0, day3Morning), base2a, day3Morning, utc)
    assertEquals("2026-11-18", s3m.baselinePreviousDateKey)
    assertEquals(249.48, s3m.currencies.first { it.code == "EUR" }.previousParallelSellDzd, 0.01)
    assertEquals(2.00, s3m.currencies.first { it.code == "EUR" }.change24hParallelPercent, 0.02)
  }

  @Test
  fun squareSyncInterval_respectsCustomMinutesAndManualOnlyMode() {
    val now = 1_763_200_000_000L
    assertEquals(60, UserSettings().squareSyncIntervalMinutes)
    assertTrue(com.example.market.SquareMarketCatalog.shouldRefresh(0L, now, intervalMinutes = 0))
    assertTrue(com.example.market.SquareMarketCatalog.shouldRefresh(0L, now, intervalMinutes = 15))
    assertFalse(com.example.market.SquareMarketCatalog.shouldRefresh(now - 4 * 60_000L, now, intervalMinutes = 5))
    assertTrue(com.example.market.SquareMarketCatalog.shouldRefresh(now - 5 * 60_000L, now, intervalMinutes = 5))
    assertFalse(com.example.market.SquareMarketCatalog.shouldRefresh(now - 10 * 3_600_000L, now, intervalMinutes = 0))
  }

  @Test
  fun goldAssetCodec_andValuationEngine_computeLiveSquareWorthAccurately() {
    val karats = com.example.market.SquareMarketCatalog.buildGoldKarats(3110.34768, 135.0, 240.0)
    val snapshot = com.example.market.SquareMarketSnapshot(
      goldOzUsd = 3110.34768, goldKarats = karats,
      currencies = listOf(com.example.market.CurrencySquareRate("USD", "US Dollar", "دولار", "🇺🇸", "$", 135.0, 238.0, 240.0))
    )
    val holdings = listOf(
      com.example.market.GoldAssetHolding(id = "g1", karat = 24, grams = 2.0, label = "24K Bar"),
      com.example.market.GoldAssetHolding(id = "g2", karat = 18, grams = 10.0, label = "Ring"),
      com.example.market.GoldAssetHolding(id = "g_bad", karat = 18, grams = 0.0)
    )
    val decoded = com.example.market.GoldAssetCodec.parseHoldings(com.example.market.GoldAssetCodec.encodeHoldings(holdings))
    assertEquals(2, decoded.size)

    val eval = com.example.market.GoldValuationEngine.evaluatePortfolio(decoded, snapshot)
    assertTrue(eval.hasLivePrices)
    assertEquals(12.0, eval.totalGrams, 0.001)
    assertEquals(950.0, eval.totalValueUsd, 0.01)
    assertEquals(228_000.0, eval.totalValueDzdParallel, 1.0)
    assertEquals(12_000.0, com.example.market.GoldValuationEngine.convertUsdToSquareParallelDzd(50.0, snapshot)!!, 0.01)
  }

  @Test
  fun squareMarket_fiveNewMajorSources_parsersAndCodec_workCorrectly() {
    val allSources = com.example.market.SquareMarketCatalog.availableSources
    assertEquals(18, allSources.size)
    assertEquals(
      setOf(
        com.example.market.SquareMarketCatalog.SOURCE_KRAKEN_GOLD,
        com.example.market.SquareMarketCatalog.SOURCE_EXCHANGERATE_API_V4,
        com.example.market.SquareMarketCatalog.SOURCE_FXRATES_API,
        com.example.market.SquareMarketCatalog.SOURCE_OKX_MARKET,
        com.example.market.SquareMarketCatalog.SOURCE_BYBIT_MARKET
      ),
      allSources.filter { it.isNewMajor }.map { it.id }.toSet()
    )

    assertEquals(com.example.market.SquareMarketCatalog.ALL_SOURCE_IDS, com.example.market.SquareMarketCodec.parseEnabledSourceIds(""))
    val customSubset = setOf(com.example.market.SquareMarketCatalog.SOURCE_KRAKEN_GOLD, com.example.market.SquareMarketCatalog.SOURCE_OKX_MARKET)
    assertEquals(customSubset, com.example.market.SquareMarketCodec.parseEnabledSourceIds(com.example.market.SquareMarketCodec.encodeEnabledSourceIds(customSubset)))

    val krakenQuote = com.example.market.SquareMarketCatalog.parseKrakenPaxgResponse("""{"error":[],"result":{"PAXGUSD":{"c":["2940.50","0.2"],"o":"2900.00"}}}""")
    assertEquals(2940.50, krakenQuote!!.priceOzUsd, 0.01)
    assertEquals("Kraken", krakenQuote.source)

    val bybitQuote = com.example.market.SquareMarketCatalog.parseBybitPaxgResponse("""{"retCode":0,"result":{"list":[{"lastPrice":"2935.0","price24hPcnt":"0.015"}]}}""")
    assertEquals(2935.0, bybitQuote!!.priceOzUsd, 0.01)
    assertEquals(1.5, bybitQuote.change24hPercent, 0.01)

    val okxQuote = com.example.market.SquareMarketCatalog.parseOkxXautResponse("""{"code":"0","data":[{"last":"2938.2","open24h":"2910.0"}]}""")
    assertEquals(2938.2, okxQuote!!.priceOzUsd, 0.01)

    val erV4Rates = com.example.market.SquareMarketCatalog.parseExchangeRateApiV4Response("""{"rates":{"DZD":134.0,"EUR":0.92,"GBP":0.79}}""")
    assertEquals(134.0, erV4Rates["USD"] ?: 0.0, 0.01)
    assertEquals(134.0 / 0.92, erV4Rates["EUR"] ?: 0.0, 0.05)

    val fxRates = com.example.market.SquareMarketCatalog.parseFxRatesApiResponse("""{"success":true,"rates":{"DZD":134.5,"EUR":0.91}}""")
    assertEquals(134.5, fxRates["USD"] ?: 0.0, 0.01)
    assertEquals(134.5 / 0.91, fxRates["EUR"] ?: 0.0, 0.05)

    assertEquals(247.0, com.example.market.SquareMarketCatalog.parseOkxP2pMedianDzd("""{"data":{"sell":[{"price":"246.0"},{"price":"247.0"},{"price":"248.0"}]}}""", "sell") ?: 0.0, 0.01)
    assertEquals(246.5, com.example.market.SquareMarketCatalog.parseBybitP2pMedianDzd("""{"result":{"items":[{"price":"245.5"},{"price":"246.5"},{"price":"247.5"}]}}""") ?: 0.0, 0.01)

    val localizedAr = com.example.market.SquareMarketCatalog.localizeSquareSourceLabel("Kraken + OKX + Bybit + ExchangeRate-API + FXRatesAPI", isArabic = true)
    assertTrue(localizedAr.contains("كراكن"))
    assertTrue(localizedAr.contains("أو كيه إكس"))
    assertTrue(localizedAr.contains("بايبت"))
    assertTrue(localizedAr.contains("إكستشينج ريت"))
    assertTrue(localizedAr.contains("أف إكس ريتس"))
  }

  @Test
  fun squareMarket_usedGoldKarats_24hComparisonAndTickerFiltering_workAccurately() {
    val goldOzUsd = 3110.34768
    val karats = com.example.market.SquareMarketCatalog.buildGoldKarats(goldOzUsd, 135.0, 240.0)
    val usedKarats = com.example.market.SquareMarketCatalog.buildUsedGoldKarats(goldOzUsd, 135.0, 240.0)
    assertEquals(karats.size, usedKarats.size)
    assertTrue(usedKarats.all { it.isUsed })

    val used18 = usedKarats.first { it.karat == 18 }
    assertEquals(71.25, used18.pricePerGramUsd, 0.01)
    assertEquals(17100.0, used18.pricePerGramDzdParallel, 0.5)
    assertEquals(71.25 * 135.0, used18.pricePerGramDzdBank, 0.5)

    val legacyEncoded = com.example.market.SquareMarketCodec.encodeSnapshot(
      com.example.market.SquareMarketSnapshot(version = 3, goldOzUsd = goldOzUsd, goldKarats = karats, usedGoldKarats = emptyList())
    )
    val hydrated = com.example.market.SquareMarketCodec.parseSnapshot(legacyEncoded)
    assertNotNull(hydrated)
    assertEquals(karats.size, hydrated!!.usedGoldKarats.size)
    assertTrue(hydrated.usedGoldKarats.all { it.isUsed })

    val usedRows = com.example.ui.components.buildSquareTickerRows(
      hydrated, com.example.ui.components.SquarePrimaryTab.USED_GOLD, com.example.ui.components.SquareVenueFilter.ALL, emptySet(), "مستعمل"
    )
    assertEquals(usedKarats.size, usedRows.size)
    assertTrue(usedRows.all { it.id.startsWith("XAU_USED_") })

    val utc = java.util.TimeZone.getTimeZone("UTC")
    val day1 = 1_763_200_000_000L
    val day2 = day1 + 24 * 3_600_000L
    val snapDay1 = com.example.market.SquareMarketSnapshot(
      goldOzUsd = 3000.0,
      goldKarats = com.example.market.SquareMarketCatalog.buildGoldKarats(3000.0, 135.0, 240.0),
      usedGoldKarats = com.example.market.SquareMarketCatalog.buildUsedGoldKarats(3000.0, 135.0, 240.0),
      updatedAtMillis = day1
    )
    val (_, base1) = com.example.market.SquareMarketCatalog.apply24hPriceComparison(snapDay1, "", day1, utc)
    val snapDay2 = com.example.market.SquareMarketSnapshot(
      goldOzUsd = 3150.0,
      goldKarats = com.example.market.SquareMarketCatalog.buildGoldKarats(3150.0, 135.0, 240.0),
      usedGoldKarats = com.example.market.SquareMarketCatalog.buildUsedGoldKarats(3150.0, 135.0, 240.0),
      updatedAtMillis = day2
    )
    val (comparedDay2, _) = com.example.market.SquareMarketCatalog.apply24hPriceComparison(snapDay2, base1, day2, utc)
    val day2Used18 = comparedDay2.usedGoldKarats.first { it.karat == 18 }
    assertTrue(day2Used18.has24hBaseline)
    assertEquals(5.0, day2Used18.change24hParallelPercent, 0.05)
  }
}
