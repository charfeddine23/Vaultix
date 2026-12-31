import { normalizeCardSlot, parseCardHubOrder } from "./card-utils.js";
import { vaultCrypto } from "./crypto.js";
import { DEFAULT_FIREBASE_CONFIG, STORAGE_KEYS, deleteDoc, doc, getApps, getAuth, getDoc, initializeApp, initializeFirestore, serverTimestamp, setDoc, updateDoc } from "./firebase.js";
import { clamp, docIdForDebt, docIdForTx, normalizeAvatarBase64, safeJsonParse, webPendingOpsKey } from "./helpers.js";
import { renderTopbarStatus } from "./shell.js";
import { S, applyDisplayContainerState, defaultAssetsSettings, defaultDisplayContainerState, defaultPrimarySettings, defaultSecrets, defaultSmsSyncSettings, normalizeProcessedSmsKeys, rebuildParsedCaches, saveLocalSnapshot } from "./state.js";
import { resolveEffectiveDark } from "./theme-engine.js";

    // ------------------------------------------------------------------
    // 8. FIRESTORE SYNC & CRYPTOGRAPHIC PARITY
    // ------------------------------------------------------------------
    export function initFirebase() {
      let cfg = DEFAULT_FIREBASE_CONFIG;
      try {
        const override = localStorage.getItem(STORAGE_KEYS.CONFIG_OVERRIDE);
        if (override) cfg = JSON.parse(override);
      } catch {}
      try {
        const existing = getApps();
        S.fbApp = existing.length ? existing[0] : initializeApp(cfg);
        S.fbAuth = getAuth(S.fbApp);
        S.fbDb = initializeFirestore(S.fbApp, { experimentalAutoDetectLongPolling: true });
      } catch (e) {
        console.error("Firebase init failed:", e);
      }
    }

    export function clearCloudSubs() {
      S.syncGeneration = (S.syncGeneration || 0) + 1;
      if (S.archivedSmsDecryptedCache instanceof Map) {
        S.archivedSmsDecryptedCache.clear();
      }
      if (S._cloudRenderTimer) {
        clearTimeout(S._cloudRenderTimer);
        S._cloudRenderTimer = null;
      }
      S.unsubs.forEach((u) => { try { u(); } catch {} });
      S.unsubs = [];
    }

    function sanitizePrimaryForFirestore(uid) {
      const p = S.primary;
      const g = (v, d, mn, mx) => clamp(Number.isFinite(Number(v)) ? Number(v) : d, mn, mx);
      return {
        userId: uid,
        salaryAmount: Math.max(0, Number(p.salaryAmount || 0)),
        salaryPayday: clamp(Math.round(Number(p.salaryPayday || 1)), 1, 31),
        salaryEmployer: String(p.salaryEmployer || "").slice(0, 120),
        salaryAutoCredit: Boolean(p.salaryAutoCredit),
        lastCreditedMonthYear: String(p.lastCreditedMonthYear || "").slice(0, 20),
        biometricEnabled: Boolean(p.biometricEnabled),
        autoLockTimeoutSeconds: clamp(Math.round(Number(p.autoLockTimeoutSeconds ?? 30)), -1, 3600),
        hasCompletedPermissionsOnboarding: Boolean(p.hasCompletedPermissionsOnboarding),
        savingsWalletBalance: Math.max(0, Number(p.savingsWalletBalance || 0)),
        savingsExternalBalance: Math.max(0, Number(p.savingsExternalBalance || 0)),
        savingsGoalAmount: Math.max(0, Number(p.savingsGoalAmount || 0)),
        savingsHistoryJson: (() => {
          const parsed = safeJsonParse(p.savingsHistoryJson, []);
          return JSON.stringify(Array.isArray(parsed) ? parsed.slice(0, 40) : []);
        })(),
        includeAssetsInSavingsTotal: Boolean(p.includeAssetsInSavingsTotal),
        goldAssetHoldingsJson: String(S.assets.goldAssetHoldingsJson || p.goldAssetHoldingsJson || "[]").slice(0, 99000),
        binanceHoldingsJson: String(S.assets.binanceHoldingsJson || p.binanceHoldingsJson || "[]").slice(0, 99000),
        cardHubOrderJson: JSON.stringify(parseCardHubOrder(p.cardHubOrderJson)).slice(0, 1990),
        classicCardBankStyle: String(p.classicCardBankStyle || "EDAHABIA").slice(0, 40),
        classicCardHolderName: String(p.classicCardHolderName || "").slice(0, 80),
        classicCardExpiry: String(p.classicCardExpiry || "12/28").slice(0, 16),
        visaCardProvider: String(p.visaCardProvider || "DEFAULT").slice(0, 40),
        visaCardHolderName: String(p.visaCardHolderName || "").slice(0, 80),
        visaCardExpiry: String(p.visaCardExpiry || "12/28").slice(0, 16),
        visaCardBalance: Math.max(0, Number(p.visaCardBalance || 0)),
        thirdCardEnabled: Boolean(p.thirdCardEnabled),
        thirdCardProvider: String(p.thirdCardProvider || "BYBIT").slice(0, 40),
        thirdCardHolderName: String(p.thirdCardHolderName || "").slice(0, 80),
        thirdCardExpiry: String(p.thirdCardExpiry || "12/28").slice(0, 16),
        thirdCardBalance: Math.max(0, Number(p.thirdCardBalance || 0)),
        firstName: String(p.firstName || "").slice(0, 80),
        lastName: String(p.lastName || "").slice(0, 80),
        localUsername: String(p.localUsername || "").slice(0, 80),
        localWilayaCode: String(p.localWilayaCode || "").slice(0, 10),
        localWilayaName: String(p.localWilayaName || "").slice(0, 100),
        localCommuneName: String(p.localCommuneName || "").slice(0, 100),
        language: p.language === "ar" ? "ar" : "en",
        themeMode: ["DARK", "LIGHT", "SYSTEM"].includes(p.themeMode) ? p.themeMode : "DARK",
        designStyle: String(p.designStyle || "LIQUID_GLASS").slice(0, 64),
        stealthMode: Boolean(p.stealthMode),
        breathingGlowEnabled: Boolean(p.breathingGlowEnabled),
        screenshotProtectionEnabled: Boolean(p.screenshotProtectionEnabled),
        amoledBlackEnabled: Boolean(p.amoledBlackEnabled),
        glassIntensity: ["TRANSLUCENT", "BALANCED", "SOLID"].includes(p.glassIntensity) ? p.glassIntensity : "BALANCED",
        cornerStyle: ["SHARP", "MEDIUM", "ROUNDED", "PILL"].includes(p.cornerStyle) ? p.cornerStyle : "ROUNDED",
        fontStylePreference: ["DEFAULT", "MODERN", "ROUNDED", "MONO"].includes(p.fontStylePreference) ? p.fontStylePreference : "DEFAULT",
        tabularNumbersEnabled: Boolean(p.tabularNumbersEnabled),
        layoutDensity: ["COMPACT", "COMFORTABLE", "LARGE"].includes(p.layoutDensity) ? p.layoutDensity : "COMFORTABLE",
        reduceMotionEnabled: Boolean(p.reduceMotionEnabled),
        powerSavingModeEnabled: Boolean(p.powerSavingModeEnabled),
        hapticFeedbackEnabled: Boolean(p.hapticFeedbackEnabled),
        stealthOnLaunch: Boolean(p.stealthOnLaunch),
        liquidGlassLabEnabled: Boolean(p.liquidGlassLabEnabled),
        liquidGlassCornerRadiusDp: g(p.liquidGlassCornerRadiusDp, 26.0, 8.0, 36.0),
        liquidGlassBlurRadiusDp: g(p.liquidGlassBlurRadiusDp, 22.0, 0.0, 34.0),
        liquidGlassRefractionStrength: g(p.liquidGlassRefractionStrength, 16.0, 0.0, 28.0),
        liquidGlassEdgeFalloff: g(p.liquidGlassEdgeFalloff, 0.28, 0.1, 0.6),
        liquidGlassLensZoom: g(p.liquidGlassLensZoom, 1.04, 0.9, 1.15),
        liquidGlassRefractionCurve: g(p.liquidGlassRefractionCurve, 2.2, 1.0, 4.0),
        liquidGlassChromaticDispersion: g(p.liquidGlassChromaticDispersion, 0.08, 0.0, 0.3),
        liquidGlassSpecularStrength: g(p.liquidGlassSpecularStrength, 0.85, 0.0, 1.4),
        liquidGlassTintAlpha: g(p.liquidGlassTintAlpha, 0.40, 0.12, 0.78),
        liquidGlassAccentGlowAlpha: g(p.liquidGlassAccentGlowAlpha, 0.24, 0.0, 0.5),
        lastBackupTimestamp: Math.max(0, Math.round(Number(p.lastBackupTimestamp || 0)))
      };
    }

    function emptyWebPendingOps() {
      return {
        primary: false,
        assets: false,
        smsSync: false,
        secrets: false,
        vaultixState: false,
        vaultixStateUpdatePin: false,
        txUpserts: {},
        txDeletes: {},
        debtUpserts: {},
        debtDeletes: {}
      };
    }

    export function ensureWebPendingOps(uid = S.user?.uid) {
      if (!uid || S.isGuest) return emptyWebPendingOps();
      if (S.pendingWebOps && S.pendingWebOpsUid === uid) return S.pendingWebOps;
      const key = webPendingOpsKey(uid);
      let loaded = null;
      try {
        if (key) loaded = JSON.parse(localStorage.getItem(key) || "null");
      } catch {}
      const normalized = { ...emptyWebPendingOps(), ...(loaded && typeof loaded === "object" ? loaded : {}) };
      normalized.txUpserts = normalized.txUpserts && typeof normalized.txUpserts === "object" ? normalized.txUpserts : {};
      normalized.txDeletes = normalized.txDeletes && typeof normalized.txDeletes === "object" ? normalized.txDeletes : {};
      normalized.debtUpserts = normalized.debtUpserts && typeof normalized.debtUpserts === "object" ? normalized.debtUpserts : {};
      normalized.debtDeletes = normalized.debtDeletes && typeof normalized.debtDeletes === "object" ? normalized.debtDeletes : {};
      S.pendingWebOps = normalized;
      S.pendingWebOpsUid = uid;
      return normalized;
    }

    function persistWebPendingOps(uid = S.user?.uid) {
      const key = webPendingOpsKey(uid);
      if (!key || !S.pendingWebOps) return;
      const ops = S.pendingWebOps;
      const hasAny = ops.primary || ops.assets || ops.smsSync || ops.secrets || ops.vaultixState ||
        Object.keys(ops.txUpserts).length > 0 || Object.keys(ops.txDeletes).length > 0 ||
        Object.keys(ops.debtUpserts).length > 0 || Object.keys(ops.debtDeletes).length > 0;
      try {
        if (hasAny) localStorage.setItem(key, JSON.stringify(ops));
        else localStorage.removeItem(key);
      } catch {}
    }

    function hasAnyWebPendingOps(uid = S.user?.uid) {
      if (!uid || S.isGuest) return false;
      const ops = ensureWebPendingOps(uid);
      return Boolean(ops.primary || ops.assets || ops.smsSync || ops.secrets || ops.vaultixState ||
        Object.keys(ops.txUpserts).length > 0 || Object.keys(ops.txDeletes).length > 0 ||
        Object.keys(ops.debtUpserts).length > 0 || Object.keys(ops.debtDeletes).length > 0);
    }

    export async function writeWithMeta(ref, payload, { uid = S.user?.uid } = {}) {
      const snap = await getDoc(ref);
      const serverTs = serverTimestamp();
      if (snap.exists()) {
        const existing = snap.data() || {};
        const patch = { ...payload, updatedAt: serverTs };
        if (!existing.userId && uid) patch.userId = uid;
        if (!existing.createdAt) patch.createdAt = serverTs;
        // Use partial updateDoc so concurrent edits from Android are preserved and immutable createdAt is never clobbered.
        await updateDoc(ref, patch);
      } else {
        const createBody = { ...payload, createdAt: serverTs, updatedAt: serverTs };
        if (uid && !createBody.userId) createBody.userId = uid;
        await setDoc(ref, createBody);
      }
      S.lastSyncMillis = Date.now();
      S.syncStatus = "Synced";
    }

    let __flushingWebOps = false;
    export async function flushWebPendingOps() {
      if (__flushingWebOps || !S.user || !S.fbDb || S.isGuest) return;
      const uid = S.user.uid;
      if (!hasAnyWebPendingOps(uid)) return;
      __flushingWebOps = true;
      try {
        const ops = ensureWebPendingOps(uid);
        if (ops.primary) await pushPrimarySettings({ skipVaultixState: true, fromFlush: true });
        if (ops.assets) await pushAssetsSettings({ fromFlush: true });
        if (ops.smsSync) await pushSmsSyncSettings({ fromFlush: true });
        if (ops.secrets) await pushCloudSecrets({ skipVaultixState: true, fromFlush: true });
        for (const [id, tx] of Object.entries({ ...ops.txUpserts })) {
          await pushTransactionDoc(tx, { fromFlush: true });
        }
        for (const id of Object.keys({ ...ops.txDeletes })) {
          await deleteTransactionDoc(id, { fromFlush: true });
        }
        for (const [id, d] of Object.entries({ ...ops.debtUpserts })) {
          await pushDebtDoc(d, { fromFlush: true });
        }
        for (const id of Object.keys({ ...ops.debtDeletes })) {
          await deleteDebtDoc(id, { fromFlush: true });
        }
        if (ops.vaultixState) {
          await pushVaultixState({ updatePin: Boolean(ops.vaultixStateUpdatePin), fromFlush: true });
        }
      } finally {
        __flushingWebOps = false;
      }
    }

    export async function pushPrimarySettings({ skipVaultixState = false, fromFlush = false } = {}) {
      saveLocalSnapshot();
      if (!S.user || !S.fbDb || S.isGuest) return;
      const uid = S.user.uid;
      const ops = ensureWebPendingOps(uid);
      try {
        S.syncStatus = "Syncing";
        const ref = doc(S.fbDb, "users", uid, "vault_settings", "primary");
        await writeWithMeta(ref, sanitizePrimaryForFirestore(uid), { uid });
        const uRef = doc(S.fbDb, "users", uid);
        const profilePayload = {
          userId: uid,
          firstName: String(S.primary.firstName || "").slice(0, 80),
          lastName: String(S.primary.lastName || "").slice(0, 80),
          displayName: String(S.user.displayName || `${S.primary.firstName} ${S.primary.lastName}`.trim() || "Vaultix User").slice(0, 120),
          localUsername: String(S.primary.localUsername || "").slice(0, 80),
          localWilayaCode: String(S.primary.localWilayaCode || "").slice(0, 10),
          localWilayaName: String(S.primary.localWilayaName || "").slice(0, 100),
          localCommuneName: String(S.primary.localCommuneName || "").slice(0, 100),
          language: S.primary.language === "ar" ? "ar" : "en",
          themeMode: ["DARK", "LIGHT", "SYSTEM"].includes(S.primary.themeMode) ? S.primary.themeMode : "DARK",
          designStyle: String(S.primary.designStyle || "LIQUID_GLASS").slice(0, 64),
          lastSyncedAt: serverTimestamp()
        };
        const cleanEmail = String(S.user.email || "").trim().slice(0, 254);
        const cleanPhoto = String(S.user.photoURL || "").trim().slice(0, 500);
        if (cleanEmail) profilePayload.email = cleanEmail;
        if (cleanPhoto) profilePayload.photoUrl = cleanPhoto;
        await writeWithMeta(uRef, profilePayload, { uid });
        ops.primary = false;
        persistWebPendingOps(uid);
        if (!skipVaultixState && !fromFlush) await pushVaultixState();
      } catch (e) {
        console.warn("pushPrimarySettings error:", e);
        ops.primary = true;
        persistWebPendingOps(uid);
        S.syncStatus = "Error";
      }
      renderTopbarStatus();
    }

    export async function pushAssetsSettings({ fromFlush = false } = {}) {
      saveLocalSnapshot();
      if (!S.user || !S.fbDb || S.isGuest) return;
      const uid = S.user.uid;
      const ops = ensureWebPendingOps(uid);
      try {
        S.syncStatus = "Syncing";
        const a = S.assets;
        const ref = doc(S.fbDb, "users", uid, "vault_settings", "assets");
        await writeWithMeta(ref, {
          userId: uid,
          goldAssetHoldingsJson: String(a.goldAssetHoldingsJson || "[]").slice(0, 99000),
          binanceHoldingsJson: String(a.binanceHoldingsJson || "[]").slice(0, 99000),
          binancePricesJson: String(a.binancePricesJson || "[]").slice(0, 99000),
          binanceLastPriceSyncMillis: Math.max(0, Math.round(Number(a.binanceLastPriceSyncMillis || 0))),
          squareMarketSnapshotJson: String(a.squareMarketSnapshotJson || "").slice(0, 179000),
          squareLastPriceSyncMillis: Math.max(0, Math.round(Number(a.squareLastPriceSyncMillis || 0))),
          squareDailyBaselineJson: String(a.squareDailyBaselineJson || "").slice(0, 99000),
          squarePinnedIdsJson: String(a.squarePinnedIdsJson || "[]").slice(0, 4900),
          squareSyncIntervalMinutes: clamp(Math.round(Number(a.squareSyncIntervalMinutes ?? 60)), 0, 1440),
          squareEnabledSourceIdsJson: String(a.squareEnabledSourceIdsJson || "[]").slice(0, 4900)
        }, { uid });
        ops.assets = false;
        persistWebPendingOps(uid);
      } catch (e) {
        console.warn("pushAssetsSettings error:", e);
        ops.assets = true;
        persistWebPendingOps(uid);
        S.syncStatus = "Error";
      }
      renderTopbarStatus();
    }

    export async function pushSmsSyncSettings({ fromFlush = false } = {}) {
      saveLocalSnapshot();
      if (!S.user || !S.fbDb || S.isGuest) return;
      const uid = S.user.uid;
      const ops = ensureWebPendingOps(uid);
      try {
        S.syncStatus = "Syncing";
        const m = S.smsSync;
        const ref = doc(S.fbDb, "users", uid, "vault_settings", "sms_sync");
        await writeWithMeta(ref, {
          userId: uid,
          baridiMobSmsSyncEnabled: Boolean(m.baridiMobSmsSyncEnabled),
          pendingSmsSuggestionsJson: String(m.pendingSmsSuggestionsJson || "[]").slice(0, 179000),
          processedSmsKeysJson: normalizeProcessedSmsKeys(safeJsonParse(m.processedSmsKeysJson, [])).json,
          smsSyncBaselineTimestampMillis: Math.max(0, Math.round(Number(m.smsSyncBaselineTimestampMillis || 0))),
          latestSmsBalanceAmount: (() => {
            const rawBal = Number(m.latestSmsBalanceAmount ?? -1);
            return Number.isFinite(rawBal) ? Math.max(-1000000000, rawBal) : -1;
          })(),
          latestSmsBalanceUpdatedAt: Math.max(0, Math.round(Number(m.latestSmsBalanceUpdatedAt || 0))),
          smsBalanceHistoryJson: String(m.smsBalanceHistoryJson || "[]").slice(0, 179000),
          detectedSmsTaxesJson: String(m.detectedSmsTaxesJson || "[]").slice(0, 99000),
          detectedFailedSmsTransactionsJson: String(m.detectedFailedSmsTransactionsJson || "[]").slice(0, 99000),
          dismissedFailedSmsIdsJson: String(m.dismissedFailedSmsIdsJson || "[]").slice(0, 49000),
          autoAddTaxesEnabled: Boolean(m.autoAddTaxesEnabled),
          autoAddTaxesBaselineMillis: Math.max(0, Math.round(Number(m.autoAddTaxesBaselineMillis || 0)))
        }, { uid });
        ops.smsSync = false;
        persistWebPendingOps(uid);
      } catch (e) {
        console.warn("pushSmsSyncSettings error:", e);
        ops.smsSync = true;
        persistWebPendingOps(uid);
        S.syncStatus = "Error";
      }
      renderTopbarStatus();
    }

    export async function pushCloudSecrets({ skipVaultixState = false, fromFlush = false } = {}) {
      saveLocalSnapshot();
      if (!S.user || !S.fbDb || S.isGuest) return;
      const uid = S.user.uid;
      const ops = ensureWebPendingOps(uid);
      try {
        S.syncStatus = "Syncing";
        const payload = { ...S.secrets, avatarBase64: normalizeAvatarBase64(S.secrets.avatarBase64 || "") };
        const envJson = await vaultCrypto.encryptCloudSecretsV1(uid, payload);
        S.lastCloudSecretsEnvelopeJson = envJson;
        const ref = doc(S.fbDb, "users", uid, "vault_settings", "secrets");
        await writeWithMeta(ref, {
          userId: uid,
          format: "VAULTIX_CLOUD_SECRETS_V1",
          envelopeJson: envJson
        }, { uid });
        ops.secrets = false;
        persistWebPendingOps(uid);
        if (!skipVaultixState && !fromFlush) await pushVaultixState();
      } catch (e) {
        console.warn("pushCloudSecrets error:", e);
        ops.secrets = true;
        persistWebPendingOps(uid);
        S.syncStatus = "Error";
      }
      renderTopbarStatus();
    }

    export async function pushTransactionDoc(tx, { fromFlush = false } = {}) {
      saveLocalSnapshot();
      if (!S.user || !S.fbDb || S.isGuest) return;
      const uid = S.user.uid;
      const cleanId = docIdForTx(tx.id);
      const ops = ensureWebPendingOps(uid);
      try {
        S.syncStatus = "Syncing";
        const ref = doc(S.fbDb, "users", uid, "transactions", cleanId);
        const txPayload = {
          userId: uid,
          type: tx.type === "INCOME" ? "INCOME" : "EXPENSE",
          amount: Math.max(0, Number(tx.amount || 0)),
          category: String(tx.category || "other").slice(0, 64),
          title: String(tx.title || "Transaction").slice(0, 160),
          note: String(tx.note || "").slice(0, 500),
          dateMillis: Math.max(0, Math.round(Number(tx.dateMillis || Date.now()))),
          salaryCredit: Boolean(tx.salaryCredit),
          paidFromSavings: Boolean(tx.paidFromSavings)
        };
        const cleanSmsId = String(tx.sourceSmsId || "").trim().slice(0, 128);
        if (cleanSmsId) txPayload.sourceSmsId = cleanSmsId;
        await writeWithMeta(ref, txPayload, { uid });
        delete ops.txUpserts[cleanId];
        delete ops.txDeletes[cleanId];
        persistWebPendingOps(uid);
      } catch (e) {
        console.warn("pushTransactionDoc error:", e);
        ops.txUpserts[cleanId] = { ...tx, id: cleanId };
        delete ops.txDeletes[cleanId];
        persistWebPendingOps(uid);
        S.syncStatus = "Error";
      }
      renderTopbarStatus();
    }

    export async function deleteTransactionDoc(txId, { fromFlush = false } = {}) {
      saveLocalSnapshot();
      if (!S.user || !S.fbDb || S.isGuest) return;
      const uid = S.user.uid;
      const cleanId = docIdForTx(txId);
      const ops = ensureWebPendingOps(uid);
      try {
        await deleteDoc(doc(S.fbDb, "users", uid, "transactions", cleanId));
        delete ops.txDeletes[cleanId];
        delete ops.txUpserts[cleanId];
        persistWebPendingOps(uid);
      } catch (e) {
        console.warn("deleteTransactionDoc error:", e);
        ops.txDeletes[cleanId] = true;
        delete ops.txUpserts[cleanId];
        persistWebPendingOps(uid);
      }
    }

    export async function pushDebtDoc(d, { fromFlush = false } = {}) {
      saveLocalSnapshot();
      if (!S.user || !S.fbDb || S.isGuest) return;
      const uid = S.user.uid;
      const cleanId = docIdForDebt(d.id);
      const ops = ensureWebPendingOps(uid);
      try {
        S.syncStatus = "Syncing";
        const ref = doc(S.fbDb, "users", uid, "debts", cleanId);
        const payload = {
          userId: uid,
          type: d.type === "OWED_TO_ME" ? "OWED_TO_ME" : "OWED_BY_ME",
          personName: String(d.personName || "Person").slice(0, 120),
          amount: Math.max(0, Number(d.amount || 0)),
          note: String(d.note || "").slice(0, 500),
          dueDateMillis: Math.max(0, Math.round(Number(d.dueDateMillis || Date.now()))),
          autoPayOnDueDate: Boolean(d.autoPayOnDueDate),
          paid: Boolean(d.paid),
          createdDateMillis: Math.max(0, Math.round(Number(d.createdDateMillis || Date.now()))),
          recurringMonthlyInstallment: Boolean(d.recurringMonthlyInstallment),
          monthlyInstallmentAmount: Math.max(0, Number(d.monthlyInstallmentAmount || 0)),
          installmentDayOfMonth: clamp(Math.round(Number(d.installmentDayOfMonth || 1)), 1, 31),
          remainingAmount: Math.max(0, Number(d.remainingAmount != null ? d.remainingAmount : d.amount || 0)),
          lastInstallmentCreditedMonth: String(d.lastInstallmentCreditedMonth || "").slice(0, 20)
        };
        if (d.paid && d.paidDateMillis) payload.paidDateMillis = Math.round(Number(d.paidDateMillis));
        await writeWithMeta(ref, payload, { uid });
        delete ops.debtUpserts[cleanId];
        delete ops.debtDeletes[cleanId];
        persistWebPendingOps(uid);
      } catch (e) {
        console.warn("pushDebtDoc error:", e);
        ops.debtUpserts[cleanId] = { ...d, id: cleanId };
        delete ops.debtDeletes[cleanId];
        persistWebPendingOps(uid);
        S.syncStatus = "Error";
      }
      renderTopbarStatus();
    }

    export async function deleteDebtDoc(debtId, { fromFlush = false } = {}) {
      saveLocalSnapshot();
      if (!S.user || !S.fbDb || S.isGuest) return;
      const uid = S.user.uid;
      const cleanId = docIdForDebt(debtId);
      const ops = ensureWebPendingOps(uid);
      try {
        await deleteDoc(doc(S.fbDb, "users", uid, "debts", cleanId));
        delete ops.debtDeletes[cleanId];
        delete ops.debtUpserts[cleanId];
        persistWebPendingOps(uid);
      } catch (e) {
        console.warn("deleteDebtDoc error:", e);
        ops.debtDeletes[cleanId] = true;
        delete ops.debtUpserts[cleanId];
        persistWebPendingOps(uid);
      }
    }

    export async function pushVaultixState({ updatePin = false, fromFlush = false } = {}) {
      if (!S.user || !S.fbDb || S.isGuest) return;
      const uid = S.user.uid;
      const ops = ensureWebPendingOps(uid);
      try {
        const ref = doc(S.fbDb, "users", uid, "vaultix", "state");
        const snap = await getDoc(ref);
        if (!snap.exists() && !updatePin && !S.vaultixStateLoaded) {
          return;
        }
        const c1Num = String(S.secrets.classicCardNumber || "").replace(/\D/g, "");
        const c2Num = String(S.secrets.visaCardNumber || "").replace(/\D/g, "");
        const rawProv = String(S.primary.visaCardProvider || "DEFAULT").toUpperCase();
        const p2 = ["REDOTPAY", "BYBIT", "BINANCE"].includes(rawProv) ? rawProv : "VISA";
        const smsBalAmt = Number(S.smsSync?.latestSmsBalanceAmount ?? -1);
        const smsBalUpdated = Number(S.smsSync?.latestSmsBalanceUpdatedAt || 0);
        const resolvedBaseBal = Number.isFinite(smsBalAmt) && (smsBalUpdated > 0 || smsBalAmt >= 0)
          ? Math.max(0, smsBalAmt)
          : Math.max(0, Number(S.baseBalance || 0));
        const body = {
          userId: uid,
          schemaVersion: 1,
          baseBalance: resolvedBaseBal,
          selectedCard: normalizeCardSlot(S.activeCardSlot) === "CLASSIC" ? "EDAHABIA" : "GLOBAL",
          card1: {
            label: String(S.primary.classicCardBankStyle || "Edahabia").slice(0, 60),
            holder: String(S.primary.classicCardHolderName || "").slice(0, 80),
            last4: c1Num.slice(-4),
            expiry: String(S.primary.classicCardExpiry || "12/28").slice(0, 16)
          },
          card2: {
            provider: p2,
            holder: String(S.primary.visaCardHolderName || "").slice(0, 80),
            last4: c2Num.slice(-4),
            expiry: String(S.primary.visaCardExpiry || "12/28").slice(0, 16),
            currency: p2 === "VISA" ? "USD" : "USDT"
          },
          transactions: S.transactions.slice(0, 50).map((t) => ({ id: t.id, type: t.type, amount: t.amount, title: t.title, category: t.category, dateMillis: t.dateMillis })),
          vaultSummary: { keysCount: S.vaultKeys.length, ccpsCount: S.ccpAccounts.length },
          themeMode: resolveEffectiveDark() ? "DARK" : "LIGHT",
          uiLang: S.primary.language === "ar" ? "ar" : "en",
          stealthMode: Boolean(S.primary.stealthMode)
        };
        if (updatePin || !snap.exists()) {
          body.encryptedSecretsEnvelope = S.webPinEnvelope || null;
        }
        await writeWithMeta(ref, body, { uid });
        ops.vaultixState = false;
        ops.vaultixStateUpdatePin = false;
        persistWebPendingOps(uid);
      } catch (e) {
        console.warn("pushVaultixState skip:", e.message);
        ops.vaultixState = true;
        if (updatePin) ops.vaultixStateUpdatePin = true;
        persistWebPendingOps(uid);
      }
    }

    export function resetSessionState(keepUiPrefs = true) {
      const lang = S.primary.language;
      const mode = S.primary.themeMode;
      const style = S.primary.designStyle;
      clearCloudSubs();
      clearTimeout(window.__squareAutoTimer);
      S.hasCloudPrimaryDoc = false;
      S.baseBalance = 0;
      S.primary = defaultPrimarySettings();
      if (keepUiPrefs) {
        S.primary.language = lang;
        S.primary.themeMode = mode;
        S.primary.designStyle = style;
      }
      S.assets = defaultAssetsSettings();
      S.smsSync = defaultSmsSyncSettings();
      S.secrets = defaultSecrets();
      S.transactions = [];
      S.debts = [];
      S.archivedSms = [];
      S.webPinEnvelope = null;
      S.pinUnlocked = true;
      S.sessionPin = null;
      S.pendingCloudSecretsEnvelope = null;
      S.lastCloudSecretsEnvelopeJson = null;
      S.vaultixStateLoaded = false;
      S.pendingWebOps = null;
      S.pendingWebOpsUid = null;
      S.pendingImportText = null;
      S.confirmAction = null;
      S.revealedCardSecrets = {};
      S.revealedKeyIds = {};
      applyDisplayContainerState(defaultDisplayContainerState());
      S.__pendingRestoreScrollTop = null;
      S.__activeDisplayRealmLoaded = null;
      S.smsTestInput = "";
      S.drawerOpen = false;
      S.drawerSettingsRoute = null;
      S.isDeveloper = false;
      S.devEmail = "";
      S.devCheckingAccess = false;
      S.devLoadingConsole = false;
      S.devUpdatingEmail = false;
      S.devStats = { totalUsers: 0, activeUsers7d: 0, newUsers7d: 0, openErrorsCount: 0, resolvedErrorsCount: 0 };
      S.devReports = [];
      S.devErrorMessage = "";
      S.devExpandedReportIds = {};
      S.devNewEmailInput = "";
      S.devConfirmEmailInput = "";
      S.syncStatus = "Local";
      S.lastSyncMillis = 0;
      rebuildParsedCaches();
    }

