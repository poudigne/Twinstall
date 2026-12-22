## MODIFIED Requirements

### Requirement: Twinstall menu
Start SHALL open a Twinstall menu from the browser in every layout, operated with the D-pad and A and closed with B. It SHALL offer Sort first, then Settings. Sort SHALL show the active sort ("Sort: Catalog order") and A SHALL move to the next value, applying it to the grid right away; the menu SHALL stay open. The header legend SHALL show "Start Menu".

#### Scenario: Open settings with the controller
- **WHEN** the user presses Start, moves down to Settings and presses A
- **THEN** the Settings screen opens with its first row focused

#### Scenario: Change the sort
- **WHEN** the sort is "Catalog order" and the user presses Start, then A on the Sort row
- **THEN** the row reads "Sort: A–Z", the grid behind the menu is sorted A–Z, and the menu stays open
