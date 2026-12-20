# OnionzWeb 0.1.0-dev10 validation — 3 December 2026

## Current dev10 validation

All 15 host suites pass on the dev10 APK. browser-tests gains 7 policy checks for always-allowed JavaScript sites (exact origin only, survives a new session, guard receives the origin, turning off forgets it, stored list accepts only valid onion origins). Local UI (Playwright/Chromium): 52 checks pass. Signing certificate unchanged; engine DEX composition reused unchanged. Not tested on Android: the Allow JavaScript dialog, the JavaScript sites list and the stored list loading at browser start.


## Current dev9 validation

All 15 host suites pass on the dev9 APK (run.py, startup_regression, sql_test, queue_claim_test, browser-tests, address-state-tests, guard-startup-tests, upstream-startup-test, reply-transport-tests, content-recovery-tests, engine-resource-tests, tor-socket-tests, engine-config-tests, apk-check, packaging-regression). Local UI (Playwright/Chromium): 52 checks pass. Signing certificate unchanged. Not tested on Android: the scheduled-refresh job chain, boot persistence, the run-time notification icon and the opening screen.


## Current dev8 validation

Dev8 applies the network-leak and fingerprinting audit. You confirmed dev7 loads pages on your phone; dev8 keeps that engine-resource layout unchanged (engine DEX composition reused, all native libraries and resource bytes unchanged, signing certificate SHA-256 3dd51ec6a896cb6ff6dd9d077d0249cf4a885e5d07211ab50f208b8036bbf870 as dev7).

Executed on the host for dev8, all passing:

- Crawler core and HTTP client through the new Tor socket path: 41 checks; parallel crawl: 42 checks.
- New crawler Tor-socket suite: 13 checks — fetch over a real Unix socket file, onion name sent unresolved, Tor Browser identity and language in request headers with no app or bot name, TLS layered over the socket (JDK), Tor onion error codes, non-onion destinations refused before Tor is contacted, direct sockets disabled, missing socket fails closed.
- New engine configuration suite: 30 checks — every preference written exists in the pinned engine (none inert), 31 runtime-verified preferences, Safest values match Tor Browser's own table, removed deviations stay removed, crawler identity matches the engine's 153 ESR version, source contracts for selection menu, new-window handling, history JavaScript rule, back callback, insets, keyboard flag and the restart process, and the signed APK carries exactly these preferences and the minimal guard policy.
- Link rules: 16 checks (new-tab/ask/block decisions, cross-site detection, chunked addresses, link codes, download filenames including RFC 6266 and path tricks).
- Browser policy 25; crawl lease 14 (including delayed resume carried across browser re-entry, claimed once, 10–30 minute range); content guard 59 (adds: no script-free page directives, websockets blocked whichever scheme is reported).
- Address/status 23; guard startup 20; upstream startup simulation; native reply transport; renderer recovery 18 plus contracts; engine resources; SQLite startup 20, SQL 4, queue 3; static APK checks; packaging regression 9 (2 skipped as before).
- Local UI (Playwright/Chromium): 52 checks, including link-code marker, long-press Open without code and normal tap unchanged.

