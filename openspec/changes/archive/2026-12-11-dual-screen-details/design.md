# Design

## Context

Milestone 3 built the browser as one Compose tree in `MainActivity`. `BrowseScreen` picks a two-pane (≥ 600 dp) or one-pane layout, and `AppDetailsPane(app, onOpenUrl, modifier, firstFocus)` is a self-contained composable that owns its scroll state (keyed by app id). Gamepad keys arrive as key events on the focused window. B falls back to Back unless a text field consumes it.

Device facts, checked with `adb` before this proposal:
- **Top screen:** display 0, 1920×1080 at 369 dpi, about 834×468 dp.
- **Bottom screen:** display 2, "Built-in Screen#2", 1280×960 at 320 dpi, 640×480 dp. It has `FLAG_PRESENTATION` and `FLAG_TRUSTED` and is in display group 0.
- The Cocoon launcher keeps `ExternalDisplayActivity` running on display 2.
- The system's top-focused display is 0 while Twinstall is in the foreground, so keys go to Twinstall's top window.

Requirements are in `specs/dual-screen` and the `catalog-browsing` and `catalog-format` deltas.

## Goals / Non-Goals

**Goals:**
- Details on the bottom screen that follow grid focus with no lag, controllable entirely from the controller.
- Reuse `AppDetailsPane` instead of a second details UI.
- Correct handover: Twinstall never leaves stale content on the bottom screen.

**Non-Goals:**
- Moving the activity, or a second activity, onto display 2 (see Decisions).
- Handling non-presentation second screens (e.g. Activity Embedding on foldables). Those use the single-screen fallback.
- A setting to opt out of the second screen.

## Decisions

### Spike first, on the device
Task group 1 is a throwaway spike (a debug-only screen, not merged): a `Presentation` on display 2 hosting a `ComposeView` that shows a counter driven by key events from the top screen. It answers four questions before any real code:
1. Does the `Presentation` draw over Cocoon's `ExternalDisplayActivity`?
2. Do keys keep going to the top window while it's shown?
3. Does touch on display 2 reach the `Presentation`?
4. Does dismissing it in `onStop` restore Cocoon's screen?

If any answer is "no", stop and revise this design. The fallback is launching a second activity on display 2 with `ActivityOptions.setLaunchDisplayId`.

### `Presentation` rather than a second activity
- One activity, one `ViewModel`, one state: the bottom screen is just another view of `BrowseUiState`, with no cross-activity syncing.
- Presentations don't take key focus from the main window, which is exactly the controller model we want: keys stay on top.
- The system dismisses a presentation when its display is removed, which matches the live fallback.
- *Alternative:* `startActivity` on display 2 with `setLaunchDisplayId`. That would need state sharing across activities, it competes with Cocoon's activity in the task stack, and focus could jump to display 2. It is kept only as the spike's fallback.

### Detecting the second display
`dualscreen/PresentationDisplays.kt` provides `presentationDisplay(context): Flow<Display?>`, a `callbackFlow` over `DisplayManager.registerDisplayListener`. It emits `getDisplays(DISPLAY_CATEGORY_PRESENTATION).firstOrNull { it.displayId != DEFAULT_DISPLAY && it.isValid }` on start and on every add, remove or change. `MainActivity` collects it with `repeatOnLifecycle(STARTED)` into a `mutableStateOf<Display?>`. The same value drives both the `Presentation` and `BrowseScreen`'s layout, so the two never disagree.

### Hosting Compose on the second display
`DetailsPresentation(activity, display) : Presentation(activity, display)` sets a `ComposeView` as content. Its window gets **`FLAG_NOT_FOCUSABLE`**. The spike showed that without it, one tap on the bottom screen makes display 2 the top-focused display, and controller keys then go to the presentation instead of the grid. With the flag, touch still reaches the presentation and keys stay on the top screen. A `Presentation` has no view-tree owners of its own, so the `ComposeView` gets the activity's `LifecycleOwner`, `ViewModelStoreOwner` and `SavedStateRegistryOwner`, set with `setViewTreeLifecycleOwner` and friends, before `setContent`.
- `MainActivity` shows it in `onStart` (or when a display appears) and dismisses it in `onStop`, `onDestroy`, or when the display disappears.
- Its content is `SecondScreenDetails(state, detailsController, onOpenUrl)`, which reads the same `BrowseViewModel` state flow the top screen collects.
- It renders `AppDetailsPane` sized for 640×480 dp, with a larger screenshot strip, or a centered message for the loading, empty and no-catalog states.

### Details controls, modeless: `DetailsController`
`AppDetailsPane` takes hoisted state: `DetailsController.stateFor(app)` returns a `DetailsState` (scroll and screenshot pager, reset when the app changes). The browser owns one controller per place the details appear: `SecondScreen.details` for the bottom screen, and one for the single-screen pane or page. The state objects are plain Compose state, so the top composition's key and frame handlers drive whichever composition shows them. Both run on the main thread in one process.

