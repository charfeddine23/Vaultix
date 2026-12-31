import { normalizeCardSlot } from "./card-utils.js";
import { EXPENSE_CATEGORIES, INCOME_CATEGORIES, SQUARE_CURRENCIES, SQUARE_SOURCES, THEME_CATEGORIES } from "./catalogs.js";
import { idbKeyStore, vaultCrypto } from "./crypto.js";
import { PRIMARY_GLASS_DEFAULTS, STORAGE_KEYS, VALID_DEBT_SORTS, VALID_DISPLAY_ROUTES, VALID_TX_SORTS } from "./firebase.js";
import { activeSnapshotStorageKey, clamp, safeJsonParse } from "./helpers.js";

    // ------------------------------------------------------------------
    // 4. APPLICATION STATE STORE
    // ------------------------------------------------------------------
    export function defaultPrimarySettings() {
      return {
        userId: "",
        salaryAmount: 0,
        salaryPayday: 1,
        salaryEmployer: "",
        salaryAutoCredit: false,
        lastCreditedMonthYear: "",
        biometricEnabled: false,
        autoLockTimeoutSeconds: 30,
        hasCompletedPermissionsOnboarding: true,
        savingsWalletBalance: 0,
        savingsExternalBalance: 0,
        savingsGoalAmount: 0,
        savingsHistoryJson: "[]",
        includeAssetsInSavingsTotal: true,
        goldAssetHoldingsJson: "[]",
        binanceHoldingsJson: "[]",
        cardHubOrderJson: JSON.stringify(["CLASSIC", "VISA", "THIRD"]),
        classicCardBankStyle: "EDAHABIA",
        classicCardHolderName: "",
        classicCardExpiry: "12/28",
        visaCardProvider: "DEFAULT",
        visaCardHolderName: "",
        visaCardExpiry: "12/28",
        visaCardBalance: 0,
        thirdCardEnabled: false,
        thirdCardProvider: "BYBIT",
        thirdCardHolderName: "",
        thirdCardExpiry: "12/28",
        thirdCardBalance: 0,
        firstName: "",
        lastName: "",
        localUsername: "",
        localWilayaCode: "",
        localWilayaName: "",
        localCommuneName: "",
        language: "en",
        themeMode: "DARK",
        designStyle: "LIQUID_GLASS",
        stealthMode: false,
        breathingGlowEnabled: true,
        screenshotProtectionEnabled: false,
        amoledBlackEnabled: false,
        glassIntensity: "BALANCED",
        cornerStyle: "ROUNDED",
        fontStylePreference: "DEFAULT",
        tabularNumbersEnabled: false,
        layoutDensity: "COMFORTABLE",
        reduceMotionEnabled: false,
        powerSavingModeEnabled: false,
        hapticFeedbackEnabled: true,
        stealthOnLaunch: false,
        ...PRIMARY_GLASS_DEFAULTS,
        lastBackupTimestamp: 0
      };
    }

    export function defaultAssetsSettings() {
      return {
        goldAssetHoldingsJson: "[]",
        binanceHoldingsJson: "[]",
        binancePricesJson: "[]",
        binanceLastPriceSyncMillis: 0,
        squareMarketSnapshotJson: "",
        squareLastPriceSyncMillis: 0,
        squareDailyBaselineJson: "",
        squarePinnedIdsJson: JSON.stringify(["XAU_SPOT", "XAU_24K", "XAU_18K", "EUR", "USD"]),
        squareSyncIntervalMinutes: 60,
        squareEnabledSourceIdsJson: JSON.stringify(SQUARE_SOURCES.map((s) => s.id))
      };
    }

    export function defaultSmsSyncSettings() {
      return {
        baridiMobSmsSyncEnabled: true,
        pendingSmsSuggestionsJson: "[]",
        processedSmsKeysJson: "[]",
        smsSyncBaselineTimestampMillis: 0,
        latestSmsBalanceAmount: -1,
        latestSmsBalanceUpdatedAt: 0,
        smsBalanceHistoryJson: "[]",
        detectedSmsTaxesJson: "[]",
        detectedFailedSmsTransactionsJson: "[]",
        dismissedFailedSmsIdsJson: "[]",
        autoAddTaxesEnabled: false,
        autoAddTaxesBaselineMillis: 0
      };
    }

    export function defaultSecrets() {
      return {
        classicCardNumber: "",
        classicCardCvc: "",
        visaCardNumber: "",
        visaCardCvc: "",
        thirdCardNumber: "",
        thirdCardCvc: "",
        vaultKeysJson: "[]",
        ccpAccountsJson: "[]",
        latestSmsBalanceRawSnippet: "",
        avatarBase64: ""
      };
    }

    export const S = {
      route: "cards_hub",
      routeHistory: [],
      drawerOpen: false,
      activeCardSlot: "CLASSIC", // CLASSIC | VISA | THIRD
      isGuest: false,
      user: null,
      fbApp: null,
      fbAuth: null,
      fbDb: null,
      unsubs: [],
      syncGeneration: 0,
      archivedSmsDecryptedCache: new Map(),
      syncStatus: "Local", // Local | Syncing | Synced | Error
      lastSyncMillis: 0,
      hasCloudPrimaryDoc: false,
      baseBalance: 0,
      primary: defaultPrimarySettings(),
      assets: defaultAssetsSettings(),
      smsSync: defaultSmsSyncSettings(),
      secrets: defaultSecrets(),
      transactions: [],
      debts: [],
      archivedSms: [],
      webPinEnvelope: null,
      pinUnlocked: true,
      sessionPin: null,
      // Parsed caches
      savingsHistory: [],
      goldHoldings: [],
      binanceHoldings: [],
      binancePrices: {},
      squareSnapshot: null,
      squarePinnedIds: ["XAU_SPOT", "XAU_24K", "XAU_18K", "EUR", "USD"],
      squareEnabledSourceIds: SQUARE_SOURCES.map((s) => s.id),
      pendingSms: [],
      smsBalanceHistory: [],
      detectedTaxes: [],
      failedSms: [],
      dismissedFailedIds: [],
      vaultKeys: [],
      ccpAccounts: [],
      // UI filter/tab/container states
      txTab: "EXPENSE",
      txSearchIncome: "",
      txSearchExpense: "",
      txCatIncome: "ALL",
      txCatExpense: "ALL",
      txSortIncome: "DATE_DESC",
      txSortExpense: "DATE_DESC",
      debtTab: "OWED_BY_ME",
      debtShowPaid: false,
      debtSort: "DUE_ASC",
      insightsShowAllHistory: false,
      smsTab: 0,
      smsArchiveSearch: "",
      smsShowAllArchive: false,
      keyCatFilter: "ALL",
      keySearch: "",
      ccpSearch: "",
      squareSearch: "",
      squareGoldUsed: false,
      squareCalcAmt: 100,
      squareCalcCur: "EUR",
      themeCatFilter: "ALL",
      flippedCardSlot: null,
      scrollTop: 0,
      __pendingRestoreScrollTop: null,
      __activeDisplayRealmLoaded: null,
      revealedCardSecrets: {},
      revealedKeyIds: {},
      refreshingMarkets: false,
      lastSmsTestResult: null,
      smsTestInput: "",
      pendingCloudSecretsEnvelope: null,
      lastCloudSecretsEnvelopeJson: null,
      vaultixStateLoaded: false,
      pendingWebOps: null,
      pendingImportText: null,
      confirmAction: null,
      // Drawer settings + SMS log + Developer Console state
      drawerSettingsRoute: null,
      processedSmsKeys: [],
      smsShowAllBalanceHistory: false,
      smsPeekRawIds: {},
      isDeveloper: false,
      devEmail: "",
      devCheckingAccess: false,
      devLoadingConsole: false,
      devUpdatingEmail: false,
      devStats: { totalUsers: 0, activeUsers7d: 0, newUsers7d: 0, openErrorsCount: 0, resolvedErrorsCount: 0 },
      devReports: [],
      devTab: "ERRORS",
      devStatusFilter: "OPEN",
      devErrorMessage: "",
      devExpandedReportIds: {},
      devNewEmailInput: "",
      devConfirmEmailInput: ""
    };

    export function activeDisplayRealmId() {
      if (S.user && S.user.uid && !S.isGuest) {
        return `cloud_${String(S.user.uid).replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 128)}`;
      }
      if (S.isGuest) return "guest_local";
      return null;
    }

    export function defaultDisplayContainerState() {
      return {
        route: "cards_hub",
        routeHistory: [],
        activeCardSlot: "CLASSIC",
        flippedCardSlot: null,
        txSearchIncome: "",
        txSearchExpense: "",
        txCatIncome: "ALL",
        txCatExpense: "ALL",
        txSortIncome: "DATE_DESC",
        txSortExpense: "DATE_DESC",
        debtTab: "OWED_BY_ME",
        debtShowPaid: false,
        debtSort: "DUE_ASC",
        insightsShowAllHistory: false,
        smsTab: 0,
        smsArchiveSearch: "",
        smsShowAllArchive: false,
        keyCatFilter: "ALL",
        keySearch: "",
        ccpSearch: "",
        squareSearch: "",
        squareGoldUsed: false,
        squareCalcAmt: 100,
        squareCalcCur: "EUR",
        themeCatFilter: "ALL",
        scrollTop: 0,
        updatedAtMillis: 0
      };
    }

    function sanitizeDisplayContainerState(raw) {
      const def = defaultDisplayContainerState();
      if (!raw || typeof raw !== "object" || Array.isArray(raw)) return def;
      const route = VALID_DISPLAY_ROUTES.has(raw.route) ? raw.route : def.route;
      const routeHistory = Array.isArray(raw.routeHistory)
        ? raw.routeHistory.filter((r) => typeof r === "string" && VALID_DISPLAY_ROUTES.has(r)).slice(-24)
        : [];
      const activeCardSlot = normalizeCardSlot(raw.activeCardSlot) || def.activeCardSlot;
      const flippedCardSlot = raw.flippedCardSlot ? (normalizeCardSlot(raw.flippedCardSlot) || null) : null;
      const incCatIds = new Set(INCOME_CATEGORIES.map((c) => c.id));
      const expCatIds = new Set(EXPENSE_CATEGORIES.map((c) => c.id));
      const curCodes = new Set(SQUARE_CURRENCIES.map((c) => c.code));
      const themeCats = new Set(THEME_CATEGORIES.map((c) => c.id));
      const calcAmtNum = Number(raw.squareCalcAmt);
      return {
        route,
        routeHistory,
        activeCardSlot,
        flippedCardSlot,
        txSearchIncome: String(raw.txSearchIncome || "").slice(0, 120),
        txSearchExpense: String(raw.txSearchExpense || "").slice(0, 120),
        txCatIncome: (raw.txCatIncome === "ALL" || incCatIds.has(raw.txCatIncome)) ? raw.txCatIncome : "ALL",
        txCatExpense: (raw.txCatExpense === "ALL" || expCatIds.has(raw.txCatExpense)) ? raw.txCatExpense : "ALL",
        txSortIncome: VALID_TX_SORTS.has(raw.txSortIncome) ? raw.txSortIncome : "DATE_DESC",
        txSortExpense: VALID_TX_SORTS.has(raw.txSortExpense) ? raw.txSortExpense : "DATE_DESC",
        debtTab: raw.debtTab === "OWED_TO_ME" ? "OWED_TO_ME" : "OWED_BY_ME",
        debtShowPaid: Boolean(raw.debtShowPaid),
        debtSort: VALID_DEBT_SORTS.has(raw.debtSort) ? raw.debtSort : "DUE_ASC",
        insightsShowAllHistory: Boolean(raw.insightsShowAllHistory),
        smsTab: clamp(Math.round(Number(raw.smsTab ?? 0)), 0, 3),
        smsArchiveSearch: String(raw.smsArchiveSearch || "").slice(0, 120),
        smsShowAllArchive: Boolean(raw.smsShowAllArchive),
        keyCatFilter: ["ALL", "APP", "BANK", "EMAIL", "PIN"].includes(raw.keyCatFilter) ? raw.keyCatFilter : "ALL",
        keySearch: String(raw.keySearch || "").slice(0, 120),
        ccpSearch: String(raw.ccpSearch || "").slice(0, 120),
        squareSearch: String(raw.squareSearch || "").slice(0, 120),
        squareGoldUsed: Boolean(raw.squareGoldUsed),
        squareCalcAmt: (Number.isFinite(calcAmtNum) && calcAmtNum >= 0 && calcAmtNum <= 1e12) ? calcAmtNum : 100,
        squareCalcCur: curCodes.has(raw.squareCalcCur) ? raw.squareCalcCur : "EUR",
        themeCatFilter: themeCats.has(raw.themeCatFilter) ? raw.themeCatFilter : "ALL",
        scrollTop: clamp(Math.round(Number(raw.scrollTop || 0)), 0, 50000),
        updatedAtMillis: Math.max(0, Math.round(Number(raw.updatedAtMillis || 0)))
      };
    }

    function readDisplayStoreMap() {
      try {
        const raw = localStorage.getItem(STORAGE_KEYS.DISPLAY_CONTAINERS);
        if (!raw) return {};
        const parsed = JSON.parse(raw);
        return (parsed && typeof parsed === "object" && !Array.isArray(parsed)) ? parsed : {};
      } catch {
        return {};
      }
    }

    function writeDisplayStoreMap(map) {
      try {
        localStorage.setItem(STORAGE_KEYS.DISPLAY_CONTAINERS, JSON.stringify(map));
      } catch {}
    }

    export function getCurrentStageScrollTop() {
      if (typeof window === "undefined" || typeof document === "undefined") return Number(S.scrollTop || 0);
      const stageEl = document.getElementById("screenHost");
      return clamp(Math.round(Math.max(
        Number(window.scrollY || 0),
        Number(document.documentElement?.scrollTop || 0),
        Number(stageEl?.scrollTop || 0)
      )), 0, 50000);
    }

    function collectDisplayContainerState() {
      return sanitizeDisplayContainerState({
        route: S.route,
        routeHistory: S.routeHistory,
        activeCardSlot: S.activeCardSlot,
        flippedCardSlot: S.flippedCardSlot,
        txSearchIncome: S.txSearchIncome,
        txSearchExpense: S.txSearchExpense,
        txCatIncome: S.txCatIncome,
        txCatExpense: S.txCatExpense,
        txSortIncome: S.txSortIncome,
        txSortExpense: S.txSortExpense,
        debtTab: S.debtTab,
        debtShowPaid: S.debtShowPaid,
        debtSort: S.debtSort,
        insightsShowAllHistory: S.insightsShowAllHistory,
        smsTab: S.smsTab,
        smsArchiveSearch: S.smsArchiveSearch,
        smsShowAllArchive: S.smsShowAllArchive,
        keyCatFilter: S.keyCatFilter,
        keySearch: S.keySearch,
        ccpSearch: S.ccpSearch,
        squareSearch: S.squareSearch,
        squareGoldUsed: S.squareGoldUsed,
        squareCalcAmt: S.squareCalcAmt,
        squareCalcCur: S.squareCalcCur,
        themeCatFilter: S.themeCatFilter,
        scrollTop: getCurrentStageScrollTop(),
        updatedAtMillis: Date.now()
      });
    }

    export function saveDisplayContainerState(realmOverride = null) {
      const realm = realmOverride || activeDisplayRealmId();
      if (!realm) return null;
      const clean = collectDisplayContainerState();
      S.scrollTop = clean.scrollTop;
      const map = readDisplayStoreMap();
      map[realm] = clean;
      writeDisplayStoreMap(map);
      return clean;
    }

    export function applyDisplayContainerState(raw) {
      const clean = sanitizeDisplayContainerState(raw);
      S.route = clean.route;
      S.routeHistory = [...clean.routeHistory];
      S.activeCardSlot = clean.activeCardSlot;
      S.flippedCardSlot = clean.flippedCardSlot;
      S.txSearchIncome = clean.txSearchIncome;
      S.txSearchExpense = clean.txSearchExpense;
      S.txCatIncome = clean.txCatIncome;
      S.txCatExpense = clean.txCatExpense;
      S.txSortIncome = clean.txSortIncome;
      S.txSortExpense = clean.txSortExpense;
      S.debtTab = clean.debtTab;
      S.debtShowPaid = clean.debtShowPaid;
      S.debtSort = clean.debtSort;
      S.insightsShowAllHistory = clean.insightsShowAllHistory;
      S.smsTab = clean.smsTab;
      S.smsArchiveSearch = clean.smsArchiveSearch;
      S.smsShowAllArchive = clean.smsShowAllArchive;
      S.keyCatFilter = clean.keyCatFilter;
      S.keySearch = clean.keySearch;
      S.ccpSearch = clean.ccpSearch;
      S.squareSearch = clean.squareSearch;
      S.squareGoldUsed = clean.squareGoldUsed;
      S.squareCalcAmt = clean.squareCalcAmt;
      S.squareCalcCur = clean.squareCalcCur;
      S.themeCatFilter = clean.themeCatFilter;
      S.scrollTop = clean.scrollTop;
      S.__pendingRestoreScrollTop = clean.scrollTop;
      return clean;
    }

    export function loadDisplayContainerState(realmOverride = null) {
      const realm = realmOverride || activeDisplayRealmId();
      if (!realm) return false;
      const map = readDisplayStoreMap();
      if (!map[realm]) return false;
      applyDisplayContainerState(map[realm]);
      return true;
    }

    export function clearDisplayRealmState(realmId) {
      if (!realmId) return;
      const map = readDisplayStoreMap();
      if (Object.prototype.hasOwnProperty.call(map, realmId)) {
        delete map[realmId];
        writeDisplayStoreMap(map);
      }
    }

    export function rebuildParsedCaches() {
      S.savingsHistory = safeJsonParse(S.primary.savingsHistoryJson, []);
      S.goldHoldings = safeJsonParse(S.assets.goldAssetHoldingsJson || S.primary.goldAssetHoldingsJson, []);
      S.binanceHoldings = safeJsonParse(S.assets.binanceHoldingsJson || S.primary.binanceHoldingsJson, []);
      const bPricesArr = safeJsonParse(S.assets.binancePricesJson, []);
      const bMap = {};
      if (Array.isArray(bPricesArr)) {
        bPricesArr.forEach((p) => { if (p && p.symbol) bMap[p.symbol.toUpperCase()] = p; });
      }
      S.binancePrices = bMap;
      S.squareSnapshot = safeJsonParse(S.assets.squareMarketSnapshotJson, null);
      S.squarePinnedIds = safeJsonParse(S.assets.squarePinnedIdsJson, ["XAU_SPOT", "XAU_24K", "XAU_18K", "EUR", "USD"]);
      S.squareEnabledSourceIds = safeJsonParse(S.assets.squareEnabledSourceIdsJson, SQUARE_SOURCES.map((s) => s.id));
      S.pendingSms = safeJsonParse(S.smsSync.pendingSmsSuggestionsJson, []);
      S.processedSmsKeys = safeJsonParse(S.smsSync.processedSmsKeysJson, []);
      S.smsBalanceHistory = safeJsonParse(S.smsSync.smsBalanceHistoryJson, []);
      S.detectedTaxes = safeJsonParse(S.smsSync.detectedSmsTaxesJson, []);
      S.failedSms = safeJsonParse(S.smsSync.detectedFailedSmsTransactionsJson, []);
      S.dismissedFailedIds = safeJsonParse(S.smsSync.dismissedFailedSmsIdsJson, []);
      S.vaultKeys = safeJsonParse(S.secrets.vaultKeysJson, []);
      S.ccpAccounts = safeJsonParse(S.secrets.ccpAccountsJson, []);
    }

    const MAX_PROCESSED_SMS_KEYS = 2000;
    const MAX_PROCESSED_SMS_JSON_CHARS = 95000;
    export function canonicalSmsKey(rawId) {
      return String(rawId || "").trim().replace(/^added_log_/, "").replace(/^bal_op_/, "").trim();
    }
    export function normalizeProcessedSmsKeys(keys) {
      const seen = new Set();
      (Array.isArray(keys) ? keys : []).forEach((raw) => {
        const trimmed = String(raw || "").trim();
        if (!trimmed) return;
        if (trimmed.startsWith("added_log_")) {
          seen.add(trimmed);
        } else {
          const base = canonicalSmsKey(trimmed);
          if (base) seen.add(base);
        }
      });
      const list = [...seen].slice(-MAX_PROCESSED_SMS_KEYS);
      let json = JSON.stringify(list);
      while (list.length && json.length > MAX_PROCESSED_SMS_JSON_CHARS) {
        list.shift();
        json = JSON.stringify(list);
      }
      return { list, json };
    }
    export function mergeProcessedSmsKeysJson(firstJson, secondJson) {
      const a = safeJsonParse(firstJson, []);
      const b = safeJsonParse(secondJson, []);
      return normalizeProcessedSmsKeys([...(Array.isArray(a) ? a : []), ...(Array.isArray(b) ? b : [])]);
    }
    export function getAddedSourceSmsIdSet() {
      const out = new Set();
      (Array.isArray(S.transactions) ? S.transactions : []).forEach((t) => {
        const sid = canonicalSmsKey(t?.sourceSmsId || "");
        if (sid) out.add(sid);
      });
      return out;
    }
    export function isProcessedSmsKey(rawId, processedSet, addedSourceIds) {
      const base = canonicalSmsKey(rawId);
      if (!base) return false;
      if (addedSourceIds && addedSourceIds.has(base)) return true;
      return processedSet.has(rawId) ||
        processedSet.has(base) ||
        processedSet.has(`bal_op_${base}`) ||
        processedSet.has(`added_log_${base}`);
    }

    export function saveLocalSnapshot() {
      const targetKey = activeSnapshotStorageKey();
      if (!targetKey) return Promise.resolve();
      const isCloudSession = Boolean(S.user && !S.isGuest);

      let existingGuestPinEnv = null;
      let existingGuestIdbEnv = null;
      if (!isCloudSession) {
        try {
          const prev = JSON.parse(localStorage.getItem(targetKey) || "{}");
          existingGuestPinEnv = prev.guestPinSecretsEnvelope || null;
          existingGuestIdbEnv = prev.guestIdbSecrets || null;
        } catch {}
      }

      const writeObj = (guestPinEnv, guestIdbEnv) => {
        try {
          const snapshot = {
            baseBalance: S.baseBalance,
            primary: S.primary,
            assets: S.assets,
            smsSync: S.smsSync,
            transactions: S.transactions,
            debts: S.debts,
            webPinEnvelope: S.webPinEnvelope,
            guestPinSecretsEnvelope: !isCloudSession ? guestPinEnv : null,
            guestIdbSecrets: (!isCloudSession && !S.webPinEnvelope) ? guestIdbEnv : null
          };
          localStorage.setItem(targetKey, JSON.stringify(snapshot));
        } catch {}
      };

      writeObj(
        !isCloudSession && S.webPinEnvelope ? existingGuestPinEnv : null,
        !isCloudSession && !S.webPinEnvelope ? existingGuestIdbEnv : null
      );

      if (!isCloudSession && (S.isGuest || S.webPinEnvelope)) {
        return (async () => {
          try {
            if (S.webPinEnvelope && S.pinUnlocked && S.sessionPin) {
              const pinEnv = await vaultCrypto.encryptWebSecretsEnvelope(S.sessionPin, "guest", S.secrets);
              writeObj(pinEnv, null);
            } else if (!S.webPinEnvelope) {
              const idbEnv = await idbKeyStore.encrypt(S.secrets);
              writeObj(null, idbEnv);
            }
          } catch (e) {
            console.warn("Guest secret encryption failed:", e);
          }
        })();
      }
      return Promise.resolve();
    }

    export async function loadLocalSnapshot(overrideKey = null) {
      const targetKey = overrideKey || activeSnapshotStorageKey();
      if (!targetKey) {
        rebuildParsedCaches();
        return false;
      }
      let loadedAny = false;
      try {
        const raw = localStorage.getItem(targetKey);
        if (!raw) {
          rebuildParsedCaches();
          return false;
        }
        const d = JSON.parse(raw);
        if (d.primary) S.primary = { ...defaultPrimarySettings(), ...d.primary };
        if (d.assets) S.assets = { ...defaultAssetsSettings(), ...d.assets };
        if (d.smsSync) S.smsSync = { ...defaultSmsSyncSettings(), ...d.smsSync };
        if (Array.isArray(d.transactions)) S.transactions = d.transactions;
        if (Array.isArray(d.debts)) S.debts = d.debts;
        if (typeof d.baseBalance === "number") S.baseBalance = d.baseBalance;
        if (d.webPinEnvelope) {
          S.webPinEnvelope = d.webPinEnvelope;
          S.pinUnlocked = false;
          S.secrets = defaultSecrets();
        } else if (d.guestIdbSecrets && targetKey === STORAGE_KEYS.LOCAL_STATE) {
          try {
            const dec = await idbKeyStore.decrypt(d.guestIdbSecrets);
            if (dec) S.secrets = { ...defaultSecrets(), ...dec };
          } catch (e) {
            console.warn("Guest IDB secrets decrypt failed:", e);
          }
        } else if (d.secrets && targetKey === STORAGE_KEYS.LOCAL_STATE) {
          // One-time migration away from legacy plaintext localStorage secrets
          S.secrets = { ...defaultSecrets(), ...d.secrets };
          const wasGuest = S.isGuest;
          S.isGuest = true;
          await saveLocalSnapshot();
          S.isGuest = wasGuest;
        }
        loadedAny = true;
      } catch {}
      rebuildParsedCaches();
      return loadedAny;
    }

