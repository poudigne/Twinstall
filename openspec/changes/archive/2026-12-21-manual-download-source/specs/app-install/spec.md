## ADDED Requirements

### Requirement: Download page action
For an app with a `page` source that is not installed, the primary action SHALL be "Get it on <host>" (the page URL's host without a leading `www.`), and running it SHALL open the page in the device's browser without downloading anything. The header legend SHALL label A "Get it". Once the app's `packageName` is installed, its primary action SHALL be Open, as for other installed apps.

#### Scenario: Get a download page app
- **WHEN** a `page` app hosted on `https://www.nexusmods.com/...` is focused on the Duo, not installed, and the user presses A
- **THEN** the page opens in the browser, the details' button reads "Get it on nexusmods.com", and no download starts

#### Scenario: Installed from the browser
- **WHEN** a `page` app has a `packageName`, and the user installed the APK they downloaded from the page and returns to Twinstall
- **THEN** the app's primary action is Open, and its card shows the installed marker

### Requirement: Link-only entries
A `page` entry without a `packageName` SHALL never be treated as installed: its primary action SHALL always be "Get it on <host>", its card SHALL show no installed marker, it SHALL NOT appear in the Installed tab, and Select SHALL open no menu for it.

#### Scenario: Mod entry
- **WHEN** Stardual Valley (a `mod` with a `page` source and no `packageName`) is focused and Stardew Valley is installed
- **THEN** A reads "Get it on nexusmods.com" and opens the page, the card has no installed marker, and Stardual Valley is not in the Installed tab
