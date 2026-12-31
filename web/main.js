import { clearCloudSubs, initFirebase, resetSessionState } from "./cloud-sync-ops.js";
import { installWebErrorHandlers, runAutoAddSmsTaxes, runAutoSalaryCheck, scheduleSquareAutoRefresh, setupCloudSync } from "./cloud-sync-telemetry.js";
import { flushPendingPersistence } from "./events-lifecycle.js";
import { STORAGE_KEYS, getRedirectResult, onAuthStateChanged } from "./firebase.js";
import { clearCloudSnapshotCache, cloudSnapshotKey } from "./helpers.js";
import { refreshAllMarkets } from "./markets.js";
import { render } from "./router.js";
import { S, activeDisplayRealmId, clearDisplayRealmState, loadDisplayContainerState, loadLocalSnapshot, saveDisplayContainerState } from "./state.js";
import { applyTheme } from "./theme-engine.js";
import "./events-pointer.js";
import "./events-forms.js";
import "./events-lifecycle.js";

    // ------------------------------------------------------------------
    // 18. BOOT APPLICATION
    // ------------------------------------------------------------------
    let lastAuthUid = null;
    async function boot() {
      installWebErrorHandlers();
      let guestWasActive = false;
      try {
        guestWasActive = localStorage.getItem(STORAGE_KEYS.GUEST_ACTIVE) === "1";
      } catch {}
      if (guestWasActive) {
        S.isGuest = true;
        await loadLocalSnapshot(STORAGE_KEYS.LOCAL_STATE);
        loadDisplayContainerState("guest_local");
        S.__activeDisplayRealmLoaded = "guest_local";
      }
      applyTheme();
      initFirebase();
      if ("serviceWorker" in navigator) {
        navigator.serviceWorker.register("/sw.js?v=4", { updateViaCache: "none" }).catch(() => {});
      }
      let scrollSaveTimer = null;
      window.addEventListener("scroll", () => {
        if (!activeDisplayRealmId()) return;
        clearTimeout(scrollSaveTimer);
        scrollSaveTimer = setTimeout(() => { saveDisplayContainerState(); }, 220);
      }, { passive: true });
      window.addEventListener("pagehide", flushPendingPersistence);
      document.addEventListener("visibilitychange", () => {
        if (document.hidden) {
          flushPendingPersistence();
        } else if (S.user || S.isGuest) {
          runAutoSalaryCheck();
          runAutoAddSmsTaxes();
          scheduleSquareAutoRefresh();
        }
      });
      if (S.fbAuth) {
        getRedirectResult(S.fbAuth).catch(() => {});
        onAuthStateChanged(S.fbAuth, async (user) => {
          const nextUid = user?.uid || null;
          if (lastAuthUid && lastAuthUid !== nextUid) {
            clearDisplayRealmState(`cloud_${String(lastAuthUid).replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 128)}`);
            clearCloudSnapshotCache(lastAuthUid);
            resetSessionState(true);
          } else if (user && S.isGuest) {
            // Signing into a Cloud account from Guest mode: reset RAM so Guest records never leak into Cloud
            resetSessionState(true);
          }
          lastAuthUid = nextUid;
          S.user = user || null;
          if (user) {
            S.isGuest = false;
            try { localStorage.removeItem(STORAGE_KEYS.GUEST_ACTIVE); } catch {}
            const uidCacheKey = cloudSnapshotKey(user.uid);
            await loadLocalSnapshot(uidCacheKey);
            const cloudRealm = `cloud_${String(user.uid).replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 128)}`;
            if (S.__activeDisplayRealmLoaded !== cloudRealm) {
              loadDisplayContainerState(cloudRealm);
              S.__activeDisplayRealmLoaded = cloudRealm;
            }
            applyTheme();
            await setupCloudSync(user);
            scheduleSquareAutoRefresh();
            refreshAllMarkets(false);
          } else {
            clearCloudSubs();
            if (S.isGuest) {
              await loadLocalSnapshot(STORAGE_KEYS.LOCAL_STATE);
              if (S.__activeDisplayRealmLoaded !== "guest_local") {
                loadDisplayContainerState("guest_local");
                S.__activeDisplayRealmLoaded = "guest_local";
              }
              applyTheme();
              runAutoSalaryCheck();
              runAutoAddSmsTaxes();
              scheduleSquareAutoRefresh();
            }
          }
          render();
        });
      }
      render();
    }

    boot();
  </script>
