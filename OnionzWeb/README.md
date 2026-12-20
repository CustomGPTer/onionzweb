# OnionzWeb 0.1.0-dev11

## What's new in dev11

Install dev11 over your existing OnionzWeb; do not uninstall or clear its data. versionCode is 11. OnionzWeb is now open source under GPL-3.0. About shows the source address (as text only) and a credit line. No other change.

A separate Android app combining the supplied Onionz 0.2.0 search/crawler with a Tor Browser-derived internal Gecko browser. This is an **ARM64 development build**, not a production anonymity product, an official Tor Browser release, or an independently audited browser.

## What's new in dev10

Install dev10 over your existing OnionzWeb; do not uninstall or clear its data. versionCode is 10; package, signing identity, engine and browser settings are unchanged. JavaScript can now be allowed per site for this visit only or always: always-allowed sites are kept in the encrypted index, survive a new private session and are managed under JavaScript sites in the browser menu. Every other site stays script-free at Safest. Details: docs/FIXES_dev10.md.

## What's new in dev9

Install dev9 over your existing OnionzWeb; do not uninstall or clear its data. versionCode is 9; package, signing identity, engine and browser settings are unchanged. Scheduled refresh now carries on in short runs until it finishes and survives restarts; notification-icon, unlock-screen and version-line fixes; TorusApps opening screen, About section and More apps card. Details: docs/FIXES_dev9.md.

## Privacy hardening, links and Android 16 fixes in dev8

Install dev8 over your existing OnionzWeb app; do not uninstall or clear its data. Package, signing identity, encrypted-index format and crawler settings are unchanged; versionCode is 8. You confirmed dev7 loads pages, so dev7's engine-resource fix is kept as it is.

**Links in the browser.** Tapping an onion link is about as safe as typing its address: the onion-only guard still applies, each site gets its own Tor route, the previous site's address is not passed on and third-party cookies stay blocked. Links set to open a new window now open in a new tab (eight-tab limit) instead of being blocked. A page that is running scripts must ask before opening a tab, and popups a page opens by itself stay blocked. Long-press a link to see its full address in four-character groups, open it in a new tab or copy it; copied links are marked sensitive so Android hides the clipboard preview. When a link or redirect moves a tab to a different onion site, a banner shows the new address in groups, with a tick if it is a site you have bookmarked. The main real danger with onion links is a fake copy of a site with a near-identical address; check the banner before entering anything.

**Harder to recognise.** The audit found that sites could pick out OnionzWeb from Tor Browser users without running any script. The engine now runs at Tor Browser's Safest security level (SVG images, maths display, graphite/SVG fonts and fast script compilers off), matching Tor Browser's Safest users. The content guard's added page policy is cut to script, worker and plugin rules only; the onion-only network rule is still enforced by the invisible request listener. Engine settings that only made OnionzWeb different (notifications, game controllers, camera listing, HTTPS-only mode, encrypted-hello) are back to Tor Browser's defaults. WebSockets, which the old setting did not actually disable in this engine, are now blocked explicitly by the guard. Every setting OnionzWeb writes is now checked to exist in the pinned engine; one other inert setting was removed and 31 important settings are read back at start-up.

**JavaScript per site.** Still available from the menu, but it now runs under Safest limits (slower, much harder to exploit), and the warning says plainly that any site you allow can tell you are using OnionzWeb. Back/forward navigation re-applies the exact-origin rule, and the back-forward page cache is off so turning JavaScript off takes effect.

**New private session** now restarts OnionzWeb: fresh browser profile and fresh Tor routes, so a site you visit before and after cannot link the two by route. Tabs close, reconnecting takes about 10–30 seconds, app lock asks again if it is on, and crawling stays paused until you resume it. Your Tor entry relay stays the same, as in Tor Browser.

**Text selection** offers copy, cut, paste and select-all only. Android's Translate/Search style actions, which hand page text to other apps outside Tor, are removed, and pages cannot read the clipboard.

**Crawler.** It now introduces itself with Tor Browser for Android's identity instead of the name OnionzWebBot, and still obeys robots.txt. After you leave the browser it waits a random 10–30 minutes before resuming, so its pause does not line up with your visit; if the app is in the background when that time comes, it resumes the next time you open OnionzWeb. Its Tor no longer opens a network port: it listens only on a private socket file that other apps cannot see or use, still onion-only. Results whose address contains a code (the part after ?) show a "link code" marker; long-press the result, or use the saved-text reader, to open it without the code.

