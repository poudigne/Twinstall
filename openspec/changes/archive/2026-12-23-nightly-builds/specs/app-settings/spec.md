## MODIFIED Requirements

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
