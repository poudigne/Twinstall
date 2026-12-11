## Why

Twinstall is installed today only from debug builds over adb. For v1 it has to be something a Duo owner can download, trust and keep up to date: a release APK signed with a stable key, published on GitHub Releases, and able to update itself from inside the app.

This is **Milestone 8 (`release-v1`)** in `docs/PROJECT_PLAN.md`, the last v1 milestone.

Planned and built while the user was away, stacked on Milestones 6 and 7. Nothing is published by this change: the release workflow runs only when the user pushes a version tag with the signing secrets configured.

## What Changes

- **Release signing.**
  - The release build is signed from a keystore given through environment variables (`TWINSTALL_KEYSTORE`, `TWINSTALL_KEYSTORE_PASSWORD`, `TWINSTALL_KEY_ALIAS`, `TWINSTALL_KEY_PASSWORD`). The keystore and passwords are never committed.
  - Without them, `assembleRelease` still builds, unsigned, so CI and contributors aren't blocked.
- **Version 1.0.0.** `versionName` becomes `1.0.0`. `versionCode` follows `major*10000 + minor*100 + patch` (10000), so every later release sorts above it.
- **Release workflow.** On a pushed tag `vX.Y.Z`, a GitHub Actions workflow:
  1. checks that the tag matches `versionName`;
  2. decodes the keystore from repository secrets;
  3. builds and verifies the signed APK;
  4. publishes a GitHub Release with `twinstall-vX.Y.Z.apk` and its SHA-256.
- **Self-update from a built-in source (revised after review).**
  - Twinstall's release source (GitHub `poudigne/Twinstall`, asset `twinstall-vX.Y.Z.apk`) is hard-coded in the app, not a catalog entry: a broken catalog push can't stop Twinstall from updating itself, and Twinstall isn't one of the apps it manages (no card, filtered out if an old catalog lists it).
  - It reuses the resolver, the cache, the download queue and the installer, and it's part of the background check.
  - **About** in the Start menu (after Settings): version, status, "Update to vX" / "Cancel", and "Check for updates". The Start legend says "Menu · Twinstall update" when there is one. A notification about Twinstall alone opens About.
- **After a self-update.** Android stops Twinstall to replace it. When it comes back (`MY_PACKAGE_REPLACED`), Twinstall posts "Twinstall updated to vX.Y.Z — tap to open".
- **Docs.**
  - The README's install section gets the download link and the install steps for the Duo.
  - A release checklist goes in `docs/RELEASING.md` (create the keystore, set the secrets, tag).

**Out of scope:**
- Publishing the first release (the user does it, by pushing `v1.0.0`).
- Code shrinking (R8 stays off for v1: kotlinx.serialization and Room keep rules need their own verification).
- Play Store or F-Droid distribution.
- Release notes beyond GitHub's generated ones.

## Capabilities

### New Capabilities
- `app-release`: release signing, versioning, and the tag-triggered release workflow.
- `self-update`: the built-in release source, About, the self-update notification, and the post-update notice.

### Modified Capabilities
- None. (An earlier draft added a `twinstall` catalog entry and modified `catalog-format`; that was dropped after review.)

## Impact

- **Build:** `app/build.gradle.kts` gets a signing config from the environment, and `versionName`/`versionCode` 1.0.0/10000.
- **CI:** new `.github/workflows/release.yml`. It needs these repository secrets: `TWINSTALL_KEYSTORE_BASE64`, `TWINSTALL_KEYSTORE_PASSWORD`, `TWINSTALL_KEY_ALIAS`, `TWINSTALL_KEY_PASSWORD`.
- **Catalog:** unchanged.
- **App:**
  - `selfupdate/SelfUpdate.kt`: the built-in source, `SelfUpdateState`, catalog filtering.
  - About in the Start menu (`settings/SettingsUi.kt`), with the Start menu state hoisted so the notification can open it.
  - A new `SelfUpdateReceiver` (`MY_PACKAGE_REPLACED`) and notification.
- **Docs:** `README.md`, the new `docs/RELEASING.md`, and `docs/PROJECT_PLAN.md`.
