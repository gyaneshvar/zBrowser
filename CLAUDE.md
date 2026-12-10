# zBrowser — notes for Claude

Ad-blocking web browser for Android TV (personal project, sideloaded, public repo `gyaneshvar/zBrowser`, GPL-3.0). It runs on GeckoView with uBlock Origin bundled, and the remote drives an on-screen cursor. User-facing docs are in `README.md`; this file covers what an agent needs to work here. The sibling project `~/learning/zTube` uses the same tooling and conventions.

## Build

- JDK 21: `export JAVA_HOME=$(/usr/libexec/java_home -v 21)`
- Android SDK: `/opt/homebrew/share/android-commandlinetools` (set in git-ignored `local.properties`). compileSdk 37.2, which GeckoView 162 requires (zTube is on 37.1). minSdk 26, targetSdk 36.
- Build: `./gradlew assembleArmv7Release assembleArm64Release -q` → `app/build/outputs/apk/<armv7|arm64>/release/zBrowser-<version>-<abi>.apk`. Always use the wrapper.
- One product flavor per ABI (`armv7`, `arm64`), each pulling its own `geckoview-<abi>` artifact from `maven.mozilla.org` (repo declared in `settings.gradle.kts`). The APK rename in `androidComponents.onVariants` casts to the internal `VariantOutputImpl`, so it may break on an AGP upgrade.
- `packaging.jniLibs.useLegacyPackaging = true` keeps `libxul.so` compressed; without it the APK grows by about 60 MB.
- Dependency versions live only in `gradle/libs.versions.toml`. To update GeckoView, read the `<release>` in `https://maven.mozilla.org/maven2/org/mozilla/geckoview/geckoview/maven-metadata.xml`.
- No tests in this project. Do not add any unless asked. Verification = a clean build plus manual testing on a TV.

## Architecture

Single module `app/`, package `com.zbrowser`, Hilt everywhere, Compose + Material 3, ViewModels exposing `StateFlow`.

- `engine/GeckoRuntimeProvider` — the one `GeckoRuntime` per process.
- `engine/AdBlock` — installs uBO with `ensureBuiltIn("resource://android/assets/extensions/ublock/", "uBlock0@raymondhill.net")`, applies the master on/off switch, and exposes uBO's popup session (the shield button calls `Action.click()`, which arrives as `onTogglePopup`). `enable`/`disable` return a new `WebExtension`, so the action delegate is set again on it.
- `engine/TabManager` — up to 4 tabs, each a `GeckoSession`; only the current one is attached to the `GeckoView`. A home tab is `about:blank` (`isHome`). Open tab URLs are saved in DataStore and restored once uBO is ready. Owns the navigation, progress and content delegates, fullscreen state, and clearing browsing data.
- `ui/browser` — `BrowserScreen` (top bar, uBO popup dialog, tab switcher and settings overlays) and `CursorGeckoContainer` (a `FrameLayout` around the `GeckoView` that turns D-pad keys into cursor movement, synthesized taps, hover events and `scrollBy` at the edges; it owns the session's `ScrollDelegate`).
- `ui/home` — bookmarks grid. `ui/tabs` — tab switcher. `ui/settings` — ad-block switch, search engine, clear data, versions.
- `ui/components` — TV focus helpers (`tvClickable`, `TvButton`, `TvIconButton`), `AddressField` (shows read-only until OK so the TV keyboard doesn't pop up on focus), voice input.
- `data/db` — Room `ZBrowserDatabase` (`bookmarks`). `data/prefs` — DataStore `SettingsRepository`, `SearchEngines`. `data/update` — GitHub release update checker, ported from zTube; it picks the asset matching `BuildConfig.ABI`.
- `ui/theme` — light "paper and ink" theme (full `lightColorScheme`, explicit `Typography`). The browsing toolbar is an auto-hiding overlay; the `GeckoView` is full-bleed and never resizes.
- Startup: `MainActivity` calls `tabManager.start()` after the first frame; the `GeckoRuntime` is created lazily. Only the current tab's `GeckoSession` is opened at launch; other restored tabs open when selected.

## Rules that are easy to break

- **Room schema changes need a real migration.** Bump `version`, add a `Migration`, commit the exported JSON in `app/schemas/`. No `fallbackToDestructiveMigration`.
- **Everything must work with a D-pad only.** Every interactive element needs a visible focus state (use `tvClickable`/`TvButton`), and there must be a focus path into and out of every screen. Never let a text field take focus on its own, because that opens the TV keyboard.
- **Don't clear extension data.** "Clear browsing data" uses `COOKIES | DOM_STORAGES | ALL_CACHES | AUTH_SESSIONS`, not `ClearFlags.ALL`, so uBO's own settings survive.
- **Verify GeckoView APIs against the sources jar** of the version in the catalog (`geckoview-<abi>-<ver>-sources.jar` next to the aar). Signatures change between versions.
- **uBO updates:** `scripts/update-ublock.sh <version>` downloads the official Firefox build from `gorhill/uBlock` releases into `app/src/main/assets/extensions/ublock/` and re-applies the low-memory patches (some lists off in `assets/assets.json`, `autoUpdate` false and `selfieDelayInSeconds` 86400 in `js/background.js`). Commit the folder.
- **Filter lists only change in releases.** uBO's auto-update is off on purpose: recompiling lists, and writing its selfie, ran a 900 MB Fire TV Stick out of memory. Refresh uBO and ship a release every 2–4 weeks, or YouTube blocking goes stale.
- **`_locales` must be packaged.** AAPT's default `ignoreAssetsPatterns` drops `_*` folders, and Gecko then rejects uBO as invalid. `androidResources.ignoreAssetsPatterns` in `app/build.gradle.kts` removes that rule; don't reset it.
- **Low-RAM settings live in `GeckoRuntimeProvider`:** Fission off, a separate extension process, one content process, software WebRender, and small cache prefs via the YAML config file. Measure on the Fire Stick (`adb shell cat /proc/meminfo`) before changing any of them.

## Code style

Match neighbouring files: plain Kotlin, simple, no clever abstractions. Near-zero comments; only explain non-obvious constraints. HTTP calls use OkHttp + `org.json`.

## Signing

APKs are signed with the debug key `~/.android/debug.keystore` on this Mac, the same key as zTube. Updates only install over earlier versions if built with the same key, so keep it backed up.

## Release process

1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
2. `./gradlew assembleArmv7Release assembleArm64Release -q`.
3. `gh release create v<version> <armv7 apk> <arm64 apk> --repo gyaneshvar/zBrowser --target main --title "zBrowser <version>" --notes-file <notes> --latest`.
4. Check both download links return a valid APK (starts with `PK`).

The in-app update checker reads `releases/latest`. The tag must be `v<versionName>`, and asset names must stay `zBrowser-<version>-<abi>.apk`.

## Installing on the TV

Turn on developer options → network/USB debugging on the TV, then `adb connect <tv-ip>:5555` and `adb install -r <apk>`. Pick the APK from `adb shell getprop ro.product.cpu.abi`.

## Git

- Repo-local identity: `Gyaneshvar Singh <gyaneshvarsingh@gmail.com>` (personal account, not the work one). Default branch `main`, remote over HTTPS.
- `gh` must have the `gyaneshvar` account active for PRs and releases on this repo.
- No AI attribution in commits, PRs or release notes. Ask before every push.
