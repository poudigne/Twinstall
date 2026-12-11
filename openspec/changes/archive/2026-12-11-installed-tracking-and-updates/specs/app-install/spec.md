## MODIFIED Requirements

### Requirement: Installed state and primary action
For each catalog app, Twinstall SHALL read whether its `packageName` is installed and its version, and SHALL offer one primary action: Install (not installed), Update (installed and app-tracking finds an update), Open (installed without an update), or Cancel (queued or downloading). The state SHALL refresh when Twinstall returns to the foreground, after an install and after an uninstall.

#### Scenario: Not installed
- **WHEN** the focused app is not installed and its latest release is resolved
- **THEN** its primary action is Install

#### Scenario: Up to date
- **WHEN** PokeDaisy 1.7.0 is installed and the latest resolved version is `1.7.0`
- **THEN** its primary action is Open, and A launches PokeDaisy

#### Scenario: Older version installed
- **WHEN** GBADuo `1.0.5` is installed and the latest release is `v1.0.6`
- **THEN** its primary action is Update

#### Scenario: Quirky version name is up to date
- **WHEN** Azahar `2127.1-vanilla` is installed and the latest release is `2127.1`
- **THEN** its primary action is Open

### Requirement: Installed badge on cards
The card of every installed catalog app without an update SHALL show a discreet installed marker, visible without focusing the card, in the same style and place on every layout and in the same place as the update mark. Cards of apps that are not installed SHALL have no marker, and every card SHALL keep the same height either way.

#### Scenario: Installed apps are marked in the grid
- **WHEN** PokeDaisy is installed and melonDS is not, and the grid is shown with focus on another card
- **THEN** PokeDaisy's card shows the installed marker and melonDS's card does not

#### Scenario: Marker follows installs
- **WHEN** an app finishes installing
- **THEN** its card shows the installed marker without restarting Twinstall

### Requirement: Install failures are explained
When an install fails, Twinstall SHALL say why in plain words and keep the app's previous state:
- signature conflict with an already installed copy from another source (the user must uninstall it first, which the message SHALL point to: Select, then Uninstall)
- incompatible with this device
- not enough storage
- download failed or interrupted
- the user cancelled the confirmation

#### Scenario: Signature conflict
- **WHEN** an app installed from another source is updated and Android rejects the update because the signatures differ
- **THEN** Twinstall says that the installed copy comes from a different source and must be uninstalled first, and pressing Select opens the menu with Uninstall focused (even when other actions are listed above it)
