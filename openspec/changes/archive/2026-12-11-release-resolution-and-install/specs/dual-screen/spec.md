## MODIFIED Requirements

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
