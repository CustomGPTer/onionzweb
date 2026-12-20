# OnionzWeb security

This page explains how OnionzWeb keeps your onion index and browsing private, in plain terms, with pointers to the code so anyone can check it.

## What OnionzWeb does

OnionzWeb crawls onion sites over Tor to build a private search index on your phone, and has a private browser for onion sites.

## The browser engine

The browser uses the Gecko engine from **Tor Browser for Android**, pinned to one exact release. `build.py` refuses any engine file whose SHA-256 doesn't match the pinned value. One reviewed override (`scripts/TorEngineTools.java`) changes how the engine finds its resources; the build stops if the original method it replaces has changed.

## What OnionzWeb protects against

- **Leaving Tor.** Only onion HTTP and HTTPS content is allowed (`assets/onion-guard/`). The crawler uses its own private Tor socket with no direct-connection fallback (`TorSocket.java`, `OnionClient.java`).
- **Scripts.** JavaScript is off (Tor Browser's Safest level) until you allow it for one exact site, for one visit or always.
- **Tracking in the browser.** Third-party cookies, WebRTC, outside app links, pop-ups and uploads are blocked. Closing all tabs clears browser data.
- **Someone copying the app's files.** The index is an SQLCipher database whose key is protected by Android Keystore.
- **Someone picking up your phone.** Optional PIN or fingerprint lock, history off by default, screenshots blocked and Android backup switched off.

OnionzWeb is a development build and has not had an independent security audit. It cannot promise complete anonymity.

## Permissions

Internet (for Tor only), a foreground service and notifications for crawling, starting after a restart for scheduled refresh, and fingerprint (optional). No adverts, trackers or analytics.

## Check the APK matches this code

Every release is checked automatically: the **Verify release** workflow builds OnionzWeb from this source and compares every file inside the published APK with its own build. The only files allowed to differ are the signature files, which only the original signing key can make, and Android's start-up speed hints in `assets/dexopt/`, which the build tools write slightly differently on each machine. You can run the same check yourself with `.github/verify_apk.py`.

## Reporting a problem

If you find a security problem, please email **hello@torusapps.com** with "OnionzWeb security" in the subject, rather than opening a public issue. Reports are read by the developer, and confirmed issues are fixed and credited (with your permission) on torusapps.com.
