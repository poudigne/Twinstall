## ADDED Requirements

### Requirement: Sort order
The grid SHALL follow the chosen sort in every tab and in search results: Catalog order (the default), A–Z by name (ignoring case and accents), Most downloaded, Most starred or Recently updated (newest latest release first), the last three from the catalog stats. Apps without the number a sort needs SHALL follow the others, in catalog order. The choice SHALL persist across restarts.

#### Scenario: Most downloaded
- **WHEN** the sort is Most downloaded and the stats give GBADuo 650 downloads and melonDS 9000
- **THEN** melonDS comes before GBADuo in the grid

#### Scenario: App without stats
- **WHEN** the sort is Most starred and PokeDaisy (an `html` source) has no stats
- **THEN** PokeDaisy comes after every app that has a star count

#### Scenario: Installed tab keeps updates first
- **WHEN** the sort is A–Z and the Installed tab shows Azahar (up to date) and GBADuo (with an update)
- **THEN** GBADuo comes first, and apps within each group are A–Z

#### Scenario: Remembered
- **WHEN** the user picks Most downloaded and restarts Twinstall
- **THEN** the grid is still sorted by most downloaded

### Requirement: Active sort in the header
When the sort isn't Catalog order, the header's catalog line SHALL end with the sort's name.

#### Scenario: Sorted header
- **WHEN** the sort is Most downloaded
- **THEN** the header reads like "67 apps · catalog of Dec 21, 2026 · Most downloaded"

### Requirement: Popularity in the details
When the stats have numbers for the shown app, the details SHALL show its downloads and stars under the release line, with downloads abbreviated ("12.3k downloads · 450 stars"). Without stats the line SHALL be absent.

#### Scenario: App with stats
- **WHEN** the details of an app with 12,345 downloads and 450 stars are shown
- **THEN** they show "12.3k downloads · 450 stars"

#### Scenario: App without stats
- **WHEN** the details of an app with no stats are shown
- **THEN** no popularity line or empty space appears
