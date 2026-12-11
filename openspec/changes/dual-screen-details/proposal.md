## Why

Twinstall exists for the Retroid Pocket Duo's two screens, but Milestone 3 only uses the top one: the details sit beside the grid and the bottom screen keeps showing the system launcher. This is **Milestone 4 (`dual-screen-details`)** in `docs/PROJECT_PLAN.md`. It covers browsing on top with the focused app's details on the bottom, plus screenshots, which only fit well once they have a screen of their own.

A device check before writing this proposal settled the milestone's main risk. The Duo exposes its bottom screen as a standard secondary display: display 2, "Built-in Screen#2", 1280×960 at 320 dpi (640×480 dp), flagged `FLAG_PRESENTATION` and trusted, in the same display group as the top screen. Android's `Presentation` API can therefore draw on it, and the app keeps one activity on the top screen.

## What Changes

- **Bottom-screen details.** When a presentation display is present, Twinstall shows the details of the focused app on it: the same details component as Milestone 3, laid out for 640×480 dp, plus screenshots. The bottom screen follows grid focus live. While Twinstall is in the foreground it covers the bottom screen's launcher, and it gives the screen back when Twinstall goes to the background or exits.
- **Top screen when the bottom screen is in use:** the grid spans the full width (no details pane), with a hint line for the controls.
- **Details mode (A).** Controller keys always reach the top screen's window, so details on the bottom screen are driven from there:
  - A enters details mode. The focused card stays highlighted and the top screen says that details mode is on.
  - D-pad up and down scroll the bottom screen's details.
  - D-pad left and right page through screenshots.
  - A opens the homepage.
  - B leaves details mode.

  L1, R1 and Y still work. Touch on the bottom screen also works (scrolling, swiping screenshots, tapping the button).
- **Screenshots.** Catalog entries get `screenshots` URLs where the project publishes images (README or docs images, release images). The field stays optional. The details show them as a paged strip: large on the bottom screen, smaller in the single-screen layouts, where D-pad left and right page through them when that section has focus. `check_sources.py` verifies that each screenshot URL serves an image.
- **Fallback.** With no presentation display, the Milestone 3 layouts are unchanged: two-pane from 600 dp, one-pane below. If the second display disappears or appears while Twinstall runs, the layout switches live without losing the selected app.

**Out of scope:** installing and versions (Milestone 5), using the bottom screen for anything but details, user settings (e.g. "don't use the second screen"), and devices whose second screen is not a presentation display. Those get the single-screen fallback.

## Capabilities

### New Capabilities
- `dual-screen`: using a second display for details, covering detection, the bottom-screen layout, details mode and its controls, lifecycle (showing, hiding, handing the screen back) and the live fallback.

### Modified Capabilities
- `catalog-browsing`: "Two-pane layout on wide screens" now applies only without a second display, and "App details" gains the screenshot strip.
- `catalog-format`: "Seed entries are live" now includes screenshot URLs, which must serve images.

## Impact

- App: a new `dualscreen/` package with presentation-display detection (a `DisplayManager` listener) and a `Presentation` hosting a `ComposeView` with the activity's lifecycle, view-model-store and saved-state owners.
  - `BrowseScreen` gets a "details on the second screen" mode and details-mode key handling.
  - `AppDetailsPane` gains screenshots and a hoistable scroll and page state, so the top screen can drive it.
  - `MainActivity` shows and dismisses the presentation with its lifecycle.
- Catalog: `screenshots` added to entries that publish images, and `check_sources.py` checks them.
- No new dependencies. The screenshot strip uses Compose foundation's `HorizontalPager`.
- Docs: `README.md` and `docs/PROJECT_PLAN.md` (controls table, the key risk resolved, Milestone 4 notes).
