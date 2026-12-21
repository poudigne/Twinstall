# app-install Specification

## Purpose

Defines how Twinstall installs and updates catalog apps: what the primary action is for each app, how downloads are queued and run in the background, how APKs are verified and handed to Android's installer, and how failures are reported.

## Requirements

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

### Requirement: A runs the primary action
On the Duo and on wide single screens, A SHALL run the focused app's primary action without moving focus. On narrow screens, A on a card SHALL open the details page, and A on the page SHALL run the primary action. The header legend SHALL show A with the current action's label.

#### Scenario: Install from the grid on the Duo
- **WHEN** a not-installed app is focused on the Duo and the user presses A
- **THEN** its download starts, the card shows progress, and focus stays on the card

### Requirement: Queued background downloads
Downloads SHALL run one at a time, in the order requested. Pressing A on more apps SHALL queue them. A download SHALL continue while Twinstall is in the background, with a progress notification. Pressing A on a queued or downloading app SHALL cancel it. The card and the details SHALL show queued, downloading (with percentage) and installing states.

#### Scenario: Queue two apps
- **WHEN** the user presses A on GBADuo, then on RetroDS while GBADuo downloads
- **THEN** RetroDS shows as queued and starts downloading after GBADuo's install step

#### Scenario: Leave during a download
- **WHEN** a download is running and the user presses Home
- **THEN** the download continues and a notification shows its progress

#### Scenario: Cancel
- **WHEN** an app is downloading and the user presses A on it
- **THEN** the download stops, its partial file is deleted, and its primary action returns to Install or Update

### Requirement: Verify before installing
Before installing, Twinstall SHALL check that the downloaded file's size matches the size the source reported, when one was reported, and that its SHA-256 matches the digest GitHub reports, when present. It SHALL check that the APK's package name matches the catalog's `packageName`. A failed check SHALL delete the file and report the failure instead of installing.

#### Scenario: Package name mismatch
- **WHEN** a downloaded APK's package name differs from the catalog entry's `packageName`
- **THEN** Twinstall does not install it and reports that the download is not the expected app

### Requirement: Install through Android's installer
Twinstall SHALL install the verified APK through Android's package installer, showing the system's install confirmation. When Twinstall may not install apps yet, it SHALL explain why and open the system setting where the user allows it, then continue the install once allowed. Updates of apps Twinstall itself installed MAY skip the confirmation where Android allows it.

#### Scenario: First install ever
- **WHEN** the user installs an app and Twinstall is not yet allowed to install unknown apps
- **THEN** Twinstall explains the permission and opens its "install unknown apps" setting, and after the user allows it and returns, the system install confirmation appears

#### Scenario: Install succeeds
- **WHEN** the user confirms the system install prompt
- **THEN** the app is installed, its primary action becomes Open, and the downloaded APK is deleted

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
