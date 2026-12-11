# Spec Delta

## Purpose

Defines how Twinstall appears in its own catalog and updates itself.

## ADDED Requirements

### Requirement: Twinstall in its catalog
The catalog SHALL contain a `twinstall` entry for Twinstall itself, sourced from its GitHub Releases. Twinstall SHALL be checked for updates and updated like any other installed catalog app, including by background checks.

#### Scenario: Update Twinstall from Twinstall
- **WHEN** a newer Twinstall release is published and the user presses A on Twinstall's card
- **THEN** Twinstall downloads and installs the new version through Android's installer

### Requirement: Own card while up to date
On Twinstall's own card, when no update is available, the primary action SHALL read "Running" and do nothing, and the card SHALL show the installed marker.

#### Scenario: Up to date
- **WHEN** the running Twinstall is the latest release and its card is focused
- **THEN** the header legend shows "A Running" dimmed, and A does nothing

### Requirement: Notice after a self-update
After Android replaces Twinstall with a new version, Twinstall SHALL post a notification naming the new version that opens Twinstall when tapped.

#### Scenario: Updated
- **WHEN** Twinstall has been updated to 1.0.1
- **THEN** a notification says "Twinstall updated to 1.0.1" and tapping it opens Twinstall
