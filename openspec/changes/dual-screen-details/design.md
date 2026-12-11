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

### Driving the bottom screen from the top: `DetailsController`
`AppDetailsPane` currently keeps its scroll state privately. It changes to accept hoisted state:
```kotlin
class DetailsController {            // one per screen hosting the pane
    var appId: String?               // which app the state belongs to; reset on change
    val scroll: ScrollState
    val screenshotPage: PagerState
}
```
The browser owns one `DetailsController` for the second screen. In details mode, `BrowseScreen`'s root key handler, which already handles L1, R1 and Y, also maps:
- D-pad up/down: `scroll.animateScrollBy(±step)`, where `step` is about 60% of the bottom screen's height in pixels.
- D-pad left/right: `screenshotPage.animateScrollToPage(±1)`.
- A: open the homepage.

B is handled by a `BackHandler(enabled = detailsMode)`, next to the existing layered handlers. The state objects are plain Compose state, so animating them from the top composition's coroutine scope drives the bottom composition directly. Both run on the main thread in the same process.

In details mode, grid focus stays on the card and its border stays visible, but the D-pad no longer moves it. The root `onPreviewKeyEvent` consumes those keys, so `selectedApp` cannot change while details mode is on.

### Top screen with a second display
`BrowseScreen` gets `detailsOnSecondScreen: Boolean`. When it's true, the content is the grid only, at full width: about 5 columns at 834 dp with `GridCells.Adaptive(132.dp)`. Below the header, the hint line changes from the regular controls to "A: details on the bottom screen", or in details mode to "Details mode · D-pad scroll / ◀▶ screenshots · A homepage · B back".
- The two-pane and one-pane paths, `detailsFocus` and their `BackHandler`s are only active when it's false.
- If a second display appears or disappears, the `Display?` state changes, `BrowseScreen` recomposes into the other layout, and focus goes back to `lastFocusedId` through the existing `awaitFocusCard`.

### Screenshots
- **Catalog:** the existing optional `screenshots: [httpsUrl]` field, with no schema change. The rule is images the project publishes itself (README, `docs/` or release images, raw GitHub URLs), never images we host. Entries without published images keep none. `check_sources.py` checks each URL for 2xx and `image/*` with the same helper as icons.
- **UI:** `ScreenshotStrip(urls, pagerState, height)` is a `HorizontalPager` of `AsyncImage` (`ContentScale.Fit`) with a page indicator ("2 / 5" plus dots). It sits right after the description in `AppDetailsPane`, and is absent when the list is empty.
  - Bottom screen: about 220 dp tall.
  - Single-screen panes: about 160 dp tall. There the strip is focusable (with a focus border), and D-pad left and right page through it through `onPreviewKeyEvent`, consuming the key only when another page exists so focus can still leave sideways.
- Coil's disk cache makes them available offline after the first view.

### Tests
- **Unit:** `PresentationDisplays` selection logic, given fake `Display` lists (Robolectric `ShadowDisplayManager.addDisplay`); details-mode key mapping as a pure function `detailsModeAction(key): DetailsAction?`.
- **Robolectric UI:**
  - With `detailsOnSecondScreen = true`: the grid has no details pane; A enters details mode (the hint changes); D-pad down changes the controller's scroll value; left/right change the page; B leaves details mode with the card still focused; L1 leaves details mode and switches category.
  - `ScreenshotStrip` pages with the D-pad in the single-screen pane.
  - With `false`: the existing two-pane and one-pane tests still pass.
- **Devices:** the Duo is the real test. Screenshots of both displays (`screencap -d`) at each step, plus Home and back to check the handover. On the API 29 emulator, the single-screen fallback is unchanged, and an emulator secondary display (Extended controls → Displays) exercises detection and the live switch.

## Single screen and controller-only input

- Single screen: the Milestone 3 layouts are unchanged apart from the screenshot strip. The live switch keeps the category, search and focused app.
- Controller-only: every bottom-screen action has a key in details mode, and touch on the bottom screen is extra. Focus on the top screen stays visible the whole time, and details mode is announced in the hint line.

## Risks / Trade-offs

- **[Touching the bottom screen steals key focus]** → Confirmed by the spike. Fixed with `FLAG_NOT_FOCUSABLE` on the presentation window, and checked again in the device task.
- **[The Presentation doesn't draw over Cocoon]** → The spike confirmed it does. Fallback: a second activity on display 2 (see Decisions), with this design revised before implementation.
- **[Some other display counts as a presentation display]** (e.g. a cast or HDMI display on other devices) → Only `DISPLAY_CATEGORY_PRESENTATION` displays other than the default are used. Behavior on non-Duo hardware is best-effort and falls back to one screen.
- **[Screenshot URLs move upstream]** → `check_sources.py` fails the entry. In the app, a failed image shows a neutral placeholder in its page.
- **[Bottom-screen state outlives the app selection]** → `DetailsController` resets scroll and page whenever `appId` changes.
- **[Large screenshots cost memory]** → Coil downsamples to the composable's size, and the pager only composes the adjacent pages.

## Migration Plan

There is no persisted state. Users on a single screen see only the new screenshot strip. Rollback means reverting the PR, after which the bottom screen goes back to the system launcher.
