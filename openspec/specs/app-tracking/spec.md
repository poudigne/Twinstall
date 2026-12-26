# app-tracking Specification

## Purpose

Defines how Twinstall remembers what it installed and decides whether an installed catalog app has an update: per release channel for its own installs, by lenient version comparison for apps installed elsewhere, and how updates are shown without focusing each card.

## Requirements

### Requirement: Tracked installs
When Twinstall installs an app, it SHALL record the app id, package name, channel, release tag, asset, publish date when known, and the version code Android reports after the install. Every app SHALL have a single channel, `stable`, until channels are exposed. A record SHALL be discarded when the app is uninstalled, or when the installed version code no longer matches the record (the app was replaced from another source).

#### Scenario: Record after install
- **WHEN** Twinstall installs GBADuo `v1.0.6` and Android reports success
- **THEN** a record says GBADuo was installed from channel `stable`, tag `v1.0.6`, with its asset and version code

#### Scenario: Replaced from another source
- **WHEN** a recorded app is later updated by another installer and its version code changes
- **THEN** Twinstall discards the record and treats the app as installed elsewhere

### Requirement: Updates within the installed channel
For an app with a valid record, Twinstall SHALL offer an update only when the newest release of the recorded channel is a different release (tag or asset) published later than the recorded one, or with an unknown date when the tag differs. It SHALL NOT compare version strings for such apps, and SHALL NOT offer releases from other channels.

#### Scenario: New stable release
- **WHEN** GBADuo `v1.0.6` was installed by Twinstall and the newest stable release is `v1.0.7`, published later
- **THEN** GBADuo has an update

#### Scenario: Same release despite a quirky version name
- **WHEN** Twinstall installed a release tagged `2127.1` whose APK reports version name `2127.1-vanilla`, and `2127.1` is still the newest release
- **THEN** the app has no update

#### Scenario: Older release published
- **WHEN** the recorded release is newer than every release in its channel (e.g. a release was withdrawn)
- **THEN** the app has no update

