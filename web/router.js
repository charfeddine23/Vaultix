import { renderAssetsVaultScreen, renderBinanceWalletScreen, renderDebtsScreen, renderGoldEditorScreen, renderInsightsScreen, renderVisaComingSoonScreen } from "./screens-finance.js";
import { renderCardsHub, renderDashboard, renderTransactionsScreen } from "./screens-hub.js";
import { renderLiquidGlassLabScreen, renderSettingsAppearance, renderSettingsAuthorisation, renderSettingsDeveloper, renderSettingsDeveloperConsole, renderSettingsLanguage, renderSettingsSecurity, renderThemeEngineScreen } from "./screens-settings.js";
import { renderBaridiMobSyncScreen, renderCcpsScreen, renderKeysScreen, renderSettingsAccount, renderSquareScreen } from "./screens-vaults.js";
import { renderGates, renderSidebar, renderTopbarAndDock } from "./shell.js";
import { S, getCurrentStageScrollTop } from "./state.js";

    // ------------------------------------------------------------------
    // 14. MASTER STAGE ROUTER
    // ------------------------------------------------------------------
    export function render() {
      const activeEl = document.activeElement;
      const host = document.getElementById("screenHost");
      const preserveId = (host && activeEl && host.contains(activeEl) && activeEl.id && (activeEl.tagName === "INPUT" || activeEl.tagName === "TEXTAREA"))
        ? activeEl.id
        : null;
      const selStart = preserveId && typeof activeEl.selectionStart === "number" ? activeEl.selectionStart : null;
      const selEnd = preserveId && typeof activeEl.selectionEnd === "number" ? activeEl.selectionEnd : null;

      renderGates();
      renderSidebar();
      renderTopbarAndDock();
      if (!host) return;
      let html = "";
      switch (S.route) {
        case "cards_hub": html = renderCardsHub(); break;
        case "dashboard": html = renderDashboard(); break;
        case "income": html = renderTransactionsScreen("INCOME"); break;
        case "expenses": html = renderTransactionsScreen("EXPENSE"); break;
        case "debts": html = renderDebtsScreen(); break;
        case "insights": html = renderInsightsScreen(); break;
        case "assets_vault": html = renderAssetsVaultScreen(); break;
        case "gold_asset_editor": html = renderGoldEditorScreen(); break;
        case "binance_wallet": html = renderBinanceWalletScreen(); break;
        case "visa_coming_soon": html = renderVisaComingSoonScreen(); break;
        case "keys": html = renderKeysScreen(); break;
        case "ccps": html = renderCcpsScreen(); break;
        case "square": html = renderSquareScreen(); break;
        case "baridimob_sync": html = renderBaridiMobSyncScreen(); break;
        case "settings_account": html = renderSettingsAccount(); break;
        case "settings_authorisation": html = renderSettingsAuthorisation(); break;
        case "settings_appearance": html = renderSettingsAppearance(); break;
        case "theme_engine": html = renderThemeEngineScreen(); break;
        case "liquid_glass_demo": html = renderLiquidGlassLabScreen(); break;
        case "settings_security": html = renderSettingsSecurity(); break;
        case "settings_language": html = renderSettingsLanguage(); break;
        case "settings_developer": html = renderSettingsDeveloper(); break;
        case "settings_developer_console": html = renderSettingsDeveloperConsole(); break;
        default: html = renderCardsHub();
      }
      const prevRoute = S.__lastRenderedRoute || "";
      const routeChanged = prevRoute !== S.route;
      if (!S.__routeScrollCache) S.__routeScrollCache = {};
      if (prevRoute && routeChanged) {
        S.__routeScrollCache[prevRoute] = getCurrentStageScrollTop();
      }
      S.__lastRenderedRoute = S.route;
      host.innerHTML = `<div class="stage-inner${routeChanged && prevRoute ? " route-enter" : ""}">${html}</div>`;

      if (S.__pendingRestoreScrollTop !== null && S.__pendingRestoreScrollTop !== undefined) {
        const restoreY = S.__pendingRestoreScrollTop;
        S.__pendingRestoreScrollTop = null;
        if (restoreY > 0) {
          window.scrollTo({ top: restoreY, behavior: "instant" });
          if (host) host.scrollTop = restoreY;
        }
      } else if (routeChanged && prevRoute) {
        const savedY = Number(S.__routeScrollCache[S.route] || 0);
        if (savedY > 0 && S.route !== "gold_asset_editor") {
          window.scrollTo({ top: savedY, behavior: "instant" });
          if (host) host.scrollTop = savedY;
        } else {
          window.scrollTo({ top: 0, behavior: "instant" });
          if (host) host.scrollTop = 0;
        }
      }

      if (preserveId) {
        const nextEl = document.getElementById(preserveId);
        if (nextEl) {
          nextEl.focus({ preventScroll: true });
          if (selStart !== null && selEnd !== null && typeof nextEl.setSelectionRange === "function") {
            try { nextEl.setSelectionRange(selStart, selEnd); } catch {}
          }
        }
      }
    }

