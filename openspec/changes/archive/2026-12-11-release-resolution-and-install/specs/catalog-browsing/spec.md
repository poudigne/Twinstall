## MODIFIED Requirements

### Requirement: Two-pane layout on wide screens
When no second display is in use and the window is at least 600 dp wide, the browser SHALL show the grid and the details side by side. The details SHALL follow the focused card and SHALL be driven by the details controls (right stick, L2/R2, X) while the card keeps focus. A SHALL run the focused app's primary action and SHALL NOT move focus into the details.

#### Scenario: Details follow focus
- **WHEN** the user moves the D-pad from one card to the next on a wide single screen
- **THEN** the details pane shows the newly focused app without any other button press

#### Scenario: Enter and leave details
- **WHEN** a card is focused and the user presses A, then B
- **THEN** A runs the app's primary action while focus stays on the card (the details are not entered), and B exits the app

#### Scenario: Drive the details without leaving the grid
- **WHEN** a card is focused and the user tilts the right stick down, presses R2, then presses X
- **THEN** the details pane scrolls, shows the next screenshot, and the homepage opens, while the card stays focused

### Requirement: Controller-only operation
Every part of the browser SHALL be usable with only the D-pad, A, B, X, Y, L1, R1, L2, R2 and the right stick. Focus SHALL always be visible. Controls SHALL be shown as legends of button chips in one style that does not change between states: grid controls in the header (including A with the focused app's primary action), details controls in the details footer. Touch input SHALL also work: tapping a card selects it, and tapping a tab selects the category.

#### Scenario: Focus at launch
- **WHEN** the app launches with a catalog and the user has not touched the screen
- **THEN** the first card of the grid is focused and visibly highlighted

#### Scenario: Back from the grid exits
- **WHEN** the grid has focus, the search is closed and the user presses B
- **THEN** the app closes and returns to the launcher

#### Scenario: Consistent legends
- **WHEN** the user moves between cards, opens search or changes category
- **THEN** the header and footer legends keep the same chip style, size and color

#### Scenario: Legend shows the primary action
- **WHEN** the focused app is not installed, then the user moves to an app that is up to date
- **THEN** the header legend shows "A Install", then "A Open"
