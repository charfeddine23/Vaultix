# Project Rules — Vaultix

## Automatic Android ↔ Web/Desktop Parity (MANDATORY)
- Whenever any feature, UI element, button, text, layout, navigation order, setting, rule, or security behavior is **added, modified, or removed** in the Android app (`app/`), apply the exact equivalent change **automatically** to the Web/Desktop version (`/index.html`, and related web assets like `sw.js` / `manifest.webmanifest` if applicable) in the same turn — without waiting to be asked.
- Likewise, if a change is made to the Web/Desktop version (`/index.html`), mirror it in the Android app (`app/`) unless explicitly restricted to one platform.
- Never hardcode developer emails or secrets in either Android Kotlin code or `/index.html`; keep authorization enforced via server-side Firestore rules (`firestore.rules`).
- Before finishing any turn that edits `/index.html`, validate the inline `<script type="module">` syntax with `node --check`.
- Before finishing any turn that edits Android code (`app/`), verify compilation with `compile_applet`.
