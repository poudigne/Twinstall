## MODIFIED Requirements

### Requirement: Update notification
When a background check finds installed apps with updates the user was not yet notified about, Twinstall SHALL post one notification whose title counts every app that has an update and whose text lists only the releases not notified before, with their new versions. Tapping it SHALL open Twinstall on the Installed tab. Without the notification permission, nothing SHALL be posted, and the check SHALL still record what it found.

#### Scenario: New updates
- **WHEN** a background check finds that GBADuo has `v1.0.7` and RetroDS has `v1.2.1`, and neither was notified before
- **THEN** a notification says 2 updates are available and lists "GBADuo v1.0.7, RetroDS v1.2.1"

#### Scenario: One new among announced updates
- **WHEN** GBADuo `v1.0.7` was notified yesterday and is still pending, and today Brawl Recompiled `builder-v0.5.16` is found for the first time
- **THEN** the notification says 2 updates are available and lists only "Brawl Recompiled builder-v0.5.16"

#### Scenario: Open from the notification
- **WHEN** the user taps the update notification
- **THEN** Twinstall opens with the Installed tab selected

### Requirement: Notify each release once
Twinstall SHALL remember, per app, the latest release it notified about. A later check SHALL NOT notify again for the same release, and SHALL notify when a newer release appears. An app SHALL be forgotten only when that check found it updated, uninstalled, or up to date; an app whose latest release couldn't be looked up in that check SHALL keep its remembered release.

#### Scenario: Same release next day
- **WHEN** GBADuo `v1.0.7` was notified yesterday and is still the latest, not installed yet
- **THEN** today's check posts no notification for it

#### Scenario: Newer release
- **WHEN** GBADuo `v1.0.7` was notified and `v1.0.8` is now the latest
- **THEN** the next check notifies about GBADuo `v1.0.8`

#### Scenario: Lookup failed once
- **WHEN** GBADuo `v1.0.7` was notified, the next check couldn't look up GBADuo's releases, and the check after that finds `v1.0.7` again
- **THEN** no notification is posted for GBADuo