Not tested: anything on Android. In particular new-tab links, the link menu and site banner, the New private session restart, the Android 16 back gesture, screen-edge spacing, the keyboard flag, and crawling through the private Unix socket (TorService SETCONF at runtime, LocalSocket, and Android's TLS library for HTTPS onions). No live Tor traffic capture. Not independently audited.


## Current dev7 validation

The full dev6 report records two content-kill callbacks, no crash callback, one manual retry, two page starts, no content paint, and a closed selected session. Tor and the guard remain ready. Android reports three recent isolated exits with reason 1/status 0, reason 0/status 0 and reason 1/status 0; PSS/RSS samples are zero. These do not establish a memory issue or a Java/native crash. There is no selected PID correlation or on-device stack trace; some exits may be normal cleanup.

A resource-access mismatch was found. The actual pinned GeckoThread.extractOmnijar method reads assets/omni.ja.xz and writes omni.ja under Context.getNoBackupFilesDir(). Upstream GeckoChildProcessHost passes the GRE omnijar path to content processes. Isolated processes use a different Android UID with restricted access to app-private files. Upstream Omnijar.cpp opens the supplied path and also includes release-build QuickExit paths for invalid/unavailable startup GRE arguments. This supports a startup-resource compatibility defect; it does not prove which native branch ran on the user's phone. We have no local Android execution or SELinux trace.

Dev7 packages the unchanged resource ZIP as an uncompressed, aligned assets/omni.ja entry in the installed APK, using the existing native nested-archive path. Its sole engine method override is GeckoThread.extractOmnijar(Context): return new File(context.getPackageResourcePath()). No other engine method or native library is intentionally changed. Engine resources are code, not user data; private profile/index protections remain. Isolated processes stay enabled, with no ordinary process fallback or sandbox relaxation.

Executed for dev7:

- New signed-APK resource regression rejects the actual dev6 layout, verifies the exact original 34,686,323 resource bytes/SHA-256, stored/aligned APK asset and absence of obsolete compressed input.
- 121,213 retained engine methods compared to the pinned original by access flags, registers, resolved references, opcodes, literals, branch offsets, switch/array payloads and exception handlers. Only the reviewed five-instruction APK resource locator differs. All original native library payloads match byte for byte. Compile-only headers remain excluded from runtime.
- Browser policy/lease/guard, identity/startup and stopped-tab recovery tests rerun. The prior native reply contract regression remains in place. Resource-table, DEX-format, manifest/component/permission, original icon/backup XML, signature and 16 KB alignment checks run against the current versionCode 7 APK.

Current logs: engine-resource-tests.txt, browser-tests.txt, guard-startup-tests.txt, content-recovery-tests.txt, reply-transport-tests.txt, apk-checks.txt, packaging-regression.txt, apk-verification.txt and alignment.txt. Unrelated earlier results are retained history. Recovery rebuild/payload comparison is recorded in recovery-verification.txt.

Resource SHA-256: 5182c02222015c8ae93cf2b5a01a13ca53ba5d8ce8f5f911963db0cd053b62e4. Native library and input engine hashes are preserved. TorEngineTools performs the narrowly scoped helper rewrite with signature/private-storage preconditions and requires exactly one override. The build cache includes that tool's source hash. scripts/engine_resources.py verifies the pinned engine/archive before packaging.

Primary source evidence:

- https://lists.torproject.org/mailman3/hyperkitty/list/tbb-commits@lists.torproject.org/thread/4KSG6GK62UENGKZ34GCWHRMFNNQ2LI2Y/ (Tor's compressed/extracted omnijar change)
- https://raw.githubusercontent.com/mozilla-firefox/firefox/FIREFOX_153_7_0esr_RELEASE/ipc/glue/GeckoChildProcessHost.cpp (GRE path propagation)
- https://raw.githubusercontent.com/mozilla-firefox/firefox/FIREFOX_153_7_0esr_RELEASE/xpcom/build/Omnijar.cpp (path opening, wrapped omnijar support and Android release early exits)
- https://firefox-source-docs.mozilla.org/mobile/android/geckoview/project/isolated-process/overview.html (isolated UID/file access)

**Not verified:** actual APK resource access from the Android isolated process, successful page paint, whether this mismatch caused the recorded exits, device-specific lifecycle/compatibility and independent privacy/network behavior. This is a concrete compatibility repair with host/static evidence, not a confirmed on-phone cure or anonymity audit.

## Current dev6 validation

The latest user photo confirms the dev5 native reply fix is working on their phone: Tor ready, privacy settings verified, 159 hellos / 157 guard acknowledgements, fresh heartbeat, no last rejection, startup not blocked, five tabs and no queued address. The user reports a blank page with the generic content-process stopped message. A single historical reject with no current reject does not establish a handshake failure. No successful remote page paint is confirmed.

The original handler mapped onKill to onCrash, printed a message, and left the SDK-closed session eligible for readiness activation and reload. Upstream and the pinned engine's GeckoSession delegate flow close the session before these callbacks. Dev6 repairs this handling with explicit stopped state and guarded same-tab reopening. It does NOT establish what originally terminated the content process. No sandbox, process isolation, onion restrictions, certificate checks or Tor gates were disabled as a speculative workaround.

Executed for dev6:

- 18 actual BrowserTabRecovery state checks: live/closed/stale-open usability, repeated readiness heartbeat gating, explicit retry, offline/unprotected and invalid-destination denial, single reopen, crash versus system kill, thrown reopen failure, repeated failure during retry and later recovery without an automatic retry loop.
- Source contracts verify separate SDK callbacks, readiness closed-session gate, foreground/unlocked/drained/Tor/guard requirements, strict onion URL validation, reopen before load, no additional tab, native retry/error UI, API-30 boundary and numeric/enum-only exit diagnostics. These are host/source checks, not Android UI or process lifecycle execution.
- Browser policy/lease/extension tests, identity/startup tests and address/status tests rerun successfully. The native reply contract test and signed APK inspection confirm the dev5 GeckoBundle repair remains present.
- Current packaging regressions, package/versionCode 6, signature identity, resource-table/DEX-format requirements, exact icon/backup XML, component classes, minimal permissions and ARM64/16 KB alignment are checked again.

Logs: content-recovery-tests.txt, browser-tests.txt, guard-startup-tests.txt, address-state-tests.txt, reply-transport-tests.txt, apk-checks.txt, packaging-regression.txt, apk-verification.txt and alignment.txt. Other results below are retained history. Recovery reproducibility is recorded in recovery-verification.txt.

The new manual Connection details report reads at most three matching current-runtime browser exits through Android ApplicationExitInfo on API 30+. It emits only fixed process roles/reason labels and numeric code/status/PSS/RSS; it does not read free-text descriptions, trace streams or state summaries. Records can be absent or ambiguous, particularly for isolated processes; signal 9 alone does not prove low-memory termination. Android 10 has an explicit unavailable result. No diagnostic is uploaded automatically. Actual API execution and tab reopening still need on-device validation.

Primary API/source references:

- https://mozilla.github.io/geckoview/javadoc/mozilla-central/org/mozilla/geckoview/GeckoSession.ContentDelegate.html (onCrash/onKill close the session; reopening is supported)
- https://developer.android.com/reference/android/app/ActivityManager#getHistoricalProcessExitReasons(java.lang.String,int,int)
- https://developer.android.com/reference/android/app/ApplicationExitInfo
- https://developer.android.com/about/versions/11/features#app-process-exit-reasons (some kills are reported only as a signal)

**Unresolved:** the cause of the initial renderer termination, successful live remote loading, actual dev6 recovery on Android and independent network/privacy testing. This update provides recovery and evidence for further diagnosis; it is not a verified cure for the underlying failure.

## Current dev5 validation

User photographs of dev4 diagnostics show Tor Bootstrapped/ready, preferences verified, guard installed/private-enabled, and the private startup blank document ready. Guard hellos increase from 8 to 15, with zero acknowledgements, zero rejects, no last rejection, no heartbeat and the address still queued. Thus guard execution and inbound native identity/protocol checks work; no successful page load is shown. The extension-startup window added in dev4 is working on this device, but it did not repair outgoing replies.

The outgoing config() method returned JSONObject. The pinned engine's WebExtensionController converts INBOUND messages to JSON for the app, then resolves its reply directly through EventCallback. The upstream Firefox 153.7 ESR native EventDispatcher UnboxValue supports GeckoBundle and primitive/typed array values, not JSONObject. NativeCallbackDelegateSupport returns on failed unboxing without invoking success, explaining a stuck native-message promise followed by the dev4 timeout/retry. Dev5 returns GeckoBundle directly using the exact pinned Java API signatures and same four configuration fields.

Executed for dev5:

- A C++ host harness compiles the unchanged, hash-pinned upstream UnboxValue function against simple JNI/JS type stand-ins. It rejects an unsupported JSONObject class and accepts GeckoBundle, strings, booleans, numeric values and origin arrays. This is an isolated native conversion contract test, not the actual Android JNI or Tor-patched libxul binary. The complete upstream file, MPL notice, release URL and SHA-256 are in docs/upstream.
- A dexlib-based regression inspects the actual signed APK's config() method, rejecting the delivered dev4 return type, and checking dev5 returns/allocates GeckoBundle with integer protocol, numeric generation, boolean online and string-array origins. It rejects any JSONObject construction in that method.
- 25 browser policy, 10 crawler lease, 50 extension host/mocked checks and 36 identity/20 startup host checks rerun successfully. Earlier JS mocks passed ordinary JavaScript objects directly and did not test JNI serialization; the new signed-APK/native contract regression addresses that gap.
- Nine packaging regressions, current APK structure, unique dex/component classes, original icon/backup XML, DEX format preservation, signature, package/versionCode 5, minimal permissions and ARM64/16 KB alignment pass again.

Current logs: reply-transport-tests.txt, browser-tests.txt, guard-startup-tests.txt, apk-checks.txt, packaging-regression.txt, apk-verification.txt and alignment.txt. Earlier unrelated results below are retained baseline records, not newly executed checks. Recovery rebuild/payload comparison is recorded in recovery-verification.txt.

No privacy policy was relaxed. Dev5 installation, real JNI/native callback execution on Android, successful Tor page loading and an independent network/privacy audit remain unverified. The diagnostics and transport source establish a concrete app defect; they do not establish that no further integration issue exists.

## Current dev4 validation

The user reports "Tor connected · waiting for the content guard" after dev3. This is on-phone evidence of Tor bootstrap and an unmet guard-readiness gate, not a successful browser page load.

The first-window startup dependency was traced in the pinned engine's own ExtensionParent.sys.mjs, parent/ext-backgroundPage.js and chrome/geckoview/content/geckoview.js. Tests extract these from the hash-pinned APK, check the background deferral and window notifications, and execute the original promise setup with simulated observer events. Without events the promises remain pending; the corresponding first-window signals resolve them. GeckoViewWebExtension.sys.mjs also confirms that the private-browsing grant reloads an active extension and exports its updated instance and built-in identity. This is source inspection and host simulation, not Android execution.

Dev4 opens a blank-only, script-disabled private startup window before guard installation, rebinds the SDK's returned private-enabled extension, and verifies native channel, packaged built-in identity and extension environment. It adds four-second native RPC deadlines, retries, protocol version 2, explicit blocker-registration reporting, handshake diagnostics and an actionable startup timeout. Normal pages still require Tor, preference readback, private grant and a fresh guard acknowledgement.

Executed for dev4:

- Guard identity truth table: 36 combinations, rejecting other channels/IDs, non-built-in extensions and content environments.
- 20 startup host/contract checks: stalled message timeout and retry, overlapping polling suppression, late replies, obsolete configuration, rejected acknowledgement, registration failure, synchronous native errors, private blank-only window ordering, returned-instance rebinding and missing-ack timeout.
- Pinned upstream startup promise simulation/source checks described above.
- 25 browser policy, 10 crawler lease and 50 extension host/mocked checks rerun successfully.
- 23 address/state/status checks and 9 packaging regressions rerun successfully.
- Signed dev4 APK static checks, signature verification, resource-table/DEX-format invariants, exact original icon, component classes, minimal permissions and ARM64/16 KB alignment passed. Dedicated signing certificate is unchanged; current package versionCode is 4.

Current logs: guard-startup-tests.txt, upstream-startup-tests.txt, browser-tests.txt, address-state-tests.txt, packaging-regression.txt, apk-checks.txt, apk-verification.txt and alignment.txt. The other baseline checks below are retained results, not reruns for this change. Recovery rebuild/payload comparison is documented in recovery-verification.txt.

Phone installation and live loading of dev4 remain unverified. The repair addresses observed startup dependencies and handshake defects; it does not establish that these were the only causes on the user's device. No anonymity or leak-audit claim is made.

## Executed

- 41 Java core rules/search/HTTP policy checks.
- 42 parallel crawler checks, including real host HTTP-client operations against a mock SOCKS endpoint, unresolved onion hostnames, concurrency, per-service pacing and cancellation. This is not a real Tor test.
- 20 native host SQLite startup contract checks, reproducing the earlier returned-row PRAGMA problem and checking scalar queries, repeated opening and retained content. Android SQLCipher and Keystore were not executed.
- 4 host SQLite FTS/bookmark/update/delete checks.
- 3 host queue SQL checks, including busy-service exclusion and requeue after pause.
- 25 browser policy checks, including per-origin script scope, revocation, session reset, malformed/external/custom-scheme restrictions and eight-tab configuration.
- 10 browser/crawler lease checks, including previously stopped crawler, repeated activation and manual pause before/after a queued resume.
- 50 extension host/mocked checks, covering request types, startup gating, non-onion responses, iframe CSP, script isolation, workers/plugins, heartbeat expiry and absence of exposed content messaging/assets.
- 47 Chromium/Playwright local-shell UI checks, including 320–800 px layouts, settings sliders, sources, XSS-safe text rendering, saved-text reader, title-to-browser routing and the new Browser navigation.

**242 earlier host/mocked checks passed.** These are retained baseline results; they did not detect the install-packaging defect. Logs are included. Counts do not include additional static APK checks.

The earlier signed APK was checked for package com.onionzweb.app, Android minSdk 29 / targetSdk 36, ARM64-only libraries, unique dex classes, presence of every manifest component, the required ProcessLifecycle initializer, minimal permissions, exact original compiled launcher artwork and backup XML, APK signature integrity and 16 KB zip/ELF alignment. Core engine opcode/reference bodies were compared with the supplied Tor APK; compile-only header stubs are not runtime code. The corresponding current dev4 artifact checks are listed above.

A private recovery extraction/rebuild check is recorded in recovery-verification.txt. Signature checks prove artifact integrity/signing identity, not browser anonymity.

## Dev2 installation repair

The original delivered dev1 APK had resources.arsc compressed with ZIP method 8 and a data offset of 83,559,931 (not divisible by four). The original supplied Tor APK stored its table with ZIP method 0 and four-byte alignment. AOSP ParsingPackageUtils rejects compressed/misaligned tables for target API 30+ with INSTALL_PARSE_FAILED_RESOURCES_ARSC_COMPRESSED (-124). The user's screenshot supplies a generic error, not that detailed code; the bad APK layout independently establishes this install-blocking defect.

A second format defect was found: original browser DEX 038 files were being written as DEX 035 by the composer's older default opcodes. Dev2 detects and preserves source opcodes/DEX format, and invalidates old cached engine output when the composer changes. No browser/crawler behavior change is intended.

New regressions reject the actually delivered dev1 table and test valid, compressed, misaligned and missing-table fixtures, preserve original engine DEX formats, and inspect the signed dev2 APK. Current logs: packaging-regression.txt, apk-checks.txt, apk-verification.txt, alignment.txt and build-log.txt. These checks run on the host; they do not claim a successful phone install. Existing source/guard behavior tests were not broadened for this packaging-only change.

Primary parser source: https://android.googlesource.com/platform/frameworks/base/+/8c8c81dd9e53dfa76ccbb6868e627c470fb5a59c/core/java/com/android/internal/pm/pkg/parsing/ParsingPackageUtils.java

## Dev3 address handover / startup feedback

User report: a search link opens Browser but does not load; Go shows the v3-onion-address warning. Inspection found the valid search URL was queued without being displayed while readiness gates were pending. This is an independently confirmed UI/queue defect, not proof of the underlying Tor/guard startup state on the phone.

New address-state tests cover immediate pending URL display, path/query retention, avoiding duplicate consumption, new-tab/current-tab intent, draft protection against passive callbacks, cancelling old automatic navigation on edits, strict destination validation and private-session reset. The same tests cover sticky terminal startup failures and the corrected onion-service grouping used for site clearing. Detailed results: address-state-tests.txt. Browser policy/extension/crawler lease checks are rerun in browser-tests.txt, and signed APK/package-format regressions in apk-checks.txt and packaging-regression.txt.

Manual Connection details exposes startup readiness flags, stage and status without page URLs, titles, credentials, keys or profile paths. Privacy guard and Tor readiness remain required; this build does not bypass them. No successful Android browser connection/page load or independent leak audit is claimed.

## Not executed / release blockers

The user attempted dev1 installation and received App not installed. After the dev2 packaging repair, the user reports that the app opens, local search is accessible and a result opens the browser UI, but pages do not load. This confirms some on-phone UI operation; successful live browser loading is not confirmed. No Android device or emulator is directly available in the build environment. This execution environment denies AF_UNIX socket creation and has no KVM/device bridge; it cannot provide a meaningful Android/emulator browser test. Therefore none of the following is claimed verified:

- Direct installation/side-by-side checks, fresh-install/update/Keystore validation across Android versions and actual browser engine bootstrap on Android 10, S23, S26 or other phones. The user report confirms that dev2 reaches its UI, not this full matrix.
- Live Tor browsing and enforced SOCKS/IPC routing, actual DNS/DoH/UDP leakage, all native background requests, connection-loss behavior, or every browser network path.
- Real Gecko extension startup/private permission/heartbeat behavior, preference readback, certificate failures, cross-origin scripts/cookies, private cache/storage cleanup, interrupted termination or forensic disk persistence.
- Android app-lock coverage, background/process lifecycle, eight real tabs, renderer memory behavior, tap-to-play media or SAF download behavior on real providers.
- Independent security, anonymity or fingerprinting audit; equivalence to the official Tor Browser.

This is a **development build for validation**, not a production privacy release. Live browsing fails closed when its startup safeguards report failure, but code inspection and host simulations do not establish that the integrated Android runtime behaves as intended.

## First phone validation

1. Keep Onionz installed. Install OnionzWeb as a separate app and confirm both icons/names/data remain separate.
2. Confirm fresh encrypted-index startup, source management, multi-worker crawl, local search, sliders and saved-text reader.
3. Open Browser, wait for Tor and protection checks, then visit a publisher's known onion. Capture any startup error verbatim; do not clear data to retry.
4. Test a normal-web address, ordinary-web redirect/subresource, custom scheme, file/content URI, popup and upload. They must remain blocked; network captures are needed to prove this beyond the UI.
5. Exercise temporary script permissions across schemes/subdomains/frames, third-party cookies, media, HTTPS failures, downloads/cancellation and external app links using controlled onion fixtures.
6. Verify browser/crawler pause/drain/resume including manual pause and foreground/background transitions.
7. Verify eight tabs, back/forward/search state, app lock, last-tab and per-site clearing, force-stop/restart, bookmark retention and optional browser/search history separately.
8. Perform an independent on-device network and privacy audit before trusting this build for sensitive browsing. Ship reviewed engine updates rather than relying on the pinned engine indefinitely.
