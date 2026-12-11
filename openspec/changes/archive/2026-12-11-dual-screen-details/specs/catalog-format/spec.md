## MODIFIED Requirements

### Requirement: Seed entries are live
Every entry in the catalog SHALL resolve against its live source when added: its source yields an APK and a version, its `icon` URL, when present, serves an image, and each of its `screenshots` URLs serves an image. A source-check tool SHALL report, per entry, the version and APK it finds or the reason it failed, and SHALL warn about entries without an icon.

#### Scenario: Run the source check
- **WHEN** a maintainer runs the source-check tool
- **THEN** it prints each entry's id with its latest version and APK URL, or the failure reason, and exits non-zero if any entry fails

#### Scenario: Broken icon URL
- **WHEN** an entry's `icon` URL returns an error or a non-image response
- **THEN** the source-check tool reports that entry as failed and names the icon

#### Scenario: No icon
- **WHEN** an entry has no `icon`
- **THEN** the source-check tool resolves the entry and prints a warning that it has no icon

#### Scenario: Broken screenshot URL
- **WHEN** one of an entry's `screenshots` URLs returns an error or a non-image response
- **THEN** the source-check tool reports that entry as failed and names the screenshot
