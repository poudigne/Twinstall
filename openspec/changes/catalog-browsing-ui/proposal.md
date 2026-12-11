## Why

The app downloads and caches the catalog (Milestone 2) but only shows a count. This is **Milestone 3 (`catalog-browsing-ui`)** in `docs/PROJECT_PLAN.md`: users need to browse the 11 apps, filter them, search them and read each app's setup instructions, entirely with the controller. That is what makes Twinstall a catalog rather than a launch screen. It also lays the groundwork Milestone 4 needs to move the details to the Duo's bottom screen.

## What Changes

- **Catalog browser replaces the launch screen** as the app's main screen:
  - A **grid of app cards**: icon, name, and a dual-screen badge.
  - **Category tabs**: All, Games, Emulators, Apps, Tools. L1 and R1 switch tabs.
  - **Search**: Y opens a search field that filters by name, description and tags, combined with the selected category.
  - A **details pane** for the focused app: icon, name, category, dual-screen support, description, setup instructions rendered from Markdown, tags, where the app comes from (GitHub repo or website), and a button that opens the homepage.
  - A header with the app name, version, and the catalog status line from Milestone 2.
- **Layout**, all on one screen:
  - **Two-pane** when the window is at least 600 dp wide (the Duo's top screen is about 834 dp): grid on the left, details on the right. The details follow D-pad focus. A moves focus into the details, and B returns to the grid.
  - **One-pane** on narrower windows (phones in portrait): A opens a full-screen details page, and B returns to the same card.
- **Controller mapping:**
  - D-pad moves through the grid.
  - A goes into the details.
  - B backs out of the details or the search, and exits the app from the grid.
  - L1 and R1 switch category.
  - Y opens search.
  - Every screen works without touch, and touch still works.
- **Icons:** every catalog entry gets an `icon`, which becomes a **required** field. The app loads icons with an image loader that caches them on disk. A card whose icon is missing or fails to load shows a lettered placeholder. `check_sources.py` also checks that each icon URL serves an image.
- **Empty and edge states:** loading, no catalog at all, a category with no apps, and a search with no results.

**Out of scope:** using the bottom screen. That's **Milestone 4 (`dual-screen-details`)**, which moves the details pane to the second display. Also out: screenshots (they will be shown on the bottom screen in Milestone 4), versions, install buttons and release lookups (Milestone 5), installed status and update badges (Milestone 6), and sorting options.

## Capabilities

### New Capabilities
- `catalog-browsing`: browsing the catalog in the app, covering the grid, categories, search, details, layouts and controller mapping.

### Modified Capabilities
- `app-shell`: the main screen is now the catalog browser. "Home screen shows app name and version" and "Controller input works from launch" now describe the browser.
- `catalog-format`: `icon` becomes a required field, and the source check also verifies icons.
- `catalog-sync`: the catalog status is shown in the browser header instead of on the old home screen.

## Impact

- App: a new `ui/browse/` package (screen, state holder, filtering logic, cards, details pane). `HomeScreen` is removed and its version label and status line move into the header. `MainActivity` hosts the browser.
- New dependencies: Coil 3 (`coil-compose` and `coil-network-okhttp`, which reuses our OkHttp client) for icons, and a Compose Markdown renderer for `setup`. Both are added to the version catalog.
- Catalog: `icon` is added to all 11 entries, using each project's own launcher icon or site icon over HTTPS. Updates to `catalog/schema.json`, `validate_catalog.py` fixtures and `check_sources.py`.
- Docs: `README.md` (status, adding an icon) and `docs/PROJECT_PLAN.md` (controller mapping).
