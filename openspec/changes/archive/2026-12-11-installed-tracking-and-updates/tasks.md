# Tasks

## 1. Tracking store

- [x] 1.1 Add Room 2.8.5 and KSP 2.3.15 (version catalog, plugin, `room-runtime`, `room-ktx`, `room-compiler` via KSP, `room-testing`). Check that `./gradlew assembleDebug lint testDebugUnitTest` passes with AGP 9's built-in Kotlin. If KSP can't run, record why here and implement 1.2 as a JSON file store behind the same interface. Done: Room 2.8.5 and KSP 2.3.15 build with AGP 9.5 built-in Kotlin (kspDebugKotlin runs).
- [x] 1.2 `tracking/`: `TrackedInstall` entity, DAO (`observeAll`, `upsert`, `delete`), `TwinstallDatabase` and a `TrackedInstalls` repository built in `TwinstallApplication`. Verify with a Robolectric in-memory DAO test: upsert, replace, delete, and the observed flow.
- [x] 1.3 Record installs: `QueueItem` gains `channel` (`stable`) and `publishedAt`. `InstallManager` keeps committed items until their result arrives, and on SUCCESS upserts a record with the versionCode Android reports. Verify with unit tests that a record is written on success and not on failure or abort.
- [x] 1.4 Record validity: on each installed-apps refresh, delete records whose package is gone or whose versionCode differs. Verify with unit tests: uninstalled, replaced, still valid.

## 2. Update detection

- [x] 2.1 `compareVersions` (prefix dropped, numeric parts, alpha < beta < rc < release, other suffixes ignored) and `updateAvailable(installed, record, latest, versionNamePattern)`. Verify with unit tests over the real formats: `v1.0.6`, `1.7.0`, `2127.1` vs `2127.1-vanilla`, `android-0.1.5-beta14` vs `0.1.5-beta13` and `0.1.5-rc1`, `v9.0.2P2`. Also the record cases: same release, newer release, withdrawn release, no dates, and no record.
- [x] 2.2 `primaryAction` uses `updateAvailable` instead of string equality, wired through `BrowseUiState` (tracked records, catalog patterns). Update the Milestone 5 tests to match. Verify that Azahar `2127.1-vanilla` gives Open.
- [x] 2.3 Check installed apps at launch and on resume: `BrowseViewModel` resolves every installed catalog app whenever the installed set changes. Verify with a view-model test: with 2 of 4 apps installed, the 2 installed ones are resolved without being selected, and the others are not.
- [x] 2.4 Catalog `versionNamePattern`: `schema.json`, `CatalogApp`, and the `check_sources.py` check (compiles, has group 1). Verify that schema and source checks pass on the catalog, and that a bad pattern fails the check. Done: the check lives in `validate_catalog.py` (the offline validator CI runs), not `check_sources.py`, with a new `invalid-version-name-pattern.json` fixture.

## 3. UI

- [x] 3.1 `UpdateMark` (up arrow in a filled circle, primary color), shown instead of the installed mark when an update is available, sharing `InstalledBadgePlacement`. Capture both placements with both marks on the Duo and let the user pick one placement; then remove the switch. Verify with a Robolectric test: update mark vs installed mark, and equal heights. Done: the update mark and the Robolectric test. Both placements are captured on the Duo in 4.1; the pick was deferred because the user was away (task 3.5).
- [x] 3.2 Installed tab: `BrowseCategory.INSTALLED` after ALL, `filterApps` with installed apps and updates first, "Installed · N" label, empty message. Verify with unit tests for filtering and order, and a Robolectric test for R1 from All, the label, and L1/R1 wrapping.
- [x] 3.3 Select menu: root key handling for `Key.ButtonSelect`, the menu dialog (D-pad and A, first row focused, B closes), the "Select More" legend (dimmed without actions), and a "More" touch button in the details. Verify with Robolectric tests: it opens for an installed app with Uninstall focused, B closes it with focus back on the card, Select does nothing for an app that isn't installed, and the legend.
- [x] 3.4 Uninstall: `REQUEST_DELETE_PACKAGES` in the manifest, `ACTION_DELETE` from the menu, and the signature-conflict message pointing to Select → Uninstall. Verify with a Robolectric test that choosing Uninstall starts `ACTION_DELETE` for the package, and that the conflict text names Select.
- [x] 3.5 The user picks the mark placement from the Duo captures, then remove the `InstalledBadgePlacement` switch (it stays on BESIDE_CHIP until then). Done: the user kept the mark beside the chip; `InstalledBadgePlacement`, `BadgePlacement` and the corner option are removed.

