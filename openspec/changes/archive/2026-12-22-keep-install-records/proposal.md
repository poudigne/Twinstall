# Proposal

## Why

Twinstall loses its install records on every cold start. When the main screen resumes in a fresh process, `refreshInstalled()` re-reads the installed apps with the package list of the previous refresh, which is still empty, so Twinstall believes nothing is installed and prunes every record. Apps whose version name doesn't match their release tag then get false updates and notifications: on the Duo, Balatro Dual Screen (`0.1` vs `v1.0`) and Minish Cap – Dual Screen (`0.8.3` vs `v1.2`). Reproduced with a dev build: a record written for Zelda3 `v2.0` was gone after force-stopping and relaunching Twinstall.

A second, unconfirmed weakness: the details of a committed install live only in memory, so if Twinstall's process ends while Android's install confirmation is showing, the success arrives with nothing to record.

## What Changes

- Re-reading installed apps never uses an empty package list: without a previous list it uses the current catalog's packages, and with no catalog it doesn't run.
- A record is discarded only when its package was actually checked in that refresh and found missing, or found with a different version code. Packages that weren't checked keep their records.
- Recording an install looks the installed package up directly, instead of relying on the last refreshed list.
- Committed installs are saved on the device until Android reports the result, so the record is written even if Twinstall was closed in between.
- Bug fix release 1.1.2 after merging (a separate release PR).

Out of scope:
- Restoring records already lost. Users can press Update once (same release, same data) or skip the release; both stay correct after this fix.
- Any change to how updates are compared.

Roadmap: a bug fix outside the milestones (app-tracking, from milestone 6).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `app-tracking`: new "Records survive restarts" requirement: records survive restarts, are discarded only after their package was checked and found uninstalled or replaced, and an install is recorded even when Twinstall is closed during Android's confirmation.

## Impact

- App: `InstalledApps.refresh` (returns what it checked), `TrackedInstalls.prune` (only checked packages), `BrowseViewModel.refreshInstalledAndPrune`, `TwinstallApplication.recordInstall`, `InstallManager` (committed installs saved in `install-committed.json`).
- Tests: view model relaunch keeps records, prune ignores unchecked packages, install result after a new process still records.
- No catalog or schema change.
