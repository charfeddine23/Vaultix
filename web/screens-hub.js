import { formatDzdParts, getCardMeta, parseCardHubOrder } from "./card-utils.js";
import { renderBankCardVisual, svgIcon } from "./card-visuals.js";
import { EXPENSE_CATEGORIES, INCOME_CATEGORIES } from "./catalogs.js";
import { clamp, esc, fmtDate, fmtDateTime, fmtDzd, fmtNum, maskStealth, tr } from "./helpers.js";
import { computeFinancialSummary, computeSalaryCycleBoundsMillis } from "./math.js";
import { S } from "./state.js";
import { hexWithAlpha } from "./theme-engine.js";

    // ------------------------------------------------------------------
    // 12. SCREEN RENDERERS (PARTS 1–10)
    // ------------------------------------------------------------------
    let __cardsHubEnteredOnce = false;
    export function renderCardsHub() {
      const sum = computeFinancialSummary();
      const slots = parseCardHubOrder(S.primary.cardHubOrderJson);
      const balParts = formatDzdParts(sum.availableLiquidity);
      const prefersReduced = Boolean(window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches);
      const disableMotion = Boolean(prefersReduced || S.primary.reduceMotionEnabled || S.primary.powerSavingModeEnabled);
      const shouldPlayEntrance = !__cardsHubEnteredOnce && !disableMotion && (S.user || S.isGuest);
      if (shouldPlayEntrance) {
        __cardsHubEnteredOnce = true;
      }

      // Spending percentage relative to available income (current cycle income, or total income if none logged this cycle)
      let monthDeltaBadge = "";
      if (S.transactions.length > 0) {
        const [cycleStart, cycleEnd] = computeSalaryCycleBoundsMillis(Date.now(), S.primary.salaryPayday || 1);
        let mInc = 0, mExp = 0, totalInc = 0;
        for (const tx of S.transactions) {
          const amt = Number(tx.amount || 0);
          if (tx.type === "INCOME") totalInc += amt;
          const ts = Number(tx.dateMillis || 0);
          if (ts >= cycleStart && ts < cycleEnd) {
            if (tx.type === "INCOME") mInc += amt;
            else if (tx.type === "EXPENSE") mExp += amt;
          }
        }
        const incomeBase = mInc > 0 ? mInc : totalInc;
        if (incomeBase > 0) {
          const spendPct = clamp((mExp / incomeBase) * 100, 0, 999);
          const isOver = spendPct > 100;
          const isHigh = spendPct >= 80 && spendPct <= 100;
          const bg = isOver ? "rgba(244,63,94,0.22)" : (isHigh ? "rgba(245,158,11,0.22)" : "rgba(16,185,129,0.22)");
          const bd = isOver ? "rgba(251,113,133,0.45)" : (isHigh ? "rgba(251,191,36,0.45)" : "rgba(52,211,153,0.45)");
          const fg = isOver ? "#FDA4AF" : (isHigh ? "#FDE68A" : "#6EE7B7");
          const pctStr = `${spendPct.toFixed(2)}%`;
          monthDeltaBadge = `<span class="pill tabular-nums" style="background:${bg};border-color:${bd};color:${fg};font-size:11px;padding:3px 10px;">${tr(`${pctStr} of income`, `إنفاق ${pctStr} من الدخل`)}</span>`;
        }
      }

      const activeCardsCount = S.primary.thirdCardEnabled ? 3 : 2;

      return `
        <div class="col-gap${shouldPlayEntrance ? " cards-hub-enter" : ""}">
          <div class="hero-card">
            <div class="row-between" style="gap:18px;position:relative;z-index:2;">
              <div style="min-width:0;flex:1;">
                <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;">
                  <span class="dot ok"></span>
                  <span style="font-size:11px;opacity:.9;font-weight:800;letter-spacing:.09em;text-transform:uppercase;">${tr("TOTAL AVAILABLE LIQUIDITY", "السيولة المالية المتاحة")}</span>
                  ${monthDeltaBadge}
                </div>
                <div class="hero-bal-wrap tabular-nums">
                  ${S.primary.stealthMode
                    ? `<span class="hero-bal-int stealth-blur">${esc(balParts.intPart)}</span><span class="hero-bal-dec stealth-blur">${esc(balParts.decPart)}</span>`
                    : `<span class="hero-bal-int">${esc(balParts.intPart)}</span><span class="hero-bal-dec">${esc(balParts.decPart)}</span>`}
                </div>
                <div style="font-size:12.5px;opacity:.9;margin-top:8px;display:flex;align-items:center;gap:8px;flex-wrap:wrap;">
                  <span style="display:inline-flex;align-items:center;gap:6px;">
                    ${svgIcon("piggy-bank", 14)}
                    <span>${tr("Savings + Assets", "الادخار والأصول")}: <strong>${maskStealth(esc(fmtDzd(sum.savingsWithAssets)))}</strong></span>
                  </span>
                  <button class="pill" style="background:rgba(255,255,255,0.14);border-color:rgba(255,255,255,0.28);color:#fff;cursor:pointer;padding:3px 10px;" data-action="toggle-hero-stealth">
                    ${svgIcon(S.primary.stealthMode ? "eye-off" : "eye", 13)}
                    <span>${S.primary.stealthMode ? tr("Hidden", "مخفي") : tr("Visible", "ظاهر")}</span>
                  </button>
                </div>
              </div>
              <div class="row-wrap" style="gap:8px;justify-content:flex-end;">
                <button class="btn btn-sm btn-glass" data-nav="dashboard">${svgIcon("bar-chart", 15)} <span>${tr("Dashboard", "لوحة التحكم")}</span></button>
                <button class="btn btn-sm btn-glass" data-action="open-modal" data-modal="tx" data-tx-type="INCOME">${svgIcon("trending-up", 15)} <span>${tr("Income", "دخل")}</span></button>
                <button class="btn btn-sm btn-glass" data-action="open-modal" data-modal="tx" data-tx-type="EXPENSE">${svgIcon("plus", 15)} <span>${tr("Expense", "مصروف")}</span></button>
              </div>
            </div>
          </div>

          <div class="kpi-grid">
            <div class="glass-card kpi-tile interactive" style="cursor:pointer;" data-nav="income">
              <div class="kpi-head">
                <div class="kpi-label">${tr("Total Income", "إجمالي المداخيل")}</div>
                <div class="kpi-ic" style="background:color-mix(in srgb,var(--success) 16%,transparent);color:var(--success);">${svgIcon("trending-up", 15)}</div>
              </div>
              <div class="kpi-val" style="color:var(--success);">${maskStealth(esc(fmtDzd(sum.totalIncome)))}</div>
            </div>
            <div class="glass-card kpi-tile interactive" style="cursor:pointer;" data-nav="expenses">
              <div class="kpi-head">
                <div class="kpi-label">${tr("Total Expenses", "إجمالي المصاريف")}</div>
                <div class="kpi-ic" style="background:color-mix(in srgb,var(--error) 16%,transparent);color:var(--error);">${svgIcon("trending-down", 15)}</div>
              </div>
              <div class="kpi-val" style="color:var(--error);">${maskStealth(esc(fmtDzd(sum.totalExpense)))}</div>
            </div>
            <div class="glass-card kpi-tile interactive" style="cursor:pointer;" data-nav="debts">
              <div class="kpi-head">
                <div class="kpi-label">${tr("Owed By Me", "ديون عليّ")}</div>
                <div class="kpi-ic" style="background:color-mix(in srgb,var(--warning) 16%,transparent);color:var(--warning);">${svgIcon("handshake", 15)}</div>
              </div>
              <div class="kpi-val" style="color:var(--warning);">${maskStealth(esc(fmtDzd(sum.owedByMe)))}</div>
            </div>
            <div class="glass-card kpi-tile interactive" style="cursor:pointer;" data-nav="assets_vault">
              <div class="kpi-head">
                <div class="kpi-label">${tr("Gold & Crypto", "الذهب والكريبتو")}</div>
                <div class="kpi-ic" style="background:color-mix(in srgb,var(--primary) 16%,transparent);color:var(--primary);">${svgIcon("coins", 15)}</div>
              </div>
              <div class="kpi-val" style="color:var(--primary);">${maskStealth(esc(fmtDzd(sum.assetsDzd)))}</div>
            </div>
          </div>

          <div class="row-between">
            <div style="display:flex;align-items:center;gap:10px;">
              <div style="font-family:var(--font-display);font-weight:800;font-size:18px;letter-spacing:-0.015em;">${tr("Your Cards Deck", "مجموعة بطاقاتك")}</div>
              <span class="badge badge-primary">${activeCardsCount} / 3 ${tr("Active", "مفعّلة")}</span>
            </div>
            <div class="row-wrap">
              <button class="btn btn-sm" data-nav="baridimob_sync">${svgIcon("message-square", 14)} <span>${tr("SMS Sync", "مزامنة SMS")}</span>${S.pendingSms.length ? `<span class="badge badge-warning">${S.pendingSms.length}</span>` : ""}</button>
            </div>
          </div>

          <div class="cards-deck-grid">
            ${slots.map((slot, idx) => {
              const isAddSlot = slot === "THIRD" && !S.primary.thirdCardEnabled;
              const isSec = Boolean(S.revealedCardSecrets[slot]);
              return `
                <div class="card-deck-item">
                  ${renderBankCardVisual(slot)}
                  <div class="card-action-bar">
                    ${isAddSlot ? `
                      <button class="btn btn-sm btn-primary" data-action="setup-third-card">
                        ${svgIcon("plus", 14)}
                        <span>${tr("Setup 3rd Card", "تفعيل البطاقة الثالثة")}</span>
                      </button>
                    ` : `
                      <div class="row-wrap" style="gap:6px;">
                        <button class="btn btn-sm btn-primary" data-action="enter-card" data-slot="${slot}">
                          ${svgIcon(S.primary.language === "ar" ? "arrow-left" : "arrow-right", 14)}
                          <span>${slot === "CLASSIC" ? tr("Enter Ledger", "فتح الحساب") : tr("Manage", "إدارة")}</span>
                        </button>
                        <button class="btn btn-sm" data-action="open-modal" data-modal="cardEdit" data-slot="${slot}">
                          ${svgIcon("edit", 14)}
                          <span>${tr("Customize", "تخصيص")}</span>
                        </button>
                      </div>
                    `}
                    <div class="row-wrap" style="gap:5px;">
                      ${!isAddSlot ? `
                        <button class="icon-btn" style="width:32px;height:32px;border-radius:10px;" data-action="toggle-card-secret" data-slot="${slot}" title="${esc(tr("Reveal / Hide", "إظهار / إخفاء"))}">${svgIcon(isSec ? "eye-off" : "eye", 14)}</button>
                        <button class="icon-btn" style="width:32px;height:32px;border-radius:10px;" data-action="copy-card-num" data-slot="${slot}" title="${esc(tr("Copy Number", "نسخ الرقم"))}">${svgIcon("copy", 14)}</button>
                        <button class="icon-btn" style="width:32px;height:32px;border-radius:10px;" data-action="flip-card" data-slot="${slot}" title="${esc(tr("Flip Card", "قلب البطاقة"))}">${svgIcon("flip", 14)}</button>
                      ` : ""}
                      ${idx > 0 ? `<button class="icon-btn" style="width:32px;height:32px;border-radius:10px;" data-action="move-card" data-slot="${slot}" data-dir="-1" title="${esc(tr("Move Left", "تحريك لليمين"))}">${svgIcon(S.primary.language === "ar" ? "arrow-right" : "arrow-left", 14)}</button>` : ""}
                      ${idx < slots.length - 1 ? `<button class="icon-btn" style="width:32px;height:32px;border-radius:10px;" data-action="move-card" data-slot="${slot}" data-dir="1" title="${esc(tr("Move Right", "تحريك لليسار"))}">${svgIcon(S.primary.language === "ar" ? "arrow-left" : "arrow-right", 14)}</button>` : ""}
                    </div>
                  </div>
                </div>
              `;
            }).join("")}
          </div>

          <div class="glass-card col-gap" style="gap:14px;">
            <div class="row-between">
              <div style="font-family:var(--font-display);font-weight:800;font-size:16px;">${tr("Sovereign Shortcuts", "الاختصارات السريعة")}</div>
              <span class="badge badge-primary">${tr("Encrypted Suite", "حزمة مشفرة")}</span>
            </div>
            <div class="grid-3">
              <button class="shortcut-tile" data-nav="keys">
                <span style="display:flex;align-items:center;gap:11px;min-width:0;">
                  <span class="kpi-ic" style="background:color-mix(in srgb,var(--primary) 16%,transparent);color:var(--primary);">${svgIcon("key", 16)}</span>
                  <span style="min-width:0;">
                    <div style="font-weight:800;font-size:13px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${tr("Keys Vault", "خزينة المفاتيح")}</div>
                    <div style="font-size:11px;color:var(--text-muted);">${S.vaultKeys.length} ${tr("entries", "حساب")}</div>
                  </span>
                </span>
                <span class="rtl-flip" style="color:var(--text-muted);display:inline-flex;">${svgIcon("chevron-right", 15)}</span>
              </button>
              <button class="shortcut-tile" data-nav="ccps">
                <span style="display:flex;align-items:center;gap:11px;min-width:0;">
                  <span class="kpi-ic" style="background:color-mix(in srgb,var(--cyan) 16%,transparent);color:var(--cyan);">${svgIcon("mail", 16)}</span>
                  <span style="min-width:0;">
                    <div style="font-weight:800;font-size:13px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${tr("CCP Accounts", "حسابات CCP")}</div>
                    <div style="font-size:11px;color:var(--text-muted);">${S.ccpAccounts.length} ${tr("saved", "محفوظ")}</div>
                  </span>
                </span>
                <span class="rtl-flip" style="color:var(--text-muted);display:inline-flex;">${svgIcon("chevron-right", 15)}</span>
              </button>
              <button class="shortcut-tile" data-nav="square">
                <span style="display:flex;align-items:center;gap:11px;min-width:0;">
                  <span class="kpi-ic" style="background:color-mix(in srgb,var(--success) 16%,transparent);color:var(--success);">${svgIcon("repeat", 16)}</span>
                  <span style="min-width:0;">
                    <div style="font-weight:800;font-size:13px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${tr("Square & Gold", "سوق السكوار والذهب")}</div>
                    <div style="font-size:11px;color:var(--text-muted);">${tr("Live Parallel Rates", "الأسعار المباشرة")}</div>
                  </span>
                </span>
                <span class="rtl-flip" style="color:var(--text-muted);display:inline-flex;">${svgIcon("chevron-right", 15)}</span>
              </button>
              <button class="shortcut-tile" data-nav="gold_asset_editor">
                <span style="display:flex;align-items:center;gap:11px;min-width:0;">
                  <span class="kpi-ic" style="background:color-mix(in srgb,var(--warning) 16%,transparent);color:var(--warning);">${svgIcon("landmark", 16)}</span>
                  <span style="min-width:0;">
                    <div style="font-weight:800;font-size:13px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${tr("Gold Holdings", "محفظة الذهب")}</div>
                    <div style="font-size:11px;color:var(--text-muted);">${fmtNum(sum.gold.totalGrams, 1)}g</div>
                  </span>
                </span>
                <span class="rtl-flip" style="color:var(--text-muted);display:inline-flex;">${svgIcon("chevron-right", 15)}</span>
              </button>
              <button class="shortcut-tile" data-nav="binance_wallet">
                <span style="display:flex;align-items:center;gap:11px;min-width:0;">
                  <span class="kpi-ic" style="background:color-mix(in srgb,var(--secondary) 18%,transparent);color:var(--primary);">${svgIcon("coins", 16)}</span>
                  <span style="min-width:0;">
                    <div style="font-weight:800;font-size:13px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${tr("Binance Crypto", "محفظة بينانس")}</div>
                    <div style="font-size:11px;color:var(--text-muted);">$${fmtNum(sum.crypto.totalUsd)}</div>
                  </span>
                </span>
                <span class="rtl-flip" style="color:var(--text-muted);display:inline-flex;">${svgIcon("chevron-right", 15)}</span>
              </button>
              <button class="shortcut-tile" data-nav="theme_engine">
                <span style="display:flex;align-items:center;gap:11px;min-width:0;">
                  <span class="kpi-ic" style="background:color-mix(in srgb,var(--primary) 16%,transparent);color:var(--primary);">${svgIcon("sparkles", 16)}</span>
                  <span style="min-width:0;">
                    <div style="font-weight:800;font-size:13px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${tr("33 Signature Themes", "33 سمة تصميم")}</div>
                    <div style="font-size:11px;color:var(--text-muted);">${esc(S.primary.designStyle)}</div>
                  </span>
                </span>
                <span class="rtl-flip" style="color:var(--text-muted);display:inline-flex;">${svgIcon("chevron-right", 15)}</span>
              </button>
            </div>
          </div>
        </div>
      `;
    }

    export function renderDashboard() {
      const sum = computeFinancialSummary();
      const recent = S.transactions.slice(0, 8);
      const pendingCount = S.pendingSms.length;
      const classicSec = Boolean(S.revealedCardSecrets.CLASSIC);

      return `
        <div class="col-gap">
          <div class="row-between">
            <div class="row-wrap">
              <button class="btn btn-sm" data-nav="cards_hub">${svgIcon(S.primary.language === "ar" ? "arrow-right" : "arrow-left", 14)} <span>${tr("Cards Hub", "البطاقات")}</span></button>
              <span class="pill">${svgIcon("credit-card", 13)} ${esc(getCardMeta("CLASSIC").title)}</span>
            </div>
            <button class="btn btn-sm btn-primary" data-action="open-modal" data-modal="salary">${svgIcon("calendar", 14)} <span>${tr("Salary Scheduler", "جدولة الراتب")}</span></button>
          </div>

          <div class="grid-2">
            <div class="card-deck-item">
              ${renderBankCardVisual("CLASSIC")}
              <div class="card-action-bar">
                <button class="btn btn-sm" data-action="open-modal" data-modal="cardEdit" data-slot="CLASSIC">${svgIcon("edit", 14)} <span>${tr("Customize", "تخصيص")}</span></button>
                <div class="row-wrap" style="gap:5px;">
                  <button class="icon-btn" style="width:32px;height:32px;border-radius:10px;" data-action="toggle-card-secret" data-slot="CLASSIC" title="${esc(tr("Reveal / Hide", "إظهار / إخفاء"))}">${svgIcon(classicSec ? "eye-off" : "eye", 14)}</button>
                  <button class="icon-btn" style="width:32px;height:32px;border-radius:10px;" data-action="copy-card-num" data-slot="CLASSIC" title="${esc(tr("Copy Number", "نسخ الرقم"))}">${svgIcon("copy", 14)}</button>
                  <button class="icon-btn" style="width:32px;height:32px;border-radius:10px;" data-action="flip-card" data-slot="CLASSIC" title="${esc(tr("Flip Card", "قلب البطاقة"))}">${svgIcon("flip", 14)}</button>
                </div>
              </div>
            </div>
            <div class="glass-card col-gap" style="justify-content:space-between;">
              <div>
                <div class="row-between" style="margin-bottom:12px;">
                  <div style="font-size:11px;color:var(--text-muted);font-weight:800;letter-spacing:.07em;text-transform:uppercase;">${tr("MONTHLY & NET OVERVIEW", "ملخص الميزانية")}</div>
                  <span class="badge badge-primary">${tr("Live", "مباشر")}</span>
                </div>
                <div class="kpi-grid">
                  <div style="padding:10px 12px;border-radius:14px;background:var(--glass-surface);border:1px solid var(--border-subtle);">
                    <div class="kpi-label">${tr("Available Cash", "الرصيد المتاح")}</div>
                    <div class="tabular-nums" style="font-size:17px;font-weight:800;color:var(--primary);margin-top:4px;">${maskStealth(esc(fmtDzd(sum.availableLiquidity)))}</div>
                  </div>
                  <div style="padding:10px 12px;border-radius:14px;background:var(--glass-surface);border:1px solid var(--border-subtle);">
                    <div class="kpi-label">${tr("Gross Ledger", "الإجمالي الخام")}</div>
                    <div class="tabular-nums" style="font-size:17px;font-weight:800;margin-top:4px;">${maskStealth(esc(fmtDzd(sum.grossBalance)))}</div>
                  </div>
                  <div style="padding:10px 12px;border-radius:14px;background:var(--glass-surface);border:1px solid var(--border-subtle);">
                    <div class="kpi-label">${tr("Income", "المداخيل")}</div>
                    <div class="tabular-nums" style="font-size:16px;font-weight:800;color:var(--success);margin-top:4px;">${maskStealth(esc(fmtDzd(sum.totalIncome)))}</div>
                  </div>
                  <div style="padding:10px 12px;border-radius:14px;background:var(--glass-surface);border:1px solid var(--border-subtle);">
                    <div class="kpi-label">${tr("Expenses", "المصاريف")}</div>
                    <div class="tabular-nums" style="font-size:16px;font-weight:800;color:var(--error);margin-top:4px;">${maskStealth(esc(fmtDzd(sum.totalExpense)))}</div>
                  </div>
                </div>
              </div>
              <div class="row-wrap" style="padding-top:10px;border-top:1px solid var(--border-subtle);">
                <button class="btn btn-sm btn-success" data-action="open-modal" data-modal="tx" data-tx-type="INCOME">${svgIcon("plus", 14)} ${tr("Income", "دخل")}</button>
                <button class="btn btn-sm btn-danger" data-action="open-modal" data-modal="tx" data-tx-type="EXPENSE">${svgIcon("minus", 14)} ${tr("Expense", "مصروف")}</button>
                <button class="btn btn-sm" data-action="open-modal" data-modal="debt">${svgIcon("handshake", 14)} ${tr("Debt", "دين")}</button>
                <button class="btn btn-sm" data-action="open-modal" data-modal="savings">${svgIcon("piggy-bank", 14)} ${tr("Save", "ادخار")}</button>
              </div>
            </div>
          </div>

          ${S.primary.salaryAmount > 0 ? `
            <div class="glass-card row-between">
              <div style="display:flex;align-items:center;gap:12px;">
                <div class="kpi-ic" style="width:40px;height:40px;border-radius:13px;background:color-mix(in srgb,var(--success) 16%,transparent);color:var(--success);">${svgIcon("briefcase", 18)}</div>
                <div>
                  <div style="font-weight:800;font-size:14.5px;">${tr("Salary Scheduler", "الراتب الشهري")}: <span class="tabular-nums" style="color:var(--success);">${maskStealth(esc(fmtDzd(S.primary.salaryAmount)))}</span></div>
                  <div style="font-size:12px;color:var(--text-muted);margin-top:2px;">
                    ${esc(S.primary.salaryEmployer || tr("Employer", "جهة العمل"))} • ${tr("Payday", "يوم الصرف")}: ${S.primary.salaryPayday} • ${S.primary.salaryAutoCredit ? tr("Auto-Credit ON", "إيداع تلقائي مفعل") : tr("Manual", "يدوي")}
                  </div>
                </div>
              </div>
              <div class="row-wrap">
                <button class="btn btn-sm btn-success" data-action="credit-salary-now">${svgIcon("check", 14)} ${tr("Credit Now", "إيداع الآن")}</button>
                <button class="btn btn-sm" data-action="open-modal" data-modal="salary">${svgIcon("edit", 14)} ${tr("Edit", "تعديل")}</button>
              </div>
            </div>
          ` : ""}

          ${pendingCount > 0 ? `
            <div class="glass-card row-between" style="border-color:color-mix(in srgb,var(--warning) 55%,transparent);">
              <div style="display:flex;align-items:center;gap:12px;">
                <div class="kpi-ic" style="width:40px;height:40px;border-radius:13px;background:color-mix(in srgb,var(--warning) 16%,transparent);color:var(--warning);">${svgIcon("message-square", 18)}</div>
                <div>
                  <div style="font-weight:800;color:var(--warning);">${pendingCount} ${tr("BaridiMob SMS Suggestions Pending", "إشعارات بريدي موب بانتظار المراجعة")}</div>
                  <div style="font-size:12px;color:var(--text-secondary);margin-top:2px;">${tr("Approve to record directly into your synced transactions.", "اعتمدها لتسجيلها مباشرة في معاملاتك المتزامنة.")}</div>
                </div>
              </div>
              <button class="btn btn-sm btn-primary" data-nav="baridimob_sync">${tr("Review Now", "مراجعة الآن")}</button>
            </div>
          ` : ""}

          ${(Number(S.smsSync.latestSmsBalanceUpdatedAt || 0) > 0 || Number(S.smsSync.latestSmsBalanceAmount ?? -1) >= 0) ? `
            <div class="glass-card row-between">
              <div style="display:flex;align-items:center;gap:12px;">
                <div class="kpi-ic" style="width:40px;height:40px;border-radius:13px;background:color-mix(in srgb,var(--cyan) 16%,transparent);color:var(--cyan);">${svgIcon("message-square", 18)}</div>
                <div>
                  <div class="kpi-label">${tr("LATEST BARIDIMOB SMS BALANCE", "آخر رصيد من رسائل بريدي موب")}</div>
                  <div class="tabular-nums" style="font-size:18px;font-weight:800;color:${Number(S.smsSync.latestSmsBalanceAmount) < 0 ? "var(--danger)" : "var(--success)"};margin-top:2px;">${maskStealth(esc(fmtDzd(S.smsSync.latestSmsBalanceAmount)))}</div>
                </div>
              </div>
              <span class="pill">${fmtDateTime(S.smsSync.latestSmsBalanceUpdatedAt)}</span>
            </div>
          ` : ""}

          <div class="glass-card">
            <div class="row-between" style="margin-bottom:12px;">
              <div style="font-family:var(--font-display);font-weight:800;font-size:15.5px;">${tr("Recent Transactions", "أحدث المعاملات")}</div>
              <button class="btn btn-sm" data-nav="expenses"><span>${tr("View All", "عرض الكل")}</span> ${svgIcon(S.primary.language === "ar" ? "arrow-left" : "arrow-right", 13)}</button>
            </div>
            ${recent.length ? `
              <div class="list-stack">
                ${recent.map((tx) => renderTxRow(tx)).join("")}
              </div>
            ` : `
              <div style="text-align:center;padding:30px 16px;color:var(--text-muted);display:flex;flex-direction:column;align-items:center;gap:10px;">
                <div class="kpi-ic" style="width:48px;height:48px;border-radius:16px;background:var(--glass-surface);color:var(--text-muted);">${svgIcon("bar-chart", 22)}</div>
                <div style="font-size:13px;">${tr("No transactions yet. Tap + Income or - Expense above.", "لا توجد معاملات بعد.")}</div>
              </div>
            `}
          </div>
        </div>
      `;
    }

    function renderTxRow(tx) {
      const list = tx.type === "INCOME" ? INCOME_CATEGORIES : EXPENSE_CATEGORIES;
      const cat = list.find((c) => c.id === tx.category) || { icon: tx.type === "INCOME" ? "💰" : "🧾", en: tx.category || "Other", ar: tx.category || "أخرى", color: "#94A3B8" };
      const sign = tx.type === "INCOME" ? "+" : "-";
      const col = tx.type === "INCOME" ? "var(--success)" : "var(--error)";
      return `
        <div class="tx-row" data-action="view-tx" data-id="${esc(tx.id)}" style="cursor:pointer;" title="${esc(tr("Tap to view details", "اضغط لعرض التفاصيل"))}">
          <div style="display:flex;align-items:center;gap:12px;min-width:0;">
            <div style="width:40px;height:40px;border-radius:13px;background:${hexWithAlpha(cat.color, 0.16)};border:1px solid ${hexWithAlpha(cat.color, 0.3)};display:grid;place-items:center;font-size:18px;flex-shrink:0;">${cat.icon}</div>
            <div style="min-width:0;">
              <div style="font-weight:700;font-size:13.5px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${esc(tx.title)}</div>
              <div style="font-size:11.5px;color:var(--text-muted);margin-top:2px;">
                ${esc(tr(cat.en, cat.ar))} • ${fmtDate(tx.dateMillis)}
                ${tx.paidFromSavings ? ` • <span style="color:var(--primary);font-weight:700;">${tr("From Savings", "من الادخار")}</span>` : ""}
                ${tx.salaryCredit ? ` • <span style="color:var(--success);font-weight:700;">${tr("Salary", "راتب")}</span>` : ""}
              </div>
              ${tx.note ? `<div style="font-size:11.5px;color:var(--text-secondary);margin-top:2px;">${esc(tx.note)}</div>` : ""}
            </div>
          </div>
          <div style="display:flex;align-items:center;gap:6px;flex-shrink:0;">
            <div class="tabular-nums" style="font-weight:800;font-size:14px;color:${col};margin-right:4px;">${maskStealth(`${sign}${esc(fmtDzd(tx.amount))}`)}</div>
            <button class="icon-btn" style="width:32px;height:32px;border-radius:10px;" data-action="edit-tx" data-id="${esc(tx.id)}" title="${esc(tr("Edit", "تعديل"))}">${svgIcon("edit", 14)}</button>
            <button class="icon-btn" style="width:32px;height:32px;border-radius:10px;color:var(--error);" data-action="delete-tx" data-id="${esc(tx.id)}" title="${esc(tr("Delete", "حذف"))}">${svgIcon("trash", 14)}</button>
          </div>
        </div>
      `;
    }

    function getFilteredSortedTransactions(type) {
      const items = S.transactions.filter((t) => t.type === type);
      const qVal = type === "INCOME" ? (S.txSearchIncome || "") : (S.txSearchExpense || "");
      const catFilter = type === "INCOME" ? (S.txCatIncome || "ALL") : (S.txCatExpense || "ALL");
      const sortMode = type === "INCOME" ? (S.txSortIncome || "DATE_DESC") : (S.txSortExpense || "DATE_DESC");
      const q = qVal.trim().toLowerCase();
      let filtered = items.filter((t) => {
        if (catFilter !== "ALL" && (t.category || "other") !== catFilter) return false;
        if (q && !`${t.title} ${t.note} ${t.category}`.toLowerCase().includes(q)) return false;
        return true;
      });
      filtered.sort((a, b) => {
        if (sortMode === "DATE_ASC") return Number(a.dateMillis || 0) - Number(b.dateMillis || 0);
        if (sortMode === "AMT_DESC") return Number(b.amount || 0) - Number(a.amount || 0);
        if (sortMode === "AMT_ASC") return Number(a.amount || 0) - Number(b.amount || 0);
        return Number(b.dateMillis || 0) - Number(a.dateMillis || 0);
      });
      return filtered;
    }

    export function renderTxListHtml(type) {
      const filtered = getFilteredSortedTransactions(type);
      return filtered.length ? `
        <div class="list-stack">
          ${filtered.map((tx) => renderTxRow(tx)).join("")}
        </div>
      ` : `
        <div style="text-align:center;padding:28px 16px;color:var(--text-muted);">
          ${tr("No matching records found.", "لا توجد نتائج مطابقة.")}
        </div>
      `;
    }

    export function renderTransactionsScreen(type) {
      const filtered = getFilteredSortedTransactions(type);
      const qVal = type === "INCOME" ? (S.txSearchIncome || "") : (S.txSearchExpense || "");
      const activeCat = type === "INCOME" ? (S.txCatIncome || "ALL") : (S.txCatExpense || "ALL");
      const sortMode = type === "INCOME" ? (S.txSortIncome || "DATE_DESC") : (S.txSortExpense || "DATE_DESC");
      const total = filtered.reduce((acc, t) => acc + Number(t.amount || 0), 0);
      const cats = type === "INCOME" ? INCOME_CATEGORIES : EXPENSE_CATEGORIES;

      const byCat = {};
      filtered.forEach((t) => { byCat[t.category || "other"] = (byCat[t.category || "other"] || 0) + Number(t.amount || 0); });
      const topCats = Object.entries(byCat).sort((a, b) => b[1] - a[1]).slice(0, 6);

      return `
        <div class="col-gap">
          <div class="hero-card row-between">
            <div>
              <div style="font-size:11px;opacity:.85;font-weight:800;letter-spacing:.08em;text-transform:uppercase;">${type === "INCOME" ? tr("TOTAL INCOME", "إجمالي المداخيل") : tr("TOTAL EXPENSES", "إجمالي المصاريف")}</div>
              <div class="tabular-nums" style="font-family:var(--font-display);font-size:28px;font-weight:800;margin-top:4px;">${maskStealth(esc(fmtDzd(total)))}</div>
              <div style="font-size:12px;opacity:.85;margin-top:4px;">${filtered.length} ${tr("entries", "معاملة")}</div>
            </div>
            <button class="btn btn-glass" data-action="open-modal" data-modal="tx" data-tx-type="${type}">
              ${svgIcon("plus", 15)}
              <span>${type === "INCOME" ? tr("Add Income", "إضافة دخل") : tr("Add Expense", "إضافة مصروف")}</span>
            </button>
          </div>

          ${type === "EXPENSE" ? `
            <div class="glass-card row-between">
              <div style="display:flex;align-items:center;gap:12px;">
                <div class="kpi-ic" style="width:38px;height:38px;border-radius:12px;background:color-mix(in srgb,var(--warning) 16%,transparent);color:var(--warning);">${svgIcon("file", 16)}</div>
                <div>
                  <div style="font-weight:700;font-size:13.5px;">${tr("Auto-Add BaridiMob SMS Taxes as Expenses", "إضافة ضرائب بريدي موب تلقائياً كمصاريف")}</div>
                  <div style="font-size:11.5px;color:var(--text-muted);">${tr("Automatically logs detected Poste/CIB fees.", "يسجل رسوم واقتطاعات البريد آلياً.")}</div>
                </div>
              </div>
              <label class="switch">
                <input type="checkbox" id="autoTaxesToggle" ${S.smsSync.autoAddTaxesEnabled ? "checked" : ""} />
                <span class="slider-track"></span>
              </label>
            </div>
          ` : ""}

          ${topCats.length ? `
            <div class="glass-card col-gap" style="gap:12px;">
              <div style="font-family:var(--font-display);font-weight:800;font-size:14.5px;">${tr("Category Breakdown", "توزيع الفئات")}</div>
              ${topCats.map(([cid, amt]) => {
                const c = cats.find((x) => x.id === cid) || { icon: "📦", en: cid, ar: cid, color: "#94A3B8" };
                const pct = total > 0 ? Math.round((amt / total) * 100) : 0;
                return `
                  <div>
                    <div class="row-between" style="font-size:12.5px;margin-bottom:6px;">
                      <span style="font-weight:600;">${c.icon} ${esc(tr(c.en, c.ar))}</span>
                      <span class="tabular-nums" style="font-weight:700;">${maskStealth(esc(fmtDzd(amt)))} <span style="color:var(--text-muted);">(${pct}%)</span></span>
                    </div>
                    <div style="height:8px;border-radius:999px;background:var(--glass-surface);border:1px solid var(--border-subtle);overflow:hidden;">
                      <div style="height:100%;width:${pct}%;background:linear-gradient(90deg, ${c.color}, ${hexWithAlpha(c.color, 0.72)});border-radius:999px;transition:width 0.45s var(--ease-spring);"></div>
                    </div>
                  </div>
                `;
              }).join("")}
            </div>
          ` : ""}

          <div class="glass-card col-gap" style="gap:12px;">
            <div class="row-between" style="gap:10px;flex-wrap:wrap;">
              <input id="txSearchInput" data-tx-type="${type}" type="search" placeholder="${esc(tr("Search transactions...", "ابحث في المعاملات..."))}" value="${esc(qVal)}" style="flex:1;min-width:190px;" />
              <select id="txSortSelect" data-tx-type="${type}" style="min-width:155px;">
                <option value="DATE_DESC" ${sortMode === "DATE_DESC" ? "selected" : ""}>${tr("Newest First", "الأحدث أولاً")}</option>
                <option value="DATE_ASC" ${sortMode === "DATE_ASC" ? "selected" : ""}>${tr("Oldest First", "الأقدم أولاً")}</option>
                <option value="AMT_DESC" ${sortMode === "AMT_DESC" ? "selected" : ""}>${tr("Highest Amount", "الأعلى مبلغاً")}</option>
                <option value="AMT_ASC" ${sortMode === "AMT_ASC" ? "selected" : ""}>${tr("Lowest Amount", "الأقل مبلغاً")}</option>
              </select>
            </div>
            <div class="row-wrap" style="gap:6px;">
              <button class="btn btn-sm ${activeCat === "ALL" ? "btn-primary" : ""}" data-action="tx-cat-filter" data-tx-type="${type}" data-cat="ALL">${tr("All", "الكل")}</button>
              ${cats.map((c) => `
                <button class="btn btn-sm ${activeCat === c.id ? "btn-primary" : ""}" data-action="tx-cat-filter" data-tx-type="${type}" data-cat="${c.id}">${c.icon} ${esc(tr(c.en, c.ar))}</button>
              `).join("")}
            </div>
            <div id="txListHost">${renderTxListHtml(type)}</div>
          </div>
        </div>
      `;
    }

