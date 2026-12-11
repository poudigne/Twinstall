# Tasks

## 1. Build

- [x] 1.1 Version 1.0.0 / 10000 (constants with the formula, and a `versionCode(major, minor, patch)` function under unit test), plus the release signing config from environment variables or Gradle properties. Verify: `assembleRelease` with a throwaway keystore (scratchpad, never committed) gives an APK that `apksigner verify` accepts, and without the variables it gives an unsigned APK; `assembleDebug lint testDebugUnitTest` still passes. Done: version constants in `app/build.gradle.kts` (the formula lives there; `VersionTest` checks BuildConfig's code against its name instead of a separate function). A throwaway keystore gave an APK that `apksigner verify` accepted (version 1.0.0, code 10000); without the variables the output was `app-release-unsigned.apk`.
- [x] 1.2 `.github/workflows/release.yml` (tag check, keystore from secrets, signed build, apksigner verify, `twinstall-vX.Y.Z.apk` + `.sha256`, `gh release create`). Verify: the YAML parses, and the tag-check shell step behaves as intended (run locally against `v1.0.0` and `v1.0.1`). Done: the YAML parses (9 steps, `v*` tags) and the tag-check step passed for `v1.0.0` and failed for `v1.0.1` locally.

## 2. Self-update

- [x] 2.1 The `twinstall` catalog entry (and its icon PNG, if one can be produced from the launcher icon). Verify: `validate_catalog.py` passes and the app's catalog file test parses it. Done, with an SVG icon (`catalog/assets/twinstall-icon.svg`, drawn from the adaptive icon's vector paths) since no PNG exists; it is served from `main`, so it shows once merged.
- [x] 2.2 `PrimaryAction.RUNNING` for Twinstall's own package when up to date (label "Running", not runnable). Verify with unit tests (up to date gives RUNNING, an update gives UPDATE) and a Robolectric legend test.
- [x] 2.3 `SelfUpdateReceiver` (`MY_PACKAGE_REPLACED`) and the "Twinstall updated to X" notification that opens Twinstall. Verify with a Robolectric test of the posted notification.

## 3. Devices (Duo)

- [x] 3.1 On the Duo: Twinstall's card in Tools shows the installed mark and "A Running", its details say no installable APK yet, and `adb install -r` of the debug build posts "Twinstall updated to 1.0.0", which opens Twinstall. Capture. Done on the Duo (debug build pointed at this branch's catalog): installing it over the previous build posted "Twinstall updated to 1.0.0 / Tap to open Twinstall.", tapping it opened Twinstall; Tools shows Twinstall with the installed mark and "A Running" dimmed; its details say "No installable APK was found" (no release yet).

## 4. Docs

- [x] 4.1 `docs/RELEASING.md` (create and back up the keystore, the four secrets, bump the version, tag and push, check the release, `check_sources.py`, the debug-to-release key change on devices). `README.md` (installing Twinstall from GitHub Releases, updating itself). `docs/PROJECT_PLAN.md` (Milestone 8 details, the release workflow in the CI section). Verify that `openspec validate --all` passes.

## Workflow follow-up

- Leave the change unarchived for the user's review (they asked not to archive). The user publishes v1.0.0 by pushing the tag after setting the secrets.
