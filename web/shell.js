import { routeTitle } from "./card-utils.js";
import { svgIcon } from "./card-visuals.js";
import { DRAWER_SETTINGS_ROUTES } from "./firebase.js";
import { avatarImageSrc, esc, tr } from "./helpers.js";
import { renderLiquidGlassLabScreen, renderSettingsAppearance, renderSettingsAuthorisation, renderSettingsDeveloper, renderSettingsDeveloperConsole, renderSettingsLanguage, renderSettingsSecurity, renderThemeEngineScreen } from "./screens-settings.js";
import { renderSettingsAccount } from "./screens-vaults.js";
import { S } from "./state.js";

    // ------------------------------------------------------------------
    // 11. SHELL, DRAWER, TOPBAR & DUAL-MODE DOCK
    // ------------------------------------------------------------------
    export function renderTopbarStatus() {
      const dot = document.getElementById("topSyncDot");
      const txt = document.getElementById("topSyncText");
      if (!dot || !txt) return;
      dot.className = "dot " + (S.syncStatus === "Synced" ? "ok" : S.syncStatus === "Syncing" ? "sync" : S.syncStatus === "Error" ? "err" : "");
      const labels = {
        Local: tr("Local", "محلي"),
        Syncing: tr("Syncing", "جاري المزامنة"),
        Synced: tr("Synced", "متزامن"),
        Error: tr("Sync Err", "خطأ مزامنة")
      };
      txt.textContent = labels[S.syncStatus] || S.syncStatus;
    }

    function renderDrawerSettingsContent(route) {
      switch (route) {
        case "settings_account": return renderSettingsAccount();
        case "settings_authorisation": return renderSettingsAuthorisation();
        case "settings_appearance": return renderSettingsAppearance();
        case "theme_engine": return renderThemeEngineScreen();
        case "liquid_glass_demo": return renderLiquidGlassLabScreen();
        case "settings_security": return renderSettingsSecurity();
        case "settings_language": return renderSettingsLanguage();
        case "settings_developer": return renderSettingsDeveloper();
        case "settings_developer_console": return renderSettingsDeveloperConsole();
        default: return "";
      }
    }

    export function renderSidebar() {
      const el = document.getElementById("sidebarDrawer");
      if (!el) return;
      el.classList.toggle("open", S.drawerOpen);
      document.getElementById("drawerBackdrop")?.classList.toggle("open", S.drawerOpen);

      if (S.drawerSettingsRoute && DRAWER_SETTINGS_ROUTES.has(S.drawerSettingsRoute)) {
        const backIcon = S.primary.language === "ar" ? "arrow-right" : "arrow-left";
        const parentRoute = (S.drawerSettingsRoute === "theme_engine" || S.drawerSettingsRoute === "liquid_glass_demo") ? "settings_appearance" : "";
        el.innerHTML = `
          <div class="drawer-settings-hdr">
            <button type="button" class="icon-btn" style="width:38px;height:38px;border-radius:12px;" data-action="drawer-back" data-parent="${parentRoute}" aria-label="${esc(tr("Back", "رجوع"))}">${svgIcon(backIcon, 17)}</button>
            <div style="font-family:var(--font-display);font-weight:800;font-size:15px;min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">${esc(routeTitle(S.drawerSettingsRoute))}</div>
          </div>
          <div class="drawer-settings-body">${renderDrawerSettingsContent(S.drawerSettingsRoute)}</div>
        `;
        return;
      }

      const fullName = `${S.primary.firstName || ""} ${S.primary.lastName || ""}`.trim() || S.user?.displayName || tr("Vaultix Member", "مستخدم Vaultix");
      const sub = S.primary.localUsername ? `@${S.primary.localUsername}` : (S.user?.email || tr("Local Guest Vault", "خزينة محلية"));
      const avatarHtml = S.secrets.avatarBase64
        ? `<img src="${esc(avatarImageSrc(S.secrets.avatarBase64))}" alt="Avatar" />`
        : esc(fullName.slice(0, 1).toUpperCase());

      const navGroup = (title, items) => `
        <div class="drawer-section-label">${esc(title)}</div>
        ${items.map((it) => `
          <button class="drawer-item ${S.route === it.r ? "active" : ""}" data-nav="${it.r}">
            <span style="display:flex;align-items:center;gap:11px;min-width:0;">
              <span class="drawer-ic">${svgIcon(it.icon, 16)}</span>
              <span style="white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${esc(it.label)}</span>
            </span>
            ${it.badge ? `<span class="badge ${S.route === it.r ? "badge-primary" : ""}" style="${S.route === it.r ? "background:rgba(255,255,255,0.22);color:#fff;border-color:rgba(255,255,255,0.28);" : ""}">${esc(it.badge)}</span>` : ""}
          </button>
        `).join("")}
      `;

      const prefItems = [
        { r: "settings_account", icon: "user", label: tr("Account & Backup", "الحساب والنسخ الاحتياطي") },
        ...(S.isDeveloper ? [{ r: "settings_developer_console", icon: "shield", label: tr("The Developer Console", "The Developer Console") }] : []),
        { r: "settings_authorisation", icon: "shield", label: tr("Permissions", "الأذونات والقدرات") },
        { r: "settings_appearance", icon: "palette", label: tr("Appearance", "المظهر والواجهة") },
        { r: "settings_security", icon: "lock", label: tr("Security & PIN", "الأمان والقفل") },
        { r: "settings_language", icon: "globe", label: tr("Language (EN/AR)", "اللغة") },
        { r: "settings_developer", icon: "settings", label: tr("Developer", "المطور") }
      ];

      el.innerHTML = `
        <div class="drawer-profile-card" data-nav="settings_account">
          <div class="avatar-circle">${avatarHtml}</div>
          <div style="min-width:0;flex:1;">
            <div style="font-family:var(--font-display);font-weight:800;font-size:14.5px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${esc(fullName)}</div>
            <div style="font-size:11.5px;color:var(--text-muted);white-space:nowrap;overflow:hidden;text-overflow:ellipsis;margin-top:1px;">${esc(sub)}</div>
          </div>
          <span class="rtl-flip" style="color:var(--text-muted);display:inline-flex;">${svgIcon("chevron-right", 16)}</span>
        </div>

        ${navGroup(tr("Main Hub", "القائمة الرئيسية"), [
          { r: "cards_hub", icon: "credit-card", label: tr("Cards Hub", "مركز البطاقات") },
          { r: "dashboard", icon: "bar-chart", label: tr("Dashboard", "لوحة التحكم") },
          { r: "income", icon: "trending-up", label: tr("Income", "المداخيل") },
          { r: "expenses", icon: "trending-down", label: tr("Expenses", "المصاريف") },
          { r: "debts", icon: "handshake", label: tr("Debts", "الديون") },
          { r: "insights", icon: "piggy-bank", label: tr("Assets & Saving", "الأصول والادخار") },
          { r: "assets_vault", icon: "landmark", label: tr("Assets Vault", "خزينة الأصول") }
        ])}

        ${navGroup(tr("Vaults & Market", "الخزائن والسوق"), [
          { r: "keys", icon: "key", label: tr("Keys Vault", "خزينة المفاتيح"), badge: S.vaultKeys.length ? String(S.vaultKeys.length) : "" },
          { r: "ccps", icon: "mail", label: tr("CCP's Vault", "الحسابات البريدية"), badge: S.ccpAccounts.length ? String(S.ccpAccounts.length) : "" },
          { r: "square", icon: "repeat", label: tr("Square & Gold", "السكوار والذهب") },
          { r: "baridimob_sync", icon: "message-square", label: tr("BaridiMob SMS Sync", "مزامنة بريدي موب"), badge: S.pendingSms.length ? String(S.pendingSms.length) : "" }
        ])}

        ${navGroup(tr("Preferences & Engine", "الإعدادات والمحرك"), prefItems)}
        ${S.isDeveloper ? (() => {
          const loadedOpen = S.devReports.filter((r) => r.status !== "RESOLVED").length;
          const loadedResolved = S.devReports.filter((r) => r.status === "RESOLVED").length;
          const openCount = Math.max(Number(S.devStats.openErrorsCount || 0), loadedOpen);
          const resolvedCount = Math.max(Number(S.devStats.resolvedErrorsCount || 0), loadedResolved);
          const accent = openCount > 0 ? "var(--error)" : "var(--success)";
          const border = openCount > 0 ? "rgba(244,63,94,0.52)" : "var(--glass-border-subtle)";
          const bg = openCount > 0 ? "rgba(244,63,94,0.12)" : "var(--glass-card)";
          return `
            <button type="button" class="drawer-item" data-action="open-dev-errors" style="margin-top:10px;border:1px solid ${border};background:${bg};border-radius:16px;padding:10px 12px;align-items:center;gap:10px;">
              <span class="drawer-ic" style="color:${accent};background:${openCount > 0 ? "rgba(244,63,94,0.18)" : "rgba(16,185,129,0.16)"};border-radius:10px;width:34px;height:34px;display:inline-flex;align-items:center;justify-content:center;">${svgIcon("shield", 16)}</span>
              <span style="min-width:0;flex:1;text-align:start;">
                <span style="display:block;font-weight:800;font-size:13px;color:var(--text-primary);white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${tr("Open Error Reports", "الأخطاء المفتوحة")}</span>
                <span style="display:block;font-size:11px;color:var(--text-muted);">${resolvedCount} ${tr("resolved", "تم حلها")}</span>
              </span>
              <span class="tabular-nums" style="font-size:17px;font-weight:900;color:${accent};">${openCount}</span>
            </button>
          `;
        })() : ""}
      `;
    }

    export function renderTopbarAndDock() {
      const titleEl = document.getElementById("topbarTitle");
      const subEl = document.getElementById("topbarSubtitle");
      const menuBtn = document.getElementById("menuOrBackBtn");
      const topActions = document.getElementById("topbarNormalActions");
      const ctxActions = document.getElementById("topbarContextActions");
      const dock = document.getElementById("bottomDock");

      const isSubScreen = ["theme_engine", "liquid_glass_demo", "gold_asset_editor", "binance_wallet", "visa_coming_soon", "assets_vault"].includes(S.route);
      if (menuBtn) {
        const backIcon = S.primary.language === "ar" ? "arrow-right" : "arrow-left";
        menuBtn.innerHTML = svgIcon(isSubScreen ? backIcon : "menu", 18);
        menuBtn.dataset.action = isSubScreen ? "go-back" : "toggle-drawer";
      }
      if (titleEl) titleEl.textContent = routeTitle(S.route);
      if (subEl) subEl.textContent = S.primary.localWilayaName ? `${S.primary.localWilayaName} • Vaultix` : "Vaultix Companion";

      document.getElementById("topStealthBtn")?.classList.toggle("btn-primary", S.primary.stealthMode);
      document.getElementById("topShieldBtn")?.classList.toggle("btn-primary", S.primary.screenshotProtectionEnabled);

      if (topActions && ctxActions) {
        topActions.classList.remove("hidden");
        ctxActions.classList.add("hidden");
      }

      if (dock) {
        const insideCardMode = ["dashboard", "income", "expenses", "debts"].includes(S.route);
        const items = insideCardMode ? [
          { r: "cards_hub", icon: "home", label: tr("Hub", "البطاقات") },
          { r: "dashboard", icon: "bar-chart", label: tr("Dash", "لوحة") },
          { r: "income", icon: "trending-up", label: tr("Income", "دخل") },
          { r: "expenses", icon: "trending-down", label: tr("Spend", "مصاريف") },
          { r: "debts", icon: "handshake", label: tr("Debts", "ديون") }
        ] : [
          { r: "cards_hub", icon: "credit-card", label: tr("Cards", "البطاقات") },
          { r: "keys", icon: "key", label: tr("Keys", "المفاتيح") },
          { r: "ccps", icon: "mail", label: tr("CCP", "البريدية") },
          { r: "square", icon: "repeat", label: tr("Square", "السكوار") }
        ];
        dock.innerHTML = items.map((it) => `
          <button class="dock-btn ${S.route === it.r ? "active" : ""}" data-nav="${it.r}">
            <span class="dock-ic">${svgIcon(it.icon, 18)}</span>
            <span class="dock-lb">${esc(it.label)}</span>
          </button>
        `).join("");
      }
      const fab = document.getElementById("dockContextFab");
      if (fab) {
        const showFab = ["cards_hub", "keys", "ccps", "square", "dashboard", "income", "expenses", "debts"].includes(S.route);
        fab.classList.toggle("hidden", !showFab);
        if (showFab) {
          if (S.route === "square") {
            fab.innerHTML = `<span class="${S.refreshingMarkets ? "spin" : ""}" style="display:inline-flex;">${svgIcon("refresh", 20)}</span>`;
            fab.title = tr("Refresh Square Markets", "تحديث أسعار السكوار");
            fab.setAttribute("aria-label", fab.title);
          } else {
            fab.innerHTML = svgIcon("plus", 22);
            const labels = {
              cards_hub: tr("Add Card", "إضافة بطاقة"),
              keys: tr("Add Key", "إضافة مفتاح"),
              ccps: tr("Add CCP", "إضافة حساب بريدي"),
              income: tr("Add Income", "إضافة دخل"),
              expenses: tr("Add Expense", "إضافة مصروف"),
              debts: tr("Add Debt", "إضافة دين"),
              dashboard: tr("Add Transaction", "إضافة معاملة")
            };
            fab.title = labels[S.route] || tr("Add", "إضافة");
            fab.setAttribute("aria-label", fab.title);
          }
          fab.dataset.action = "dock-context-fab";
        }
      }
      renderTopbarStatus();
    }

    export function renderGates() {
      const authGate = document.getElementById("authGate");
      const lockGate = document.getElementById("lockGate");
      const appShell = document.getElementById("appShell");
      const needsAuth = !S.user && !S.isGuest;
      const needsLock = !needsAuth && S.webPinEnvelope && !S.pinUnlocked;

      authGate?.classList.toggle("hidden", !needsAuth);
      lockGate?.classList.toggle("hidden", !needsLock);
      appShell?.classList.toggle("hidden", needsAuth || needsLock);

      if (needsAuth || needsLock) {
        const host = document.getElementById("screenHost");
        const sb = document.getElementById("sidebarDrawer");
        if (host) host.innerHTML = "";
        if (sb) sb.innerHTML = "";
      }

      if (authGate && needsAuth) {
        document.getElementById("authSubtitle").textContent = tr("Sovereign Finance & Encrypted Vault", "الإدارة المالية والخزينة المشفرة");
        document.getElementById("authWelcomeTitle").textContent = tr("Sync Across Android & Web", "تزامن فوري مع تطبيق أندرويد");
        document.getElementById("authWelcomeDesc").textContent = tr(
          "Real-time bidirectional Firestore sync for Edahabia & Visa cards, Debts, Savings, Gold & Crypto, BaridiMob SMS archive, AES-256 Keys & CCPs, and 33 themes.",
          "مزامنة ثنائية الاتجاه لحظياً لبطاقات الذهبية وفيزا، الديون، الادخار، الذهب والكريبتو، أرشيف رسائل بريدي موب، كلمات السر والحسابات البريدية، و33 سمة."
        );
        const gBtn = document.getElementById("authGoogleBtn");
        if (gBtn) {
          gBtn.innerHTML = `
            <svg width="18" height="18" viewBox="0 0 24 24" aria-hidden="true">
              <path fill="#FFFFFF" d="M21.35 11.1h-9.17v2.73h6.51c-.33 3.81-3.5 5.44-6.5 5.44C8.36 19.27 5 16.25 5 12c0-4.1 3.2-7.27 7.2-7.27 3.09 0 4.9 1.97 4.9 1.97L19 4.72S16.56 2 12.1 2C6.42 2 2.03 6.8 2.03 12c0 5.05 4.13 10 10.22 10 5.35 0 9.25-3.67 9.25-9.09 0-1.15-.15-1.81-.15-1.81Z"/>
            </svg>
            <span>${esc(tr("Sign in with Google", "تسجيل الدخول عبر جوجل"))}</span>
          `;
        }
        const emailBtn = document.getElementById("authEmailOpenBtn");
        if (emailBtn) emailBtn.innerHTML = `${svgIcon("mail", 16)} <span>${esc(tr("Email & Password", "البريد الإلكتروني وكلمة المرور"))}</span>`;
        const guestBtn = document.getElementById("authGuestBtn");
        if (guestBtn) guestBtn.textContent = tr("Continue as Local Guest", "المتابعة كضيف محلي");
      }
      if (lockGate && needsLock) {
        document.getElementById("lockGateTitle").textContent = tr("Vaultix Locked", "خزينة Vaultix مقفلة");
        document.getElementById("lockGateSubtitle").textContent = tr("Enter your Vault PIN to decrypt Keys, CCPs & Card Secrets.", "أدخل رمز PIN لفك تشفير الخزينة والبطاقات.");
        document.getElementById("lockSubmitBtn").textContent = tr("Unlock Vault", "فتح الخزينة");
      }
    }