- [x] 3.6 More menu actions (from the user's review): "Open without updating" and "Skip <tag>" when there's an update, "Offer <tag> again" after a skip, Uninstall last; Uninstall focused after a signature conflict. `SkippedUpdates` (SharedPreferences) feeds `hasUpdate`/`actionFor`, and is pruned on uninstall. Verify with unit tests (menu order, skipped release gives Open and no count, a newer release is offered again, persistence and pruning, conflict focus) and a Robolectric test (Select → Open launches without updating; Skip clears the mark; Offer again brings it back). Done; all pass.
- [x] 3.7 On the Duo: with GBADuo v1.0.5 installed, Select → "Open without updating" starts GBADuo; Select → "Skip v1.0.6" clears the mark and the tab count; Select → "Offer v1.0.6 again" restores them. Done on the Duo: the menu listed Open without updating / Skip v1.0.6 / Uninstall; Open started GBADuo; Skip turned the arrow into the check, dropped the count and moved GBADuo out of first place, and A read Open; the skip survived a force-stop; Offer v1.0.6 again (focused first) restored the arrow and "Installed · 1".

## 4. Devices (Duo)

- [x] 4.1 Install GBADuo v1.0.5 with adb, launch Twinstall, and check that GBADuo's card shows the update mark without being focused, and that the Installed tab lists it first and reads "Installed · 1". Check that Azahar (`2127.1-vanilla`) shows Open. Capture both screens. Done on the Duo: after `adb install` of v1.0.5, GBADuo's card showed the update mark without focus, the tab read "Installed · 1" and listed GBADuo first, and Azahar `2127.1-vanilla` showed a check (Open). Both placements captured (scratchpad `m6-beside-installed-tab.png`, `m6-corner-installed-tab.png`, attached to the PR description).
- [x] 4.2 Update GBADuo from Twinstall and check that a record is written (Open afterwards). Then install a different GBADuo build with adb and check that the record is discarded (the lenient comparison applies). Done: updated from Twinstall (the first attempt hit CANCEL in Android's prompt and showed "Install cancelled."); a record `stable`/`v1.0.6`/versionCode 23 with its date was written (read from the pulled database). Replacing from another source can't be reproduced here: Android refuses an adb downgrade of a non-debuggable app, and uninstalling deletes the record anyway; covered by unit tests.
- [x] 4.3 Uninstall GBADuo with Select, A on Uninstall, then Android's confirmation. Check that the card loses its mark, the action is Install, and the Installed tab no longer lists it. Then press Select once and B, and check that nothing changed. Done: Select opened the menu with Uninstall focused, B closed it with nothing changed; Select, A, then OK in Android's prompt uninstalled GBADuo, the record was deleted and the Installed tab dropped it. Found and fixed: focus fell back to the tabs when the focused card disappeared; it now moves to the first card (Robolectric test added).

## 5. Docs

- [x] 5.1 `README.md`: the Installed tab, update marks, the Select menu and uninstall, the new permission, and how updates are decided. `docs/PROJECT_PLAN.md`: Select in the controller mapping, and the `tracking/` package (Room, records, update detection). Verify that `openspec validate --all` passes.

## Workflow follow-up

- Archive this change on the branch (`openspec-archive-change`) before merging, mark Milestone 6 done in `docs/PROJECT_PLAN.md`, push, and mark the PR ready.
