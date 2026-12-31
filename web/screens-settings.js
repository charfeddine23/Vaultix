import { svgIcon } from "./card-visuals.js";
import { THEMES, THEME_CATEGORIES } from "./catalogs.js";
import { devIsValidEmail, devNormalizeEmail } from "./cloud-sync-telemetry.js";
import { clamp, esc, fmtDateTime, fmtDzd, fmtNum, maskStealth, tr } from "./helpers.js";
import { S, canonicalSmsKey, getAddedSourceSmsIdSet } from "./state.js";
import { resolveEffectiveDark } from "./theme-engine.js";

    export function renderSettingsAuthorisation() {
      const caps = [
        { icon: "cloud", color: "var(--primary)", title: tr("Firestore Real-Time Sync", "مزامنة Firestore اللحظية"), desc: tr("Connected to users/{uid} zero-trust schema", "متصل بقواعد البيانات السحابية المشفرة"), ok: Boolean(S.user) },
        { icon: "lock", color: "var(--success)", title: tr("Web Crypto AES-256-GCM", "التشفير المحلي AES-256-GCM"), desc: tr("Browser hardware-backed SubtleCrypto active", "تشفير المفاتيح والحسابات في المتصفح"), ok: Boolean(window.crypto?.subtle) },
        { icon: "message-square", color: "var(--secondary)", title: tr("BaridiMob SMS Cloud Feed", "استقبال أرشيف بريدي موب"), desc: tr("Synced via Android SMS listener & encrypted archive", "مستلم من تطبيق أندرويد وفك التشفير السحابي"), ok: S.smsSync.baridiMobSmsSyncEnabled },
        { icon: "shield", color: "var(--warning)", title: tr("Privacy Shield & Stealth", "درع الخصوصية ووضع التخفي"), desc: tr("Instant blur & inactivity auto-lock", "تمويه الأرصدة والقفل التلقائي"), ok: S.primary.screenshotProtectionEnabled || S.primary.stealthMode },
        { icon: "globe", color: "var(--primary)", title: tr("Live Exchange & Crypto APIs", "أسعار الصرف والكريبتو المباشرة"), desc: tr("Binance Spot & Open ER-API browser fetch", "جلب مباشر لأسعار الصرف والعملات"), ok: true }
      ];
      return `
        <div class="col-gap">
          <div class="glass-card" style="display:flex;align-items:center;gap:12px;">
            <span class="kpi-ic" style="color:var(--primary);width:42px;height:42px;">${svgIcon("shield", 20)}</span>
            <div>
              <div style="font-weight:900;font-size:17px;">${tr("Vaultix Capabilities & Permissions", "أذونات وقدرات التطبيق")}</div>
              <div style="font-size:12.5px;color:var(--text-muted);margin-top:2px;">${tr("Web companion mirrors Android security gates and encrypted cloud capabilities.", "نسخة الويب تطابق صلاحيات وأمان نسخة أندرويد.")}</div>
            </div>
          </div>
          ${caps.map((c) => `
            <div class="glass-card row-between">
              <div style="display:flex;align-items:center;gap:12px;">
                <span class="kpi-ic" style="color:${c.color};width:40px;height:40px;">${svgIcon(c.icon, 18)}</span>
                <div>
                  <div style="font-weight:800;">${esc(c.title)}</div>
                  <div style="font-size:12px;color:var(--text-muted);">${esc(c.desc)}</div>
                </div>
              </div>
              <span class="badge ${c.ok ? "badge-success" : "badge-warning"}">${c.ok ? tr("ACTIVE", "نشط") : tr("OFF", "متوقف")}</span>
            </div>
          `).join("")}
        </div>
      `;
    }

    export function renderSettingsAppearance() {
      const p = S.primary;
      const curTheme = THEMES.find((t) => t.id === p.designStyle) || THEMES[0];
      return `
        <div class="col-gap">
          <div class="glass-card col-gap" style="gap:12px;">
            <div style="display:flex;align-items:center;gap:10px;">
              <span class="kpi-ic" style="color:var(--primary);">${svgIcon("sun-moon", 17)}</span>
              <div style="font-weight:800;">${tr("Theme Mode", "وضع الإضاءة")}</div>
            </div>
            <div class="seg-tabs">
              ${["DARK", "LIGHT", "SYSTEM"].map((m) => `<button class="seg-tab ${p.themeMode === m ? "active" : ""}" data-action="set-pref" data-key="themeMode" data-val="${m}">${m}</button>`).join("")}
            </div>
          </div>

          <div class="glass-card row-between" style="cursor:pointer;" data-nav="theme_engine">
            <div style="display:flex;align-items:center;gap:12px;">
              <span class="kpi-ic" style="color:var(--secondary);width:42px;height:42px;">${svgIcon("palette", 19)}</span>
              <div>
                <div style="font-weight:800;">${tr("Theme Engine Catalog (33 Signature Themes)", "محرك السمات (33 سمة فاخرة)")}</div>
                <div style="font-size:12px;color:var(--text-muted);">${tr("Active", "الحالي")}: ${esc(tr(curTheme.nameEn, curTheme.nameAr))}</div>
              </div>
            </div>
            <span class="btn btn-sm btn-primary">${tr("Open Gallery", "فتح المعرض")} ${svgIcon(S.primary.language === "ar" ? "arrow-left" : "arrow-right", 14)}</span>
          </div>

          <div class="glass-card row-between" style="cursor:pointer;" data-nav="liquid_glass_demo">
            <div style="display:flex;align-items:center;gap:12px;">
              <span class="kpi-ic" style="color:var(--primary);width:42px;height:42px;">${svgIcon("droplet", 19)}</span>
              <div>
                <div style="font-weight:800;">${tr("Liquid Glass Lab (10 Optical Sliders)", "مختبر الزجاج السائل (10 مؤشرات)")}</div>
                <div style="font-size:12px;color:var(--text-muted);">${p.liquidGlassLabEnabled ? tr("Custom Optics Enabled", "البصريات المخصصة مفعلة") : tr("Tap to tune refraction, blur & dispersion", "تخصيص الانكسار والضبابية والإضاءة")}</div>
              </div>
            </div>
            <span class="btn btn-sm">${tr("Customize", "تخصيص")} ${svgIcon(S.primary.language === "ar" ? "arrow-left" : "arrow-right", 14)}</span>
          </div>

          <div class="glass-card col-gap">
            <div style="display:flex;align-items:center;gap:10px;">
              <span class="kpi-ic" style="color:var(--secondary);">${svgIcon("sliders", 17)}</span>
              <div style="font-weight:800;">${tr("Surface, Typography & Motion", "الأسطح والخطوط والحركة")}</div>
            </div>
            <div class="grid-2">
              <div class="field">
                <label>${tr("Glass Intensity", "كثافة الزجاج")}</label>
                <select data-pref-select="glassIntensity">
                  ${["TRANSLUCENT", "BALANCED", "SOLID"].map((v) => `<option value="${v}" ${p.glassIntensity === v ? "selected" : ""}>${v}</option>`).join("")}
                </select>
              </div>
              <div class="field">
                <label>${tr("Corner Style", "استدارة الزوايا")}</label>
                <select data-pref-select="cornerStyle">
                  ${["SHARP", "MEDIUM", "ROUNDED", "PILL"].map((v) => `<option value="${v}" ${p.cornerStyle === v ? "selected" : ""}>${v}</option>`).join("")}
                </select>
              </div>
              <div class="field">
                <label>${tr("Font Style", "نمط الخط")}</label>
                <select data-pref-select="fontStylePreference">
                  ${["DEFAULT", "MODERN", "ROUNDED", "MONO"].map((v) => `<option value="${v}" ${p.fontStylePreference === v ? "selected" : ""}>${v}</option>`).join("")}
                </select>
              </div>
              <div class="field">
                <label>${tr("Layout Density", "كثافة العرض")}</label>
                <select data-pref-select="layoutDensity">
                  ${["COMPACT", "COMFORTABLE", "LARGE"].map((v) => `<option value="${v}" ${p.layoutDensity === v ? "selected" : ""}>${v}</option>`).join("")}
                </select>
              </div>
            </div>
            ${[
              ["amoledBlackEnabled", tr("AMOLED Pure Black", "أسود AMOLED الكامل")],
              ["breathingGlowEnabled", tr("Breathing Accent Glow", "توهج حيوي متغير")],
              ["tabularNumbersEnabled", tr("Tabular Aligned Figures", "أرقام جدولية متراصة")],
              ["reduceMotionEnabled", tr("Reduce Motion", "تقليل الحركة")],
              ["powerSavingModeEnabled", tr("Power Saving Mode (0 Blur)", "وضع توفير الطاقة")]
            ].map(([k, lbl]) => `
              <div class="row-between" style="padding:10px 0 4px;border-top:1px solid var(--border-subtle);">
                <span style="font-weight:600;font-size:13.5px;">${esc(lbl)}</span>
                <label class="switch"><input type="checkbox" data-pref-toggle="${k}" ${p[k] ? "checked" : ""} /><span class="slider-track"></span></label>
              </div>
            `).join("")}
          </div>
        </div>
      `;
    }

    export function renderThemeEngineScreen() {
      const list = S.themeCatFilter === "ALL" ? THEMES : THEMES.filter((t) => t.category === S.themeCatFilter);
      const isDark = resolveEffectiveDark();
      return `
        <div class="col-gap">
          <div class="glass-card row-between">
            <div style="display:flex;align-items:center;gap:12px;">
              <span class="kpi-ic" style="color:var(--primary);width:42px;height:42px;">${svgIcon("sparkles", 20)}</span>
              <div>
                <div style="font-weight:900;font-size:17px;">${tr("Vaultix Theme Engine (33 Themes)", "محرك السمات (33 سمة)")}</div>
                <div style="font-size:12px;color:var(--text-muted);">${tr("Synced directly with your Android Vaultix appearance.", "يتزامن مباشرة مع تصميم تطبيق أندرويد.")}</div>
              </div>
            </div>
          </div>

          <div class="row-wrap">
            ${THEME_CATEGORIES.map((c) => `
              <button class="btn btn-sm ${S.themeCatFilter === c.id ? "btn-primary" : ""}" data-action="theme-cat" data-cat="${c.id}">${esc(tr(c.en, c.ar))}</button>
            `).join("")}
          </div>

          <div class="grid-3">
            ${list.map((t) => {
              const pal = isDark ? t.dark : t.light;
              const active = S.primary.designStyle === t.id;
              return `
                <div class="glass-card col-gap" style="gap:10px;cursor:pointer;border:2px solid ${active ? pal.primary : pal.borderSubtle};box-shadow:${active ? `0 0 24px ${pal.primary}44` : "none"};background:linear-gradient(145deg,${pal.bgStart},${pal.bgCenter});color:${pal.textPrimary};" data-action="select-theme" data-id="${t.id}">
                  <div class="row-between">
                    <div style="font-weight:800;font-size:14px;">${esc(tr(t.nameEn, t.nameAr))}</div>
                    ${active ? `<span class="badge badge-success">${svgIcon("check", 12)}</span>` : ""}
                  </div>
                  <div style="font-size:11.5px;color:${pal.textSecondary};min-height:32px;line-height:1.4;">${esc(tr(t.taglineEn, t.taglineAr))}</div>
                  <div class="row-wrap" style="gap:7px;">
                    <span style="width:20px;height:20px;border-radius:50%;background:${pal.primary};box-shadow:0 2px 8px ${pal.primary}66;display:inline-block;"></span>
                    <span style="width:20px;height:20px;border-radius:50%;background:${pal.secondary};box-shadow:0 2px 8px ${pal.secondary}55;display:inline-block;"></span>
                    <span style="width:20px;height:20px;border-radius:50%;background:${pal.glassCard};border:1px solid ${pal.border};display:inline-block;"></span>
                  </div>
                </div>
              `;
            }).join("")}
          </div>
        </div>
      `;
    }

    export function renderLiquidGlassLabScreen() {
      const p = S.primary;
      const sliders = [
        ["liquidGlassCornerRadiusDp", tr("Corner Radius (dp)", "استدارة الزوايا"), 8, 36, 1],
        ["liquidGlassBlurRadiusDp", tr("Backdrop Blur (dp)", "ضبابية الخلفية"), 0, 34, 1],
        ["liquidGlassRefractionStrength", tr("Refraction Strength", "قوة الانكسار"), 0, 28, 0.5],
        ["liquidGlassEdgeFalloff", tr("Edge Falloff", "تلاشي الحواف"), 0.1, 0.6, 0.02],
        ["liquidGlassLensZoom", tr("Lens Magnification", "تكبير العدسة"), 0.9, 1.15, 0.01],
        ["liquidGlassRefractionCurve", tr("Refraction Curve", "منحنى الانكسار"), 1.0, 4.0, 0.1],
        ["liquidGlassChromaticDispersion", tr("Chromatic Dispersion", "التشتت اللوني"), 0.0, 0.3, 0.01],
        ["liquidGlassSpecularStrength", tr("Specular Highlight", "اللمعان السطحي"), 0.0, 1.4, 0.05],
        ["liquidGlassTintAlpha", tr("Glass Tint Alpha", "شفافية الزجاج"), 0.12, 0.78, 0.02],
        ["liquidGlassAccentGlowAlpha", tr("Accent Glow Alpha", "توهج الإضاءة"), 0.0, 0.5, 0.02]
      ];
      return `
        <div class="col-gap">
          <div class="glass-card row-between">
            <div style="display:flex;align-items:center;gap:12px;">
              <span class="kpi-ic" style="color:var(--primary);width:42px;height:42px;">${svgIcon("droplet", 19)}</span>
              <div>
                <div style="font-weight:900;font-size:16px;">${tr("Liquid Glass Optics Lab", "مختبر بصريات الزجاج السائل")}</div>
                <div style="font-size:12px;color:var(--text-muted);">${tr("Real-time 10-parameter optical engine synced to Android", "تعديل 10 معايير بصرية متزامنة مع أندرويد")}</div>
              </div>
            </div>
            <label class="switch"><input type="checkbox" data-pref-toggle="liquidGlassLabEnabled" ${p.liquidGlassLabEnabled ? "checked" : ""} /><span class="slider-track"></span></label>
          </div>

          <div style="overflow:hidden;border-radius:26px;padding:6px;">
            <div class="hero-card col-gap" style="border-radius:${clamp(p.liquidGlassCornerRadiusDp, 8, 36)}px;backdrop-filter:blur(${clamp(p.liquidGlassBlurRadiusDp, 0, 20)}px);transform:scale(${clamp(p.liquidGlassLensZoom, 0.9, 1.15)});transition:transform .18s ease,border-radius .18s ease;">
              <div style="display:flex;align-items:center;gap:10px;">
                ${svgIcon("sparkles", 20)}
                <div style="font-weight:900;font-size:16px;">${tr("Live Optical Lens Preview", "معاينة العدسة الزجاجية الحية")}</div>
              </div>
              <div class="mono" style="font-size:12.5px;opacity:.92;">Radius ${fmtNum(p.liquidGlassCornerRadiusDp, 0)}dp • Blur ${fmtNum(p.liquidGlassBlurRadiusDp, 0)}dp • Dispersion ${fmtNum(p.liquidGlassChromaticDispersion, 2)}</div>
            </div>
          </div>

          <div class="glass-card col-gap">
            ${sliders.map(([key, label, mn, mx, step]) => `
              <div style="padding:4px 0;">
                <div class="row-between" style="font-size:12.5px;margin-bottom:6px;">
                  <span style="font-weight:700;">${esc(label)}</span>
                  <span class="mono badge" style="padding:2px 8px;">${fmtNum(p[key], step < 1 ? 2 : 0)}</span>
                </div>
                <input type="range" min="${mn}" max="${mx}" step="${step}" value="${p[key]}" data-glass-slider="${key}" style="width:100%;" />
              </div>
            `).join("")}
            <div class="row-wrap" style="padding-top:8px;">
              <button class="btn" data-action="reset-glass">${svgIcon("refresh", 14)} ${tr("Reset Defaults", "استعادة الافتراضي")}</button>
            </div>
          </div>
        </div>
      `;
    }

    export function renderSettingsSecurity() {
      const p = S.primary;
      return `
        <div class="col-gap">
          <div class="glass-card row-between">
            <div style="display:flex;align-items:center;gap:12px;">
              <span class="kpi-ic" style="color:var(--primary);width:42px;height:42px;">${svgIcon("lock", 19)}</span>
              <div>
                <div style="font-weight:800;">${tr("Web Vault PIN Protection", "حماية رمز PIN للخزينة")}</div>
                <div style="font-size:12px;color:var(--text-muted);">${S.webPinEnvelope ? tr("PIN lock is ACTIVE (PBKDF2 + AES-256-GCM)", "القفل برمز PIN مفعل") : tr("No Web PIN configured yet", "لم يتم تعيين رمز PIN بعد")}</div>
              </div>
            </div>
            <div class="row-wrap">
              <button class="btn btn-sm btn-primary" data-action="open-modal" data-modal="pinSetup">${S.webPinEnvelope ? tr("Change PIN", "تغيير الرمز") : tr("Set Vault PIN", "تعيين PIN")}</button>
              ${S.webPinEnvelope ? `<button class="btn btn-sm btn-danger" data-action="remove-pin">${tr("Remove", "إزالة")}</button>` : ""}
            </div>
          </div>

          <div class="glass-card col-gap">
            <div class="field">
              <label style="display:flex;align-items:center;gap:6px;">${svgIcon("shield", 14)} ${tr("Auto-Lock Inactivity Timeout", "القفل التلقائي عند الخمول")}</label>
              <select data-pref-select="autoLockTimeoutSeconds" data-num="1">
                ${[[-1, tr("Never", "أبداً")], [15, "15s"], [30, "30s"], [60, "1 min"], [300, "5 min"], [600, "10 min"], [1800, "30 min"]].map(([v, l]) => `
                  <option value="${v}" ${Number(p.autoLockTimeoutSeconds) === v ? "selected" : ""}>${l}</option>
                `).join("")}
              </select>
            </div>
            ${[
              ["stealthMode", tr("Stealth Mode (Blur Balances)", "وضع التخفي (إخفاء الأرصدة)")],
              ["stealthOnLaunch", tr("Activate Stealth on Launch", "تفعيل التخفي عند التشغيل")],
              ["screenshotProtectionEnabled", tr("Screenshot & Recents Shield", "حماية الشاشة ومنع الالتقاط")]
            ].map(([k, lbl]) => `
              <div class="row-between" style="padding:10px 0 4px;border-top:1px solid var(--border-subtle);">
                <span style="font-weight:600;font-size:13.5px;">${esc(lbl)}</span>
                <label class="switch"><input type="checkbox" data-pref-toggle="${k}" ${p[k] ? "checked" : ""} /><span class="slider-track"></span></label>
              </div>
            `).join("")}
          </div>
        </div>
      `;
    }

    export function renderSettingsLanguage() {
      return `
        <div class="col-gap">
          <div class="glass-card col-gap">
            <div style="display:flex;align-items:center;gap:12px;">
              <span class="kpi-ic" style="color:var(--primary);width:42px;height:42px;">${svgIcon("globe", 19)}</span>
              <div>
                <div style="font-weight:900;font-size:16px;">${tr("Display Language", "لغة الواجهة")}</div>
                <div style="font-size:12px;color:var(--text-muted);margin-top:2px;">${tr("Full RTL Arabic and LTR English layout support with consistent international card formatting.", "دعم كامل للواجهة العربية من اليمين لليسار مع الحفاظ على التنسيق العالمي لأرقام البطاقات.")}</div>
              </div>
            </div>
            <div class="grid-2">
              <button class="btn ${S.primary.language === "en" ? "btn-primary" : ""}" style="min-height:58px;justify-content:space-between;" data-action="set-pref" data-key="language" data-val="en">
                <span style="display:flex;align-items:center;gap:10px;"><span class="badge mono">EN</span> English (Vaultix Global)</span>
                ${S.primary.language === "en" ? svgIcon("check", 16) : ""}
              </button>
              <button class="btn ${S.primary.language === "ar" ? "btn-primary" : ""}" style="min-height:58px;justify-content:space-between;" data-action="set-pref" data-key="language" data-val="ar">
                <span style="display:flex;align-items:center;gap:10px;"><span class="badge mono">DZ</span> العربية (الجزائر)</span>
                ${S.primary.language === "ar" ? svgIcon("check", 16) : ""}
              </button>
            </div>
          </div>
        </div>
      `;
    }

    export function renderSettingsDeveloper() {
      return `
        <div class="col-gap">
          <div class="glass-card col-gap">
            <div style="display:flex;align-items:center;gap:12px;">
              <span class="kpi-ic" style="color:var(--secondary);width:42px;height:42px;">${svgIcon("settings", 19)}</span>
              <div>
                <div style="font-weight:900;font-size:16px;">${tr("Vaultix Web Companion Diagnostics", "معلومات المطور والاتصال")}</div>
                <div style="font-size:12px;color:var(--text-muted);">${tr("Real-time cloud synchronization and cryptographic telemetry", "حالة المزامنة السحابية والتشفير الفوري")}</div>
              </div>
            </div>
            <div class="glass-card" style="padding:14px;background:var(--glass-elevated);font-size:12.5px;color:var(--text-secondary);line-height:1.75;">
              <div>• Firebase Project: <b>vaultix-2a1b7</b></div>
              <div>• Auth UID: <span class="mono">${esc(S.user?.uid || "Local Guest")}</span></div>
              <div>• Primary Sync Doc: <span class="mono">users/${esc(S.user?.uid || "{uid}")}/vault_settings/primary</span></div>
              <div>• Cloud Secrets Envelope: <b>VAULTIX_CLOUD_SECRETS_V1</b> (HKDF/HMAC-SHA256 + AES-256-GCM)</div>
              <div>• SMS Archive Format: <b>v1_cloud$</b> (Per-UID Cryptographic Text Envelope)</div>
              <div>• Loaded Transactions: <b>${S.transactions.length}</b> • Debts: <b>${S.debts.length}</b> • Archived SMS: <b>${S.archivedSms.length}</b></div>
            </div>
            <div class="row-wrap">
              <button class="btn btn-primary" data-action="force-cloud-pull">${svgIcon("refresh", 15)} ${tr("Force Sync Now", "مزامنة فورية")}</button>
              <button class="btn" data-action="open-modal" data-modal="fbConfig">${svgIcon("sliders", 15)} ${tr("Firebase Config Override", "تعديل إعدادات Firebase")}</button>
              <button class="btn btn-danger" data-action="clear-local-cache">${svgIcon("trash", 15)} ${tr("Clear Local Browser Cache", "مسح الذاكرة المؤقتة")}</button>
            </div>
          </div>
        </div>
      `;
    }

    export function renderSmsBalanceLogSectionHtml() {
      const processedSet = new Set(Array.isArray(S.processedSmsKeys) ? S.processedSmsKeys : []);
      const chronological = [...S.smsBalanceHistory].sort((a, b) => Number(a.timestampMillis || 0) - Number(b.timestampMillis || 0));
      const deltaById = {};
      for (let i = 0; i < chronological.length; i++) {
        const cur = chronological[i];
        const prev = i > 0 ? chronological[i - 1] : null;
        if (prev && Number.isFinite(Number(cur.balance)) && Number.isFinite(Number(prev.balance))) {
          deltaById[cur.id] = Number(cur.balance) - Number(prev.balance);
        } else {
          deltaById[cur.id] = null;
        }
      }
      const newestFirst = [...chronological].reverse();
      const visible = S.smsShowAllBalanceHistory ? newestFirst : newestFirst.slice(0, 8);
      return `
        <div class="glass-card col-gap" style="gap:10px;margin-top:8px;">
          <div class="row-between">
            <div>
              <div style="font-weight:800;font-size:14.5px;">${tr("Transactions & Balance Log", "سجل العمليات والأرصدة")}</div>
              <div style="font-size:11.5px;color:var(--text-muted);">${tr("Dismissed operations live here and never re-suggest.", "العمليات المتجاهَلة تبقى هنا ولا يُعاد اقتراحها.")}</div>
            </div>
            ${newestFirst.length ? `<button class="btn btn-sm btn-danger" data-action="sms-clear-balance-history">${svgIcon("trash", 13)} ${tr("Clear", "مسح")}</button>` : ""}
          </div>
          ${visible.length ? (() => { const addedSourceIds = getAddedSourceSmsIdSet(); return visible.map((snap) => {
            const baseKey = canonicalSmsKey(snap.id);
            const isAdded = addedSourceIds.has(baseKey) || processedSet.has(`added_log_${baseKey}`);
            const effDelta = (snap.hasTransaction && Number(snap.transactionAmount || 0) > 0)
              ? (snap.isExpense ? -Number(snap.transactionAmount) : Number(snap.transactionAmount))
              : deltaById[snap.id];
            const canAdd = !isAdded && ((snap.hasTransaction && Number(snap.transactionAmount || 0) > 0) || (effDelta !== null && Math.abs(effDelta) > 0.005));
            const color = effDelta === null ? "var(--text-muted)" : (effDelta > 0.005 ? "var(--success)" : (effDelta < -0.005 ? "var(--error)" : "var(--text-muted)"));
            const label = effDelta === null ? tr("Opening", "رصيد افتتاحي") : (effDelta > 0.005 ? `+${fmtDzd(effDelta)}` : (effDelta < -0.005 ? `-${fmtDzd(Math.abs(effDelta))}` : tr("Sync", "مزامنة")));
            const peeked = Boolean(S.smsPeekRawIds[snap.id]);
            return `
              <div class="tx-row" style="flex-direction:column;align-items:stretch;gap:6px;" data-sms-log-id="${esc(snap.id)}">
                <div class="row-between" style="gap:8px;cursor:pointer;" data-action="sms-log-peek" data-id="${esc(snap.id)}">
                  <div style="min-width:0;flex:1;">
                    <div style="font-weight:700;font-size:13px;">${esc(snap.sender || "ALG Poste")}</div>
                    <div style="font-size:11px;color:var(--text-muted);">${fmtDateTime(snap.timestampMillis)}</div>
                    ${isAdded ? `<span class="badge" style="margin-top:4px;background:rgba(16,185,129,0.16);color:var(--success);border-color:rgba(16,185,129,0.4);">${tr("Added ✓", "مضافة ✓")}</span>` : ""}
                  </div>
                  <div style="text-align:end;">
                    <div class="tabular-nums" style="font-weight:800;font-size:13px;color:${color};">${maskStealth(esc(label))}</div>
                    <div class="tabular-nums" style="font-size:11px;color:var(--text-muted);">${tr("Solde:", "الرصيد:")} ${maskStealth(esc(fmtDzd(snap.balance || 0)))}</div>
                  </div>
                </div>
                ${peeked && snap.rawBody ? `<div style="font-size:11.5px;padding:8px 10px;border-radius:10px;background:var(--glass-surface);color:var(--text-secondary);">${esc(S.primary.stealthMode ? "••••••" : snap.rawBody)}</div>` : ""}
                ${canAdd ? `<div style="display:flex;justify-content:flex-end;"><button class="btn btn-sm" data-action="sms-log-add-to" data-id="${esc(snap.id)}" data-delta="${effDelta === null ? "" : String(effDelta)}">Add To</button></div>` : ""}
              </div>
            `;
          }).join(""); })() : `<div style="font-size:12.5px;color:var(--text-muted);padding:12px 0;text-align:center;">${tr("No balance log entries yet.", "لا توجد أرصدة مسجلة بعد.")}</div>`}
          ${newestFirst.length > 8 ? `<button class="btn btn-sm" data-action="sms-toggle-balance-history">${S.smsShowAllBalanceHistory ? tr("Show Latest 8", "عرض أحدث 8") : `${tr("Show All", "عرض الكل")} (${newestFirst.length})`}</button>` : ""}
        </div>
      `;
    }

    export function renderSettingsDeveloperConsole() {
      if (!S.isDeveloper) {
        return `
          <div class="glass-card" style="text-align:center;padding:24px;color:var(--text-muted);">
            <div style="font-weight:800;color:var(--text-primary);margin-bottom:6px;">${tr("Access Restricted", "صلاحية مرفوضة")}</div>
            <div style="font-size:12.5px;">${tr("This console is restricted to the verified developer account.", "هذه الوحدة مخصصة لحساب المطور المؤكّد فقط.")}</div>
          </div>
        `;
      }
      const loadedOpen = S.devReports.filter((r) => r.status !== "RESOLVED").length;
      const loadedResolved = S.devReports.filter((r) => r.status === "RESOLVED").length;
      const openCount = Math.max(Number(S.devStats.openErrorsCount || 0), loadedOpen);
      const resolvedCount = Math.max(Number(S.devStats.resolvedErrorsCount || 0), loadedResolved);
      const filtered = S.devReports.filter((r) => {
        if (S.devStatusFilter === "OPEN") return r.status !== "RESOLVED";
        if (S.devStatusFilter === "RESOLVED") return r.status === "RESOLVED";
        return true;
      });
      const normNew = devNormalizeEmail(S.devNewEmailInput);
      const normConf = devNormalizeEmail(S.devConfirmEmailInput);
      const isValidNew = devIsValidEmail(normNew);
      const matches = normNew.length > 0 && normNew === normConf;
      const isDiff = normNew !== devNormalizeEmail(S.devEmail);
      const canTransfer = isValidNew && matches && isDiff && !S.devUpdatingEmail;

      return `
        <div class="col-gap">
          <div class="row-between">
            <span style="font-size:11.5px;color:var(--text-muted);font-weight:700;">${tr("Live stats & sanitized logs", "إحصائيات مباشرة وتقارير محمية")}</span>
            <button type="button" class="icon-btn" style="width:36px;height:36px;" data-action="dev-refresh" ${S.devLoadingConsole ? "disabled" : ""} aria-label="Refresh">
              <span class="${S.devLoadingConsole ? "spin" : ""}" style="display:inline-flex;">${svgIcon("refresh", 16)}</span>
            </button>
          </div>
          ${S.devErrorMessage ? `<div class="glass-card" style="border-color:rgba(244,63,94,0.5);color:var(--error);font-size:12px;">${esc(S.devErrorMessage)}</div>` : ""}
          <div class="kpi-grid">
            <div class="glass-card" style="padding:10px 12px;">
              <div class="kpi-label">${tr("Total Users", "إجمالي المستخدمين")}</div>
              <div class="tabular-nums" style="font-size:20px;font-weight:900;">${Number(S.devStats.totalUsers || 0)}</div>
              <div style="font-size:10.5px;color:var(--primary);">+${Number(S.devStats.newUsers7d || 0)} ${tr("in 7d", "آخر 7 أيام")}</div>
            </div>
            <div class="glass-card" style="padding:10px 12px;">
              <div class="kpi-label">${tr("Active (7d)", "نشطون (7 أيام)")}</div>
              <div class="tabular-nums" style="font-size:20px;font-weight:900;">${Number(S.devStats.activeUsers7d || 0)}</div>
              <div style="font-size:10.5px;color:var(--success);">${tr("Zero-PII count", "بدون بيانات خاصة")}</div>
            </div>
          </div>
          <div class="seg-tabs">
            <button type="button" class="seg-tab ${S.devTab === "ERRORS" ? "active" : ""}" data-action="dev-tab" data-tab="ERRORS">${tr("Errors", "تقارير الأخطاء")}</button>
            <button type="button" class="seg-tab ${S.devTab === "ACCESS" ? "active" : ""}" data-action="dev-tab" data-tab="ACCESS">${tr("Dev Email", "إيميل المطور")}</button>
          </div>
          ${S.devTab === "ERRORS" ? `
            <div class="row-wrap" style="gap:6px;">
              <button type="button" class="btn btn-sm ${S.devStatusFilter === "OPEN" ? "btn-danger" : ""}" data-action="dev-filter" data-filter="OPEN">${tr("Open", "مفتوحة")} (${openCount})</button>
              <button type="button" class="btn btn-sm ${S.devStatusFilter === "RESOLVED" ? "btn-success" : ""}" data-action="dev-filter" data-filter="RESOLVED">${tr("Resolved", "محلولة")} (${resolvedCount})</button>
              <button type="button" class="btn btn-sm ${S.devStatusFilter === "ALL" ? "btn-primary" : ""}" data-action="dev-filter" data-filter="ALL">${tr("All", "الكل")}</button>
              ${resolvedCount > 0 ? `<button type="button" class="btn btn-sm" data-action="dev-clear-resolved" title="${esc(tr("Clear resolved", "مسح المحلولة"))}">${svgIcon("trash", 13)}</button>` : ""}
            </div>
            ${filtered.length ? filtered.map((r) => {
              const exp = Boolean(S.devExpandedReportIds[r.id]);
              const resolved = r.status === "RESOLVED";
              return `
                <div class="glass-card col-gap" style="gap:6px;padding:12px;border-color:${resolved ? "rgba(16,185,129,0.4)" : "rgba(244,63,94,0.4)"};">
                  <div class="row-between">
                    <span class="badge">${esc(r.source)}</span>
                    <span style="font-size:10.5px;color:var(--text-muted);">${r.createdAtMs ? fmtDateTime(r.createdAtMs) : "—"}</span>
                  </div>
                  <div style="font-weight:800;font-size:13px;word-break:break-word;">${esc(r.errorType)}</div>
                  ${r.message ? `<div style="font-size:11.5px;color:var(--text-secondary);word-break:break-word;">${esc(r.message)}</div>` : ""}
                  <div style="font-size:10px;color:var(--text-muted);">v${esc(r.appVersion || "?")} • ${esc(r.androidVersion || "?")} • ${esc(r.screen || "app")}</div>
                  ${r.stackTrace ? `
                    <button type="button" class="btn btn-sm" data-action="dev-expand-report" data-id="${esc(r.id)}">${exp ? tr("Hide stack trace", "إخفاء التفاصيل") : tr("Show stack trace", "عرض التفاصيل")}</button>
                    ${exp ? `<pre style="margin:0;padding:8px;border-radius:10px;background:var(--glass-surface);font-size:9.5px;white-space:pre-wrap;word-break:break-word;direction:ltr;text-align:left;max-height:180px;overflow:auto;">${esc(r.stackTrace)}</pre>` : ""}
                  ` : ""}
                  <div class="row-wrap" style="gap:6px;margin-top:4px;">
                    <button type="button" class="btn btn-sm ${resolved ? "" : "btn-success"}" data-action="dev-toggle-status" data-id="${esc(r.id)}" data-next="${resolved ? "OPEN" : "RESOLVED"}">${resolved ? tr("Reopen", "إعادة فتح") : tr("Mark Resolved", "تم الحل")}</button>
                    <button type="button" class="btn btn-sm btn-danger" data-action="dev-delete-report" data-id="${esc(r.id)}">${svgIcon("trash", 13)} ${tr("Delete", "حذف")}</button>
                  </div>
                </div>
              `;
            }).join("") : `<div class="glass-card" style="text-align:center;padding:18px;font-size:12px;color:var(--text-muted);">${tr("No error reports.", "لا توجد تقارير أخطاء.")}</div>`}
          ` : `
            <div class="glass-card col-gap" style="gap:10px;padding:12px;">
              <div style="font-weight:800;font-size:13px;">${tr("Current Developer Email", "الحساب المطور الحالي")}</div>
              <div class="mono" style="font-size:12px;color:var(--success);padding:8px 10px;border-radius:10px;background:var(--glass-surface);direction:ltr;text-align:left;word-break:break-all;">${esc(S.devEmail)}</div>
              <div style="font-size:11px;color:var(--warning);background:rgba(245,158,11,0.12);padding:8px 10px;border-radius:10px;">
                ${tr("Double-check the new email. Access transfers immediately and this account will lose console access.", "تأكد من الإيميل مرتين. فور التغيير ستنتقل الصلاحية للإيميل الجديد ويفقد هذا الحساب الوصول للكونسول.")}
              </div>
              <div class="field"><label>${tr("New Email", "الإيميل الجديد")}</label><input id="devNewEmailInput" type="email" value="${esc(S.devNewEmailInput)}" dir="ltr" /></div>
              <div class="field"><label>${tr("Confirm New Email", "تأكيد الإيميل الجديد")}</label><input id="devConfirmEmailInput" type="email" value="${esc(S.devConfirmEmailInput)}" dir="ltr" /></div>
              <button type="button" class="btn btn-primary" data-action="dev-transfer-email" ${canTransfer ? "" : "disabled"}>${S.devUpdatingEmail ? "..." : tr("Save Developer Email", "حفظ وتغيير إيميل المطور")}</button>
            </div>
          `}
        </div>
      `;
    }

