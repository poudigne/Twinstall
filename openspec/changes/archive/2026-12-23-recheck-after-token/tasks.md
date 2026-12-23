# Tasks

## 1. Forget failures in the release cache

- [x] 1.1 Add `ReleaseRepository.forgetFailures()` that removes the cached failure entries (rate limited included) and keeps successes
- [x] 1.2 `ReleaseRepositoryTest`: a rate-limited result is re-requested after `forgetFailures()`, a fresh success isn't, and `Loading` is published before the new result
- [x] 1.3 Run `./gradlew testDebugUnitTest --tests '*ReleaseRepositoryTest*'`

## 2. Recheck when the token changes

- [x] 2.1 Add `BrowseViewModel.tokenChanged()`: `forgetFailures()`, then resolve `SelfUpdate.app`, the installed non-`page` catalog apps and the selected app
- [x] 2.2 Call it from `MainActivity`'s `saveToken` after `Settings.setGithubToken`, for both save and clear
- [x] 2.3 `BrowseViewModelTest`: with an installed app and a selected app rate limited, `tokenChanged()` resolves both again; a cached success isn't requested again; an uninstalled, unselected app isn't looked up
- [x] 2.4 Update `docs/PROJECT_PLAN.md` (`settings/` row: a token change rechecks failed lookups)
- [x] 2.5 Run `./gradlew assembleDebug lint testDebugUnitTest` and `openspec validate --all`

## 3. Check on the Duo

- [x] 3.1 Install the debug build and exhaust the anonymous limit (or wait for it), then save the token in Settings. The focused app's details recover without a restart (bottom screen shows "Checking…" then the release)
- [x] 3.2 Clear the token. Twinstall keeps working, and failed apps are looked up again anonymously
