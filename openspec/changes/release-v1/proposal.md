## Why

Twinstall is installed today only from debug builds over adb. For v1 it has to be something a Duo owner can download, trust and keep up to date: a release APK signed with a stable key, published on GitHub Releases, and updated through Twinstall's own catalog like any other app.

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
- **Twinstall in its own catalog.**
  - A `twinstall` entry (category tool, GitHub source `poudigne/Twinstall`, asset `twinstall-vX.Y.Z.apk`), so Twinstall shows up, is checked for updates (background checks included), and updates itself with A like any app.
  - Its own card never offers "Open", since it's already running. Up to date, the action reads "Running" and does nothing.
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
- `self-update`: Twinstall's own catalog entry, its "Running" action, and the post-update notification.

### Modified Capabilities
- `catalog-format`: "Seed entries are live": the `twinstall` entry goes live with the first published release, and the source check names it until then.

## Impact

- **Build:** `app/build.gradle.kts` gets a signing config from the environment, and `versionName`/`versionCode` 1.0.0/10000.
- **CI:** new `.github/workflows/release.yml`. It needs these repository secrets: `TWINSTALL_KEYSTORE_BASE64`, `TWINSTALL_KEYSTORE_PASSWORD`, `TWINSTALL_KEY_ALIAS`, `TWINSTALL_KEY_PASSWORD`.
- **Catalog:** a new `twinstall` entry, which resolves once v1.0.0 is published.
- **App:**
  - `primaryAction` gets the "Running" case for Twinstall's own package.
  - A new `SelfUpdateReceiver` (`MY_PACKAGE_REPLACED`) and notification.
- **Docs:** `README.md`, the new `docs/RELEASING.md`, and `docs/PROJECT_PLAN.md`.
