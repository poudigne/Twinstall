# Tasks

## 1. On-device spike

- [x] 1.1 On a throwaway branch, build a debug-only spike: a `Presentation` on display 2 hosting a `ComposeView` (with the activity's view-tree owners) that shows a counter, which D-pad presses on the top screen change. On the Duo, answer the four questions in design.md: draws over Cocoon, keys stay on top, touch reaches the presentation, and dismissing it in `onStop` restores Cocoon's screen. Record the answers with screenshots of both displays under this task. If any answer is "no", stop and revise the design before group 2. The spike code is not merged.
  - 2026-12-11, Duo, spike branch `spike-presentation` (deleted afterwards):
    1. **Draws over Cocoon: yes.** Display 2 showed the spike over Cocoon's `ExternalDisplayActivity`.
    2. **Keys stay on top: yes, until the bottom screen is touched.** Three D-pad presses reached the top activity (the counter showed 3), with top-focused display 0. A tap on display 2 made it the top-focused display, after which D-pad presses no longer reached the activity.
    3. **Touch reaches the presentation: yes.** Two taps were counted. With `FLAG_NOT_FOCUSABLE` on the presentation window, taps still register, the focused display stays 0, and D-pad presses after the taps still reach the activity.
    4. **Dismiss in `onStop` restores Cocoon: yes**, after both Home and force-stop. Returning to the app shows the presentation again.
  - Design updated: the presentation window is `FLAG_NOT_FOCUSABLE` (design.md, "Hosting Compose on the second display").

## 2. Screenshots in the catalog

- [x] 2.1 Extend `check_sources.py` to check every `screenshots` URL (2xx, `image/*`) with the icon helper. Verify on a one-entry catalog that a broken screenshot URL fails and names the screenshot.
- [x] 2.2 Add `screenshots` to entries whose projects publish images (README, `docs/` or release images, raw GitHub URLs, about 3 to 5 each, preferring ones that show the second screen). Record which entries have none and why. Verify that `validate_catalog.py` passes and `check_sources.py` resolves all entries.
  - 2026-12-11: 22 screenshots across 6 entries, and `check_sources.py` passes (11/11, every screenshot serves an image).
    - PokeDaisy: 4 companion screens from pokedaisy.com.
    - GBADuo: 3 companion overviews from the author's `gba-duo-companions` repo.
    - RetroDS: 4 `docs/media` images, skipping the animated clips.
    - Duo Launcher: 4 English UI screenshots.
    - FF7Recomp: 3 dual-screen shots and the mod launcher.
    - melonDS: 3 `.github/images` screenshots.
    - **None** for RE2 Recomp and KH 358/2 Days (no images in their repos), Azahar (only an SVG logo) and both Harkinian ports (only title and "powered by" logos).

## 3. Shared details

- [x] 3.1 Add `DetailsController` (app id, `ScrollState`, `PagerState`, reset on app change), make `AppDetailsPane` accept it (defaulting to an internal one), and add `ScreenshotStrip` (pager, page indicator, focusable in single-screen panes with D-pad left and right). Verify with Robolectric tests: the strip is absent without screenshots, D-pad right pages in the single-screen pane, and the controller resets when the app changes. The existing details tests still pass.
  - Superseded in part by group 7: the screenshot strip is no longer focusable, and paging is L2/R2.

## 4. Second display

- [x] 4.1 Add `dualscreen/PresentationDisplays` (`Flow<Display?>` over `DisplayManager`) and the pure `detailsModeAction(key)` mapping. Verify with Robolectric tests using `ShadowDisplayManager.addDisplay` and `removeDisplay` (emits on add and remove, and ignores the default display), and with unit tests for the key mapping.
  - Superseded in part by group 7: `detailsModeAction` becomes `detailsButtonAction` (X, L2, R2).
- [x] 4.2 Add `DetailsPresentation` and `SecondScreenDetails` (details at 640×480 dp with a larger strip, and messages for loading, empty and no-catalog), and wire `MainActivity`: collect the display, then show and dismiss with the lifecycle and display changes. Verify with a Robolectric test that a presentation display shows the presentation with the focused app's name, and that removing it dismisses the presentation.
  - Verified differently than planned. Under Robolectric, a real `MainActivity` needs a display flagged as a presentation display (Robolectric doesn't flag added displays) and would run the live catalog fetch. So `SecondScreenTest` instead renders `BrowseScreen` and `SecondScreenDetails` side by side with a shared `SecondScreen`. It checks the second screen's content and messages, and that switching layouts keeps the focused app. Showing the presentation on a real display and dismissing it (on stop, and when the display is removed) is covered by the device checks in 5.1 and 5.2.
- [x] 4.3 Extend `BrowseScreen` with `detailsOnSecondScreen`: full-width grid, hint lines, details mode (A, D-pad up/down/left/right, A for homepage, B to leave, L1/R1/Y leave and act), and refocusing the last card on a layout switch. Verify with Robolectric tests for each details-mode key and for the switch between layouts, and that the full `./gradlew assembleDebug lint testDebugUnitTest` passes.
  - Superseded by group 7: details mode and the hint lines are removed.

## 5. Devices

- [x] 5.1 Duo, Wi-Fi on. Take screenshots of both displays (`screencap -d`) at each step:
  - Launch: full-width grid on top, the first app's details on the bottom.
  - The D-pad updates the bottom screen.
  - A then D-pad down scrolls the bottom screen. Left and right page through FF7Recomp's screenshots.
  - A opens the homepage.
  - B leaves details mode; B again exits and the bottom screen returns to Cocoon.
  - Home and back: Twinstall's bottom screen comes back.
  - Touch on the bottom screen scrolls and swipes.
  Ask the user to confirm the physical buttons. Record and fix issues before ticking.
  - 2026-12-11: passed with both displays captured at each step, and you confirmed it with the physical buttons and touch.
    - **Launch:** a 5-column full-width grid on top, the focused app's details on the bottom, and the second-screen hint.
    - **Details mode:** the green hint and bottom frame appear. D-pad right ×2 went to screenshot 3/4, and D-pad down scrolled to the setup text and the homepage button. A opened Chrome while grid focus stayed on FF7Recomp.
    - **Touch:** a swipe on the bottom screen scrolled it. The focused display stayed 0, and the D-pad still moved the grid.
    - **Exit:** B then B exited, and Cocoon came back on the bottom screen. Home and returning works too.
    - Fixed during the check:
      - **The bottom showed RE2 while the top focused PokeDaisy at launch.** The display arrives after the first frame, and the dual-screen grid was a separate call site, so it was rebuilt and focus passed through RE2. Now there is one grid at one position for every layout, and focusing a card in code also selects it. A regression test covers this.
      - **Coming back from the browser reset the bottom screen.** `SecondScreen` (scroll, screenshot, details mode) is now kept across stop and start for the same display.
- [x] 5.2 API 29 emulator: single-screen layouts with the screenshot strip. Then add a secondary display (Extended controls → Displays, or `adb emu` display commands) while Twinstall runs, and confirm the live switch both ways keeps the focused app. Take screenshots.
  - 2026-12-11, `Pixel_4` (API 29): passed, with no crashes.
    - **One screen:** in the details page, the screenshot strip takes focus with a border, and D-pad right paged Duo Launcher to 2/4.
    - **Adding a display:** with Duo Launcher focused, `settings put global overlay_display_devices 1280x960/320` added a presentation display while the app ran. The top switched to the full-width grid with the second-screen hint, and the overlay showed Duo Launcher's details.
    - **Removing it:** `settings delete global overlay_display_devices` switched back to the one-pane grid with Duo Launcher still focused.

## 6. Docs

- [x] 6.1 Update `README.md` (controls with details mode, screenshots rules for catalog entries) and `docs/PROJECT_PLAN.md` (key risk resolved with the display facts, the controller mapping with details mode, and `dualscreen/` in the package table). Verify that the documented commands run and that `openspec validate --all` passes.
  - Superseded by task 7.8: the docs describe details mode.

## 7. Modeless details controls (replaces details mode)

- [x] 7.1 Device check: does the Duo's right stick reach the app, or does Retroid's virtual mouse take it? Use a throwaway logging build (to a file, because this ROM drops app logcat output), with raw `getevent` on `/dev/input/event8` for comparison.
  - 2026-12-11: **it reaches the app.** `SOURCE_JOYSTICK` `ACTION_MOVE` events arrive with `AXIS_RZ` from -1.00 to 1.00 (right stick vertical) and `AXIS_Z` (horizontal). L2, R2 and X arrive as `KEYCODE_BUTTON_L2`, `KEYCODE_BUTTON_R2` and `KEYCODE_BUTTON_X`. An unhandled X falls back to `KEYCODE_DEL`, so the app must consume X. The spike branch was deleted.
- [x] 7.2 Input plumbing: `detailsButtonAction(key)` (X opens the homepage, L2/R2 page screenshots, pure), `RightStickState`, `MainActivity.dispatchGenericMotionEvent` (AXIS_RZ, 0.2 dead zone, consume joystick moves only), and the `BrowseScreen` frame loop scrolling the active details (quadratic curve). Verify with unit tests for the mapping and the curve, and with a Robolectric test where a stick value scrolls the details.
- [x] 7.3 Remove details mode: `SecondScreen.detailsMode`, its Back handler and the "leave mode" logic, the two-pane `detailsFocus`/`detailsHaveFocus` and their Back handler, and the hint strings. Route X, L2 and R2 to the selected app's details in every layout. A selects only on wide layouts and opens the page on narrow ones. Verify with updated Robolectric tests:
  - X opens the homepage, and R2 then L2 page screenshots, with the card keeping focus, in dual and two-pane layouts.
  - A does nothing on wide layouts, and B exits directly.
  - In one-pane, A opens the page, R2 pages and B returns.
- [x] 7.4 Details component: `AppDetailsPane(controller, pageMode)` is non-focusable except in page mode. Drop the focusable `ScreenshotStrip` paging. Add a pinned `DetailsControlsFooter` (R-stick Scroll · L2/R2 Screenshots, dimmed with fewer than 2 · X Homepage · B Back in page mode). Verify with a Robolectric test for the footer (dimmed screenshots chip) and that the existing details tests pass.
- [x] 7.5 Legends: `ControlsLegend` with `ButtonChip`s in one style replaces the header hint sentence (L1/R1 Category · Y Search · A Details on narrow screens only · B Exit). Remove the bottom screen's details-mode frame. Verify that `./gradlew assembleDebug lint testDebugUnitTest` passes.
  - 2026-12-11: 74 tests pass and lint is clean. Notes from implementation:
    - The joystick event is observed, not consumed. On the Duo the D-pad arrives as hat-axis joystick motion, which the system turns into D-pad keys only when nothing consumes it.
    - The scroll loop is keyed on a `derivedStateOf` "tilted" flag, so it only runs while the stick is tilted.
    - The Robolectric stick test calls `Snapshot.sendApplyNotifications()` after writing the stick value, because Robolectric's paused looper delays Compose's notification while the test clock is stepped by hand.
- [x] 7.6 Duo check, with both displays captured at each step:
  - The D-pad moves the grid and the bottom screen follows.
  - The physical right stick scrolls smoothly, in proportion to tilt.
  - R2 and L2 page FF7Recomp's screenshots.
  - X opens the homepage, and coming back keeps the position.
  - A does nothing.
  - B exits, and Cocoon returns.
  - The header and footer legends match in style.
  Ask the user to confirm with the physical controls.
  - 2026-12-11: passed. The header (L1/R1 Category · Y Search · B Exit) and the bottom screen's footer (RS Scroll · L2/R2 Screenshots · X Homepage) use the same chip style. Injected R2, R2, L2 landed on screenshot 2/4. A did nothing. X opened Chrome, and coming back kept 2/4. You confirmed it all with the physical controls, including smooth right-stick scrolling and B exiting straight away.
- [x] 7.7 API 29 emulator check:
  - One-pane: A opens the page, the D-pad scrolls, R2 pages, X opens the homepage, and B returns.
  - An overlay display added and removed still switches layouts and keeps focus.
  - 2026-12-11, `Pixel_4` (API 29): passed after fixing a crash.
    - **Crash:** adding an overlay display crashed Twinstall in `Presentation.show()` with `SecurityException: ... android.permission.WAKE_LOCK` (Android 10 window manager), 4 out of 4 times.
    - **Fix, two parts:** `useSecondDisplay` now catches a failing `show()` and falls back to one screen (checked: no crash, the app stays up), and the manifest declares `WAKE_LOCK` (install-time, no prompt), with which the overlay presentation works.
    - **One-pane:** A opened Duo Launcher's page, the D-pad reached the Setup section, R2 paged to 2/4, X opened Chrome, and B returned to the grid. On the page, the header now hides "A Details" and "B Exit", because the page footer shows "B Back".
    - **Overlay:** the bottom-screen details showed with the footer, R2 paged to 2/4 with focus kept, and removal switched back to one-pane with Duo Launcher focused.
- [ ] 7.8 Docs: the README controls (no details mode; X, L2/R2, right stick; A reserved for installing) and the `docs/PROJECT_PLAN.md` controller-mapping tables. Verify that `openspec validate --all` passes.

## Workflow follow-up

- Archive this change on the branch (`openspec-archive-change`) before merging, mark Milestone 4 done in `docs/PROJECT_PLAN.md`, push, and mark the PR ready.
