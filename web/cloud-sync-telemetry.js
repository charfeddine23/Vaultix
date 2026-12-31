import { clearCloudSubs, ensureWebPendingOps, flushWebPendingOps, pushPrimarySettings, pushTransactionDoc } from "./cloud-sync-ops.js";
import { vaultCrypto } from "./crypto.js";
import { Timestamp, WEB_APP_VERSION, collection, doc, getCountFromServer, getDoc, getDocs, limit, onSnapshot, orderBy, query, serverTimestamp, setDoc, updateDoc, where } from "./firebase.js";
import { clamp, safeJsonParse, showToast, tr } from "./helpers.js";
import { refreshAllMarkets } from "./markets.js";
import { render } from "./router.js";
import { renderGates, renderSidebar, renderTopbarStatus } from "./shell.js";
import { S, defaultAssetsSettings, defaultPrimarySettings, defaultSecrets, defaultSmsSyncSettings, getAddedSourceSmsIdSet, isProcessedSmsKey, mergeProcessedSmsKeysJson, rebuildParsedCaches, saveLocalSnapshot } from "./state.js";
import { applyTheme } from "./theme-engine.js";

    // ------------------------------------------------------------------
    // 8B. WEB DEVELOPER TELEMETRY & CONSOLE (ZERO-PII, SERVER-VERIFIED)
    // ------------------------------------------------------------------
    const DEV_TELEMETRY_KEYS = {
      PRESENCE: "vaultix_web_dev_presence_v1",
      QUEUE: "vaultix_web_error_queue_v1"
    };
    const DEV_MAX_QUEUED = 5;
    const DEV_PRESENCE_THROTTLE_MS = 6 * 60 * 60 * 1000;
    const DEV_HANDLED_MIN_MS = 15000;
    let __devLastHandledAt = 0;
    let __devHandledCount = 0;
    let __devErrorHandlersInstalled = false;

    export function devNormalizeEmail(raw) {
      return String(raw || "").trim().toLowerCase();
    }
    export function devIsValidEmail(raw) {
      const e = devNormalizeEmail(raw);
      return e.length >= 5 && e.length <= 254 && /^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(e);
    }
    function devSanitizeText(raw, maxLen = 500) {
      return String(raw || "")
        .replace(/[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}/g, "[email]")
        .replace(/Bearer\s+[A-Za-z0-9._~+/=-]+/gi, "Bearer [redacted]")
        .replace(/\b\d{4}[\s-]?\d{4}[\s-]?\d{4}[\s-]?\d{4}\b/g, "[card]")
        .replace(/\b(?:\+213|0)(?:5|6|7)\d{8}\b/g, "[phone]")
        .replace(/\b\d{10,20}\b/g, "[num]")
        .slice(0, maxLen);
    }
    function devSanitizeScreen(raw) {
      return String(raw || "web").replace(/[^a-zA-Z0-9_\-]/g, "_").slice(0, 64) || "web";
    }
    export function devFingerprint(type, screen, msg) {
      const str = `${type}|${screen}|${String(msg || "").slice(0, 120)}`;
      let h = 2166136261;
      for (let i = 0; i < str.length; i++) {
        h ^= str.charCodeAt(i);
        h = Math.imul(h, 16777619);
      }
      return (h >>> 0).toString(16).padStart(8, "0");
    }
    function queueWebErrorReport(errorType, message, stack, source = "HANDLED", screen = null) {
      try {
        const now = Date.now();
        if (source !== "CRASH") {
          if (__devHandledCount >= 10 || now - __devLastHandledAt < DEV_HANDLED_MIN_MS) return false;
          __devLastHandledAt = now;
          __devHandledCount++;
        }
        const cleanScreen = devSanitizeScreen(screen || S.drawerSettingsRoute || S.route || "web");
        const cleanType = devSanitizeText(errorType || "Error", 100).replace(/[^a-zA-Z0-9_.\-]/g, "_") || "Error";
        const cleanMsg = devSanitizeText(message || cleanType, 500);
        const cleanStack = devSanitizeText(stack || "", 3500);
        const report = {
          id: `web_${now}_${Math.random().toString(36).slice(2, 10)}`,
          errorType: cleanType,
          message: cleanMsg,
          stackTrace: cleanStack,
          source: ["CRASH", "HANDLED", "CLOUD_SYNC"].includes(source) ? source : "HANDLED",
          screen: cleanScreen,
          appVersion: WEB_APP_VERSION,
          androidVersion: "Web",
          deviceModel: devSanitizeText((navigator.platform || "Browser"), 80) || "Browser",
          fingerprint: devFingerprint(cleanType, cleanScreen, cleanMsg)
        };
        const list = safeJsonParse(localStorage.getItem(DEV_TELEMETRY_KEYS.QUEUE), []);
        const next = Array.isArray(list) ? list : [];
        next.push(report);
        while (next.length > DEV_MAX_QUEUED) next.shift();
        localStorage.setItem(DEV_TELEMETRY_KEYS.QUEUE, JSON.stringify(next));
        if (S.user && S.fbDb && !S.isGuest) {
          setTimeout(() => flushWebErrorReports(), 2500);
        }
        return true;
      } catch { return false; }
    }
    async function flushWebErrorReports() {
      if (!S.user || !S.fbDb || S.isGuest) return;
      try {
        const list = safeJsonParse(localStorage.getItem(DEV_TELEMETRY_KEYS.QUEUE), []);
        if (!Array.isArray(list) || !list.length) return;
        const remaining = [];
        let stoppedForOffline = false;
        for (const r of list) {
          if (stoppedForOffline) { remaining.push(r); continue; }
          try {
            const safeId = String(r.id || `web_${Date.now()}`).replace(/[^a-zA-Z0-9_\-]/g, "_").slice(0, 120);
            await setDoc(doc(S.fbDb, "app_error_reports", safeId), {
              userId: S.user.uid,
              errorType: devSanitizeText(r.errorType, 100),
              message: devSanitizeText(r.message, 500),
              stackTrace: devSanitizeText(r.stackTrace, 3500),
              source: ["CRASH", "HANDLED", "CLOUD_SYNC"].includes(r.source) ? r.source : "HANDLED",
              screen: devSanitizeScreen(r.screen),
              appVersion: devSanitizeText(r.appVersion || WEB_APP_VERSION, 32),
              androidVersion: "Web",
              deviceModel: devSanitizeText(r.deviceModel || "Browser", 80),
              fingerprint: String(r.fingerprint || "00000000").replace(/[^a-fA-F0-9]/g, "").slice(0, 64) || "00000000",
              status: "OPEN",
              createdAt: serverTimestamp(),
              updatedAt: serverTimestamp()
            });
          } catch (err) {
            const code = String(err?.code || "");
            if (code === "unavailable" || code === "deadline-exceeded" || code === "resource-exhausted") {
              remaining.push(r);
              stoppedForOffline = true;
            }
          }
        }
        localStorage.setItem(DEV_TELEMETRY_KEYS.QUEUE, JSON.stringify(remaining));
      } catch {}
    }
    async function registerWebUserPresence(user) {
      if (!user || !S.fbDb || !user.uid) return;
      try {
        const raw = localStorage.getItem(DEV_TELEMETRY_KEYS.PRESENCE);
        const prev = raw ? JSON.parse(raw) : null;
        const now = Date.now();
        if (prev && prev.uid === user.uid && prev.ver === WEB_APP_VERSION && (now - Number(prev.at || 0)) < DEV_PRESENCE_THROTTLE_MS) {
          return;
        }
        const ref = doc(S.fbDb, "app_users", user.uid);
        const snap = await getDoc(ref);
        if (snap.exists()) {
          await updateDoc(ref, { appVersion: WEB_APP_VERSION, lastSeenAt: serverTimestamp() });
        } else {
          await setDoc(ref, { userId: user.uid, appVersion: WEB_APP_VERSION, createdAt: serverTimestamp(), lastSeenAt: serverTimestamp() });
        }
        localStorage.setItem(DEV_TELEMETRY_KEYS.PRESENCE, JSON.stringify({ uid: user.uid, ver: WEB_APP_VERSION, at: now }));
      } catch {}
    }
    async function checkDeveloperAccess(user) {
      if (!user || !S.fbDb || !user.emailVerified || !user.email) {
        return null;
      }
      const userEmail = devNormalizeEmail(user.email);
      try {
        const ref = doc(S.fbDb, "app_config", "developer");
        const snap = await getDoc(ref);
        if (snap.exists()) {
          const cfg = devNormalizeEmail(snap.data()?.developerEmail);
          return (cfg && cfg === userEmail) ? cfg : null;
        }
        await setDoc(ref, { developerEmail: userEmail, updatedByUid: user.uid, updatedAt: serverTimestamp() });
        return userEmail;
      } catch {
        // PERMISSION_DENIED is expected for non-developer accounts
        return null;
      }
    }
    async function runWebTelemetryBootstrap(user) {
      if (!user || !S.fbDb) return;
      const expectedUid = user.uid;
      S.devCheckingAccess = true;
      await registerWebUserPresence(user);
      await flushWebErrorReports();
      const verifiedEmail = await checkDeveloperAccess(user);
      if (!S.user || S.user.uid !== expectedUid) return;
      S.devCheckingAccess = false;
      if (verifiedEmail) {
        S.isDeveloper = true;
        S.devEmail = verifiedEmail;
        S.devErrorMessage = "";
      } else {
        S.isDeveloper = false;
        S.devEmail = "";
        if (S.drawerSettingsRoute === "settings_developer_console") S.drawerSettingsRoute = null;
      }
      renderSidebar();
    }
    export async function refreshDeveloperConsole() {
      if (!S.user || !S.fbDb || !S.isDeveloper) return;
      S.devLoadingConsole = true;
      S.devErrorMessage = "";
      renderSidebar();
      try {
        const verifiedEmail = await checkDeveloperAccess(S.user);
        if (!verifiedEmail) {
          S.isDeveloper = false;
          S.devEmail = "";
          S.devLoadingConsole = false;
          S.drawerSettingsRoute = null;
          renderSidebar();
          return;
        }
        const sevenDaysAgo = Timestamp.fromDate(new Date(Date.now() - 7 * 24 * 60 * 60 * 1000));
        const usersCol = collection(S.fbDb, "app_users");
        const reportsCol = collection(S.fbDb, "app_error_reports");
        const [totalSnap, activeSnap, newSnap, openCntSnap, resolvedCntSnap, repSnap] = await Promise.all([
          getCountFromServer(usersCol),
          getCountFromServer(query(usersCol, where("lastSeenAt", ">=", sevenDaysAgo))),
          getCountFromServer(query(usersCol, where("createdAt", ">=", sevenDaysAgo))),
          getCountFromServer(query(reportsCol, where("status", "==", "OPEN"))),
          getCountFromServer(query(reportsCol, where("status", "==", "RESOLVED"))),
          getDocs(query(reportsCol, orderBy("createdAt", "desc"), limit(50)))
        ]);
        S.devEmail = verifiedEmail;
        S.devStats = {
          totalUsers: totalSnap.data().count || 0,
          activeUsers7d: activeSnap.data().count || 0,
          newUsers7d: newSnap.data().count || 0,
          openErrorsCount: openCntSnap.data().count || 0,
          resolvedErrorsCount: resolvedCntSnap.data().count || 0
        };
        S.devReports = repSnap.docs.map((d) => {
          const data = d.data() || {};
          return {
            id: d.id,
            userId: String(data.userId || ""),
            errorType: String(data.errorType || "Error"),
            message: String(data.message || ""),
            stackTrace: String(data.stackTrace || ""),
            source: String(data.source || "HANDLED"),
            screen: String(data.screen || "app"),
            appVersion: String(data.appVersion || ""),
            androidVersion: String(data.androidVersion || ""),
            deviceModel: String(data.deviceModel || ""),
            status: String(data.status || "OPEN"),
            createdAtMs: data.createdAt?.toMillis ? data.createdAt.toMillis() : 0
          };
        });
      } catch (err) {
        S.devErrorMessage = tr("Could not refresh developer console data. Check your connection.", "تعذّر تحديث بيانات وحدة المطور. تحقق من الاتصال.");
      } finally {
        S.devLoadingConsole = false;
        renderSidebar();
      }
    }
    export function installWebErrorHandlers() {
      if (__devErrorHandlersInstalled) return;
      __devErrorHandlersInstalled = true;
      window.addEventListener("error", (ev) => {
        const msg = ev?.message || ev?.error?.message || "Uncaught Error";
        const stack = ev?.error?.stack || `${ev?.filename || ""}:${ev?.lineno || 0}:${ev?.colno || 0}`;
        queueWebErrorReport(ev?.error?.name || "WindowError", msg, stack, "CRASH");
      });
      window.addEventListener("unhandledrejection", (ev) => {
        const reason = ev?.reason;
        const msg = (reason && typeof reason === "object" && reason.message) ? reason.message : String(reason || "Unhandled Promise Rejection");
        const stack = (reason && typeof reason === "object" && reason.stack) ? reason.stack : "";
        queueWebErrorReport((reason && reason.name) || "UnhandledRejection", msg, stack, "HANDLED");
      });
    }

    export async function setupCloudSync(user) {
      clearCloudSubs();
      if (!user || !S.fbDb) return;
      const uid = user.uid;
      const gen = S.syncGeneration;
      let secretsSeq = 0;
      let archivedSeq = 0;
      const isActiveSession = () => gen === S.syncGeneration && S.user?.uid === uid;
      const scheduleListFlush = () => {
        if (S._cloudRenderTimer) clearTimeout(S._cloudRenderTimer);
        S._cloudRenderTimer = setTimeout(() => {
          S._cloudRenderTimer = null;
          if (!isActiveSession()) return;
          saveLocalSnapshot();
          render();
        }, 40);
      };
      S.syncStatus = "Syncing";
      renderTopbarStatus();
      runWebTelemetryBootstrap(user);
      const errCb = (label) => (err) => {
        console.warn(`Firestore ${label} listener error:`, err);
        queueWebErrorReport("CloudSyncError", `${label}: ${err?.message || err}`, err?.stack || "", "CLOUD_SYNC", "cloud_sync");
        S.syncStatus = "Error";
        renderTopbarStatus();
      };

      // 1. vault_settings/primary
      S.unsubs.push(onSnapshot(doc(S.fbDb, "users", uid, "vault_settings", "primary"), (snap) => {
        if (!isActiveSession()) return;
        const ops = ensureWebPendingOps(uid);
        if (snap.exists()) {
          S.hasCloudPrimaryDoc = true;
          if (!ops.primary) {
            S.primary = { ...defaultPrimarySettings(), ...snap.data(), userId: uid };
            if (S.primary.goldAssetHoldingsJson && (!S.assets.goldAssetHoldingsJson || S.assets.goldAssetHoldingsJson === "[]")) {
              S.assets.goldAssetHoldingsJson = S.primary.goldAssetHoldingsJson;
            }
            if (S.primary.binanceHoldingsJson && (!S.assets.binanceHoldingsJson || S.assets.binanceHoldingsJson === "[]")) {
              S.assets.binanceHoldingsJson = S.primary.binanceHoldingsJson;
            }
            rebuildParsedCaches();
            applyTheme();
            S.syncStatus = "Synced";
            S.lastSyncMillis = Date.now();
            saveLocalSnapshot();
            runAutoSalaryCheck();
            render();
          } else {
            flushWebPendingOps();
          }
        } else {
          // Initialize cloud primary from local if Android hasn't created it yet
          pushPrimarySettings();
        }
      }, errCb("primary")));

      // 2. vault_settings/assets
      S.unsubs.push(onSnapshot(doc(S.fbDb, "users", uid, "vault_settings", "assets"), (snap) => {
        if (!isActiveSession()) return;
        const ops = ensureWebPendingOps(uid);
        if (snap.exists()) {
          if (!ops.assets) {
            S.assets = { ...defaultAssetsSettings(), ...snap.data() };
            rebuildParsedCaches();
            S.syncStatus = "Synced";
            S.lastSyncMillis = Date.now();
            saveLocalSnapshot();
            scheduleSquareAutoRefresh();
            render();
          } else {
            flushWebPendingOps();
          }
        }
      }, errCb("assets")));

      // 3. vault_settings/sms_sync
      S.unsubs.push(onSnapshot(doc(S.fbDb, "users", uid, "vault_settings", "sms_sync"), (snap) => {
        if (!isActiveSession()) return;
        const ops = ensureWebPendingOps(uid);
        if (snap.exists()) {
          if (ops.smsSync) {
            flushWebPendingOps();
            return;
          }
          const prevSmsSync = S.smsSync || defaultSmsSyncSettings();
          const incoming = snap.data();
          const mergedSmsSync = { ...defaultSmsSyncSettings(), ...incoming };
          const incomingReset = Number(incoming.smsSyncBaselineTimestampMillis || 0) > Number(prevSmsSync.smsSyncBaselineTimestampMillis || 0) &&
            (!incoming.processedSmsKeysJson || String(incoming.processedSmsKeysJson).trim() === "[]");
          mergedSmsSync.processedSmsKeysJson = incomingReset
            ? "[]"
            : mergeProcessedSmsKeysJson(incoming.processedSmsKeysJson, prevSmsSync.processedSmsKeysJson).json;
          if (!incomingReset && mergedSmsSync.pendingSmsSuggestionsJson && mergedSmsSync.pendingSmsSuggestionsJson !== "[]") {
            const processedSet = new Set(safeJsonParse(mergedSmsSync.processedSmsKeysJson, []));
            const addedSourceIds = getAddedSourceSmsIdSet();
            const parsedPending = safeJsonParse(mergedSmsSync.pendingSmsSuggestionsJson, []);
            if (Array.isArray(parsedPending)) {
              const filteredPending = parsedPending.filter((item) => item && !isProcessedSmsKey(item.id, processedSet, addedSourceIds));
              if (filteredPending.length !== parsedPending.length) {
                mergedSmsSync.pendingSmsSuggestionsJson = JSON.stringify(filteredPending);
              }
            }
          }
          S.smsSync = mergedSmsSync;
          rebuildParsedCaches();
          saveLocalSnapshot();
          runAutoAddSmsTaxes();
          render();
        }
      }, errCb("sms_sync")));

      // 4. vault_settings/secrets (VAULTIX_CLOUD_SECRETS_V1)
      S.unsubs.push(onSnapshot(doc(S.fbDb, "users", uid, "vault_settings", "secrets"), async (snap) => {
        if (!isActiveSession()) return;
        const ops = ensureWebPendingOps(uid);
        const mySeq = ++secretsSeq;
        if (snap.exists() && snap.data().envelopeJson) {
          const envJson = snap.data().envelopeJson;
          // Always retain latest encrypted envelope so if vaultix/state locks the UI right after this snapshot, PIN unlock still has the payload.
          S.lastCloudSecretsEnvelopeJson = envJson;
          if (ops.secrets) {
            flushWebPendingOps();
            return;
          }
          if (S.webPinEnvelope && !S.pinUnlocked) {
            S.pendingCloudSecretsEnvelope = envJson;
            return;
          }
          try {
            const decoded = await vaultCrypto.decryptCloudSecretsV1(uid, envJson);
            if (!isActiveSession() || mySeq !== secretsSeq) return;
            if (decoded) {
              S.secrets = { ...defaultSecrets(), ...decoded };
              S.pendingCloudSecretsEnvelope = null;
              rebuildParsedCaches();
              render();
            }
          } catch (e) {
            if (!isActiveSession() || mySeq !== secretsSeq) return;
            console.warn("Cloud secrets decrypt failed:", e);
          }
        }
      }, errCb("secrets")));

      // 5. transactions collection (full set kept for exact balance math; preserves pending offline upserts/deletes)
      S.unsubs.push(onSnapshot(collection(S.fbDb, "users", uid, "transactions"), (qs) => {
        if (!isActiveSession()) return;
        const ops = ensureWebPendingOps(uid);
        const byId = new Map();
        qs.forEach((d) => {
          if (!ops.txDeletes[d.id]) byId.set(d.id, { id: d.id, ...d.data() });
        });
        for (const [id, pendingTx] of Object.entries(ops.txUpserts)) {
          if (!ops.txDeletes[id]) byId.set(id, { ...pendingTx, id });
        }
        const list = [...byId.values()];
        list.sort((a, b) => Number(b.dateMillis || 0) - Number(a.dateMillis || 0));
        S.transactions = list;
        if (Object.keys(ops.txUpserts).length || Object.keys(ops.txDeletes).length) flushWebPendingOps();
        scheduleListFlush();
      }, errCb("transactions")));

      // 6. debts collection (full set kept for exact liability math; preserves pending offline upserts/deletes)
      S.unsubs.push(onSnapshot(collection(S.fbDb, "users", uid, "debts"), (qs) => {
        if (!isActiveSession()) return;
        const ops = ensureWebPendingOps(uid);
        const byId = new Map();
        qs.forEach((d) => {
          if (!ops.debtDeletes[d.id]) byId.set(d.id, { id: d.id, ...d.data() });
        });
        for (const [id, pendingDebt] of Object.entries(ops.debtUpserts)) {
          if (!ops.debtDeletes[id]) byId.set(id, { ...pendingDebt, id });
        }
        const list = [...byId.values()];
        list.sort((a, b) => Number(a.dueDateMillis || 0) - Number(b.dueDateMillis || 0));
        S.debts = list;
        if (Object.keys(ops.debtUpserts).length || Object.keys(ops.debtDeletes).length) flushWebPendingOps();
        scheduleListFlush();
      }, errCb("debts")));

      // 7. archived_sms collection (bounded + incremental decrypt cache + race guard)
      const archivedQuery = query(
        collection(S.fbDb, "users", uid, "archived_sms"),
        orderBy("receivedAtMillis", "desc"),
        limit(500)
      );
      S.unsubs.push(onSnapshot(archivedQuery, async (qs) => {
        if (!isActiveSession()) return;
        const mySeq = ++archivedSeq;
        const rawDocs = [];
        qs.forEach((d) => rawDocs.push({ id: d.id, ...d.data() }));
        const cache = S.archivedSmsDecryptedCache instanceof Map ? S.archivedSmsDecryptedCache : (S.archivedSmsDecryptedCache = new Map());
        const liveKeys = new Set();
        const decrypted = await Promise.all(rawDocs.map(async (item) => {
          const cacheKey = `${item.id}|${item.sender || ""}|${item.encryptedRawBody || ""}|${item.matchedRule || ""}`;
          liveKeys.add(cacheKey);
          const cached = cache.get(cacheKey);
          if (cached) {
            return { ...item, senderPlain: cached.senderPlain, rawBodyPlain: cached.rawBodyPlain, matchedRulePlain: cached.matchedRulePlain };
          }
          const senderPlain = await vaultCrypto.decryptCloudTextV1(uid, item.sender || "");
          const rawBodyPlain = await vaultCrypto.decryptCloudTextV1(uid, item.encryptedRawBody || "");
          const matchedRulePlain = await vaultCrypto.decryptCloudTextV1(uid, item.matchedRule || "");
          cache.set(cacheKey, { senderPlain, rawBodyPlain, matchedRulePlain });
          return { ...item, senderPlain, rawBodyPlain, matchedRulePlain };
        }));
        if (!isActiveSession() || mySeq !== archivedSeq) return;
        for (const k of cache.keys()) {
          if (!liveKeys.has(k)) cache.delete(k);
        }
        decrypted.sort((a, b) => Number(b.receivedAtMillis || 0) - Number(a.receivedAtMillis || 0));
        S.archivedSms = decrypted;
        if (S.route === "baridimob_sync") render();
      }, errCb("archived_sms")));

      // 8. vaultix/state live listener for Web PIN envelope parity
      S.unsubs.push(onSnapshot(doc(S.fbDb, "users", uid, "vaultix", "state"), (wsSnap) => {
        if (!isActiveSession()) return;
        S.vaultixStateLoaded = true;
        if (!wsSnap.exists()) return;
        const remoteEnv = wsSnap.data().encryptedSecretsEnvelope || null;
        if (!remoteEnv) {
          S.webPinEnvelope = null;
          S.pinUnlocked = true;
          S.sessionPin = null;
          renderGates();
          return;
        }
        const curEnv = S.webPinEnvelope;
        const sameEnv = Boolean(
          curEnv &&
          curEnv.pinVerifierB64 === remoteEnv.pinVerifierB64 &&
          Number(curEnv.updatedEpochMs || 0) === Number(remoteEnv.updatedEpochMs || 0)
        );
        S.webPinEnvelope = remoteEnv;
        if (!sameEnv || !S.sessionPin) {
          S.pinUnlocked = false;
          S.sessionPin = null;
          if (!S.pendingCloudSecretsEnvelope && S.lastCloudSecretsEnvelopeJson) {
            S.pendingCloudSecretsEnvelope = S.lastCloudSecretsEnvelopeJson;
          }
          S.secrets = defaultSecrets();
          S.revealedCardSecrets = {};
          S.revealedKeyIds = {};
          rebuildParsedCaches();
          renderGates();
        }
      }, errCb("vaultix_state")));

      // Flush any locally queued offline operations on session start
      flushWebPendingOps();
    }

    let __autoSalaryRunning = false;
    export async function runAutoSalaryCheck() {
      if (__autoSalaryRunning) return;
      const p = S.primary;
      if (!p.salaryAutoCredit || !(Number(p.salaryAmount || 0) > 0)) return;
      const now = new Date();
      const monthKey = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, "0")}`;
      if (p.lastCreditedMonthYear === monthKey) return;
      if (now.getDate() < clamp(Number(p.salaryPayday || 1), 1, 31)) return;
      const alreadyExists = S.transactions.some((t) => {
        if (!t.salaryCredit || t.type !== "INCOME") return false;
        const td = new Date(Number(t.dateMillis || 0));
        return td.getFullYear() === now.getFullYear() && td.getMonth() === now.getMonth();
      });
      if (alreadyExists) {
        S.primary.lastCreditedMonthYear = monthKey;
        await pushPrimarySettings();
        return;
      }
      __autoSalaryRunning = true;
      try {
        S.primary.lastCreditedMonthYear = monthKey;
        const tx = {
          id: `salary_${monthKey}`,
          type: "INCOME",
          amount: Number(p.salaryAmount),
          category: "salary",
          title: p.salaryEmployer || tr("Monthly Salary", "الراتب الشهري"),
          note: tr("Auto-credited via Salary Scheduler", "إيداع تلقائي من مجدول الراتب"),
          dateMillis: Date.now(),
          salaryCredit: true,
          paidFromSavings: false
        };
        S.transactions.unshift(tx);
        await pushPrimarySettings();
        await pushTransactionDoc(tx);
        showToast(tr("Monthly salary auto-credited", "تم إيداع الراتب الشهري تلقائياً"));
        render();
      } finally {
        __autoSalaryRunning = false;
      }
    }

    let __autoTaxRunning = false;
    export async function runAutoAddSmsTaxes() {
      if (__autoTaxRunning || !S.smsSync.autoAddTaxesEnabled) return;
      const baseMs = Number(S.smsSync.autoAddTaxesBaselineMillis || 0);
      const pending = S.detectedTaxes.filter((t) => {
        const amt = Number(t.taxAmount || 0);
        const detMs = Number(t.detectedAtMillis || 0);
        const taxId = `tax_${t.id || detMs}`;
        const alreadyLogged = S.transactions.some((x) => {
          if (x.id === taxId) return true;
          if (t.id && x.sourceSmsId && String(x.sourceSmsId) === String(t.id)) return true;
          return x.category === "taxes_fees" &&
            Math.abs(Number(x.amount || 0) - amt) < 0.01 &&
            Math.abs(Number(x.dateMillis || 0) - detMs) < 60000;
        });
        return amt > 0 && detMs >= baseMs && !alreadyLogged;
      });
      if (!pending.length) return;
      __autoTaxRunning = true;
      try {
        for (const t of pending) {
          const detMs = Number(t.detectedAtMillis || Date.now());
          const tx = {
            id: `tax_${t.id || detMs}`,
            type: "EXPENSE",
            amount: Number(t.taxAmount),
            category: "taxes_fees",
            title: tr(t.titleEn || "BaridiMob Fee / Tax", t.titleAr || "رسوم / ضريبة بريدي موب"),
            note: tr(t.explanationEn || "", t.explanationAr || ""),
            dateMillis: detMs,
            salaryCredit: false,
            paidFromSavings: false,
            sourceSmsId: String(t.id || "").trim().slice(0, 128)
          };
          S.transactions.unshift(tx);
          await pushTransactionDoc(tx);
        }
        render();
      } finally {
        __autoTaxRunning = false;
      }
    }

    export function scheduleSquareAutoRefresh() {
      clearTimeout(window.__squareAutoTimer);
      const mins = Number(S.assets.squareSyncIntervalMinutes ?? 60);
      if (mins <= 0) return;
      const last = Number(S.assets.squareLastPriceSyncMillis || 0);
      const intervalMs = mins * 60 * 1000;
      const elapsed = Date.now() - last;
      if (elapsed >= intervalMs) {
        refreshAllMarkets(false);
        return;
      }
      const waitMs = Math.max(15000, intervalMs - elapsed);
      window.__squareAutoTimer = setTimeout(() => {
        refreshAllMarkets(false);
        scheduleSquareAutoRefresh();
      }, Math.min(waitMs, 2147483000));
    }

