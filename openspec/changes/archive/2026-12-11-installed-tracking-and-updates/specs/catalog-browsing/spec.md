## MODIFIED Requirements

### Requirement: Categories
The browser SHALL offer the tabs All, Installed, Games, Emulators, Apps and Tools, and SHALL show only the apps of the selected tab. Installed SHALL list every installed catalog app, apps with an update first, and its label SHALL show how many have an update ("Installed · 2") when there are any. L1 and R1 SHALL select the previous and next category, wrapping around at the ends.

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

### Requirement: Controller-only operation
Every part of the browser SHALL be usable with only the D-pad, A, B, X, Y, L1, R1, L2, R2, Select and the right stick. Focus SHALL always be visible; the header legend SHALL show A with the focused app's primary action. Controls SHALL be shown as legends of button chips in one style that does not change between states: grid controls in the header, details controls in the details footer. Touch input SHALL also work: tapping a card selects it, and tapping a tab selects the category.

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
