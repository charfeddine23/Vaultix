const CACHE_NAME = "vaultix-web-v6";
const APP_SHELL = [
  "/",
  "/index.html",
  "/manifest.webmanifest",
  "/icon-vaultix.svg",
  "/icon-vaultix-512.png",
  "/icon-vaultix-192.png",
  "/icon-vaultix-180.png",
  "/styles/base.css",
  "/styles/components.css",
  "/styles/cards-and-overlays.css",
  "/web/backup.js",
  "/web/card-utils.js",
  "/web/card-visuals.js",
  "/web/catalogs.js",
  "/web/cloud-sync-ops.js",
  "/web/cloud-sync-telemetry.js",
  "/web/crypto.js",
  "/web/events-click-hub.js",
  "/web/events-click-vault.js",
  "/web/events-forms.js",
  "/web/events-lifecycle.js",
  "/web/events-pointer.js",
  "/web/firebase.js",
  "/web/helpers.js",
  "/web/main.js",
  "/web/markets.js",
  "/web/math.js",
  "/web/modals.js",
  "/web/router.js",
  "/web/screens-finance.js",
  "/web/screens-hub.js",
  "/web/screens-settings.js",
  "/web/screens-vaults.js",
  "/web/shell.js",
  "/web/sms-parser.js",
  "/web/state.js",
  "/web/theme-engine.js"
];

self.addEventListener("install", (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) => cache.addAll(APP_SHELL)).catch(() => {})
  );
  self.skipWaiting();
});

self.addEventListener("activate", (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(keys.filter((k) => k !== CACHE_NAME).map((k) => caches.delete(k)))
    )
  );
  self.clients.claim();
});

self.addEventListener("fetch", (event) => {
  const req = event.request;
  if (req.method !== "GET") return;
  const url = new URL(req.url);
  if (url.origin !== self.location.origin) return;

  // Network-first for both navigation and same-origin static assets to prevent stale UI overlap
  event.respondWith(
    fetch(req, { cache: "no-cache" })
      .then((res) => {
        if (res && res.ok) {
          const copy = res.clone();
          caches.open(CACHE_NAME).then((c) => c.put(req, copy)).catch(() => {});
        }
        return res;
      })
      .catch(() =>
        caches.match(req).then((cached) =>
          cached ||
          (req.mode === "navigate" ? caches.match("/index.html") : undefined)
        )
      )
  );
});
