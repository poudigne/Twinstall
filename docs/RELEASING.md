# Releasing Twinstall

Releases are built and published by `.github/workflows/release.yml` when a version tag is pushed. Nothing is published from a laptop, and the signing key never enters the repository.

## One-time setup

1. **Create the release keystore.** Keep it, and its passwords, somewhere safe and backed up: if it's lost, users can't update to a new key without uninstalling Twinstall.
   ```sh
   keytool -genkeypair -keystore twinstall-release.jks -alias twinstall \
     -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=Twinstall"
   ```
2. **Add four repository secrets** (GitHub → Settings → Secrets and variables → Actions):
   | Secret | Value |
   |---|---|
   | `TWINSTALL_KEYSTORE_BASE64` | `base64 -w0 twinstall-release.jks` (on macOS: `base64 -i twinstall-release.jks`) |
   | `TWINSTALL_KEYSTORE_PASSWORD` | the keystore password |
   | `TWINSTALL_KEY_ALIAS` | `twinstall` (or the alias you chose) |
   | `TWINSTALL_KEY_PASSWORD` | the key password |

## Each release

1. Bump the version in `app/build.gradle.kts` (`versionMajor`, `versionMinor`, `versionPatch`). `versionCode` follows from them: `(MAJOR*10000 + MINOR*100 + PATCH) * 1000 + 999`, so 1.1.2 is 10102999. Up to 1.1.1 it was `MAJOR*10000 + MINOR*100 + PATCH` (1.1.1 = 10101); every new code is higher, so installed copies update normally. Merge that through a PR as usual.
2. Tag the merge commit on `main` and push the tag:
   ```sh
   git tag v1.0.0
   git push origin v1.0.0
   ```
3. The **Release** workflow checks the tag matches the version, builds and signs the APK, verifies the signature, and publishes the GitHub Release with `twinstall-v1.0.0.apk` and its `.sha256`. Its notes are generated from the merged PRs, leaving out those labelled `catalog` (`.github/release.yml`). The **Label catalog PRs** workflow adds that label to every PR that only changes `catalog/`, and removes it when a PR changes anything else. PRs merged before that workflow existed have no label: label them by hand if they should stay out of the next release's notes.
4. Every Twinstall then offers the update: Start → About ("Update to vX.Y.Z"), the "Menu · Twinstall update" legend, and the background notification. Twinstall's release source (`poudigne/Twinstall`, asset `twinstall-vX.Y.Z.apk`) is built into the app, not the catalog, so keep the asset name.

## Nightly builds

`.github/workflows/nightly.yml` publishes a signed nightly build of `main` every night at 08:00 UTC (about 3–4 AM Eastern). To run it now: Actions → **Nightly** → Run workflow (on `main`), or `gh workflow run nightly.yml --ref main`.

- **Skip rule:** when nothing outside `catalog/` changed since the commit of the current `nightly` release, it publishes nothing. Catalog changes reach users from `main` without an app build.
- **Checks:** it runs the same build, lint and tests as CI before signing, with the release secrets above.
- **Version:** `X.Y.Z-nightly.N`, where `N` is the number of commits since the latest `v*` tag. `X.Y.Z` is the Gradle version while tag `vX.Y.Z` doesn't exist yet (after a bump PR), otherwise the next patch. The version code is `(X*10000 + Y*100 + Z) * 1000 + min(N, 998)`: above the release before it, below release `X.Y.Z`.
- **Rolling tag:** the previous `nightly` release and tag are deleted, then a pre-release tagged `nightly` is created on the built commit with `twinstall-X.Y.Z-nightly.N.apk` and its `.sha256`. Its notes list the commits since the previous nightly. It's a pre-release, never GitHub's "latest", so stable users and the download link in the README never see it.
- **Who gets it:** Twinstall installs set to Settings → **Twinstall updates** → **Nightly**. They're offered the newer of the nightly and the latest release.

The same build locally: `./gradlew assembleRelease -Ptwinstall.nightly=7 -Ptwinstall.nightlyBase=1.1.2` gives `1.1.2-nightly.7`, version code 10102007.

## Building a signed release locally

The same variables work locally (or as `-Ptwinstall.keystore=… -Ptwinstall.keystorePassword=… -Ptwinstall.keyAlias=… -Ptwinstall.keyPassword=…`):
```sh
TWINSTALL_KEYSTORE=/path/to/twinstall-release.jks \
TWINSTALL_KEYSTORE_PASSWORD=… TWINSTALL_KEY_ALIAS=twinstall TWINSTALL_KEY_PASSWORD=… \
./gradlew assembleRelease
```
Without them, `assembleRelease` builds an unsigned APK.

## Moving a device from a debug build to the release

Debug builds are signed with Android Studio's debug key, so Android refuses to update a debug install with the release APK. Uninstall the debug build once (this clears Twinstall's settings and its record of what it installed; installed apps stay installed), then install the release APK.
