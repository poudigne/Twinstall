# dual-screen Specification

## Purpose

Defines how Twinstall uses a second display, such as the Retroid Pocket Duo's bottom screen: the focused app's details and screenshots appear there, the controller drives them from the top screen, and the app hands the screen back and falls back to one screen when the second display is gone.

## Requirements

### Requirement: Details on the second display
When the device has a presentation display (a secondary display that apps may draw on, like the Duo's bottom screen) and the catalog has apps, Twinstall SHALL show the details of the app focused in the grid on that display. While it does, the top screen SHALL show the grid at full width, with no details pane.

#### Scenario: Launch on the Duo
- **WHEN** Twinstall launches on the Retroid Pocket Duo with a catalog
- **THEN** the top screen shows the full-width grid with the first card focused, and the bottom screen shows that app's details

#### Scenario: Details follow focus
- **WHEN** the user moves grid focus with the D-pad
- **THEN** the bottom screen shows the newly focused app's details, scrolled to the top, without any other button press

#### Scenario: Nothing to show
- **WHEN** the catalog is loading, unavailable, or the current category or search has no apps
- **THEN** the bottom screen shows a short message matching the top screen's state instead of details

### Requirement: Details controls
In every layout, the shown details SHALL be driven without any mode: the right stick's vertical axis scrolls them (faster with more tilt, past a dead zone), L2 and R2 page screenshots, and X opens the homepage. These controls SHALL NOT move grid focus. On wide layouts A SHALL run the focused app's primary action (install, update, open or cancel). A footer legend SHALL show the details controls.

#### Scenario: Scroll with the right stick
- **WHEN** an app's details are taller than the bottom screen and the user tilts the right stick down
- **THEN** the bottom screen scrolls down while the focused card on the top screen stays focused

#### Scenario: Page screenshots
- **WHEN** the focused app has several screenshots and the user presses R2, then L2
- **THEN** the details show the second screenshot, then the first again, and grid focus does not move

#### Scenario: Open homepage with X
- **WHEN** the user presses X
- **THEN** the focused app's homepage opens in the browser

#### Scenario: No mode to leave
- **WHEN** the grid has focus, the search is closed and the user presses B
- **THEN** the app exits, without any intermediate step

### Requirement: Touch on the second display
The second display's details SHALL respond to touch: vertical drags scroll, horizontal swipes on screenshots page through them, and the homepage button opens the homepage.

#### Scenario: Tap the homepage button on the bottom screen
- **WHEN** the user taps "Open homepage" on the bottom screen
- **THEN** the app's homepage opens in the browser

### Requirement: Second display lifecycle
Twinstall SHALL show its content on the second display only while its activity is started. When Twinstall goes to the background or exits, it SHALL remove that content so the display shows what the system put there before.

#### Scenario: Leave the app
- **WHEN** the user presses Home or exits Twinstall
- **THEN** the bottom screen no longer shows Twinstall's details

#### Scenario: Come back
- **WHEN** the user returns to Twinstall
- **THEN** the bottom screen shows the focused app's details again

### Requirement: Single-screen fallback
Without a presentation display, Twinstall SHALL use the single-screen layouts of the catalog browser. If a presentation display is added or removed while Twinstall runs, the layout SHALL switch accordingly without losing the selected category, search or focused app.

#### Scenario: Phone or emulator with one display
- **WHEN** Twinstall runs on a device with a single display
- **THEN** it uses the two-pane or one-pane layout of the catalog browser

#### Scenario: Second display removed while running
- **WHEN** the presentation display is removed while Twinstall shows details on it
- **THEN** the top screen switches to the single-screen layout with the same app focused

### Requirement: On-screen keyboard with the second display
While the search field has focus and the system shows its on-screen keyboard on the display that holds the details (as the Duo does on its bottom screen), the keyboard SHALL be visible above the details, and typing on it SHALL edit the search on the top screen. The details SHALL never take key focus: after a tap on the second display, the controller SHALL still drive the grid.

#### Scenario: Keyboard on the bottom screen
- **WHEN** the user presses Y on the Retroid Pocket Duo
- **THEN** the search field on the top screen has focus and the on-screen keyboard appears on the bottom screen, above the details

#### Scenario: Type on the bottom screen
- **WHEN** the search is open and the user types on the bottom-screen keyboard
- **THEN** the letters appear in the top screen's search field and the grid filters

#### Scenario: Tap does not steal the controller
- **WHEN** the search is closed and the user taps the bottom screen, then presses the D-pad
- **THEN** grid focus moves and the bottom screen shows the newly focused app's details
