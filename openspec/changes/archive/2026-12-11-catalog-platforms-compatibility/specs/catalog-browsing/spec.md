## ADDED Requirements

### Requirement: Platform and compatibility shown
Each card SHALL show the entry's compatibility as a small badge: "Playable", "Working" or "Untested", each with its own color. The details SHALL show the entry's platforms by their display names (e.g. "Game Boy Advance · Game Boy Color"), when it has any, and its compatibility: the status, "Tested with <testedVersion>" when set, and the note when set.

#### Scenario: Tested entry
- **WHEN** GBADuo is `playable`, tested with `v1.0.6`, with platforms `gba`, `gbc`, `gb`, and its card is focused
- **THEN** its card shows "Playable", and the details show "Game Boy Advance · Game Boy Color · Game Boy" and "Playable · Tested with v1.0.6"

#### Scenario: Untested entry
- **WHEN** an entry is `untested`
- **THEN** its card shows "Untested" and the details say it hasn't been tested on the Retroid Pocket Duo yet

### Requirement: Broken entries hidden
Entries whose compatibility is `broken` SHALL NOT appear in any tab, in search results, or in the Installed tab's count of updates, unless they are installed: an installed broken entry SHALL stay visible (with a "Broken" badge and its note in the details) so the user can still update or uninstall it.

#### Scenario: Broken entry not installed
- **WHEN** Brawl Recompiled is `broken` and not installed
- **THEN** it appears in no tab and no search result

#### Scenario: Broken entry installed
- **WHEN** Brawl Recompiled is `broken` and installed
- **THEN** it appears in All, Games and Installed with a "Broken" badge, and its details show the note
