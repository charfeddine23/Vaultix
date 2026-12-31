import { navigate } from "./card-utils.js";
import { pushCloudSecrets } from "./cloud-sync-ops.js";
import { handleHubAndFinanceClick } from "./events-click-hub.js";
import { handleVaultAndSettingsClick } from "./events-click-vault.js";
import { showToast, tr } from "./helpers.js";
import { closeModal } from "./modals.js";
import { render } from "./router.js";
import { S } from "./state.js";

    // ------------------------------------------------------------------
    // 17. EVENT DELEGATION & ACTIONS
    // ------------------------------------------------------------------
    let __longPressPinTimer = null;
    let __longPressPinCard = null;
    let __longPressStartX = 0;
    let __longPressStartY = 0;
    let __suppressNextClickAfterLongPress = false;
    let __suppressClickResetTimer = null;
    function cancelLongPressPin() {
      if (__longPressPinTimer) { clearTimeout(__longPressPinTimer); __longPressPinTimer = null; }
      if (__longPressPinCard) { __longPressPinCard.style.transform = ""; __longPressPinCard = null; }
    }
    document.addEventListener("pointerdown", (e) => {
      if (e.button && e.button !== 0) return;
      if (e.target.closest("button, a, input, select, textarea")) return;
      const card = e.target.closest("[data-longpress-pin]");
      if (!card) return;
      cancelLongPressPin();
      __longPressPinCard = card;
      __longPressStartX = e.clientX || 0;
      __longPressStartY = e.clientY || 0;
      card.style.transform = "scale(0.985)";
      const kind = card.dataset.longpressPin;
      const itemId = card.dataset.id;
      __longPressPinTimer = setTimeout(async () => {
        __suppressNextClickAfterLongPress = true;
        if (__suppressClickResetTimer) clearTimeout(__suppressClickResetTimer);
        __suppressClickResetTimer = setTimeout(() => {
          __suppressNextClickAfterLongPress = false;
          __suppressClickResetTimer = null;
        }, 250);
        cancelLongPressPin();
        if (navigator.vibrate) try { navigator.vibrate(22); } catch {}
        if (kind === "key") {
          const k = S.vaultKeys.find((x) => x.id === itemId);
          if (k) {
            k.isPinned = !k.isPinned;
            S.secrets.vaultKeysJson = JSON.stringify(S.vaultKeys);
            showToast(k.isPinned ? tr("Pinned to top ✓", "تم التثبيت في الأعلى ✓") : tr("Unpinned", "تم إلغاء التثبيت"));
            await pushCloudSecrets();
            render();
          }
        } else if (kind === "ccp") {
          const c = S.ccpAccounts.find((x) => x.id === itemId);
          if (c) {
            c.isPinned = !c.isPinned;
            S.secrets.ccpAccountsJson = JSON.stringify(S.ccpAccounts);
            showToast(c.isPinned ? tr("Pinned to top ✓", "تم التثبيت في الأعلى ✓") : tr("Unpinned", "تم إلغاء التثبيت"));
            await pushCloudSecrets();
            render();
          }
        }
      }, 500);
    });
    document.addEventListener("pointerup", cancelLongPressPin);
    document.addEventListener("pointercancel", cancelLongPressPin);
    document.addEventListener("pointermove", (e) => {
      if (__longPressPinCard) {
        const dx = Math.abs((e.clientX || 0) - __longPressStartX);
        const dy = Math.abs((e.clientY || 0) - __longPressStartY);
        if (dx > 8 || dy > 8) cancelLongPressPin();
      }
    });


    document.addEventListener("click", async (e) => {
      if (__suppressNextClickAfterLongPress) {
        __suppressNextClickAfterLongPress = false;
        if (__suppressClickResetTimer) { clearTimeout(__suppressClickResetTimer); __suppressClickResetTimer = null; }
        e.preventDefault();
        e.stopPropagation();
        return;
      }
      const navBtn = e.target.closest("[data-nav]");
      if (navBtn) { navigate(navBtn.dataset.nav); return; }

      if (e.target.id === "drawerBackdrop") { S.drawerOpen = false; S.drawerSettingsRoute = null; render(); return; }
      if (e.target.id === "activeModalBackdrop") { closeModal(); return; }

      const actEl = e.target.closest("[data-action]");
      if (!actEl) return;
      const act = actEl.dataset.action;

      if (await handleHubAndFinanceClick(act, actEl)) return;
      await handleVaultAndSettingsClick(act, actEl);
    });
