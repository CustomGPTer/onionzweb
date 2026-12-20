# OnionzWeb 0.1.0-dev10 (Rev 6) — JavaScript per site

## What changed
- **Allow JavaScript for this site** (browser menu) now asks how long: **This visit only** (as before: ends when all tabs close or a new private session starts) or **Always** (remembered until you turn it off).
- Always-allowed sites are stored as exact origins (scheme, onion address and port) in a new `browser_scripts` table inside the encrypted index. They survive a new private session and app restarts.
- **JavaScript sites** (new, last item in the browser menu) lists the always-allowed sites. Tap one to stop allowing it, or use Remove all.
- **Turn JavaScript off for this site** now also forgets an Always permission.
- Default unchanged: JavaScript is off on every site, and allowed scripts still run under Tor Browser's Safest limits (no fast compilers).
- Clear this site's data keeps the Always permission, like bookmarks; remove it from JavaScript sites.

## Code
- `BrowserPolicy.java`: `always` set, `remember`, `alwaysAllowed`, `loadAlways`, `allowed()` (the union sent to the content guard).
- `BrowserEngine.java`: guard config sends `policy.allowed()`.
- `Store.java`: `browser_scripts` table, `scriptSites()`, `scriptSite(origin, allow)`.
- `BrowserPanel.java`: allow dialog, `applyScripts`, `loadScriptSites`, `scriptSites` list.
- `tests/BrowserPolicyTest.java`: 7 new checks.

## Checked
- All 15 host suites and the 52 UI checks pass. Signing certificate unchanged.
- Not yet run on a phone.
