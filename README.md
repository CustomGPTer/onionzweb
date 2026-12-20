<p align="center"><img src="screens/onionzweb-icon.svg" width="96" height="96" alt="OnionzWeb icon"></p>

<h1 align="center">OnionzWeb</h1>

<p align="center"><b>A private browser with onion search built in.</b><br>A free Android app, in beta. No adverts.</p>

<p align="center"><a href="https://torusapps.com/onionzweb/"><b>Download OnionzWeb APK</b></a> &nbsp;·&nbsp; <a href="https://torusapps.com/apps/">All Torus apps</a> &nbsp;·&nbsp; <a href="https://torusapps.com/onionzweb/privacy/">Privacy policy</a></p>

<p align="center"><img src="screens/onionzweb-1.webp" width="220" alt="OnionzWeb screen 1"> <img src="screens/onionzweb-2.webp" width="220" alt="OnionzWeb screen 2"> <img src="screens/onionzweb-3.webp" width="220" alt="OnionzWeb screen 3"></p>

## Open source

OnionzWeb is free and open source under the [GNU GPL version 3](LICENSE), with the additional terms in [NOTICE](NOTICE). Anyone can read the code, check what it does and build it themselves.

- **Source code:** the [`OnionzWeb/`](OnionzWeb/) folder.
- **How it is secured:** [SECURITY.md](SECURITY.md) explains what it protects against and how.
- **Every release is checked:** the [Verify release](../../actions/workflows/verify.yml) workflow builds OnionzWeb from this code and confirms the published APK matches it file for file (apart from its signature).
- **Forks are welcome,** but they must keep the credit "Based on OnionzWeb by Jonathan Jackson – torusapps.com" in their About screen, use their own name and icon, and stay under GPL-3.0.
- **Questions and ideas:** [Torus Apps community](https://github.com/CustomGPTer/torus-community/discussions).

### Build it yourself

Python 3, JDK 21 and the Android SDK (build tools 37.0.0, platform 37.2), on Linux or WSL. Make a `toolchain` folder in `OnionzWeb` holding `jdk`, `sdk/build-tools/37.0.0`, `sdk/platforms/android-37.2` and `ecj-3.42.0.jar` (links are fine), then:

```
cd OnionzWeb
cp -r tools/browser-build toolchain/browser-build
curl -L -o vendor/tor-browser-arm64.apk https://archive.torproject.org/tor-package-archive/torbrowser/16.0.2/tor-browser-android-aarch64-16.0.2.apk
python3 build.py
python3 tests/run.py
python3 ../.github/verify_apk.py OnionzWeb.apk OnionzWeb_0_1_0_dev11_arm64-unsigned.apk
```

The engine is Tor Browser 16.0.2 for Android, downloaded from torproject.org; `build.py` refuses any other file. Without the private signing key in `signing/`, the build stops with an unsigned APK. The last line compares your build with an APK downloaded from torusapps.com or the Releases page.

## About OnionzWeb

OnionzWeb pairs an onion search and crawler with a browser built on Tor Browser. It is separate from Onionz and does not touch it. In beta.

### Browser

- **Tor Browser's engine:** Runs at the Safest security level, with each onion site on its own Tor route.
- **Onion only:** Requests and redirects to normal websites are blocked.
- **Tabs:** Up to eight. Links that open a new window open a new tab.
- **Check the address:** A banner shows the full address when a link takes you to another site, with a tick for your bookmarks.

### Search

- **Your own index:** Built on your phone over Tor and encrypted.
- **Proper search:** Ranked results, phrases, words to leave out, and one site at a time.
- **Saved text:** Read a page as text before opening it live.

### Privacy

- **New private session:** Restarts with a fresh browser profile and fresh Tor routes.
- **JavaScript per site:** Off by default. Allow it on a site for one visit or always, and manage the list.
- **App lock and no screenshots:** Optional PIN or fingerprint; screenshots are blocked.
- **Careful copying:** Copied links are hidden from clipboard previews; pages cannot read your clipboard.

> **Please read before you download:** Some uses of OnionzWeb can break the law. [What the law says](https://torusapps.com/law/#onionzweb).

## Download the OnionzWeb APK

- **Official download:** [torusapps.com/onionzweb](https://torusapps.com/onionzweb/), where you confirm you have read the note above before the APK downloads.
- **Needs:** Android 10 or later. **Works on:** phones, tablets, foldables.
- **Updates:** the free [Torus Apps](https://torusapps.com/torusapps/) app installs every Torus app and keeps them up to date.

## Privacy

| Adverts | Trackers | Internet access |
| :---: | :---: | :---: |
| None | 1 | Yes |

Full details: [privacy policy](https://torusapps.com/onionzweb/privacy/) and [terms of use](https://torusapps.com/onionzweb/terms/).

---

OnionzWeb is developed by Jonathan Jackson and is one of the free Android apps at [Torus Apps](https://torusapps.com/), all with no adverts and no tracking. Questions: [hello@torusapps.com](mailto:hello@torusapps.com).

If it's useful to you, you can [buy me a coffee](https://torusapps.com/coffee?from=github). Even one helps, and nothing is ever locked.
