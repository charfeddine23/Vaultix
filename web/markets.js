import { CRYPTO_ASSETS, GOLD_KARATS, SQUARE_CURRENCIES, SQUARE_SOURCES } from "./catalogs.js";
import { pushAssetsSettings } from "./cloud-sync-ops.js";
import { TROY_OUNCE_IN_GRAMS, USED_GOLD_MELT_FACTOR } from "./firebase.js";
import { showToast, tr } from "./helpers.js";
import { render } from "./router.js";
import { S, rebuildParsedCaches } from "./state.js";

    // ------------------------------------------------------------------
    // 7. LIVE MARKETS REFRESH (Binance + Exchange Rates + Gold + Square)
    // ------------------------------------------------------------------
    export async function refreshAllMarkets(showFeedback = true) {
      if (S.refreshingMarkets) return;
      S.refreshingMarkets = true;
      render();
      try {
        // 1. Binance Crypto Prices
        const pairs = CRYPTO_ASSETS.filter((a) => !a.stable).map((a) => `"${a.pair}"`).join(",");
        let binanceArr = [];
        try {
          const res = await fetch(`https://api.binance.com/api/v3/ticker/24hr?symbols=[${encodeURIComponent(pairs).replace(/%22/g, "\"")}]`);
          if (res.ok) {
            const data = await res.json();
            const mapByPair = {};
            data.forEach((d) => { mapByPair[d.symbol] = d; });
            binanceArr = CRYPTO_ASSETS.map((a) => {
              if (a.stable) return { symbol: a.symbol, priceUsd: 1.0, change24hPercent: 0, updatedAtMillis: Date.now(), source: "Fixed Peg" };
              const t = mapByPair[a.pair];
              return { symbol: a.symbol, priceUsd: Number(t?.lastPrice || 0), change24hPercent: Number(t?.priceChangePercent || 0), updatedAtMillis: Date.now(), source: "Binance" };
            });
          }
        } catch {}

        // Fallback CoinGecko for Binance prices if Binance API blocked by CORS/network
        if (!binanceArr.length) {
          try {
            const ids = CRYPTO_ASSETS.map((a) => a.cg).join(",");
            const res = await fetch(`https://api.coingecko.com/api/v3/simple/price?ids=${ids}&vs_currencies=usd&include_24hr_change=true`);
            if (res.ok) {
              const cg = await res.json();
              binanceArr = CRYPTO_ASSETS.map((a) => {
                const entry = cg[a.cg];
                return { symbol: a.symbol, priceUsd: a.stable ? 1.0 : Number(entry?.usd || 0), change24hPercent: Number(entry?.usd_24h_change || 0), updatedAtMillis: Date.now(), source: "CoinGecko" };
              });
            }
          } catch {}
        }
        if (binanceArr.length) {
          S.assets.binancePricesJson = JSON.stringify(binanceArr);
          S.assets.binanceLastPriceSyncMillis = Date.now();
        }

        // 2. Square Market Snapshot (Official Bank Rates + Gold Oz + Parallel Square)
        let goldOzUsd = S.squareSnapshot?.goldOzUsd || 2750;
        let goldChg = S.squareSnapshot?.gold24hChangePercent || 0;
        let goldSource = "Binance PAXG";
        try {
          const paxgRes = await fetch("https://api.binance.com/api/v3/ticker/24hr?symbol=PAXGUSDT");
          if (paxgRes.ok) {
            const p = await paxgRes.json();
            if (Number(p.lastPrice) > 1000) {
              goldOzUsd = Number(p.lastPrice);
              goldChg = Number(p.priceChangePercent || 0);
              goldSource = "Binance Spot (PAXG)";
            }
          }
        } catch {}

        let bankRates = {};
        let bankSource = "Reference Bank";
        try {
          const fxRes = await fetch("https://open.er-api.com/v6/latest/DZD");
          if (fxRes.ok) {
            const fx = await fxRes.json();
            if (fx && fx.rates) {
              SQUARE_CURRENCIES.forEach((c) => {
                const r = Number(fx.rates[c.code] || 0);
                if (r > 0) bankRates[c.code] = Number((1 / r).toFixed(2));
              });
              bankSource = "Open ER-API";
            }
          }
        } catch {}

        // Derive parallel rates synced cleanly from EUR/USD Square spread
        const prevCurrencies = (S.squareSnapshot && Array.isArray(S.squareSnapshot.currencies)) ? S.squareSnapshot.currencies : [];
        const baseUsdPara = prevCurrencies.find((c) => c.code === "USD")?.parallelSellDzd || 243.0;
        const usdBank = bankRates.USD || 134.0;
        const spreadRatio = baseUsdPara / usdBank;

        const currencies = SQUARE_CURRENCIES.map((spec) => {
          const prev = prevCurrencies.find((p) => p.code === spec.code);
          const bankRateDzd = bankRates[spec.code] || prev?.bankRateDzd || spec.defBank;
          const parallelSellDzd = prev?.parallelSellDzd > 0 ? prev.parallelSellDzd : Number((bankRateDzd * spreadRatio).toFixed(2));
          const parallelBuyDzd = prev?.parallelBuyDzd > 0 ? prev.parallelBuyDzd : Number((parallelSellDzd - 2.0).toFixed(2));
          return {
            code: spec.code,
            nameEn: spec.en,
            nameAr: spec.ar,
            flag: spec.flag,
            symbol: spec.symbol,
            bankRateDzd,
            parallelBuyDzd,
            parallelSellDzd,
            parallelSource: prev?.parallelSource || "Square / P2P",
            sourceCount: S.squareEnabledSourceIds.length,
            change24hParallelPercent: prev?.change24hParallelPercent || 0,
            change24hBankPercent: prev?.change24hBankPercent || 0,
            previousParallelSellDzd: prev?.previousParallelSellDzd || parallelSellDzd,
            previousBankRateDzd: prev?.previousBankRateDzd || bankRateDzd,
            has24hBaseline: Boolean(prev?.has24hBaseline)
          };
        });

        const activeUsdPara = currencies.find((c) => c.code === "USD")?.parallelSellDzd || baseUsdPara;
        const mkKarats = (isUsed) => GOLD_KARATS.map((gk) => {
          const factor = (gk.k / 24) * (isUsed ? USED_GOLD_MELT_FACTOR : 1);
          const pUsd = Number(((goldOzUsd / TROY_OUNCE_IN_GRAMS) * factor).toFixed(2));
          return {
            karat: gk.k,
            purityLabel: gk.purity,
            titleEn: isUsed ? gk.usedEn : gk.en,
            titleAr: isUsed ? gk.usedAr : gk.ar,
            pricePerGramUsd: pUsd,
            pricePerGramDzdParallel: Math.round(pUsd * activeUsdPara),
            pricePerGramDzdBank: Math.round(pUsd * usdBank),
            change24hParallelPercent: goldChg,
            change24hBankPercent: goldChg,
            change24hUsdPercent: goldChg,
            isUsed
          };
        });

        const snapshot = {
          version: 4,
          goldOzUsd,
          gold24hChangePercent: goldChg,
          goldSource,
          bankSource,
          parallelSource: "P2P/Square",
          goldSourceCount: S.squareEnabledSourceIds.filter((id) => SQUARE_SOURCES.find((s) => s.id === id && s.cat === "GOLD")).length,
          bankSourceCount: S.squareEnabledSourceIds.filter((id) => SQUARE_SOURCES.find((s) => s.id === id && s.cat === "BANK")).length,
          parallelSourceCount: S.squareEnabledSourceIds.filter((id) => SQUARE_SOURCES.find((s) => s.id === id && s.cat === "PARALLEL")).length,
          goldKarats: mkKarats(false),
          usedGoldKarats: mkKarats(true),
          currencies,
          updatedAtMillis: Date.now()
        };

        S.assets.squareMarketSnapshotJson = JSON.stringify(snapshot);
        S.assets.squareLastPriceSyncMillis = Date.now();
        rebuildParsedCaches();
        await pushAssetsSettings();
        if (showFeedback) showToast(tr("Live market rates updated", "تم تحديث أسعار السوق والعملات الرقمية"));
      } catch (err) {
        if (showFeedback) showToast(tr("Market refresh partial/offline", "تعذر جلب بعض الأسعار المباشرة"));
      } finally {
        S.refreshingMarkets = false;
        render();
      }
    }

