import { applyRestoredPayload, buildBackupPayload } from "./backup.js";
import { normalizeCardSlot } from "./card-utils.js";
import { WILAYAS_DZ } from "./catalogs.js";
import { pushAssetsSettings, pushCloudSecrets, pushDebtDoc, pushPrimarySettings, pushSmsSyncSettings, pushTransactionDoc, pushVaultixState, writeWithMeta } from "./cloud-sync-ops.js";
import { devIsValidEmail, devNormalizeEmail, runAutoAddSmsTaxes } from "./cloud-sync-telemetry.js";
import { vaultCrypto } from "./crypto.js";
import { STORAGE_KEYS, VALID_DEBT_SORTS, VALID_TX_SORTS, doc, getDoc, signInWithEmailAndPassword } from "./firebase.js";
import { clamp, docIdForDebt, docIdForTx, esc, fmtDzd, fmtNum, nextNumericRecordId, normalizeAvatarBase64, showToast, tr, uidGen } from "./helpers.js";
import { refreshAllMarkets } from "./markets.js";
import { closeModal, openModal, updateSquareCalc } from "./modals.js";
import { render } from "./router.js";
import { renderTxListHtml } from "./screens-hub.js";
import { renderCcpsListHtml, renderKeysListHtml, renderSquareFxGridHtml } from "./screens-vaults.js";
import { S, canonicalSmsKey, normalizeProcessedSmsKeys, saveDisplayContainerState, saveLocalSnapshot } from "./state.js";
import { applyTheme } from "./theme-engine.js";

    document.addEventListener("input", async (e) => {
      if (e.target.id === "devNewEmailInput" || e.target.id === "devConfirmEmailInput") {
        if (e.target.id === "devNewEmailInput") S.devNewEmailInput = e.target.value;
        else S.devConfirmEmailInput = e.target.value;
        const btn = document.querySelector('[data-action="dev-transfer-email"]');
        if (btn) {
          const n1 = devNormalizeEmail(S.devNewEmailInput);
          const n2 = devNormalizeEmail(S.devConfirmEmailInput);
          btn.disabled = !(devIsValidEmail(n1) && n1 === n2 && n1 !== devNormalizeEmail(S.devEmail) && !S.devUpdatingEmail);
        }
        return;
      }
      if (e.target.id === "txSearchInput") {
        const t = e.target.dataset.txType === "INCOME" ? "INCOME" : "EXPENSE";
        if (t === "INCOME") S.txSearchIncome = e.target.value;
        else S.txSearchExpense = e.target.value;
        saveDisplayContainerState();
        const lh = document.getElementById("txListHost");
        if (lh) lh.innerHTML = renderTxListHtml(t);
        return;
      }
      if (e.target.id === "keySearchInput") {
        S.keySearch = e.target.value;
        saveDisplayContainerState();
        const kh = document.getElementById("keysListHost");
        if (kh) kh.innerHTML = renderKeysListHtml();
        return;
      }
      if (e.target.id === "ccpSearchInput") {
        S.ccpSearch = e.target.value;
        saveDisplayContainerState();
        const ch = document.getElementById("ccpsListHost");
        if (ch) ch.innerHTML = renderCcpsListHtml();
        return;
      }
      if (e.target.id === "squareSearchInput") {
        S.squareSearch = e.target.value;
        saveDisplayContainerState();
        const sh = document.getElementById("squareFxHost");
        if (sh) sh.innerHTML = renderSquareFxGridHtml();
        return;
      }
      if (e.target.id === "smsArchiveSearchInput") {
        S.smsArchiveSearch = e.target.value;
        saveDisplayContainerState();
        render();
        return;
      }
      if (e.target.id === "calcAmt") { updateSquareCalc(); return; }
      if (e.target.dataset.glassSlider) {
        const k = e.target.dataset.glassSlider;
        S.primary[k] = Number(e.target.value);
        applyTheme();
        saveLocalSnapshot();
        const valBadge = e.target.parentElement?.querySelector(".badge");
        if (valBadge) {
          const step = Number(e.target.step || 1);
          valBadge.textContent = fmtNum(S.primary[k], step < 1 ? 2 : 0);
        }
        const card = e.target.closest(".glass-card");
        if (card) {
          clearTimeout(window.__glassSaveT);
          window.__glassSaveT = setTimeout(() => { window.__glassSaveT = null; pushPrimarySettings(); }, 450);
        }
      }
    });

    document.addEventListener("change", async (e) => {
      if (e.target.id === "txSortSelect") {
        const t = e.target.dataset.txType === "INCOME" ? "INCOME" : "EXPENSE";
        const val = VALID_TX_SORTS.has(e.target.value) ? e.target.value : "DATE_DESC";
        if (t === "INCOME") S.txSortIncome = val;
        else S.txSortExpense = val;
        saveDisplayContainerState();
        render(); return;
      }
      if (e.target.id === "debtSortSelect") {
        S.debtSort = VALID_DEBT_SORTS.has(e.target.value) ? e.target.value : "DUE_ASC";
        saveDisplayContainerState();
        render(); return;
      }
      if (e.target.id === "calcCur") { updateSquareCalc(); return; }
      if (e.target.id === "mcvSym") {
        const sym = e.target.value;
        const h = S.binanceHoldings.find((x) => x.symbol === sym);
        const unit = Number(S.binancePrices[sym]?.priceUsd || 0);
        const pv = document.getElementById("mcvPreview");
        if (pv && h) {
          pv.innerHTML = unit > 0
            ? `${tr("Estimated Output", "القيمة التقديرية")}: <span class="tabular-nums" style="color:var(--success);">${fmtNum(Number(h.quantity || 0) * unit, 2)} USDT</span>`
            : `<span style="color:var(--warning);">${tr("Live spot price will be synced before converting.", "سيتم جلب السعر المباشر قبل التحويل.")}</span>`;
        }
        return;
      }
      if (e.target.id === "profWilaya") {
        const w = WILAYAS_DZ.find((x) => x.code === e.target.value);
        S.primary.localWilayaCode = w ? w.code : "";
        S.primary.localWilayaName = w ? tr(w.en, w.ar) : "";
        S.primary.localCommuneName = "";
        const comSel = document.getElementById("profCommune");
        if (comSel) {
          const communes = w ? w.communes : [];
          comSel.innerHTML = `<option value="">— ${tr("Select Commune", "اختر البلدية")} —</option>` +
            communes.map((c) => `<option value="${esc(c.en)}">${esc(tr(c.en, c.ar))}</option>`).join("");
        }
        return;
      }
      if (e.target.id === "includeAssetsToggle") {
        S.primary.includeAssetsInSavingsTotal = e.target.checked;
        await pushPrimarySettings(); render(); return;
      }
      if (e.target.id === "autoTaxesToggle") {
        S.smsSync.autoAddTaxesEnabled = e.target.checked;
        await pushSmsSyncSettings();
        runAutoAddSmsTaxes();
        render(); return;
      }
      if (e.target.id === "smsSyncEnabledToggle") {
        S.smsSync.baridiMobSmsSyncEnabled = e.target.checked;
        await pushSmsSyncSettings(); render(); return;
      }
      if (e.target.dataset.prefToggle) {
        const k = e.target.dataset.prefToggle;
        S.primary[k] = e.target.checked;
        if (k === "stealthMode" && S.primary.stealthMode) S.revealedCardSecrets = {};
        applyTheme();
        await pushPrimarySettings();
        render(); return;
      }
      if (e.target.dataset.prefSelect) {
        const raw = e.target.value;
        S.primary[e.target.dataset.prefSelect] = e.target.dataset.num ? Number(raw) : raw;
        applyTheme();
        await pushPrimarySettings();
        render(); return;
      }
      if (e.target.id === "avatarFileInput" && e.target.files?.[0]) {
        const file = e.target.files[0];
        const img = new Image();
        const objUrl = URL.createObjectURL(file);
        img.onload = async () => {
          try {
            const maxDim = 240;
            const scale = Math.min(1, maxDim / Math.max(img.width || 1, img.height || 1));
            const canvas = document.createElement("canvas");
            canvas.width = Math.max(1, Math.round(img.width * scale));
            canvas.height = Math.max(1, Math.round(img.height * scale));
            const ctx2d = canvas.getContext("2d");
            ctx2d.drawImage(img, 0, 0, canvas.width, canvas.height);
            S.secrets.avatarBase64 = normalizeAvatarBase64(canvas.toDataURL("image/jpeg", 0.82));
            await pushCloudSecrets();
            render();
            showToast(tr("Avatar updated", "تم تحديث الصورة"));
          } catch {
            showToast(tr("Could not process image", "تعذر معالجة الصورة"));
          } finally {
            URL.revokeObjectURL(objUrl);
          }
        };
        img.onerror = () => {
          URL.revokeObjectURL(objUrl);
          showToast(tr("Invalid image file", "ملف صورة غير صالح"));
        };
        img.src = objUrl;
        return;
      }
      if (e.target.id === "restoreVaultixInput" && e.target.files?.[0]) {
        S.pendingImportText = await e.target.files[0].text();
        e.target.value = "";
        openModal("backupPass", { mode: "IMPORT_FILE" });
      }
    });

    document.addEventListener("submit", async (e) => {
      e.preventDefault();
      const id = e.target.id;

      if (id === "modalTxForm") {
        const txId = e.target.dataset.txId || docIdForTx(nextNumericRecordId());
        const existing = S.transactions.find((x) => x.id === txId);
        const tx = {
          id: txId,
          type: document.getElementById("mtxType").value,
          amount: Number(document.getElementById("mtxAmount").value || 0),
          category: document.getElementById("mtxCat").value,
          title: document.getElementById("mtxTitle").value.trim(),
          note: document.getElementById("mtxNote").value.trim(),
          dateMillis: existing ? existing.dateMillis : Date.now(),
          salaryCredit: Boolean(existing?.salaryCredit),
          paidFromSavings: Boolean(existing?.paidFromSavings)
        };
        if (existing) Object.assign(existing, tx);
        else S.transactions.unshift(tx);
        closeModal();
        await pushTransactionDoc(tx);
        render();
      } else if (id === "modalDebtForm") {
        const amt = Number(document.getElementById("mdbAmount").value || 0);
        const dueStr = document.getElementById("mdbDue").value;
        const d = {
          id: docIdForDebt(nextNumericRecordId()),
          type: document.getElementById("mdbType").value,
          personName: document.getElementById("mdbPerson").value.trim(),
          amount: amt,
          remainingAmount: amt,
          note: document.getElementById("mdbNote").value.trim(),
          dueDateMillis: dueStr ? new Date(dueStr).getTime() : Date.now(),
          autoPayOnDueDate: false,
          paid: false,
          createdDateMillis: Date.now(),
          recurringMonthlyInstallment: document.getElementById("mdbRecur").checked,
          monthlyInstallmentAmount: Number(document.getElementById("mdbInstAmt").value || 0),
          installmentDayOfMonth: Number(document.getElementById("mdbInstDay").value || 1),
          lastInstallmentCreditedMonth: ""
        };
        S.debts.unshift(d);
        closeModal();
        await pushDebtDoc(d);
        render();
      } else if (id === "modalDebtAdjForm") {
        const d = S.debts.find((x) => x.id === e.target.dataset.id);
        const val = Number(document.getElementById("mdaAmt").value || 0);
        if (d && val > 0) {
          const rem = Number(d.remainingAmount != null ? d.remainingAmount : d.amount || 0);
          if (e.target.dataset.mode === "partialPay") {
            d.remainingAmount = Math.max(0, rem - val);
            if (d.remainingAmount <= 0.01) { d.paid = true; d.paidDateMillis = Date.now(); }
          } else {
            d.amount = Number(d.amount || 0) + val;
            d.remainingAmount = rem + val;
          }
          await pushDebtDoc(d);
        }
        closeModal(); render();
      } else if (id === "modalCardForm") {
        const slot = normalizeCardSlot(e.target.dataset.slot) || "CLASSIC";
        const holder = document.getElementById("mcHolder").value.trim();
        const num = document.getElementById("mcNum").value.trim();
        const exp = document.getElementById("mcExp").value.trim();
        const cvc = document.getElementById("mcCvc").value.trim();
        if (slot === "CLASSIC") {
          S.primary.classicCardBankStyle = document.getElementById("mcStyle").value;
          S.primary.classicCardHolderName = holder;
          S.primary.classicCardExpiry = exp;
          S.secrets.classicCardNumber = num;
          S.secrets.classicCardCvc = cvc;
        } else if (slot === "VISA") {
          S.primary.visaCardProvider = document.getElementById("mcProvider").value;
          S.primary.visaCardBalance = Number(document.getElementById("mcBal").value || 0);
          S.primary.visaCardHolderName = holder;
          S.primary.visaCardExpiry = exp;
          S.secrets.visaCardNumber = num;
          S.secrets.visaCardCvc = cvc;
        } else {
          S.primary.thirdCardEnabled = true;
          S.primary.thirdCardProvider = document.getElementById("mcProvider").value;
          S.primary.thirdCardBalance = Number(document.getElementById("mcBal").value || 0);
          S.primary.thirdCardHolderName = holder;
          S.primary.thirdCardExpiry = exp;
          S.secrets.thirdCardNumber = num;
          S.secrets.thirdCardCvc = cvc;
        }
        closeModal();
        await pushPrimarySettings({ skipVaultixState: true });
        await pushCloudSecrets();
        render();
      } else if (id === "modalKeyForm") {
        const eid = e.target.dataset.id;
        const entry = {
          id: eid || uidGen(),
          appPresetId: document.getElementById("mkPreset").value,
          label: document.getElementById("mkLabel").value.trim(),
          username: document.getElementById("mkUser").value.trim(),
          category: document.getElementById("mkCat").value,
          secretValue: document.getElementById("mkSecret").value,
          note: document.getElementById("mkNote").value.trim(),
          isPinned: false,
          pinnedAt: 0,
          createdAt: Date.now()
        };
        if (eid) {
          const idx = S.vaultKeys.findIndex((x) => x.id === eid);
          if (idx >= 0) { entry.isPinned = S.vaultKeys[idx].isPinned; entry.createdAt = S.vaultKeys[idx].createdAt; S.vaultKeys[idx] = entry; }
        } else S.vaultKeys.unshift(entry);
        S.secrets.vaultKeysJson = JSON.stringify(S.vaultKeys);
        closeModal();
        await pushCloudSecrets();
        render();
      } else if (id === "modalCcpForm") {
        const cid = e.target.dataset.id;
        const fn = document.getElementById("mccFirst").value.trim();
        const ln = document.getElementById("mccLast").value.trim();
        const entry = {
          id: cid || uidGen(),
          firstName: fn, lastName: ln, holderName: `${fn} ${ln}`.trim(),
          ccpNumber: document.getElementById("mccNum").value.trim(),
          ccpKey: document.getElementById("mccKey").value.trim(),
          ripFull: document.getElementById("mccRip").value.replace(/\D/g, ""),
          agencyNote: document.getElementById("mccAgency").value.trim(),
          contactPhone: document.getElementById("mccPhone").value.trim(),
          isPinned: false, pinnedAt: 0, createdAt: Date.now(), appPresetId: "algerie_poste"
        };
        if (cid) {
          const idx = S.ccpAccounts.findIndex((x) => x.id === cid);
          if (idx >= 0) { entry.isPinned = S.ccpAccounts[idx].isPinned; S.ccpAccounts[idx] = entry; }
        } else S.ccpAccounts.unshift(entry);
        S.secrets.ccpAccountsJson = JSON.stringify(S.ccpAccounts);
        closeModal();
        await pushCloudSecrets();
        render();
      } else if (id === "modalSavingsForm") {
        const mode = e.target.dataset.mode;
        const rawAmt = Number(document.getElementById("msvAmt").value || 0);
        const note = document.getElementById("msvNote").value.trim();
        const fromExternal = mode === "DEPOSIT" && document.getElementById("msvSource")?.value === "EXTERNAL";
        if (Number.isFinite(rawAmt) && rawAmt > 0) {
          const currentSavings = Math.max(0, Number(S.primary.savingsWalletBalance || 0));
          let effectiveAmt = rawAmt;
          if (mode === "SPEND" && rawAmt > currentSavings) {
            showToast(tr(
              `Insufficient savings wallet balance (${fmtDzd(currentSavings)})`,
              `رصيد محفظة الادخار غير كافٍ (${fmtDzd(currentSavings)})`
            ));
            return;
          }
          if (mode === "WITHDRAW") {
            effectiveAmt = Math.min(rawAmt, currentSavings);
            if (effectiveAmt <= 0) {
              showToast(tr(
                `Insufficient savings wallet balance (${fmtDzd(currentSavings)})`,
                `رصيد محفظة الادخار غير كافٍ (${fmtDzd(currentSavings)})`
              ));
              return;
            }
          }
          if (mode === "DEPOSIT") {
            S.primary.savingsWalletBalance = currentSavings + effectiveAmt;
            if (fromExternal) {
              S.primary.savingsExternalBalance = Math.max(0, Number(S.primary.savingsExternalBalance || 0)) + effectiveAmt;
            }
          } else {
            S.primary.savingsWalletBalance = Math.max(0, currentSavings - effectiveAmt);
          }
          let linkedTxId = null;
          if (mode === "SPEND") {
            const tx = { id: docIdForTx(nextNumericRecordId()), type: "EXPENSE", amount: effectiveAmt, category: "savings_expense", title: note || tr("Spent from Savings", "صرف من الادخار"), note: "", dateMillis: Date.now(), salaryCredit: false, paidFromSavings: true };
            const txNumMatch = /^tx_(\d+)$/.exec(tx.id);
            linkedTxId = txNumMatch ? Number(txNumMatch[1]) : tx.id;
            S.transactions.unshift(tx);
            await pushTransactionDoc(tx);
          }
          if (!Array.isArray(S.savingsHistory)) S.savingsHistory = [];
          S.savingsHistory.unshift({
            id: uidGen(),
            type: mode,
            amount: effectiveAmt,
            title: mode === "DEPOSIT"
              ? (fromExternal ? tr("External Deposit to Savings", "إيداع خارجي للادخار") : tr("Deposit to Savings", "إيداع للادخار"))
              : mode === "WITHDRAW"
                ? tr("Withdraw to Available", "سحب للمتاح")
                : tr("Spent from Savings", "صرف من الادخار"),
            note,
            fromExternal,
            linkedTransactionId: linkedTxId || 0,
            timestampMillis: Date.now(),
            dateMillis: Date.now()
          });
          S.savingsHistory = S.savingsHistory.slice(0, 40);
          S.primary.savingsHistoryJson = JSON.stringify(S.savingsHistory);
          await pushPrimarySettings();
        }
        closeModal(); render();
      } else if (id === "modalGoalForm") {
        S.primary.savingsGoalAmount = Math.max(0, Number(document.getElementById("mglAmt").value || 0));
        closeModal(); await pushPrimarySettings(); render();
      } else if (id === "modalSalaryForm") {
        S.primary.salaryAmount = Math.max(0, Number(document.getElementById("msalAmt").value || 0));
        S.primary.salaryPayday = clamp(Number(document.getElementById("msalDay").value || 1), 1, 31);
        S.primary.salaryEmployer = document.getElementById("msalEmp").value.trim();
        S.primary.salaryAutoCredit = document.getElementById("msalAuto").checked;
        closeModal(); await pushPrimarySettings(); render();
      } else if (id === "modalGoldForm") {
        S.goldHoldings.unshift({
          id: uidGen(),
          karat: Number(document.getElementById("mgldKarat").value || 18),
          grams: Number(document.getElementById("mgldGrams").value || 0),
          label: document.getElementById("mgldLabel").value.trim(),
          updatedAtMillis: Date.now()
        });
        S.assets.goldAssetHoldingsJson = JSON.stringify(S.goldHoldings);
        S.primary.goldAssetHoldingsJson = S.assets.goldAssetHoldingsJson;
        closeModal(); await pushAssetsSettings(); await pushPrimarySettings(); render();
      } else if (id === "modalCryptoForm") {
        const sym = document.getElementById("mcrSym").value;
        const qty = Number(document.getElementById("mcrQty").value || 0);
        const note = document.getElementById("mcrNote").value.trim();
        const existing = S.binanceHoldings.find((h) => h.symbol === sym);
        if (existing) { existing.quantity = Number(existing.quantity || 0) + qty; existing.updatedAtMillis = Date.now(); }
        else S.binanceHoldings.unshift({ id: uidGen(), symbol: sym, quantity: qty, note, updatedAtMillis: Date.now() });
        S.assets.binanceHoldingsJson = JSON.stringify(S.binanceHoldings);
        S.primary.binanceHoldingsJson = S.assets.binanceHoldingsJson;
        closeModal(); await pushAssetsSettings(); await pushPrimarySettings(); render();
      } else if (id === "modalConvertForm") {
        const sym = document.getElementById("mcvSym")?.value;
        const idx = S.binanceHoldings.findIndex((h) => h.symbol === sym);
        if (idx >= 0) {
          let unit = Number(S.binancePrices[sym]?.priceUsd || 0);
          if (unit <= 0) {
            await refreshAllMarkets(false);
            unit = Number(S.binancePrices[sym]?.priceUsd || 0);
          }
          if (unit <= 0) {
            showToast(tr("Live price unavailable. Check internet and try again.", "تعذر جلب السعر المباشر. تحقق من الاتصال وأعد المحاولة."));
            return;
          }
          const h = S.binanceHoldings.splice(idx, 1)[0];
          const usdtAmt = Number(h.quantity || 0) * unit;
          const usdtEntry = S.binanceHoldings.find((x) => x.symbol === "USDT");
          if (usdtEntry) usdtEntry.quantity = Number(usdtEntry.quantity || 0) + usdtAmt;
          else S.binanceHoldings.push({ id: uidGen(), symbol: "USDT", quantity: usdtAmt, updatedAtMillis: Date.now() });
          S.assets.binanceHoldingsJson = JSON.stringify(S.binanceHoldings);
          S.primary.binanceHoldingsJson = S.assets.binanceHoldingsJson;
          await pushAssetsSettings(); await pushPrimarySettings();
          showToast(`${sym} → ${fmtNum(usdtAmt)} USDT`);
        }
        closeModal(); render();
      } else if (id === "modalSourcesForm") {
        S.assets.squareSyncIntervalMinutes = Number(document.getElementById("msrcInt").value || 60);
        S.squareEnabledSourceIds = [...document.querySelectorAll(".src-chk:checked")].map((x) => x.value);
        S.assets.squareEnabledSourceIdsJson = JSON.stringify(S.squareEnabledSourceIds);
        closeModal(); await pushAssetsSettings(); render();
      } else if (id === "profileForm") {
        S.primary.firstName = document.getElementById("profFirst").value.trim();
        S.primary.lastName = document.getElementById("profLast").value.trim();
        S.primary.localUsername = document.getElementById("profUser").value.trim();
        S.primary.localWilayaCode = document.getElementById("profWilaya").value;
        const w = WILAYAS_DZ.find((x) => x.code === S.primary.localWilayaCode);
        S.primary.localWilayaName = w ? tr(w.en, w.ar) : "";
        S.primary.localCommuneName = document.getElementById("profCommune").value;
        await pushPrimarySettings();
        showToast(tr("Profile saved & synced", "تم حفظ الملف ومزامنته"));
        render();
      } else if (id === "modalEmailAuthForm") {
        const em = document.getElementById("meEmail").value.trim();
        const pw = document.getElementById("mePass").value;
        try {
          await signInWithEmailAndPassword(S.fbAuth, em, pw);
          closeModal();
        } catch (err) { showToast(err.message); }
      } else if (id === "modalPinForm") {
        const p1 = document.getElementById("mpPin1").value;
        const p2 = document.getElementById("mpPin2").value;
        if (p1 !== p2) { showToast(tr("PINs do not match", "الرمزان غير متطابقين")); return; }
        S.sessionPin = p1;
        S.webPinEnvelope = await vaultCrypto.encryptWebSecretsEnvelope(p1, S.user?.uid || "guest", { ok: true });
        S.pinUnlocked = true;
        await saveLocalSnapshot();
        await pushVaultixState({ updatePin: true });
        closeModal();
        showToast(tr("Vault PIN activated", "تم تفعيل قفل PIN"));
        render();
      } else if (id === "modalBackupPassForm") {
        const pass = document.getElementById("mbpPass").value;
        const mode = e.target.dataset.mode;
        closeModal();
        try {
          if (mode === "EXPORT_FILE") {
            const envJson = await vaultCrypto.encryptBackupV1(pass, buildBackupPayload());
            const blob = new Blob([envJson], { type: "application/json" });
            const url = URL.createObjectURL(blob);
            const a = document.createElement("a");
            a.href = url;
            a.download = `vaultix-backup-${new Date().toISOString().slice(0, 10)}.vaultix`;
            a.click();
            setTimeout(() => URL.revokeObjectURL(url), 5000);
            showToast(tr("Encrypted .vaultix file downloaded", "تم تنزيل ملف النسخة المشفرة"));
          } else if (mode === "IMPORT_FILE") {
            if (!S.pendingImportText) { showToast(tr("No file loaded", "لم يتم اختيار ملف")); return; }
            const dec = await vaultCrypto.decryptBackupV1(pass, S.pendingImportText);
            S.pendingImportText = null;
            await applyRestoredPayload(dec);
            showToast(tr("Backup restored successfully", "تمت استعادة النسخة المشفرة"));
          } else if (mode === "CLOUD_PUSH" && S.user && S.fbDb) {
            const envJson = await vaultCrypto.encryptBackupV1(pass, buildBackupPayload());
            await writeWithMeta(doc(S.fbDb, "users", S.user.uid, "encrypted_backups", "latest"), {
              userId: S.user.uid, format: "VAULTIX_ENC_V1", envelopeJson: envJson, appVersion: "web-2.0"
            });
            S.primary.lastBackupTimestamp = Date.now();
            await pushPrimarySettings();
            showToast(tr("Cloud encrypted backup pushed", "تم رفع النسخة السحابية المشفرة"));
          } else if (mode === "CLOUD_RESTORE" && S.user && S.fbDb) {
            const snap = await getDoc(doc(S.fbDb, "users", S.user.uid, "encrypted_backups", "latest"));
            if (!snap.exists()) { showToast(tr("No cloud backup found", "لا توجد نسخة سحابية")); return; }
            const dec = await vaultCrypto.decryptBackupV1(pass, snap.data().envelopeJson);
            await applyRestoredPayload(dec);
            showToast(tr("Cloud backup restored", "تمت استعادة النسخة السحابية"));
          }
        } catch (err) {
          S.pendingImportText = null;
          showToast(tr("Backup operation failed: ", "فشل العملية: ") + err.message);
        }
      } else if (id === "modalSmsLogAddForm") {
        const snapId = e.target.dataset.id;
        const amt = Number(e.target.dataset.amt || 0);
        const snap = S.smsBalanceHistory.find((x) => x.id === snapId);
        if (!snap || !(amt > 0.005)) { closeModal(); return; }
        const type = document.getElementById("mslaType").value === "INCOME" ? "INCOME" : "EXPENSE";
        const cat = document.getElementById("mslaCat").value || (type === "EXPENSE" ? "other" : "transfer");
        const reason = document.getElementById("mslaTitle").value.trim();
        const fallbackTitle = type === "EXPENSE"
          ? tr("BaridiMob Expense (ALG Poste)", "مصروف بريدي موب (بريد الجزائر)")
          : tr("BaridiMob Income (ALG Poste)", "دخل بريدي موب (بريد الجزائر)");
        const baseKey = canonicalSmsKey(snap.id);
        const tx = {
          id: docIdForTx(nextNumericRecordId()),
          type,
          amount: amt,
          category: cat,
          title: reason || fallbackTitle,
          note: `${snap.sender || "ALG Poste"}: ${snap.rawBody || ""}`.slice(0, 240),
          dateMillis: Number(snap.timestampMillis || Date.now()),
          salaryCredit: false,
          paidFromSavings: false,
          sourceSmsId: baseKey.slice(0, 128)
        };
        S.transactions.unshift(tx);
        const mergedKeys = normalizeProcessedSmsKeys([...S.processedSmsKeys, baseKey]);
        S.processedSmsKeys = mergedKeys.list;
        S.smsSync.processedSmsKeysJson = mergedKeys.json;
        S.pendingSms = S.pendingSms.filter((x) => canonicalSmsKey(x.id) !== baseKey);
        S.smsSync.pendingSmsSuggestionsJson = JSON.stringify(S.pendingSms);
        await pushTransactionDoc(tx);
        await pushSmsSyncSettings();
        closeModal();
        showToast(type === "EXPENSE" ? tr("Added to Expenses", "تمت الإضافة إلى المصاريف") : tr("Added to Income", "تمت الإضافة إلى الدخل"));
        render();
      } else if (id === "modalFbCfgForm") {
        try {
          const parsed = JSON.parse(document.getElementById("mfbJson").value);
          localStorage.setItem(STORAGE_KEYS.CONFIG_OVERRIDE, JSON.stringify(parsed));
          location.reload();
        } catch { showToast(tr("Invalid JSON", "تنسيق JSON غير صالح")); }
      }
    });
