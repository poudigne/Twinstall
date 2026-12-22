# Design

## Context

`InstalledApps` (one instance for the whole app) keeps `lastPackages` and a map of the installed ones. Callers:
- `BrowseViewModel.refreshInstalledAndPrune(packages)`: when the catalog's package set changes (with the list) and on every resume from `MainActivity.onResume` (with `null`, meaning "the last list"). It then calls `TrackedInstalls.prune(installedApps.installed.value)`.
- `UpdateChecker` (background), through `TwinstallApplication`: `refresh(catalog + self)`, then `prune`.
- `TwinstallApplication.recordInstall`: `refresh()` with the last list, then looks the package up in the map.

`prune` deletes every record whose package isn't in the map passed in, or has another version code. In a fresh process, `onResume` runs `refresh()` with an empty `lastPackages` before the catalog collector, so the map is empty and every record is deleted. The guard only checks that the catalog isn't empty. Because the instance and its map are shared, two refreshes with different lists can also overlap, and `prune` can read the other caller's map.

`InstallManager` keeps committed installs (between `session.commit` and Android's result) in a `ConcurrentHashMap`, and removes the item from the persisted queue at commit.

## Goals / Non-Goals

**Goals:**
- A record is deleted only on positive evidence about that package.
- An install result is recorded whatever happened to the process in between.

**Non-Goals:**
- Changing how updates are detected or compared.
- Recovering records that are already lost.

## Decisions

- **`refresh` returns its own result.** `InstalledApps.refresh(packages)` returns a `Refresh(checked: Set<String>, installed: Map<String, InstalledApp>)` built from its own lookups. It still publishes the map for the UI, but callers prune with the value returned to them, not the shared map, so overlapping refreshes can't mix. Alternative: a mutex around refresh+prune. Rejected: the returned value is simpler and also fixes the stale-list case.
- **No empty refresh.** `refreshInstalledAndPrune(null)` uses the current catalog's packages (`currentPackages()`); if there's no catalog yet it does nothing. `lastPackages` stays only as a fallback for `recordInstall`.
- **`prune(checked, installed)`.** Deletes a record only if its package is in `checked` and is either absent from `installed` or has a different version code. Records of packages that weren't checked are kept. Skipped updates (`SkippedUpdates.prune`) get the same rule.
- **`recordInstall` looks the package up directly.** It refreshes `lastPackages + item.packageName` (or calls a single-package lookup) so a fresh process still finds it.
- **Persist committed installs.** Committed `QueueItem`s go to a small JSON list (`install-committed.json`, same format as the queue) written at commit and removed when Android's result arrives. `onInstallResult` reads the in-memory map first, then the file. Items older than a day are dropped on load, so an abandoned confirmation doesn't stay forever. Alternative: keep the item in the queue with a state. Rejected: the queue drives the download worker, and a committed item must not be downloaded again.

## Risks / Trade-offs

- [A record could now outlive an uninstall that happened while its package wasn't checked] → every full refresh checks all catalog packages, so it's pruned on the next launch or resume. Acceptable.
- [Persisted committed items for a confirmation the user dismissed] → dropped after a day, and a failure or abort result removes them right away.

## Migration Plan

No data migration: existing records keep their format. Lost records stay lost until the app is reinstalled through Twinstall. Ship as 1.1.2 (release PR and tag after merging).
