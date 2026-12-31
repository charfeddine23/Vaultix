import { buildBankMotifSvg, buildEdahabiaZelligeSvg, buildMcaFanSvg, buildMcaShieldCrestSvg, buildVisaMotifSvg, formatCardDigitsOfficial, getCardMeta, normalizeCardSlot, officialAlgeriePosteLogoHtml, officialCibBadgeHtml, officialContactlessSvg, officialEmvChipHtml } from "./card-utils.js";
import { esc, fmtDzd, tr } from "./helpers.js";
import { computeFinancialSummary } from "./math.js";
import { S } from "./state.js";
import { hexWithAlpha } from "./theme-engine.js";

    export function svgIcon(name, size = 18) {
      const s = `width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"`;
      switch (name) {
        case "menu": return `<svg ${s}><line x1="4" y1="6" x2="20" y2="6"/><line x1="4" y1="12" x2="20" y2="12"/><line x1="4" y1="18" x2="20" y2="18"/></svg>`;
        case "arrow-left": return `<svg ${s}><line x1="19" y1="12" x2="5" y2="12"/><polyline points="12 19 5 12 12 5"/></svg>`;
        case "arrow-right": return `<svg ${s}><line x1="5" y1="12" x2="19" y2="12"/><polyline points="12 5 19 12 12 19"/></svg>`;
        case "arrow-up": return `<svg ${s}><line x1="12" y1="19" x2="12" y2="5"/><polyline points="5 12 12 5 19 12"/></svg>`;
        case "arrow-down": return `<svg ${s}><line x1="12" y1="5" x2="12" y2="19"/><polyline points="19 12 12 19 5 12"/></svg>`;
        case "chevron-right": return `<svg ${s}><polyline points="9 18 15 12 9 6"/></svg>`;
        case "credit-card": return `<svg ${s}><rect x="2" y="5" width="20" height="14" rx="2"/><line x1="2" y1="10" x2="22" y2="10"/></svg>`;
        case "bar-chart": return `<svg ${s}><line x1="18" y1="20" x2="18" y2="10"/><line x1="12" y1="20" x2="12" y2="4"/><line x1="6" y1="20" x2="6" y2="14"/></svg>`;
        case "trending-up": return `<svg ${s}><polyline points="23 6 13.5 15.5 8.5 10.5 1 18"/><polyline points="17 6 23 6 23 12"/></svg>`;
        case "trending-down": return `<svg ${s}><polyline points="23 18 13.5 8.5 8.5 13.5 1 6"/><polyline points="17 18 23 18 23 12"/></svg>`;
        case "handshake": return `<svg ${s}><path d="M11 17a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2h5l4 4-4 4Z"/><path d="M7 10 3 14l4 4 4-4"/><path d="m14 7-3-3-6 6"/></svg>`;
        case "piggy-bank": return `<svg ${s}><path d="M19 5c-1.5 0-2.8 1.4-3 2-3.5-1.5-11-.3-11 5 0 1.8 0 3 2 4.5V20h4v-2h3v2h4v-4c1-.5 1.7-1 2-2h2v-4h-2c0-1-.5-1.5-1-2V5z"/><path d="M2 9v1c0 1.1.9 2 2 2h1"/><path d="M16 11h.01"/></svg>`;
        case "landmark": return `<svg ${s}><line x1="3" y1="22" x2="21" y2="22"/><line x1="6" y1="18" x2="6" y2="11"/><line x1="10" y1="18" x2="10" y2="11"/><line x1="14" y1="18" x2="14" y2="11"/><line x1="18" y1="18" x2="18" y2="11"/><polygon points="12 2 20 7 4 7"/></svg>`;
        case "key": return `<svg ${s}><circle cx="7.5" cy="15.5" r="5.5"/><path d="m21 2-9.6 9.6"/><path d="m15.5 7.5 3 3L22 7l-3-3"/></svg>`;
        case "mail": return `<svg ${s}><rect x="2" y="4" width="20" height="16" rx="2"/><path d="m22 7-8.97 5.7a1.94 1.94 0 0 1-2.06 0L2 7"/></svg>`;
        case "repeat": return `<svg ${s}><polyline points="17 1 21 5 17 9"/><path d="M3 11V9a4 4 0 0 1 4-4h14"/><polyline points="7 23 3 19 7 15"/><path d="M21 13v2a4 4 0 0 1-4 4H3"/></svg>`;
        case "message-square": return `<svg ${s}><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/></svg>`;
        case "user": return `<svg ${s}><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>`;
        case "shield": return `<svg ${s}><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>`;
        case "palette": return `<svg ${s}><circle cx="13.5" cy="6.5" r=".5" fill="currentColor"/><circle cx="17.5" cy="10.5" r=".5" fill="currentColor"/><circle cx="8.5" cy="7.5" r=".5" fill="currentColor"/><circle cx="6.5" cy="12.5" r=".5" fill="currentColor"/><path d="M12 2C6.5 2 2 6.5 2 12s4.5 10 10 10c.926 0 1.648-.746 1.648-1.688 0-.437-.18-.835-.437-1.125-.29-.289-.438-.652-.438-1.125a1.64 1.64 0 0 1 1.668-1.668h1.996c3.051 0 5.555-2.503 5.555-5.554C21.965 6.012 17.461 2 12 2z"/></svg>`;
        case "sparkles": return `<svg ${s}><path d="m12 3-1.912 5.813a2 2 0 0 1-1.275 1.275L3 12l5.813 1.912a2 2 0 0 1 1.275 1.275L12 21l1.912-5.813a2 2 0 0 1 1.275-1.275L21 12l-5.813-1.912a2 2 0 0 1-1.275-1.275L12 3Z"/></svg>`;
        case "droplet": return `<svg ${s}><path d="M12 22a7 7 0 0 0 7-7c0-2-1-3.9-3-5.5s-3.5-4-4-6.5c-.5 2.5-2 4.9-4 6.5C6 11.1 5 13 5 15a7 7 0 0 0 7 7z"/></svg>`;
        case "lock": return `<svg ${s}><rect x="3" y="11" width="18" height="11" rx="2" ry="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/></svg>`;
        case "globe": return `<svg ${s}><circle cx="12" cy="12" r="10"/><line x1="2" y1="12" x2="22" y2="12"/><path d="M12 2a15.3 15.3 0 0 1 4 10 15.3 15.3 0 0 1-4 10 15.3 15.3 0 0 1-4-10 15.3 15.3 0 0 1 4-10z"/></svg>`;
        case "settings": return `<svg ${s}><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1 0 2.83 2 2 0 0 1-2.83 0l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-2 2 2 2 0 0 1-2-2v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1-2.83 0 2 2 0 0 1 0-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1-2-2 2 2 0 0 1 2-2h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 0-2.83 2 2 0 0 1 2.83 0l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 2-2 2 2 0 0 1 2 2v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 0 2 2 0 0 1 0 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 2 2 2 2 0 0 1-2 2h-.09a1.65 1.65 0 0 0-1.51 1z"/></svg>`;
        case "home": return `<svg ${s}><path d="m3 9 9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/><polyline points="9 22 9 12 15 12 15 22"/></svg>`;
        case "eye": return `<svg ${s}><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/></svg>`;
        case "eye-off": return `<svg ${s}><path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24"/><line x1="1" y1="1" x2="23" y2="23"/></svg>`;
        case "copy": return `<svg ${s}><rect x="9" y="9" width="13" height="13" rx="2" ry="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/></svg>`;
        case "edit": return `<svg ${s}><path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/></svg>`;
        case "trash": return `<svg ${s}><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>`;
        case "plus": return `<svg ${s}><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>`;
        case "minus": return `<svg ${s}><line x1="5" y1="12" x2="19" y2="12"/></svg>`;
        case "refresh": return `<svg ${s}><polyline points="23 4 23 10 17 10"/><polyline points="1 20 1 14 7 14"/><path d="M3.51 9a9 9 0 0 1 14.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0 0 20.49 15"/></svg>`;
        case "pin": return `<svg ${s}><path d="M12 17v5"/><path d="M9 10.76a2 2 0 0 1-1.11 1.79l-1.78.9A2 2 0 0 0 5 15.24V16a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1v-.76a2 2 0 0 0-1.11-1.79l-1.78-.9A2 2 0 0 1 15 10.76V7a1 1 0 0 1 1-1 2 2 0 0 0 0-4H8a2 2 0 0 0 0 4 1 1 0 0 1 1 1z"/></svg>`;
        case "calendar": return `<svg ${s}><rect x="3" y="4" width="18" height="18" rx="2" ry="2"/><line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/></svg>`;
        case "sliders": return `<svg ${s}><line x1="4" y1="21" x2="4" y2="14"/><line x1="4" y1="10" x2="4" y2="3"/><line x1="12" y1="21" x2="12" y2="12"/><line x1="12" y1="8" x2="12" y2="3"/><line x1="20" y1="21" x2="20" y2="16"/><line x1="20" y1="12" x2="20" y2="3"/><line x1="1" y1="14" x2="7" y2="14"/><line x1="9" y1="8" x2="15" y2="8"/><line x1="17" y1="16" x2="23" y2="16"/></svg>`;
        case "coins": return `<svg ${s}><circle cx="8" cy="8" r="6"/><path d="M18.09 10.37A6 6 0 1 1 10.34 18"/><path d="M7 6h1v4"/><path d="m16.71 13.88.7.71-2.82 2.82"/></svg>`;
        case "target": return `<svg ${s}><circle cx="12" cy="12" r="10"/><circle cx="12" cy="12" r="6"/><circle cx="12" cy="12" r="2"/></svg>`;
        case "x": return `<svg ${s}><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>`;
        case "check": return `<svg ${s}><polyline points="20 6 9 17 4 12"/></svg>`;
        case "upload": return `<svg ${s}><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="17 8 12 3 7 8"/><line x1="12" y1="3" x2="12" y2="15"/></svg>`;
        case "download": return `<svg ${s}><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/></svg>`;
        case "cloud": return `<svg ${s}><path d="M17.5 19H9a7 7 0 1 1 6.71-9h1.79a4.5 4.5 0 1 1 0 9Z"/></svg>`;
        case "file": return `<svg ${s}><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/></svg>`;
        case "phone": return `<svg ${s}><path d="M22 16.92v3a2 2 0 0 1-2.18 2 19.79 19.79 0 0 1-8.63-3.07 19.5 19.5 0 0 1-6-6 19.79 19.79 0 0 1-3.07-8.67A2 2 0 0 1 4.11 2h3a2 2 0 0 1 2 1.72 12.84 12.84 0 0 0 .7 2.81 2 2 0 0 1-.45 2.11L8.09 9.91a16 16 0 0 0 6 6l1.27-1.27a2 2 0 0 1 2.11-.45 12.84 12.84 0 0 0 2.81.7A2 2 0 0 1 22 16.92z"/></svg>`;
        case "nfc": return `<svg ${s}><path d="M6 8.32a7.43 7.43 0 0 1 0 7.36"/><path d="M9.46 6.21a11.76 11.76 0 0 1 0 11.58"/><path d="M12.91 4.1a15.91 15.91 0 0 1 .01 15.8"/><path d="M16.37 2a20.16 20.16 0 0 1 0 20"/></svg>`;
        case "calculator": return `<svg ${s}><rect x="4" y="2" width="16" height="20" rx="2"/><line x1="8" y1="6" x2="16" y2="6"/><line x1="16" y1="14" x2="16" y2="18"/><path d="M16 10h.01"/><path d="M12 10h.01"/><path d="M8 10h.01"/><path d="M12 14h.01"/><path d="M8 14h.01"/><path d="M12 18h.01"/><path d="M8 18h.01"/></svg>`;
        case "radio": return `<svg ${s}><path d="M4.9 19.1C1 15.2 1 8.8 4.9 4.9"/><path d="M7.8 16.2c-2.3-2.3-2.3-6.1 0-8.5"/><circle cx="12" cy="12" r="2"/><path d="M16.2 7.8c2.3 2.3 2.3 6.1 0 8.5"/><path d="M19.1 4.9C23 8.8 23 15.1 19.1 19"/></svg>`;
        case "sun-moon": return `<svg ${s}><path d="M12 8a2.83 2.83 0 0 0 4 4 4 4 0 1 1-4-4"/><path d="M12 2v2"/><path d="M12 20v2"/><path d="m4.9 4.9 1.4 1.4"/><path d="m17.7 17.7 1.4 1.4"/><path d="M2 12h2"/><path d="M20 12h2"/><path d="m6.3 17.7-1.4 1.4"/><path d="m19.1 4.9-1.4 1.4"/></svg>`;
        case "briefcase": return `<svg ${s}><rect x="2" y="7" width="20" height="14" rx="2" ry="2"/><path d="M16 21V5a2 2 0 0 0-2-2h-4a2 2 0 0 0-2 2v16"/></svg>`;
        case "camera": return `<svg ${s}><path d="M23 19a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h4l2-3h6l2 3h4a2 2 0 0 1 2 2z"/><circle cx="12" cy="13" r="4"/></svg>`;
        case "alert": return `<svg ${s}><path d="m21.73 18-8-14a2 2 0 0 0-3.48 0l-8 14A2 2 0 0 0 4 21h16a2 2 0 0 0 1.73-3Z"/><line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/></svg>`;
        case "flip": return `<svg ${s}><path d="M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8"/><path d="M3 3v5h5"/></svg>`;
        default: return `<svg ${s}><circle cx="12" cy="12" r="9"/></svg>`;
      }
    }

    export function renderBankCardVisual(slot, opts = {}) {
      const sNorm = normalizeCardSlot(slot) || "CLASSIC";
      const isAr = S.primary.language === "ar";
      const isStealth = Boolean(S.primary.stealthMode);
      const summary = computeFinancialSummary();

      if (sNorm === "THIRD" && !S.primary.thirdCardEnabled) {
        return `
          <div class="bank-card-3d card-add-third ${opts.compact ? "compact" : ""}" data-action="setup-third-card" role="button" tabindex="0" data-card-slot="THIRD">
            <div class="bank-card-glare"></div>
            <div style="position:relative;z-index:2;padding:22px;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:10px;width:100%;">
              <div class="card-add-third-plus">${svgIcon("plus", 26)}</div>
              <div style="font-family:var(--font-display);font-size:16.5px;font-weight:800;color:#FFFFFF;">${tr("Add Official Third Card", "إضافة بطاقة ثالثة رسمية")}</div>
              <div style="font-size:12px;color:rgba(255,255,255,0.74);max-width:92%;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${tr("Tap to setup Binance, RedotPay, Bybit or Visa", "اضغط لاختيار بينانس أو ريدوت باي أو بايبت أو فيزا")}</div>
            </div>
          </div>
        `;
      }

      const m = getCardMeta(sNorm);
      const isFlipped = S.flippedCardSlot === sNorm;
      const showSec = Boolean(S.revealedCardSecrets[sNorm]);
      const bgStyle = `background:linear-gradient(135deg, ${m.grad.join(", ")});--card-border:${hexWithAlpha(m.accent, 0.65)};--card-glow:${hexWithAlpha((m.bank?.glow || m.prov?.glow || m.accent), 0.45)};`;
      const uidSuffix = `${sNorm}_${opts.compact ? "c" : "f"}`;

      if (isFlipped) {
        return `
          <div class="bank-card-3d ${opts.compact ? "compact" : ""}" style="${bgStyle}" data-card-slot="${sNorm}">
            <div class="bank-card-glare"></div>
            <div class="bank-card-inner" style="padding:14px 18px;justify-content:space-between;">
              <div style="height:34px;background:rgba(4,7,16,0.82);margin:-2px -18px 0;border-top:1px solid rgba(255,255,255,0.16);border-bottom:1px solid rgba(255,255,255,0.08);"></div>
              <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;background:rgba(255,255,255,0.14);backdrop-filter:blur(10px);padding:10px 14px;border-radius:13px;border:1px solid rgba(255,255,255,0.24);">
                <div>
                  <div style="font-size:9px;letter-spacing:.1em;color:rgba(255,255,255,0.75);font-weight:700;">CVV / CVC</div>
                  <div class="mono" style="font-size:17px;font-weight:800;color:#fff;margin-top:2px;">${showSec ? esc(m.cvc) : "•••"}</div>
                </div>
                <div style="display:flex;align-items:center;gap:6px;">
                  <button class="btn btn-sm btn-glass" data-action="toggle-card-secret" data-slot="${sNorm}">${svgIcon(showSec ? "eye-off" : "eye", 14)} ${showSec ? tr("Hide", "إخفاء") : tr("Reveal", "إظهار")}</button>
                  <button class="btn btn-sm btn-glass" data-action="copy-card-cvc" data-slot="${sNorm}">${svgIcon("copy", 14)} ${tr("Copy", "نسخ")}</button>
                </div>
              </div>
              <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;">
                <span class="mono" style="font-size:11px;color:rgba(255,255,255,0.78);">${esc(m.short)} • ${esc(m.holder).toUpperCase()}</span>
                <button class="btn btn-sm btn-glass" data-action="flip-card" data-slot="${sNorm}">${svgIcon("flip", 14)} ${tr("Front", "الوجه")}</button>
              </div>
            </div>
          </div>
        `;
      }

      if (sNorm === "CLASSIC") {
        const bank = m.bank;
        const isEdahabia = bank.motif === "zellige";
        const isMcaFan = bank.motif === "mca";
        const hasSmsBal = Number(S.smsSync.latestSmsBalanceUpdatedAt || 0) > 0 || Number(S.smsSync.latestSmsBalanceAmount ?? -1) >= 0;
        const hubCardBal = hasSmsBal ? Number(S.smsSync.latestSmsBalanceAmount) : summary.availableLiquidity;
        const balNeg = !isStealth && hasSmsBal && hubCardBal < 0;
        const rawDigits = String(S.secrets.classicCardNumber || "");
        const displayNum = formatCardDigitsOfficial(showSec ? rawDigits : (rawDigits || bank.prefix), isStealth || (!showSec && rawDigits.length > 0), bank.prefix);
        const expText = (m.expiry || "11/29").replace("/", " / ");
        const cvcText = (isStealth || !showSec || !S.secrets.classicCardCvc) ? "•••" : S.secrets.classicCardCvc;

        if (isMcaFan) {
          return `
            <div class="bank-card-3d ${opts.compact ? "compact" : ""}" style="${bgStyle}" data-card-slot="CLASSIC">
              ${buildMcaFanSvg(uidSuffix)}
              <div class="bank-card-glare"></div>
              <div class="bank-card-inner" style="position:relative;padding:14px 18px;">
                <div style="display:flex;align-items:flex-start;justify-content:space-between;position:relative;z-index:2;">
                  <div style="color:#F2DF89;font-size:20px;font-weight:900;letter-spacing:1.4px;text-shadow:0.8px 1.4px 3px rgba(2,52,29,0.72);">FAN</div>
                  <div style="position:absolute;left:51.5%;top:-4px;transform:translateX(-10%);pointer-events:none;">${buildMcaShieldCrestSvg(uidSuffix)}</div>
                  ${officialAlgeriePosteLogoHtml(false, "#FFF8E6", "#FFEAB3")}
                </div>
                <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;position:relative;z-index:2;margin:6px 0;">
                  <div style="display:flex;align-items:center;gap:10px;">
                    ${officialEmvChipHtml(false)}
                    <div style="display:flex;flex-direction:column;align-items:center;line-height:1.15;text-shadow:0.8px 1.4px 2.5px rgba(1,56,32,0.72);">
                      <span style="color:#F2DF89;font-size:15.5px;font-weight:800;">العميـد</span>
                      <span style="color:#E4C662;font-size:10.5px;font-weight:800;">مولودية الجزائر</span>
                    </div>
                  </div>
                  <div class="official-bal-pill" style="background:rgba(4,34,20,0.62);border:0.9px solid rgba(242,223,137,0.62);">
                    <span style="color:#F2DF89;font-size:8px;font-weight:600;line-height:1.1;">${isAr ? "الرصيد" : "Balance"}</span>
                    <span class="tabular-nums" style="color:${balNeg ? "#FDA4AF" : "#FFFFFF"};font-size:11.5px;font-weight:800;line-height:1.2;">${isStealth ? "••••••" : esc(fmtDzd(hubCardBal))}</span>
                  </div>
                </div>
                <div style="display:flex;flex-direction:column;gap:8px;position:relative;z-index:2;">
                  <div class="mono" style="color:#F2DF89;font-size:15px;font-weight:700;letter-spacing:1.1px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;text-shadow:1px 1.5px 2.5px rgba(2,49,26,0.85);">${esc(displayNum)}</div>
                  <div style="display:flex;align-items:flex-end;justify-content:space-between;gap:8px;">
                    <div style="color:#F2DF89;font-size:12px;font-weight:800;letter-spacing:0.9px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;flex:1;text-shadow:0.5px 1px 1.8px rgba(2,49,26,0.78);">${esc(m.holder.toUpperCase())}</div>
                    <div style="display:flex;align-items:flex-end;gap:14px;padding-right:36px;flex-shrink:0;">
                      <div style="text-align:center;">
                        <div style="color:#E7CE78;font-size:7px;font-weight:700;letter-spacing:0.5px;">EXP DATE</div>
                        <div class="mono" style="color:#F2DF89;font-size:11px;font-weight:700;">${isStealth ? "•• / ••" : esc(expText)}</div>
                      </div>
                      <div style="text-align:center;">
                        <div style="color:#E7CE78;font-size:7px;font-weight:700;letter-spacing:0.5px;">CVC</div>
                        <div class="mono" style="color:#F2DF89;font-size:11px;font-weight:700;">${esc(cvcText)}</div>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          `;
        }

        const artSvg = isEdahabia ? buildEdahabiaZelligeSvg(uidSuffix) : buildBankMotifSvg(bank);
        return `
          <div class="bank-card-3d ${opts.compact ? "compact" : ""}" style="${bgStyle}" data-card-slot="CLASSIC">
            ${artSvg}
            <div class="bank-card-glare"></div>
            <div class="bank-card-inner" style="padding:14px ${isEdahabia ? "52px" : "18px"} 14px 18px;">
              <div style="display:flex;align-items:flex-start;justify-content:space-between;gap:10px;">
                <div style="min-width:0;">
                  <div style="color:${bank.secondary};font-size:${isEdahabia ? "11px" : "10px"};font-weight:700;line-height:1.15;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${esc(isEdahabia ? "الذهبية" : bank.nameAr)}</div>
                  <div style="color:#FFFFFF;font-size:${isEdahabia ? "19.5px" : "17.5px"};font-weight:800;letter-spacing:${isAr ? "0" : "1.4px"};line-height:1.15;text-shadow:0 1.5px 3px rgba(15,23,42,0.45);">${esc(m.badge)}</div>
                </div>
                ${isEdahabia ? officialAlgeriePosteLogoHtml(isAr) : officialCibBadgeHtml(bank, isAr)}
              </div>

              <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;">
                <div style="display:flex;align-items:center;gap:8px;">
                  ${officialEmvChipHtml(false)}
                  ${officialContactlessSvg(hexWithAlpha(bank.secondary, 0.88))}
                </div>
                <div class="official-bal-pill" style="background:rgba(9,13,22,0.56);border:0.9px solid ${hexWithAlpha(bank.accent, 0.5)};">
                  <span style="color:${bank.secondary};font-size:8.5px;font-weight:600;line-height:1.15;">${isAr ? "الرصيد" : "Balance"}</span>
                  <span class="tabular-nums" style="color:${balNeg ? "#FDA4AF" : "#FFFFFF"};font-size:12.5px;font-weight:800;line-height:1.25;">${isStealth ? "••••••" : esc(fmtDzd(hubCardBal))}</span>
                </div>
              </div>

              <div class="mono" style="color:#FFFFFF;font-size:15px;font-weight:700;letter-spacing:1.1px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;text-shadow:1px 1.5px 2px rgba(10,27,77,0.85);">${esc(displayNum)}</div>

              <div style="display:flex;align-items:flex-end;justify-content:space-between;gap:8px;">
                <div style="color:#FFFFFF;font-size:12px;font-weight:800;letter-spacing:0.9px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;flex:1;text-shadow:0.5px 1px 1.5px rgba(10,27,77,0.7);">${esc(m.holder.toUpperCase())}</div>
                <div style="display:flex;align-items:flex-end;gap:14px;padding-right:${isEdahabia ? "8px" : "18px"};flex-shrink:0;">
                  <div style="text-align:center;">
                    <div style="color:#BAE6FD;font-size:${isAr ? "8px" : "7px"};font-weight:700;letter-spacing:${isAr ? "0" : "0.5px"};">${isAr ? "تاريخ الانتهاء" : "EXP DATE"}</div>
                    <div class="mono" style="color:#FFFFFF;font-size:11px;font-weight:700;">${isStealth ? "•• / ••" : esc(expText)}</div>
                  </div>
                  <div style="text-align:center;">
                    <div style="color:#BAE6FD;font-size:${isAr ? "8px" : "7px"};font-weight:700;letter-spacing:${isAr ? "0" : "0.5px"};">CVC</div>
                    <div class="mono" style="color:#FFFFFF;font-size:11px;font-weight:700;">${esc(cvcText)}</div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        `;
      }

      // Official VISA / THIRD Card Face (DEFAULT, REDOTPAY, BYBIT, BINANCE)
      const provNorm = m.prov.id;
      const secondaryColor = provNorm === "REDOTPAY" ? "#FECDD3" : (provNorm === "BYBIT" ? "#9CA3AF" : (provNorm === "BINANCE" ? "rgba(253,230,138,0.85)" : "#94A3B8"));
      const waveTint = provNorm === "REDOTPAY" ? "rgba(255,255,255,0.85)" : (provNorm === "BYBIT" ? "#F7A600" : (provNorm === "BINANCE" ? "#F0B90B" : "#94A3B8"));
      const rawVDigits = sNorm === "VISA" ? String(S.secrets.visaCardNumber || "") : String(S.secrets.thirdCardNumber || "");
      const defVPrefix = provNorm === "BYBIT" ? "5316  ••••  ••••  8890" : (provNorm === "BINANCE" ? "4895  ••••  ••••  2026" : "4152  ••••  ••••  3120");
      const vDisplayNum = formatCardDigitsOfficial(showSec ? rawVDigits : (rawVDigits || defVPrefix), isStealth || (!showSec && rawVDigits.length > 0), defVPrefix);
      const rawVCvc = sNorm === "VISA" ? S.secrets.visaCardCvc : S.secrets.thirdCardCvc;
      const vCvcText = (isStealth || !showSec || !rawVCvc) ? "•••" : rawVCvc;
      const usdStr = "$" + Number(m.balance || 0).toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 });

      let headerLeftHtml = "";
      if (provNorm === "REDOTPAY") {
        headerLeftHtml = `
          <div>
            <div style="display:flex;align-items:center;gap:7px;">
              <span style="width:20px;height:20px;border-radius:50%;background:#FFFFFF;display:inline-flex;align-items:center;justify-content:center;flex-shrink:0;">
                <span style="width:9px;height:9px;border-radius:50%;background:#E11D48;"></span>
              </span>
              <span style="color:#FFFFFF;font-size:15.5px;font-weight:900;letter-spacing:${isAr ? "0" : "0.3px"};">${isAr ? "ريدوت باي" : "RedotPay"}</span>
            </div>
            <div style="color:${secondaryColor};font-size:8px;font-weight:700;letter-spacing:${isAr ? "0" : "0.8px"};margin-top:2px;">${isAr ? "بطاقة فيزا للعملات الرقمية" : "CRYPTO VISA CARD"}</div>
          </div>
        `;
      } else if (provNorm === "BYBIT") {
        headerLeftHtml = `
          <div>
            <div style="font-size:17.5px;font-weight:900;letter-spacing:${isAr ? "0" : "1.6px"};">
              ${isAr ? `<span style="color:#F7A600;">بايبت</span>` : `<span style="color:#FFFFFF;">BYB</span><span style="color:#F7A600;">I</span><span style="color:#FFFFFF;">T</span>`}
            </div>
            <div style="color:rgba(247,166,0,0.88);font-size:7.8px;font-weight:700;letter-spacing:${isAr ? "0" : "0.7px"};margin-top:2px;">${isAr ? "بطاقة بايبت • خصم رقمي" : "BYBIT CARD • CRYPTO DEBIT"}</div>
          </div>
        `;
      } else if (provNorm === "BINANCE") {
        headerLeftHtml = `
          <div>
            <div style="display:flex;align-items:center;gap:6px;">
              <svg width="18" height="18" viewBox="0 0 18 18" aria-hidden="true">
                <polygon points="9,1 17,9 9,17 1,9" fill="none" stroke="#FCD535" stroke-width="1.6"/>
                <polygon points="9,5.6 12.4,9 9,12.4 5.6,9" fill="#F0B90B"/>
              </svg>
              <span style="color:#F0B90B;font-size:16px;font-weight:900;letter-spacing:${isAr ? "0" : "1.6px"};">${isAr ? "بينانس" : "BINANCE"}</span>
            </div>
            <div style="color:rgba(252,213,53,0.82);font-size:7.8px;font-weight:700;letter-spacing:${isAr ? "0" : "0.7px"};margin-top:2px;">${isAr ? "بطاقة بينانس • فيزا رقمية" : "BINANCE CARD • CRYPTO VISA"}</div>
          </div>
        `;
      } else {
        headerLeftHtml = `
          <div>
            <div style="display:flex;align-items:center;gap:6px;">
              <span style="width:20px;height:20px;border-radius:6px;background:var(--accent-gradient);display:inline-flex;align-items:center;justify-content:center;color:#fff;">${svgIcon("shield", 12)}</span>
              <span style="color:#FFFFFF;font-size:13px;font-weight:800;letter-spacing:0.4px;">Vaultix</span>
            </div>
            <div style="color:${secondaryColor};font-size:8px;font-weight:700;letter-spacing:${isAr ? "0" : "0.8px"};margin-top:2px;">${isAr ? "بطاقة خصم متميزة" : "PREMIER DEBIT"}</div>
          </div>
        `;
      }

      const headerRightHtml = provNorm === "BYBIT"
        ? `<div style="position:relative;width:34px;height:20px;flex-shrink:0;"><span style="position:absolute;left:0;top:0;width:20px;height:20px;border-radius:50%;background:#EB001B;"></span><span style="position:absolute;left:13px;top:0;width:20px;height:20px;border-radius:50%;background:rgba(247,158,27,0.9);"></span></div>`
        : `<div style="color:${provNorm === "BINANCE" ? "#FCD535" : "#FFFFFF"};font-size:${isAr ? "20px" : "23px"};font-weight:900;font-style:${isAr ? "normal" : "italic"};letter-spacing:${isAr ? "0" : "1px"};line-height:1;">${isAr ? "فيزا" : "VISA"}</div>`;

      const pillBg = provNorm === "REDOTPAY" ? "rgba(255,255,255,0.16)" : (provNorm === "BYBIT" ? "rgba(247,166,0,0.16)" : (provNorm === "BINANCE" ? "rgba(240,185,11,0.16)" : "rgba(2,132,199,0.25)"));
      const pillBorder = provNorm === "REDOTPAY" ? "rgba(255,255,255,0.45)" : (provNorm === "BYBIT" ? "rgba(247,166,0,0.55)" : (provNorm === "BINANCE" ? "rgba(240,185,11,0.6)" : "rgba(56,189,248,0.5)"));
      const pillColor = provNorm === "REDOTPAY" ? "#FFFFFF" : (provNorm === "BYBIT" ? "#F7A600" : (provNorm === "BINANCE" ? "#F0B90B" : "#38BDF8"));

      let pillText = "";
      if (provNorm === "REDOTPAY") {
        pillText = isStealth ? "RedotPay • ••••" : (isAr ? `ريدوت باي • ${usdStr}` : `RedotPay • ${usdStr}`);
      } else if (provNorm === "BYBIT") {
        pillText = isStealth ? "Bybit • ••••" : (isAr ? `بايبت • ${usdStr}` : `Bybit • ${usdStr}`);
      } else if (provNorm === "BINANCE") {
        const cnt = summary.crypto.items.length;
        const binUsd = "$" + Number(summary.crypto.totalUsd || 0).toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
        if (isStealth) pillText = isAr ? "بينانس • ••••" : "Binance • $ ••••";
        else if (cnt > 0) pillText = isAr ? `${binUsd} • ${cnt} عملات` : `${binUsd} • ${cnt} Crypto`;
        else pillText = isAr ? "محفظة العملات الرقمية" : "Crypto Wallet";
      } else {
        pillText = isStealth ? "Visa • ••••" : (isAr ? `فيزا • ${usdStr}` : `Visa • ${usdStr}`);
      }

      return `
        <div class="bank-card-3d ${opts.compact ? "compact" : ""}" style="${bgStyle}" data-card-slot="${sNorm}">
          ${buildVisaMotifSvg(provNorm, uidSuffix)}
          <div class="bank-card-glare"></div>
          <div class="bank-card-inner" style="padding:14px 18px;">
            <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;">
              ${headerLeftHtml}
              ${headerRightHtml}
            </div>

            <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;">
              <div style="display:flex;align-items:center;gap:10px;">
                ${officialEmvChipHtml(!(provNorm === "BYBIT" || provNorm === "BINANCE"))}
                ${officialContactlessSvg(waveTint)}
              </div>
              <div style="display:inline-flex;align-items:center;gap:5px;padding:4px 10px;border-radius:10px;background:${pillBg};border:1px solid ${pillBorder};color:${pillColor};font-size:10px;font-weight:700;backdrop-filter:blur(6px);">
                ${provNorm === "DEFAULT" ? svgIcon("lock", 11) : ""}
                <span class="tabular-nums">${esc(pillText)}</span>
              </div>
            </div>

            <div class="mono" style="color:#FFFFFF;font-size:15.5px;font-weight:700;letter-spacing:1.8px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${esc(vDisplayNum)}</div>

            <div style="display:flex;align-items:flex-end;justify-content:space-between;gap:10px;">
              <div style="min-width:0;flex:1;">
                <div style="color:${secondaryColor};font-size:${isAr ? "8px" : "7.5px"};font-weight:700;letter-spacing:${isAr ? "0" : "0.4px"};">${isAr ? "صاحب البطاقة" : "CARDHOLDER"}</div>
                <div style="color:#FFFFFF;font-size:12px;font-weight:800;letter-spacing:1px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${esc(m.holder.toUpperCase())}</div>
              </div>
              <div style="display:flex;align-items:flex-end;gap:14px;flex-shrink:0;">
                <div style="text-align:right;">
                  <div style="color:${secondaryColor};font-size:${isAr ? "8px" : "7.5px"};font-weight:700;">${isAr ? "تاريخ الانتهاء" : "VALID THRU"}</div>
                  <div class="mono" style="color:#FFFFFF;font-size:11px;font-weight:800;">${isStealth ? "••/••" : esc(m.expiry || "08/28")}</div>
                </div>
                <div style="text-align:right;">
                  <div style="color:${secondaryColor};font-size:${isAr ? "8px" : "7.5px"};font-weight:700;letter-spacing:${isAr ? "0" : "0.5px"};">CVC</div>
                  <div class="mono" style="color:#FFFFFF;font-size:11px;font-weight:800;">${esc(vCvcText)}</div>
                </div>
              </div>
            </div>
          </div>
        </div>
      `;
    }