There is **no details mode**. The controls act on the selected app's details from the top window, in every layout, and never move grid focus:
- **X** (`KEYCODE_BUTTON_X`): open the homepage.
- **L2 / R2** (`KEYCODE_BUTTON_L2/R2`): previous or next screenshot, `animateScrollToPage(±1)` within bounds.
- These are handled in `BrowseScreen`'s root `onPreviewKeyEvent` (with L1, R1 and Y) on key-up, swallowing both halves. X must always be consumed: the device check showed that Android turns an unhandled `BUTTON_X` into `KEYCODE_DEL`, which would delete text in the search field.
- **Right stick:** Compose receives no joystick events, so `MainActivity.dispatchGenericMotionEvent` reads `AXIS_RZ` (the Duo's right stick vertical axis, confirmed on the device: full -1..1) from `SOURCE_JOYSTICK` `ACTION_MOVE` events into a `RightStickState`. A dead zone of 0.2 applies, and the event is consumed only when it is a joystick move. `BrowseScreen` runs one `withFrameNanos` loop that, while the stick is outside the dead zone, scrolls the active `DetailsState.scroll` by `sign · v² · maxSpeed · dt` (maxSpeed ≈ 1.5 screen heights per second).
- **A** selects only, on the bottom screen and in the side pane: it is reserved for installing (Milestone 5). On narrow screens it still opens the full-screen page, where the D-pad scrolls (focusable sections) and the same controls apply.
- **B** has no special layer: it closes search or the page, and otherwise exits.

### Top screen with a second display
`BrowseScreen` gets `secondScreen: SecondScreen?`. When it is set, the content is the grid only, at full width: about 5 columns at 834 dp with `GridCells.Adaptive(132.dp)`. Every layout uses the same grid call site, so switching layouts keeps the grid and its focus. Programmatic focus also selects the card, so the details never disagree with focus.
- If a second display appears or disappears, `BrowseScreen` recomposes into the other layout, and focus returns to `lastFocusedId` through `awaitFocusCard`.

### Legends: button chips, one style
The hint sentence is gone. `ControlsLegend` renders `ButtonChip(glyph)` plus a short label for each control, always in the same style (`labelMedium`, onBackground at 70 %, outlined chip). It never changes appearance between states.
- **Header (grid):** L1/R1 Category · Y Search · A Details (narrow only) · B Exit.
- **`DetailsControlsFooter`** (pinned to the bottom of `AppDetailsPane`, outside the scrolling column, so it shows wherever the details are): R-stick Scroll · L2/R2 Screenshots (dimmed with fewer than 2) · X Homepage · B Back (page only).

### Screenshots
- **Catalog:** the existing optional `screenshots: [httpsUrl]` field, with no schema change. The rule is images the project publishes itself (README, `docs/` or release images, raw GitHub URLs), never images we host. Entries without published images keep none. `check_sources.py` checks each URL for 2xx and `image/*` with the same helper as icons.
- **UI:** `ScreenshotStrip(urls, pagerState, height)` is a `HorizontalPager` of `AsyncImage` (`ContentScale.Fit`) with a "2 / 5" indicator, right after the description, and absent when the list is empty. It is not focusable: it pages with L2/R2 or a swipe. It is about 220 dp tall on the bottom screen and about 160 dp in single-screen panes.
- Coil's disk cache makes them available offline after the first view.

### Tests
- **Unit:** `PresentationDisplays` selection logic (Robolectric `ShadowDisplayManager.addDisplay`), and the button mapping `detailsButtonAction(key)`.
- **Robolectric UI** (the top and bottom screens rendered together, sharing a `SecondScreen`):
  - X opens the homepage.
  - R2 then L2 page screenshots.
  - A right-stick value scrolls the details.
  - The card keeps focus throughout, A does nothing, and B exits directly.
  - The layout switch and the launch sequence keep the focused app.
  - Single screen: X, L2/R2 and the stick act on the side pane without moving focus. One-pane: A opens the page and R2 pages there.
- **Devices:** the Duo, with screenshots of both displays (`screencap -d`) at each step, including the physical right stick. The API 29 emulator covers one-pane and an overlay display (`settings put global overlay_display_devices`) for the live switch.

## Single screen and controller-only input

- Single screen: same controls as on the Duo. The side pane is driven without entering it, and narrow screens use the page. The live switch keeps the category, search and focused app.
- Controller-only: every details action has a dedicated button. Touch on the bottom screen is extra. Focus on the top screen is always visible, and the legends show every control in one consistent style.

## Risks / Trade-offs

- **[The right stick is taken by Retroid's virtual mouse]** → Checked on the device: `AXIS_RZ` reaches the activity (full range) while Twinstall is focused.
- **[Touching the bottom screen steals key focus]** → Confirmed by the spike. Fixed with `FLAG_NOT_FOCUSABLE` on the presentation window, and checked again in the device task.
- **[The Presentation doesn't draw over Cocoon]** → The spike confirmed it does. Fallback: a second activity on display 2 (see Decisions), with this design revised before implementation.
- **[Some other display counts as a presentation display]** (e.g. a cast or HDMI display on other devices) → Only `DISPLAY_CATEGORY_PRESENTATION` displays other than the default are used. Behavior on non-Duo hardware is best-effort and falls back to one screen.
- **[Screenshot URLs move upstream]** → `check_sources.py` fails the entry. In the app, a failed image shows a neutral placeholder in its page.
- **[Bottom-screen state outlives the app selection]** → `DetailsController` resets scroll and page whenever `appId` changes.
- **[Large screenshots cost memory]** → Coil downsamples to the composable's size, and the pager only composes the adjacent pages.

## Migration Plan

There is no persisted state. Users on a single screen see only the new screenshot strip. Rollback means reverting the PR, after which the bottom screen goes back to the system launcher.
