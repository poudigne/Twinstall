# Tasks

## 1. Catalog icons

- [x] 1.1 Document `icon` in `catalog/schema.json` as the app's own PNG, WebP, JPEG or SVG icon, keeping it optional (it was briefly made required; reverted because RE2 Recomp publishes no image). Give the fixture entries icons. Verify that `validate_catalog.py` passes on `valid.json` and on an entry without an icon, and still fails `http://` icons.
- [x] 1.2 Extend `check_sources.py` to fetch each `icon` and fail the entry unless the response is 2xx with an `image/*` content type, and to print a warning (not a failure) for entries without an icon. Verify on a one-entry catalog: a broken icon URL fails and names the icon, and an entry without an icon resolves with a warning.
- [x] 1.3 Add an `icon` URL to every entry whose project publishes an icon image: the project's own launcher icon as a PNG or WebP (raw GitHub URL on the default branch), an SVG where that's all there is, or the site's icon for `html` sources. Record entries left without an icon under this task. Verify that `validate_catalog.py` passes and that `check_sources.py` resolves all 11 sources, with every present icon checked.
  - 2026-12-11: 10 of 11 entries have an icon, and `check_sources.py` passes: 11/11 resolved, 1 without an icon.
    - 8 entries use launcher icons from the repo (`mipmap-xxxhdpi`: PNG, or WebP for both Harkinian ports).
    - Azahar uses `dist/azahar.png`, because its launcher icon is adaptive only.
    - PokeDaisy uses its site's `apple-touch-icon.png`.
    - FF7Recomp uses `docs/images/icon.svg`, its only icon.
    - RE2 Recomp has **no icon**: the repo has no image files, only Android vector drawables.

## 2. Dependencies

- [x] 2.1 Add to the version catalog and app: Coil 3 (`coil-compose`, `coil-network-okhttp`, `coil-svg`), the Markdown renderer (`multiplatform-markdown-renderer-m3`), and for tests Robolectric and `androidx.compose.ui:ui-test-junit4` (plus `ui-test-manifest` for debug). Use current stable versions checked on Maven Central and Google Maven. Verify that `./gradlew assembleDebug` succeeds and that an empty Robolectric Compose test runs in `testDebugUnitTest`. If Robolectric can't run, record why here and apply the fallback in design.md.

## 3. Browsing logic

- [x] 3.1 Implement `ui/browse/BrowseLogic.kt`: `filterApps` (category plus a multi-word query over name, description and tags, ignoring case and accents), `nextCategory`/`previousCategory` with wrap-around, and `resolveSelection`. Verify with unit tests: each category, multi-word AND, accent folding ("pokemon" finds "Pokémon"), tag matching, wrap-around both ways, and selection kept, moved or cleared.
- [x] 3.2 Implement `BrowseViewModel` (replacing `CatalogViewModel`): combine the repository state with category, query, search-open and selected id into `BrowseUiState`, and refresh the catalog once per launch. Verify with unit tests on a fake repository state: category and query changes update the visible apps and selection, and the loading and no-catalog states map correctly.

## 4. Browser UI

- [x] 4.1 Make `TwinstallApplication` the Coil `SingletonImageLoader.Factory`, sharing the OkHttp client. Add `AppIcon` (`AsyncImage` with the letter-tile placeholder and error fallback) and `AppCard` (icon, name, dual-screen badge, focus border, `BUTTON_A` handling). Verify with a Robolectric test: a card without an icon shows its letter, and a focused card is reported as focused.
- [x] 4.2 Add `AppDetailsPane` with all detail sections, the Markdown setup text, the source line, and the homepage button (`ACTION_VIEW`, with a message when no browser exists). Verify with a Robolectric test that an app's description, setup text, source and button are shown, and with unit tests for the source-line formatting (GitHub repo vs. website host).
- [x] 4.3 Add `BrowseScreen`: header (name, version, status line), category tabs, search field, grid, the two-pane (≥ 600 dp) and one-pane layouts, the root key handling (L1, R1, Y), layered `BackHandler`s, focus at launch and after filter changes, and the empty, no-results, loading and no-catalog states. Wire it into `MainActivity` and delete `HomeScreen`, keeping the version label and status-line functions and their tests. Verify with Robolectric tests:
  - First card focused at launch.
  - R1 and L1 change the tab, with wrap-around.
  - Y opens search, typing filters, and B closes it and refocuses the grid.
  - At 834×468 dp, moving focus changes the details.
  - At 400 dp, A opens the details page and B returns to the same card.
  - The full `./gradlew assembleDebug lint testDebugUnitTest` passes.

## 5. Devices

- [x] 5.1 Duo, with Wi-Fi on. Screenshot the top screen:
  - Two-pane layout with live icons (including FF7Recomp's SVG, and RE2 Recomp's letter tile).
  - Moving the D-pad updates the details.
  - Physical A enters the details, the D-pad scrolls them, and B returns to the same card.
  - L1 and R1 switch categories.
  - Y opens search, and typing with the on-screen keyboard filters.
  - B closes the search.
  - The homepage button opens the browser.
  - B from the grid exits.
  Record any issue and fix it before ticking.
  - 2026-12-11: passed on the Duo with a build pointed at this branch's catalog. Live icons load, including FF7Recomp's SVG, and RE2 Recomp shows its "R" tile. The details follow the D-pad. Injected gamepad events covered every step, and you confirmed the physical buttons (D-pad, A, B, L1, R1, Y, on-screen keyboard). Issues found on the device and fixed:
    - **No focus at launch.** Compose 1.13 makes `clickable` unfocusable in touch mode, so the launch focus request did nothing. Cards and the homepage button now set `focusProperties { canFocus = true }`, and focus requests retry per frame until the target is attached.
    - **Focus lost after closing search.** The grid kept its scroll anchored on a card that moved, so the first card wasn't composed. The target card is now scrolled into view before requesting focus.
    - **Gamepad B didn't close search** while the text field had focus, because it never fell back to Back. B is now mapped on the field, and a Robolectric test covers it.
    - **The details kept their scroll** when the selected app changed. The scroll state is now keyed per app.
    - **The optional badge was cut off** ("2nd screen optional"). It now reads "Opt. 2 screens".
    - **The homepage button had no visible focus.** It now gets a 3 dp focus border.
- [x] 5.2 API 29 emulator (portrait, no network): one-pane layout from the bundled catalog, letter placeholders shown for icons, A opens the details page and B returns. Take a screenshot.
  - 2026-12-11, `Pixel_4` (API 29, 1080×2280 portrait): the one-pane grid has 2 columns, the first card is focused at launch, A opens the full-screen details of GBADuo, and B returns with GBADuo focused. No crashes. The emulator turned out to be online this time: the status line read live, and icons loaded. So the placeholder was checked on RE2 Recomp's letter tile, and the bundled-catalog path is covered by `CatalogRepositoryTest` and Milestone 2's device check. Found and fixed: on narrow screens the header ran the version into the status line, so the status now gets its own line below 600 dp.

## 6. Docs

- [ ] 6.1 Update `README.md` (status line; "Adding an app": the `icon` is required and what makes a good icon URL) and `docs/PROJECT_PLAN.md` (the controller mapping table; the Milestone 4 note that `AppDetailsPane` moves to the bottom screen). Verify that the documented commands run and that `openspec validate --all` passes.

## Workflow follow-up

- Archive this change on the branch (`openspec-archive-change`) before merging. Mark Milestone 3 done in `docs/PROJECT_PLAN.md`, push, and mark the PR ready.
