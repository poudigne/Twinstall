## MODIFIED Requirements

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

## ADDED Requirements

### Requirement: Check for updates feedback
While a check started with "Check for updates" runs, About SHALL say "Checking for updates…" and the button SHALL read "Checking…" and ignore presses, for at least a short, readable moment even when the answer is immediate. When the check ends, the status line SHALL end with the time it was checked ("Checked at <time>."), in the device's time format.

#### Scenario: Check when up to date
- **WHEN** Twinstall is up to date and the user presses A on "Check for updates"
- **THEN** About shows "Checking for updates…" and "Checking…", then "Up to date. Checked at <time>." and the button reads "Check for updates" again

#### Scenario: Check finds an update
- **WHEN** the user presses "Check for updates" and a newer release was published since the last lookup
- **THEN** after "Checking…", About shows the new version and offers "Update to <version>"
