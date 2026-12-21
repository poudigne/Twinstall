## MODIFIED Requirements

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
