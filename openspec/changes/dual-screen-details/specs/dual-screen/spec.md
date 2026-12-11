# Spec Delta

## Purpose

Defines how Twinstall uses a second display, such as the Retroid Pocket Duo's bottom screen: the focused app's details and screenshots appear there, the controller drives them from the top screen, and the app hands the screen back and falls back to one screen when the second display is gone.

## ADDED Requirements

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

### Requirement: Details mode
With details on the second display, A SHALL enter details mode for the focused app. In details mode:
- D-pad up and down scroll the second display's details.
- D-pad left and right show the previous and next screenshot.
- A opens the app's homepage.
- B leaves details mode, keeping the same card focused.

The top screen SHALL show that details mode is on and which buttons apply. L1, R1 and Y SHALL leave details mode and do their usual action.

#### Scenario: Read long setup text with the controller
- **WHEN** an app's details are taller than the bottom screen and the user presses A, then D-pad down
- **THEN** the bottom screen scrolls down while the top screen keeps the card focused and shows the details-mode hint

#### Scenario: Leave details mode
- **WHEN** details mode is on and the user presses B
- **THEN** details mode ends, the same card is focused, and a second B exits the app

#### Scenario: Open homepage from details mode
- **WHEN** details mode is on and the user presses A
- **THEN** the app's homepage opens in the browser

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
