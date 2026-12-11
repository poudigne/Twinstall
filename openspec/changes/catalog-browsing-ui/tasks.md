# Tasks

## 1. Catalog icons

- [ ] 1.1 Make `icon` required in `catalog/schema.json`, and add an `icon` to `catalog/tools/fixtures/valid.json` and the other fixtures. Add a `invalid-missing-icon.json` fixture. Verify that `validate_catalog.py` passes on `valid.json` and fails on the new fixture with `<id>.icon`-style output (the entry and the missing field are named).
- [ ] 1.2 Extend `check_sources.py` to fetch each `icon` and fail the entry unless the response is 2xx with an `image/*` content type. Verify on a one-entry catalog with a broken icon URL: it fails and names the icon.
- [ ] 1.3 Add an `icon` URL to all 11 entries in `catalog/catalog.json`: the project's own launcher icon as a PNG or WebP (raw GitHub URL on the default branch), or the site's icon for `html` sources. Fall back to the project's logo where only vector icons exist, and record which entries needed a fallback under this task. Verify that `validate_catalog.py` passes and that `check_sources.py` resolves all 11 sources and icons.

## 2. Dependencies

- [ ] 2.1 Add to the version catalog and app: Coil 3 (`coil-compose`, `coil-network-okhttp`), the Markdown renderer (`multiplatform-markdown-renderer-m3`), and for tests Robolectric and `androidx.compose.ui:ui-test-junit4` (plus `ui-test-manifest` for debug). Use current stable versions checked on Maven Central and Google Maven. Verify that `./gradlew assembleDebug` succeeds and that an empty Robolectric Compose test runs in `testDebugUnitTest`. If Robolectric can't run, record why here and apply the fallback in design.md.

## 3. Browsing logic

- [ ] 3.1 Implement `ui/browse/BrowseLogic.kt`: `filterApps` (category plus a multi-word query over name, description and tags, ignoring case and accents), `nextCategory`/`previousCategory` with wrap-around, and `resolveSelection`. Verify with unit tests: each category, multi-word AND, accent folding ("pokemon" finds "Pokémon"), tag matching, wrap-around both ways, and selection kept, moved or cleared.
- [ ] 3.2 Implement `BrowseViewModel` (replacing `CatalogViewModel`): combine the repository state with category, query, search-open and selected id into `BrowseUiState`, and refresh the catalog once per launch. Verify with unit tests on a fake repository state: category and query changes update the visible apps and selection, and the loading and no-catalog states map correctly.

## 4. Browser UI

- [ ] 4.1 Make `TwinstallApplication` the Coil `SingletonImageLoader.Factory`, sharing the OkHttp client. Add `AppIcon` (`AsyncImage` with the letter-tile placeholder and error fallback) and `AppCard` (icon, name, dual-screen badge, focus border, `BUTTON_A` handling). Verify with a Robolectric test: a card without an icon shows its letter, and a focused card is reported as focused.
- [ ] 4.2 Add `AppDetailsPane` with all detail sections, the Markdown setup text, the source line, and the homepage button (`ACTION_VIEW`, with a message when no browser exists). Verify with a Robolectric test that an app's description, setup text, source and button are shown, and with unit tests for the source-line formatting (GitHub repo vs. website host).
- [ ] 4.3 Add `BrowseScreen`: header (name, version, status line), category tabs, search field, grid, the two-pane (≥ 600 dp) and one-pane layouts, the root key handling (L1, R1, Y), layered `BackHandler`s, focus at launch and after filter changes, and the empty, no-results, loading and no-catalog states. Wire it into `MainActivity` and delete `HomeScreen`, keeping the version label and status-line functions and their tests. Verify with Robolectric tests:
  - First card focused at launch.
  - R1 and L1 change the tab, with wrap-around.
  - Y opens search, typing filters, and B closes it and refocuses the grid.
  - At 834×468 dp, moving focus changes the details.
  - At 400 dp, A opens the details page and B returns to the same card.
  - The full `./gradlew assembleDebug lint testDebugUnitTest` passes.

## 5. Devices

- [ ] 5.1 Duo, with Wi-Fi on. Screenshot the top screen:
  - Two-pane layout with live icons.
  - Moving the D-pad updates the details.
  - Physical A enters the details, the D-pad scrolls them, and B returns to the same card.
  - L1 and R1 switch categories.
  - Y opens search, and typing with the on-screen keyboard filters.
  - B closes the search.
  - The homepage button opens the browser.
  - B from the grid exits.
  Record any issue and fix it before ticking.
- [ ] 5.2 API 29 emulator (portrait, no network): one-pane layout from the bundled catalog, letter placeholders shown for icons, A opens the details page and B returns. Take a screenshot.

## 6. Docs

- [ ] 6.1 Update `README.md` (status line; "Adding an app": the `icon` is required and what makes a good icon URL) and `docs/PROJECT_PLAN.md` (the controller mapping table; the Milestone 4 note that `AppDetailsPane` moves to the bottom screen). Verify that the documented commands run and that `openspec validate --all` passes.

## Workflow follow-up

- Archive this change on the branch (`openspec-archive-change`) before merging. Mark Milestone 3 done in `docs/PROJECT_PLAN.md`, push, and mark the PR ready.
