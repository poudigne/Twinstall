## MODIFIED Requirements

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
