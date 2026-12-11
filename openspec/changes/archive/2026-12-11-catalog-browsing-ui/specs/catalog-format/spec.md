## MODIFIED Requirements

### Requirement: App entry fields
Each app entry SHALL have `id` (unique, lowercase kebab-case), `name`, `packageName` (unique Android application ID), `category` (`game`, `emulator`, `app` or `tool`), `description`, `dualScreen` (`native`, `optional` or `none`), `setup` (Markdown), `minSdk`, `homepage` and `source`. An entry MAY have `tags`, `screenshots` and `icon` (the app's own icon as a PNG, WebP, JPEG or SVG image). All URLs SHALL use HTTPS.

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

### Requirement: Seed entries are live
Every entry in the catalog SHALL resolve against its live source when added: its source yields an APK and a version, and its `icon` URL, when present, serves an image. A source-check tool SHALL report, per entry, the version and APK it finds or the reason it failed, and SHALL warn about entries without an icon.

#### Scenario: Run the source check
- **WHEN** a maintainer runs the source-check tool
- **THEN** it prints each entry's id with its latest version and APK URL, or the failure reason, and exits non-zero if any entry fails

#### Scenario: Broken icon URL
- **WHEN** an entry's `icon` URL returns an error or a non-image response
- **THEN** the source-check tool reports that entry as failed and names the icon

#### Scenario: No icon
- **WHEN** an entry has no `icon`
- **THEN** the source-check tool resolves the entry and prints a warning that it has no icon
