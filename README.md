# zBrowser

A lightweight web browser for Android TV that blocks ads. It runs on Mozilla's GeckoView engine with [uBlock Origin](https://github.com/gorhill/uBlock) built in, and you drive it entirely with the TV remote using an on-screen cursor.

> **Personal / educational project.** Not affiliated with Mozilla, Brave or the uBlock Origin project.

## Download

Grab the latest APK from the **[Releases page](../../releases/latest)**. Each release has two builds:

| File | For |
|---|---|
| `zBrowser-<version>-armeabi-v7a.apk` | Most TVs and streaming sticks (32-bit Android, including many 64-bit chips) |
| `zBrowser-<version>-arm64-v8a.apk` | TVs running 64-bit Android |

Not sure which you need? With the TV connected over adb, run `adb shell getprop ro.product.cpu.abi`. If in doubt, `armeabi-v7a` runs everywhere.

Requires **Android 8.0 (API 26)** or newer. Updates install over the previous version and keep your bookmarks.

## Features

| | |
|---|---|
| **Ad blocking** | uBlock Origin, on by default. Blocks ad requests, hides leftover ad boxes, and handles YouTube ads. Filter lists are bundled and refreshed with each zBrowser release, so keep the app updated |
| **Per-site toggle** | The shield button opens uBlock's panel, where the power button turns blocking off for the current site |
| **Remote cursor** | Arrow keys move a pointer (it speeds up while held), OK clicks, and the page scrolls when the pointer hits an edge. Press Up at the top of the page to reach the toolbar |
| **Bookmarks** | The home screen is a grid of big tiles; the star in the toolbar adds or removes the current page |
| **Tabs** | Up to 4 tabs, kept to that limit to save memory on TVs. Open tabs come back after a restart |
| **Search & voice** | DuckDuckGo by default (Google, Bing and Brave Search in Settings); the mic button searches by voice |
| **Fullscreen video** | Videos fill the screen, and Back leaves fullscreen |
| **Updates** | Checks GitHub releases for a new version for your TV's CPU type and links to its APK |

## Build from source

Requirements: JDK 21, Android SDK (compileSdk 37.2, build-tools 36).

```bash
git clone <this-repo-url>
cd zBrowser
echo "sdk.dir=/path/to/android/sdk" > local.properties
./gradlew assembleArmv7Release assembleArm64Release
```

APKs are written to `app/build/outputs/apk/<armv7|arm64>/release/`. To install on a TV, turn on network debugging in its developer options, then:

```bash
adb connect <tv-ip>:5555
adb install -r app/build/outputs/apk/armv7/release/zBrowser-<version>-armeabi-v7a.apk
```

The APKs are about 120 MB, most of which is the Gecko engine itself.

## License

GPL-3.0. Bundles uBlock Origin (GPL-3.0) and GeckoView (MPL-2.0).
