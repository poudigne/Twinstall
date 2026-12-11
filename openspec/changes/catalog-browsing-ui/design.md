# Design

## Context

The app has one Compose screen (`ui/home/HomeScreen`): name, version, catalog status line and a placeholder button. `CatalogRepository` exposes `StateFlow<CatalogState>` through `CatalogViewModel`. There is no navigation library, image loading or Markdown rendering yet.

The target is the Duo's top screen: 1920×1080 at density 369, about 834×468 dp in landscape. Phones in portrait are around 400 dp wide. Physical controls arrive as gamepad key events. B already falls back to Back (confirmed in Milestone 1). Requirements are in `specs/catalog-browsing` and the modified `app-shell`, `catalog-format` and `catalog-sync` deltas.

## Goals / Non-Goals

**Goals:**
- One browser screen with predictable, always-visible focus that works with the controller alone.
- A layout split (grid plus details pane) where Milestone 4 can move the details pane to the bottom screen without rewriting it.
- Browsing logic (filtering, category cycling, selection) in plain Kotlin, unit-tested without a device.

**Non-Goals:**
- Second display (Milestone 4), screenshots, sorting, favorites, and install or version UI (Milestones 5 and 6).
- A navigation library. The only "navigation" is the one-pane details page, which is UI state plus `BackHandler`.

## Decisions

### State: `BrowseViewModel` and pure filtering
`BrowseViewModel` combines the repository's `CatalogState` with UI state: selected category, query, whether search is open, and the selected app id. It exposes one `BrowseUiState`. The rules live in pure functions in `ui/browse/BrowseLogic.kt`:
- `filterApps(apps, category, query)`: the category filter, then the query split into words. Each word must appear in the name, description or tags, after lowercasing and stripping accents with `java.text.Normalizer` (NFD, then remove combining marks).
- `nextCategory` / `previousCategory`: wrap around.
- `resolveSelection(previousId, visibleApps)`: keep the selection if the app is still visible, otherwise take the first visible app.

This replaces `CatalogViewModel`. The status-line mapping (`catalogStatusLine`) moves unchanged into the header.

### Layout: one screen, width-driven
`BrowseScreen` uses `BoxWithConstraints`:
- **≥ 600 dp, two-pane:** the header and tabs span the top. Below them, the grid sits on the left (weight about 0.58) and `AppDetailsPane` on the right (about 0.42). The details show the **selected** app, and selection follows grid focus (`onFocusChanged` sets the selected id), so moving the D-pad updates the details live.
- **< 600 dp, one-pane:** the grid fills the screen. A sets `detailsOpen = true`, which shows `AppDetailsPane` full screen, and a `BackHandler` closes it.

`AppDetailsPane(app, modifier)` is a standalone composable with no knowledge of its container. Milestone 4 renders the same composable in a `Presentation` on the bottom display.
- *Alternative:* Navigation Compose with a details route. Rejected because one optional page doesn't need routing, and a two-pane layout fits poorly with route-based navigation.

### Grid and focus
- `LazyVerticalGrid(GridCells.Adaptive(132.dp))`, keyed by app id. That gives about 3 columns in the Duo's left pane and 3 on a phone.
- Each card is focusable and clickable, with a 3 dp `secondary` border when focused (the same focus style as Milestone 1). Each card has a `FocusRequester` from a map keyed by id, so focus can be restored: after closing the details or search, and after a category change (first card).
- At launch, the first card requests focus once the catalog is loaded. With no apps, the tab row takes focus instead.
- **A:** Compose `clickable` handles `DPAD_CENTER` and `ENTER`. `KEYCODE_BUTTON_A` is mapped explicitly with `onKeyEvent` on the card, because whether a gamepad A reaches `clickable` varies by device. The on-device check confirms it.

### Controller mapping
A root `onPreviewKeyEvent` on `BrowseScreen` handles screen-wide buttons on key-up, so held buttons don't repeat:
- `BUTTON_L1` / `BUTTON_R1`: previous or next category.
- `BUTTON_Y`: open search and focus its text field.

B is never intercepted at the root. It arrives as Back, and `BackHandler`s are layered: search open, then details focused (two-pane), then details page open (one-pane). With none of them active, Back reaches the system and the activity finishes, which is the existing "B exits" behavior.

