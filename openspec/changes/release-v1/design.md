# Design

## Context

- **Build:** a single `app` module.
  - The `release` build type exists, with R8 off, and is unsigned today.
  - `versionName` is `0.1.0`, `versionCode` 1.
- **CI** (`.github/workflows/ci.yml`) runs build, lint and tests, catalog validation, and the OpenSpec-archived check, on PRs and pushes to `main`. There's no release automation.
- **Updates** go through the catalog (`release/`, `install/`, `tracking/`, background checks since Milestone 7). Twinstall isn't in its own catalog.
- **Planned and built while the user was away.** Nothing here publishes anything: the release workflow only runs on a tag push, with secrets that only the user can set.

## Goals / Non-Goals

**Goals:**
- A reproducible, signed release APK from a tag push.
- Twinstall updates itself through its own catalog.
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

### Twinstall's catalog entry
```json
{
  "id": "twinstall",
  "name": "Twinstall",
  "packageName": "io.github.poudigne.twinstall",
  "category": "tool",
  "dualScreen": "native",
  "homepage": "https://github.com/poudigne/Twinstall",
  "source": { "type": "github", "repo": "poudigne/Twinstall", "assetPattern": "^twinstall-v[0-9.]+\\.apk$", "includePrerelease": false }
}
```
- Plus a description and `setup` ("Nothing to supply").
- **The icon** points to the repo's launcher icon PNG, which needs to exist in the repository: `catalog/assets/twinstall-icon.png`, exported from the adaptive icon. If no PNG can be produced, the entry has no icon, which the schema allows.
- **Version comparison:** releases are tagged `vX.Y.Z` and `versionName` is `X.Y.Z`, so the lenient comparison matches even without a tracking record.
  - A self-update kills the process before the install result arrives, so no record is written for Twinstall itself. That's acceptable for this reason.
- **Until v1.0.0 is published**, the entry resolves to "No installable APK was found", and `check_sources.py` reports it; the spec allows this exception. Offline CI validation passes.

### "Running" on its own card
- `primaryAction()` gets a `self: Boolean` input (the app's package is Twinstall's own, from `BuildConfig.APPLICATION_ID`). It's computed in `BrowseUiState.actionFor`.
- Installed, no update, and self gives the new `PrimaryAction.RUNNING`: label "Running", not runnable. An update still gives UPDATE.
- The Select menu still offers Uninstall for Twinstall itself. Android's own confirmation protects it.

### After a self-update
- **`SelfUpdateReceiver`** (manifest, `MY_PACKAGE_REPLACED`, not exported; the system sends it only to the replaced app) posts a notification on the `updates` channel: "Twinstall updated to {versionName}". Tapping it opens `MainActivity`.
  - It runs in the new version's process, so it reads `BuildConfig.VERSION_NAME`.
- **Debug builds** reinstalled over adb get it too. That's harmless, and it's how it's checked on the Duo.

### Tests
- **Unit:**
  - `primaryAction` with `self`: up to date gives RUNNING, an update gives UPDATE, and RUNNING isn't runnable.
  - `versionCode` from version (a small function).
  - The catalog file test parses the new entry.
  - `validate_catalog.py` passes.
- **Robolectric:**
  - `SelfUpdateReceiver` posts the notification with the version.
  - The own card's legend shows "A Running".
- **Local:**
  - `assembleRelease` with a throwaway keystore (in the scratchpad, never committed) gives a signed APK that `apksigner` verifies.
  - Without variables, it gives an unsigned APK.
- **Duo:**
  - The Twinstall card in Tools shows "Running" and the installed mark.
  - Its details say no APK was found yet (no release published).
  - `adb install -r` of the debug build fires `MY_PACKAGE_REPLACED`, and the notification appears and opens Twinstall.
  - The release APK can't be installed over the debug one (different key), so it isn't installed on the Duo.

## Risks / Trade-offs

- **[The workflow can't run before the user sets secrets and pushes a tag]** → It's written carefully and its steps are checked locally (the tag check script, the signed build, apksigner). The first real run is the user's.
- **[Debug and release builds have different keys]** → Moving the Duo from the debug build to the release build needs an uninstall once, which loses Twinstall's settings and tracking. `RELEASING.md` says so.
- **[A lost keystore means users must uninstall to update]** → `RELEASING.md` says to back it up.
- **[The twinstall entry fails the live source check until v1.0.0 exists]** → Documented in the spec and in RELEASING.md: publish, then run `check_sources.py`.
