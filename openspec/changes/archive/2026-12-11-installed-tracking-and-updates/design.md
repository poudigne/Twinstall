# Design

## Context

- **Milestone 5 built:**
  - `ReleaseRepository`: on-demand lookups with a 30-minute cache and ETags.
  - `InstalledApps`: installed versionName and versionCode per catalog package, refreshed on resume.
  - `primaryAction()`, which today compares normalized strings for equality.
  - `InstallManager` (queue, worker, `PackageInstaller` results).
  - The installed mark on cards (`InstalledMark`), with an undecided placement (`InstalledBadgePlacement`), since settled beside the chip.
- **Seen on the Duo:** Azahar, installed by Obtainium, reports `2127.1-vanilla` for tag `2127.1`. KH Days tags look like `android-0.1.5-beta14`.
- **User decisions for this milestone:**
  - Track installs from any source.
  - Add an Installed tab right after All.
  - Select opens a "More options" menu holding Uninstall.
  - Channels are recorded but not exposed: one `stable` channel per app.
  - Versions are compared in layers: recorded release first, then lenient comparison, then an optional catalog pattern.

Requirements: `specs/app-tracking`, `specs/app-menu`, and the `app-install`, `catalog-browsing`, `release-resolution` and `catalog-format` deltas.

## Goals / Non-Goals

**Goals:**
- No false "Update" for Twinstall's own installs, whatever the version name looks like. Few false ones for other installs.
- Updates visible from the grid and the Installed tab without focusing each card.
- Uninstall with the controller, impossible to trigger by a single mis-press.
- Tracking ready for several channels per app.

**Non-Goals:**
- A channel picker and channel lists in the catalog.
- "Update all".
- Background checks (Milestone 7).
- Sort and filter (Milestone 9).

## Decisions

### Tracking store: Room, one table
- **Entity `TrackedInstall`:**
  - `packageName` (primary key), `appId`, `channel` (default `stable`), `tag`, `assetUrl`, `sha256?`, `publishedAt?` (epoch millis)
  - `versionCode`: what Android reports right after the install
  - `installedAt`
- **DAO:** `observeAll(): Flow<List<TrackedInstall>>`, `upsert`, `delete(packageName)`.
- **Build:** `TwinstallDatabase` in `tracking/`, built in `TwinstallApplication`. Room 2.8.5 with KSP 2.3.15 (KSP 2.3+ is no longer tied to a Kotlin version).
- **Task 1.1** first checks that KSP runs with AGP 9's built-in Kotlin.
  - If it doesn't, the fallback is a JSON file store behind the same `TrackedInstalls` interface. The rest of the design doesn't change.
  - The tradeoff: Room is the project's stated stack for local state and gives migrations for future channel columns. A JSON file is simpler, and the data is a few dozen rows.
- **Recording:** `InstallManager` keeps the `QueueItem` of each committed install, keyed by app id, until its result arrives.
  - On `SUCCESS` it reads the package's versionCode and upserts the record.
  - The queue item already has `version` (tag), `apkUrl` and `sha256`. It gains `publishedAt` and `channel`.
- **Validity:** a record is only used when the installed versionCode equals the recorded one.
  - Otherwise the app was replaced by another installer, so the record is deleted on the next refresh.
  - Records of packages no longer installed are deleted too. This is how an uninstall cleans up.

### Update detection: pure functions in `tracking/`
- **`updateAvailable(installed, record, latest, versionNamePattern): Boolean?`** returns null while the latest release is unknown.
  - **With a valid record:** if the latest release has the same tag and asset URL, there's no update. Otherwise there's an update when both dates are known and `latest.publishedAt > record.publishedAt`. With no date, a different tag counts as an update.
  - **Without a record:** `compareVersions(installedName after pattern, latest.version) < 0`.
- **`compareVersions(a, b)`:**
  1. Drop the prefix before the first digit.
  2. Split the numeric core `\d+(\.\d+)*`, then compare the parts as integers, treating missing parts as 0.
  3. Look in the rest for a prerelease marker (`alpha|a`, `beta|b`, `rc|pre`) plus an optional number. Rank alpha < beta < rc < no marker, then compare the marker numbers.
  4. Ignore anything else (`-vanilla`, `P2`, build metadata).
  5. Tested against every tag and versionName format in the catalog and on the Duo.
- **`primaryAction(installed, release, download, updateAvailable)`:** Update when true, Open when false or null (installed), and Install, Cancel or Busy as before.
  - Milestone 5's string equality goes away.
  - An unknown latest release for an installed app gives Open, as before.

### Checking installed apps at launch
- `BrowseViewModel` combines the catalog with `InstalledApps.installed`. Whenever that set changes (launch, resume, after an install or uninstall), it calls `releaseRepository.resolve(app)` for each installed catalog app, in a separate coroutine so lookups don't wait on each other.
- The repository's cache and ETag files keep repeats cheap. A 304 from GitHub doesn't count against the anonymous limit, so only the first launch of the day costs up to one request per installed app.
- Apps that aren't installed keep the focus-driven, debounced lookup.

