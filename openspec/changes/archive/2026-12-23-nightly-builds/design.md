# Design

## Context

- **Releases:** `release.yml` publishes `twinstall-vX.Y.Z.apk` on a `v*` tag, with `--generate-notes`.
  - `versionCode` is `MAJOR*10000 + MINOR*100 + PATCH`. The latest is 1.1.1 = 10101.
- **Self-update:** `SelfUpdate.app` is a hard-coded `CatalogApp`:
  - GitHub source `poudigne/Twinstall`, asset `^twinstall-v[0-9.]+\.apk$`, no prereleases.
  - About's action comes from `primaryAction(SelfUpdate.installed, release, download)`, which compares `versionName` with the resolved `version` leniently.
  - `GitHubResolver` takes the newest release (API order, newest first) that has a matching asset, and uses its **tag** as `version`.
- **Where `SelfUpdate.app` is used:**
  - `BrowseViewModel`: launch, `checkSelf` and `tokenChanged`, when that PR lands.
  - `MainActivity`: update, cancel and the app lookup.
  - `UpdateChecker`, through `Catalog.withSelf()`.
  - `UpdateNotifier`, which uses only the id.
- **Settings:** `SharedPreferences` holds the interval, the token and the token-rejected flag. The Settings rows are in `settings/SettingsUi.kt`.

## Goals / Non-Goals

**Goals:**
- One Twinstall install can follow Stable or Nightly.
- A nightly always installs over the release before it, and the next release always installs over the nightly.
- Nightlies cost nothing when only the catalog changed, and the Releases page keeps one nightly.

**Non-Goals:**
- Downgrading from a nightly to an older release.
- Channels for catalog apps.
- Nightly-specific icons or names.

## Decisions

### Version codes
- **Formula:** `code = (MAJOR*10000 + MINOR*100 + PATCH) * 1000 + S`.
  - Release: `S = 999`.
  - Nightly: `S = min(N, 998)`, where `N` is the commit count since the latest `v*` tag.
- **Nightly base:** Gradle's `MAJOR.MINOR.PATCH` when tag `v<that>` doesn't exist yet, for example after a bump PR. Otherwise the same version with `PATCH + 1`.
- **Example:** 1.1.2 = 10102999. A nightly 7 commits after it, with Gradle still at 1.1.2, is `1.1.3-nightly.7` = 10103007. Release 1.1.3 = 10103999.
- **Why multiply rather than append:** every new code is above 10101, so the installed 1.1.1 updates normally. The maximum major (2100) is far away.
- **Alternatives rejected:**
  - Date-based codes, which break when switching back to Stable.
  - A separate app ID, which the user declined.
- **Gradle:**
  - `-Ptwinstall.nightly=N` switches `versionName` and `S`.
  - `-Ptwinstall.nightlyBase=X.Y.Z` passes the base computed by the workflow.
  - Without them, it's a release build.
- **Release check:** `release.yml`'s tag check still compares the tag with `v$major.$minor.$patch`, so it needs no change.

### Nightly workflow (`nightly.yml`)
- **Triggers:** `schedule: cron "0 8 * * *"` (about 3–4 AM Eastern) and `workflow_dispatch`.
- **Skip check:**
  - `last=$(git rev-list -n1 nightly 2>/dev/null)`. If there's no previous nightly, build.
  - If `git diff --name-only $last HEAD -- . ':!catalog/'` is empty, stop with a notice.
  - The checkout needs `fetch-depth: 0` and the tags, for `git describe` and the commit count.
- **Version:**
  - `tag=$(git describe --tags --abbrev=0 --match 'v*')`
  - `N=$(git rev-list --count $tag..HEAD)`
  - The base comes from Gradle plus the tag rule above.
- **Build:**
  - The same JDK and steps as CI (`assembleDebug lint testDebugUnitTest`).
  - Then `assembleRelease -Ptwinstall.nightly=N -Ptwinstall.nightlyBase=...` with the keystore decoded from the existing secrets, as `release.yml` does.
  - Verify with `apksigner`, then copy to `twinstall-<versionName>.apk` and write its `.sha256`.
- **Publish:**
  - `gh release delete nightly --cleanup-tag -y` (ignore "not found").
  - `gh release create nightly --prerelease --target $GITHUB_SHA --title "Twinstall nightly <versionName>"` with the two files.
  - Notes: one line with the commit and date, then `git log --oneline` since the previous nightly's commit.
  - Deleting and then creating leaves a short window with no nightly. A run at 8 UTC makes that harmless.