**Android fixes.** Back now works on Android 16 (page back in the browser, then the search screen, then out of the app). The app now makes room for the status bar, gesture bar and keyboard. The search screen tells the keyboard not to learn or sync what you type. Downloads use the site's real filename, and the save prompt now warns that opening a file in another app can bypass Tor and reveal your IP address. The recovery bundle's build tools are packaged in the correct folders with run permissions, so `python3 build.py` works straight after unzipping.

**Still to confirm on your phone:** new-tab links, the long-press menu and site banner; New private session restart; the back gesture and screen edges; that crawling (including HTTPS onions) works through the private socket. If HTTPS onions now appear in the crawl's failed list, report it: that path was tested on the host Java runtime, not Android's TLS library. Remaining known differences from Tor Browser: no site-icon requests and the page area size set by OnionzWeb's own toolbars. Not independently audited; no live traffic capture has been done.

## Isolated-process resource packaging repair in dev7

Install dev7 over your existing OnionzWeb app; do not uninstall or clear its data. Package/signing identity, encrypted-index format and crawler settings are unchanged; versionCode is 7.

The complete dev6 phone report confirms working Tor/guard readiness, two kill callbacks across the first attempt and an explicit retry, two page-start callbacks, no content paint and a closed selected session. Android reports isolated exits as reason 1 (process exited) with status 0, or reason 0 (unknown), and no sampled memory. This is not evidence of a Java/native crash or a low-memory cause. Records are not tied to a selected PID, and zero sampled memory does not prove zero use.

Investigation found a resource-access mismatch: this Tor engine's extractOmnijar helper puts omni.ja in app-private no-backup storage. The upstream native launcher passes the GRE archive path to child processes, while OnionzWeb explicitly enables Android isolated content processes with a different UID and no ordinary access to that private storage. The engine's release startup code also has deliberate early-exit paths for unavailable GRE resources. This is a concrete compatibility concern consistent with the report, not a captured on-device stack trace proving the exact exit path.

Dev7 packages the original, hash-verified omni.ja bytes uncompressed and aligned inside the installed APK, using Gecko's existing nested-archive support. A single explicit build-time override changes GeckoThread.extractOmnijar(Context) to return a File for Context.getPackageResourcePath(). It no longer extracts those shared engine resources into app-private data. The browser profile, index, credentials and other user data remain private. No native library or omnijar content is modified, and process isolation remains enabled. The unused compressed omnijar input is omitted from the delivered APK; the original pinned vendor APK remains in the recovery bundle.

A signed-artifact regression compares 121,213 retained engine methods to the pinned input, allowing only the reviewed five-instruction resource locator. It checks all original native libraries and the resource archive byte for byte, resource storage/alignment, and rejection of the delivered dev6 layout. Guard, recovery and APK checks pass again. This build repairs the packaging mismatch; successful Android resource loading and page rendering remain unverified until tested on the phone. If it still stops, retry once and copy the updated Connection details. No direct fallback or sandbox weakening was added.

## Stopped-tab recovery and diagnostics in dev6

Dev6 retained the package/signing identity, encrypted-index format and crawler settings, with versionCode 6.

The user's dev5 report confirms Tor and privacy settings ready, a working guard heartbeat with 157 acknowledgements, no ongoing rejection and the address no longer queued. A separate content-process stopped message appears with blank tabs. This confirms the guard reply repair, but not successful page rendering. The older message conflated actual crashes with Android process kills and the app left the SDK-closed session in normal tab handling. The screenshot cannot establish whether the original termination was a native crash, Java initialization error, memory-pressure kill or another cause.

Dev6 marks stopped tabs explicitly, displays a native error page with Retry, Close tab and Connection details, and prevents readiness heartbeats from reactivating a closed session. Retry reopens the same private session/tab before loading the validated onion address; it requires the app to be unlocked/foreground, crawler drained, Tor and protection gates ready. It does not create another tab or continuously retry. A repeated failure returns to the error page. You can also use Go or the bottom Retry control to retry a stopped tab. Old page history is not restored after a process stop.

Connection details now distinguishes crash and kill callbacks, counts stopped tabs/manual retries/page starts/paints, and reports whether the selected session is open. On Android 11+ it includes up to three matching current-runtime browser process exits with a fixed role/reason and numeric status/signal/memory values. Android 10 shows an unsupported notice. Android may omit isolated-process exits or report only an ambiguous signal; absence of a record is not proof of no failure. It never reads crash trace streams, free-text descriptions, addresses, titles or credentials and never uploads automatically. Use Copy details after a repeat failure.

