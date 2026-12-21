## MODIFIED Requirements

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
