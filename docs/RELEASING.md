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

1. Bump the version in `app/build.gradle.kts` (`versionMajor`, `versionMinor`, `versionPatch`). `versionCode` follows from them (`MAJOR*10000 + MINOR*100 + PATCH`). Merge that through a PR as usual.
2. Tag the merge commit on `main` and push the tag:
   ```sh
   git tag v1.0.0
   git push origin v1.0.0
   ```
3. The **Release** workflow checks the tag matches the version, builds and signs the APK, verifies the signature, and publishes the GitHub Release with `twinstall-v1.0.0.apk` and its `.sha256`.
4. Every Twinstall then offers the update: Start → About ("Update to vX.Y.Z"), the "Menu · Twinstall update" legend, and the background notification. Twinstall's release source (`poudigne/Twinstall`, asset `twinstall-vX.Y.Z.apk`) is built into the app, not the catalog, so keep the asset name.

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
