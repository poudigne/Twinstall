# Tasks

## 1. Pruning only on evidence

- [x] 1.1 `InstalledApps.refresh(packages)` returns `Refresh(checked, installed)` from its own lookups (still publishing the shared map) (verify: unit test that two refreshes with different lists each return their own result)
- [x] 1.2 `TrackedInstalls.prune(checked, installed)` and `SkippedUpdates.prune` only drop entries whose package was checked and is missing or has another version code (verify: unit tests: unchecked package kept, checked-and-missing dropped, version code changed dropped)
- [x] 1.3 `BrowseViewModel.refreshInstalledAndPrune`: `null` means the current catalog's packages, nothing when there's no catalog; prune with the returned `Refresh`. `UpdateChecker` prunes with its own result (verify: `BrowseViewModelTest`: a record survives a new view model whose first refresh comes from resume before the catalog; `UpdateChecksTest` unchanged results)
- [x] 1.4 Run `./gradlew testDebugUnitTest` (verify: passes)

## 2. Recording installs reliably

- [x] 2.1 `recordInstall` looks the installed package up directly (verify: unit or Robolectric test: a fresh `InstalledApps` with no previous list still records)
- [x] 2.2 Persist committed installs (`install-committed.json`): written at commit, removed on success, failure or abort, read by `onInstallResult` when memory has nothing, entries older than a day dropped on load (verify: `InstallManager` test: a new manager instance (new process) records the install from the saved item; a failure removes it)
- [x] 2.3 Run `./gradlew assembleDebug lint testDebugUnitTest` (verify: passes)

## 3. Duo check

- [ ] 3.1 Dev build: install a small catalog app (e.g. Zelda3 Dual Screen), force-stop and relaunch Twinstall, then run a background check: the record is still in the database and the app shows Open (verify: `run-as` database read before and after, top-screen screenshot); uninstall the test app afterwards
- [ ] 3.2 Uninstall a recorded app from Android settings and return to Twinstall: its record is dropped (verify: database read)

## Workflow follow-up

- Archive the change on the branch (`openspec archive keep-install-records`), then open the PR.
- After merging: release 1.1.2 (version bump PR, then tag `v1.1.2`).
