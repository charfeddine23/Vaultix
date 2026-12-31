import { pushAssetsSettings, pushCloudSecrets, pushPrimarySettings, pushSmsSyncSettings, pushTransactionDoc, pushVaultixState, resetSessionState } from "./cloud-sync-ops.js";
import { devIsValidEmail, devNormalizeEmail, refreshDeveloperConsole, setupCloudSync } from "./cloud-sync-telemetry.js";
import { PRIMARY_GLASS_DEFAULTS, STORAGE_KEYS, createUserWithEmailAndPassword, deleteDoc, doc, serverTimestamp, signOut, updateDoc, writeBatch } from "./firebase.js";
import { clamp, clearAllCloudSnapshotCaches, clearCloudSnapshotCache, copyText, docIdForTx, generateStrongPassword, nextNumericRecordId, showToast, tr } from "./helpers.js";
import { closeModal, openConfirmModal, openModal } from "./modals.js";
import { render } from "./router.js";
import { renderSidebar } from "./shell.js";
import { analyzeSmsText } from "./sms-parser.js";
import { S, canonicalSmsKey, clearDisplayRealmState, normalizeProcessedSmsKeys, saveDisplayContainerState, saveLocalSnapshot } from "./state.js";
import { applyTheme } from "./theme-engine.js";

    export async function handleVaultAndSettingsClick(act, actEl) {
      if (act === "key-cat") { S.keyCatFilter = actEl.dataset.cat || "ALL"; saveDisplayContainerState(); render(); return true; }
      if (act === "toggle-reveal-key") { S.revealedKeyIds[actEl.dataset.id] = !S.revealedKeyIds[actEl.dataset.id]; render(); return true; }
      if (act === "copy-key-secret") {
        const k = S.vaultKeys.find((x) => x.id === actEl.dataset.id);
        if (k) copyText(k.secretValue, k.label);
        return true;
      }
      if (act === "pin-key") {
        const k = S.vaultKeys.find((x) => x.id === actEl.dataset.id);
        if (k) { k.isPinned = !k.isPinned; k.pinnedAt = k.isPinned ? Date.now() : 0; S.secrets.vaultKeysJson = JSON.stringify(S.vaultKeys); await pushCloudSecrets(); render(); }
        return true;
      }
      if (act === "delete-key") {
        const kid = actEl.dataset.id;
        openConfirmModal(tr("Delete Vault Key?", "حذف المفتاح السري؟"), tr("This encrypted credential will be permanently removed.", "سيتم حذف هذا الحساب المشفر نهائياً."), async () => {
          S.vaultKeys = S.vaultKeys.filter((x) => x.id !== kid);
          S.secrets.vaultKeysJson = JSON.stringify(S.vaultKeys);
          await pushCloudSecrets(); render();
        });
        return true;
      }
      if (act === "gen-key-pw") {
        const inp = document.getElementById("mkSecret");
        if (inp) inp.value = generateStrongPassword(14);
        return true;
      }
      if (act === "pin-ccp") {
        const c = S.ccpAccounts.find((x) => x.id === actEl.dataset.id);
        if (c) { c.isPinned = !c.isPinned; c.pinnedAt = c.isPinned ? Date.now() : 0; S.secrets.ccpAccountsJson = JSON.stringify(S.ccpAccounts); await pushCloudSecrets(); render(); }
        return true;
      }
      if (act === "delete-ccp") {
        const cid = actEl.dataset.id;
        openConfirmModal(tr("Delete CCP Account?", "حذف الحساب البريدي؟"), tr("Are you sure you want to delete this CCP/RIP account?", "هل تريد حذف هذا الحساب البريدي؟"), async () => {
          S.ccpAccounts = S.ccpAccounts.filter((x) => x.id !== cid);
          S.secrets.ccpAccountsJson = JSON.stringify(S.ccpAccounts);
          await pushCloudSecrets(); render();
        });
        return true;
      }
      if (act === "square-gold-type") { S.squareGoldUsed = actEl.dataset.used === "1"; saveDisplayContainerState(); render(); return true; }
      if (act === "pin-square") {
        const id = actEl.dataset.id;
        if (S.squarePinnedIds.includes(id)) S.squarePinnedIds = S.squarePinnedIds.filter((x) => x !== id);
        else S.squarePinnedIds.push(id);
        S.assets.squarePinnedIdsJson = JSON.stringify(S.squarePinnedIds);
        await pushAssetsSettings(); render(); return true;
      }
      if (act === "sms-tab") { S.smsTab = clamp(Number(actEl.dataset.tab || 0), 0, 3); saveDisplayContainerState(); render(); return true; }
      if (act === "analyze-sms-manual") {
        const body = document.getElementById("smsTestInput")?.value || "";
        S.smsTestInput = body;
        const parsed = analyzeSmsText(body);
        if (!parsed) { showToast(tr("Paste a message first", "أدخل نص الرسالة أولاً")); return true; }
        if (parsed.ignored) { showToast(tr(parsed.reasonEn, parsed.reasonAr)); return true; }
        const baseKey = String(parsed.id || "").replace(/^bal_op_/, "");
        const historyBaseIds = new Set(S.smsBalanceHistory.map((h) => String(h.id || "").replace(/^bal_op_/, "")));
        const processedSet = new Set(S.processedSmsKeys);
        if (historyBaseIds.has(baseKey) || processedSet.has(baseKey) || processedSet.has(`bal_op_${baseKey}`)) {
          showToast(tr("Already recorded in Transactions & Balance Log", "موجودة مسبقاً في سجل العمليات والأرصدة"));
          return true;
        }
        S.pendingSms.unshift(parsed);
        S.smsSync.pendingSmsSuggestionsJson = JSON.stringify(S.pendingSms);
        if (parsed.extractedBalance != null) {
          S.smsSync.latestSmsBalanceAmount = parsed.extractedBalance;
          S.smsSync.latestSmsBalanceUpdatedAt = Date.now();
        }
        await pushSmsSyncSettings();
        S.smsTestInput = "";
        showToast(tr("Added to Pending Suggestions", "تمت الإضافة لقائمة الانتظار"));
        render(); return true;
      }
      if (act === "approve-sms") {
        const idx = S.pendingSms.findIndex((x) => x.id === actEl.dataset.id);
        if (idx >= 0) {
          const s = S.pendingSms.splice(idx, 1)[0];
          const baseKey = canonicalSmsKey(s.id);
          const mergedKeys = normalizeProcessedSmsKeys([...S.processedSmsKeys, baseKey]);
          S.processedSmsKeys = mergedKeys.list;
          S.smsSync.processedSmsKeysJson = mergedKeys.json;
          S.smsSync.pendingSmsSuggestionsJson = JSON.stringify(S.pendingSms);
          const tx = {
            id: docIdForTx(nextNumericRecordId()), type: s.isExpense ? "EXPENSE" : "INCOME", amount: Number(s.amount || 0),
            category: s.suggestedCategory || "other", title: tr(s.suggestedTitleEn || "BaridiMob", s.suggestedTitleAr || "بريدي موب"),
            note: s.rawBody || "", dateMillis: Number(s.receivedAtMillis || Date.now()), salaryCredit: false, paidFromSavings: false,
            sourceSmsId: baseKey.slice(0, 128)
          };
          S.transactions.unshift(tx);
          await pushTransactionDoc(tx);
          await pushSmsSyncSettings();
          showToast(tr("SMS approved & logged", "تم اعتماد المعاملة"));
          render();
        }
        return true;
      }
      if (act === "dismiss-sms") {
        const id = actEl.dataset.id;
        const baseKey = String(id || "").replace(/^bal_op_/, "");
        const dismissed = S.pendingSms.find((x) => x.id === id || String(x.id || "").replace(/^bal_op_/, "") === baseKey);
        S.pendingSms = S.pendingSms.filter((x) => x.id !== id && String(x.id || "").replace(/^bal_op_/, "") !== baseKey);
        const historyBaseIds = new Set(S.smsBalanceHistory.map((h) => String(h.id || "").replace(/^bal_op_/, "")));
        if (dismissed && !historyBaseIds.has(baseKey)) {
          const prevBal = S.smsBalanceHistory
            .filter((h) => Number(h.timestampMillis || 0) <= Number(dismissed.receivedAtMillis || Date.now()))
            .sort((a, b) => Number(b.timestampMillis || 0) - Number(a.timestampMillis || 0))[0]?.balance;
          const refBal = Number.isFinite(Number(prevBal)) ? Number(prevBal) : ((Number(S.smsSync.latestSmsBalanceUpdatedAt || 0) > 0 || Number(S.smsSync.latestSmsBalanceAmount) >= 0) ? Number(S.smsSync.latestSmsBalanceAmount) : 0);
          S.smsBalanceHistory.push({
            id: baseKey,
            sender: dismissed.sender || "ALG Poste",
            balance: dismissed.extractedBalance != null ? Number(dismissed.extractedBalance) : refBal,
            transactionAmount: Number(dismissed.amount || 0),
            hasTransaction: Number(dismissed.amount || 0) > 0,
            isExpense: Boolean(dismissed.isExpense),
            hasExplicitFeeKeyword: Boolean(dismissed.hasExplicitFeeKeyword),
            timestampMillis: Number(dismissed.receivedAtMillis || Date.now()),
            rawBody: String(dismissed.rawBody || "")
          });
          S.smsBalanceHistory.sort((a, b) => Number(a.timestampMillis || 0) - Number(b.timestampMillis || 0));
          S.smsSync.smsBalanceHistoryJson = JSON.stringify(S.smsBalanceHistory);
        }
        const mergedKeys = normalizeProcessedSmsKeys([...S.processedSmsKeys, baseKey]);
        S.processedSmsKeys = mergedKeys.list;
        S.smsSync.processedSmsKeysJson = mergedKeys.json;
        S.smsSync.pendingSmsSuggestionsJson = JSON.stringify(S.pendingSms);
        await pushSmsSyncSettings();
        showToast(tr("Moved to Transactions & Balance Log", "تم نقل العملية إلى سجل العمليات والأرصدة"));
        render();
        return true;
      }
      if (act === "sms-log-peek") {
        const id = actEl.dataset.id;
        S.smsPeekRawIds[id] = !S.smsPeekRawIds[id];
        render();
        return true;
      }
      if (act === "sms-log-add-to") {
        openModal("smsLogAddTo", { id: actEl.dataset.id, delta: actEl.dataset.delta });
        return true;
      }
      if (act === "sms-toggle-balance-history") {
        S.smsShowAllBalanceHistory = !S.smsShowAllBalanceHistory;
        render();
        return true;
      }
      if (act === "sms-clear-balance-history") {
        openConfirmModal(tr("Clear Balance Log?", "مسح سجل الأرصدة؟"), tr("Remove all logged balance snapshots?", "حذف جميع سجلات الأرصدة؟"), async () => {
          S.smsBalanceHistory = [];
          S.smsSync.smsBalanceHistoryJson = "[]";
          await pushSmsSyncSettings();
          render();
        });
        return true;
      }
      if (act === "open-dev-errors" && S.isDeveloper) {
        S.devTab = "ERRORS";
        S.drawerSettingsRoute = "settings_developer_console";
        renderSidebar();
        refreshDeveloperConsole();
        return true;
      }
      if (act === "dev-refresh") { await refreshDeveloperConsole(); return true; }
      if (act === "dev-tab") { S.devTab = actEl.dataset.tab || "ERRORS"; renderSidebar(); return true; }
      if (act === "dev-filter") { S.devStatusFilter = actEl.dataset.filter || "OPEN"; renderSidebar(); return true; }
      if (act === "dev-expand-report") {
        const id = actEl.dataset.id;
        S.devExpandedReportIds[id] = !S.devExpandedReportIds[id];
        renderSidebar();
        return true;
      }
      if (act === "dev-toggle-status" && S.isDeveloper && S.fbDb) {
        const id = actEl.dataset.id;
        const nextStatus = actEl.dataset.next === "RESOLVED" ? "RESOLVED" : "OPEN";
        try {
          await updateDoc(doc(S.fbDb, "app_error_reports", id), { status: nextStatus, updatedAt: serverTimestamp() });
          const prev = S.devReports.find((r) => r.id === id);
          if (prev && prev.status !== nextStatus) {
            prev.status = nextStatus;
            const d = nextStatus === "RESOLVED" ? 1 : -1;
            S.devStats.openErrorsCount = Math.max(0, Number(S.devStats.openErrorsCount || 0) - d);
            S.devStats.resolvedErrorsCount = Math.max(0, Number(S.devStats.resolvedErrorsCount || 0) + d);
          }
          renderSidebar();
        } catch { showToast(tr("Could not update report status", "تعذّر تحديث حالة التقرير")); }
        return true;
      }
      if (act === "dev-delete-report" && S.isDeveloper && S.fbDb) {
        const id = actEl.dataset.id;
        openConfirmModal(tr("Delete error report?", "حذف تقرير الخطأ؟"), tr("This removes the report permanently.", "سيتم حذف التقرير نهائياً."), async () => {
          try {
            await deleteDoc(doc(S.fbDb, "app_error_reports", id));
            const rem = S.devReports.find((r) => r.id === id);
            S.devReports = S.devReports.filter((r) => r.id !== id);
            if (rem) {
              if (rem.status === "RESOLVED") S.devStats.resolvedErrorsCount = Math.max(0, Number(S.devStats.resolvedErrorsCount || 0) - 1);
              else S.devStats.openErrorsCount = Math.max(0, Number(S.devStats.openErrorsCount || 0) - 1);
            }
            showToast(tr("Report deleted", "تم حذف التقرير"));
            renderSidebar();
          } catch { showToast(tr("Could not delete report", "تعذّر حذف التقرير")); }
        });
        return true;
      }
      if (act === "dev-clear-resolved" && S.isDeveloper && S.fbDb) {
        const resolvedIds = S.devReports.filter((r) => r.status === "RESOLVED").map((r) => r.id);
        if (!resolvedIds.length) return true;
        try {
          const batch = writeBatch(S.fbDb);
          resolvedIds.forEach((id) => batch.delete(doc(S.fbDb, "app_error_reports", id)));
          await batch.commit();
          const removedSet = new Set(resolvedIds);
          S.devReports = S.devReports.filter((r) => !removedSet.has(r.id));
          S.devStats.resolvedErrorsCount = Math.max(0, Number(S.devStats.resolvedErrorsCount || 0) - resolvedIds.length);
          showToast(tr("Cleared resolved reports", "تم مسح التقارير المحلولة"));
          renderSidebar();
        } catch { showToast(tr("Could not clear reports", "تعذّر مسح التقارير")); }
        return true;
      }
      if (act === "dev-transfer-email" && S.isDeveloper && S.fbDb && S.user) {
        const newE = devNormalizeEmail(document.getElementById("devNewEmailInput")?.value ?? S.devNewEmailInput);
        const confE = devNormalizeEmail(document.getElementById("devConfirmEmailInput")?.value ?? S.devConfirmEmailInput);
        if (!devIsValidEmail(newE) || newE !== confE) {
          showToast(tr("Please verify both emails match and are valid", "تأكد من صحة وتطابق البريدين"));
          return true;
        }
        openConfirmModal(
          tr("Confirm Developer Transfer", "تأكيد نقل صلاحية المطور"),
          tr(`Developer Console access will transfer immediately to: ${newE}`, `ستنتقل صلاحية The Developer Console فوراً إلى: ${newE}`),
          async () => {
            S.devUpdatingEmail = true;
            renderSidebar();
            try {
              await updateDoc(doc(S.fbDb, "app_config", "developer"), {
                developerEmail: newE,
                updatedByUid: S.user.uid,
                updatedAt: serverTimestamp()
              });
              S.isDeveloper = false;
              S.devEmail = "";
              S.devNewEmailInput = "";
              S.devConfirmEmailInput = "";
              S.drawerSettingsRoute = null;
              showToast(tr(`Developer access transferred to ${newE} ✓`, `تم نقل صلاحية المطور إلى ${newE} ✓`));
            } catch {
              showToast(tr("Could not update developer email", "تعذّر تحديث إيميل المطور"));
            } finally {
              S.devUpdatingEmail = false;
              renderSidebar();
            }
          },
          tr("Confirm Transfer", "تأكيد النقل")
        );
        return true;
      }
      if (act === "dismiss-failed-sms") {
        S.dismissedFailedIds.push(actEl.dataset.id);
        S.smsSync.dismissedFailedSmsIdsJson = JSON.stringify(S.dismissedFailedIds);
        await pushSmsSyncSettings(); render(); return true;
      }
      if (act === "theme-cat") { S.themeCatFilter = actEl.dataset.cat || "ALL"; saveDisplayContainerState(); render(); return true; }
      if (act === "select-theme") {
        S.primary.designStyle = actEl.dataset.id;
        applyTheme();
        await pushPrimarySettings();
        render(); return true;
      }
      if (act === "set-pref") {
        S.primary[actEl.dataset.key] = actEl.dataset.val;
        applyTheme();
        await pushPrimarySettings();
        render(); return true;
      }
      if (act === "reset-glass") {
        Object.assign(S.primary, PRIMARY_GLASS_DEFAULTS);
        applyTheme();
        await pushPrimarySettings();
        render(); return true;
      }
      if (act === "confirm-yes") {
        const fn = S.confirmAction;
        S.confirmAction = null;
        closeModal();
        if (typeof fn === "function") await fn();
        return true;
      }
      if (act === "remove-pin") {
        openConfirmModal(tr("Remove Vault PIN?", "إزالة رمز PIN؟"), tr("Are you sure you want to disable PIN protection?", "هل تريد إيقاف القفل برمز PIN؟"), async () => {
          S.webPinEnvelope = null; S.pinUnlocked = true; S.sessionPin = null;
          await saveLocalSnapshot();
          await pushVaultixState({ updatePin: true });
          showToast(tr("PIN lock removed", "تمت إزالة رمز PIN"));
          render();
        });
        return true;
      }
      if (act === "force-cloud-pull") {
        if (S.user) { await setupCloudSync(S.user); showToast(tr("Cloud sync refreshed", "تم تحديث المزامنة")); }
        else showToast(tr("Sign in to sync with cloud", "سجل الدخول أولاً"));
        return true;
      }
      if (act === "clear-local-cache") {
        openConfirmModal(tr("Clear Local Browser Cache?", "مسح التخزين المحلي؟"), tr("This removes cached local browser state without affecting cloud data.", "سيتم مسح البيانات المخزنة مؤقتاً في المتصفح فقط."), () => {
          localStorage.removeItem(STORAGE_KEYS.LOCAL_STATE);
          localStorage.removeItem(STORAGE_KEYS.DISPLAY_CONTAINERS);
          localStorage.removeItem(STORAGE_KEYS.GUEST_ACTIVE);
          clearAllCloudSnapshotCaches();
          showToast(tr("Local cache cleared", "تم مسح التخزين المحلي"));
        });
        return true;
      }
      if (act === "reset-fb-cfg") {
        localStorage.removeItem(STORAGE_KEYS.CONFIG_OVERRIDE);
        location.reload(); return true;
      }
      if (act === "sign-out") {
        const signedOutUid = S.user?.uid || null;
        const prevCloudRealm = signedOutUid ? `cloud_${String(signedOutUid).replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 128)}` : null;
        if (prevCloudRealm) clearDisplayRealmState(prevCloudRealm);
        if (signedOutUid) clearCloudSnapshotCache(signedOutUid);
        try { localStorage.removeItem(STORAGE_KEYS.GUEST_ACTIVE); } catch {}
        resetSessionState(true);
        S.user = null; S.isGuest = false;
        if (S.fbAuth) await signOut(S.fbAuth);
        render(); return true;
      }
      if (act === "open-auth") {
        try { localStorage.removeItem(STORAGE_KEYS.GUEST_ACTIVE); } catch {}
        S.isGuest = false;
        S.__activeDisplayRealmLoaded = null;
        render(); return true;
      }
      if (act === "email-register") {
        const em = document.getElementById("meEmail")?.value?.trim();
        const pw = document.getElementById("mePass")?.value;
        if (!em || !pw) return true;
        try {
          await createUserWithEmailAndPassword(S.fbAuth, em, pw);
          closeModal();
        } catch (err) { showToast(err.message); }
        return true;
      }
      return false;
    }
