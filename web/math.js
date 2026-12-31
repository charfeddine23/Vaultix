import { CRYPTO_ASSETS } from "./catalogs.js";
import { TROY_OUNCE_IN_GRAMS } from "./firebase.js";
import { clamp } from "./helpers.js";
import { S } from "./state.js";

    // ------------------------------------------------------------------
    // 6. FINANCIAL SUMMARY MATH (Parity with VaultixViewModel.kt)
    // ------------------------------------------------------------------
    export function computeGoldValuation() {
      const karats = (S.squareSnapshot && Array.isArray(S.squareSnapshot.goldKarats)) ? S.squareSnapshot.goldKarats : [];
      const fallbackOzUsd = (S.squareSnapshot && S.squareSnapshot.goldOzUsd > 0) ? S.squareSnapshot.goldOzUsd : 2750;
      const usdPara = (S.squareSnapshot && Array.isArray(S.squareSnapshot.currencies))
        ? (S.squareSnapshot.currencies.find((c) => c.code === "USD")?.parallelSellDzd || 243)
        : 243;
      const usdBank = (S.squareSnapshot && Array.isArray(S.squareSnapshot.currencies))
        ? (S.squareSnapshot.currencies.find((c) => c.code === "USD")?.bankRateDzd || 134)
        : 134;

      let totalGrams = 0, totalParaDzd = 0, totalBankDzd = 0, totalUsd = 0;
      const items = S.goldHoldings.filter((h) => Number(h.grams) > 0 && Number(h.karat) > 0).map((h) => {
        const k = Number(h.karat), g = Number(h.grams);
        const found = karats.find((x) => Number(x.karat) === k);
        const pUsd = found?.pricePerGramUsd || ((fallbackOzUsd / TROY_OUNCE_IN_GRAMS) * (k / 24));
        const pPara = found?.pricePerGramDzdParallel || (pUsd * usdPara);
        const pBank = found?.pricePerGramDzdBank || (pUsd * usdBank);
        totalGrams += g;
        totalUsd += g * pUsd;
        totalParaDzd += g * pPara;
        totalBankDzd += g * pBank;
        return { holding: h, perGramPara: pPara, perGramBank: pBank, perGramUsd: pUsd, valPara: g * pPara, valBank: g * pBank, valUsd: g * pUsd };
      });
      return { items, totalGrams, totalParaDzd, totalBankDzd, totalUsd, hasLivePrices: karats.length > 0 };
    }

    export function computeCryptoValuation() {
      const usdPara = (S.squareSnapshot && Array.isArray(S.squareSnapshot.currencies))
        ? (S.squareSnapshot.currencies.find((c) => c.code === "USD")?.parallelSellDzd || 243)
        : 243;
      let totalUsd = 0;
      const items = S.binanceHoldings.filter((h) => Number(h.quantity) > 0).map((h) => {
        const sym = String(h.symbol || "").toUpperCase();
        const spec = CRYPTO_ASSETS.find((c) => c.symbol === sym) || { symbol: sym, nameEn: sym, nameAr: sym, color: "#94A3B8" };
        const priceObj = S.binancePrices[sym];
        const unitUsd = spec.stable ? 1.0 : Number(priceObj?.priceUsd || 0);
        const valUsd = Number(h.quantity) * unitUsd;
        totalUsd += valUsd;
        return { holding: h, spec, unitUsd, chg24h: Number(priceObj?.change24hPercent || 0), valUsd, valDzd: valUsd * usdPara };
      });
      return { items, totalUsd, totalDzdParallel: totalUsd * usdPara, usdPara };
    }

    export function computeSalaryCycleBoundsMillis(referenceMillis = Date.now(), paydayOfMonth = 1) {
      const safePayday = clamp(Math.round(Number(paydayOfMonth || 1)), 1, 31);
      const maxDayIn = (y, m) => new Date(y, m + 1, 0).getDate();
      const startOfCycle = (y, m) => new Date(y, m, clamp(safePayday, 1, maxDayIn(y, m)), 0, 0, 0, 0).getTime();
      const now = new Date(referenceMillis);
      const y = now.getFullYear(), m = now.getMonth(), d = now.getDate();
      const thisPayday = clamp(safePayday, 1, maxDayIn(y, m));
      let sY = y, sM = m, eY = y, eM = m + 1;
      if (d < thisPayday) {
        sM = m - 1;
        eM = m;
      }
      if (sM < 0) { sM = 11; sY -= 1; }
      if (eM > 11) { eM = 0; eY += 1; }
      return [startOfCycle(sY, sM), startOfCycle(eY, eM)];
    }

    export function computeFinancialSummary() {
      let totalIncome = 0, totalExpense = 0;
      for (const tx of S.transactions) {
        const amt = Number(tx.amount || 0);
        if (tx.type === "INCOME") totalIncome += amt;
        else if (tx.type === "EXPENSE") totalExpense += amt;
      }
      const savingsWallet = Number(S.primary.savingsWalletBalance || 0);
      const savingsExternal = Math.max(0, Number(S.primary.savingsExternalBalance || 0));
      const baseBal = S.hasCloudPrimaryDoc ? 0 : Number(S.baseBalance || 0);
      const grossBalance = baseBal + totalIncome - totalExpense;
      const availableLiquidity = grossBalance - savingsWallet + savingsExternal;
      let owedByMe = 0, owedToMe = 0;
      for (const d of S.debts) {
        if (d.paid) continue;
        const rem = Number(d.remainingAmount != null ? d.remainingAmount : d.amount || 0);
        if (d.type === "OWED_BY_ME") owedByMe += rem;
        else if (d.type === "OWED_TO_ME") owedToMe += rem;
      }
      const gold = computeGoldValuation();
      const crypto = computeCryptoValuation();
      const assetsDzd = gold.totalParaDzd + crypto.totalDzdParallel;
      const savingsWithAssets = S.primary.includeAssetsInSavingsTotal ? (savingsWallet + assetsDzd) : savingsWallet;
      return {
        totalIncome,
        totalExpense,
        grossBalance,
        savingsWallet,
        availableLiquidity,
        owedByMe,
        owedToMe,
        gold,
        crypto,
        assetsDzd,
        savingsWithAssets
      };
    }

