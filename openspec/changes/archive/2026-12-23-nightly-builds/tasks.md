# Tasks

## 1. Version codes and nightly versions (Gradle)

- [x] 1.1 `app/build.gradle.kts`: `versionCode = (M*10000 + m*100 + p) * 1000 + S`, S = 999; `-Ptwinstall.nightly=N` and `-Ptwinstall.nightlyBase=X.Y.Z` give `X.Y.Z-nightly.N` and S = min(N, 998); update the comment
- [x] 1.2 Verify: `./gradlew assembleRelease` reports code 10101999 for 1.1.1 and `-Ptwinstall.nightly=7 -Ptwinstall.nightlyBase=1.1.2` gives `1.1.2-nightly.7` / 10102007 (read with `aapt2 dump badging` or `apkanalyzer`)

## 2. Version comparison

- [x] 2.1 `tracking/UpdateDetection.kt`: add `nightly` to the prerelease markers, ranked below alpha
- [x] 2.2 Tests: `1.1.3-nightly.9` < `1.1.3`, `1.1.3-nightly.9` > `1.1.3-nightly.7`, `1.1.3-nightly.4` > `v1.1.2`; existing comparison tests still pass
- [x] 2.3 Check the current catalog for installed version names containing `nightly` (note any affected entry in the PR)

## 3. Update channel in the app

- [x] 3.1 `Settings`: `UpdateChannel` (STABLE, NIGHTLY) persisted under `update_channel`, default STABLE, with a setter
- [x] 3.2 `GitHubResolver`: optional version-from-asset for a source; `SelfUpdate.app(channel)` with the stable and nightly patterns, version read from the asset name
- [x] 3.3 Callers use the channel: `BrowseViewModel` (launch, `checkSelf`, token recheck, re-resolve with `force` when the channel changes), `MainActivity` (update/cancel/lookup), `UpdateChecker`/`Catalog.withSelf(channel)`
- [x] 3.4 Settings row "Twinstall updates" (Stable/Nightly, A switches) between the interval and the token; About line when running a nightly on Stable; strings
- [x] 3.5 Tests: Settings persistence; self source per channel and version from asset; Stable ignores a nightly; Nightly offers the newest of release and nightly; Stable on a nightly offers no older release and About shows the line; channel change re-resolves; Settings row with the controller (Robolectric UI test)
- [x] 3.6 Run `./gradlew assembleDebug lint testDebugUnitTest`

## 4. Workflows

- [x] 4.1 `.github/workflows/nightly.yml`: schedule + dispatch, concurrency, skip when nothing outside `catalog/` changed since `nightly`, version base and N, CI checks, signed release build, apksigner verify, replace the `nightly` pre-release with the APK and `.sha256`, notes with commits since the previous nightly, keystore removed
- [x] 4.2 `.github/workflows/label-catalog-prs.yml`: add or remove the `catalog` label from the PR's files; create the label if missing
- [x] 4.3 `.github/release.yml`: exclude the `catalog` label from generated notes
- [x] 4.4 Verify: `actionlint` (or a careful read if unavailable) on both workflows; this PR itself gets no `catalog` label

## 5. Docs and roadmap

- [x] 5.1 `docs/RELEASING.md`: nightlies (schedule, manual run, skip rule, rolling tag), new version-code formula, catalog label in release notes
- [x] 5.2 README: the "Twinstall updates" setting and what Nightly means; `docs/PROJECT_PLAN.md`: Milestone 14 `nightly-builds`, `settings/` and `selfupdate/` rows
- [x] 5.3 Run `openspec validate --all`

## 6. After merge (on GitHub and the Duo)

- [ ] 6.1 Run the nightly workflow by hand on `main`; check the `nightly` pre-release, its APK name and that GitHub's latest is still v1.1.1
- [ ] 6.2 On the Duo, set Twinstall to Nightly; it offers the nightly, installs it over 1.1.1, and Settings keep their values. Set it back to Stable: no update is offered and About explains why
