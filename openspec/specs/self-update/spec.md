# self-update Specification

## Purpose

Defines how Twinstall checks for and installs its own updates, from a source built into the app rather than the catalog, and how the user sees them.

## Requirements

### Requirement: Built-in release source
Twinstall SHALL look for its own updates in its GitHub Releases (`poudigne/Twinstall`, asset `twinstall-vX.Y.Z.apk`), a source built into the app. It SHALL NOT depend on the catalog, so a broken or missing catalog can't stop Twinstall from updating itself. Twinstall SHALL NOT appear among the catalog's apps, even if a catalog lists its package. It SHALL be checked at launch and by background checks, with the same resolver, cache and download queue as catalog apps.

#### Scenario: Catalog without Twinstall
- **WHEN** the catalog has no Twinstall entry and a newer Twinstall release is published
- **THEN** Twinstall still finds the update

#### Scenario: Old catalog listing Twinstall
- **WHEN** a saved catalog still lists Twinstall's package
- **THEN** no Twinstall card is shown in any tab

### Requirement: About
The Start menu SHALL hold About, after Settings. About SHALL show Twinstall's version and the status of its latest release: checking, up to date, a newer version available, no release published yet, couldn't check, or the download and install progress. It SHALL offer "Update to <version>" (focused first) when a newer release exists, "Cancel" while it downloads, and "Check for updates", which looks up the latest release again without the cache. B SHALL close it.

#### Scenario: Update from About
- **WHEN** Twinstall 1.0.0 runs, v1.0.1 is published, and the user presses Start, moves to About, presses A, then A on "Update to v1.0.1"
- **THEN** Twinstall downloads v1.0.1 and hands it to Android's installer, like a catalog app's update

#### Scenario: Up to date
- **WHEN** the running Twinstall is the latest release and the user opens About
- **THEN** it says "Up to date." and "Check for updates" is focused

#### Scenario: Before the first release
- **WHEN** no Twinstall release is published yet
- **THEN** About says "No release published yet."

### Requirement: Update indicator
When a newer Twinstall release is available, the Start legend SHALL read "Menu · Twinstall update" and the Start menu's About row SHALL read "About · update available".

#### Scenario: Update pending
- **WHEN** a newer Twinstall release is available
- **THEN** the header legend shows "Start Menu · Twinstall update", and pressing Start shows "About · update available"

### Requirement: Self-update notification
When a background check finds a newer Twinstall release, it SHALL be part of the update notification, like a catalog app. When Twinstall is the only update, tapping the notification SHALL open About instead of the Installed tab.

#### Scenario: Only Twinstall
- **WHEN** a background check finds only Twinstall v1.0.1
- **THEN** the notification lists "Twinstall v1.0.1" and tapping it opens About

### Requirement: Notice after a self-update
After Android replaces Twinstall with a new version, Twinstall SHALL post a notification naming the new version that opens Twinstall when tapped.

#### Scenario: Updated
- **WHEN** Twinstall has been updated to 1.0.1
- **THEN** a notification says "Twinstall updated to 1.0.1" and tapping it opens Twinstall
