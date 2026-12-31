package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeAndCryptoUnitTest {

  @Test
  fun themeEngineCatalog_containsClassicAndAll30NewThemes_andResolvesDarkAndLight() {
    val themes = com.example.ui.theme.ThemeEngineCatalog.allThemes
    assertEquals(33, themes.size)
    assertEquals(33, themes.map { it.id }.toSet().size)

    val expectedNames = listOf(
      "Aura Royal Indigo", "Liquid Glass", "Neumorphism", "Dark Luxury", "Neo-Glassmorphism",
      "Cyberpunk Neon", "Minimalist Monochrome", "Emerald Opulence", "Champagne Gold",
      "OLED Midnight", "Royal Velvet", "Titanium Metal", "Rose Quartz & Slate", "Cyber Organic",
      "Sunset Gradient", "Deep Amethyst", "Neo-Brutalist Luxury", "Liquid Metal", "Frosted Glass",
      "Platinum Minimal", "Cosmic Nebula", "Retro Noir", "Warm Earthy Tones", "Cyber Metallic",
      "Deep Burgundy", "Neon Blueprint", "Soft Pastels", "Industrial Steel",
      "Holographic Hologram", "Obsidian Black", "Dual-Tone Contrast", "Bio-Luminescent",
      "Modern Swiss"
    )
    val actualNames = themes.map { it.nameEn }.toSet()
    expectedNames.forEach { expected ->
      assertTrue("Missing theme: $expected", actualNames.contains(expected))
    }

    themes.forEach { spec ->
      assertTrue(spec.nameEn.isNotBlank())
      assertTrue(spec.nameAr.isNotBlank())
      val dark = com.example.ui.theme.ThemeEngineCatalog.resolveColors(spec.id, isDark = true)
      val light = com.example.ui.theme.ThemeEngineCatalog.resolveColors(spec.id, isDark = false)
      assertTrue(dark.isDark)
      assertFalse(light.isDark)
      assertEquals(spec.id, dark.designStyle)
      assertEquals(spec.id, light.designStyle)
    }

    val fallback = com.example.ui.theme.ThemeEngineCatalog.findById("UNKNOWN_THEME_ID")
    assertEquals("AURA_FINTECH", fallback.id)
    assertTrue(com.example.ui.theme.ThemeEngineCatalog.resolveColors("NEUMORPHISM", isDark = true).isNeumorphic)
  }

  @Test
  fun binanceCryptoPortfolio_includesXrpFirst_parsesMarketPrices_andEnforcesHourlySync() {
    val catalog = com.example.crypto.BinanceCryptoCatalog.majorAssets
    assertTrue(catalog.size >= 15)
    assertEquals("XRP", catalog.first().symbol)
    assertNotNull(com.example.crypto.BinanceCryptoCatalog.findBySymbol("xrp"))
    assertNotNull(com.example.crypto.BinanceCryptoCatalog.findBySymbol("BTC"))
    assertNotNull(com.example.crypto.BinanceCryptoCatalog.findBySymbol("ETH"))
    assertNotNull(com.example.crypto.BinanceCryptoCatalog.findBySymbol("BNB"))
    assertNotNull(com.example.crypto.BinanceCryptoCatalog.findBySymbol("SOL"))

    val now = 10_000_000L
    assertTrue(com.example.crypto.BinanceCryptoCatalog.shouldRefreshMarketPrices(0L, now))
    assertFalse(com.example.crypto.BinanceCryptoCatalog.shouldRefreshMarketPrices(now - 1_800_000L, now))
    assertTrue(com.example.crypto.BinanceCryptoCatalog.shouldRefreshMarketPrices(now - 3_600_000L, now))

    val binanceJson = """
      [
        {"symbol":"XRPUSDT","lastPrice":"2.15","priceChangePercent":"4.50"},
        {"symbol":"BTCUSDT","lastPrice":"90000.00","priceChangePercent":"1.25"}
      ]
    """.trimIndent()
    val binanceParsed = com.example.crypto.BinanceCryptoCatalog.parseBinance24hrResponse(binanceJson, now)
    assertEquals(2.15, binanceParsed["XRP"]!!.priceUsd, 0.001)
    assertEquals(90000.0, binanceParsed["BTC"]!!.priceUsd, 0.01)
    assertEquals(1.0, binanceParsed["USDT"]!!.priceUsd, 0.001)

    val cgJson = """
      {
        "ripple":{"usd":2.18,"usd_24h_change":3.2},
        "bitcoin":{"usd":91000.0,"usd_24h_change":-0.5}
      }
    """.trimIndent()
    val cgParsed = com.example.crypto.BinanceCryptoCatalog.parseCoinGeckoResponse(cgJson, now)
    assertEquals(2.18, cgParsed["XRP"]!!.priceUsd, 0.001)
    assertEquals(91000.0, cgParsed["BTC"]!!.priceUsd, 0.01)

    val holdings = listOf(
      com.example.crypto.CryptoHoldingEntry(symbol = "XRP", quantity = 500.0),
      com.example.crypto.CryptoHoldingEntry(symbol = "BTC", quantity = 0.1)
    )
    assertEquals(10075.0, com.example.crypto.BinanceCryptoCatalog.calculatePortfolioTotalUsd(holdings, binanceParsed), 0.01)

    val decodedHoldings = com.example.crypto.BinanceCryptoCodec.parseHoldings(
      com.example.crypto.BinanceCryptoCodec.encodeHoldings(holdings)
    )
    assertEquals(2, decodedHoldings.size)
    assertEquals(500.0, decodedHoldings.first { it.symbol == "XRP" }.quantity, 0.001)

    val decodedPrices = com.example.crypto.BinanceCryptoCodec.parsePrices(
      com.example.crypto.BinanceCryptoCodec.encodePrices(binanceParsed)
    )
    assertEquals(2.15, decodedPrices["XRP"]!!.priceUsd, 0.001)
  }

  @Test
  fun cryptoHoldings_allowsDuplicateSameSymbolEntriesAndSumsTotal() {
    val entries = listOf(
      com.example.crypto.CryptoHoldingEntry(id = "lot_1", symbol = "XRP", quantity = 300.0, note = "Spot"),
      com.example.crypto.CryptoHoldingEntry(id = "lot_2", symbol = "XRP", quantity = 200.0, note = "Cold Wallet"),
      com.example.crypto.CryptoHoldingEntry(id = "lot_3", symbol = "BTC", quantity = 0.1, note = "Long Term")
    )
    val decoded = com.example.crypto.BinanceCryptoCodec.parseHoldings(
      com.example.crypto.BinanceCryptoCodec.encodeHoldings(entries)
    )
    assertEquals(3, decoded.size)
    assertEquals(2, decoded.count { it.symbol == "XRP" })
    assertEquals("Cold Wallet", decoded.first { it.id == "lot_2" }.note)

    val prices = mapOf(
      "XRP" to com.example.crypto.CryptoMarketPriceEntry("XRP", 2.0),
      "BTC" to com.example.crypto.CryptoMarketPriceEntry("BTC", 80000.0)
    )
    assertEquals(9000.0, com.example.crypto.BinanceCryptoCatalog.calculatePortfolioTotalUsd(decoded, prices), 0.01)
  }

  @Test
  fun binanceCryptoCatalog_supportsUsdtAndUsdcLiveParsingAndValuation() {
    val usdtSpec = com.example.crypto.BinanceCryptoCatalog.findBySymbol("USDT")
    val usdcSpec = com.example.crypto.BinanceCryptoCatalog.findBySymbol("USDC")
    assertNotNull(usdtSpec)
    assertNotNull(usdcSpec)
    assertTrue(usdtSpec!!.isStablecoin)
    assertTrue(usdcSpec!!.isStablecoin)
    assertEquals("USDCUSDT", usdcSpec.binancePair)
    assertEquals("usd-coin", usdcSpec.coingeckoId)

    val now = 1_763_200_000_000L
    val binanceJson = """
      [
        {"symbol":"XRPUSDT","lastPrice":"2.50","priceChangePercent":"3.00"},
        {"symbol":"USDCUSDT","lastPrice":"0.9998","priceChangePercent":"-0.01"}
      ]
    """.trimIndent()
    val binanceParsed = com.example.crypto.BinanceCryptoCatalog.parseBinance24hrResponse(binanceJson, now)
    assertEquals(1.0, binanceParsed["USDT"]!!.priceUsd, 0.001)
    assertEquals(0.9998, binanceParsed["USDC"]!!.priceUsd, 0.0001)

    val cgJson = """
      {
        "tether":{"usd":1.001,"usd_24h_change":0.02},
        "usd-coin":{"usd":0.9999,"usd_24h_change":-0.01}
      }
    """.trimIndent()
    val cgParsed = com.example.crypto.BinanceCryptoCatalog.parseCoinGeckoResponse(cgJson, now)
    assertEquals(1.001, cgParsed["USDT"]!!.priceUsd, 0.0001)
    assertEquals(0.9999, cgParsed["USDC"]!!.priceUsd, 0.0001)

    val stableHoldings = listOf(
      com.example.crypto.CryptoHoldingEntry(symbol = "USDT", quantity = 250.0),
      com.example.crypto.CryptoHoldingEntry(symbol = "USDC", quantity = 150.0)
    )
    assertEquals(400.0, com.example.crypto.BinanceCryptoCatalog.calculatePortfolioTotalUsd(stableHoldings, emptyMap()), 0.01)
    assertEquals(250.0 + 150.0 * 0.9998, com.example.crypto.BinanceCryptoCatalog.calculatePortfolioTotalUsd(stableHoldings, binanceParsed), 0.01)
  }
}
