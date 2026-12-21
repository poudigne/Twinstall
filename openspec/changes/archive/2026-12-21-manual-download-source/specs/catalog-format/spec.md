## ADDED Requirements

### Requirement: Download page source
An entry with source `type: "page"` SHALL give `url`, the HTTPS page where the user downloads the app or mod themselves (for example a page that requires signing in). Twinstall SHALL NOT download from, read or resolve a version for that page. A `page` entry MAY omit `packageName` when there is no Android package to detect (a mod); it is then link-only.

#### Scenario: Page source entry
- **WHEN** an entry has `"source": { "type": "page", "url": "https://www.nexusmods.com/stardewvalley/mods/55498" }`
- **THEN** catalog validation passes, and the app's download page is that URL

#### Scenario: Page source without HTTPS
- **WHEN** a `page` source's `url` is not an HTTPS URL, or has fields other than `type` and `url`
- **THEN** catalog validation fails and names the entry

#### Scenario: Mod without a package name
- **WHEN** a `mod` entry with a `page` source has no `packageName`
- **THEN** catalog validation passes

## MODIFIED Requirements

### Requirement: App entry fields
Each app entry SHALL have `id` (unique, lowercase kebab-case), `name`, `packageName` (unique Android application ID; `page` entries may omit it), `category` (`game`, `emulator`, `app`, `tool` or `mod`), `description`, `dualScreen` (`native`, `optional` or `none`), `setup` (Markdown), `minSdk`, `homepage`, `source` and `compatibility`. An entry MAY have `tags`, `screenshots`, `icon` (the app's own icon as a PNG, WebP, JPEG or SVG image) and `platforms`. All URLs SHALL use HTTPS.

#### Scenario: Duplicate id
- **WHEN** two entries share the same `id`
- **THEN** catalog validation fails and names the duplicate

#### Scenario: Duplicate package name
- **WHEN** two entries share the same `packageName`
- **THEN** catalog validation fails and names the duplicate

#### Scenario: Missing package name
- **WHEN** an entry with a `github` or `html` source has no `packageName`
- **THEN** schema validation fails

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