### UI
- **Update mark:** an `UpdateMark` (filled circle with an up arrow, in the primary color, so it's distinct from the installed mark's secondary color). It takes the installed mark's place.
  - Both marks sit beside the dual-screen chip.
  - Task 3.1 builds both placements with both marks and captures them on the Duo. The user picks one placement, and the switch is then removed. Decided: beside the chip; the switch and the corner option are removed.
- **Installed tab:** `BrowseCategory.INSTALLED`, inserted after ALL.
  - `filterApps` gains the installed packages and the apps with updates. For INSTALLED it keeps installed apps, updates first, then catalog order.
  - The tab label is "Installed", or "Installed · N" when N > 0.
  - L1/R1 wrap through the new order. An empty tab shows "No catalog apps installed yet."
- **Select menu:**
  - **Trigger:** `Key.ButtonSelect` in the root `onPreviewKeyEvent` (key-up, both halves consumed), and a "More" touch button in the details' action row.
  - **When:** it opens only when the selected app has actions (installed). In every layout, including the narrow page.
  - **Display:** a Compose `Dialog` on the top screen, with a title (the app's name) and one row per action. Rows use the existing `dialogButton` modifier, so A clicks, they're focusable in touch mode, and the first row gets focus. B, or a tap outside, dismisses.
  - **Legend:** "Select More" in the header, dimmed when the selected app has no actions.
  - **Actions:** `menuActions` gives Open without updating and Skip <tag> (with an update), Offer <tag> again (when the latest release is skipped), then Uninstall. Labels take the latest tag as their format argument.
  - **Signature conflict:** the failure text names "Select → Uninstall", and `initialMenuAction` focuses Uninstall when the app's download state is `Failed(CONFLICT)`; otherwise the first row is focused.
- **Skip this version:** `tracking/SkippedUpdates`, package → skipped tag, in app-private SharedPreferences (not Room: one string per package, no queries, and it works for apps installed from any source, which have no tracking record). `BrowseUiState.isSkipped` is true when there is an update and its tag is the skipped one; `hasUpdate` excludes it, so the mark, the tab count and order, and `actionFor` (UPDATE becomes OPEN) all follow. Skips of uninstalled packages are pruned with the records.
  - *Why A still updates:* Twinstall manages apps; people launch from their launcher (e.g. Cocoon). Updating stays one press, and launching an outdated app is the rarer case, so it goes in the menu.
- **Uninstall:** `startActivity(Intent(Intent.ACTION_DELETE, "package:$pkg"))`, which needs `REQUEST_DELETE_PACKAGES` (install-time) on API 28+.
  - Android shows its own confirmation.
  - The result comes back through the existing `onResume → refreshInstalled()`. That updates the card, tab and action, and drops the record.
  - *Alternative:* `PackageInstaller.uninstall` with an `IntentSender`. It gives an explicit result but needs its own pending-confirmation path. Not needed, since the refresh on resume already gives the outcome.

### Catalog
- `schema.json`: optional `versionNamePattern` (string).
- `CatalogApp`: `versionNamePattern: String? = null`. An invalid pattern at runtime is treated as absent.
- `check_sources.py` (and the CI catalog check): compile it and require a group 1.
- No entry needs it yet. Azahar is handled by lenient comparison.

### Tests
- **Unit:**
  - `compareVersions` against the real formats.
  - `updateAvailable`: record same, record newer, record withdrawn, no date, invalid record, no record with lenient.
  - The new `primaryAction`.
  - `filterApps` for INSTALLED ordering.
  - Record validity.
- **Room DAO:** Robolectric, in-memory database.
- **`InstallManager`:** records on SUCCESS, not on failure.
- **Robolectric UI:**
  - Installed tab label and contents.
  - Select opens the menu with Uninstall focused; B closes it; Select on a not-installed app does nothing.
  - The legend shows "Select More".
  - The update mark is shown instead of the installed mark.
- **Duo:**
  - Update mark on an out-of-date app without focusing it.
  - Installed tab.
  - Azahar shows Open.
  - Uninstall with Select → A → confirm.
  - Install, then reinstall from adb with a different build, so the record is discarded.

## Single screen and controller-only input

- **Layouts:** the menu and tab work the same on the Duo, on wide screens and on the narrow page (best-effort).
- **Controls:** every new action has a button: Select, then D-pad and A. Touch: a "More" button and tapping the tab.

## Risks / Trade-offs

- **[KSP with AGP 9 built-in Kotlin may not work yet]** → Task 1.1 checks it first. If it fails, the same interface gets a JSON store.
- **[Apps replaced outside Twinstall with the same versionCode]** → The record would wrongly stay valid. This is rare (a different build with the same code). Comparing the APK signing digest is possible later.
- **[Release dates missing on HTML sources]** → Tag inequality is then treated as an update. That's correct for PokeDaisy-style pages, which list only the newest build.
- **[Lenient comparison is still a heuristic]** → `versionNamePattern` is the escape hatch, and tracked installs avoid it entirely.
- **[More requests at launch]** → Bounded by the number of installed catalog apps, and mostly 304s.
- **[ACTION_DELETE gives no explicit result]** → The resume refresh is the source of truth. A declined confirmation simply changes nothing.
