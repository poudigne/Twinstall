# catalog-browsing Specification

## Purpose

Defines how users browse the Twinstall catalog in the app: the app grid, categories, search and the details of each app, the layouts on wide and narrow screens, and the controller mapping that makes every part usable without touch.

## Requirements

### Requirement: App grid
The main screen SHALL show the apps of the current catalog as a grid of cards, in catalog order. Each card SHALL show the app's icon, its name, and a badge when the app supports a second screen (`native` or `optional`).

#### Scenario: Catalog loaded
- **WHEN** the app has a catalog with 11 apps and the "All" category is selected
- **THEN** the grid shows 11 cards in catalog order, each with icon and name

#### Scenario: Dual-screen badge
- **WHEN** an app's `dualScreen` is `native` or `optional`
- **THEN** its card shows a dual-screen badge that tells the two levels apart, and an app with `none` shows no badge

#### Scenario: Icon unavailable
- **WHEN** an app's icon is missing or fails to load
- **THEN** its card shows a placeholder with the first letter of the app's name, and the grid layout is unchanged

### Requirement: Categories
The browser SHALL offer the categories All, Games, Emulators, Apps and Tools as tabs, and SHALL show only the apps of the selected category. L1 and R1 SHALL select the previous and next category, wrapping around at the ends.

#### Scenario: Switch category with shoulder buttons
- **WHEN** "All" is selected and the user presses R1
- **THEN** "Games" is selected and the grid shows only apps whose category is `game`

#### Scenario: Wrap around
- **WHEN** "All" is selected and the user presses L1
- **THEN** "Tools" is selected

#### Scenario: Empty category
- **WHEN** the selected category has no apps
- **THEN** the grid area shows a message that the category is empty, and L1 and R1 still work

### Requirement: Search
Pressing Y SHALL open a search field. The grid SHALL show only apps of the selected category whose name, description or tags contain every word of the query, ignoring case and accents. B SHALL clear and close the search.

#### Scenario: Search by tag
- **WHEN** the user searches for "zelda" in "All"
- **THEN** only the apps tagged or described with "zelda" remain in the grid

#### Scenario: Search within a category
- **WHEN** "Emulators" is selected and the user searches for "ds"
- **THEN** only emulators matching "ds" remain

#### Scenario: No results
- **WHEN** no app matches the query
- **THEN** the grid area shows a "no results" message that repeats the query

#### Scenario: Close search
- **WHEN** the search field is open and the user presses B
- **THEN** the query is cleared, the field closes, and focus returns to the grid

### Requirement: App details
The browser SHALL show the details of one app:
- icon and name
- category and dual-screen support in words
- description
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

### Requirement: Two-pane layout on wide screens
When the window is at least 600 dp wide, the browser SHALL show the grid and the details side by side. The details SHALL follow the focused card. A SHALL move focus into the details, and B SHALL return focus to the card it came from.

#### Scenario: Details follow focus
- **WHEN** the user moves the D-pad from one card to the next on the Duo's top screen
- **THEN** the details pane shows the newly focused app without any other button press

#### Scenario: Enter and leave details
- **WHEN** a card is focused and the user presses A, then B
- **THEN** focus moves into the details pane (where the D-pad scrolls and reaches the homepage button), then returns to the same card

### Requirement: One-pane layout on narrow screens
When the window is narrower than 600 dp, the grid SHALL fill the screen. A SHALL open the focused app's details as a full-screen page, and B SHALL return to the grid with the same card focused.

#### Scenario: Open and close details on a phone
- **WHEN** the app runs on a portrait phone, a card is focused and the user presses A, then B
- **THEN** the full-screen details of that app open, then the grid returns with that card focused

### Requirement: Controller-only operation
Every part of the browser SHALL be usable with only the D-pad, A, B, L1, R1 and Y. Focus SHALL always be visible. Touch input SHALL also work: tapping a card selects it, and tapping a tab selects the category.

#### Scenario: Focus at launch
- **WHEN** the app launches with a catalog and the user has not touched the screen
- **THEN** the first card of the grid is focused and visibly highlighted

#### Scenario: Back from the grid exits
- **WHEN** the grid has focus, the search is closed and the user presses B
- **THEN** the app closes and returns to the launcher

### Requirement: Loading and empty catalog states
While no catalog is available yet, the browser SHALL show a loading indicator. If none can be loaded at all, the browser SHALL show a message explaining that no catalog is available and to check the connection.

#### Scenario: No catalog at all
- **WHEN** there is no saved copy, the bundled copy can't be read, and the network fails
- **THEN** the browser shows the "no catalog available" message instead of an empty grid
