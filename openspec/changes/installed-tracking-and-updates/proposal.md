## Why

Since Milestone 5, Twinstall installs and updates apps, but only the focused app is checked for updates, and "Update" means "the version strings differ". That wrongly offers updates when an app's version name has its own quirk (Azahar reports `2127.1-vanilla` for the release tagged `2127.1`). It also can't tell which build is newer, and would break once an app has several release channels (stable, nightly, beta). There's no overview of installed apps, and no way to uninstall without leaving Twinstall.

This is **Milestone 6 (`installed-tracking-and-updates`)** in `docs/PROJECT_PLAN.md`.

## What Changes

- **Tracked installs.**
  - When Twinstall installs an app, it records the release it installed: the channel, tag, asset and publish date, and the resulting version code.
  - Every app has one channel, "stable", for now. Channels are recorded so a later milestone can add more channels per app (stable/nightly/beta) and a channel switch, without reworking tracking.
  - Records are kept in a Room database and dropped when the app is uninstalled or replaced from another source.
- **Update detection, per channel.**
  - For apps Twinstall installed, an update is offered only when the newest release *of the installed channel* is a different, newer release than the one recorded. No version-string parsing is needed.
  - For apps installed elsewhere (e.g. Obtainium), the default channel is assumed and versions are compared leniently: numeric parts in order, prerelease markers (alpha < beta < rc < release) ranked, other suffixes like `-vanilla` ignored.
  - An optional per-app catalog field (`versionNamePattern`) fixes the odd app that still compares wrong.
  - An installed version newer than the latest offers Open, not a downgrade.
- **Installed apps are checked at launch.** At launch and when Twinstall returns to the foreground, every installed catalog app's latest release is looked up, within the existing 30-minute cache and ETags, so update marks show without focusing each card. Apps that aren't installed are still looked up only when focused.
- **Update mark on cards.** Installed cards with an update show an update mark in place of the installed mark. The placement (beside the "2 screens" chip, or the card corner) is still to be chosen. Both marks are previewed on the Duo, and the user picks one placement for both.
- **Installed tab.**
  - A new tab right after All, reached with L1/R1 like the others.
  - It lists every installed catalog app, wherever it came from, with apps that have updates first.
  - Its label counts the updates ("Installed · 2").
- **Select = More options.**
  - Select opens a small menu for the focused app: D-pad and A to choose, B to close.
  - In this milestone it holds, for installed apps: **Open without updating** and **Skip <tag>** when there's an update (A keeps updating: Twinstall is for managing apps, not launching them, so updating stays one press), **Offer <tag> again** after a skip, and **Uninstall**. Uninstalling takes Select, then A on "Uninstall", then Android's own confirmation, so a mis-press can't remove an app.
  - The header legend shows "Select More" when the menu has something for the focused app.
  - Later actions (e.g. switching channel) go in this menu, so they need no new button.
- **Skip this version.** Skipping clears the update mark, the count and the Update action for that release only; the next release is offered again. Skips are kept in app-private SharedPreferences and forgotten on uninstall.
- **Uninstall.**
  - It goes through Android's package installer (`REQUEST_DELETE_PACKAGES`, an install-time permission), and Android always confirms.
  - Afterwards the card, the tab and the action update, and the tracking record is removed.
  - When an update fails because the installed copy has a different signature, the message points to Select → Uninstall, and the menu opens with Uninstall focused.

**Out of scope:**
- Exposing channels: no catalog channel lists or channel picker. That's for a later milestone, not yet on the roadmap.
- "Update all".
- Showing the changelog of an available update (planned after v1).
- Background update checks and notifications (Milestone 7).
- Sort and filter (Milestone 9, v1.1).

## Capabilities

### New Capabilities
- `app-tracking`: tracked installs (channel and release), update detection (within the channel for tracked installs, lenient comparison otherwise, an optional catalog field), the update mark, and checking installed apps at launch.
- `app-menu`: the Select "More options" menu and uninstalling through it.

### Modified Capabilities
- `app-install`:
  - "Installed state and primary action": Update and Open now come from app-tracking.
  - "Installed badge on cards": shares its placement with the update mark.
  - "Install failures are explained": the signature conflict points to Uninstall.
- `catalog-browsing`:
  - "Categories": the Installed tab.
  - "Controller-only operation": Select, and the "Select More" legend.
- `release-resolution`: "Limit requests to sources": installed apps are also looked up at launch and on resume.
- `catalog-format`: an optional `versionNamePattern` per entry.

## Impact

- App:
  - New `tracking/` package (Room entities and DAO for tracked installs, update detection, lenient version comparison).
  - New `menu` UI (the More options sheet).
  - `InstallManager` records installs on success and handles uninstall results.
  - `BrowseViewModel` gets the Installed tab and the update state.
  - `BrowseCategory` gains `INSTALLED`.
- Build: Room 2.8 with KSP 2.3 (first task: check it builds with AGP 9's built-in Kotlin, or fall back to a JSON file store).
- Manifest: `REQUEST_DELETE_PACKAGES`.
- Catalog: `schema.json` gains optional `versionNamePattern`, and `check_sources.py` validates it compiles. No entry needs it yet.
- Docs: `README.md` (Installed tab, Select menu, uninstall) and `docs/PROJECT_PLAN.md` (controller mapping: Select, and the `tracking/` package).
