# Design

## Context

- `updateAvailable()` (`tracking/UpdateDetection.kt`) uses a valid `TrackedInstall` when there is one, else `compareVersions(versionName, tag)`. Records are only written by `TwinstallApplication.recordInstall` after Twinstall's own installs.
- `GitHubResolver` already puts the asset's `digest` into `Resolution.sha256`; `html` sources have none.
- Two deciders share the rule: `BrowseViewModel` (update mark, Installed tab, A = Update) and `UpdateChecker` (background notification). Both get installed apps from `InstalledApps` (`getPackageInfo(pkg, 0)`: name and version code only).
- `UpdateNotifier.notifyNew` saves `found` as the whole memory and lists all of `found` in the text.

## Goals / Non-Goals

**Goals:**
- One recognition step used by both deciders, before `updateAvailable()`.
- Bounded cost: a 100 MB+ APK (Brawl is 120 MB) is hashed once per installed version, off the main thread.

**Non-Goals:**
- Walking older releases to identify which one is installed.
- Any UI change.

## Decisions

- **Hash the installed base APK.** `PackageInfo.applicationInfo.sourceDir` (`/data/app/.../base.apk`) is readable by other apps, and a single-APK install keeps the uploaded file byte-for-byte, so its SHA-256 equals GitHub's asset digest. Skip when `splitSourceDirs` is non-empty (bundle installs never match a single asset). Alternative considered: compare signing certificate plus version code. Rejected: the release's version code is unknown without downloading the APK.
- **`ApkHashes` cache** in `filesDir/apk-hashes.json`: `packageName → {versionCode, lastUpdateTime, sha256}`. A hit needs both values equal; otherwise re-hash and replace. Small (one entry per installed catalog app), so a JSON file is enough; no Room migration.
- **`InstallRecognizer.recognize(app, installed, latest)`**: returns a `TrackedInstall` when there's no valid record, `latest.sha256` is non-null and the installed hash equals it. Called with the result written through `TrackedInstalls.record()` (same table, `channel` = the app's default, `installedAt` = now). Recognition runs in `UpdateChecker.check()` per app before `updateAvailable()`, and in `BrowseViewModel` when a release resolves for an installed app without a valid record (in `viewModelScope` on `Dispatchers.IO`); the records flow then updates the UI.
- **`InstalledApp`** gains `apkPath: String?` and `lastUpdateTime: Long` (null path when split). Existing call sites use named defaults.
- **Notifier:** `UpdateChecker.check()` returns the found updates and the set of apps it could not look up (`unresolved`). New memory = `found` plus previous entries for `unresolved` apps. Text = only `newUpdates(previous, found)`; title count = `found.size`. Self-update keeps its existing handling.
- **Controller / layouts:** no UI change; nothing new on single-screen devices.

## Risks / Trade-offs

- [Reading a large APK costs time and battery] → once per installed version, on IO, only for apps without a valid record whose latest release has a digest. The background check already needs a connection and battery-not-low.
- [Some devices may deny reading `sourceDir`] → treat as no match; the lenient comparison applies, same as today. Verified on the Duo in the tasks.
- [Old releases without digests] → no change in behaviour for them.
- [Recognizing an app the user rebuilt or patched] → impossible: a different file has a different hash.

## Migration Plan

None. Ships in 1.1.3. On the first check after updating, Balatro and Minish Cap (if they are the `v1.0` / `v1.2` files) are recognized and stop showing updates; GBADuo and Brawl keep showing their real updates until installed through Twinstall, which then records them.
