# Project Rules — Vaultix

## Automatic Android ↔ Web/Desktop Parity (MANDATORY)
- Whenever any feature, UI element, button, text, layout, navigation order, setting, rule, or security behavior is **added, modified, or removed** in the Android app (`app/`), apply the exact equivalent change **automatically** to the Web/Desktop version (`/index.html`, and related web assets like `sw.js` / `manifest.webmanifest` if applicable) in the same turn — without waiting to be asked.
- Likewise, if a change is made to the Web/Desktop version (`/index.html`), mirror it in the Android app (`app/`) unless explicitly restricted to one platform.
- Never hardcode developer emails or secrets in either Android Kotlin code or `/index.html`; keep authorization enforced via server-side Firestore rules (`firestore.rules`).
- Before finishing any turn that edits `/index.html`, validate the inline `<script type="module">` syntax with `node --check`.
- Before finishing any turn that edits Android code (`app/`), verify compilation with `compile_applet`.

## Strict 800-Line File Limit (MANDATORY — NO EXCEPTIONS)
- **Hard limit:** No source, markup, stylesheet, script, test, or rules file (`.kt`, `.java`, `.html`, `.js`, `.mjs`, `.css`, `.rules`) may exceed **800 lines** (`wc -l`).
- **Zero exceptions:** This rule must **never** be ignored, bypassed, or deferred for any reason (no quick patches, no urgent fixes, no "temporary" additions).
- **Target module size:** Aim for **250–600 lines** per split or newly created file so future edits have headroom below 800 lines.
- **No growth on legacy oversized files:** When modifying any pre-existing file that is still over 800 lines before its refactoring phase completes, extract the affected logic into a dedicated cohesive module first — never add lines that keep or push a file further over 800 lines.
- **New files:** Every newly created file must be **≤ 800 lines** from its first write.
- **Single-file platform constraint (`firestore.rules`):** Because Firebase Firestore requires a single `firestore.rules` file, keep it strictly **≤ 800 lines** by consolidating repeated field lists and validators into reusable helper functions rather than splitting it into unsupported files.
- **Web modularization parity:** When splitting `/index.html` into ES modules or external stylesheets, update `firebase.json` (`hosting.ignore`) and `sw.js` (`APP_SHELL` + cache version) in the same turn so Firebase Hosting and offline PWA caching serve all modules properly.
- **Mandatory verification check:** Before finishing any turn that creates or edits files, verify with `wc -l` that every touched file is **≤ 800 lines** (and confirm all syntax/build checks pass: `node --check` for every edited `.js`/`.mjs`/inline `<script>`, `compile_applet` for `app/`).

