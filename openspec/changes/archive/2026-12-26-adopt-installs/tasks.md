# Tasks

## 1. Recognize installs by hash

- [x] 1.1 `InstalledApp` gains `apkPath` (null for split installs) and `lastUpdateTime`, filled by `InstalledApps.lookup`. Verify: existing tests pass (`./gradlew testDebugUnitTest`).
- [x] 1.2 `ApkHashes`: SHA-256 of an APK, cached in `filesDir/apk-hashes.json` by package, version code and update time. Verify: unit tests for a hit (file not read again), a version change (re-hashed), an unreadable file (null).
- [x] 1.3 `InstallRecognizer`: no valid record + `latest.sha256` + equal hash → a `TrackedInstall` for that release. Verify: unit tests for a match with a quirky version name (no update after), a mismatch (lenient comparison, update), no digest, split APK.
- [x] 1.4 Wire it into `UpdateChecker.check()` and `BrowseViewModel` (record written, then `updateAvailable()` sees it). Verify: `UpdateCheckerTest` and `BrowseViewModelTest` cases where a recognized app has no update and the record exists.

## 2. Notification memory and text

- [x] 2.1 `UpdateChecker.check()` reports the apps it couldn't look up; `UpdateNotifier` keeps their remembered release and lists only new releases (title counts all). Verify: unit tests for "Lookup failed once" and "One new among announced updates".

## 3. Docs and checks

- [x] 3.1 `docs/PROJECT_PLAN.md` Milestone 16 row; README note on how installs made elsewhere are recognized. Verify: the row renders.
- [x] 3.2 `./gradlew assembleDebug lint testDebugUnitTest` and `openspec validate --all` pass.
- [ ] 3.3 On the Duo with the dev build: confirm the installed APK hashes of Balatro and Minish Cap against their release digests (`adb shell sha256sum` on `base.apk`); open Twinstall Dev: Balatro and Minish Cap show no update and have records (dev database), GBADuo and Brawl still show their real updates; run the background check (WorkManager test trigger) and confirm the notification lists only new releases.

## Workflow follow-up

- Archive the change on the branch, then open the PR.