This is a **recovery and diagnostic update**, not a confirmed fix for the underlying content-process termination. The current environment has no Android device/emulator, so the native failure has not been reproduced here. Eighteen recovery state checks plus source/API privacy contracts pass, alongside the guard and signed-APK checks. Android process isolation and all onion/Tor/privacy gates remain enabled. Do not treat this development build as independently audited or guaranteed anonymous.

## Native guard reply repair in dev5

Dev5 retained the package/signing identity, encrypted-index format and crawler settings, with versionCode 5.

The user's dev4 connection reports show Tor bootstrapped, privacy settings verified, the private blank startup document ready, and 8–15 guard hello messages accepted, but zero acknowledgements and zero identity/protocol rejections. This demonstrates that the extension starts and its messages reach the app, narrowing the failure to the reply/acknowledgement path.

Inspection found BrowserEngine.config returned org.json.JSONObject. Incoming native messages are represented as JSONObject, but the outgoing JNI callback supports GeckoBundle and primitive/array types; JSONObject is not an accepted reply class. The upstream native unboxer rejects that class and returns before delivering success, matching repeated hellos without acknowledgements. Dev5 returns a typed GeckoBundle containing the same protocol version, generation, online flag and script-origin array. Guard protocol remains version 2; the packaged extension version is 1.2.

A new regression inspects the actual signed APK: it rejects dev4's JSONObject return type and accepts dev5's typed bundle and fields. A host harness runs the unchanged upstream Firefox 153.7 ESR UnboxValue function with JNI/JS type stand-ins to reproduce the rejected/supported classes. These are transport contract checks, not Android/libxul execution. Earlier JS guard mocks bypassed native reply conversion and therefore missed this defect. Existing guard, policy, lease and signed-APK checks pass again. Successful live loading on a phone remains unverified.

The content guard, private blank startup window, strict onion destination checks, preference verification, Tor requirement and heartbeat expiry remain enforced. No direct-network fallback was added.

## Content guard startup repair in dev4

Dev4 retained the package/signing identity, encrypted-index format and crawler settings, with versionCode 4.

The user reports "Tor connected · waiting for the content guard". This means Tor bootstrap succeeded but the browser has not received a fresh content-guard acknowledgement. It is a protection startup problem, rather than evidence that an onion site is offline.

The pinned engine defers some extension background startup until its first browser window emits startup notifications. Previously OnionzWeb waited for the guard before opening a window. Dev4 opens an internal private, script-disabled about:blank window before installing the guard, permits only that exact blank address in this window, and closes it after the first real onion page starts. It also rebinds the extension instance returned after the private-browsing grant/reload. The native handshake now verifies the SDK's packaged extension identity and extension environment; web content cannot use it.

Guard messages now have a deadline and retry after a stalled native reply. A guard that cannot register request blockers reports failure and cannot acknowledge readiness. Old protocol replies, rejected acknowledgements and late replies remain blocked. Connection details adds blank-window state and handshake counts/rejection reasons without website addresses. A missing startup acknowledgement gets an actionable timeout instead of an indefinite wait.

Host tests cover these changes, including a simulation of the pinned engine's actual startup promises. The APK is built and checked on the host; successful dev4 loading on Android and live Tor traffic remain unverified. No guard or onion-only restriction was bypassed.

## Search-link handover fix in dev3

Dev3 preserved the package/signing identity, encrypted-index format and crawler settings, with versionCode 3.

Dev2 queued a clicked search link until browser readiness, but left the address bar blank during startup. Pressing Go on that empty field produced the v3-address warning. Dev3 immediately displays the complete queued URL, starts new tabs with that URL, keeps manual address drafts separate from passive page updates, and distinguishes an empty field from an invalid address. Typing a different address cancels an older pending automatic navigation. Normal-web destinations remain blocked.

Startup failures now remain visible when later Tor progress callbacks arrive. A privacy-setting mismatch identifies the setting name, without exposing its value or website addresses. Tap the browser status line, or use Menu > Connection details > Copy details, to obtain a manual diagnostic report of startup stages. The report contains no page URLs, page titles, passwords, keys, profile paths or browser history, and is never uploaded automatically.

This repair addresses the address handover/feedback defects. A separate Tor/engine/guard startup failure may still prevent live loading. If a page remains blocked, paste the copied connection details so the actual startup stage can be investigated. No privacy safeguard was disabled to force pages to load. Actual successful Tor browsing remains unverified.

## Installation fix in dev2

