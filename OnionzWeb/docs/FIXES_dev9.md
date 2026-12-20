# OnionzWeb 0.1.0-dev9 (Rev 5) — fixes and TorusApps update

## Fixes
- **Scheduled refresh works within Android's limits.** A scheduled refresh now runs as a series of short background jobs. Each one carries on from the saved crawl queue, and a follow-up job is booked 15 minutes later (while charging on an unmetered network) until the refresh is finished. Jobs are persisted, so the schedule survives a phone restart (new permission: RECEIVE_BOOT_COMPLETED). A quiet "Scheduled refresh finished" notification appears at the end. A job never starts while the private browser is open. When the app is closed, the crawler's Tor disconnects after each run. Code: `RefreshJob.java`.
- **Notification icon.** The crawl notification used the full app icon, which Android draws as a solid white square. It now uses a white onion outline drawn at run time. Code: `NotifyIcon.java`.
- **Unlock screen.** After 5 wrong PINs, the "Please wait" box can no longer be closed with Back, which used to leave a blank screen. Switching the lock to device authentication now deletes the old PIN hash.
- **Version line.** The Settings footer showed "0.1.0-dev7". The version now comes from the installed app.

## TorusApps update
- 2.5-second animated opening screen. It shows once per app start, is skipped when the screen rotates, and shortens with reduced-motion settings.
- **About OnionzWeb** at the bottom of Settings: website, updates, more apps, privacy policy, email, version, and © 2026 Jonathan Jackson.
- **More apps** card on the Search screen.
- All addresses are plain text. OnionzWeb still opens onion addresses only.

## Checked
- The package and signing certificate are unchanged (SHA-256 3dd51ec6…f870). The engine, browser settings and onion guard are unchanged.
- All 15 host test suites pass, including the engine config, APK check and packaging regression.
- UI test: 52 checks pass.
- Not yet run on a phone.
