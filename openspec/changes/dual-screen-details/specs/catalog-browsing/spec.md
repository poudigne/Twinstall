## MODIFIED Requirements

### Requirement: App details
The browser SHALL show the details of one app:
- icon and name
- category and dual-screen support in words
- description
- screenshots, when the catalog entry has them, as a strip paged one image at a time
- setup instructions rendered from Markdown
- tags
- the source it is installed from (the GitHub repository, or the website host)
- a button that opens the app's homepage in the browser

The details SHALL NOT offer downloads of ROMs, BIOS or game data.

#### Scenario: Setup instructions
- **WHEN** the details of an app that needs a user-supplied ROM are shown
- **THEN** its setup text is shown with Markdown formatting applied

#### Scenario: Open homepage
- **WHEN** the user activates the homepage button
- **THEN** the app's homepage opens in the device's browser

#### Scenario: Page through screenshots on one screen
- **WHEN** the details of an app with several screenshots are shown in a single-screen layout, the screenshot strip has focus, and the user presses D-pad right
- **THEN** the next screenshot is shown, with an indicator of its position

#### Scenario: App without screenshots
- **WHEN** an app's catalog entry has no screenshots
- **THEN** the details show no screenshot strip and no empty space for one

### Requirement: Two-pane layout on wide screens
When no second display is in use and the window is at least 600 dp wide, the browser SHALL show the grid and the details side by side. The details SHALL follow the focused card. A SHALL move focus into the details, and B SHALL return focus to the card it came from.

#### Scenario: Details follow focus
- **WHEN** the user moves the D-pad from one card to the next on a wide single screen
- **THEN** the details pane shows the newly focused app without any other button press

#### Scenario: Enter and leave details
- **WHEN** a card is focused and the user presses A, then B
- **THEN** focus moves into the details pane (where the D-pad scrolls and reaches the homepage button), then returns to the same card

### Requirement: One-pane layout on narrow screens
When no second display is in use and the window is narrower than 600 dp, the grid SHALL fill the screen. A SHALL open the focused app's details as a full-screen page, and B SHALL return to the grid with the same card focused.

#### Scenario: Open and close details on a phone
- **WHEN** the app runs on a portrait phone, a card is focused and the user presses A, then B
- **THEN** the full-screen details of that app open, then the grid returns with that card focused
