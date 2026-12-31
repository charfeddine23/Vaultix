import { navigate } from "./card-utils.js";
import { flushWebPendingOps, pushPrimarySettings, pushVaultixState, resetSessionState } from "./cloud-sync-ops.js";
import { setupCloudSync } from "./cloud-sync-telemetry.js";
import { vaultCrypto } from "./crypto.js";
import { GoogleAuthProvider, STORAGE_KEYS, signInWithPopup, signInWithRedirect, signOut } from "./firebase.js";
import { clamp, clearCloudSnapshotCache, showToast, tr } from "./helpers.js";
import { closeModal, openModal } from "./modals.js";
import { render } from "./router.js";
import { renderGates, renderSidebar } from "./shell.js";
import { S, clearDisplayRealmState, defaultSecrets, loadDisplayContainerState, loadLocalSnapshot, rebuildParsedCaches, saveDisplayContainerState, saveLocalSnapshot } from "./state.js";
import { applyTheme } from "./theme-engine.js";

    async function lockVaultNow() {
      if (!S.webPinEnvelope) return;
      if (S.isGuest && S.pinUnlocked && S.sessionPin) {
        await saveLocalSnapshot();
      }
      S.pinUnlocked = false;
      S.sessionPin = null;
      S.secrets = defaultSecrets();
      S.revealedCardSecrets = {};
      S.revealedKeyIds = {};
      rebuildParsedCaches();
      closeModal();
      renderGates();
    }

    // Topbar & Gates direct bindings
    document.getElementById("topInsightsBtn")?.addEventListener("click", () => navigate("insights"));
    document.getElementById("topStealthBtn")?.addEventListener("click", async () => {
      S.primary.stealthMode = !S.primary.stealthMode;
      if (S.primary.stealthMode) S.revealedCardSecrets = {};
      applyTheme();
      await pushPrimarySettings(); render();
    });
    document.getElementById("topShieldBtn")?.addEventListener("click", async () => {
      S.primary.screenshotProtectionEnabled = !S.primary.screenshotProtectionEnabled;
      applyTheme(); await pushPrimarySettings(); render();
    });
    document.getElementById("topLockBtn")?.addEventListener("click", () => {
      if (S.webPinEnvelope) { lockVaultNow(); }
      else openModal("pinSetup");
    });
    document.getElementById("topSyncPill")?.addEventListener("click", async () => {
      if (S.user) { await setupCloudSync(S.user); showToast(tr("Synced with Firestore", "تمت المزامنة مع السحابة")); }
      else { S.isGuest = false; render(); }
    });
    document.getElementById("authLangBtn")?.addEventListener("click", () => {
      S.primary.language = S.primary.language === "ar" ? "en" : "ar";
      applyTheme(); saveLocalSnapshot(); render();
    });
    document.getElementById("authThemeBtn")?.addEventListener("click", () => {
      S.primary.themeMode = S.primary.themeMode === "DARK" ? "LIGHT" : "DARK";
      applyTheme(); saveLocalSnapshot(); render();
    });
    document.getElementById("authGoogleBtn")?.addEventListener("click", async () => {
      if (!S.fbAuth) return;
      const errBox = document.getElementById("authGateStatus");
      try {
        const provider = new GoogleAuthProvider();
        await signInWithPopup(S.fbAuth, provider);
      } catch (e) {
        if (e.code === "auth/popup-blocked") {
          await signInWithRedirect(S.fbAuth, new GoogleAuthProvider());
        } else if (errBox) {
          errBox.textContent = e.message;
          errBox.classList.remove("hidden");
        }
      }
    });
    document.getElementById("authEmailOpenBtn")?.addEventListener("click", () => openModal("emailAuth"));
    document.getElementById("authGuestBtn")?.addEventListener("click", async () => {
      resetSessionState(true);
      S.isGuest = true;
      S.syncStatus = "Local";
      try { localStorage.setItem(STORAGE_KEYS.GUEST_ACTIVE, "1"); } catch {}
      await loadLocalSnapshot(STORAGE_KEYS.LOCAL_STATE);
      loadDisplayContainerState("guest_local");
      S.__activeDisplayRealmLoaded = "guest_local";
      applyTheme();
      render();
    });
    document.getElementById("lockSubmitBtn")?.addEventListener("click", async () => {
      const pin = document.getElementById("lockPinInput")?.value || "";
      const errEl = document.getElementById("lockGateError");
      try {
        await vaultCrypto.decryptWebSecretsEnvelope(pin, S.user?.uid || "guest", S.webPinEnvelope);
        S.sessionPin = pin;
        S.pinUnlocked = true;
        if (!S.user) {
          try {
            const raw = JSON.parse(localStorage.getItem(STORAGE_KEYS.LOCAL_STATE) || "{}");
            if (raw.guestPinSecretsEnvelope) {
              const dec = await vaultCrypto.decryptWebSecretsEnvelope(pin, "guest", raw.guestPinSecretsEnvelope);
              if (dec) S.secrets = { ...defaultSecrets(), ...dec };
            }
          } catch {}
        } else if (S.pendingCloudSecretsEnvelope) {
          try {
            const dec = await vaultCrypto.decryptCloudSecretsV1(S.user.uid, S.pendingCloudSecretsEnvelope);
            if (dec) S.secrets = { ...defaultSecrets(), ...dec };
            S.pendingCloudSecretsEnvelope = null;
          } catch {}
        }
        rebuildParsedCaches();
        if (errEl) errEl.classList.add("hidden");
        document.getElementById("lockPinInput").value = "";
        render();
      } catch {
        if (errEl) {
          errEl.textContent = tr("Incorrect Vault PIN", "رمز PIN غير صحيح");
          errEl.classList.remove("hidden");
        }
      }
    });
    document.getElementById("lockPinInput")?.addEventListener("keydown", (e) => {
      if (e.key === "Enter") document.getElementById("lockSubmitBtn")?.click();
    });
    document.getElementById("lockResetGoogleBtn")?.addEventListener("click", async () => {
      const errEl = document.getElementById("lockGateError");
      try {
        if (S.fbAuth) {
          await signInWithPopup(S.fbAuth, new GoogleAuthProvider());
        }
        S.webPinEnvelope = null;
        S.pinUnlocked = true;
        S.sessionPin = null;
        await saveLocalSnapshot();
        await pushVaultixState({ updatePin: true });
        render();
        openModal("pinSetup");
        showToast(tr("Verified with Google. Set a new Vault PIN.", "تم التحقق عبر جوجل. عيّن رمز PIN جديداً."));
      } catch (e) {
        if (errEl) {
          errEl.textContent = e.message || tr("Google verification failed", "فشل التحقق عبر جوجل");
          errEl.classList.remove("hidden");
        }
      }
    });
    window.addEventListener("online", () => {
      if (S.user && !S.isGuest) flushWebPendingOps();
    });
    let deferredInstallPrompt = null;
    window.addEventListener("beforeinstallprompt", (ev) => {
      ev.preventDefault();
      deferredInstallPrompt = ev;
      document.getElementById("topInstallBtn")?.classList.remove("hidden");
    });
    document.getElementById("topInstallBtn")?.addEventListener("click", async () => {
      if (!deferredInstallPrompt) return;
      deferredInstallPrompt.prompt();
      await deferredInstallPrompt.userChoice;
      deferredInstallPrompt = null;
      document.getElementById("topInstallBtn")?.classList.add("hidden");
    });
    document.getElementById("lockSignOutBtn")?.addEventListener("click", async () => {
      const signedOutUid = S.user?.uid || null;
      const prevCloudRealm = signedOutUid ? `cloud_${String(signedOutUid).replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 128)}` : null;
      if (prevCloudRealm) clearDisplayRealmState(prevCloudRealm);
      if (signedOutUid) clearCloudSnapshotCache(signedOutUid);
      try { localStorage.removeItem(STORAGE_KEYS.GUEST_ACTIVE); } catch {}
      resetSessionState(true);
      S.user = null; S.isGuest = false;
      if (S.fbAuth) await signOut(S.fbAuth);
      render();
    });

    // Auto-lock inactivity monitor
    let lastActivity = Date.now();
    ["pointerdown", "keydown", "scroll"].forEach((ev) => window.addEventListener(ev, () => { lastActivity = Date.now(); }, { passive: true }));
    setInterval(() => {
      const limit = Number(S.primary.autoLockTimeoutSeconds || 0);
      if (limit > 0 && S.webPinEnvelope && S.pinUnlocked && (Date.now() - lastActivity) > limit * 1000) {
        lockVaultNow();
      }
    }, 5000);

    // Interactive 3D Bank Card tilt & dynamic light glare
    let activeTiltedCard = null;
    document.addEventListener("pointermove", (ev) => {
      if (ev.pointerType && ev.pointerType !== "mouse") return;
      if (S.primary?.reduceMotionEnabled) {
        if (activeTiltedCard) {
          activeTiltedCard.style.setProperty("--rx", "0deg");
          activeTiltedCard.style.setProperty("--ry", "0deg");
          activeTiltedCard = null;
        }
        return;
      }
      const card = ev.target?.closest?.(".bank-card-3d");
      if (activeTiltedCard && activeTiltedCard !== card) {
        activeTiltedCard.style.setProperty("--rx", "0deg");
        activeTiltedCard.style.setProperty("--ry", "0deg");
        activeTiltedCard.style.setProperty("--mx", "80%");
        activeTiltedCard.style.setProperty("--my", "20%");
      }
      activeTiltedCard = card || null;
      if (!card) return;
      const rect = card.getBoundingClientRect();
      if (!rect.width || !rect.height) return;
      const px = clamp((ev.clientX - rect.left) / rect.width, 0, 1);
      const py = clamp((ev.clientY - rect.top) / rect.height, 0, 1);
      const rx = ((0.5 - py) * 9).toFixed(2);
      const ry = ((px - 0.5) * 11).toFixed(2);
      card.style.setProperty("--rx", `${rx}deg`);
      card.style.setProperty("--ry", `${ry}deg`);
      card.style.setProperty("--mx", `${(px * 100).toFixed(1)}%`);
      card.style.setProperty("--my", `${(py * 100).toFixed(1)}%`);
    }, { passive: true });
    document.addEventListener("pointerleave", () => {
      if (!activeTiltedCard) return;
      activeTiltedCard.style.setProperty("--rx", "0deg");
      activeTiltedCard.style.setProperty("--ry", "0deg");
      activeTiltedCard.style.setProperty("--mx", "80%");
      activeTiltedCard.style.setProperty("--my", "20%");
      activeTiltedCard = null;
    });

    // Keyboard Escape shortcut to close modals or sidebar drawer
    document.addEventListener("keydown", (ev) => {
      if (ev.key !== "Escape") return;
      if (document.getElementById("activeModalBackdrop")) {
        closeModal();
      } else if (S.drawerOpen) {
        S.drawerOpen = false;
        renderSidebar();
      }
    });

    // Expose safe internal hook for automated crypto self-checks if needed
    window.__vaultixCrypto = vaultCrypto;

    export function flushPendingPersistence() {
      saveDisplayContainerState();
      saveLocalSnapshot();
      if (window.__glassSaveT) {
        clearTimeout(window.__glassSaveT);
        window.__glassSaveT = null;
        pushPrimarySettings();
      }
    }

