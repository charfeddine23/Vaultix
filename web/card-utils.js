import { ALGERIAN_BANKS, CARD_PROVIDERS } from "./catalogs.js";
import { refreshDeveloperConsole } from "./cloud-sync-telemetry.js";
import { DRAWER_SETTINGS_ROUTES, VALID_DISPLAY_ROUTES } from "./firebase.js";
import { esc, safeJsonParse, showToast, tr } from "./helpers.js";
import { render } from "./router.js";
import { renderSidebar } from "./shell.js";
import { S, saveDisplayContainerState } from "./state.js";
import { hexWithAlpha } from "./theme-engine.js";

    // ------------------------------------------------------------------
    // 10. SHARED COMPONENTS & CARD VISUALS
    // ------------------------------------------------------------------
    export function routeTitle(route) {
      const map = {
        cards_hub: tr("Cards", "البطاقات"),
        dashboard: tr("Dashboard", "لوحة التحكم"),
        income: tr("Income", "المداخيل"),
        expenses: tr("Expenses", "المصاريف"),
        debts: tr("Debts", "الديون"),
        insights: tr("Assets & Saving", "الأصول والادخار"),
        assets_vault: tr("Assets Vault", "خزينة الأصول"),
        gold_asset_editor: tr("Gold Portfolio", "محفظة الذهب"),
        binance_wallet: tr("Binance Wallet", "محفظة بينانس"),
        visa_coming_soon: tr("Visa & Transfers", "فيزا والتحويلات"),
        keys: tr("Keys Vault", "خزينة المفاتيح"),
        ccps: tr("CCP's Vault", "الحسابات البريدية"),
        square: tr("Square & Gold Market", "سوق السكوار والذهب"),
        baridimob_sync: tr("BaridiMob SMS Sync", "مزامنة بريدي موب"),
        settings_account: tr("Account & Backup", "الحساب والنسخ الاحتياطي"),
        settings_authorisation: tr("Permissions", "الأذونات والقدرات"),
        settings_appearance: tr("Appearance", "المظهر والواجهة"),
        theme_engine: tr("Theme Engine (33)", "محرك السمات (33)"),
        liquid_glass_demo: tr("Liquid Glass Lab", "مختبر الزجاج السائل"),
        settings_security: tr("Security & Privacy", "الأمان والخصوصية"),
        settings_language: tr("Language", "اللغة"),
        settings_developer: tr("Developer & Info", "المطور والمعلومات"),
        settings_developer_console: tr("The Developer Console", "وحدة تحكم المطور")
      };
      return map[route] || "Vaultix";
    }

    export function navigate(route, addHistory = true) {
      const targetRoute = VALID_DISPLAY_ROUTES.has(route) ? route : "cards_hub";
      if (DRAWER_SETTINGS_ROUTES.has(targetRoute)) {
        if (targetRoute === "settings_developer_console" && !S.isDeveloper) {
          showToast(tr("Access restricted to verified developer account.", "هذا القسم مخصص لحساب المطور فقط."));
          return;
        }
        S.drawerSettingsRoute = targetRoute;
        S.drawerOpen = true;
        renderSidebar();
        if (targetRoute === "settings_developer_console") refreshDeveloperConsole();
        return;
      }
      if (S.route === targetRoute) { S.drawerOpen = false; S.drawerSettingsRoute = null; saveDisplayContainerState(); render(); return; }
      if (addHistory) S.routeHistory.push(S.route);
      if (S.routeHistory.length > 24) S.routeHistory.shift();
      S.route = targetRoute;
      S.drawerOpen = false;
      S.drawerSettingsRoute = null;
      S.scrollTop = 0;
      S.__pendingRestoreScrollTop = null;
      saveDisplayContainerState();
      render();
      const stage = document.getElementById("screenHost");
      if (stage) stage.scrollTop = 0;
      window.scrollTo({ top: 0, behavior: "instant" });
    }

    export function goBack() {
      if (S.drawerOpen) { S.drawerOpen = false; render(); return; }
      const subBack = {
        theme_engine: "settings_appearance",
        liquid_glass_demo: "settings_appearance",
        gold_asset_editor: "assets_vault",
        binance_wallet: "assets_vault",
        visa_coming_soon: "cards_hub",
        assets_vault: "insights"
      };
      if (subBack[S.route]) { navigate(subBack[S.route], false); return; }
      if (S.routeHistory.length) {
        S.route = S.routeHistory.pop();
        S.scrollTop = 0;
        S.__pendingRestoreScrollTop = null;
        saveDisplayContainerState();
        render();
        return;
      }
      if (S.route !== "cards_hub") {
        S.route = "cards_hub";
        S.scrollTop = 0;
        S.__pendingRestoreScrollTop = null;
        saveDisplayContainerState();
        render();
      }
    }

    export function normalizeCardSlot(slot) {
      const s = String(slot || "").trim().toUpperCase();
      if (s === "CLASSIC" || s === "EDAHABIA") return "CLASSIC";
      if (s === "VISA") return "VISA";
      if (s === "THIRD" || s === "CARD_3") return "THIRD";
      return "";
    }

    export function parseCardHubOrder(rawJson) {
      const parsed = Array.isArray(rawJson) ? rawJson : safeJsonParse(rawJson, []);
      const valid = [];
      if (Array.isArray(parsed)) {
        for (const item of parsed) {
          const norm = normalizeCardSlot(item);
          if (norm && !valid.includes(norm)) valid.push(norm);
        }
      }
      for (const defSlot of ["CLASSIC", "VISA", "THIRD"]) {
        if (!valid.includes(defSlot)) valid.push(defSlot);
      }
      return valid;
    }

    export function formatDzdParts(val) {
      const n = Number(val || 0);
      const absStr = Math.abs(n).toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
      const parts = absStr.split(".");
      const sign = n < 0 ? "-" : "";
      return {
        intPart: `${sign}${parts[0] || "0"}`,
        decPart: `.${parts[1] || "00"} DZD`
      };
    }

    export function formatCardDigitsOfficial(raw, isStealth, fallbackPrefix) {
      const digits = String(raw || "").replace(/\D/g, "");
      if (!digits.length) {
        return isStealth ? "••••  ••••  ••••  ••••" : (fallbackPrefix || "••••  ••••  ••••  ••••");
      }
      if (isStealth) {
        const last4 = digits.length >= 4 ? digits.slice(-4) : digits.padStart(4, "•");
        return `••••  ••••  ••••  ${last4}`;
      }
      return digits.replace(/(.{4})/g, "$1  ").trim();
    }

    export function officialEmvChipHtml(isSilver = false) {
      const stroke = isSilver ? "rgba(51,65,85,0.52)" : "rgba(113,63,18,0.52)";
      return `
        <div class="${isSilver ? "official-emv-silver" : "official-emv-gold"}" aria-hidden="true">
          <svg viewBox="0 0 42 31" width="100%" height="100%" preserveAspectRatio="none">
            <line x1="0" y1="15.5" x2="42" y2="15.5" stroke="${stroke}" stroke-width="1"/>
            <line x1="14.7" y1="0" x2="14.7" y2="31" stroke="${stroke}" stroke-width="1"/>
            <line x1="27.3" y1="0" x2="27.3" y2="31" stroke="${stroke}" stroke-width="1"/>
          </svg>
        </div>
      `;
    }

    export function officialContactlessSvg(tint = "rgba(255,255,255,0.88)") {
      return `
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" aria-hidden="true">
          <path d="M7.5 8.5a5 5 0 0 1 0 7" stroke="${tint}" stroke-width="2" stroke-linecap="round"/>
          <path d="M11.5 5.5a9 9 0 0 1 0 13" stroke="${tint}" stroke-width="2" stroke-linecap="round"/>
        </svg>
      `;
    }

    export function officialAlgeriePosteLogoHtml(isAr = false, emblemTint = "#FFFFFF", subtitleTint = "#BAE6FD") {
      return `
        <div style="display:flex;flex-direction:column;align-items:center;flex-shrink:0;">
          <svg width="40" height="26" viewBox="0 0 40 26" aria-hidden="true">
            <path d="M3.2 7.8C14.4 0.5 36.8 1.6 36 12C35.2 21.8 16 23.9 6.4 17.7C13.6 17.2 25.6 14.6 25.6 9.4C25.6 5.7 14.4 6.2 3.2 7.8Z" fill="${emblemTint}"/>
            <line x1="7.2" y1="22.9" x2="32.8" y2="18.7" stroke="${emblemTint}" stroke-width="2.9" stroke-linecap="round"/>
          </svg>
          <div style="color:${emblemTint};font-size:8.5px;font-weight:800;line-height:1.1;margin-top:1px;">بريد الجزائر</div>
          ${!isAr ? `<div style="color:${subtitleTint};font-size:5.8px;font-weight:700;letter-spacing:0.4px;line-height:1.2;">ALGÉRIE POSTE</div>` : ""}
        </div>
      `;
    }

    export function officialCibBadgeHtml(bank, isAr = false) {
      const code = isAr ? bank.shortAr : bank.shortEn;
      return `
        <div style="display:flex;flex-direction:column;align-items:flex-end;flex-shrink:0;">
          <div style="display:inline-flex;align-items:center;gap:5px;padding:4px 9px;border-radius:10px;background:rgba(255,255,255,0.14);border:1px solid ${hexWithAlpha(bank.accent, 0.65)};">
            <span style="width:8px;height:8px;border-radius:50%;background:${bank.accent};flex-shrink:0;"></span>
            <span style="color:#FFFFFF;font-size:10px;font-weight:800;letter-spacing:${isAr ? "0" : "0.6px"};">${esc(code)}</span>
          </div>
          <div style="color:${hexWithAlpha(bank.accent, 0.9)};font-size:7px;font-weight:700;letter-spacing:${isAr ? "0" : "0.7px"};margin-top:3px;">${isAr ? "الشبكة البنكية المشتركة" : "CIB INTERBANK"}</div>
        </div>
      `;
    }

    export function buildEdahabiaZelligeSvg(uidSuffix = "ed") {
      const clipId = `zel_clip_${uidSuffix}`;
      const glossId = `zel_gloss_${uidSuffix}`;
      const palette = ["#FACC15", "#FFFFFF", "#38BDF8", "#1D4ED8", "#FDE047", "#E0F2FE", "#0284C7", "#1E3A8A"];
      let diagLines = "";
      for (let x = -252; x < 652; x += 16) {
        diagLines += `<line x1="${x}" y1="0" x2="${x + 252}" y2="252" stroke="rgba(255,255,255,0.025)" stroke-width="1"/>`;
      }
      let minaretTiers = "";
      for (let t = 1; t <= 4; t++) {
        const ty = (70.6 + (252 - 70.6) * (t * 0.2)).toFixed(1);
        minaretTiers += `<line x1="168" y1="${ty}" x2="184.8" y2="${ty}" stroke="rgba(186,230,253,0.14)" stroke-width="1.2"/>`;
      }
      let arches = "";
      const archW = 12.8;
      for (let i = 0; i < 5; i++) {
        const ax = 88 + i * (archW + 4);
        const ay = 196.6;
        arches += `<path d="M${ax},252 L${ax},${ay + 10} Q${ax + archW / 2},${ay} ${ax + archW},${ay + 10} L${ax + archW},252" fill="none" stroke="rgba(186,230,253,0.14)" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>`;
      }
      let mosaicTiles = "";
      const cellW = 27.2, cellH = 252 / 5.4, startX = 324;
      for (let r = -1; r <= 7; r++) {
        for (let c = 0; c <= 4; c++) {
          const cx = startX + c * cellW + (r % 2 === 0 ? 0 : cellW * 0.5);
          const cy = r * cellH;
          const idx = Math.abs(r * 3 + c * 5 + 10);
          const fill = palette[idx % palette.length];
          mosaicTiles += `<polygon points="${cx},${cy - cellH * 0.5} ${cx + cellW * 0.5},${cy} ${cx},${cy + cellH * 0.5} ${cx - cellW * 0.5},${cy}" fill="${fill}" stroke="rgba(15,37,102,0.45)" stroke-width="1.1"/>`;
          if ((r + c) % 2 === 0) {
            const starColor = ((r + c * 2) % 3 === 0) ? "#FACC15" : ((r + c * 2) % 3 === 1 ? "#FFFFFF" : "#38BDF8");
            const outerR = cellW * 0.36, innerR = cellW * 0.18;
            let pts = [];
            for (let p = 0; p < 16; p++) {
              const ang = p * Math.PI / 8;
              const rad = p % 2 === 0 ? outerR : innerR;
              pts.push(`${(cx + Math.cos(ang) * rad).toFixed(1)},${(cy + Math.sin(ang) * rad).toFixed(1)}`);
            }
            mosaicTiles += `<polygon points="${pts.join(" ")}" fill="${starColor}" stroke="rgba(30,58,138,0.55)" stroke-width="0.9"/>`;
          }
        }
      }
      return `
        <svg class="official-card-svg" viewBox="0 0 400 252" preserveAspectRatio="none" aria-hidden="true">
          <defs>
            <linearGradient id="${glossId}" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stop-color="#60A5FA" stop-opacity="0.20"/>
              <stop offset="100%" stop-color="#93C5FD" stop-opacity="0.04"/>
            </linearGradient>
            <clipPath id="${clipId}">
              <path d="M334,0 Q358,113.4 338,252 L400,252 L400,0 Z"/>
            </clipPath>
          </defs>
          <path d="M0,141 Q120,80.6 312,60.5 L336,0 L0,0 Z" fill="url(#${glossId})"/>
          ${diagLines}
          <path d="M30,244.4 Q46,181.4 48.8,141.1 L55.2,141.1 Q58,181.4 74,244.4" fill="none" stroke="rgba(147,197,253,0.22)" stroke-width="1.6" stroke-linecap="round"/>
          <line x1="52" y1="145" x2="52" y2="244.4" stroke="rgba(186,230,253,0.14)" stroke-width="1.4"/>
          <rect x="168" y="70.6" width="16.8" height="181.4" fill="none" stroke="rgba(147,197,253,0.22)" stroke-width="1.6"/>
          <polyline points="168,70.6 176.4,55.4 184.8,70.6" fill="none" stroke="rgba(147,197,253,0.22)" stroke-width="1.6" stroke-linejoin="round"/>
          ${minaretTiers}
          ${arches}
          <path d="M224,236.9 Q272,176.4 320,236.9" fill="none" stroke="rgba(147,197,253,0.22)" stroke-width="1.6" stroke-linecap="round"/>
          <path d="M242,236.9 Q272,191.5 302,236.9" fill="none" stroke="rgba(186,230,253,0.14)" stroke-width="1.5" stroke-linecap="round"/>
          <path d="M334,0 Q358,113.4 338,252" fill="none" stroke="rgba(9,22,58,0.55)" stroke-width="7"/>
          <g clip-path="url(#${clipId})">
            <rect x="324" y="0" width="88" height="252" fill="#1E3A8A"/>
            ${mosaicTiles}
          </g>
          <path d="M334,0 Q358,113.4 338,252" fill="none" stroke="rgba(147,197,253,0.45)" stroke-width="1.4"/>
        </svg>
      `;
    }

    export function buildMcaFanSvg(uidSuffix = "mca") {
      const greenId = `mca_g_${uidSuffix}`;
      const redId = `mca_r_${uidSuffix}`;
      const swooshId = `mca_s_${uidSuffix}`;
      const clipId = `mca_c_${uidSuffix}`;
      let silk = "";
      for (let d = -252; d < 652; d += 18) {
        silk += `<line x1="${d}" y1="0" x2="${d + 214}" y2="252" stroke="rgba(255,255,255,0.025)" stroke-width="1"/>`;
      }
      let weave = "";
      const cellW = 22, cellH = 27.7;
      for (let row = 0, y = 0; y < 252; y += cellH, row++) {
        let x = 80 + (row % 2 === 0 ? 0 : cellW * 0.5);
        while (x < 400) {
          const alpha = ((row + Math.floor(x / cellW)) % 3 === 0) ? 0.065 : 0.03;
          weave += `<rect x="${x.toFixed(1)}" y="${y.toFixed(1)}" width="${(cellW * 0.78).toFixed(1)}" height="${(cellH * 0.74).toFixed(1)}" fill="none" stroke="rgba(255,255,255,${alpha})" stroke-width="1"/>`;
          weave += `<line x1="${(x + cellW * 0.15).toFixed(1)}" y1="${(y + cellH * 0.38).toFixed(1)}" x2="${(x + cellW * 0.65).toFixed(1)}" y2="${(y + cellH * 0.38).toFixed(1)}" stroke="rgba(0,0,0,0.045)" stroke-width="1.1"/>`;
          x += cellW;
        }
      }
      return `
        <svg class="official-card-svg" viewBox="0 0 400 252" preserveAspectRatio="none" aria-hidden="true">
          <defs>
            <linearGradient id="${greenId}" x1="0" y1="0" x2="0.85" y2="1">
              <stop offset="0%" stop-color="#009A5E"/>
              <stop offset="50%" stop-color="#00804C"/>
              <stop offset="100%" stop-color="#005C36"/>
            </linearGradient>
            <linearGradient id="${redId}" x1="0.35" y1="0" x2="1" y2="1">
              <stop offset="0%" stop-color="#CE1A28"/>
              <stop offset="50%" stop-color="#E6313E"/>
              <stop offset="100%" stop-color="#A80E1B"/>
            </linearGradient>
            <linearGradient id="${swooshId}" x1="0.2" y1="0" x2="0.95" y2="1">
              <stop offset="0%" stop-color="#FFF4BD"/>
              <stop offset="35%" stop-color="#F2DF89"/>
              <stop offset="70%" stop-color="#E4C662"/>
              <stop offset="100%" stop-color="#F2DF89"/>
            </linearGradient>
            <clipPath id="${clipId}">
              <path d="M84,0 C224,27.7 336,105.8 378,252 L400,252 L400,0 Z"/>
            </clipPath>
          </defs>
          <rect width="400" height="252" fill="url(#${greenId})"/>
          ${silk}
          <g clip-path="url(#${clipId})">
            <rect width="400" height="252" fill="url(#${redId})"/>
            ${weave}
          </g>
          <path d="M82,0 C227.2,26.5 339.2,104.6 379.2,252 L373.6,252 C327.2,112.1 216,36.5 76,0 Z" fill="url(#${swooshId})"/>
          <path d="M84,0 C224,27.7 336,105.8 378,252" fill="none" stroke="rgba(255,248,214,0.55)" stroke-width="1.5"/>
        </svg>
      `;
    }

    export function buildMcaShieldCrestSvg(uidSuffix = "crest") {
      const gid = `mca_cr_g_${uidSuffix}`;
      const rid = `mca_cr_r_${uidSuffix}`;
      const rimId = `mca_cr_rim_${uidSuffix}`;
      const cresId = `mca_cr_cres_${uidSuffix}`;
      const clipId = `mca_cr_sh_${uidSuffix}`;
      const maskId = `mca_cr_mk_${uidSuffix}`;
      const starPoints = (cx, cy, ro, ri) => {
        let pts = [];
        for (let i = 0; i < 10; i++) {
          const a = -Math.PI / 2 + i * Math.PI / 5;
          const r = i % 2 === 0 ? ro : ri;
          pts.push(`${(cx + Math.cos(a) * r).toFixed(2)},${(cy + Math.sin(a) * r).toFixed(2)}`);
        }
        return pts.join(" ");
      };
      return `
        <svg width="58" height="74" viewBox="0 0 58 74" aria-hidden="true">
          <defs>
            <linearGradient id="${gid}" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="#00995C"/><stop offset="100%" stop-color="#007846"/></linearGradient>
            <linearGradient id="${rid}" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="#E62735"/><stop offset="100%" stop-color="#C21422"/></linearGradient>
            <linearGradient id="${rimId}" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#FFF5C0"/><stop offset="50%" stop-color="#F2DF89"/><stop offset="100%" stop-color="#C49E32"/></linearGradient>
            <linearGradient id="${cresId}" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#FFF4B8"/><stop offset="100%" stop-color="#E4C662"/></linearGradient>
            <clipPath id="${clipId}">
              <path d="M6.38,16.28 Q17.4,19.98 29,13.69 Q40.6,19.98 51.62,16.28 C52.78,42.18 44.08,60.68 29,71.04 C13.92,60.68 5.22,42.18 6.38,16.28 Z"/>
            </clipPath>
            <mask id="${maskId}">
              <rect width="58" height="74" fill="black"/>
              <circle cx="29" cy="33.67" r="12.18" fill="white"/>
              <circle cx="31.03" cy="30.12" r="9.57" fill="black"/>
            </mask>
          </defs>
          <polygon points="${starPoints(29, 6.29, 6.09, 2.61)}" fill="#FFF1A8" stroke="rgba(196,158,50,0.65)" stroke-width="0.9"/>
          <path d="M6.38,16.28 Q17.4,19.98 29,13.69 Q40.6,19.98 51.62,16.28 C52.78,42.18 44.08,60.68 29,71.04 C13.92,60.68 5.22,42.18 6.38,16.28 Z" fill="none" stroke="rgba(0,0,0,0.28)" stroke-width="3.6"/>
          <g clip-path="url(#${clipId})">
            <rect x="0" y="0" width="29" height="74" fill="url(#${gid})"/>
            <rect x="29" y="0" width="29" height="74" fill="url(#${rid})"/>
            <rect x="0" y="13.3" width="58" height="23.7" fill="rgba(255,255,255,0.14)"/>
          </g>
          <path d="M6.38,16.28 Q17.4,19.98 29,13.69 Q40.6,19.98 51.62,16.28 C52.78,42.18 44.08,60.68 29,71.04 C13.92,60.68 5.22,42.18 6.38,16.28 Z" fill="none" stroke="url(#${rimId})" stroke-width="2.2" stroke-linejoin="round"/>
          <rect x="14" y="18" width="30" height="30" fill="url(#${cresId})" mask="url(#${maskId})"/>
          <polygon points="${starPoints(29, 29.97, 5.51, 2.32)}" fill="#FFF8D6" stroke="rgba(196,158,50,0.5)" stroke-width="0.8"/>
          <text x="29" y="57.5" text-anchor="middle" fill="#FFF2B0" font-size="11.5" font-weight="900" font-family="sans-serif" letter-spacing="0.5" style="text-shadow:0 1px 2px rgba(0,0,0,0.55)">MCA</text>
        </svg>
      `;
    }

    export function buildBankMotifSvg(bank) {
      const accent = bank.accent;
      const secondary = bank.secondary || "#FFFFFF";
      let body = "";
      if (bank.motif === "arcs") {
        body = `
          <circle cx="352" cy="105.8" r="156" fill="none" stroke="${hexWithAlpha(accent, 0.14)}" stroke-width="18"/>
          <circle cx="352" cy="105.8" r="100" fill="none" stroke="${hexWithAlpha(secondary, 0.11)}" stroke-width="10"/>
        `;
      } else if (bank.motif === "rings") {
        for (let ring = 1; ring <= 3; ring++) {
          const r = 252 * (0.28 + ring * 0.18);
          const a = Math.max(0.05, 0.15 - ring * 0.03);
          body += `<circle cx="336" cy="121" r="${r.toFixed(1)}" fill="none" stroke="${hexWithAlpha(accent, a)}" stroke-width="5"/>`;
        }
      } else if (bank.motif === "ribbons") {
        body = `
          <polygon points="216,0 296,0 184,252 104,252" fill="${hexWithAlpha(accent, 0.12)}"/>
          <polygon points="312,0 352,0 240,252 200,252" fill="rgba(255,255,255,0.08)"/>
        `;
      } else if (bank.motif === "star") {
        const cx = 336, cy = 121, r = 95.8;
        let pts = [];
        for (let p = 0; p < 16; p++) {
          const a = p * Math.PI / 8;
          const rad = p % 2 === 0 ? r : r * 0.52;
          pts.push(`${(cx + Math.cos(a) * rad).toFixed(1)},${(cy + Math.sin(a) * rad).toFixed(1)}`);
        }
        body = `
          <polygon points="${pts.join(" ")}" fill="none" stroke="${hexWithAlpha(accent, 0.17)}" stroke-width="4"/>
          <circle cx="${cx}" cy="${cy}" r="${(r * 0.34).toFixed(1)}" fill="none" stroke="${hexWithAlpha(accent, 0.13)}" stroke-width="2.6"/>
        `;
      } else if (bank.motif === "split") {
        body = `
          <polygon points="232,0 400,0 400,252 144,252" fill="rgba(0,0,0,0.22)"/>
          <line x1="232" y1="0" x2="144" y2="252" stroke="${hexWithAlpha(accent, 0.42)}" stroke-width="2.6"/>
        `;
      }
      return `<svg class="official-card-svg" viewBox="0 0 400 252" preserveAspectRatio="none" aria-hidden="true">${body}</svg>`;
    }

    export function buildVisaMotifSvg(provNorm, uidSuffix = "v") {
      if (provNorm === "REDOTPAY") {
        const wid = `rd_w_${uidSuffix}`;
        return `
          <svg class="official-card-svg" viewBox="0 0 400 252" preserveAspectRatio="none" aria-hidden="true">
            <defs><linearGradient id="${wid}" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="#FFFFFF" stop-opacity="0.11"/><stop offset="100%" stop-color="#FFFFFF" stop-opacity="0"/></linearGradient></defs>
            <path d="M0,163.8 Q160,75.6 400,45.4 L400,0 L0,0 Z" fill="url(#${wid})"/>
            <circle cx="360" cy="110.9" r="146" fill="none" stroke="rgba(255,255,255,0.08)" stroke-width="18"/>
            <circle cx="360" cy="110.9" r="90.7" fill="none" stroke="rgba(253,164,175,0.13)" stroke-width="11"/>
          </svg>
        `;
      }
      if (provNorm === "BYBIT") {
        const byid = `by_r_${uidSuffix}`;
        return `
          <svg class="official-card-svg" viewBox="0 0 400 252" preserveAspectRatio="none" aria-hidden="true">
            <defs><linearGradient id="${byid}" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#F7A600" stop-opacity="0.16"/><stop offset="100%" stop-color="#F7A600" stop-opacity="0.02"/></linearGradient></defs>
            <polygon points="224,0 296,0 184,252 112,252" fill="url(#${byid})"/>
            <polygon points="312,0 340,0 228,252 200,252" fill="rgba(247,166,0,0.22)"/>
          </svg>
        `;
      }
      if (provNorm === "BINANCE") {
        const cx = 328, cy = 121, r = 121;
        return `
          <svg class="official-card-svg" viewBox="0 0 400 252" preserveAspectRatio="none" aria-hidden="true">
            <polygon points="${cx},${cy - r} ${cx + r},${cy} ${cx},${cy + r} ${cx - r},${cy}" fill="none" stroke="rgba(240,185,11,0.15)" stroke-width="6.5"/>
            <polygon points="${cx},${cy - r * 0.64} ${cx + r * 0.64},${cy} ${cx},${cy + r * 0.64} ${cx - r * 0.64},${cy}" fill="none" stroke="rgba(252,213,53,0.12)" stroke-width="3.5"/>
            <polygon points="${cx},${cy - r * 0.26} ${cx + r * 0.26},${cy} ${cx},${cy + r * 0.26} ${cx - r * 0.26},${cy}" fill="rgba(240,185,11,0.20)"/>
          </svg>
        `;
      }
      const defId = `df_b_${uidSuffix}`;
      return `
        <svg class="official-card-svg" viewBox="0 0 400 252" preserveAspectRatio="none" aria-hidden="true">
          <defs><linearGradient id="${defId}" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#FFFFFF" stop-opacity="0.09"/><stop offset="100%" stop-color="#FFFFFF" stop-opacity="0"/></linearGradient></defs>
          <polygon points="180,0 340,0 220,252 60,252" fill="url(#${defId})"/>
        </svg>
      `;
    }

    export function getCardMeta(slot) {
      const sNorm = normalizeCardSlot(slot) || "CLASSIC";
      if (sNorm === "CLASSIC") {
        const bank = ALGERIAN_BANKS.find((b) => b.id === S.primary.classicCardBankStyle) || ALGERIAN_BANKS[0];
        return {
          slot: sNorm,
          bank,
          title: tr(bank.nameEn, bank.nameAr),
          short: tr(bank.shortEn, bank.shortAr),
          badge: tr(bank.labelEn, bank.labelAr),
          grad: bank.grad,
          accent: bank.accent,
          holder: S.primary.classicCardHolderName || `${S.primary.firstName} ${S.primary.lastName}`.trim() || "CARDHOLDER",
          number: S.secrets.classicCardNumber || bank.prefix,
          expiry: S.primary.classicCardExpiry || "11/29",
          cvc: S.secrets.classicCardCvc || "•••",
          currency: "DZD"
        };
      }
      const isSecond = sNorm === "VISA";
      const provId = String((isSecond ? S.primary.visaCardProvider : S.primary.thirdCardProvider) || (isSecond ? "DEFAULT" : "BYBIT")).toUpperCase();
      const prov = CARD_PROVIDERS.find((p) => p.id === provId) || CARD_PROVIDERS[0];
      const num = isSecond ? S.secrets.visaCardNumber : S.secrets.thirdCardNumber;
      const cvc = isSecond ? S.secrets.visaCardCvc : S.secrets.thirdCardCvc;
      const holder = (isSecond ? S.primary.visaCardHolderName : S.primary.thirdCardHolderName) || `${S.primary.firstName} ${S.primary.lastName}`.trim() || "CARDHOLDER";
      const exp = (isSecond ? S.primary.visaCardExpiry : S.primary.thirdCardExpiry) || "08/28";
      const bal = isSecond ? Number(S.primary.visaCardBalance || 0) : Number(S.primary.thirdCardBalance || 0);
      const defNum = prov.id === "BYBIT" ? "5316  ••••  ••••  8890" : (prov.id === "BINANCE" ? "4895  ••••  ••••  2026" : "4152  ••••  ••••  3120");
      return {
        slot: sNorm,
        prov,
        title: tr(prov.nameEn, prov.nameAr),
        short: prov.short,
        badge: prov.short,
        grad: prov.grad,
        accent: prov.accent,
        holder,
        number: num || defNum,
        expiry: exp,
        cvc: cvc || "•••",
        balance: bal,
        currency: prov.currency
      };
    }

