# Spec Delta

## Purpose

Defines the "More options" menu opened with Select for the focused app, which holds actions beyond the primary action, starting with uninstalling.

## ADDED Requirements

### Requirement: More options menu
Select SHALL open a menu of extra actions for the focused (or shown) app, in every layout. The menu SHALL be operated with the D-pad and A, and B SHALL close it without doing anything. When the focused app has no extra action, Select SHALL do nothing and the legend SHALL show Select dimmed. The header legend SHALL show "Select More".

#### Scenario: Open and close
- **WHEN** an installed app is focused and the user presses Select, then B
- **THEN** the menu opens with its first action focused, then closes, and focus is back on the same card

#### Scenario: Nothing to offer
- **WHEN** the focused app is not installed and the user presses Select
- **THEN** no menu opens

### Requirement: Uninstall
For an installed app, the menu SHALL offer Uninstall. Choosing it SHALL ask Android to uninstall the app, which shows its own confirmation. After the uninstall, the app's card, the Installed tab and its primary action SHALL update, and its tracking record SHALL be removed. If the user declines Android's confirmation, nothing SHALL change.

#### Scenario: Uninstall with the controller
- **WHEN** GBADuo is installed and focused, and the user presses Select, A on Uninstall, then confirms Android's prompt
- **THEN** GBADuo is uninstalled, its card loses the installed mark, and its primary action becomes Install

#### Scenario: No mis-press uninstall
- **WHEN** the user presses Select by mistake
- **THEN** nothing is uninstalled until they choose Uninstall and confirm Android's prompt
