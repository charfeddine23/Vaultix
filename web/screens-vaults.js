import { svgIcon } from "./card-visuals.js";
import { GOLD_KARATS, SQUARE_CURRENCIES, VAULT_APP_PRESETS, WILAYAS_DZ } from "./catalogs.js";
import { TROY_OUNCE_IN_GRAMS, USED_GOLD_MELT_FACTOR } from "./firebase.js";
import { analyzePasswordStrength, avatarImageSrc, clamp, esc, fmtDateTime, fmtDzd, fmtNum, formatRipGrouped, maskStealth, tr } from "./helpers.js";
import { renderSmsBalanceLogSectionHtml } from "./screens-settings.js";
import { S } from "./state.js";
import { hexWithAlpha } from "./theme-engine.js";

    // ------------------------------------------------------------------
    // 13. SCREEN RENDERERS (VAULTS, SQUARE, SMS, ALL 8 SETTINGS)
    // ------------------------------------------------------------------
    export function renderKeysListHtml() {
      const counts = {};
      S.vaultKeys.forEach((k) => { if (k.secretValue) counts[k.secretValue] = (counts[k.secretValue] || 0) + 1; });
      const q = (S.keySearch || "").trim().toLowerCase();
      const filtered = S.vaultKeys
        .filter((k) => S.keyCatFilter === "ALL" || k.category === S.keyCatFilter)
        .filter((k) => !q || `${k.label} ${k.username} ${k.note}`.toLowerCase().includes(q))
        .sort((a, b) => (b.isPinned ? 1 : 0) - (a.isPinned ? 1 : 0) || Number(b.createdAt || 0) - Number(a.createdAt || 0));
      return filtered.length ? filtered.map((k) => {
        const preset = VAULT_APP_PRESETS.find((p) => p.id === k.appPresetId) || VAULT_APP_PRESETS[VAULT_APP_PRESETS.length - 1];
        const dupCount = counts[k.secretValue] || 1;
        const str = analyzePasswordStrength(k.secretValue, k.username, k.label, dupCount);
        const strColor = str.level === "STRONG" ? "var(--success)" : str.level === "GOOD" ? "#38BDF8" : str.level === "FAIR" ? "var(--warning)" : "var(--error)";
        const revealed = Boolean(S.revealedKeyIds[k.id]);
        return `
          <div class="glass-card col-gap" style="gap:12px;transition:transform .18s ease;" data-longpress-pin="key" data-id="${esc(k.id)}" title="${esc(tr("Long press to pin/unpin", "اضغط مطولاً للتثبيت أو إلغاء التثبيت"))}">
            <div class="row-between">
              <div style="display:flex;align-items:center;gap:12px;min-width:0;">
                <div style="width:44px;height:44px;border-radius:14px;background:linear-gradient(135deg,${preset.c1},${preset.c2});color:#fff;display:grid;place-items:center;font-family:var(--font-display);font-weight:800;font-size:13px;flex-shrink:0;box-shadow:0 8px 20px ${hexWithAlpha(preset.c1, 0.35)};">${esc(preset.mono)}</div>
                <div style="min-width:0;">
                  <div style="font-weight:800;font-size:15px;display:flex;align-items:center;gap:6px;">
                    <span>${esc(k.label || tr(preset.en, preset.ar))}</span>
                    ${k.isPinned ? `<span class="badge badge-primary" style="display:inline-flex;align-items:center;gap:4px;">${svgIcon("pin", 11)} ${tr("Pinned", "مثبت")}</span>` : ""}
                  </div>
                  <div style="font-size:12px;color:var(--text-muted);margin-top:2px;">${esc(k.username || "—")} • <span style="color:${strColor};font-weight:700;">${str.level} (${str.score}%)</span></div>
                </div>
              </div>
              <div class="row-wrap" style="gap:6px;">
                <button class="icon-btn" style="width:34px;height:34px;border-radius:10px;" data-action="open-modal" data-modal="key" data-id="${esc(k.id)}" title="${esc(tr("Edit", "تعديل"))}">${svgIcon("edit", 15)}</button>
                <button class="icon-btn" style="width:34px;height:34px;border-radius:10px;color:var(--error);" data-action="delete-key" data-id="${esc(k.id)}" title="${esc(tr("Delete", "حذف"))}">${svgIcon("trash", 15)}</button>
              </div>
            </div>
            <div style="height:4px;border-radius:999px;background:var(--glass-surface);overflow:hidden;">
              <div style="height:100%;width:${clamp(str.score, 8, 100)}%;background:${strColor};border-radius:999px;"></div>
            </div>
            <div class="row-between" style="padding:10px 14px;border-radius:13px;background:var(--glass-surface);border:1px solid var(--border-subtle);">
              <span class="mono" style="font-size:13.5px;font-weight:700;word-break:break-all;">${revealed ? esc(k.secretValue) : "••••••••••••"}</span>
              <div class="row-wrap" style="flex-shrink:0;gap:6px;">
                <button class="btn btn-sm" data-action="toggle-reveal-key" data-id="${esc(k.id)}">${svgIcon(revealed ? "eye-off" : "eye", 14)} ${revealed ? tr("Hide", "إخفاء") : tr("Show", "عرض")}</button>
                <button class="btn btn-sm btn-primary" data-action="copy-key-secret" data-id="${esc(k.id)}">${svgIcon("copy", 14)} ${tr("Copy", "نسخ")}</button>
              </div>
            </div>
            ${k.note ? `<div style="font-size:12px;color:var(--text-secondary);">${esc(k.note)}</div>` : ""}
          </div>
        `;
      }).join("") : `
        <div class="glass-card" style="text-align:center;padding:34px;color:var(--text-muted);display:flex;flex-direction:column;align-items:center;gap:10px;">
          <div class="kpi-ic" style="width:46px;height:46px;border-radius:15px;background:var(--glass-surface);color:var(--primary);">${svgIcon("key", 22)}</div>
          <div>${tr("No keys saved yet. Tap + to add one.", "لا توجد مفاتيح محفوظة بعد.")}</div>
        </div>
      `;
    }

    export function renderKeysScreen() {
      return `
        <div class="col-gap">
          <div class="hero-card row-between">
            <div>
              <div style="font-size:11px;opacity:.88;font-weight:800;letter-spacing:.08em;">${tr("AES-256-GCM CREDENTIAL VAULT", "خزينة المفاتيح المشفرة")}</div>
              <div style="font-family:var(--font-display);font-size:24px;font-weight:800;margin-top:4px;">${tr("Keys Vault", "خزينة المفاتيح")}</div>
              <div style="font-size:12px;opacity:.86;margin-top:4px;">${S.vaultKeys.length} ${tr("entries encrypted with AES-256-GCM", "حسابات مشفرة بـ AES-256-GCM")}</div>
            </div>
          </div>

          <div class="glass-card col-gap" style="gap:10px;">
            <input id="keySearchInput" type="search" placeholder="${esc(tr("Search app, email or username...", "ابحث بالاسم أو البريد..."))}" value="${esc(S.keySearch || "")}" style="width:100%;" />
            <div class="row-wrap">
              ${["ALL", "APP", "BANK", "EMAIL", "PIN"].map((c) => `
                <button class="btn btn-sm ${S.keyCatFilter === c ? "btn-primary" : ""}" data-action="key-cat" data-cat="${c}">${c}</button>
              `).join("")}
            </div>
          </div>

          <div id="keysListHost" class="col-gap">
            ${renderKeysListHtml()}
          </div>
        </div>
      `;
    }

    export function renderCcpsListHtml() {
      const q = (S.ccpSearch || "").trim().toLowerCase();
      const filtered = S.ccpAccounts
        .filter((c) => !q || `${c.firstName} ${c.lastName} ${c.holderName} ${c.ccpNumber} ${c.ripFull} ${c.agencyNote}`.toLowerCase().includes(q))
        .sort((a, b) => (b.isPinned ? 1 : 0) - (a.isPinned ? 1 : 0) || Number(b.createdAt || 0) - Number(a.createdAt || 0));
      return filtered.length ? filtered.map((c) => {
        const name = [c.firstName, c.lastName].filter(Boolean).join(" ") || c.holderName || tr("Postal Holder", "صاحب الحساب");
        const ripText = formatRipGrouped(c.ripFull || "");
        return `
          <div class="glass-card col-gap" style="gap:12px;transition:transform .18s ease;" data-longpress-pin="ccp" data-id="${esc(c.id)}" title="${esc(tr("Long press to pin/unpin", "اضغط مطولاً للتثبيت أو إلغاء التثبيت"))}">
            <div class="row-between">
              <div style="display:flex;align-items:center;gap:12px;">
                <div class="kpi-ic" style="width:42px;height:42px;border-radius:13px;background:color-mix(in srgb,var(--cyan) 16%,transparent);color:var(--cyan);">${svgIcon("mail", 18)}</div>
                <div>
                  <div style="font-weight:800;font-size:15.5px;display:flex;align-items:center;gap:6px;">
                    <span>${esc(name)}</span>
                    ${c.isPinned ? `<span class="badge badge-primary" style="display:inline-flex;align-items:center;gap:4px;">${svgIcon("pin", 11)} ${tr("Pinned", "مثبت")}</span>` : ""}
                  </div>
                  ${c.agencyNote ? `<div style="font-size:12px;color:var(--text-muted);margin-top:2px;">${esc(c.agencyNote)}</div>` : ""}
                </div>
              </div>
              <div class="row-wrap" style="gap:6px;">
                <button class="icon-btn" style="width:34px;height:34px;border-radius:10px;" data-action="open-modal" data-modal="ccp" data-id="${esc(c.id)}" title="${esc(tr("Edit", "تعديل"))}">${svgIcon("edit", 15)}</button>
                <button class="icon-btn" style="width:34px;height:34px;border-radius:10px;color:var(--error);" data-action="delete-ccp" data-id="${esc(c.id)}" title="${esc(tr("Delete", "حذف"))}">${svgIcon("trash", 15)}</button>
              </div>
            </div>
            <div class="grid-2">
              <div class="row-between" style="padding:10px 12px;border-radius:13px;background:var(--glass-surface);border:1px solid var(--border-subtle);">
                <div>
                  <div style="font-size:10.5px;color:var(--text-muted);font-weight:700;letter-spacing:.05em;">CCP • CLÉ</div>
                  <div class="mono" style="font-weight:800;font-size:14px;margin-top:2px;">${esc(c.ccpNumber || "—")} / ${esc(c.ccpKey || "--")}</div>
                </div>
                <button class="btn btn-sm" data-action="copy-text" data-val="${esc(`${c.ccpNumber} ${c.ccpKey}`.trim())}">${svgIcon("copy", 13)} ${tr("Copy", "نسخ")}</button>
              </div>
              <div class="row-between" style="padding:10px 12px;border-radius:13px;background:var(--glass-surface);border:1px solid var(--border-subtle);">
                <div style="min-width:0;">
                  <div style="font-size:10.5px;color:var(--text-muted);font-weight:700;letter-spacing:.05em;">RIP BARIDIMOB</div>
                  <div class="mono" style="font-weight:800;font-size:13px;word-break:break-all;margin-top:2px;">${esc(ripText || "—")}</div>
                </div>
                <button class="btn btn-sm btn-primary" data-action="copy-text" data-val="${esc(c.ripFull || "")}">${svgIcon("copy", 13)} ${tr("Copy", "نسخ")}</button>
              </div>
            </div>
            ${(c.contactName || c.contactPhone) ? `
              <div class="row-between" style="font-size:12px;color:var(--text-secondary);">
                <span style="display:inline-flex;align-items:center;gap:6px;">${svgIcon("phone", 13)} ${esc(c.contactName || "")} ${esc(c.contactPhone || "")}</span>
                ${c.contactPhone ? `<a href="tel:${esc(c.contactPhone)}" class="btn btn-sm">${svgIcon("phone", 13)} ${tr("Call", "اتصال")}</a>` : ""}
              </div>
            ` : ""}
          </div>
        `;
      }).join("") : `
        <div class="glass-card" style="text-align:center;padding:34px;color:var(--text-muted);display:flex;flex-direction:column;align-items:center;gap:10px;">
          <div class="kpi-ic" style="width:46px;height:46px;border-radius:15px;background:var(--glass-surface);color:var(--cyan);">${svgIcon("mail", 22)}</div>
          <div>${tr("No CCP accounts saved yet.", "لا توجد حسابات بريدية محفوظة بعد.")}</div>
        </div>
      `;
    }

    export function renderCcpsScreen() {
      return `
        <div class="col-gap">
          <div class="hero-card row-between">
            <div>
              <div style="font-size:11px;opacity:.88;font-weight:800;letter-spacing:.08em;">${tr("ALGERIE POSTE & BARIDIMOB VAULT", "خزينة الحسابات البريدية والـ RIP")}</div>
              <div style="font-family:var(--font-display);font-size:24px;font-weight:800;margin-top:4px;">${tr("CCP's Vault", "خزينة الحسابات البريدية")}</div>
              <div style="font-size:12px;opacity:.86;margin-top:4px;">${S.ccpAccounts.length} ${tr("Algerian Postal / RIP Accounts", "حسابات CCP / RIP")}</div>
            </div>
          </div>

          <div class="glass-card">
            <input id="ccpSearchInput" type="search" placeholder="${esc(tr("Search name, CCP, RIP or agency...", "ابحث بالاسم أو رقم CCP أو RIP..."))}" value="${esc(S.ccpSearch || "")}" style="width:100%;" />
          </div>

          <div id="ccpsListHost" class="col-gap">
            ${renderCcpsListHtml()}
          </div>
        </div>
      `;
    }

    export function renderSquareFxGridHtml() {
      const snap = S.squareSnapshot;
      const currencies = (snap && Array.isArray(snap.currencies) && snap.currencies.length) ? snap.currencies : SQUARE_CURRENCIES.map((c) => ({
        code: c.code, nameEn: c.en, nameAr: c.ar, flag: c.flag, symbol: c.symbol,
        bankRateDzd: c.defBank, parallelBuyDzd: c.defSell - 2, parallelSellDzd: c.defSell,
        change24hParallelPercent: 0
      }));
      const q = (S.squareSearch || "").trim().toLowerCase();
      const filteredFx = currencies
        .filter((c) => !q || `${c.code} ${c.nameEn} ${c.nameAr}`.toLowerCase().includes(q))
        .sort((a, b) => (S.squarePinnedIds.includes(b.code) ? 1 : 0) - (S.squarePinnedIds.includes(a.code) ? 1 : 0));
      return filteredFx.length ? filteredFx.map((c) => {
        const pinned = S.squarePinnedIds.includes(c.code);
        return `
          <div style="padding:14px;border-radius:16px;background:var(--glass-surface);border:1px solid var(--border-subtle);">
            <div class="row-between" style="margin-bottom:10px;">
              <div style="display:flex;align-items:center;gap:10px;">
                <span style="font-size:22px;line-height:1;">${c.flag}</span>
                <div>
                  <div style="font-weight:800;">${esc(c.code)} • ${esc(tr(c.nameEn, c.nameAr))}</div>
                  <div style="font-size:11px;color:var(--text-muted);">${tr("Bank", "السعر الرسمي")}: ${fmtNum(c.bankRateDzd)} DZD</div>
                </div>
              </div>
              <button class="icon-btn ${pinned ? "btn-primary" : ""}" style="width:32px;height:32px;border-radius:10px;" data-action="pin-square" data-id="${c.code}" title="${esc(tr("Pin Currency", "تثبيت"))}">${svgIcon("pin", 14)}</button>
            </div>
            <div class="row-between" style="background:var(--glass-card);padding:10px 12px;border-radius:12px;border:1px solid var(--border-subtle);">
              <div>
                <div style="font-size:10px;color:var(--text-muted);font-weight:700;letter-spacing:.05em;">${tr("SQUARE BUY", "شراء السكوار")}</div>
                <div class="tabular-nums" style="font-weight:800;color:var(--success);margin-top:2px;">${fmtNum(c.parallelBuyDzd)} DZD</div>
              </div>
              <div style="text-align:right;">
                <div style="font-size:10px;color:var(--text-muted);font-weight:700;letter-spacing:.05em;">${tr("SQUARE SELL", "بيع السكوار")}</div>
                <div class="tabular-nums" style="font-weight:800;color:var(--primary);margin-top:2px;">${fmtNum(c.parallelSellDzd)} DZD</div>
              </div>
            </div>
          </div>
        `;
      }).join("") : `<div style="grid-column:1/-1;text-align:center;padding:24px;color:var(--text-muted);">${tr("No matching currencies.", "لا توجد عملات مطابقة.")}</div>`;
    }

    export function renderSquareScreen() {
      const snap = S.squareSnapshot;
      const karatsRaw = snap ? (S.squareGoldUsed ? (snap.usedGoldKarats?.length ? snap.usedGoldKarats : snap.goldKarats) : snap.goldKarats) : [];
      const karats = karatsRaw && karatsRaw.length ? karatsRaw : GOLD_KARATS.map((g) => ({
        karat: g.k, purityLabel: g.purity, titleEn: S.squareGoldUsed ? g.usedEn : g.en, titleAr: S.squareGoldUsed ? g.usedAr : g.ar,
        pricePerGramUsd: Number((((2750 / TROY_OUNCE_IN_GRAMS) * (g.k / 24)) * (S.squareGoldUsed ? USED_GOLD_MELT_FACTOR : 1)).toFixed(2)),
        pricePerGramDzdParallel: Math.round(((2750 / TROY_OUNCE_IN_GRAMS) * (g.k / 24)) * (S.squareGoldUsed ? USED_GOLD_MELT_FACTOR : 1) * 243),
        pricePerGramDzdBank: Math.round(((2750 / TROY_OUNCE_IN_GRAMS) * (g.k / 24)) * (S.squareGoldUsed ? USED_GOLD_MELT_FACTOR : 1) * 134),
        isUsed: S.squareGoldUsed
      }));

      return `
        <div class="col-gap">
          <div class="hero-card col-gap" style="gap:10px;">
            <div class="row-between">
              <div>
                <div style="font-size:11px;opacity:.88;font-weight:800;letter-spacing:.08em;">${tr("SQUARE & GOLD LIVE MARKET", "سوق السكوار والذهب المباشر")}</div>
                <div class="tabular-nums" style="font-family:var(--font-display);font-size:25px;font-weight:800;margin-top:4px;">${tr("Gold Oz", "أوقية الذهب")}: $${fmtNum(snap?.goldOzUsd || 2750)} USD</div>
                <div style="font-size:11.5px;opacity:.86;margin-top:4px;">${tr("Updated", "آخر تحديث")}: ${snap?.updatedAtMillis ? fmtDateTime(snap.updatedAtMillis) : tr("Default Reference", "أسعار مرجعية")} • ${S.squareEnabledSourceIds.length} ${tr("Sources", "مصادر")}</div>
              </div>
              <div class="row-wrap">
                <button class="btn btn-sm btn-glass" data-action="open-modal" data-modal="squareCalc">${svgIcon("calculator", 14)} ${tr("Calculator", "الحاسبة")}</button>
                <button class="btn btn-sm btn-glass" data-action="open-modal" data-modal="squareSources">${svgIcon("radio", 14)} ${tr("Sources", "المصادر")}</button>
              </div>
            </div>
          </div>

          <div class="glass-card col-gap" style="gap:12px;">
            <div class="row-between">
              <div style="display:flex;align-items:center;gap:10px;">
                <div class="kpi-ic" style="width:36px;height:36px;border-radius:11px;background:color-mix(in srgb,var(--warning) 18%,transparent);color:var(--warning);">${svgIcon("landmark", 16)}</div>
                <div style="font-family:var(--font-display);font-weight:800;font-size:15.5px;">${tr("Gold Prices Per Gram", "أسعار الذهب للغرام")}</div>
              </div>
              <div class="seg-tabs">
                <button class="seg-tab ${!S.squareGoldUsed ? "active" : ""}" data-action="square-gold-type" data-used="0">${tr("New Jewelry", "جديد")}</button>
                <button class="seg-tab ${S.squareGoldUsed ? "active" : ""}" data-action="square-gold-type" data-used="1">${tr("Used / Scrap (95%)", "مستعمل (كاسر 95%)")}</button>
              </div>
            </div>
            <div class="grid-3">
              ${karats.map((g) => `
                <div class="tx-row" style="flex-direction:column;align-items:stretch;gap:4px;">
                  <div class="row-between">
                    <span style="font-weight:800;color:var(--warning);">${g.karat}K <span style="font-weight:600;opacity:0.8;">(${esc(g.purityLabel || "")})</span></span>
                    <span style="font-size:11px;color:var(--text-muted);">$${fmtNum(g.pricePerGramUsd)}</span>
                  </div>
                  <div style="font-size:11.5px;color:var(--text-secondary);">${esc(tr(g.titleEn, g.titleAr))}</div>
                  <div class="tabular-nums" style="font-weight:800;font-size:16px;margin-top:4px;">${fmtDzd(g.pricePerGramDzdParallel)}</div>
                  <div style="font-size:11px;color:var(--text-muted);">${tr("Bank", "البنك")}: ${fmtDzd(g.pricePerGramDzdBank)}</div>
                </div>
              `).join("")}
            </div>
          </div>

          <div class="glass-card col-gap" style="gap:12px;">
            <div class="row-between" style="gap:10px;">
              <div style="display:flex;align-items:center;gap:10px;">
                <div class="kpi-ic" style="width:36px;height:36px;border-radius:11px;background:color-mix(in srgb,var(--success) 16%,transparent);color:var(--success);">${svgIcon("repeat", 16)}</div>
                <div style="font-family:var(--font-display);font-weight:800;font-size:15.5px;">${tr("Square & Official FX Rates (10 Currencies)", "أسعار العملات في السكوار والبنك")}</div>
              </div>
              <input id="squareSearchInput" type="search" placeholder="${esc(tr("Filter EUR, USD...", "بحث عن عملة..."))}" value="${esc(S.squareSearch || "")}" style="max-width:210px;" />
            </div>
            <div id="squareFxHost" class="grid-2">
              ${renderSquareFxGridHtml()}
            </div>
          </div>
        </div>
      `;
    }

    export function renderBaridiMobSyncScreen() {
      const m = S.smsSync;
      const year = new Date().getFullYear();
      const yearStart = new Date(year, 0, 1).getTime();
      const yearTaxes = S.detectedTaxes.filter((t) => Number(t.detectedAtMillis || 0) >= yearStart);
      const totalYearTax = yearTaxes.reduce((a, t) => a + Number(t.taxAmount || 0), 0);
      const failedList = S.failedSms.filter((f) => !S.dismissedFailedIds.includes(f.id));

      return `
        <div class="col-gap">
          <div class="hero-card col-gap" style="gap:8px;">
            <div class="row-between">
              <div>
                <div style="font-size:11px;opacity:.88;font-weight:800;letter-spacing:.08em;">${tr("BARIDIMOB SMS INTELLIGENCE", "ذكاء رسائل بريدي موب")}</div>
                <div class="tabular-nums" style="font-family:var(--font-display);font-size:26px;font-weight:800;margin-top:4px;">
                  ${(Number(m.latestSmsBalanceUpdatedAt || 0) > 0 || Number(m.latestSmsBalanceAmount ?? -1) >= 0) ? maskStealth(esc(fmtDzd(m.latestSmsBalanceAmount))) : tr("Awaiting First SMS", "بانتظار أول إشعار SMS")}
                </div>
                <div style="font-size:11.5px;opacity:.86;margin-top:4px;">
                  ${m.latestSmsBalanceUpdatedAt ? fmtDateTime(m.latestSmsBalanceUpdatedAt) : tr("Synced automatically from your Android Vaultix app", "يتزامن آلياً من تطبيق أندرويد")}
                </div>
              </div>
              <label class="switch">
                <input type="checkbox" id="smsSyncEnabledToggle" ${m.baridiMobSmsSyncEnabled ? "checked" : ""} />
                <span class="slider-track"></span>
              </label>
            </div>
          </div>

          <div class="seg-tabs" style="overflow-x:auto;">
            <button class="seg-tab ${S.smsTab === 0 ? "active" : ""}" data-action="sms-tab" data-tab="0">${tr("Pending", "المعلقة")} (${S.pendingSms.length})</button>
            <button class="seg-tab ${S.smsTab === 1 ? "active" : ""}" data-action="sms-tab" data-tab="1">${tr("Caught Taxes", "الضرائب")} (${S.detectedTaxes.length})</button>
            <button class="seg-tab ${S.smsTab === 2 ? "active" : ""}" data-action="sms-tab" data-tab="2">${tr("Failed Ops", "الفاشلة")} (${failedList.length})</button>
            <button class="seg-tab ${S.smsTab === 3 ? "active" : ""}" data-action="sms-tab" data-tab="3">${tr("Archive", "الأرشيف")} (${S.archivedSms.length})</button>
          </div>

          ${S.smsTab === 0 ? `
            <div class="glass-card col-gap" style="gap:10px;">
              <div style="display:flex;align-items:center;gap:8px;font-weight:800;">
                <span class="kpi-ic" style="width:30px;height:30px;border-radius:9px;background:color-mix(in srgb,var(--primary) 16%,transparent);color:var(--primary);">${svgIcon("message-square", 15)}</span>
                <span>${tr("Manual SMS Analyzer & Simulator", "محلل رسائل بريدي موب اليدوي")}</span>
              </div>
              <div style="display:flex;gap:8px;flex-wrap:wrap;">
                <input id="smsTestInput" type="text" style="flex:1;min-width:220px;" placeholder="${esc(tr("Paste a BaridiMob / ALG Poste SMS here...", "ألصق نص رسالة بريدي موب هنا للاختبار والإضافة..."))}" value="${esc(S.smsTestInput || "")}" />
                <button class="btn btn-primary" data-action="analyze-sms-manual">${tr("Analyze & Queue", "تحليل وإضافة")}</button>
              </div>
            </div>
            <div class="col-gap">
              ${S.pendingSms.length ? S.pendingSms.map((s) => `
                <div class="glass-card col-gap" style="gap:10px;">
                  <div class="row-between">
                    <div>
                      <div style="font-weight:800;">${esc(tr(s.suggestedTitleEn || s.sender, s.suggestedTitleAr || s.sender))}</div>
                      <div style="font-size:11.5px;color:var(--text-muted);margin-top:2px;">${fmtDateTime(s.receivedAtMillis)} • <span class="badge badge-primary">${esc(s.suggestedCategory)}</span></div>
                    </div>
                    <div class="tabular-nums" style="font-size:17px;font-weight:800;color:${s.isExpense ? "var(--error)" : "var(--success)"};">
                      ${s.isExpense ? "-" : "+"}${fmtDzd(s.amount)}
                    </div>
                  </div>
                  <div style="font-size:12px;padding:10px 12px;border-radius:12px;background:var(--glass-surface);border:1px solid var(--border-subtle);color:var(--text-secondary);">${esc(s.rawBody)}</div>
                  <div class="row-wrap">
                    <button class="btn btn-sm btn-success" data-action="approve-sms" data-id="${esc(s.id)}">${svgIcon("check", 14)} ${tr("Approve & Record", "اعتماد وتسجيل")}</button>
                    <button class="btn btn-sm btn-danger" data-action="dismiss-sms" data-id="${esc(s.id)}">${svgIcon("x", 14)} ${tr("Dismiss", "تجاهل")}</button>
                  </div>
                </div>
              `).join("") : `<div class="glass-card" style="text-align:center;padding:28px;color:var(--text-muted);">${tr("No pending SMS suggestions.", "لا توجد إشعارات معلقة حالياً.")}</div>`}
            </div>
            ${renderSmsBalanceLogSectionHtml()}
          ` : S.smsTab === 1 ? `
            <div class="glass-card row-between">
              <div>
                <div class="kpi-label">${tr("ANNUAL TAXES & POSTE FEES", "ملخص الضرائب السنوي")} (1.1.${year})</div>
                <div class="tabular-nums" style="font-family:var(--font-display);font-size:24px;font-weight:800;color:var(--warning);margin-top:4px;">${maskStealth(esc(fmtDzd(totalYearTax)))}</div>
                <div style="font-size:12px;color:var(--text-muted);margin-top:2px;">${yearTaxes.length} ${tr("detected deductions this year", "اقتطاعات مرصودة هذا العام")}</div>
              </div>
              <div class="kpi-ic" style="width:44px;height:44px;border-radius:14px;background:color-mix(in srgb,var(--warning) 16%,transparent);color:var(--warning);">${svgIcon("file", 20)}</div>
            </div>
            <div class="col-gap">
              ${S.detectedTaxes.length ? S.detectedTaxes.map((t) => `
                <div class="glass-card row-between">
                  <div>
                    <div style="font-weight:800;">${esc(tr(t.titleEn || t.detectionKind, t.titleAr || t.detectionKind))}</div>
                    <div style="font-size:12px;color:var(--text-secondary);margin-top:2px;">${esc(tr(t.explanationEn || "", t.explanationAr || ""))}</div>
                    <div style="font-size:11px;color:var(--text-muted);margin-top:2px;">${fmtDateTime(t.detectedAtMillis)}</div>
                  </div>
                  <div class="tabular-nums" style="font-weight:800;color:var(--warning);">${fmtDzd(t.taxAmount)}</div>
                </div>
              `).join("") : `<div class="glass-card" style="text-align:center;padding:28px;color:var(--text-muted);">${tr("No caught tax anomalies detected.", "لا توجد اقتطاعات ضريبية مرصودة.")}</div>`}
            </div>
          ` : S.smsTab === 2 ? `
            <div class="col-gap">
              ${failedList.length ? failedList.map((f) => `
                <div class="glass-card col-gap" style="gap:10px;border-color:color-mix(in srgb,var(--warning) 45%,transparent);">
                  <div class="row-between">
                    <div style="font-weight:800;color:var(--warning);display:flex;align-items:center;gap:8px;">${svgIcon("alert", 16)} ${esc(tr(f.titleEn || "Failed Operation", f.titleAr || "عملية فاشلة مستردة"))} <span class="badge badge-warning">${f.confidencePercent || 99}%</span></div>
                    <span class="tabular-nums" style="font-weight:800;">${fmtDzd(f.debitAmount)}</span>
                  </div>
                  <div style="font-size:12px;color:var(--text-secondary);">${esc(tr(f.explanationEn || "", f.explanationAr || ""))}</div>
                  <button class="btn btn-sm" style="align-self:flex-start;" data-action="dismiss-failed-sms" data-id="${esc(f.id)}">${tr("Dismiss Alert", "إخفاء التنبيه")}</button>
                </div>
              `).join("") : `<div class="glass-card" style="text-align:center;padding:28px;color:var(--text-muted);">${tr("No failed or reversed SMS operations.", "لا توجد عمليات فاشلة أو مستردة.")}</div>`}
            </div>
          ` : `
            ${renderSmsArchiveSectionHtml()}
          `}
        </div>
      `;
    }

    function renderSmsArchiveSectionHtml() {
      const q = (S.smsArchiveSearch || "").trim().toLowerCase();
      const filtered = q
        ? S.archivedSms.filter((a) => `${a.senderPlain || ""} ${a.rawBodyPlain || ""} ${a.studyStatus || ""}`.toLowerCase().includes(q))
        : S.archivedSms;
      const shown = S.smsShowAllArchive ? filtered : filtered.slice(0, 50);
      return `
        <div class="glass-card row-between" style="gap:10px;flex-wrap:wrap;">
          <input id="smsArchiveSearchInput" type="search" placeholder="${esc(tr("Search archived SMS...", "ابحث في الأرشيف..."))}" value="${esc(S.smsArchiveSearch || "")}" style="flex:1;min-width:190px;" />
          ${filtered.length > 50 ? `
            <button class="btn btn-sm" data-action="toggle-sms-archive-all">${S.smsShowAllArchive ? tr("Show Recent 50", "أحدث 50 رسالة") : `${tr("Show All", "عرض الكل")} (${filtered.length})`}</button>
          ` : ""}
        </div>
        <div id="smsArchiveHost" class="col-gap">
          ${shown.length ? shown.map((a) => `
            <div class="glass-card col-gap" style="gap:8px;">
              <div class="row-between">
                <div style="font-weight:800;display:flex;align-items:center;gap:8px;">
                  <span style="color:var(--primary);display:inline-flex;">${svgIcon("lock", 14)}</span>
                  <span>${esc(a.senderPlain || "ALG Poste")}</span>
                  <span class="badge badge-primary">${esc(a.studyStatus || "ARCHIVED")}</span>
                </div>
                <span style="font-size:11px;color:var(--text-muted);">${fmtDateTime(a.receivedAtMillis)}</span>
              </div>
              <div style="font-size:12.5px;color:var(--text-secondary);">${esc(a.rawBodyPlain || "")}</div>
              ${a.extractedBalance != null ? `<div style="font-size:11.5px;color:var(--success);font-weight:700;">${tr("Extracted Balance", "الرصيد المستخرج")}: ${fmtDzd(a.extractedBalance)}</div>` : ""}
            </div>
          `).join("") : `<div class="glass-card" style="text-align:center;padding:28px;color:var(--text-muted);">${tr("Permanent encrypted archive is empty on cloud.", "الأرشيف المشفر فارغ حالياً.")}</div>`}
        </div>
      `;
    }

    export function renderSettingsAccount() {
      const wilaya = WILAYAS_DZ.find((w) => w.code === S.primary.localWilayaCode);
      const communes = wilaya ? wilaya.communes : [];
      const fullName = `${S.primary.firstName} ${S.primary.lastName}`.trim() || S.user?.displayName || tr("Vaultix Profile", "ملف Vaultix");
      return `
        <div class="col-gap">
          <div class="hero-card row-between">
            <div style="display:flex;align-items:center;gap:14px;min-width:0;">
              <div class="avatar-circle" style="width:60px;height:60px;font-size:21px;box-shadow:0 8px 22px rgba(0,0,0,.28);">
                ${S.secrets.avatarBase64 ? `<img src="${esc(avatarImageSrc(S.secrets.avatarBase64))}" alt="Avatar"/>` : esc((S.primary.firstName || "V").slice(0, 1).toUpperCase())}
              </div>
              <div style="min-width:0;">
                <div style="font-weight:900;font-size:18px;letter-spacing:-0.02em;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${esc(fullName)}</div>
                <div style="font-size:12.5px;opacity:.88;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${esc(S.user?.email || tr("Local Guest Mode", "وضع الضيف المحلي"))}</div>
                ${S.primary.localUsername ? `<div class="mono" style="font-size:11px;opacity:.78;margin-top:2px;">@${esc(S.primary.localUsername)}</div>` : ""}
              </div>
            </div>
            <label class="btn btn-sm" style="cursor:pointer;background:rgba(255,255,255,.16);border-color:rgba(255,255,255,.28);color:#fff;">
              ${svgIcon("camera", 15)} ${tr("Avatar", "صورة")}
              <input type="file" id="avatarFileInput" accept="image/*" style="display:none;" />
            </label>
          </div>

          <form id="profileForm" class="glass-card col-gap">
            <div class="row-between">
              <div style="display:flex;align-items:center;gap:10px;">
                <span class="kpi-ic" style="color:var(--primary);">${svgIcon("user", 17)}</span>
                <div>
                  <div style="font-weight:800;font-size:15px;">${tr("Personal Identity & Location", "المعلومات الشخصية والولاية")}</div>
                  <div style="font-size:11.5px;color:var(--text-muted);">${tr("69 Algerian Wilayas & Communes directory", "دليل 69 ولاية وبلدية جزائرية")}</div>
                </div>
              </div>
            </div>
            <div class="grid-2">
              <div class="field"><label>${tr("First Name", "الاسم")}</label><input id="profFirst" value="${esc(S.primary.firstName)}" /></div>
              <div class="field"><label>${tr("Last Name", "اللقب")}</label><input id="profLast" value="${esc(S.primary.lastName)}" /></div>
              <div class="field"><label>${tr("Username", "اسم المستخدم")}</label><input id="profUser" value="${esc(S.primary.localUsername)}" /></div>
              <div class="field">
                <label>${tr("Wilaya (Algeria 1–69)", "الولاية (69 ولاية)")}</label>
                <select id="profWilaya">
                  <option value="">— ${tr("Select Wilaya", "اختر الولاية")} —</option>
                  ${WILAYAS_DZ.map((w) => `<option value="${esc(w.code)}" ${w.code === S.primary.localWilayaCode ? "selected" : ""}>${w.code} - ${esc(tr(w.en, w.ar))}</option>`).join("")}
                </select>
              </div>
              <div class="field">
                <label>${tr("Commune", "البلدية")}</label>
                <select id="profCommune">
                  <option value="">— ${tr("Select Commune", "اختر البلدية")} —</option>
                  ${communes.map((c) => `<option value="${esc(c.en)}" ${(c.en === S.primary.localCommuneName || c.ar === S.primary.localCommuneName) ? "selected" : ""}>${esc(tr(c.en, c.ar))}</option>`).join("")}
                </select>
              </div>
            </div>
            <div class="row-wrap">
              <button type="submit" class="btn btn-primary">${svgIcon("check", 15)} ${tr("Save & Sync Profile", "حفظ ومزامنة الملف")}</button>
            </div>
          </form>

          <div class="glass-card col-gap">
            <div style="display:flex;align-items:center;gap:10px;">
              <span class="kpi-ic" style="color:var(--secondary);">${svgIcon("shield", 17)}</span>
              <div>
                <div style="font-weight:800;font-size:15px;">${tr("Encrypted Backup & Restore (VAULTIX_ENC_V1)", "النسخ الاحتياطي المشفر (متوافق مع أندرويد)")}</div>
                <div style="font-size:12px;color:var(--text-muted);">${tr("PBKDF2-HMAC-SHA256 + AES-256-GCM .vaultix files compatible with Vaultix Android.", "تصدير أو استعادة ملفات .vaultix المشفرة والمتوافقة تماماً مع تطبيق أندرويد.")}</div>
              </div>
            </div>
            <div class="row-wrap">
              <button class="btn btn-primary" data-action="open-modal" data-modal="backupPass" data-mode="EXPORT_FILE">${svgIcon("download", 15)} ${tr("Export .vaultix File", "تصدير ملف .vaultix")}</button>
              <button class="btn" data-action="open-modal" data-modal="backupPass" data-mode="CLOUD_PUSH">${svgIcon("cloud", 15)} ${tr("Push Cloud Backup", "رفع نسخة سحابية")}</button>
              <button class="btn" data-action="open-modal" data-modal="backupPass" data-mode="CLOUD_RESTORE">${svgIcon("refresh", 15)} ${tr("Restore Cloud Backup", "استعادة من السحابة")}</button>
              <label class="btn" style="cursor:pointer;">
                ${svgIcon("upload", 15)} ${tr("Import .vaultix File", "استيراد ملف .vaultix")}
                <input type="file" id="restoreVaultixInput" accept=".vaultix,.json" style="display:none;" />
              </label>
            </div>
          </div>

          <div class="glass-card row-between">
            <div style="display:flex;align-items:center;gap:12px;">
              <span class="kpi-ic" style="color:${S.user ? "var(--success)" : "var(--warning)"};">${svgIcon("cloud", 17)}</span>
              <div>
                <div style="font-weight:800;">${S.user ? tr("Cloud Account Active", "الحساب السحابي نشط") : tr("Sign in to enable Cloud Sync", "سجل الدخول لتفعيل المزامنة")}</div>
                <div style="font-size:12px;color:var(--text-muted);">${S.user ? esc(S.user.email || S.user.uid) : tr("Currently using local browser storage", "أنت تستخدم التخزين المحلي حالياً")}</div>
              </div>
            </div>
            ${S.user
              ? `<button class="btn btn-danger" data-action="sign-out">${tr("Sign Out", "تسجيل الخروج")}</button>`
              : `<button class="btn btn-primary" data-action="open-auth">${tr("Sign In", "تسجيل الدخول")}</button>`}
          </div>
        </div>
      `;
    }

