## MODIFIED Requirements

### Requirement: App identity
Release builds SHALL be installable with application ID `io.github.poudigne.twinstall` and SHALL appear in the launcher with the name "Twinstall". Debug builds SHALL use application ID `io.github.poudigne.twinstall.dev`, SHALL appear as "Twinstall Dev" with an icon marked "DEV", SHALL show "Twinstall (dev)" and a version ending in "-dev" in the app, and SHALL install alongside a release build without replacing it.

#### Scenario: Install and find in launcher
- **WHEN** the release APK is installed on a device
- **THEN** the launcher lists an app named "Twinstall" with package `io.github.poudigne.twinstall`

#### Scenario: Dev build beside the release
- **WHEN** the release Twinstall is installed and the debug APK is installed too
- **THEN** both are listed in the launcher, "Twinstall" and "Twinstall Dev" (with the DEV icon), each keeps its own settings, and the dev build's header reads "Twinstall (dev)" with "Version 1.0.0-dev"
