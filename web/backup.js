import { pushAssetsSettings, pushCloudSecrets, pushDebtDoc, pushPrimarySettings, pushSmsSyncSettings, pushTransactionDoc } from "./cloud-sync-ops.js";
import { render } from "./router.js";
import { S, defaultAssetsSettings, defaultPrimarySettings, defaultSecrets, defaultSmsSyncSettings, rebuildParsedCaches, saveLocalSnapshot } from "./state.js";
import { applyTheme } from "./theme-engine.js";

    // ------------------------------------------------------------------
    // 16. CRYPTO BACKUP & RESTORE HELPERS
    // ------------------------------------------------------------------
    export function buildBackupPayload() {
      return {
        schemaVersion: 1,
        appVersion: "web-companion-2.0",
        exportedAtMillis: Date.now(),
        settings: S.primary,
        assets: S.assets,
        smsSync: S.smsSync,
        secrets: S.secrets,
        transactions: S.transactions,
        debts: S.debts
      };
    }

    export async function applyRestoredPayload(obj) {
      if (!obj || typeof obj !== "object") throw new Error("Invalid backup payload");
      if (obj.settings) S.primary = { ...defaultPrimarySettings(), ...obj.settings };
      else if (obj.primary) S.primary = { ...defaultPrimarySettings(), ...obj.primary };
      if (obj.assets) S.assets = { ...defaultAssetsSettings(), ...obj.assets };
      if (obj.smsSync) S.smsSync = { ...defaultSmsSyncSettings(), ...obj.smsSync };
      if (obj.secrets) S.secrets = { ...defaultSecrets(), ...obj.secrets };
      if (Array.isArray(obj.transactions)) S.transactions = obj.transactions;
      if (Array.isArray(obj.debts)) S.debts = obj.debts;
      rebuildParsedCaches();
      applyTheme();
      await saveLocalSnapshot();
      await pushPrimarySettings();
      await pushAssetsSettings();
      await pushSmsSyncSettings();
      await pushCloudSecrets();
      if (S.user && S.fbDb && !S.isGuest) {
        for (const tx of S.transactions) await pushTransactionDoc(tx);
        for (const d of S.debts) await pushDebtDoc(d);
      }
      render();
    }