### Details pane
A vertical `Column` in a `verticalScroll`. Its sections are: header (icon, name, category, dual-screen text), description, "Setup" (Markdown), tags, "Source" ("GitHub · owner/repo" or the URL host for `html` sources), and an "Open homepage" button. In two-pane mode, A on a card moves focus to the pane's first focusable element. D-pad up and down then scroll: the text blocks are focusable with no visible action, and Compose's `bringIntoView` on focus scrolls them. The homepage button is the last stop.

The homepage opens with `Intent.ACTION_VIEW`. An `ActivityNotFoundException` shows a short message instead of crashing.

### Search
The header holds a `TextField` that is hidden until Y is pressed. Typing filters live. IME "Done" or D-pad down moves focus to the grid and keeps the query. B (Back) clears the query, closes the field and refocuses the grid. The Duo's on-screen keyboard is the system IME, so nothing custom is needed.

### Icons: Coil 3 with our OkHttp client
`TwinstallApplication` implements `SingletonImageLoader.Factory`. It builds an `ImageLoader` with `OkHttpNetworkFetcherFactory(callFactory = { httpClient })`, `SvgDecoder.Factory()` (from `coil-svg`, for projects that only publish an SVG icon) and the default memory and disk caches, so icons are cached on disk and work offline after the first load. Cards use `AsyncImage`. While loading, or on error, the card shows a tinted tile with the first letter of the app name.
- *Alternative:* Glide or a hand-written loader. Rejected because Coil is Compose-first, and its OkHttp integration reuses our client.

**Catalog icon URLs:** each entry points to the project's own launcher icon as a PNG or WebP. That is usually `https://raw.githubusercontent.com/<repo>/<default-branch>/<path>/mipmap-xxxhdpi/ic_launcher.png`, or the site's icon for `html` sources. If a project only ships an SVG, link the SVG. If it ships no image at all (only Android vector drawables, like RE2 Recomp), the entry has no `icon` and shows the letter tile. We don't host icons ourselves. The URL's branch or path may change upstream, and the source check catches that.

### Markdown
`setup` is rendered with `com.mikepenz:multiplatform-markdown-renderer-m3` (Material 3 styling, Compose-native). We confirm its current stable version and API when adding it. Links inside setup text open in the browser through the same intent path.
- *Alternative:* a hand-written renderer for paragraphs, bold and links. Rejected because setup text will grow (lists, code for file names), and maintaining a parser isn't worth it.

### Tests
- **Unit (JVM):** `BrowseLogic` filtering (category, multi-word, accents, tags), category wrap-around, and selection resolution.
- **Compose UI tests on the JVM with Robolectric:** the version catalog gets Robolectric and `ui-test-junit4`, and they run in `testDebugUnitTest`, so CI covers them. They check: first card focused at launch; R1/L1 change the tab; Y opens search and typing filters; B closes search; two-pane at 834×468 dp shows the details of the focused card; one-pane at 400 dp opens and closes the details page.
- **Devices:** screenshots of the Duo's top screen (two-pane, live icons). The API 29 emulator for one-pane. It has no network there, so it also exercises the bundled catalog and the icon placeholders.

## Single screen and controller-only input

- The whole milestone is single-screen by design. On the Duo, the bottom screen keeps showing its launcher until Milestone 4.
- Every action has a controller path (see "Controller mapping"). Touch is supported (tap a card, tap a tab, tap into search) but never required.

## Risks / Trade-offs

- **[Gamepad A doesn't trigger `clickable` on the Duo]** → Explicit `BUTTON_A` handling on cards and the details button, checked on the device.
- **[Focus is lost when the grid's contents change (category switch, search)]** → After each filter change, focus moves to the first visible card through its `FocusRequester`. The Robolectric tests cover it.
- **[Upstream icon URLs move]** → `check_sources.py` verifies icons, and cards fall back to the letter tile.
- **[Robolectric and Compose version friction]** → If Robolectric can't run with the current SDK or Compose versions, fall back to unit-testing the state holder and checking key handling on the device. That fallback would be recorded in the tasks.
- **[A third-party Markdown library]** → It is isolated in one composable (`SetupText`), so it is easy to swap.

## Migration Plan

`HomeScreen`, `CatalogStatusLine` wiring and `CatalogViewModel` are replaced. The status-line function and its tests are kept and moved. There is no persisted UI state. Rollback means reverting the PR.
