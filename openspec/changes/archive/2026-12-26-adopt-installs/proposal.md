# Proposal

## Why

GBADuo, Brawl Recompiled, Balatro Dual Screen and Minish Cap Dual Screen are reported as updates again and again, by the update mark and by the daily notification. Investigation (2026-12-26) found three causes:

1. **No record, so version names are compared.** None of the four has an install record: they were installed outside Twinstall (sideloaded, by adb, or by the app's own updater), or before 1.1.2 stopped records from being deleted at every cold start. Without a record, Twinstall compares the app's version name with the release tag. Balatro reports `0.1` for release `v1.0` and Minish Cap reports `0.8.3` for `v1.2`, so they look outdated forever, even when the installed APK *is* the latest release. Nothing in Twinstall ever creates a record for an app it didn't install, so this never heals on its own.
2. **The notification repeats every current update.** Whenever any app gets a new release (most days, with 68 catalog apps), the notification lists *every* current update again, including those already announced, so the same apps come back daily.
3. **A failed lookup forgets what was announced.** The notifier replaces its memory with the apps found by the current check. An app whose release lookup fails once (rate limit, timeout) is forgotten, then announced again as new on the next successful check.

GitHub publishes a SHA-256 digest for each release asset (all four of these releases have one), and Twinstall already reads it. Hashing the installed APK and comparing it with that digest tells Twinstall for certain whether the installed app is the latest release, whatever version name it reports.

Roadmap: Milestone 16, `adopt-installs`.

## What Changes

- **Recognize the latest release installed elsewhere.** For an installed app without a valid record, when its latest release publishes a SHA-256, Twinstall hashes the installed APK. On a match it writes a record for that release, as if it had installed it: the app has no update now, and later releases follow the normal record rules. The APK is hashed once per installed version (cached by package, version code and last update time), not on every check.
- Without a match (another version, a rebuilt APK, split APKs, no published digest, unreadable APK), the existing lenient version comparison still applies.
- **The notification lists only new releases.** Its title still counts every app with an update; its text names only the releases not announced before. The Installed tab still shows them all.
- **A failed lookup keeps what was announced.** An app whose latest release couldn't be looked up keeps its "already notified" release; only an app found updated, uninstalled or up to date is forgotten.

Out of scope:
- Recognizing an *older* release installed elsewhere: only the latest release's digest is compared. An older install still gets the version comparison, which then correctly reports an update.
- `html` sources (PokeDaisy): they publish no digest and keep the version comparison (PokeDaisy's version names match its releases).
- Per-entry catalog overrides for version names.
- How often the background check runs.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `app-tracking`: new requirements "Latest release recognized by its hash" (runs before the lenient comparison) and "Installed APK hashed once per version".
- `update-checks`: "Update notification" lists only new releases; "Notify each release once" keeps announced releases across failed lookups.

## Impact

- `apps/InstalledApps.kt` (APK path, update time, split check), a new APK hasher with a small cache in `filesDir`, `tracking/` (recognition writes a `TrackedInstall`), `ui/browse/BrowseViewModel.kt` and `updates/UpdateChecker.kt` (recognize before deciding), `updates/UpdateNotifier.kt`.
- Tests for recognition, the hash cache, the notifier's memory and text.
- Reaches users in the next release (1.1.3). No migration: installs are recognized on the first check after updating.