- **Concurrency:** group `nightly`, so two runs never publish at once.
- **Permissions:** `contents: write`.

### Catalog label (`label-catalog-prs.yml`) and release notes
- **Trigger:** `pull_request` (opened, synchronize, reopened) on `main`. Permissions `pull-requests: write` and `contents: read`.
- **Labelling:**
  - `gh pr view $n --json files` decides whether every path starts with `catalog/`.
  - If so, `gh pr edit --add-label catalog`. Otherwise it removes the label.
  - `gh label create catalog --force` makes sure the label exists.
  - PRs come from branches in the same repo, so `GITHUB_TOKEN` can write labels. Fork PRs aren't expected.
- **Release notes:** `.github/release.yml` has `changelog.exclude.labels: [catalog]`. `--generate-notes` reads it, with no workflow change.
- **Existing PRs:** PRs merged before this change keep no label. v1.1.2's notes may still list older catalog PRs. If that matters for that release, the maintainer can label those PRs by hand.

### Version comparison
- `ParsedVersion`'s marker regex gains `nightly`, at rank -1, below alpha.
- **Why global, not self-only:** an installed `X-nightly.N` is older than release X for any app. Today `-nightly` is ignored, so such a build would wrongly look equal to the release.
- **Risk:** a catalog app that reports `-nightly` while its latest tag has the same number would now show an update. That's correct, but it's a behaviour change.
- **Mitigation:** check the current catalog's installed version names for `nightly` before merging.

### Self-update per channel
- **Setting:** `Settings.updateChannel: StateFlow<UpdateChannel>` (`STABLE`, `NIGHTLY`), persisted under `update_channel`. The default is Stable.
- **Source:** `SelfUpdate.app(channel)` returns the source for that channel.
  - Stable: the current pattern, `includePrerelease = false`.
  - Nightly: `^twinstall-(v[0-9]+\.[0-9]+\.[0-9]+|[0-9]+\.[0-9]+\.[0-9]+-nightly\.[0-9]+)\.apk$` with `includePrerelease = true`.
  - The id stays `twinstall-self`, so downloads, notifications and About don't change.
- **Cache:** `ReleaseRepository` caches by app id. A channel change therefore calls `resolve(SelfUpdate.app(channel), force = true)`, so the cached result for the other channel isn't reused.
- **Version:** the version comes from the asset name, not the tag, because the rolling tag is always `nightly`.
  - `GitHubResolver` gets an optional `versionFrom: (assetName, tag) -> String`, used only by SelfUpdate. Catalog sources keep the tag.
  - `twinstall-v1.1.3.apk` gives `v1.1.3`. `twinstall-1.1.3-nightly.4.apk` gives `1.1.3-nightly.4`.
- **Callers:** they read the channel from `Settings`:
  - `BrowseViewModel` gets a `selfChannel: StateFlow<UpdateChannel>` and re-resolves when it changes, skipping the initial value.
  - `UpdateChecker` and the worker use `Catalog.withSelf(channel)`.
  - `MainActivity` uses `SelfUpdate.app(channel)`.
- **No downgrade:** `primaryAction` already offers an update only when the latest version is greater. Once `nightly` ranks below a release, Stable while running `1.1.3-nightly.4` with v1.1.2 as latest gives OPEN, with no update.
- **About text:** About adds one line when the running version contains `-nightly.` and the channel is Stable: "You're on a nightly build. Stable updates resume when a release newer than this build is out."

### UI and controller
- The new row sits between "Check for updates" and "GitHub token". A switches the value, like the interval row.
- It works with the D-pad and A, and B closes Settings.
- About's text is in the same dialog. On the Duo it shows on the top screen like the rest of Settings, and single-screen devices use the same dialog.

## Risks / Trade-offs

- [A broken nightly reaches nightly users quickly] → Nightly is opt-in and builds only after the CI checks pass. Users can wait for the next nightly or the next release.
- [The version-code jump (10101 → 10102999) is permanent] → Codes only need to increase, and there is plenty of room left.
- [GitHub's API lists releases newest first by creation date. A stable release tagged while a nightly exists is newer, so it wins, which is correct.] → The resolver compares candidates by version, not list order, so a hand-edited release order can't offer an older build.
- [Deleting and recreating `nightly` sends "release published" notifications to repository watchers every night] → Accepted. The repo has few watchers. Can be revisited by editing the release in place.
- [The signing key is used by a scheduled job] → It's the same secrets and the same decode and remove steps as `release.yml`, and it runs only on `main`.
