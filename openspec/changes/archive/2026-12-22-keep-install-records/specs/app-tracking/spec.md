## ADDED Requirements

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
