## ADDED Requirements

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
