# app-settings Specification

## Purpose

Defines the Twinstall menu opened with Start and the Settings it leads to: the update check interval, the GitHub token and notifications, all usable with the controller.

## Requirements

### Requirement: Twinstall menu
Start SHALL open a Twinstall menu from the browser in every layout, operated with the D-pad and A and closed with B. It SHALL offer Settings. The header legend SHALL show "Start Menu".

#### Scenario: Open settings with the controller
- **WHEN** the user presses Start, then A on Settings
- **THEN** the Settings screen opens with its first row focused

### Requirement: Settings
Settings SHALL list, as focusable rows driven with the D-pad and A, and closed with B:
- Check for updates: Off, every 6, 12 or 24 hours; A picks the next one.
- Twinstall updates: Stable or Nightly; A switches.
- GitHub token: "Not set" or "Set", never the token; A opens a dialog to enter or clear it.
- Notifications: whether Twinstall may notify; A opens Android's notification settings.

Settings SHALL persist across restarts.

#### Scenario: Change the interval
- **WHEN** the interval is "Every 24 hours" and the user presses A on it
- **THEN** it reads "Off", and after a restart it still reads "Off"

#### Scenario: Token stays hidden
- **WHEN** the user enters a GitHub token and closes the dialog
- **THEN** the row reads "Set" and the token is not shown anywhere

#### Scenario: Change the channel
- **WHEN** "Twinstall updates" reads "Stable" and the user presses A on it
- **THEN** it reads "Nightly", and after a restart it still reads "Nightly"

### Requirement: Rejected token is reported
When GitHub rejects the stored token (HTTP 401), Twinstall SHALL retry the request without it and SHALL show in Settings that the token was rejected, until the token is changed or cleared.

#### Scenario: Expired token
- **WHEN** the stored token has expired and Twinstall looks up a GitHub release
- **THEN** the lookup still succeeds anonymously, and the token row reads "Rejected by GitHub"
