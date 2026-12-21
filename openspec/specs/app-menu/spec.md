# app-menu Specification

## Purpose

Defines the "More options" menu opened with Select for the focused app, which holds actions beyond the primary action: opening without updating, skipping a release, and uninstalling.

## Requirements

### Requirement: More options menu
Select SHALL open a menu of extra actions for the focused (or shown) app, in every layout. The menu SHALL be operated with the D-pad and A, and B SHALL close it without doing anything. When the focused app has no extra action, Select SHALL do nothing and the legend SHALL show Select dimmed. The header legend SHALL show "Select More".

#### Scenario: Open and close
- **WHEN** an installed app is focused and the user presses Select, then B
- **THEN** the menu opens with its first action focused, then closes, and focus is back on the same card

#### Scenario: Nothing to offer
- **WHEN** the focused app is not installed and the user presses Select
- **THEN** no menu opens

### Requirement: Menu actions and order
The menu SHALL list, in this order: "Open without updating" and "Skip <tag>" when the app has an update; "Offer <tag> again" when the user skipped the latest release; "Open download page" for an installed app with a `page` source; and "Uninstall" for every installed app. The first row SHALL be focused when the menu opens, except after a signature-conflict failure, when Uninstall SHALL be focused.

#### Scenario: App with an update
- **WHEN** GBADuo v1.0.5 is installed, v1.0.6 is out, and the user presses Select
- **THEN** the menu lists "Open without updating", "Skip v1.0.6" and "Uninstall", with the first focused

#### Scenario: Up-to-date app
- **WHEN** an installed app with a `github` or `html` source has no update and the user presses Select
- **THEN** the menu lists only "Uninstall"

#### Scenario: Installed download page app
- **WHEN** an installed app with a `page` source is focused and the user presses Select
- **THEN** the menu lists "Open download page" and "Uninstall", with the first focused, and choosing "Open download page" opens the page in the browser

### Requirement: Open without updating
When an installed app has an update, A SHALL keep updating it, and the menu SHALL offer "Open without updating", which launches the installed copy as it is.

#### Scenario: Launch an outdated app
- **WHEN** GBADuo has an update and the user presses Select, then A on "Open without updating"
- **THEN** GBADuo starts, and nothing is downloaded or installed

### Requirement: Uninstall
For an installed app, the menu SHALL offer Uninstall. Choosing it SHALL ask Android to uninstall the app, which shows its own confirmation. After the uninstall, the app's card, the Installed tab and its primary action SHALL update, and its tracking record SHALL be removed. If the user declines Android's confirmation, nothing SHALL change.

#### Scenario: Uninstall with the controller
- **WHEN** GBADuo is installed and focused, and the user presses Select, A on Uninstall, then confirms Android's prompt
- **THEN** GBADuo is uninstalled, its card loses the installed mark, and its primary action becomes Install

#### Scenario: No mis-press uninstall
- **WHEN** the user presses Select by mistake
- **THEN** nothing is uninstalled until they choose Uninstall and confirm Android's prompt

#### Scenario: After a signature conflict
- **WHEN** an update failed because the installed copy has a different signature, and the user presses Select
- **THEN** the menu opens with Uninstall focused
