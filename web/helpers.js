import { STORAGE_KEYS } from "./firebase.js";
import { S } from "./state.js";

    // ------------------------------------------------------------------
    // 3. HELPER UTILITIES
    // ------------------------------------------------------------------
    export const tr = (en, ar) => (S.primary.language === "ar" ? ar : en);
    export const esc = (v) => String(v ?? "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", "\"": "&quot;", "'": "&#39;" }[c]));
    export const uidGen = () => (crypto.randomUUID ? crypto.randomUUID() : "id_" + Date.now() + "_" + Math.random().toString(36).slice(2, 10));
    let __lastSeqRecordId = 0;
    export const nextNumericRecordId = () => {
      const candidate = Math.floor(Date.now() * 100 + Math.random() * 100);
      __lastSeqRecordId = candidate > __lastSeqRecordId ? candidate : (__lastSeqRecordId + 1);
      return __lastSeqRecordId;
    };
    export const normalizeAvatarBase64 = (raw) => {
      const s = String(raw || "").trim();
      if (!s) return "";
      if (s.toLowerCase().startsWith("data:")) {
        const comma = s.indexOf(",");
        if (comma >= 0 && comma < s.length - 1) return s.slice(comma + 1).trim();
      }
      return s;
    };
    export const avatarImageSrc = (raw) => {
      const s = String(raw || "").trim();
      if (!s) return "";
      if (s.toLowerCase().startsWith("data:") || s.startsWith("http://") || s.startsWith("https://")) return s;
      return `data:image/jpeg;base64,${s}`;
    };
    export const docIdForTx = (rawId) => {
      const s = String(rawId || "").trim();
      if (/^\d+$/.test(s)) return `tx_${s}`;
      return s.replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 120) || `tx_${nextNumericRecordId()}`;
    };
    export const docIdForDebt = (rawId) => {
      const s = String(rawId || "").trim();
      if (/^\d+$/.test(s)) return `debt_${s}`;
      return s.replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 120) || `debt_${nextNumericRecordId()}`;
    };
    export const cloudSnapshotKey = (uid) => {
      const clean = String(uid || "").replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 128);
      return clean ? `${STORAGE_KEYS.CLOUD_CACHE_PREFIX}${clean}` : null;
    };
    export const webPendingOpsKey = (uid) => {
      const clean = String(uid || "").replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 128);
      return clean ? `vaultix_web_pending_ops_v1_${clean}` : null;
    };
    export const clearCloudSnapshotCache = (uid) => {
      const key = cloudSnapshotKey(uid);
      if (key) {
        try { localStorage.removeItem(key); } catch {}
      }
    };
    export const clearAllCloudSnapshotCaches = () => {
      try {
        for (let i = localStorage.length - 1; i >= 0; i--) {
          const k = localStorage.key(i);
          if (k && k.startsWith(STORAGE_KEYS.CLOUD_CACHE_PREFIX)) {
            localStorage.removeItem(k);
          }
        }
      } catch {}
    };
    export const activeSnapshotStorageKey = () => {
      if (S.user && !S.isGuest) return cloudSnapshotKey(S.user.uid);
      if (S.isGuest) return STORAGE_KEYS.LOCAL_STATE;
      return null;
    };
    export const safeJsonParse = (str, fallback) => {
      if (!str || typeof str !== "string") return fallback;
      try { return JSON.parse(str); } catch { return fallback; }
    };
    export const clamp = (val, min, max) => Math.max(min, Math.min(max, Number(val)));
    export const fmtDzd = (n) => {
      const v = Number(n || 0);
      return v.toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + " DZD";
    };
    export const fmtNum = (n, d = 2) => Number(n || 0).toLocaleString("en-US", { minimumFractionDigits: d, maximumFractionDigits: d });
    export const fmtDate = (ms) => {
      if (!ms) return "—";
      try { return new Date(Number(ms)).toLocaleDateString(S.primary.language === "ar" ? "ar-DZ" : "en-GB", { day: "2-digit", month: "short", year: "numeric" }); }
      catch { return "—"; }
    };
    export const fmtDateTime = (ms) => {
      if (!ms) return "—";
      try { return new Date(Number(ms)).toLocaleString(S.primary.language === "ar" ? "ar-DZ" : "en-GB", { day: "2-digit", month: "short", hour: "2-digit", minute: "2-digit" }); }
      catch { return "—"; }
    };
    const formatCardNumberGrouped = (raw) => {
      const digits = String(raw || "").replace(/[^0-9*•]/g, "");
      if (!digits) return "";
      return digits.replace(/(.{4})/g, "$1 ").trim();
    };
    export const formatRipGrouped = (raw) => {
      const d = String(raw || "").replace(/\D/g, "");
      if (d.length >= 20) return `${d.slice(0, 3)} ${d.slice(3, 8)} ${d.slice(8, 18)} ${d.slice(18, 20)}`;
      return d.replace(/(\d{3})(\d{0,5})(\d{0,10})(\d{0,2})/, (_, a, b, c, e) => [a, b, c, e].filter(Boolean).join(" "));
    };
    export const maskStealth = (text) => (S.primary.stealthMode ? `<span class="stealth-blur">${text}</span>` : text);
    export const analyzePasswordStrength = (pw, username = "", label = "", duplicateCount = 1) => {
      if (!pw) return { score: 0, level: "WEAK", isReused: false, tipsEn: ["Enter a password"], tipsAr: ["أدخل كلمة سر"] };
      let score = pw.length >= 16 ? 35 : pw.length >= 12 ? 28 : pw.length >= 8 ? 18 : pw.length >= 6 ? 8 : 2;
      const tipsEn = [], tipsAr = [];
      if (pw.length < 8) { tipsEn.push("Use 8+ chars (12+ ideal)"); tipsAr.push("استخدم 8 أحرف على الأقل"); }
      if (/[a-z]/.test(pw)) score += 12; else { tipsEn.push("Add lowercase"); tipsAr.push("أضف أحرفاً صغيرة"); }
      if (/[A-Z]/.test(pw)) score += 15; else { tipsEn.push("Add uppercase"); tipsAr.push("أضف أحرفاً كبيرة"); }
      if (/[0-9]/.test(pw)) score += 13; else { tipsEn.push("Add numbers"); tipsAr.push("أضف أرقاماً"); }
      if (/[^A-Za-z0-9]/.test(pw)) score += 18; else { tipsEn.push("Add symbols"); tipsAr.push("أضف رموزاً خاصة"); }
      const uniq = new Set(pw).size / pw.length;
      if (uniq >= 0.7 && pw.length >= 8) score += 7;
      const lower = pw.toLowerCase();
      if (["123456", "password", "qwerty", "azerty", "admin", "000000"].some((t) => lower.includes(t))) {
        score -= 35; tipsEn.push("Avoid common patterns"); tipsAr.push("تجنب الأنماط الشائعة");
      }
      if (/(0123|1234|2345|3456|abcd|bcde)/.test(lower)) { score -= 18; tipsEn.push("Avoid sequences"); tipsAr.push("تجنب التسلسل"); }
      if (/(.)\1\1/.test(pw)) { score -= 15; tipsEn.push("Avoid repeated chars"); tipsAr.push("تجنب التكرار"); }
      const uTok = username.trim().toLowerCase().split("@")[0];
      const lTok = label.trim().toLowerCase();
      if ((uTok.length >= 3 && lower.includes(uTok)) || (lTok.length >= 3 && lower.includes(lTok))) {
        score -= 22; tipsEn.push("Don't include username/app name"); tipsAr.push("لا تضع اسم الحساب داخل الكلمة");
      }
      const isReused = duplicateCount > 1;
      if (isReused) { score -= 20; tipsEn.push(`Reused in ${duplicateCount} entries`); tipsAr.push(`مكررة في ${duplicateCount} حسابات`); }
      score = clamp(Math.round(score), 0, 100);
      const level = score < 40 ? "WEAK" : score < 65 ? "FAIR" : score < 82 ? "GOOD" : "STRONG";
      if (!tipsEn.length) { tipsEn.push("High entropy & unique"); tipsAr.push("كلمة سر قوية وفريدة"); }
      return { score, level, isReused, tipsEn, tipsAr };
    };
    export const generateStrongPassword = (len = 14) => {
      const upper = "ABCDEFGHJKLMNPQRSTUVWXYZ", lower = "abcdefghijkmnopqrstuvwxyz", dig = "23456789", sym = "!@#$%^&*-_+=";
      const all = upper + lower + dig + sym;
      const chars = [upper[Math.floor(Math.random() * upper.length)], lower[Math.floor(Math.random() * lower.length)], dig[Math.floor(Math.random() * dig.length)], sym[Math.floor(Math.random() * sym.length)]];
      const rnd = crypto.getRandomValues(new Uint32Array(len));
      for (let i = chars.length; i < len; i++) chars.push(all[rnd[i] % all.length]);
      for (let i = chars.length - 1; i > 0; i--) { const j = rnd[i] % (i + 1); [chars[i], chars[j]] = [chars[j], chars[i]]; }
      return chars.join("");
    };
    export function showToast(msg, ms = 2800) {
      const el = document.getElementById("toastBanner");
      if (!el) return;
      el.textContent = msg;
      el.classList.remove("hidden");
      clearTimeout(window.__toastTimer);
      window.__toastTimer = setTimeout(() => el.classList.add("hidden"), ms);
    }
    export async function copyText(val, label = "") {
      try {
        await navigator.clipboard.writeText(String(val || ""));
        showToast(label ? `${label} — ${tr("Copied", "تم النسخ")}` : tr("Copied to clipboard", "تم النسخ للحافظة"));
      } catch {
        showToast(tr("Copy blocked by browser", "تعذر النسخ التلقائي"));
      }
    }

