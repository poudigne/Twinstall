## MODIFIED Requirements

### Requirement: App details
The browser SHALL show the details of one app: icon, name, category and dual-screen support, description, screenshots (when the entry has them, paged one at a time), setup instructions rendered from Markdown, tags, the source it is installed from, a homepage button, and a footer legend of the details controls.

The details SHALL NOT offer downloads of ROMs, BIOS or game data.

#### Scenario: Setup instructions
- **WHEN** the details of an app that needs a user-supplied ROM are shown
- **THEN** its setup text is shown with Markdown formatting applied

#### Scenario: Open homepage
- **WHEN** the user activates the homepage button
- **THEN** the app's homepage opens in the device's browser

#### Scenario: Page through screenshots on one screen
- **WHEN** the details of an app with several screenshots are shown in a single-screen layout and the user presses R2
- **THEN** the next screenshot is shown, with an indicator of its position

#### Scenario: App without screenshots
- **WHEN** an app's catalog entry has no screenshots
- **THEN** the details show no screenshot strip and no empty space for one

### Requirement: Two-pane layout on wide screens
When no second display is in use and the window is at least 600 dp wide, the browser SHALL show the grid and the details side by side. The details SHALL follow the focused card and SHALL be driven by the details controls (right stick, L2/R2, X) while the card keeps focus. A SHALL NOT move focus into the details.

#### Scenario: Details follow focus
- **WHEN** the user moves the D-pad from one card to the next on a wide single screen
- **THEN** the details pane shows the newly focused app without any other button press

#### Scenario: Enter and leave details
- **WHEN** a card is focused and the user presses A, then B
- **THEN** focus stays on the card after A (the details are not entered), and B exits the app

#### Scenario: Drive the details without leaving the grid
- **WHEN** a card is focused and the user tilts the right stick down, presses R2, then presses X
- **THEN** the details pane scrolls, shows the next screenshot, and the homepage opens, while the card stays focused

### Requirement: One-pane layout on narrow screens
When no second display is in use and the window is narrower than 600 dp, the grid SHALL fill the screen. A SHALL open the focused app's details as a full-screen page, where the D-pad scrolls and the details controls also work, and B SHALL return to the grid with the same card focused.

#### Scenario: Open and close details on a phone
- **WHEN** the app runs on a portrait phone, a card is focused and the user presses A, then B
- **THEN** the full-screen details of that app open, then the grid returns with that card focused

### Requirement: Controller-only operation
Every part of the browser SHALL be usable with only the D-pad, A, B, X, Y, L1, R1, L2, R2 and the right stick. Focus SHALL always be visible. Controls SHALL be shown as legends of button chips in one style that does not change between states: grid controls in the header, details controls in the details footer. Touch input SHALL also work: tapping a card selects it, and tapping a tab selects the category.

#### Scenario: Focus at launch
- **WHEN** the app launches with a catalog and the user has not touched the screen
- **THEN** the first card of the grid is focused and visibly highlighted

#### Scenario: Back from the grid exits
- **WHEN** the grid has focus, the search is closed and the user presses B
- **THEN** the app closes and returns to the launcher

#### Scenario: Consistent legends
- **WHEN** the user moves between cards, opens search or changes category
- **THEN** the header and footer legends keep the same chip style, size and color
