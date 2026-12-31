    import { initializeApp, getApps, deleteApp } from "https://www.gstatic.com/firebasejs/13.5.1/firebase-app.js";
    import {
      getAuth,
      GoogleAuthProvider,
      signInWithPopup,
      signInWithRedirect,
      getRedirectResult,
      signInWithEmailAndPassword,
      createUserWithEmailAndPassword,
      signOut,
      onAuthStateChanged
    } from "https://www.gstatic.com/firebasejs/13.5.1/firebase-auth.js";
    import {
      initializeFirestore,
      doc,
      collection,
      getDoc,
      getDocs,
      setDoc,
      updateDoc,
      deleteDoc,
      query,
      where,
      orderBy,
      limit,
      getCountFromServer,
      writeBatch,
      onSnapshot,
      serverTimestamp,
      Timestamp
    } from "https://www.gstatic.com/firebasejs/13.5.1/firebase-firestore.js";

    export const DEFAULT_FIREBASE_CONFIG = {
      apiKey: "AIzaSyBlSsc0_rP9nv0eBaP_6MsUjeM9o_fanlw",
      authDomain: "vaultix-2a1b7.firebaseapp.com",
      projectId: "vaultix-2a1b7",
      storageBucket: "vaultix-2a1b7.firebasestorage.app",
      messagingSenderId: "214222358174",
      appId: "1:214222358174:web:8509e5b45b4fcbb3f85d8f",
      measurementId: "G-J7YRWNZ5L3"
    };

    export const STORAGE_KEYS = {
      CONFIG_OVERRIDE: "vaultix_web_firebase_config_v1",
      LOCAL_STATE: "vaultix_web_state_v1",
      CLOUD_CACHE_PREFIX: "vaultix_web_cloud_cache_v1_",
      SESSION_SECRET_KEY: "vaultix_web_session_v1",
      DISPLAY_CONTAINERS: "vaultix_web_display_containers_v1",
      GUEST_ACTIVE: "vaultix_web_guest_active_v1"
    };

    export const VALID_DISPLAY_ROUTES = new Set([
      "cards_hub", "dashboard", "income", "expenses", "debts", "insights",
      "assets_vault", "gold_asset_editor", "binance_wallet", "visa_coming_soon",
      "keys", "ccps", "square", "baridimob_sync", "settings_account",
      "settings_authorisation", "settings_appearance", "theme_engine",
      "liquid_glass_demo", "settings_security", "settings_language", "settings_developer",
      "settings_developer_console"
    ]);
    export const DRAWER_SETTINGS_ROUTES = new Set([
      "settings_account", "settings_authorisation", "settings_appearance",
      "settings_security", "settings_language", "settings_developer",
      "settings_developer_console", "theme_engine", "liquid_glass_demo"
    ]);
    export const WEB_APP_VERSION = "web-2.0";
    export const VALID_TX_SORTS = new Set(["DATE_DESC", "DATE_ASC", "AMT_DESC", "AMT_ASC"]);
    export const VALID_DEBT_SORTS = new Set(["DUE_ASC", "AMT_DESC", "CREATED_DESC"]);

    export const PRIMARY_GLASS_DEFAULTS = {
      liquidGlassLabEnabled: false,
      liquidGlassCornerRadiusDp: 26.0,
      liquidGlassBlurRadiusDp: 22.0,
      liquidGlassRefractionStrength: 16.0,
      liquidGlassEdgeFalloff: 0.28,
      liquidGlassLensZoom: 1.04,
      liquidGlassRefractionCurve: 2.2,
      liquidGlassChromaticDispersion: 0.08,
      liquidGlassSpecularStrength: 0.85,
      liquidGlassTintAlpha: 0.40,
      liquidGlassAccentGlowAlpha: 0.24
    };

    export const TROY_OUNCE_IN_GRAMS = 31.1034768;
    export const USED_GOLD_MELT_FACTOR = 0.95;


export {
  initializeApp,
  getApps,
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signInWithRedirect,
  getRedirectResult,
  signInWithEmailAndPassword,
  createUserWithEmailAndPassword,
  signOut,
  onAuthStateChanged,
  initializeFirestore,
  doc,
  collection,
  getDoc,
  getDocs,
  setDoc,
  updateDoc,
  deleteDoc,
  query,
  where,
  orderBy,
  limit,
  getCountFromServer,
  writeBatch,
  onSnapshot,
  serverTimestamp,
  Timestamp
};
