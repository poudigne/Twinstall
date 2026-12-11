# Design

## Context

- **Build:** a single `app` module.
  - The `release` build type exists, with R8 off, and is unsigned today.
  - `versionName` is `0.1.0`, `versionCode` 1.
- **CI** (`.github/workflows/ci.yml`) runs build, lint and tests, catalog validation, and the OpenSpec-archived check, on PRs and pushes to `main`. There's no release automation.
- **Updates** go through the catalog (`release/`, `install/`, `tracking/`, background checks since Milestone 7). Twinstall has no way to update itself.
- **Planned and built while the user was away.** Nothing here publishes anything: the release workflow only runs on a tag push, with secrets that only the user can set.

## Goals / Non-Goals

**Goals:**
- A reproducible, signed release APK from a tag push.
- Twinstall updates itself from a source built into the app, with About in the Start menu.
- Keys and passwords never touch the repository.

**Non-Goals:**
- Publishing v1.0.0 (the user does it).
- R8 or shrinking.
- Store distribution.
- Release notes tooling.

## Decisions

### Signing from the environment
- In `app/build.gradle.kts`, `signingConfigs.create("release")` is set only when all four variables are present: `TWINSTALL_KEYSTORE` (path), `TWINSTALL_KEYSTORE_PASSWORD`, `TWINSTALL_KEY_ALIAS` and `TWINSTALL_KEY_PASSWORD`. `buildTypes.release.signingConfig` points to it when it exists.
- They're read through `providers.environmentVariable`, and also from Gradle properties `twinstall.keystore…`, for local use without exporting.
- *Why not `keystore.properties`:* a properties file next to the project is easy to commit by mistake. Environment variables match what CI has anyway.

### Versioning
- `versionName = "1.0.0"`, `versionCode = 10000`. Both are defined once as constants at the top of the build file, with the formula in a comment.
- The workflow checks the tag against `versionName`, so a release can't ship with the wrong version.

### Release workflow (`.github/workflows/release.yml`)
- **Trigger:** `push: tags: ['v*']`. **Permissions:** `contents: write`.
- **Steps:**
  1. Checkout; JDK 25 (same as CI); setup-gradle.
  2. Verify the tag: `v$(versionName)` must equal `$GITHUB_REF_NAME`, otherwise `::error` and exit.
  3. Decode `secrets.TWINSTALL_KEYSTORE_BASE64` to `$RUNNER_TEMP/release.jks`. Fail clearly if the secret is empty.
  4. `./gradlew assembleRelease`, with the four variables from secrets and the keystore path.
  5. `apksigner verify --print-certs` on the APK (Android SDK build-tools on the runner).
  6. Copy it to `twinstall-$TAG.apk` and write `sha256sum` to `twinstall-$TAG.apk.sha256`.
  7. `gh release create "$TAG" twinstall-$TAG.apk twinstall-$TAG.apk.sha256 --title "Twinstall $TAG" --generate-notes`, with `GH_TOKEN: github.token`.
- **Secrets are documented** in `docs/RELEASING.md`, with the `keytool` command and the base64 step.

### Built-in self-update source (revised after review)
The first draft put Twinstall in its own catalog. On review that was dropped: Twinstall managing Twinstall as a card among the games was odd, and a broken catalog push would also break self-update, the one thing that can't be fixed remotely.
- **`SelfUpdate.app`** is a `CatalogApp` built in code (id `twinstall-self`, GitHub `poudigne/Twinstall`, asset `^twinstall-v[0-9.]+\.apk$`, no prereleases). Being a `CatalogApp`, it goes through `ReleaseRepository`, `InstallManager` (queue, worker, notifications) and the installer unchanged.
- **Not listed:** `BrowseViewModel` applies `withoutSelf()` to the catalog state, so an old saved catalog that lists Twinstall's package shows no card. The bundled and live catalogs have no entry.
- **Status:** `SelfUpdateState` (release and download for `twinstall-self`) gives UPDATE, CANCEL, BUSY or OPEN through `primaryAction` with the running copy (`BuildConfig` name and code) as the installed app. Tags are `vX.Y.Z` and `versionName` is `X.Y.Z`, so the lenient comparison applies; no tracking record is needed (a self-update kills the process before its result arrives anyway).
- **When it's checked:** once at launch (cached 30 minutes like any app), on "Check for updates" (forced), and by the background check, whose catalog is `withSelf()`.
- **Install permission:** `MainActivity.catalogApp(id)` also knows `twinstall-self`, so the "install unknown apps" gate works the same.

### About and the Start menu
- **Start menu:** Settings, then About. `StartMenuState` (MENU, SETTINGS, ABOUT) is hoisted to `MainActivity`, so the update notification can open About.
- **About dialog:** "Version X", a status line, then "Update to vX" (focused) or "Cancel" while downloading, then "Check for updates", and "B Close".
- **Legend:** "Start Menu · Twinstall update" when an update is available; the menu's About row reads "About · update available".
- **Notification:** `openTarget(found)` is About when Twinstall is the only update, otherwise the Installed tab.

### After a self-update
- **`SelfUpdateReceiver`** (manifest, `MY_PACKAGE_REPLACED`, not exported; the system sends it only to the replaced app) posts a notification on the `updates` channel: "Twinstall updated to {versionName}". Tapping it opens `MainActivity`.
  - It runs in the new version's process, so it reads `BuildConfig.VERSION_NAME`.
- **Debug builds** reinstalled over adb get it too. That's harmless, and it's how it's checked on the Duo.

### Tests
- **Unit:**
  - `SelfUpdateState`: up to date, update, downloading, no release; `withoutSelf`/`withSelf`; the notification target.
  - `versionCode` from version (a small function).
- **Robolectric:**
  - `SelfUpdateReceiver` posts the notification with the version.
  - Start → About with an update: the legend, the row badge, "Update to vX" focused, A updates, Check for updates, B closes. Up to date: "Up to date." with Check focused.
- **Local:**
  - `assembleRelease` with a throwaway keystore (in the scratchpad, never committed) gives a signed APK that `apksigner` verifies.
  - Without variables, it gives an unsigned APK.
- **Duo:**
  - Start → About shows the version and "No release published yet."; no Twinstall card anywhere.
  - `adb install -r` of the debug build fires `MY_PACKAGE_REPLACED`, and the notification appears and opens Twinstall.
  - The release APK can't be installed over the debug one (different key), so it isn't installed on the Duo.

## Risks / Trade-offs

- **[The workflow can't run before the user sets secrets and pushes a tag]** → It's written carefully and its steps are checked locally (the tag check script, the signed build, apksigner). The first real run is the user's.
- **[Debug and release builds have different keys]** → Moving the Duo from the debug build to the release build needs an uninstall once, which loses Twinstall's settings and tracking. `RELEASING.md` says so.
- **[A lost keystore means users must uninstall to update]** → `RELEASING.md` says to back it up.
- **[The built-in source can't be changed without a release]** → If the repository ever moves, GitHub redirects renamed repositories; otherwise one release with the new source is needed while the old one still resolves.
