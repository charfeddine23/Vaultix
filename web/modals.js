import { normalizeCardSlot } from "./card-utils.js";
import { svgIcon } from "./card-visuals.js";
import { ALGERIAN_BANKS, CARD_PROVIDERS, CRYPTO_ASSETS, EXPENSE_CATEGORIES, GOLD_KARATS, INCOME_CATEGORIES, SQUARE_CURRENCIES, SQUARE_SOURCES, VAULT_APP_PRESETS } from "./catalogs.js";
import { DEFAULT_FIREBASE_CONFIG, STORAGE_KEYS } from "./firebase.js";
import { esc, fmtDateTime, fmtDzd, fmtNum, tr } from "./helpers.js";
import { S, saveDisplayContainerState } from "./state.js";
import { hexWithAlpha } from "./theme-engine.js";

    // ------------------------------------------------------------------
    // 15. MODALS SYSTEM
    // ------------------------------------------------------------------
    export function closeModal() {
      const root = document.getElementById("modalRoot");
      if (root) root.innerHTML = "";
    }

    export function openConfirmModal(title, msg, fn, confirmLabel = "") {
      S.confirmAction = fn;
      openModal("confirm", { title, msg, confirmLabel });
    }

    export function openModal(type, ctx = {}) {
      const root = document.getElementById("modalRoot");
      if (!root) return;
      let title = "", body = "";

      if (type === "txView") {
        const tx = ctx.txId ? S.transactions.find((t) => t.id === ctx.txId) : null;
        if (!tx) return;
        const txType = tx.type || "EXPENSE";
        const isInc = txType === "INCOME";
        const list = isInc ? INCOME_CATEGORIES : EXPENSE_CATEGORIES;
        const cat = list.find((c) => c.id === tx.category) || { icon: isInc ? "💰" : "🧾", en: tx.category || "Other", ar: tx.category || "أخرى", color: "#94A3B8" };
        title = tr("Transaction Details", "تفاصيل العملية");
        body = `
          <div class="col-gap">
            <div class="seg-tabs" style="pointer-events:none;">
              <div class="seg-tab ${isInc ? "active" : ""}" style="${isInc ? "" : "opacity:.55;"}">${tr("Income", "دخل")}</div>
              <div class="seg-tab ${!isInc ? "active" : ""}" style="${!isInc ? "" : "opacity:.55;"}">${tr("Expense", "مصروف")}</div>
            </div>
            <div class="field">
              <label>${tr("Amount (DZD)", "المبلغ (دج)")}</label>
              <div class="tabular-nums" style="padding:11px 14px;border-radius:12px;background:var(--glass-surface);border:1px solid var(--border-subtle);font-weight:800;font-size:17px;color:${isInc ? "var(--success)" : "var(--error)"};">${esc(fmtDzd(tx.amount))}</div>
            </div>
            <div class="field">
              <label>${tr("Title", "العنوان")}</label>
              <div style="padding:11px 14px;border-radius:12px;background:var(--glass-surface);border:1px solid var(--border-subtle);font-weight:700;font-size:14.5px;">${esc(tx.title || "—")}</div>
            </div>
            <div class="row-between" style="padding:11px 14px;border-radius:12px;background:var(--glass-surface);border:1px solid var(--border-subtle);">
              <span style="font-size:12.5px;color:var(--text-muted);font-weight:600;">${tr("Category", "الفئة")}</span>
              <span class="badge" style="background:${hexWithAlpha(cat.color, 0.16)};border:1px solid ${hexWithAlpha(cat.color, 0.35)};color:${cat.color};">${cat.icon} ${esc(tr(cat.en, cat.ar))}</span>
            </div>
            <div class="row-between" style="padding:11px 14px;border-radius:12px;background:var(--glass-surface);border:1px solid var(--border-subtle);">
              <span style="font-size:12.5px;color:var(--text-muted);font-weight:600;">${tr("Date & Time", "التاريخ والوقت")}</span>
              <span class="tabular-nums" style="font-size:13px;font-weight:700;">${esc(fmtDateTime(tx.dateMillis))}</span>
            </div>
            ${(tx.paidFromSavings || tx.salaryCredit) ? `
              <div class="row-wrap" style="gap:6px;">
                ${tx.paidFromSavings ? `<span class="badge badge-primary">${tr("From Savings", "من الادخار")}</span>` : ""}
                ${tx.salaryCredit ? `<span class="badge badge-success">${tr("Salary", "راتب")}</span>` : ""}
              </div>
            ` : ""}
            <div class="field">
              <label>${tr("Note", "ملاحظة")}</label>
              <div style="padding:11px 14px;border-radius:12px;background:var(--glass-surface);border:1px solid var(--border-subtle);font-size:13.5px;color:${tx.note ? "var(--text-primary)" : "var(--text-muted)"};">${esc(tx.note || tr("No note", "لا توجد ملاحظة"))}</div>
            </div>
            <button type="button" class="btn btn-primary" data-action="close-modal">${tr("Close", "إغلاق")}</button>
          </div>
        `;
      } else if (type === "tx") {
        const tx = ctx.txId ? S.transactions.find((t) => t.id === ctx.txId) : null;
        const txType = tx?.type || ctx.txType || "EXPENSE";
        const cats = txType === "INCOME" ? INCOME_CATEGORIES : EXPENSE_CATEGORIES;
        title = tx ? tr("Edit Transaction", "تعديل معاملة") : (txType === "INCOME" ? tr("Add Income", "إضافة دخل") : tr("Add Expense", "إضافة مصروف"));
        body = `
          <form id="modalTxForm" class="col-gap" data-tx-id="${esc(tx?.id || "")}">
            <div class="seg-tabs">
              <button type="button" class="seg-tab ${txType === "INCOME" ? "active" : ""}" data-action="modal-switch-tx-type" data-type="INCOME">${tr("Income", "دخل")}</button>
              <button type="button" class="seg-tab ${txType === "EXPENSE" ? "active" : ""}" data-action="modal-switch-tx-type" data-type="EXPENSE">${tr("Expense", "مصروف")}</button>
            </div>
            <input type="hidden" id="mtxType" value="${txType}" />
            <div class="field"><label>${tr("Amount (DZD)", "المبلغ (دج)")}</label><input id="mtxAmount" type="number" step="0.01" min="0.01" required value="${esc(tx?.amount || "")}" /></div>
            <div class="field"><label>${tr("Title", "العنوان")}</label><input id="mtxTitle" required value="${esc(tx?.title || "")}" placeholder="${esc(tr("e.g. Groceries, Salary...", "مثال: مشتريات، راتب..."))}" /></div>
            <div class="field">
              <label>${tr("Category", "الفئة")}</label>
              <select id="mtxCat">
                ${cats.map((c) => `<option value="${c.id}" ${tx?.category === c.id ? "selected" : ""}>${c.icon} ${esc(tr(c.en, c.ar))}</option>`).join("")}
              </select>
            </div>
            <div class="field"><label>${tr("Note (optional)", "ملاحظة")}</label><input id="mtxNote" value="${esc(tx?.note || "")}" /></div>
            <button type="submit" class="btn btn-primary">${tr("Save Transaction", "حفظ المعاملة")}</button>
          </form>
        `;
      } else if (type === "debt") {
        title = tr("Add New Debt", "إضافة دين جديد");
        body = `
          <form id="modalDebtForm" class="col-gap">
            <div class="field">
              <label>${tr("Direction", "نوع الدين")}</label>
              <select id="mdbType">
                <option value="OWED_BY_ME" ${S.debtTab === "OWED_BY_ME" ? "selected" : ""}>${tr("I Owe (Owed By Me)", "دين عليّ")}</option>
                <option value="OWED_TO_ME" ${S.debtTab === "OWED_TO_ME" ? "selected" : ""}>${tr("Owed To Me", "دين لي")}</option>
              </select>
            </div>
            <div class="field"><label>${tr("Person / Entity", "الاسم / الجهة")}</label><input id="mdbPerson" required /></div>
            <div class="field"><label>${tr("Amount (DZD)", "المبلغ (دج)")}</label><input id="mdbAmount" type="number" step="0.01" min="1" required /></div>
            <div class="field"><label>${tr("Due Date", "تاريخ الاستحقاق")}</label><input id="mdbDue" type="date" value="${new Date().toISOString().slice(0, 10)}" /></div>
            <div class="row-between">
              <span>${tr("Monthly Recurring Installment", "قسط شهري متكرر")}</span>
              <input id="mdbRecur" type="checkbox" style="width:20px;height:20px;" />
            </div>
            <div class="grid-2">
              <div class="field"><label>${tr("Monthly Installment (DZD)", "مبلغ القسط")}</label><input id="mdbInstAmt" type="number" step="0.01" value="0" /></div>
              <div class="field"><label>${tr("Day of Month (1–31)", "يوم الشهر")}</label><input id="mdbInstDay" type="number" min="1" max="31" value="1" /></div>
            </div>
            <div class="field"><label>${tr("Note", "ملاحظة")}</label><input id="mdbNote" /></div>
            <button type="submit" class="btn btn-primary">${tr("Save Debt", "حفظ الدين")}</button>
          </form>
        `;
      } else if (type === "partialPay" || type === "addMoreDebt") {
        const d = S.debts.find((x) => x.id === ctx.id);
        title = type === "partialPay" ? tr("Record Partial Payment", "دفع جزء من الدين") : tr("Add More to Debt", "إضافة مبلغ للدين");
        body = `
          <form id="modalDebtAdjForm" class="col-gap" data-id="${esc(ctx.id)}" data-mode="${type}">
            <div style="font-weight:700;">${esc(d?.personName || "")} • ${tr("Current Remaining", "المتبقي الحالي")}: ${fmtDzd(d?.remainingAmount ?? d?.amount ?? 0)}</div>
            <div class="field"><label>${tr("Amount (DZD)", "المبلغ (دج)")}</label><input id="mdaAmt" type="number" step="0.01" min="1" required /></div>
            <button type="submit" class="btn btn-primary">${tr("Confirm", "تأكيد")}</button>
          </form>
        `;
      } else if (type === "cardEdit") {
        const slot = normalizeCardSlot(ctx.slot) || "CLASSIC";
        const isClassic = slot === "CLASSIC";
        const isSecond = slot === "VISA";
        const slotLabel = isClassic ? tr("Edahabia / CIB", "الذهبية / CIB") : (isSecond ? tr("Visa / Global Card", "فيزا العالمية") : tr("3rd Card", "البطاقة الثالثة"));
        title = `${tr("Customize Card", "تخصيص البطاقة")} (${slotLabel})`;
        const holder = isClassic ? S.primary.classicCardHolderName : (isSecond ? S.primary.visaCardHolderName : S.primary.thirdCardHolderName);
        const expiry = isClassic ? S.primary.classicCardExpiry : (isSecond ? S.primary.visaCardExpiry : S.primary.thirdCardExpiry);
        const num = isClassic ? S.secrets.classicCardNumber : (isSecond ? S.secrets.visaCardNumber : S.secrets.thirdCardNumber);
        const cvc = isClassic ? S.secrets.classicCardCvc : (isSecond ? S.secrets.visaCardCvc : S.secrets.thirdCardCvc);
        body = `
          <form id="modalCardForm" class="col-gap" data-slot="${slot}">
            ${isClassic ? `
              <div class="field">
                <label>${tr("Algerian Bank / Style (18)", "البنك / التصميم (18 خياراً)")}</label>
                <select id="mcStyle">
                  ${ALGERIAN_BANKS.map((b) => `<option value="${b.id}" ${b.id === S.primary.classicCardBankStyle ? "selected" : ""}>${esc(tr(b.nameEn, b.nameAr))}</option>`).join("")}
                </select>
              </div>
            ` : `
              <div class="field">
                <label>${tr("Card Provider", "مزود البطاقة")}</label>
                <select id="mcProvider">
                  ${CARD_PROVIDERS.map((p) => `<option value="${p.id}" ${p.id === (isSecond ? S.primary.visaCardProvider : S.primary.thirdCardProvider) ? "selected" : ""}>${esc(tr(p.nameEn, p.nameAr))}</option>`).join("")}
                </select>
              </div>
              <div class="field"><label>${tr("Card Balance (USD / USDT)", "رصيد البطاقة")}</label><input id="mcBal" type="number" step="0.01" min="0" value="${isSecond ? S.primary.visaCardBalance : S.primary.thirdCardBalance}" /></div>
            `}
            <div class="field"><label>${tr("Holder Name", "اسم حامل البطاقة")}</label><input id="mcHolder" value="${esc(holder || "")}" /></div>
            <div class="grid-2">
              <div class="field"><label>${tr("Card Number (AES-256 Encrypted)", "رقم البطاقة (مشفر)")}</label><input id="mcNum" value="${esc(num || "")}" placeholder="${isClassic ? "6280 2600 ..." : "4152 0000 ..."}" /></div>
              <div class="field"><label>${tr("Expiry (MM/YY)", "تاريخ الانتهاء")}</label><input id="mcExp" value="${esc(expiry || "11/29")}" /></div>
            </div>
            <div class="field"><label>${tr("CVV / CVC (AES-256 Encrypted)", "رمز الأمان CVV")}</label><input id="mcCvc" value="${esc(cvc || "")}" maxlength="4" /></div>
            <div class="row-wrap" style="justify-content:space-between;">
              <button type="submit" class="btn btn-primary" style="flex:1;">${tr("Save & Encrypt Card", "حفظ وتشفير البطاقة")}</button>
              ${slot === "THIRD" && S.primary.thirdCardEnabled ? `<button type="button" class="btn btn-danger" data-action="disable-third-card">${svgIcon("trash", 14)} ${tr("Remove 3rd Card", "إزالة الثالثة")}</button>` : ""}
            </div>
          </form>
        `;
      } else if (type === "key") {
        const k = ctx.id ? S.vaultKeys.find((x) => x.id === ctx.id) : null;
        title = k ? tr("Edit Key", "تعديل المفتاح") : tr("Add Vault Key", "إضافة مفتاح سري");
        body = `
          <form id="modalKeyForm" class="col-gap" data-id="${esc(k?.id || "")}">
            <div class="field">
              <label>${tr("App Preset (22 Apps)", "اختيار تطبيق (22)")}</label>
              <select id="mkPreset">
                ${VAULT_APP_PRESETS.map((p) => `<option value="${p.id}" ${(k?.appPresetId || "custom") === p.id ? "selected" : ""}>${esc(tr(p.en, p.ar))}</option>`).join("")}
              </select>
            </div>
            <div class="field"><label>${tr("Label", "اسم الحساب")}</label><input id="mkLabel" value="${esc(k?.label || "")}" required /></div>
            <div class="grid-2">
              <div class="field"><label>${tr("Username / Email", "اسم المستخدم / البريد")}</label><input id="mkUser" value="${esc(k?.username || "")}" /></div>
              <div class="field">
                <label>${tr("Category", "التصنيف")}</label>
                <select id="mkCat">
                  ${["APP", "BANK", "EMAIL", "PIN"].map((c) => `<option value="${c}" ${(k?.category || "APP") === c ? "selected" : ""}>${c}</option>`).join("")}
                </select>
              </div>
            </div>
            <div class="field">
              <label>${tr("Secret / Password", "كلمة المرور")}</label>
              <div style="display:flex;gap:8px;">
                <input id="mkSecret" style="flex:1;" value="${esc(k?.secretValue || "")}" required />
                <button type="button" class="btn btn-sm" data-action="gen-key-pw">${svgIcon("sparkles", 14)} ${tr("Gen 14", "توليد")}</button>
              </div>
            </div>
            <div class="field"><label>${tr("Note", "ملاحظة")}</label><input id="mkNote" value="${esc(k?.note || "")}" /></div>
            <button type="submit" class="btn btn-primary">${tr("Encrypt & Save", "تشفير وحفظ")}</button>
          </form>
        `;
      } else if (type === "ccp") {
        const c = ctx.id ? S.ccpAccounts.find((x) => x.id === ctx.id) : null;
        title = c ? tr("Edit CCP Account", "تعديل حساب بريدي") : tr("Add CCP Account", "إضافة حساب CCP");
        body = `
          <form id="modalCcpForm" class="col-gap" data-id="${esc(c?.id || "")}">
            <div class="grid-2">
              <div class="field"><label>${tr("First Name", "الاسم")}</label><input id="mccFirst" value="${esc(c?.firstName || "")}" required /></div>
              <div class="field"><label>${tr("Last Name", "اللقب")}</label><input id="mccLast" value="${esc(c?.lastName || "")}" /></div>
              <div class="field"><label>${tr("CCP Number", "رقم CCP")}</label><input id="mccNum" value="${esc(c?.ccpNumber || "")}" required /></div>
              <div class="field"><label>${tr("Clé / Key", "المفتاح")}</label><input id="mccKey" value="${esc(c?.ccpKey || "")}" /></div>
            </div>
            <div class="field"><label>${tr("20-Digit RIP", "رقم RIP كامل")}</label><input id="mccRip" value="${esc(c?.ripFull || "")}" placeholder="00799999..." /></div>
            <div class="grid-2">
              <div class="field"><label>${tr("Agency / Note", "ملاحظة / الوكالة")}</label><input id="mccAgency" value="${esc(c?.agencyNote || "")}" /></div>
              <div class="field"><label>${tr("Contact Phone", "رقم الهاتف")}</label><input id="mccPhone" value="${esc(c?.contactPhone || "")}" /></div>
            </div>
            <button type="submit" class="btn btn-primary">${tr("Encrypt & Save CCP", "حفظ وتشفير الحساب")}</button>
          </form>
        `;
      } else if (type === "savings") {
        const mode = ctx.mode || "DEPOSIT";
        const fromExt = mode === "DEPOSIT" && ctx.source === "EXTERNAL";
        title = mode === "DEPOSIT" ? tr("Deposit to Savings", "إيداع في الادخار") : mode === "WITHDRAW" ? tr("Withdraw to Cash", "سحب للسيولة") : tr("Spend Directly from Savings", "صرف مباشر من الادخار");
        body = `
          <form id="modalSavingsForm" class="col-gap" data-mode="${mode}">
            ${mode === "DEPOSIT" ? `
              <div class="field">
                <label>${tr("Deposit Source", "مصدر الإيداع")}</label>
                <input type="hidden" id="msvSource" value="${fromExt ? "EXTERNAL" : "WALLET"}" />
                <div class="pill-tabs" style="width:100%;">
                  <button type="button" class="pill-tab ${!fromExt ? "active" : ""}" style="flex:1;" data-action="modal-switch-savings-source" data-source="WALLET">${tr("From Wallet Balance", "من رصيد المحفظة")}</button>
                  <button type="button" class="pill-tab ${fromExt ? "active" : ""}" style="flex:1;" data-action="modal-switch-savings-source" data-source="EXTERNAL">${tr("Outside Wallet", "من خارج المحفظة")}</button>
                </div>
                <div id="msvSourceHint" style="font-size:12px;color:var(--text-muted);margin-top:6px;">
                  ${fromExt
                    ? tr("Added directly without reducing wallet balance or adding to Income.", "يُضاف للادخار مباشرة دون سحب من رصيدك أو إضافته للدخل.")
                    : tr("Transfers from your available wallet balance into Savings.", "يُحوّل من رصيدك المتاح إلى محفظة الادخار.")}
                </div>
              </div>
            ` : ""}
            <div class="field"><label>${tr("Amount (DZD)", "المبلغ (دج)")}</label><input id="msvAmt" type="number" step="0.01" min="1" required /></div>
            <div class="field"><label>${tr("Note / Purpose", "ملاحظة")}</label><input id="msvNote" /></div>
            <button type="submit" class="btn btn-primary">${tr("Confirm", "تأكيد")}</button>
          </form>
        `;
      } else if (type === "goal") {
        title = tr("Set Savings Goal", "تحديد هدف الادخار");
        body = `
          <form id="modalGoalForm" class="col-gap">
            <div class="field"><label>${tr("Target Goal (DZD)", "الهدف المطلوب (دج)")}</label><input id="mglAmt" type="number" step="1" min="0" value="${S.primary.savingsGoalAmount || 0}" required /></div>
            <button type="submit" class="btn btn-primary">${tr("Update Goal", "تحديث الهدف")}</button>
          </form>
        `;
      } else if (type === "salary") {
        title = tr("Smart Salary Scheduler", "جدولة الراتب الشهري");
        body = `
          <form id="modalSalaryForm" class="col-gap">
            <div class="field"><label>${tr("Monthly Salary (DZD)", "الراتب الشهري (دج)")}</label><input id="msalAmt" type="number" step="0.01" min="0" value="${S.primary.salaryAmount || 0}" required /></div>
            <div class="grid-2">
              <div class="field"><label>${tr("Payday (1–31)", "يوم الصرف")}</label><input id="msalDay" type="number" min="1" max="31" value="${S.primary.salaryPayday || 1}" required /></div>
              <div class="field"><label>${tr("Employer", "جهة العمل")}</label><input id="msalEmp" value="${esc(S.primary.salaryEmployer || "")}" /></div>
            </div>
            <div class="row-between">
              <span>${tr("Enable Auto-Credit", "تفعيل الإيداع التلقائي")}</span>
              <input id="msalAuto" type="checkbox" ${S.primary.salaryAutoCredit ? "checked" : ""} style="width:20px;height:20px;" />
            </div>
            <button type="submit" class="btn btn-primary">${tr("Save Salary Settings", "حفظ إعدادات الراتب")}</button>
          </form>
        `;
      } else if (type === "gold") {
        title = tr("Add Gold Holding", "إضافة رصيد ذهب");
        body = `
          <form id="modalGoldForm" class="col-gap">
            <div class="grid-2">
              <div class="field">
                <label>${tr("Karat", "العيار")}</label>
                <select id="mgldKarat">
                  ${GOLD_KARATS.map((g) => `<option value="${g.k}" ${g.k === 18 ? "selected" : ""}>${g.k}K (${g.purity})</option>`).join("")}
                </select>
              </div>
              <div class="field"><label>${tr("Weight (Grams)", "الوزن بالغرام")}</label><input id="mgldGrams" type="number" step="0.01" min="0.01" required /></div>
            </div>
            <div class="field"><label>${tr("Label (optional)", "وصف (اختياري)")}</label><input id="mgldLabel" placeholder="${esc(tr("e.g. Ring, Bullion...", "خاتم، سبيكة..."))}" /></div>
            <button type="submit" class="btn btn-primary">${tr("Save Gold Holding", "حفظ رصيد الذهب")}</button>
          </form>
        `;
      } else if (type === "crypto") {
        title = tr("Add Crypto Asset", "إضافة عملة رقمية");
        body = `
          <form id="modalCryptoForm" class="col-gap">
            <div class="field">
              <label>${tr("Coin (16 Major Assets)", "العملة")}</label>
              <select id="mcrSym">
                ${CRYPTO_ASSETS.map((a) => `<option value="${a.symbol}" ${ctx.symbol === a.symbol ? "selected" : ""}>${a.symbol} • ${esc(tr(a.nameEn, a.nameAr))}</option>`).join("")}
              </select>
            </div>
            <div class="field"><label>${tr("Quantity", "الكمية")}</label><input id="mcrQty" type="number" step="0.000001" min="0.000001" required /></div>
            <div class="field"><label>${tr("Note", "ملاحظة")}</label><input id="mcrNote" /></div>
            <button type="submit" class="btn btn-primary">${tr("Save Holding", "حفظ العملة")}</button>
          </form>
        `;
      } else if (type === "convert") {
        title = tr("Convert Holding to USDT", "تحويل رصيد إلى USDT");
        const convertible = S.binanceHoldings.filter((h) => h.symbol !== "USDT" && Number(h.quantity) > 0);
        if (!convertible.length) {
          body = `
            <div class="col-gap" style="text-align:center;padding:12px 4px;">
              <div style="color:var(--text-muted);font-size:13.5px;">${tr("No non-USDT crypto holdings available to convert.", "لا توجد عملات رقمية (غير USDT) متاحة للتحويل.")}</div>
              <button type="button" class="btn btn-primary" data-action="close-modal">${tr("OK", "حسناً")}</button>
            </div>
          `;
        } else {
          const first = convertible[0];
          const unit = Number(S.binancePrices[first.symbol]?.priceUsd || 0);
          const estUsdt = Number(first.quantity || 0) * unit;
          body = `
            <form id="modalConvertForm" class="col-gap">
              <div class="field">
                <label>${tr("Source Holding", "العملة المراد تحويلها")}</label>
                <select id="mcvSym">
                  ${convertible.map((h) => `<option value="${esc(h.symbol)}">${esc(h.symbol)} (${fmtNum(h.quantity, 6)})</option>`).join("")}
                </select>
              </div>
              <div id="mcvPreview" class="glass-card" style="padding:12px 14px;text-align:center;font-size:13.5px;font-weight:700;">
                ${unit > 0
                  ? `${tr("Estimated Output", "القيمة التقديرية")}: <span class="tabular-nums" style="color:var(--success);">${fmtNum(estUsdt, 2)} USDT</span>`
                  : `<span style="color:var(--warning);">${tr("Live spot price will be synced before converting.", "سيتم جلب السعر المباشر قبل التحويل.")}</span>`}
              </div>
              <button type="submit" class="btn btn-primary">${tr("Convert All to USDT at Live Spot", "تحويل الكل لـ USDT بالسعر المباشر")}</button>
            </form>
          `;
        }
      } else if (type === "squareCalc") {
        title = tr("Square DZD Converter", "حاسبة السكوار والذهب");
        const fxList = (S.squareSnapshot?.currencies?.length ? S.squareSnapshot.currencies : SQUARE_CURRENCIES.map((c) => ({ code: c.code, parallelSellDzd: c.defSell, bankRateDzd: c.defBank })));
        const initAmt = Number.isFinite(Number(S.squareCalcAmt)) ? Number(S.squareCalcAmt) : 100;
        const initCur = fxList.some((c) => c.code === S.squareCalcCur) ? S.squareCalcCur : fxList[0]?.code;
        body = `
          <div class="col-gap">
            <div class="grid-2">
              <div class="field"><label>${tr("Amount", "المبلغ")}</label><input id="calcAmt" type="number" step="0.01" value="${esc(initAmt)}" /></div>
              <div class="field">
                <label>${tr("Currency", "العملة")}</label>
                <select id="calcCur">${fxList.map((c) => `<option value="${c.code}" data-sell="${c.parallelSellDzd}" data-bank="${c.bankRateDzd}" ${c.code === initCur ? "selected" : ""}>${c.code} (${c.parallelSellDzd} DZD)</option>`).join("")}</select>
              </div>
            </div>
            <div id="calcResult" class="glass-card" style="font-weight:800;font-size:16px;text-align:center;"></div>
          </div>
        `;
      } else if (type === "squareSources") {
        title = tr("Square Data Sources (18) & Sync Interval", "مصادر السكوار (18 مصدراً) وفترة التحديث");
        body = `
          <form id="modalSourcesForm" class="col-gap">
            <div class="field">
              <label>${tr("Auto-Refresh Interval", "فترة التحديث التلقائي")}</label>
              <select id="msrcInt">
                ${[[5, "5 min"], [15, "15 min"], [30, "30 min"], [60, "1 hr"], [180, "3 hr"], [360, "6 hr"], [720, "12 hr"], [1440, "24 hr"], [0, "Manual Only"]].map(([v, l]) => `<option value="${v}" ${Number(S.assets.squareSyncIntervalMinutes) === v ? "selected" : ""}>${l}</option>`).join("")}
              </select>
            </div>
            <div style="max-height:260px;overflow-y:auto;" class="col-gap">
              ${SQUARE_SOURCES.map((s) => `
                <label class="row-between" style="padding:8px 10px;border-radius:10px;background:var(--glass-surface);cursor:pointer;">
                  <span><b>${esc(tr(s.en, s.ar))}</b> <span style="font-size:11px;color:var(--text-muted);">(${s.cat} • ${s.domain})</span></span>
                  <input type="checkbox" class="src-chk" value="${s.id}" ${S.squareEnabledSourceIds.includes(s.id) ? "checked" : ""} style="width:18px;height:18px;" />
                </label>
              `).join("")}
            </div>
            <button type="submit" class="btn btn-primary">${tr("Save Sources", "حفظ المصادر")}</button>
          </form>
        `;
      } else if (type === "emailAuth") {
        title = tr("Sign In or Create Account", "تسجيل الدخول أو إنشاء حساب");
        body = `
          <form id="modalEmailAuthForm" class="col-gap">
            <div class="field"><label>${tr("Email", "البريد الإلكتروني")}</label><input id="meEmail" type="email" required /></div>
            <div class="field"><label>${tr("Password", "كلمة المرور")}</label><input id="mePass" type="password" minlength="6" required /></div>
            <div class="row-wrap">
              <button type="submit" class="btn btn-primary" data-mode="signin">${tr("Sign In", "دخول")}</button>
              <button type="button" class="btn" data-action="email-register">${tr("Create Account", "إنشاء حساب")}</button>
            </div>
          </form>
        `;
      } else if (type === "pinSetup") {
        title = tr("Set Web Vault PIN", "تعيين رمز PIN للخزينة");
        body = `
          <form id="modalPinForm" class="col-gap">
            <div class="field"><label>${tr("New PIN (4+ chars)", "رمز PIN الجديد")}</label><input id="mpPin1" type="password" minlength="4" required /></div>
            <div class="field"><label>${tr("Confirm PIN", "تأكيد الرمز")}</label><input id="mpPin2" type="password" minlength="4" required /></div>
            <button type="submit" class="btn btn-primary">${tr("Lock with AES-256-GCM", "تفعيل التشفير والقفل")}</button>
          </form>
        `;
      } else if (type === "backupPass") {
        const modeLabel = ctx.mode === "IMPORT_FILE"
          ? tr("Decrypt & Restore File", "فك التشفير والاستعادة")
          : ctx.mode === "CLOUD_RESTORE"
          ? tr("Decrypt & Restore Cloud", "استعادة من السحابة")
          : ctx.mode === "CLOUD_PUSH"
          ? tr("Encrypt & Push Cloud", "تشفير ورفع للسحابة")
          : tr("Encrypt & Export .vaultix", "تشفير وتصدير الملف");
        title = tr("Backup Encryption Passphrase", "كلمة مرور النسخة المشفرة");
        body = `
          <form id="modalBackupPassForm" class="col-gap" data-mode="${ctx.mode}">
            <div class="field"><label>${tr("Passphrase (PBKDF2 120k + AES-256-GCM)", "كلمة المرور")}</label><input id="mbpPass" type="password" minlength="4" required /></div>
            <button type="submit" class="btn btn-primary">${modeLabel}</button>
          </form>
        `;
      } else if (type === "confirm") {
        title = ctx.title || tr("Confirm Action", "تأكيد الإجراء");
        body = `
          <div class="col-gap">
            <div style="font-size:13.5px;color:var(--text-secondary);line-height:1.6;">${esc(ctx.msg || tr("Are you sure you want to continue?", "هل أنت متأكد من المتابعة؟"))}</div>
            <div class="row-wrap" style="justify-content:flex-end;">
              <button type="button" class="btn" data-action="close-modal">${tr("Cancel", "إلغاء")}</button>
              <button type="button" class="btn btn-danger" data-action="confirm-yes">${esc(ctx.confirmLabel || tr("Confirm Delete", "تأكيد الحذف"))}</button>
            </div>
          </div>
        `;
      } else if (type === "smsLogAddTo") {
        const snap = S.smsBalanceHistory.find((x) => x.id === ctx.id);
        const effDelta = ctx.delta !== "" && ctx.delta !== undefined ? Number(ctx.delta) : null;
        const amt = snap?.hasTransaction && Number(snap.transactionAmount || 0) > 0
          ? Number(snap.transactionAmount)
          : (effDelta !== null ? Math.abs(effDelta) : 0);
        const defType = snap?.hasTransaction
          ? (snap.isExpense ? "EXPENSE" : "INCOME")
          : ((effDelta ?? 0) >= 0 ? "INCOME" : "EXPENSE");
        title = "Add To";
        body = `
          <form id="modalSmsLogAddForm" class="col-gap" data-id="${esc(ctx.id || "")}" data-amt="${amt}">
            <div style="font-weight:800;font-size:15px;" class="tabular-nums">${fmtDzd(amt)}</div>
            <div class="field">
              <label>${tr("Type", "النوع")}</label>
              <select id="mslaType">
                <option value="EXPENSE" ${defType === "EXPENSE" ? "selected" : ""}>${tr("Expense", "مصروف")}</option>
                <option value="INCOME" ${defType === "INCOME" ? "selected" : ""}>${tr("Income", "دخل")}</option>
              </select>
            </div>
            <div class="field">
              <label>${tr("Category", "الفئة")}</label>
              <select id="mslaCat">
                ${[...EXPENSE_CATEGORIES, ...INCOME_CATEGORIES].filter((c, i, a) => a.findIndex((x) => x.id === c.id) === i).map((c) => `<option value="${c.id}" ${c.id === (defType === "EXPENSE" ? "other" : "transfer") ? "selected" : ""}>${c.icon} ${esc(tr(c.en, c.ar))}</option>`).join("")}
              </select>
            </div>
            <div class="field"><label>${tr("Reason / Source (optional)", "السبب / الجهة (اختياري)")}</label><input id="mslaTitle" placeholder="${esc(tr("e.g. Store, Salary...", "مثال: متجر، تحويل..."))}" /></div>
            <button type="submit" class="btn btn-primary">Add To</button>
          </form>
        `;
      } else if (type === "fbConfig") {
        title = tr("Firebase Web Config Override", "تعديل إعدادات Firebase");
        const cur = localStorage.getItem(STORAGE_KEYS.CONFIG_OVERRIDE) || JSON.stringify(DEFAULT_FIREBASE_CONFIG, null, 2);
        body = `
          <form id="modalFbCfgForm" class="col-gap">
            <div class="field"><label>firebaseConfig JSON</label><textarea id="mfbJson" rows="7" class="mono">${esc(cur)}</textarea></div>
            <div class="row-wrap">
              <button type="submit" class="btn btn-primary">${tr("Save & Reload", "حفظ وإعادة التشغيل")}</button>
              <button type="button" class="btn btn-danger" data-action="reset-fb-cfg">${tr("Reset Default", "استعادة الافتراضي")}</button>
            </div>
          </form>
        `;
      }

      root.innerHTML = `
        <div class="modal-backdrop" id="activeModalBackdrop">
          <div class="modal-sheet">
            <div class="row-between" style="margin-bottom:14px;">
              <div id="modalHeaderTitle" style="font-weight:900;font-size:16px;">${esc(title)}</div>
              <button type="button" class="icon-btn" style="width:36px;height:36px;" data-action="close-modal" aria-label="Close">${svgIcon("x", 16)}</button>
            </div>
            ${body}
          </div>
        </div>
      `;
      if (type === "squareCalc") updateSquareCalc();
    }

    export function updateSquareCalc() {
      const rawAmt = document.getElementById("calcAmt")?.value;
      const amt = Number(rawAmt || 0);
      const sel = document.getElementById("calcCur");
      const out = document.getElementById("calcResult");
      if (!sel || !out) return;
      const opt = sel.options[sel.selectedIndex];
      const sell = Number(opt?.dataset.sell || 0);
      const bank = Number(opt?.dataset.bank || 0);
      if (Number.isFinite(amt) && amt >= 0) S.squareCalcAmt = amt;
      if (sel.value) S.squareCalcCur = sel.value;
      saveDisplayContainerState();
      out.innerHTML = `
        <div>${tr("Square Parallel", "سعر السكوار")}: <span style="color:var(--primary);">${fmtDzd(amt * sell)}</span></div>
        <div style="font-size:12.5px;color:var(--text-muted);margin-top:4px;">${tr("Official Bank", "السعر البنكي")}: ${fmtDzd(amt * bank)}</div>
      `;
    }

