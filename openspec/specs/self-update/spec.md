# self-update Specification

## Purpose

Defines how Twinstall checks for and installs its own updates, from a source built into the app rather than the catalog, and how the user sees them.

## Requirements

### Requirement: Built-in release source
Twinstall SHALL look for its own updates in its GitHub Releases (`poudigne/Twinstall`), a source built into the app, following its update channel. It SHALL NOT depend on the catalog, so a broken or missing catalog can't stop Twinstall from updating itself. Twinstall SHALL NOT appear among the catalog's apps, even if a catalog lists its package. It SHALL be checked at launch and by background checks, with the same resolver, cache and download queue as catalog apps.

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

### Requirement: Check for updates feedback
While a check started with "Check for updates" runs, About SHALL say "Checking for updates…" and the button SHALL read "Checking…" and ignore presses, for at least a short, readable moment even when the answer is immediate. When the check ends, the status line SHALL end with the time it was checked ("Checked at <time>."), in the device's time format.

#### Scenario: Check when up to date
- **WHEN** Twinstall is up to date and the user presses A on "Check for updates"
- **THEN** About shows "Checking for updates…" and "Checking…", then "Up to date. Checked at <time>." and the button reads "Check for updates" again

#### Scenario: Check finds an update
- **WHEN** the user presses "Check for updates" and a newer release was published since the last lookup
- **THEN** after "Checking…", About shows the new version and offers "Update to <version>"

### Requirement: Releases per channel
On the Stable channel Twinstall SHALL consider only releases with asset `twinstall-vX.Y.Z.apk`. On the Nightly channel it SHALL also consider the `nightly` pre-release (asset `twinstall-X.Y.Z-nightly.N.apk`) and offer the newer of both. A release's version SHALL be read from its asset name.

#### Scenario: Stable ignores nightlies
- **WHEN** Twinstall 1.1.2 is on the Stable channel and nightly `1.1.3-nightly.4` is published
- **THEN** About says "Up to date."

#### Scenario: Nightly offered
- **WHEN** Twinstall 1.1.2 is on the Nightly channel and nightly `1.1.3-nightly.4` is published
- **THEN** About offers "Update to 1.1.3-nightly.4"

#### Scenario: Stable release reaches a nightly user
- **WHEN** Twinstall `1.1.3-nightly.9` is on the Nightly channel and release v1.1.3 is published after it
- **THEN** About offers "Update to v1.1.3"

### Requirement: Update channel
The user SHALL choose Twinstall's update channel, Stable (default) or Nightly, in Settings. Changing it SHALL look up Twinstall's latest release again at once. On Stable while running a nightly, Twinstall SHALL NOT offer an older release (Android can't downgrade), and About SHALL say it stays on this nightly until a newer stable release is out.

#### Scenario: Switch to Nightly
- **WHEN** the user sets the channel to Nightly while a nightly newer than the running release exists
- **THEN** the Start legend shows "Twinstall update" without restarting, and About offers the nightly

#### Scenario: Back to Stable on a nightly
- **WHEN** Twinstall `1.1.3-nightly.4` runs, the user sets the channel to Stable, and the latest release is v1.1.2
- **THEN** no update is offered, and About says Twinstall stays on this nightly until a newer stable release

### Requirement: Update mark in the header
When a newer Twinstall release is available (the same condition as "Update indicator"), the browser header SHALL show an update mark right after the version, in the same style as the update mark on catalog cards, with the accessible description "Update available". The mark SHALL NOT take focus. Otherwise the header SHALL show the version without the mark.

#### Scenario: Update pending
- **WHEN** a newer Twinstall release is available
- **THEN** the header shows the update mark beside "Version X.Y.Z", and the Start legend still reads "Menu · Twinstall update"

#### Scenario: Up to date
- **WHEN** Twinstall's version is the latest release, or the lookup failed
- **THEN** the header shows "Version X.Y.Z" with no update mark

#### Scenario: Update downloading
- **WHEN** the user starts the update from About and it is downloading
- **THEN** the header no longer shows the update mark

#### Scenario: Nightly build on the Stable channel
- **WHEN** a nightly build runs on the Stable channel and no newer release exists
- **THEN** the header shows no update mark