### Requirement: Lenient comparison for other installs
For an installed app without a valid record, Twinstall SHALL compare its version name (after the entry's `versionNamePattern`, when present) with the latest release of the default channel: prefix before the first digit dropped, numeric parts compared in order (missing parts are 0), prerelease markers ranked nightly < alpha < beta < rc < release, other suffixes ignored. An update SHALL be offered only when the latest version is greater.

#### Scenario: Quirky suffix from another installer
- **WHEN** Azahar installed by Obtainium reports `2127.1-vanilla` and the latest tag is `2127.1`
- **THEN** Azahar has no update

#### Scenario: Older version installed elsewhere
- **WHEN** an app installed elsewhere reports `1.0.5` and the latest tag is `v1.0.6`
- **THEN** the app has an update

#### Scenario: Prerelease ordering
- **WHEN** an app reports `0.1.5-beta13` and the latest tag is `android-0.1.5-beta14`
- **THEN** the app has an update, and `0.1.5-rc1` installed against `0.1.5-beta14` has none

#### Scenario: Nightly before its release
- **WHEN** an app reports `1.1.3-nightly.9` and the latest version is `1.1.3`
- **THEN** the app has an update, and `1.1.3-nightly.9` against `1.1.3-nightly.7` has none

### Requirement: Skip this version
From the More options menu, the user SHALL be able to skip an app's latest release. A skipped release SHALL not count as an update: no update mark, not in the Installed tab's count or its updates-first order, and A SHALL offer Open. A later release (any other tag) SHALL be offered again. The menu SHALL offer to undo the skip ("Offer <tag> again") while that release is the latest. Skips SHALL persist across restarts and SHALL be forgotten when the app is uninstalled.

#### Scenario: Skip a release
- **WHEN** GBADuo v1.0.5 is installed, v1.0.6 is out, and the user chooses "Skip v1.0.6"
- **THEN** GBADuo's card shows the installed mark instead of the update mark, the Installed tab's count drops by one, and A opens GBADuo

#### Scenario: Next release
- **WHEN** v1.0.6 was skipped and v1.0.7 is published
- **THEN** GBADuo shows the update mark again and A updates it to v1.0.7

#### Scenario: Undo
- **WHEN** v1.0.6 was skipped and the user chooses "Offer v1.0.6 again"
- **THEN** the update mark comes back and A updates

### Requirement: Installed apps are checked at launch
At launch and whenever Twinstall returns to the foreground, Twinstall SHALL look up the latest release of every installed catalog app, within the release cache's limits, so that update marks and the Installed tab are current without focusing each card. Apps that are not installed SHALL still be looked up only when needed.

#### Scenario: Update visible without focus
- **WHEN** Twinstall launches and an installed app that is not focused has an update
- **THEN** its card shows the update mark once its release is known

### Requirement: Update mark on cards
The card of an installed app that has an update SHALL show an update mark instead of the installed mark, in the same place and style family, visible without focus. Cards SHALL keep the same height.

#### Scenario: Update mark
- **WHEN** GBADuo `1.0.5` is installed, `v1.0.6` is the latest release, and focus is on another card
- **THEN** GBADuo's card shows the update mark and not the installed mark

### Requirement: Download page apps have no updates
An installed app with a `page` source SHALL never have an update: it SHALL NOT be looked up at launch or in background checks, SHALL show the installed marker and never the update mark, SHALL NOT count toward the Installed tab's update count, and SHALL NOT be announced in an update notification.

#### Scenario: Installed download page app at launch
- **WHEN** a `page` app is installed and Twinstall launches
- **THEN** its card shows the installed marker, it appears in the Installed tab, and the Installed tab's update count doesn't include it

#### Scenario: Background check
- **WHEN** the background check runs and a `page` app is installed
- **THEN** no update notification mentions it

### Requirement: Records survive restarts
Install records SHALL be kept across restarts of Twinstall. A record SHALL be discarded only after its package was checked and found uninstalled or with a different version code; a check that didn't look at the package SHALL keep its record. An install SHALL be recorded even if Twinstall's process ended while Android asked the user to confirm it.

#### Scenario: Record survives a restart
- **WHEN** Twinstall installed Balatro Dual Screen `v1.0` (which reports version name `0.1`), then Twinstall is closed and launched again
- **THEN** the record is still there, and Balatro Dual Screen has no update

#### Scenario: Uninstalled app
- **WHEN** a recorded app is uninstalled from Android's settings and the user returns to Twinstall
- **THEN** its record is discarded

#### Scenario: Closed during the install confirmation
- **WHEN** Twinstall's process ends while Android shows the install confirmation, and the user then confirms
- **THEN** the install is recorded when Android reports success

### Requirement: Latest release recognized by its hash
For an installed app without a valid record, when its latest release publishes a SHA-256 for its APK and it equals the SHA-256 of the installed APK, Twinstall SHALL record that release as if it had installed it (tag, asset, publish date, installed version code), before deciding whether the app has an update. Otherwise (different hash, unreadable APK, split APKs, no published SHA-256), no record SHALL be written and the lenient comparison SHALL apply.

#### Scenario: Latest release installed elsewhere, quirky version name
- **WHEN** Balatro Dual Screen was sideloaded from release `v1.0`, reports version name `0.1`, has no record, and `v1.0` is its latest release with a published SHA-256 equal to the installed APK's
- **THEN** Twinstall records `v1.0` for it, and it has no update

#### Scenario: Older release installed elsewhere
- **WHEN** GBADuo `1.0.7` was installed elsewhere and its latest release `v1.0.8` publishes a SHA-256 that differs from the installed APK's
- **THEN** no record is written, and GBADuo has an update

#### Scenario: Next release after recognition
- **WHEN** Balatro Dual Screen was recognized as `v1.0` and `v1.1` is published later
- **THEN** Balatro Dual Screen has an update

#### Scenario: No published hash
- **WHEN** PokeDaisy (an `html` source, no SHA-256) is installed without a record
- **THEN** no record is written and its version name is compared leniently

### Requirement: Installed APK hashed once per version
Twinstall SHALL hash an installed APK at most once per installed version (package, version code and last update time), and reuse that hash in later checks until the app is updated or reinstalled.

#### Scenario: Same version next check
- **WHEN** Minish Cap Dual Screen's APK was hashed and a later check runs with the same version installed
- **THEN** the APK is not read again

#### Scenario: App updated
- **WHEN** Minish Cap Dual Screen is updated to another version code
- **THEN** the next check hashes the new APK
