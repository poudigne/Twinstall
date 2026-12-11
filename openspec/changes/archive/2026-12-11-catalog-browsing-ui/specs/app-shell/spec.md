## MODIFIED Requirements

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
