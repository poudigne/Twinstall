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
The browser SHALL offer the tabs All, Installed, Games, Mods, Emulators, Apps and Tools, and SHALL show only the apps of the selected tab. Installed SHALL list every installed catalog app, apps with an update first, and its label SHALL show how many have an update ("Installed · 2") when there are any. L1 and R1 SHALL select the previous and next category, wrapping around at the ends.

#### Scenario: Switch category with shoulder buttons
- **WHEN** "All" is selected and the user presses R1
- **THEN** "Installed" is selected and the grid shows only installed catalog apps

#### Scenario: Wrap around
- **WHEN** "All" is selected and the user presses L1
- **THEN** "Tools" is selected

#### Scenario: Empty category
- **WHEN** the selected category has no apps
- **THEN** the grid area shows a message that the category is empty, and L1 and R1 still work

#### Scenario: Installed tab
- **WHEN** GBADuo (with an update) and PokeDaisy (up to date) are installed and the user selects Installed
- **THEN** the grid shows GBADuo then PokeDaisy, and the tab reads "Installed · 1"

#### Scenario: Mods tab
- **WHEN** "Games" is selected and the user presses R1
- **THEN** "Mods" is selected and the grid shows only entries with category `mod`, such as Stardual Valley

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

### Requirement: One-pane layout on narrow screens
When no second display is in use and the window is narrower than 600 dp, the grid SHALL fill the screen. A SHALL open the focused app's details as a full-screen page, where the D-pad scrolls and the details controls also work, and B SHALL return to the grid with the same card focused.

#### Scenario: Open and close details on a phone
- **WHEN** the app runs on a portrait phone, a card is focused and the user presses A, then B
- **THEN** the full-screen details of that app open, then the grid returns with that card focused

### Requirement: Controller-only operation
Every part of the browser SHALL be usable with only the D-pad, A, B, X, Y, L1, R1, L2, R2, Select, Start and the right stick. Focus SHALL always be visible; the header legend SHALL show A with the focused app's primary action. Controls SHALL be shown as legends of button chips in one style that does not change between states: grid controls in the header, details controls in the details footer. Touch input SHALL also work: tapping a card selects it, and tapping a tab selects the category.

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

#### Scenario: Start opens the Twinstall menu
- **WHEN** the grid has focus and the user presses Start
- **THEN** the Twinstall menu opens, and the header legend shows "Start Menu"

### Requirement: Loading and empty catalog states
While no catalog is available yet, the browser SHALL show a loading indicator. If none can be loaded at all, the browser SHALL show a message explaining that no catalog is available and to check the connection.

#### Scenario: No catalog at all
- **WHEN** there is no saved copy, the bundled copy can't be read, and the network fails
- **THEN** the browser shows the "no catalog available" message instead of an empty grid

### Requirement: Platform and compatibility shown
Each card SHALL show the entry's compatibility as a small badge: "Playable", "Working" or "Untested", each with its own color. The details SHALL show the entry's platforms by their display names (e.g. "Game Boy Advance · Game Boy Color"), when it has any, and its compatibility: the status, "Tested with <testedVersion>" when set, and the note when set.

#### Scenario: Tested entry
- **WHEN** GBADuo is `playable`, tested with `v1.0.6`, with platforms `gba`, `gbc`, `gb`, and its card is focused
- **THEN** its card shows "Playable", and the details show "Game Boy Advance · Game Boy Color · Game Boy" and "Playable · Tested with v1.0.6"

#### Scenario: Untested entry
- **WHEN** an entry is `untested`
- **THEN** its card shows "Untested" and the details say it hasn't been tested on the Retroid Pocket Duo yet

### Requirement: Broken entries hidden
Entries whose compatibility is `broken` SHALL NOT appear in any tab, in search results, or in the Installed tab's count of updates, unless they are installed: an installed broken entry SHALL stay visible (with a "Broken" badge and its note in the details) so the user can still update or uninstall it.

#### Scenario: Broken entry not installed
- **WHEN** Brawl Recompiled is `broken` and not installed
- **THEN** it appears in no tab and no search result

#### Scenario: Broken entry installed
- **WHEN** Brawl Recompiled is `broken` and installed
- **THEN** it appears in All, Games and Installed with a "Broken" badge, and its details show the note
