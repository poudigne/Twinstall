# Proposal

## Why

Today the only way to get a Twinstall build between releases is to build it locally. A nightly build lets the maintainer, and anyone who wants it, run what's on `main` without cutting a release. A channel setting in Twinstall lets that same install keep updating itself from nightlies. Separately, catalog-only PRs (a game marked playable, a new entry) currently fill the app's release notes even though the catalog updates independently of app releases.

## What Changes

- **Nightly workflow:** a scheduled GitHub Actions workflow, nightly and on demand.
  - It skips the build when nothing outside `catalog/` changed since the last nightly.
  - Otherwise it runs the CI checks, builds the release APK signed with the release key, and replaces a single rolling GitHub **pre-release** tagged `nightly`.
  - The pre-release holds `twinstall-<version>.apk` (for example `twinstall-1.1.2-nightly.7.apk`) and a `.sha256` file.
  - Stable releases are unaffected: pre-releases are never GitHub's "latest".
- **Nightly versions:** `MAJOR.MINOR.PATCH-nightly.N`.
  - The base is the next release: the Gradle version if it isn't tagged yet, otherwise the next patch.
  - `N` is the number of commits since the last stable tag.
- **BREAKING (versioning):** `versionCode` becomes `(MAJOR*10000 + MINOR*100 + PATCH) * 1000 + S`.
  - `S` is 999 for a stable release and `min(N, 998)` for a nightly.
  - So each nightly is above the previous stable release and below the stable release it leads to, and every code is above 1.1.1's 10101.
- **Update channel setting:** Settings gets a "Twinstall updates" row: **Stable** (default) or **Nightly**.
  - It is the same app and the same package, so Nightly replaces the installed Twinstall.
  - On Nightly, Twinstall offers the newest build of either kind.
  - Switching back to Stable can't downgrade, because Android refuses lower version codes. Twinstall stays on the nightly until a stable release is newer, and About says so.
- **Version comparison:** `nightly` becomes a prerelease marker, ranked below `alpha`. A nightly of 1.1.2 is older than the 1.1.2 release.
- **Catalog PRs out of the release notes:**
  - A workflow labels pull requests that only change `catalog/` with `catalog`.
  - `.github/release.yml` leaves that label out of generated release notes.

Out of scope:
- Channels or prerelease toggles for catalog apps.
- A separate "Twinstall Nightly" app.
- Keeping more than one nightly, or rolling back to a given night.
- A nightly catalog or a separate catalog repository.
- R8 or other build changes.

Roadmap: new Milestone 14, `nightly-builds`.

## Capabilities

### New Capabilities
(none)

### Modified Capabilities
- `app-release`:
  - The versioning formula changes to leave room for nightlies.
  - The release notes leave out catalog-only PRs.
  - New requirements for the nightly workflow and the catalog PR label.
- `self-update`:
  - The built-in source depends on the selected channel.
  - A new requirement covers switching channels, including the no-downgrade rule.
- `app-settings`: Settings lists the "Twinstall updates" channel row.
- `app-tracking`: lenient comparison ranks `nightly` as a prerelease below `alpha`.

## Impact

- **GitHub:**
  - New `.github/workflows/nightly.yml` and `.github/workflows/label-catalog-prs.yml`.
  - New `.github/release.yml`.
  - Uses the existing signing secrets. Needs a `catalog` label, which the label workflow creates if missing.
- **Gradle:** `app/build.gradle.kts` versioning, with `-Ptwinstall.nightly=<N>` for nightly builds.
- **App:**
  - `settings/Settings.kt` (channel), `settings/SettingsUi.kt` (row and About text).
  - `selfupdate/SelfUpdate.kt`: the source per channel, and the version read from the asset name.
  - `BrowseViewModel`, `MainActivity`, `UpdateChecker` and `UpdateNotifier`, where `SelfUpdate.app` is used.
  - `tracking/UpdateDetection.kt` (nightly marker), `strings.xml`.
- **Docs:** `docs/RELEASING.md` (nightlies, new version codes), README (channel setting), `docs/PROJECT_PLAN.md` (Milestone 14).
- No catalog or schema changes.
