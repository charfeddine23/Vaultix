import { THEMES } from "./catalogs.js";
import { clamp } from "./helpers.js";
import { S } from "./state.js";

    // ------------------------------------------------------------------
    // 5. THEME & LIQUID GLASS CSS ENGINE
    // ------------------------------------------------------------------
    export function resolveEffectiveDark() {
      if (S.primary.themeMode === "DARK") return true;
      if (S.primary.themeMode === "LIGHT") return false;
      return window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches;
    }

    export function hexWithAlpha(hex, alpha) {
      if (!hex || !hex.startsWith("#")) return hex;
      let h = hex.slice(1);
      if (h.length === 3) h = h.split("").map((c) => c + c).join("");
      const r = parseInt(h.slice(0, 2), 16);
      const g = parseInt(h.slice(2, 4), 16);
      const b = parseInt(h.slice(4, 6), 16);
      return `rgba(${r},${g},${b},${alpha})`;
    }

    export function applyTheme() {
      const isDark = resolveEffectiveDark();
      const isAr = S.primary.language === "ar";
      const spec = THEMES.find((t) => t.id === S.primary.designStyle) || THEMES[0];
      const pal = isDark ? spec.dark : spec.light;
      const htmlEl = document.documentElement;
      const root = htmlEl.style;
      const body = document.body;

      htmlEl.lang = isAr ? "ar" : "en";
      htmlEl.dir = isAr ? "rtl" : "ltr";

      body.classList.add("theme-switching");
      body.classList.toggle("light-mode", !isDark);
      body.classList.toggle("amoled-mode", Boolean(isDark && S.primary.amoledBlackEnabled));
      body.classList.toggle("reduce-motion", Boolean(S.primary.reduceMotionEnabled || S.primary.powerSavingModeEnabled));
      body.classList.toggle("breathing-glow", Boolean(S.primary.breathingGlowEnabled && !S.primary.powerSavingModeEnabled));
      body.classList.toggle("shield-active", Boolean(S.primary.screenshotProtectionEnabled));
      body.classList.toggle("no-tnum", !S.primary.tabularNumbersEnabled);
      body.classList.toggle("lg-lab-active", Boolean(S.primary.liquidGlassLabEnabled && !S.primary.powerSavingModeEnabled));
      if (window.__themeSwitchRaf) cancelAnimationFrame(window.__themeSwitchRaf);
      window.__themeSwitchRaf = requestAnimationFrame(() => {
        body.classList.remove("theme-switching");
        window.__themeSwitchRaf = 0;
      });

      const cornerMap = { SHARP: "10px", MEDIUM: "16px", ROUNDED: "22px", PILL: "28px" };
      const radiusCard = S.primary.liquidGlassLabEnabled
        ? `${clamp(S.primary.liquidGlassCornerRadiusDp, 8, 36)}px`
        : (cornerMap[S.primary.cornerStyle] || "22px");

      const fontMap = isAr ? {
        DEFAULT: "'IBM Plex Sans Arabic','Cairo','Inter',system-ui,sans-serif",
        MODERN: "'Cairo','IBM Plex Sans Arabic','Plus Jakarta Sans',sans-serif",
        ROUNDED: "'Cairo','IBM Plex Sans Arabic','Plus Jakarta Sans',sans-serif",
        MONO: "'JetBrains Mono','IBM Plex Sans Arabic',monospace"
      } : {
        DEFAULT: "'Plus Jakarta Sans','Inter','IBM Plex Sans Arabic',system-ui,-apple-system,sans-serif",
        MODERN: "'Inter','Plus Jakarta Sans','IBM Plex Sans Arabic',sans-serif",
        ROUNDED: "'Plus Jakarta Sans','Inter','IBM Plex Sans Arabic',sans-serif",
        MONO: "'JetBrains Mono',ui-monospace,SFMono-Regular,monospace"
      };
      const displayFont = isAr
        ? "'Cairo','IBM Plex Sans Arabic','Plus Jakarta Sans',sans-serif"
        : "'Plus Jakarta Sans','Inter','IBM Plex Sans Arabic',sans-serif";

      const glassAlpha = S.primary.liquidGlassLabEnabled
        ? clamp(S.primary.liquidGlassTintAlpha, 0.12, 0.78)
        : (S.primary.glassIntensity === "TRANSLUCENT" ? 0.56 : S.primary.glassIntensity === "SOLID" ? 0.96 : 0.80);

      const blurPx = S.primary.powerSavingModeEnabled ? 0 : (S.primary.liquidGlassLabEnabled ? clamp(S.primary.liquidGlassBlurRadiusDp, 0, 34) : 18);

      root.setProperty("--bg-start", isDark && S.primary.amoledBlackEnabled ? "#000000" : pal.bgStart);
      root.setProperty("--bg-center", isDark && S.primary.amoledBlackEnabled ? "#020308" : pal.bgCenter);
      root.setProperty("--bg-end", isDark && S.primary.amoledBlackEnabled ? "#000000" : pal.bgEnd);
      root.setProperty("--glass-surface", pal.glassSurface);
      root.setProperty("--glass-card", pal.glassCard);
      root.setProperty("--glass-elevated", isDark ? "rgba(255,255,255,0.045)" : "rgba(15,23,42,0.04)");
      root.setProperty("--dialog-bg", pal.dialogBg);
      root.setProperty("--border-main", pal.border);
      root.setProperty("--border-subtle", pal.borderSubtle);
      root.setProperty("--primary", pal.primary);
      root.setProperty("--secondary", pal.secondary);
      root.setProperty("--text-primary", pal.textPrimary);
      root.setProperty("--text-secondary", pal.textSecondary);
      root.setProperty("--text-muted", pal.textMuted);
      root.setProperty("--success", pal.success);
      root.setProperty("--warning", pal.warning);
      root.setProperty("--error", pal.error);
      root.setProperty("--radius-card", radiusCard);
      root.setProperty("--blur-px", blurPx + "px");
      root.setProperty("--font-main", fontMap[S.primary.fontStylePreference] || fontMap.DEFAULT);
      root.setProperty("--font-display", displayFont);
      root.setProperty("--lg-tint-alpha", String(glassAlpha));
      root.setProperty("--lg-zoom", String(S.primary.liquidGlassLabEnabled ? clamp(S.primary.liquidGlassLensZoom, 0.9, 1.15) : 1.0));
      root.setProperty("--lg-glow-alpha", String(S.primary.liquidGlassLabEnabled ? clamp(S.primary.liquidGlassAccentGlowAlpha, 0, 0.5) : 0.2));
      root.setProperty("--lg-specular", String(S.primary.liquidGlassLabEnabled ? clamp(S.primary.liquidGlassSpecularStrength, 0, 1.4) : 0.85));
      root.setProperty("--lg-dispersion", String(S.primary.liquidGlassLabEnabled ? clamp(S.primary.liquidGlassChromaticDispersion, 0, 0.3) : 0.08));
      root.setProperty("--lg-refraction", String(S.primary.liquidGlassLabEnabled ? clamp(S.primary.liquidGlassRefractionStrength, 0, 28) : 16));
      root.setProperty("--primary-glow", hexWithAlpha(pal.primary, 0.28));
      root.setProperty("--accent-gradient", `linear-gradient(135deg, ${pal.primary}, ${pal.secondary})`);

      const tmeta = document.getElementById("metaThemeColor");
      if (tmeta) tmeta.setAttribute("content", pal.bgStart);
    }