The user's dev1 installation failed with Android's generic App not installed message. Inspection found its resources.arsc table was ZIP-compressed and misaligned; Android rejects that layout for apps targeting Android 11/API 30 or later. Dev2 stores the table uncompressed and aligns it to four bytes, with a required post-sign check. The packaging regression tests reproduce the old failure and validate the corrected layout.

The engine dex composition also incorrectly wrote original DEX 038 files as DEX 035. Dev2 preserves each original engine file's opcode/DEX format rather than selecting dexlib's older default. The cache now includes the composer source and full engine hash so a corrected composer cannot silently reuse older output. Browser/crawler logic, package, icon and signing key are retained. VersionCode is increased to 2.

These are verified packaging repairs. The user has since confirmed that dev2 opens and reaches the browser UI; successful live page loading is still unconfirmed. Do not uninstall Onionz or clear its data; OnionzWeb remains a separate package.

## Install

Install `OnionzWeb_0_1_0_dev9_arm64.apk` normally on an ARM64 Android 10+ phone. It uses package `com.onionzweb.app`, versionCode 9, and its original dedicated OnionzWeb signing identity. It installs separately from Onionz and has the same launcher artwork. It does not update or access Onionz's private index. Existing Onionz data and signing material are untouched. Transfer starting addresses explicitly with source JSON export/import if wanted; exported JSON is unencrypted.

Future OnionzWeb updates must retain this package and `signing/OnionzWeb_Release.p12`. Increase the versionCode in both the manifest and build script. Installing a matching future update over OnionzWeb is how to retain its data. Uninstalling or clearing Android app data deletes the private index and local keys; the recovery ZIP cannot restore a phone's Keystore or indexed pages.

## Browser

Tap a search result title or its Open in browser action to open a new internal tab. Read saved text remains available. Browser in the bottom navigation opens the private browser without changing the existing search results/scroll position. The browser address bar is for v3 onion HTTP/HTTPS URLs, ports 80/443 only; it is not an external search provider.

Controls: back, forward, refresh/stop, add tab, close tab, tab list and Search. Eight tabs maximum; reaching the limit prompts the user to close a tab. Links that open a new window open in a new tab; long-press a link for its full address, Open in new tab and Copy. A banner shows the address when a link takes you to a different onion site. Inactive sessions stop pending loads and media and disable page JavaScript. Engine suspension is not claimed to freeze all browser internals.

The menu provides JavaScript permission for the exact scheme/host/port origin (this visit only, or always), a JavaScript sites list, bookmarks, separate encrypted browser history (off by default), site clearing, New private session and Help. This-visit permissions do not carry into a new private session; always-allowed origins are stored in the encrypted index and do. First-party private-session cookies are allowed and third-party cookies blocked. Other onion frames do not inherit script permission. Remote web fonts, native Android HLS fetching, worker, plugin, WebRTC, WebSocket, WebTransport, external app launch and upload paths are disabled or blocked; some sites will not work. Camera/microphone/location permissions are not declared. Media autoplay is disabled in the engine configuration; actual playback still needs device validation.

Last-tab closure closes all private sessions and requests a complete engine storage/cache/permission cleanup. A new private session restarts the app with a fresh profile and fresh Tor routes. Clearing a site covers its onion service and subdomains and closes related tabs; deliberately saved bookmarks/history and the crawled index remain. Browser profiles are stored separately from the index, deleted at every cold process start, and never restored as tabs. Android flash/storage deletion is not a forensic-erasure guarantee. Tor's guard/transport state is not a browser cookie and is not advertised as a new identity/IP.

Downloads require an explicit confirmation and Android's location picker. Bytes come from Gecko's Tor-routed response stream, never system DownloadManager or another browser. Redirects remain under the request guard. Files are never opened automatically. This first development build limits each download to 200 MB, cancels when leaving active browsing (except its own location picker), and tries to remove partial documents on failure. A provider may refuse deletion; inspect the chosen location if a save fails. Exported files are outside the private session and app encryption.

The original crawler keeps its default four workers (1–6), page slider 10–Unlimited (default 1,000), storage slider 200 MB–10 GB (default 3 GB), robots controls, saved-text reader, app lock and encrypted FTS index. A tested lease cancels/drains crawling before browsing begins and permits resume only when it was previously running and no later manual pause occurred. Crawler and browser use different Tor implementations/native libraries, data directories and session contexts. The crawler presents the Tor Browser for Android identity, reaches its Tor only through a private onion-only socket file, and waits a random 10–30 minutes after browsing before resuming. This separation is not proof of unlinkability.

## Foundation and privacy limits

