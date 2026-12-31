import { goBack, navigate, normalizeCardSlot, parseCardHubOrder } from "./card-utils.js";
import { EXPENSE_CATEGORIES, INCOME_CATEGORIES } from "./catalogs.js";
import { deleteDebtDoc, deleteTransactionDoc, pushAssetsSettings, pushDebtDoc, pushPrimarySettings, pushTransactionDoc } from "./cloud-sync-ops.js";
import { copyText, docIdForTx, esc, fmtDzd, nextNumericRecordId, showToast, tr, uidGen } from "./helpers.js";
import { refreshAllMarkets } from "./markets.js";
import { closeModal, openConfirmModal, openModal } from "./modals.js";
import { render } from "./router.js";
import { renderSidebar } from "./shell.js";
import { S, saveDisplayContainerState } from "./state.js";
import { applyTheme } from "./theme-engine.js";

    export async function handleHubAndFinanceClick(act, actEl) {
      if (act === "toggle-drawer") {
        S.drawerOpen = !S.drawerOpen;
        if (!S.drawerOpen) S.drawerSettingsRoute = null;
        renderSidebar();
        return true;
      }
      if (act === "drawer-back") {
        const parent = actEl.dataset.parent || "";
        S.drawerSettingsRoute = parent || null;
        renderSidebar();
        return true;
      }
      if (act === "dock-context-fab") {
        if (S.route === "square") { await refreshAllMarkets(true); return true; }
        if (S.route === "keys") { openModal("key"); return true; }
        if (S.route === "ccps") { openModal("ccp"); return true; }
        if (S.route === "debts") { openModal("debt"); return true; }
        if (S.route === "income") { openModal("tx", { txType: "INCOME" }); return true; }
        if (S.route === "expenses" || S.route === "dashboard") { openModal("tx", { txType: "EXPENSE" }); return true; }
        if (S.route === "cards_hub") {
          if (!S.primary.thirdCardEnabled) {
            S.primary.thirdCardEnabled = true;
            await pushPrimarySettings();
            render();
            openModal("cardEdit", { slot: "THIRD" });
          } else {
            openModal("cardEdit", { slot: "CLASSIC" });
          }
          return true;
        }
        return true;
      }
      if (act === "go-back") { goBack(); return true; }
      if (act === "close-modal") { closeModal(); return true; }
      if (act === "copy-text") { copyText(actEl.dataset.val); return true; }

      if (act === "open-modal") {
        openModal(actEl.dataset.modal, {
          slot: actEl.dataset.slot,
          id: actEl.dataset.id,
          txType: actEl.dataset.txType,
          mode: actEl.dataset.mode,
          symbol: actEl.dataset.symbol
        });
        return true;
      }
      if (act === "toggle-hero-stealth") {
        S.primary.stealthMode = !S.primary.stealthMode;
        if (S.primary.stealthMode) S.revealedCardSecrets = {};
        applyTheme();
        await pushPrimarySettings();
        render(); return true;
      }
      if (act === "flip-card") {
        const s = normalizeCardSlot(actEl.dataset.slot) || "CLASSIC";
        S.flippedCardSlot = S.flippedCardSlot === s ? null : s;
        saveDisplayContainerState();
        render(); return true;
      }
      if (act === "toggle-card-secret") {
        const s = normalizeCardSlot(actEl.dataset.slot) || "CLASSIC";
        S.revealedCardSecrets[s] = !S.revealedCardSecrets[s];
        render(); return true;
      }
      if (act === "copy-card-num") {
        const s = normalizeCardSlot(actEl.dataset.slot) || "CLASSIC";
        const realNum = s === "CLASSIC" ? S.secrets.classicCardNumber : (s === "VISA" ? S.secrets.visaCardNumber : S.secrets.thirdCardNumber);
        if (!String(realNum || "").trim()) { showToast(tr("No card number saved yet. Tap Customize to add it.", "لا يوجد رقم بطاقة محفوظ بعد. اضغط تخصيص لإضافته.")); return true; }
        copyText(realNum, tr("Card Number", "رقم البطاقة")); return true;
      }
      if (act === "copy-card-cvc") {
        const s = normalizeCardSlot(actEl.dataset.slot) || "CLASSIC";
        const realCvc = s === "CLASSIC" ? S.secrets.classicCardCvc : (s === "VISA" ? S.secrets.visaCardCvc : S.secrets.thirdCardCvc);
        if (!String(realCvc || "").trim()) { showToast(tr("No CVC saved yet.", "لا يوجد رمز أمان محفوظ بعد.")); return true; }
        copyText(realCvc, "CVC"); return true;
      }
      if (act === "enter-card") {
        S.activeCardSlot = normalizeCardSlot(actEl.dataset.slot) || "CLASSIC";
        saveDisplayContainerState();
        if (S.activeCardSlot === "CLASSIC") navigate("dashboard");
        else navigate("visa_coming_soon");
        return true;
      }
      if (act === "setup-third-card") {
        S.primary.thirdCardEnabled = true;
        S.activeCardSlot = "THIRD";
        saveDisplayContainerState();
        await pushPrimarySettings();
        render();
        openModal("cardEdit", { slot: "THIRD" });
        return true;
      }
      if (act === "enable-third-card") {
        S.primary.thirdCardEnabled = true;
        await pushPrimarySettings();
        render(); return true;
      }
      if (act === "disable-third-card") {
        openConfirmModal(tr("Remove 3rd Card?", "إزالة البطاقة الثالثة؟"), tr("This hides the 3rd card slot until re-enabled.", "سيتم إخفاء البطاقة الثالثة حتى تعيد تفعيلها."), async () => {
          S.primary.thirdCardEnabled = false;
          if (S.activeCardSlot === "THIRD") {
            S.activeCardSlot = "CLASSIC";
            saveDisplayContainerState();
          }
          await pushPrimarySettings();
          render();
        });
        return true;
      }
      if (act === "select-intl-slot") {
        S.activeCardSlot = normalizeCardSlot(actEl.dataset.slot) === "THIRD" ? "THIRD" : "VISA";
        saveDisplayContainerState();
        render(); return true;
      }
      if (act === "move-card") {
        const order = parseCardHubOrder(S.primary.cardHubOrderJson);
        const s = normalizeCardSlot(actEl.dataset.slot);
        const idx = order.indexOf(s);
        const dir = Number(actEl.dataset.dir || 0);
        const target = idx + dir;
        if (idx >= 0 && target >= 0 && target < order.length) {
          [order[idx], order[target]] = [order[target], order[idx]];
          S.primary.cardHubOrderJson = JSON.stringify(order);
          await pushPrimarySettings();
          render();
        }
        return true;
      }
      if (act === "use-visa-provider") {
        if (normalizeCardSlot(S.activeCardSlot) === "THIRD") {
          S.primary.thirdCardEnabled = true;
          S.primary.thirdCardProvider = actEl.dataset.provider;
        } else {
          S.primary.visaCardProvider = actEl.dataset.provider;
        }
        await pushPrimarySettings();
        render(); return true;
      }
      if (act === "credit-salary-now") {
        if (S.primary.salaryAmount > 0) {
          const tx = {
            id: docIdForTx(nextNumericRecordId()), type: "INCOME", amount: Number(S.primary.salaryAmount),
            category: "salary", title: S.primary.salaryEmployer || tr("Monthly Salary", "الراتب الشهري"),
            note: tr("Credited via Salary Scheduler", "أضيف من مجدول الراتب"),
            dateMillis: Date.now(), salaryCredit: true, paidFromSavings: false
          };
          S.transactions.unshift(tx);
          await pushTransactionDoc(tx);
          showToast(tr("Salary credited", "تم إيداع الراتب"));
          render();
        }
        return true;
      }
      if (act === "view-tx") { openModal("txView", { txId: actEl.dataset.id }); return true; }
      if (act === "edit-tx") { openModal("tx", { txId: actEl.dataset.id }); return true; }
      if (act === "delete-tx") {
        const txId = actEl.dataset.id;
        openConfirmModal(tr("Delete Transaction?", "حذف المعاملة؟"), tr("This transaction will be permanently deleted.", "سيتم حذف هذه المعاملة نهائياً."), async () => {
          const idx = S.transactions.findIndex((t) => t.id === txId);
          if (idx >= 0) {
            const removed = S.transactions.splice(idx, 1)[0];
            if (removed.paidFromSavings) {
              const rAmt = Number(removed.amount || 0);
              if (Number.isFinite(rAmt) && rAmt > 0) {
                S.primary.savingsWalletBalance = Number(S.primary.savingsWalletBalance || 0) + rAmt;
                const refundTitle = tr(
                  `Refunded Deleted Expense: ${removed.title || ""}`.slice(0, 80),
                  `استرجاع مصروف ملغى: ${removed.title || ""}`.slice(0, 80)
                );
                if (!Array.isArray(S.savingsHistory)) S.savingsHistory = [];
                S.savingsHistory.unshift({
                  id: uidGen(),
                  type: "DEPOSIT",
                  amount: rAmt,
                  title: refundTitle,
                  note: removed.note || "",
                  fromExternal: false,
                  dateMillis: Date.now()
                });
                S.savingsHistory = S.savingsHistory.slice(0, 40);
                S.primary.savingsHistoryJson = JSON.stringify(S.savingsHistory);
                await pushPrimarySettings();
                showToast(tr(
                  `Deleted expense and refunded ${fmtDzd(rAmt)} to Savings Wallet ✓`,
                  `تم حذف المصروف وإرجاع ${fmtDzd(rAmt)} إلى محفظة الادخار ✓`
                ));
              }
            }
            await deleteTransactionDoc(removed.id);
            render();
          }
        });
        return true;
      }
      if (act === "modal-switch-tx-type") {
        const nextType = actEl.dataset.type === "INCOME" ? "INCOME" : "EXPENSE";
        const typeInp = document.getElementById("mtxType");
        const catSel = document.getElementById("mtxCat");
        const hdr = document.getElementById("modalHeaderTitle");
        const form = document.getElementById("modalTxForm");
        if (typeInp && catSel) {
          typeInp.value = nextType;
          const cats = nextType === "INCOME" ? INCOME_CATEGORIES : EXPENSE_CATEGORIES;
          catSel.innerHTML = cats.map((c) => `<option value="${c.id}">${c.icon} ${esc(tr(c.en, c.ar))}</option>`).join("");
          form?.querySelectorAll('[data-action="modal-switch-tx-type"]').forEach((b) => b.classList.toggle("active", b.dataset.type === nextType));
          if (hdr && !form?.dataset.txId) {
            hdr.textContent = nextType === "INCOME" ? tr("Add Income", "إضافة دخل") : tr("Add Expense", "إضافة مصروف");
          }
        }
        return true;
      }
      if (act === "modal-switch-savings-source") {
        const nextSrc = actEl.dataset.source === "EXTERNAL" ? "EXTERNAL" : "WALLET";
        const srcInp = document.getElementById("msvSource");
        const hintEl = document.getElementById("msvSourceHint");
        const form = document.getElementById("modalSavingsForm");
        if (srcInp) {
          srcInp.value = nextSrc;
          form?.querySelectorAll('[data-action="modal-switch-savings-source"]').forEach((b) => b.classList.toggle("active", b.dataset.source === nextSrc));
          if (hintEl) {
            hintEl.textContent = nextSrc === "EXTERNAL"
              ? tr("Added directly without reducing wallet balance or adding to Income.", "يُضاف للادخار مباشرة دون سحب من رصيدك أو إضافته للدخل.")
              : tr("Transfers from your available wallet balance into Savings.", "يُحوّل من رصيدك المتاح إلى محفظة الادخار.");
          }
        }
        return true;
      }
      if (act === "tx-cat-filter") {
        const t = actEl.dataset.txType === "INCOME" ? "INCOME" : "EXPENSE";
        const cat = actEl.dataset.cat || "ALL";
        if (t === "INCOME") S.txCatIncome = cat;
        else S.txCatExpense = cat;
        saveDisplayContainerState();
        render(); return true;
      }
      if (act === "toggle-savings-history-all") {
        S.insightsShowAllHistory = !S.insightsShowAllHistory;
        saveDisplayContainerState();
        render(); return true;
      }
      if (act === "delete-savings-entry") {
        const entryId = actEl.dataset.id || "";
        const entryIdx = Number(actEl.dataset.idx);
        const foundIdx = entryId
          ? S.savingsHistory.findIndex((h) => h && h.id === entryId)
          : (Number.isInteger(entryIdx) && entryIdx >= 0 && entryIdx < S.savingsHistory.length ? entryIdx : -1);
        if (foundIdx < 0) return true;
        const target = S.savingsHistory[foundIdx];
        const amt = Number(target.amount || 0);
        const isDeposit = (target.type || "DEPOSIT") === "DEPOSIT";
        const fmtAmt = fmtDzd(amt);
        const msg = isDeposit
          ? tr(
              `This entry will be deleted and ${fmtAmt} will be subtracted from your savings total.`,
              `سيتم حذف هذه الحركة وخصم ${fmtAmt} من مجموع الادخار.`
            )
          : tr(
              `This entry will be deleted and ${fmtAmt} will be restored to your savings total.`,
              `سيتم حذف هذه الحركة وإرجاع ${fmtAmt} إلى مجموع الادخار.`
            );
        openConfirmModal(tr("Delete Savings Entry?", "حذف حركة الادخار؟"), msg, async () => {
          const removeIdx = entryId
            ? S.savingsHistory.findIndex((h) => h && h.id === entryId)
            : foundIdx;
          if (removeIdx < 0 || removeIdx >= S.savingsHistory.length) return;
          const removed = S.savingsHistory.splice(removeIdx, 1)[0];
          const rAmt = Number(removed.amount || 0);
          const hasLinkedTx = (removed.type || "DEPOSIT") === "SPEND" && Boolean(removed.linkedTransactionId);
          const linkedIdx = hasLinkedTx ? S.transactions.findIndex((t) => t && t.id === removed.linkedTransactionId) : -1;
          const shouldRestore = !hasLinkedTx || linkedIdx >= 0;
          let toastAmt = Number.isFinite(rAmt) && rAmt > 0 ? rAmt : 0;
          if (toastAmt > 0) {
            if ((removed.type || "DEPOSIT") === "DEPOSIT") {
              const prevWallet = Number(S.primary.savingsWalletBalance || 0);
              const nextWallet = Math.max(0, prevWallet - toastAmt);
              toastAmt = Math.max(0, prevWallet - nextWallet);
              S.primary.savingsWalletBalance = nextWallet;
              if (removed.fromExternal) {
                S.primary.savingsExternalBalance = Math.max(0, Number(S.primary.savingsExternalBalance || 0) - rAmt);
              }
            } else if (shouldRestore) {
              S.primary.savingsWalletBalance = Number(S.primary.savingsWalletBalance || 0) + toastAmt;
            } else {
              toastAmt = 0;
            }
          }
          if (linkedIdx >= 0) {
            S.transactions.splice(linkedIdx, 1);
            await deleteTransactionDoc(removed.linkedTransactionId);
          }
          S.primary.savingsHistoryJson = JSON.stringify(S.savingsHistory);
          await pushPrimarySettings();
          showToast(
            (removed.type || "DEPOSIT") === "DEPOSIT"
              ? tr(`Deleted entry and subtracted ${fmtDzd(toastAmt)} from savings total ✓`, `تم حذف الرصيد وخصم ${fmtDzd(toastAmt)} من مجموع الادخار ✓`)
              : (toastAmt > 0
                ? tr(`Deleted movement and restored ${fmtDzd(toastAmt)} to savings total ✓`, `تم حذف الحركة وإرجاع ${fmtDzd(toastAmt)} إلى مجموع الادخار ✓`)
                : tr("Deleted movement from savings history (linked expense was already removed and refunded) ✓", "تم حذف الحركة من سجل الادخار (المصروف المرتبط محذوف ومُسترجع مسبقاً) ✓"))
          );
          render();
        });
        return true;
      }
      if (act === "reset-savings") {
        const currentTotal = Number(S.primary.savingsWalletBalance || 0);
        const fmtTotal = fmtDzd(currentTotal);
        openConfirmModal(
          tr("Reset Total Reserved Savings?", "تصفير إجمالي الرصيد المدّخر؟"),
          tr(
            `This will reset Total Reserved Savings (${fmtTotal}) to 0 and clear the savings ledger history. Wallet-funded savings will return to your available balance. Gold & Crypto assets are unaffected.`,
            `سيتم تصفير إجمالي الرصيد المدّخر (${fmtTotal}) ومسح سجل حركات الادخار. ستعود المبالغ المحولة من المحفظة إلى الرصيد المتاح دون التأثير على الذهب أو الكريبتو.`
          ),
          async () => {
            S.primary.savingsWalletBalance = 0;
            S.primary.savingsExternalBalance = 0;
            S.savingsHistory = [];
            S.primary.savingsHistoryJson = "[]";
            await pushPrimarySettings();
            showToast(tr("Total Reserved Savings reset to 0 ✓", "تم تصفير إجمالي الرصيد المدّخر بنجاح ✓"));
            render();
          }
        );
        return true;
      }
      if (act === "toggle-sms-archive-all") {
        S.smsShowAllArchive = !S.smsShowAllArchive;
        saveDisplayContainerState();
        render(); return true;
      }
      if (act === "debt-tab") { S.debtTab = actEl.dataset.tab === "OWED_TO_ME" ? "OWED_TO_ME" : "OWED_BY_ME"; saveDisplayContainerState(); render(); return true; }
      if (act === "toggle-debt-paid") { S.debtShowPaid = !S.debtShowPaid; saveDisplayContainerState(); render(); return true; }
      if (act === "settle-debt") {
        const d = S.debts.find((x) => x.id === actEl.dataset.id);
        if (d) {
          d.paid = true; d.remainingAmount = 0; d.paidDateMillis = Date.now();
          await pushDebtDoc(d);
          render();
        }
        return true;
      }
      if (act === "delete-debt") {
        const debtId = actEl.dataset.id;
        openConfirmModal(tr("Delete Debt?", "حذف الدين؟"), tr("Are you sure you want to delete this debt record?", "هل أنت متأكد من حذف هذا الدين؟"), async () => {
          const idx = S.debts.findIndex((x) => x.id === debtId);
          if (idx >= 0) { const rm = S.debts.splice(idx, 1)[0]; await deleteDebtDoc(rm.id); render(); }
        });
        return true;
      }
      if (act === "clear-settled-debts") {
        const toDel = S.debts.filter((d) => d.paid);
        if (!toDel.length) { showToast(tr("No settled debts to clear", "لا توجد ديون مسددة للمسح")); return true; }
        openConfirmModal(tr("Clear Settled Debts?", "مسح الديون المسددة؟"), tr("Remove all settled debt entries permanently?", "سيتم حذف جميع الديون المسددة نهائياً."), async () => {
          S.debts = S.debts.filter((d) => !d.paid);
          for (const d of toDel) await deleteDebtDoc(d.id);
          render();
        });
        return true;
      }
      if (act === "refresh-markets") { await refreshAllMarkets(true); return true; }
      if (act === "delete-gold") {
        const gid = actEl.dataset.id;
        openConfirmModal(tr("Delete Gold Holding?", "حذف رصيد الذهب؟"), tr("Remove this gold holding from your portfolio?", "هل تريد حذف هذا السجل من محفظة الذهب؟"), async () => {
          S.goldHoldings = S.goldHoldings.filter((h) => h.id !== gid);
          S.assets.goldAssetHoldingsJson = JSON.stringify(S.goldHoldings);
          S.primary.goldAssetHoldingsJson = S.assets.goldAssetHoldingsJson;
          await pushAssetsSettings();
          await pushPrimarySettings();
          render();
        });
        return true;
      }
      if (act === "quick-add-crypto") { openModal("crypto", { symbol: actEl.dataset.symbol }); return true; }
      if (act === "delete-crypto") {
        const cid = actEl.dataset.id;
        openConfirmModal(tr("Delete Crypto Asset?", "حذف العملة الرقمية؟"), tr("Remove this holding from Binance Wallet?", "هل تريد حذف هذه العملة من المحفظة؟"), async () => {
          S.binanceHoldings = S.binanceHoldings.filter((h) => (h.id || h.symbol) !== cid);
          S.assets.binanceHoldingsJson = JSON.stringify(S.binanceHoldings);
          S.primary.binanceHoldingsJson = S.assets.binanceHoldingsJson;
          await pushAssetsSettings();
          await pushPrimarySettings();
          render();
        });
        return true;
      }
      return false;
    }
