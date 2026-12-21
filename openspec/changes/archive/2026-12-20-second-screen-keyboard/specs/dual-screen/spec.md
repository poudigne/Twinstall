# Spec Delta

## ADDED Requirements

### Requirement: On-screen keyboard with the second display
While the search field has focus and the system shows its on-screen keyboard on the display that holds the details (as the Duo does on its bottom screen), the keyboard SHALL be visible above the details, and typing on it SHALL edit the search on the top screen. The details SHALL never take key focus: after a tap on the second display, the controller SHALL still drive the grid.

#### Scenario: Keyboard on the bottom screen
- **WHEN** the user presses Y on the Retroid Pocket Duo
- **THEN** the search field on the top screen has focus and the on-screen keyboard appears on the bottom screen, above the details

#### Scenario: Type on the bottom screen
- **WHEN** the search is open and the user types on the bottom-screen keyboard
- **THEN** the letters appear in the top screen's search field and the grid filters

#### Scenario: Tap does not steal the controller
- **WHEN** the search is closed and the user taps the bottom screen, then presses the D-pad
- **THEN** grid focus moves and the bottom screen shows the newly focused app's details
