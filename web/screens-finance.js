import { normalizeCardSlot } from "./card-utils.js";
import { renderBankCardVisual, svgIcon } from "./card-visuals.js";
import { CARD_PROVIDERS, CRYPTO_ASSETS } from "./catalogs.js";
import { clamp, esc, fmtDate, fmtDateTime, fmtDzd, fmtNum, maskStealth, tr } from "./helpers.js";
import { computeCryptoValuation, computeFinancialSummary, computeGoldValuation, computeSalaryCycleBoundsMillis } from "./math.js";
import { S } from "./state.js";
import { hexWithAlpha } from "./theme-engine.js";

    export function renderDebtsScreen() {
      const all = S.debts;
      const sum = computeFinancialSummary();
      const filtered = all.filter((d) => d.type === S.debtTab && (S.debtShowPaid || !d.paid));
      filtered.sort((a, b) => {
        if (S.debtSort === "AMT_DESC") {
          const rA = Number(a.remainingAmount != null ? a.remainingAmount : a.amount || 0);
          const rB = Number(b.remainingAmount != null ? b.remainingAmount : b.amount || 0);
          return rB - rA;
        }
        if (S.debtSort === "CREATED_DESC") return Number(b.createdDateMillis || 0) - Number(a.createdDateMillis || 0);
        return Number(a.dueDateMillis || 0) - Number(b.dueDateMillis || 0);
      });
      const netDebt = sum.owedToMe - sum.owedByMe;

      return `
        <div class="col-gap">
          <div class="kpi-grid">
            <div class="glass-card kpi-tile">
              <div class="kpi-head">
                <div class="kpi-label">${tr("Owed By Me", "ديون عليّ")}</div>
                <div class="kpi-ic" style="background:color-mix(in srgb,var(--error) 16%,transparent);color:var(--error);">${svgIcon("trending-down", 15)}</div>
              </div>
              <div class="kpi-val" style="color:var(--error);">${maskStealth(esc(fmtDzd(sum.owedByMe)))}</div>
            </div>
            <div class="glass-card kpi-tile">
              <div class="kpi-head">
                <div class="kpi-label">${tr("Owed To Me", "ديون لي")}</div>
                <div class="kpi-ic" style="background:color-mix(in srgb,var(--success) 16%,transparent);color:var(--success);">${svgIcon("trending-up", 15)}</div>
              </div>
              <div class="kpi-val" style="color:var(--success);">${maskStealth(esc(fmtDzd(sum.owedToMe)))}</div>
            </div>
            <div class="glass-card kpi-tile">
              <div class="kpi-head">
                <div class="kpi-label">${tr("Net Position", "صافي الديون")}</div>
                <div class="kpi-ic" style="background:color-mix(in srgb,var(--primary) 16%,transparent);color:var(--primary);">${svgIcon("handshake", 15)}</div>
              </div>
              <div class="kpi-val" style="color:${netDebt >= 0 ? "var(--success)" : "var(--warning)"};">${maskStealth(esc(fmtDzd(netDebt)))}</div>
            </div>
          </div>

          <div class="row-between">
            <div class="seg-tabs">
              <button class="seg-tab ${S.debtTab === "OWED_BY_ME" ? "active" : ""}" data-action="debt-tab" data-tab="OWED_BY_ME">${tr("I Owe", "عليّ")}</button>
              <button class="seg-tab ${S.debtTab === "OWED_TO_ME" ? "active" : ""}" data-action="debt-tab" data-tab="OWED_TO_ME">${tr("Owed To Me", "لي")}</button>
            </div>
            <div class="row-wrap">
              <select id="debtSortSelect" style="min-width:130px;">
                <option value="DUE_ASC" ${S.debtSort === "DUE_ASC" ? "selected" : ""}>${tr("Due Date", "الاستحقاق")}</option>
                <option value="AMT_DESC" ${S.debtSort === "AMT_DESC" ? "selected" : ""}>${tr("Highest Amount", "الأعلى مبلغاً")}</option>
                <option value="CREATED_DESC" ${S.debtSort === "CREATED_DESC" ? "selected" : ""}>${tr("Recently Added", "المضافة حديثاً")}</option>
              </select>
              <button class="btn btn-sm" data-action="toggle-debt-paid">${S.debtShowPaid ? tr("Hide Settled", "إخفاء المسددة") : tr("Show Settled", "عرض المسددة")}</button>
              <button class="btn btn-sm" data-action="clear-settled-debts">${tr("Clear Settled", "مسح المسددة")}</button>
              <button class="btn btn-sm btn-primary" data-action="open-modal" data-modal="debt">${svgIcon("plus", 14)} ${tr("Add Debt", "إضافة دين")}</button>
            </div>
          </div>

          <div class="col-gap">
            ${filtered.length ? filtered.map((d) => {
              const rem = Number(d.remainingAmount != null ? d.remainingAmount : d.amount || 0);
              const orig = Math.max(Number(d.amount || 0), rem, 1);
              const paidPct = d.paid ? 100 : clamp(Math.round(((orig - rem) / orig) * 100), 0, 100);
              return `
                <div class="glass-card col-gap" style="gap:12px;opacity:${d.paid ? "0.7" : "1"};">
                  <div class="row-between">
                    <div style="display:flex;align-items:center;gap:12px;">
                      <div class="kpi-ic" style="width:40px;height:40px;border-radius:13px;background:color-mix(in srgb,${d.type === "OWED_TO_ME" ? "var(--success)" : "var(--warning)"} 16%,transparent);color:${d.type === "OWED_TO_ME" ? "var(--success)" : "var(--warning)"};">${svgIcon("user", 17)}</div>
                      <div>
                        <div style="font-weight:800;font-size:15px;display:flex;align-items:center;gap:8px;">
                          <span>${esc(d.personName)}</span>
                          ${d.paid ? `<span class="badge badge-success">${svgIcon("check", 11)} ${tr("SETTLED", "مسدد")}</span>` : `<span class="badge badge-primary">${paidPct}%</span>`}
                        </div>
                        <div style="font-size:12px;color:var(--text-muted);margin-top:2px;display:flex;align-items:center;gap:6px;flex-wrap:wrap;">
                          <span>${svgIcon("calendar", 12)} ${tr("Due", "الاستحقاق")}: ${fmtDate(d.dueDateMillis)}</span>
                          ${d.recurringMonthlyInstallment ? `<span class="badge badge-warning">${svgIcon("repeat", 11)} ${tr("Installment", "قسط شهري")}: ${fmtDzd(d.monthlyInstallmentAmount)} (${tr("Day", "يوم")} ${d.installmentDayOfMonth})</span>` : ""}
                        </div>
                        ${d.note ? `<div style="font-size:12px;color:var(--text-secondary);margin-top:4px;">${esc(d.note)}</div>` : ""}
                      </div>
                    </div>
                    <div style="text-align:right;">
                      <div class="tabular-nums" style="font-size:18px;font-weight:800;color:${d.type === "OWED_TO_ME" ? "var(--success)" : "var(--warning)"};">${maskStealth(esc(fmtDzd(d.paid ? d.amount : rem)))}</div>
                      ${rem < d.amount && !d.paid ? `<div style="font-size:11px;color:var(--text-muted);margin-top:2px;">${tr("of", "من")} ${fmtDzd(d.amount)}</div>` : ""}
                    </div>
                  </div>
                  <div style="height:7px;border-radius:999px;background:var(--glass-surface);border:1px solid var(--border-subtle);overflow:hidden;">
                    <div style="height:100%;width:${paidPct}%;background:var(--accent-gradient);border-radius:999px;transition:width 0.45s var(--ease-spring);"></div>
                  </div>
                  <div class="row-wrap">
                    ${!d.paid ? `
                      <button class="btn btn-sm btn-success" data-action="settle-debt" data-id="${esc(d.id)}">${svgIcon("check", 14)} ${tr("Mark Paid", "تسديد كامل")}</button>
                      <button class="btn btn-sm" data-action="open-modal" data-modal="partialPay" data-id="${esc(d.id)}">${svgIcon("coins", 14)} ${tr("Partial Pay", "دفع جزئي")}</button>
                      <button class="btn btn-sm" data-action="open-modal" data-modal="addMoreDebt" data-id="${esc(d.id)}">${svgIcon("plus", 14)} ${tr("Add More", "زيادة المبلغ")}</button>
                    ` : ""}
                    <button class="btn btn-sm btn-danger" data-action="delete-debt" data-id="${esc(d.id)}">${svgIcon("trash", 14)} ${tr("Delete", "حذف")}</button>
                  </div>
                </div>
              `;
            }).join("") : `
              <div class="glass-card" style="text-align:center;padding:34px;color:var(--text-muted);display:flex;flex-direction:column;align-items:center;gap:10px;">
                <div class="kpi-ic" style="width:46px;height:46px;border-radius:15px;background:var(--glass-surface);color:var(--text-muted);">${svgIcon("handshake", 22)}</div>
                <div>${tr("No debt entries in this tab.", "لا توجد ديون مسجلة في هذا القسم.")}</div>
              </div>
            `}
          </div>
        </div>
      `;
    }

    export function renderInsightsScreen() {
      const sum = computeFinancialSummary();
      const goal = Number(S.primary.savingsGoalAmount || 0);
      const pct = goal > 0 ? clamp(Math.round((sum.savingsWithAssets / goal) * 100), 0, 100) : 0;

      const months = [];
      let [curStart, curEnd] = computeSalaryCycleBoundsMillis(Date.now(), S.primary.salaryPayday || 1);
      for (let i = 0; i < 6; i++) {
        let inc = 0, exp = 0;
        S.transactions.forEach((t) => {
          const ts = Number(t.dateMillis || 0);
          if (ts >= curStart && ts < curEnd) {
            if (t.type === "INCOME") inc += Number(t.amount || 0);
            else exp += Number(t.amount || 0);
          }
        });
        const labelDate = new Date(curStart);
        months.unshift({ label: labelDate.toLocaleDateString("en-US", { month: "short" }), inc, exp });
        const prevRef = curStart - 24 * 60 * 60 * 1000;
        [curStart, curEnd] = computeSalaryCycleBoundsMillis(prevRef, S.primary.salaryPayday || 1);
      }
      const maxVal = Math.max(...months.map((m) => Math.max(m.inc, m.exp)), 1);

      return `
        <div class="col-gap">
          <div class="hero-card col-gap" style="gap:14px;">
            <div class="row-between">
              <div>
                <div style="font-size:11px;opacity:.88;font-weight:800;letter-spacing:.08em;text-transform:uppercase;">${tr("SAVINGS & ASSETS RESERVE", "إجمالي الادخار والأصول")}</div>
                <div class="tabular-nums" style="font-family:var(--font-display);font-size:30px;font-weight:800;margin-top:4px;">${maskStealth(esc(fmtDzd(sum.savingsWithAssets)))}</div>
                <div style="font-size:12px;opacity:.88;margin-top:4px;">
                  ${tr("Cash Piggybank", "الحصالة النقدية")}: <strong>${maskStealth(esc(fmtDzd(sum.savingsWallet)))}</strong> • ${tr("Gold + Crypto", "ذهب + كريبتو")}: <strong>${maskStealth(esc(fmtDzd(sum.assetsDzd)))}</strong>
                </div>
              </div>
              <button class="btn btn-sm btn-glass" data-nav="assets_vault">${svgIcon("landmark", 14)} <span>${tr("Assets Vault", "خزينة الأصول")}</span> ${svgIcon(S.primary.language === "ar" ? "arrow-left" : "arrow-right", 13)}</button>
            </div>
            ${goal > 0 ? `
              <div>
                <div class="row-between" style="font-size:12px;margin-bottom:6px;">
                  <span>${tr("Goal Progress", "تقدم الهدف")}: <strong>${pct}%</strong></span>
                  <span class="tabular-nums">${maskStealth(esc(fmtDzd(goal)))}</span>
                </div>
                <div style="height:10px;border-radius:999px;background:rgba(255,255,255,0.18);overflow:hidden;">
                  <div style="height:100%;width:${pct}%;background:linear-gradient(90deg, #34D399, #22D3EE);border-radius:999px;transition:width 0.45s var(--ease-spring);"></div>
                </div>
              </div>
            ` : ""}
            <div class="row-wrap">
              <button class="btn btn-sm btn-glass" style="background:rgba(16,185,129,0.28);" data-action="open-modal" data-modal="savings" data-mode="DEPOSIT">${svgIcon("plus", 14)} ${tr("Deposit", "إيداع")}</button>
              <button class="btn btn-sm btn-glass" style="background:rgba(245,158,11,0.28);" data-action="open-modal" data-modal="savings" data-mode="WITHDRAW">${svgIcon(S.primary.language === "ar" ? "arrow-right" : "arrow-left", 14)} ${tr("Withdraw", "سحب")}</button>
              <button class="btn btn-sm btn-glass" style="background:rgba(244,63,94,0.28);" data-action="open-modal" data-modal="savings" data-mode="SPEND">${svgIcon("coins", 14)} ${tr("Spend", "صرف")}</button>
              <button class="btn btn-sm btn-glass" data-action="open-modal" data-modal="goal">${svgIcon("target", 14)} ${tr("Set Goal", "تحديد هدف")}</button>
              ${(Number(sum.savingsWallet || 0) > 0 || Number(S.primary.savingsExternalBalance || 0) > 0) ? `
                <button class="btn btn-sm btn-glass" style="background:rgba(244,63,94,0.24);border-color:rgba(253,164,175,0.55);color:#ffe4e6;" data-action="reset-savings">${svgIcon("refresh", 14)} ${tr("Reset", "تصفير")}</button>
              ` : ""}
            </div>
          </div>

          <div class="glass-card row-between">
            <div style="display:flex;align-items:center;gap:12px;">
              <div class="kpi-ic" style="width:38px;height:38px;border-radius:12px;background:color-mix(in srgb,var(--primary) 16%,transparent);color:var(--primary);">${svgIcon("coins", 16)}</div>
              <div>
                <div style="font-weight:700;font-size:13.5px;">${tr("Include Gold & Crypto in Savings Total", "تضمين الذهب والكريبتو في إجمالي الادخار")}</div>
                <div style="font-size:12px;color:var(--text-muted);">${tr("Combines cash reserve with live market portfolio value.", "يجمع الحصالة مع القيمة السوقية للذهب والكريبتو.")}</div>
              </div>
            </div>
            <label class="switch">
              <input type="checkbox" id="includeAssetsToggle" ${S.primary.includeAssetsInSavingsTotal ? "checked" : ""} />
              <span class="slider-track"></span>
            </label>
          </div>

          <div class="glass-card">
            <div class="row-between" style="margin-bottom:14px;">
              <div style="font-family:var(--font-display);font-weight:800;font-size:15.5px;">${tr("Monthly Pulse (6 Months)", "النبض الشهري (آخر 6 أشهر)")}</div>
              <div class="row-wrap" style="gap:8px;">
                <span class="badge badge-success"><span class="dot ok"></span> ${tr("Income", "دخل")}</span>
                <span class="badge badge-danger"><span class="dot err"></span> ${tr("Expenses", "مصروف")}</span>
              </div>
            </div>
            <svg viewBox="0 0 600 185" style="width:100%;height:185px;display:block;overflow:visible;">
              <defs>
                <linearGradient id="pulseIncGrad" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" stop-color="#34D399"/>
                  <stop offset="100%" stop-color="#059669" stop-opacity="0.7"/>
                </linearGradient>
                <linearGradient id="pulseExpGrad" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" stop-color="#FB7185"/>
                  <stop offset="100%" stop-color="#E11D48" stop-opacity="0.7"/>
                </linearGradient>
              </defs>
              ${[0, 1, 2, 3].map((step) => {
                const y = 22 + step * 39;
                return `<line x1="20" y1="${y}" x2="580" y2="${y}" stroke="currentColor" stroke-opacity="0.08" stroke-dasharray="4 4"/>`;
              }).join("")}
              ${months.map((m, i) => {
                const x = 36 + i * 94;
                const hInc = Math.round((m.inc / maxVal) * 114);
                const hExp = Math.round((m.exp / maxVal) * 114);
                return `
                  <g>
                    <rect class="chart-bar" x="${x}" y="${139 - Math.max(hInc, 3)}" width="21" height="${Math.max(hInc, 3)}" rx="6" fill="url(#pulseIncGrad)" style="animation-delay:${i * 45}ms;"/>
                    <rect class="chart-bar" x="${x + 25}" y="${139 - Math.max(hExp, 3)}" width="21" height="${Math.max(hExp, 3)}" rx="6" fill="url(#pulseExpGrad)" style="animation-delay:${i * 45 + 30}ms;"/>
                    <text x="${x + 23}" y="164" text-anchor="middle" fill="currentColor" opacity="0.68" font-size="11.5" font-weight="600">${m.label}</text>
                  </g>
                `;
              }).join("")}
            </svg>
          </div>

          <div class="glass-card">
            <div class="row-between" style="margin-bottom:12px;">
              <div style="font-family:var(--font-display);font-weight:800;font-size:15.5px;">${tr("Savings Ledger History", "سجل عمليات الادخار")}</div>
              ${S.savingsHistory.length > 20 ? `
                <button class="btn btn-sm" data-action="toggle-savings-history-all">${S.insightsShowAllHistory ? tr("Show Recent 20", "آخر 20 عملية") : `${tr("Show All", "عرض الكل")} (${S.savingsHistory.length})`}</button>
              ` : ""}
            </div>
            ${S.savingsHistory.length ? `
              <div class="list-stack">
                ${(S.insightsShowAllHistory ? S.savingsHistory : S.savingsHistory.slice(0, 20)).map((h, idx) => `
                  <div class="tx-row">
                    <div style="display:flex;align-items:center;gap:10px;min-width:0;flex:1;">
                      <div class="kpi-ic" style="width:36px;height:36px;border-radius:11px;flex-shrink:0;background:color-mix(in srgb,${h.fromExternal ? "var(--secondary)" : h.type === "DEPOSIT" ? "var(--success)" : "var(--warning)"} 16%,transparent);color:${h.fromExternal ? "var(--secondary)" : h.type === "DEPOSIT" ? "var(--success)" : "var(--warning)"};">${svgIcon(h.type === "DEPOSIT" ? "trending-up" : "trending-down", 15)}</div>
                      <div style="min-width:0;">
                        <div style="font-weight:700;font-size:13.5px;">${esc(h.title || h.type || "DEPOSIT")}${h.fromExternal ? ` <span class="badge" style="font-size:10.5px;padding:2px 7px;margin-inline-start:6px;">${tr("Outside Wallet", "من خارج المحفظة")}</span>` : ""}${h.note ? ` • ${esc(h.note)}` : ""}</div>
                        <div style="font-size:11.5px;color:var(--text-muted);">${fmtDateTime(h.dateMillis || h.timestampMillis)}</div>
                      </div>
                    </div>
                    <div style="display:flex;align-items:center;gap:8px;flex-shrink:0;">
                      <div class="tabular-nums" style="font-weight:800;color:${h.fromExternal ? "var(--secondary)" : h.type === "DEPOSIT" ? "var(--success)" : "var(--warning)"};">${maskStealth(esc(fmtDzd(h.amount)))}</div>
                      <button class="icon-btn" style="width:32px;height:32px;border-radius:10px;color:var(--error);" data-action="delete-savings-entry" data-id="${esc(h.id || "")}" data-idx="${idx}" title="${esc(tr("Delete entry", "حذف الحركة"))}" aria-label="${esc(tr("Delete entry", "حذف الحركة"))}">${svgIcon("trash", 14)}</button>
                    </div>
                  </div>
                `).join("")}
              </div>
            ` : `<div style="text-align:center;padding:24px;color:var(--text-muted);">${tr("No savings actions recorded yet.", "لا توجد عمليات ادخار بعد.")}</div>`}
          </div>
        </div>
      `;
    }

    export function renderAssetsVaultScreen() {
      const sum = computeFinancialSummary();
      return `
        <div class="col-gap">
          <div class="hero-card">
            <div style="font-size:11px;opacity:.88;font-weight:800;letter-spacing:.08em;text-transform:uppercase;">${tr("TOTAL SOVEREIGN ASSETS RESERVE", "إجمالي الأصول والاستثمارات")}</div>
            <div class="tabular-nums" style="font-family:var(--font-display);font-size:30px;font-weight:800;margin-top:4px;">${maskStealth(esc(fmtDzd(sum.assetsDzd)))}</div>
            <div style="font-size:12.5px;opacity:.88;margin-top:6px;">
              ${tr("Gold Valuation", "تقييم الذهب")}: <strong>${maskStealth(esc(fmtDzd(sum.gold.totalParaDzd)))}</strong> • ${tr("Crypto Valuation", "تقييم الكريبتو")}: <strong>${maskStealth(esc(fmtDzd(sum.crypto.totalDzdParallel)))}</strong>
            </div>
          </div>

          <div class="grid-2">
            <div class="glass-card col-gap" style="cursor:pointer;" data-nav="gold_asset_editor">
              <div class="row-between">
                <div style="display:flex;align-items:center;gap:10px;">
                  <div class="kpi-ic" style="width:38px;height:38px;border-radius:12px;background:color-mix(in srgb,var(--warning) 18%,transparent);color:var(--warning);">${svgIcon("landmark", 17)}</div>
                  <div style="font-family:var(--font-display);font-weight:800;font-size:16px;">${tr("Gold Holdings", "محفظة الذهب")}</div>
                </div>
                <span class="badge badge-warning">${fmtNum(sum.gold.totalGrams, 2)} g</span>
              </div>
              <div class="tabular-nums" style="font-size:23px;font-weight:800;color:var(--warning);">${maskStealth(esc(fmtDzd(sum.gold.totalParaDzd)))}</div>
              <div style="font-size:12px;color:var(--text-muted);">${tr("Official Bank Value", "القيمة البنكية")}: ${maskStealth(esc(fmtDzd(sum.gold.totalBankDzd)))}</div>
              <button class="btn btn-sm btn-primary">${tr("Manage Gold Grams", "إدارة غرامات الذهب")} ${svgIcon(S.primary.language === "ar" ? "arrow-left" : "arrow-right", 14)}</button>
            </div>

            <div class="glass-card col-gap" style="cursor:pointer;" data-nav="binance_wallet">
              <div class="row-between">
                <div style="display:flex;align-items:center;gap:10px;">
                  <div class="kpi-ic" style="width:38px;height:38px;border-radius:12px;background:color-mix(in srgb,var(--primary) 18%,transparent);color:var(--primary);">${svgIcon("coins", 17)}</div>
                  <div style="font-family:var(--font-display);font-weight:800;font-size:16px;">${tr("Binance Crypto Wallet", "محفظة بينانس الرقمية")}</div>
                </div>
                <span class="badge badge-primary">${S.binanceHoldings.length} ${tr("Coins", "عملات")}</span>
              </div>
              <div class="tabular-nums" style="font-size:23px;font-weight:800;color:var(--primary);">${maskStealth(`$${fmtNum(sum.crypto.totalUsd)} USD`)}</div>
              <div style="font-size:12px;color:var(--text-muted);">${tr("Square DZD Value", "المعادل بسعر السكوار")}: ${maskStealth(esc(fmtDzd(sum.crypto.totalDzdParallel)))}</div>
              <button class="btn btn-sm btn-primary">${tr("Open Crypto Wallet", "فتح المحفظة")} ${svgIcon(S.primary.language === "ar" ? "arrow-left" : "arrow-right", 14)}</button>
            </div>
          </div>

          <div class="glass-card row-between">
            <div style="display:flex;align-items:center;gap:12px;">
              <div class="kpi-ic" style="width:40px;height:40px;border-radius:13px;background:color-mix(in srgb,var(--cyan) 16%,transparent);color:var(--cyan);">${svgIcon("credit-card", 18)}</div>
              <div>
                <div style="font-weight:800;">${tr("International Visa & Multi-Currency Cards", "بطاقات الفيزا والتحويلات الدولية")}</div>
                <div style="font-size:12px;color:var(--text-muted);margin-top:2px;">${tr("Configure RedotPay, Bybit, Binance Card or Virtual Visa balances.", "إدارة أرصدة ريدوت باي وبايبت وبينانس.")}</div>
              </div>
            </div>
            <button class="btn btn-sm" data-nav="visa_coming_soon">${tr("Explore", "استعراض")} ${svgIcon(S.primary.language === "ar" ? "arrow-left" : "arrow-right", 13)}</button>
          </div>
        </div>
      `;
    }

    export function renderGoldEditorScreen() {
      const gold = computeGoldValuation();
      return `
        <div class="col-gap">
          <div class="hero-card row-between">
            <div>
              <div style="font-size:11px;opacity:.88;font-weight:800;letter-spacing:.08em;">${tr("GOLD PORTFOLIO (SQUARE PARALLEL)", "محفظة الذهب (سعر السكوار)")}</div>
              <div class="tabular-nums" style="font-family:var(--font-display);font-size:28px;font-weight:800;margin-top:4px;">${maskStealth(esc(fmtDzd(gold.totalParaDzd)))}</div>
              <div style="font-size:12px;opacity:.86;margin-top:4px;">${fmtNum(gold.totalGrams, 2)} g • $${fmtNum(gold.totalUsd)} USD</div>
            </div>
            <div class="row-wrap">
              <button class="btn btn-sm btn-glass" data-action="refresh-markets">${svgIcon("refresh", 14)} ${S.refreshingMarkets ? tr("Syncing...", "جاري التحديث...") : tr("Sync Gold Spot", "تحديث السعر")}</button>
              <button class="btn btn-sm btn-glass" data-action="open-modal" data-modal="gold">${svgIcon("plus", 14)} ${tr("Add Gold", "إضافة ذهب")}</button>
            </div>
          </div>

          <div class="col-gap">
            ${gold.items.length ? gold.items.map((it) => `
              <div class="glass-card row-between">
                <div style="display:flex;align-items:center;gap:12px;">
                  <div class="kpi-ic" style="width:42px;height:42px;border-radius:13px;background:color-mix(in srgb,var(--warning) 18%,transparent);color:var(--warning);font-family:var(--font-display);font-weight:800;font-size:13px;">${it.holding.karat}K</div>
                  <div>
                    <div style="font-weight:800;font-size:15px;">${fmtNum(it.holding.grams, 2)} g ${it.holding.label ? `<span style="color:var(--text-secondary);">(${esc(it.holding.label)})</span>` : ""}</div>
                    <div style="font-size:12px;color:var(--text-muted);margin-top:2px;">${tr("Per gram", "سعر الغرام")}: ${fmtDzd(it.perGramPara)} (${tr("Bank", "بنك")}: ${fmtDzd(it.perGramBank)})</div>
                  </div>
                </div>
                <div style="display:flex;align-items:center;gap:10px;">
                  <div style="text-align:right;">
                    <div class="tabular-nums" style="font-weight:800;font-size:15.5px;color:var(--warning);">${maskStealth(esc(fmtDzd(it.valPara)))}</div>
                    <div style="font-size:11px;color:var(--text-muted);">$${fmtNum(it.valUsd)} USD</div>
                  </div>
                  <button class="icon-btn" style="color:var(--error);" data-action="delete-gold" data-id="${esc(it.holding.id)}" title="${esc(tr("Delete", "حذف"))}">${svgIcon("trash", 15)}</button>
                </div>
              </div>
            `).join("") : `
              <div class="glass-card" style="text-align:center;padding:34px;color:var(--text-muted);display:flex;flex-direction:column;align-items:center;gap:10px;">
                <div class="kpi-ic" style="width:46px;height:46px;border-radius:15px;background:var(--glass-surface);color:var(--warning);">${svgIcon("landmark", 22)}</div>
                <div>${tr("No gold holdings yet. Tap + Add Gold above.", "لا توجد مدخرات ذهب بعد.")}</div>
              </div>
            `}
          </div>
        </div>
      `;
    }

    export function renderBinanceWalletScreen() {
      const crypto = computeCryptoValuation();
      return `
        <div class="col-gap">
          <div class="hero-card col-gap" style="gap:10px;">
            <div class="row-between">
              <div>
                <div style="font-size:11px;opacity:.88;font-weight:800;letter-spacing:.08em;">${tr("BINANCE SPOT PORTFOLIO", "محفظة بينانس للعملات الرقمية")}</div>
                <div class="tabular-nums" style="font-family:var(--font-display);font-size:30px;font-weight:800;margin-top:4px;">${maskStealth(`$${fmtNum(crypto.totalUsd)} USD`)}</div>
                <div style="font-size:12.5px;opacity:.88;margin-top:4px;">${tr("Square DZD", "بالدينار الموازي")}: <strong>${maskStealth(esc(fmtDzd(crypto.totalDzdParallel)))}</strong> (1$ = ${crypto.usdPara} DZD)</div>
              </div>
              <div class="row-wrap">
                <button class="btn btn-sm btn-glass" data-action="refresh-markets">${svgIcon("refresh", 14)} ${S.refreshingMarkets ? "..." : tr("Prices", "الأسعار")}</button>
                <button class="btn btn-sm btn-glass" data-action="open-modal" data-modal="crypto">${svgIcon("plus", 14)} ${tr("Add Coin", "إضافة عملة")}</button>
                <button class="btn btn-sm btn-glass" style="background:rgba(16,185,129,0.28);" data-action="open-modal" data-modal="convert">${svgIcon("repeat", 14)} USDT</button>
              </div>
            </div>
          </div>

          <div class="glass-card">
            <div style="font-family:var(--font-display);font-weight:800;font-size:15.5px;margin-bottom:12px;">${tr("Your Holdings", "أرصدتك الحالية")}</div>
            ${crypto.items.length ? `
              <div class="list-stack">
                ${crypto.items.map((it) => `
                  <div class="tx-row">
                    <div style="display:flex;align-items:center;gap:12px;">
                      <div style="width:40px;height:40px;border-radius:13px;background:${hexWithAlpha(it.spec.color, 0.2)};border:1px solid ${hexWithAlpha(it.spec.color, 0.36)};color:${it.spec.color};display:grid;place-items:center;font-weight:800;font-size:12px;">${esc(it.spec.symbol)}</div>
                      <div>
                        <div style="font-weight:800;">${esc(tr(it.spec.nameEn, it.spec.nameAr))}</div>
                        <div style="font-size:11.5px;color:var(--text-muted);margin-top:2px;">${fmtNum(it.holding.quantity, 4)} ${esc(it.spec.symbol)} • $${fmtNum(it.unitUsd, it.unitUsd < 1 ? 4 : 2)}
                          <span style="color:${it.chg24h >= 0 ? "var(--success)" : "var(--error)"};font-weight:700;">(${it.chg24h >= 0 ? "+" : ""}${fmtNum(it.chg24h, 2)}%)</span>
                        </div>
                      </div>
                    </div>
                    <div style="display:flex;align-items:center;gap:10px;">
                      <div style="text-align:right;">
                        <div class="tabular-nums" style="font-weight:800;">${maskStealth(`$${fmtNum(it.valUsd)}`)}</div>
                        <div style="font-size:11px;color:var(--text-muted);">${maskStealth(esc(fmtDzd(it.valDzd)))}</div>
                      </div>
                      <button class="icon-btn" style="color:var(--error);" data-action="delete-crypto" data-id="${esc(it.holding.id || it.holding.symbol)}" title="${esc(tr("Delete", "حذف"))}">${svgIcon("trash", 15)}</button>
                    </div>
                  </div>
                `).join("")}
              </div>
            ` : `<div style="text-align:center;padding:24px;color:var(--text-muted);">${tr("No crypto assets added yet.", "لا توجد عملات رقمية بعد.")}</div>`}
          </div>

          <div class="glass-card">
            <div style="font-family:var(--font-display);font-weight:800;font-size:15.5px;margin-bottom:12px;">${tr("Live Market Watchlist (16 Coins)", "قائمة الأسعار المباشرة (16 عملة)")}</div>
            <div class="grid-3">
              ${CRYPTO_ASSETS.map((a) => {
                const p = S.binancePrices[a.symbol];
                const price = a.stable ? 1.0 : Number(p?.priceUsd || 0);
                const chg = Number(p?.change24hPercent || 0);
                return `
                  <div class="tx-row" style="flex-direction:column;align-items:stretch;gap:4px;cursor:pointer;" data-action="quick-add-crypto" data-symbol="${a.symbol}">
                    <div class="row-between">
                      <span style="font-weight:800;color:${a.color};">${a.symbol}</span>
                      <span class="badge ${chg >= 0 ? "badge-success" : "badge-danger"}">${chg >= 0 ? "+" : ""}${fmtNum(chg, 2)}%</span>
                    </div>
                    <div style="font-size:12px;color:var(--text-secondary);">${esc(tr(a.nameEn, a.nameAr))}</div>
                    <div class="tabular-nums" style="font-weight:800;font-size:15px;margin-top:2px;">${price > 0 ? `$${fmtNum(price, price < 1 ? 4 : 2)}` : "—"}</div>
                  </div>
                `;
              }).join("")}
            </div>
          </div>
        </div>
      `;
    }

    export function renderVisaComingSoonScreen() {
      const activeIntl = normalizeCardSlot(S.activeCardSlot) === "THIRD" ? "THIRD" : "VISA";
      const activeProvId = activeIntl === "THIRD" ? S.primary.thirdCardProvider : S.primary.visaCardProvider;
      const visaSec = Boolean(S.revealedCardSecrets.VISA);
      const thirdSec = Boolean(S.revealedCardSecrets.THIRD);

      return `
        <div class="col-gap">
          <div class="grid-2">
            <div class="card-deck-item">
              ${renderBankCardVisual("VISA")}
              <div class="card-action-bar">
                <button class="btn btn-sm" data-action="open-modal" data-modal="cardEdit" data-slot="VISA">${svgIcon("edit", 14)} <span>${tr("Customize Visa", "تخصيص فيزا")}</span></button>
                <div class="row-wrap" style="gap:5px;">
                  <button class="icon-btn" style="width:32px;height:32px;border-radius:10px;" data-action="toggle-card-secret" data-slot="VISA" title="${esc(tr("Reveal / Hide", "إظهار / إخفاء"))}">${svgIcon(visaSec ? "eye-off" : "eye", 14)}</button>
                  <button class="icon-btn" style="width:32px;height:32px;border-radius:10px;" data-action="copy-card-num" data-slot="VISA" title="${esc(tr("Copy Number", "نسخ الرقم"))}">${svgIcon("copy", 14)}</button>
                  <button class="icon-btn" style="width:32px;height:32px;border-radius:10px;" data-action="flip-card" data-slot="VISA" title="${esc(tr("Flip Card", "قلب البطاقة"))}">${svgIcon("flip", 14)}</button>
                </div>
              </div>
            </div>
            <div class="card-deck-item">
              ${renderBankCardVisual("THIRD")}
              <div class="card-action-bar">
                ${S.primary.thirdCardEnabled ? `
                  <button class="btn btn-sm" data-action="open-modal" data-modal="cardEdit" data-slot="THIRD">${svgIcon("edit", 14)} <span>${tr("Customize 3rd", "تخصيص الثالثة")}</span></button>
                  <div class="row-wrap" style="gap:5px;">
                    <button class="icon-btn" style="width:32px;height:32px;border-radius:10px;" data-action="toggle-card-secret" data-slot="THIRD" title="${esc(tr("Reveal / Hide", "إظهار / إخفاء"))}">${svgIcon(thirdSec ? "eye-off" : "eye", 14)}</button>
                    <button class="icon-btn" style="width:32px;height:32px;border-radius:10px;" data-action="copy-card-num" data-slot="THIRD" title="${esc(tr("Copy Number", "نسخ الرقم"))}">${svgIcon("copy", 14)}</button>
                    <button class="icon-btn" style="width:32px;height:32px;border-radius:10px;" data-action="flip-card" data-slot="THIRD" title="${esc(tr("Flip Card", "قلب البطاقة"))}">${svgIcon("flip", 14)}</button>
                  </div>
                ` : `
                  <button class="btn btn-sm btn-primary" data-action="setup-third-card">${svgIcon("plus", 14)} <span>${tr("Setup Official 3rd Card", "تفعيل البطاقة الثالثة")}</span></button>
                `}
              </div>
            </div>
          </div>

          <div class="glass-card col-gap">
            <div class="row-between">
              <div style="display:flex;align-items:center;gap:10px;">
                <div class="kpi-ic" style="width:36px;height:36px;border-radius:11px;background:color-mix(in srgb,var(--primary) 16%,transparent);color:var(--primary);">${svgIcon("credit-card", 16)}</div>
                <div>
                  <div style="font-family:var(--font-display);font-weight:800;font-size:16px;">${tr("International Card Providers", "مزودو البطاقات العالمية")}</div>
                  <div style="font-size:11.5px;color:var(--text-muted);">${tr("Applying selection to:", "تطبيق الاختيار على:")} <strong>${activeIntl === "THIRD" ? tr("3rd Card Slot", "البطاقة الثالثة") : tr("2nd Visa Slot", "البطاقة الثانية")}</strong></div>
                </div>
              </div>
              <div class="seg-tabs">
                <button class="seg-tab ${activeIntl === "VISA" ? "active" : ""}" data-action="select-intl-slot" data-slot="VISA">${tr("2nd Card", "الثانية")}</button>
                <button class="seg-tab ${activeIntl === "THIRD" ? "active" : ""}" data-action="select-intl-slot" data-slot="THIRD">${tr("3rd Card", "الثالثة")}</button>
              </div>
            </div>
            <div class="grid-2">
              ${CARD_PROVIDERS.map((p) => {
                const isSel = String(activeProvId || "DEFAULT").toUpperCase() === p.id;
                return `
                  <div style="padding:16px;border-radius:18px;background:linear-gradient(135deg,${p.grad.join(",")});color:#fff;display:flex;justify-content:space-between;align-items:center;gap:12px;box-shadow:0 12px 28px rgba(0,0,0,0.3);border:1.5px solid ${isSel ? p.accent : "rgba(255,255,255,0.16)"};">
                    <div>
                      <div style="font-family:var(--font-display);font-weight:800;font-size:15px;">${esc(tr(p.nameEn, p.nameAr))}</div>
                      <div style="font-size:11.5px;opacity:.85;margin-top:2px;">${p.currency} • ${tr("Editable Balance & PIN Protected Secrets", "رصيد قابل للتعديل وأسرار مشفرة")}</div>
                    </div>
                    <button class="btn btn-sm ${isSel ? "btn-primary" : "btn-glass"}" data-action="use-visa-provider" data-provider="${p.id}">${isSel ? tr("Active", "مختارة") : tr("Select", "اختيار")}</button>
                  </div>
                `;
              }).join("")}
            </div>
          </div>
        </div>
      `;
    }

