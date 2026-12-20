# Dependency provenance and licenses

Pinned artifacts are bundled under deps. Native binaries are extracted from upstream release AARs; none are compiled from unverified third-party mirrors.

| Component | Version | Primary distribution | License |
|---|---|---|---|
| Tor Android | 0.4.9.17 | https://repo.maven.apache.org/maven2/info/guardianproject/tor-android/0.4.9.17/ | Upstream Tor/Guardian Project licenses in Tor-LICENSE.txt; native third-party notices also apply |
| jtorctl | 0.4.5.7 | https://repo.maven.apache.org/maven2/info/guardianproject/jtorctl/0.4.5.7/ | Upstream Tor controller license |
| SQLCipher Android | 4.20.0 | https://repo.maven.apache.org/maven2/net/zetetic/sqlcipher-android/4.20.0/ | BSD-style SQLCipher license; see SQLCipher-LICENSE.txt |
| jsoup | 1.18.3 | https://repo.maven.apache.org/maven2/org/jsoup/jsoup/1.18.3/ | MIT; Jsoup-LICENSE.txt |
| OkHttp | 3.14.9 | https://repo.maven.apache.org/maven2/com/squareup/okhttp3/okhttp/3.14.9/ | Apache 2.0; OkHttp-LICENSE.txt |
| Okio | 1.17.2 | https://repo.maven.apache.org/maven2/com/squareup/okio/okio/1.17.2/ | Apache 2.0 |
| AndroidX SQLite | 2.2.0 | https://dl.google.com/dl/android/maven2/androidx/sqlite/sqlite/2.2.0/ | Apache 2.0 |
| AndroidX LocalBroadcastManager | 1.1.0 | https://dl.google.com/dl/android/maven2/androidx/localbroadcastmanager/localbroadcastmanager/1.1.0/ | Apache 2.0 |
| AndroidX Annotation | 1.3.0 | https://dl.google.com/dl/android/maven2/androidx/annotation/annotation/1.3.0/ | Apache 2.0; compile-time only |
| Eclipse Java compiler | 3.40.0 / toolchain 3.42.0 | https://repo.maven.apache.org/maven2/org/eclipse/jdt/ecj/ | EPL 2.0; retained as a supplementary compiler; build.py uses bundled javac |

JDK and Android SDK retain the license/notices within toolchain. Tor's native library includes upstream cryptographic/compression/event components; retain Tor's full upstream notices when redistributing. No license change or ownership claim is made over third-party code.

The test-only Chromium/Playwright installation used in development is not included in the APK or recovery tools.

## OnionzWeb browser additions

- User-supplied Tor Browser for Android ARM64 16.0.2 (153.7.0esr) APK; pinned SHA-256 in README. Original Gecko/Tor native runtime retained. MPL 2.0 and upstream component licenses apply; see Tor-Gecko-license.html. Exact corresponding source: https://dist.torproject.org/torbrowser/16.0.2/src-firefox-tor-browser-153.7.0esr-16.0-1-build2.tar.xz . The recovery builds OnionzWeb from the binary runtime; it does not rebuild upstream Firefox/Tor C++.
- dexlib2 2.5.2 (build time), https://repo.maven.apache.org/maven2/org/smali/dexlib2/2.5.2/ — BSD-style smali license.
- Guava 27.1-android (build time), https://repo.maven.apache.org/maven2/com/google/guava/guava/27.1-android/ — Apache 2.0.
- ASM 9.8 (build time), https://repo.maven.apache.org/maven2/org/ow2/asm/asm/9.8/ — BSD 3-Clause.

Original Fenix application classes not needed by this UI remain in the supplied engine dex but are not used as startup components. Automatic public updates/telemetry are disabled by our startup configuration; actual absence of network leaks has not been tested on Android.
