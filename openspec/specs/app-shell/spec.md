# app-shell Specification

## Purpose

Defines what the Twinstall app is when installed (its identity and the Android versions it supports) and what it shows and accepts when launched, before any catalog features exist.

## Requirements

### Requirement: App identity
Release builds SHALL be installable with application ID `io.github.poudigne.twinstall` and SHALL appear in the launcher with the name "Twinstall". Debug builds SHALL use application ID `io.github.poudigne.twinstall.dev`, SHALL appear as "Twinstall Dev" with an icon marked "DEV", SHALL show "Twinstall (dev)" and a version ending in "-dev" in the app, and SHALL install alongside a release build without replacing it.

#### Scenario: Install and find in launcher
- **WHEN** the release APK is installed on a device
- **THEN** the launcher lists an app named "Twinstall" with package `io.github.poudigne.twinstall`

#### Scenario: Dev build beside the release
- **WHEN** the release Twinstall is installed and the debug APK is installed too
- **THEN** both are listed in the launcher, "Twinstall" and "Twinstall Dev" (with the DEV icon), each keeps its own settings, and the dev build's header reads "Twinstall (dev)" with "Version 1.0.0-dev"

### Requirement: Supported Android versions
The app SHALL install and launch on Android 10 (API 29) through Android 16 (API 36), and SHALL target API 36.

#### Scenario: Launch on Android 16
- **WHEN** the app is launched on an Android 16 (API 36) device or emulator, such as the Retroid Pocket Duo
- **THEN** the home screen is displayed without a crash

#### Scenario: Install on older Android
- **WHEN** the APK is installed on an Android 10 (API 29) device or emulator
- **THEN** installation succeeds and the app launches

#### Scenario: Install on unsupported Android
- **WHEN** installation is attempted on Android 9 (API 28) or older
- **THEN** the system rejects the install as incompatible

### Requirement: Home screen shows app name and version
On launch, the app SHALL show the catalog browser as its main screen, with a header that displays the name "Twinstall" and the installed version name.

#### Scenario: Version visible
- **WHEN** the user opens the app
- **THEN** the browser header shows "Twinstall" and a version string matching the APK's version name

### Requirement: Controller input works from launch
The main screen SHALL have an element that receives focus at launch with no touch input: the first app card when the catalog has apps, otherwise the category tabs. Focus SHALL always show a visible indicator.

#### Scenario: Controller-only launch
- **WHEN** the app is launched and the user presses only D-pad buttons
- **THEN** a focusable element on the main screen is highlighted and the app does not require touch to proceed

#### Scenario: Back button exits
- **WHEN** the user presses the controller B button (KEYCODE_BUTTON_B) or system Back while the grid has focus and the search is closed
- **THEN** the app closes and returns to the launcher

### Requirement: Single-screen operation
The app SHALL be fully usable on its primary display alone, whether or not a second display is present.

#### Scenario: Device with one display
- **WHEN** the app is launched on a device with a single display
- **THEN** the home screen renders completely on that display