The supplied `tor-browser-android-aarch64-16.0.2.apk` is the pinned binary engine dependency. Its APK signature verifies; its certificate names The Tor Project. Independent verification against an out-of-band publisher trust anchor was not performed. Its SHA-256 is `e937a744fae08a34ea0bd22fa69f6007affe859c51f9ff1a6ba02d1dc0394108`.

The build retains Tor-patched Gecko, the built-in Tor provider, ARM64 native libraries, engine runtime assets and the complete original resource table, with the explicit single resource-locator override described above. It replaces the original application/manifest/UI, retains no Fenix/Firebase/analytics initialization entries, and uses its own packaged request guard. Original unused application classes remain in the engine dex; their presence is not presented as an initialized analytics service. Duplicate baseline dependency classes are removed when composing dex. Compile-only API headers are generated from the actual supplied APK and never used as runtime implementations. Retained engine method bodies are checked against the original, with only that reviewed locator allowed to differ.

An explicit startup configuration sets Tor Browser's Safest security level and disables direct proxy fallback, local onion DNS/DoH, prefetch/prediction, UDP/WebRTC paths, background telemetry/update/check services and disk content cache. Critical engine preferences are read back at runtime; protection failure blocks live browsing. A private-enabled, packaged WebExtension blocks non-onion content requests and redirects, applies per-origin script CSP, and uses a short-lived native heartbeat. Native navigation also checks destinations. Live loads wait for crawler drain, Tor bootstrap, preference verification and the guard handshake. There is no external ACTION_VIEW fallback. Certificate exceptions are never accepted. Online public OCSP/remote certificate-update requests are disabled to avoid public-web content dependencies; platform/engine certificate validation remains in place.

The browser uses a separate Gecko surface. Untrusted pages never receive the local interface's `Android` JavaScript bridge, local assets or database APIs. The local WebView remains network-blocked. Browser native messaging is restricted to the packaged extension background, without content scripts or exposed extension resources. Screenshot/recent-preview protection, app lock, Keystore-wrapped SQLCipher keys and backup exclusions remain enabled.

These are implementation controls, **not evidence that every Android engine path is leak-free**. This integration from a pinned APK is experimental, not a supported official Tor Browser distribution, and should receive an independent Android/network review before privacy-sensitive use. Complete anonymity and error-free operation cannot be promised. Engine automatic updates are disabled; ship a reviewed new app build for security updates.

## Build and recovery

Keep the PRIVATE ZIP private: its dedicated PKCS#12 key and `signing/password.txt` permit signing future OnionzWeb updates. The password is supplied only inside the private bundle. The public certificate and fingerprints are included separately. The original Onionz private key is not in this bundle.

Unzip on Linux x86_64 and run:

```sh
python3 build.py
```

No Android Studio or Gradle is required. Bundled JDK 21, Android Build Tools 37.0.0, Android 37.2 platform (including android.jar), dependencies, API generator, dex tools and exact Tor APK support rebuilding the app offline. The browser engine is a binary input: this is **not** a complete Firefox/Tor C++ source tree or a toolchain to rebuild Tor Browser itself. Original engine source is published at https://dist.torproject.org/torbrowser/16.0.2/src-firefox-tor-browser-153.7.0esr-16.0-1-build2.tar.xz . Retain upstream licenses/notices; see docs/DEPENDENCIES.md and docs/Tor-Gecko-license.html. This product is not endorsed by the Tor Project or Mozilla.

Host tests:

```sh
python3 tests/run.py
python3 tests/startup_regression.py
python3 tests/sql_test.py
python3 tests/queue_claim_test.py
python3 tests/browser-tests.py
python3 tests/address-state-tests.py
python3 tests/guard-startup-tests.py
python3 tests/upstream-startup-test.py
python3 tests/reply-transport-tests.py
python3 tests/content-recovery-tests.py
python3 tests/engine-resource-tests.py
python3 tests/tor-socket-tests.py
python3 tests/engine-config-tests.py
python3 tests/apk-check.py
python3 tests/packaging-regression.py
```

The local HTML UI suite additionally requires Node.js and Playwright/Chromium. These test-only packages are not needed to build/install the app and are not bundled. Set NODE_PATH to your Playwright installation and ONIONZ_CHROMIUM to your Chromium/headless-shell executable, then run `node tests/ui-test.cjs`.

See docs/TEST_REPORT.md for what was and was not tested, docs/HANDOVER.md for continuation, and docs/onionz-baseline for historical baseline records (not current OnionzWeb results).
