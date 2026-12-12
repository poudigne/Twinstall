## MODIFIED Requirements

### Requirement: App entry fields
Each app entry SHALL have `id` (unique, lowercase kebab-case), `name`, `packageName` (unique Android application ID), `category` (`game`, `emulator`, `app` or `tool`), `description`, `dualScreen` (`native`, `optional` or `none`), `setup` (Markdown), `minSdk`, `homepage`, `source` and `compatibility`. An entry MAY have `tags`, `screenshots`, `icon` (the app's own icon as a PNG, WebP, JPEG or SVG image) and `platforms`. All URLs SHALL use HTTPS.

#### Scenario: Duplicate id
- **WHEN** two entries share the same `id`
- **THEN** catalog validation fails and names the duplicate

#### Scenario: Duplicate package name
- **WHEN** two entries share the same `packageName`
- **THEN** catalog validation fails and names the duplicate

#### Scenario: Unknown category
- **WHEN** an entry's `category` is not one of the allowed values
- **THEN** schema validation fails

#### Scenario: Insecure URL
- **WHEN** an entry's `homepage`, `icon`, a screenshot or a source URL uses `http://`
- **THEN** schema validation fails

#### Scenario: Entry without an icon
- **WHEN** an entry has no `icon` because its project publishes no icon image
- **THEN** catalog validation passes

#### Scenario: Entry without compatibility
- **WHEN** an entry has no `compatibility`
- **THEN** schema validation fails

## ADDED Requirements

### Requirement: Platforms
An entry MAY have `platforms`: a non-empty list of unique values from the canonical platform values. For a game, it names the platform the playable version comes from (the release that was ported or recompiled, or `pc`). For an emulator, it names the systems it plays. Other apps and tools SHALL omit it. Catalog validation SHALL reject any other value; a new value SHALL be added to the canonical list and the schema before an entry uses it.

#### Scenario: Emulator platforms
- **WHEN** the melonDS entry lists `"platforms": ["nds"]`
- **THEN** catalog validation passes

#### Scenario: Unknown platform value
- **WHEN** an entry lists `"platforms": ["n-64"]`
- **THEN** schema validation fails and names the entry

### Requirement: Canonical Nintendo platform values
The canonical platform values SHALL include these Nintendo systems, shown as: `gb` Game Boy, `gbc` Game Boy Color, `gba` Game Boy Advance, `nds` Nintendo DS, `3ds` Nintendo 3DS, `nes` NES, `snes` Super Nintendo, `n64` Nintendo 64, `gamecube` GameCube, `wii` Wii, `wiiu` Wii U, `switch` Nintendo Switch.

#### Scenario: Nintendo value shown
- **WHEN** an entry lists `"platforms": ["gba"]`
- **THEN** the app shows "Game Boy Advance"

### Requirement: Canonical other platform values
The canonical platform values SHALL also include, shown as: `ps1` PlayStation, `ps2` PlayStation 2, `ps3` PlayStation 3, `ps4` PlayStation 4, `psp` PSP, `vita` PS Vita, `xbox` Xbox, `xbox360` Xbox 360, `genesis` Mega Drive / Genesis, `dreamcast` Dreamcast, `arcade` Arcade, `pc` PC, `android` Android.

#### Scenario: Other value shown
- **WHEN** an entry lists `"platforms": ["xbox360"]`
- **THEN** the app shows "Xbox 360"

### Requirement: Compatibility
Every entry SHALL have `compatibility`, an object with `status` and, optionally, `testedVersion` (the release it was tested with, as its tag, e.g. `v1.0.6`) and `note` (one or two sentences: issues, settings to change). `testedVersion` and `note` SHALL NOT be set when `status` is `untested`.

#### Scenario: Untested entry
- **WHEN** a new entry is added with `"compatibility": { "status": "untested" }`
- **THEN** catalog validation passes

#### Scenario: Untested with a note
- **WHEN** an entry has `"compatibility": { "status": "untested", "note": "Probably fine." }`
- **THEN** schema validation fails

### Requirement: Compatibility statuses
`compatibility.status` SHALL describe the entry on the Retroid Pocket Duo and SHALL be one of: `playable` (tested; runs well enough to play through), `working` (tested; runs with notable issues, described in `note`), `untested` (not yet tested on the Duo) or `broken` (tested; doesn't start or isn't usable on the Duo, the reason in `note`).

#### Scenario: Broken with a reason
- **WHEN** an entry has `"compatibility": { "status": "broken", "testedVersion": "builder-v0.5.9", "note": "Crashes while building: needs more than 8 GB of RAM." }`
- **THEN** catalog validation passes

#### Scenario: Unknown status
- **WHEN** an entry's `compatibility.status` is `"works"`
- **THEN** schema validation fails
