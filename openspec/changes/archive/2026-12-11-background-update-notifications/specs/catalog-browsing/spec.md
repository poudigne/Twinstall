## MODIFIED Requirements

### Requirement: Controller-only operation
Every part of the browser SHALL be usable with only the D-pad, A, B, X, Y, L1, R1, L2, R2, Select, Start and the right stick. Focus SHALL always be visible; the header legend SHALL show A with the focused app's primary action. Controls SHALL be shown as legends of button chips in one style that does not change between states: grid controls in the header, details controls in the details footer. Touch input SHALL also work: tapping a card selects it, and tapping a tab selects the category.

#### Scenario: Focus at launch
- **WHEN** the app launches with a catalog and the user has not touched the screen
- **THEN** the first card of the grid is focused and visibly highlighted

#### Scenario: Back from the grid exits
- **WHEN** the grid has focus, the search is closed and the user presses B
- **THEN** the app closes and returns to the launcher

#### Scenario: Consistent legends
- **WHEN** the user moves between cards, opens search or changes category
- **THEN** the header and footer legends keep the same chip style, size and color

#### Scenario: Legend shows the primary action
- **WHEN** the focused app is not installed, then the user moves to an app that is up to date
- **THEN** the header legend shows "A Install", then "A Open"

#### Scenario: Start opens the Twinstall menu
- **WHEN** the grid has focus and the user presses Start
- **THEN** the Twinstall menu opens, and the header legend shows "Start Menu"
