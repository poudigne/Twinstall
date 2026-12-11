# catalog-format Specification

## Purpose

Defines the Twinstall catalog file: which apps it lists, what each entry tells the user, and how each app's latest APK and version can be found automatically from its source, without editing the catalog.

## Requirements

### Requirement: Catalog document
The catalog SHALL be a single JSON document at `catalog/catalog.json` that validates against `catalog/schema.json`. The document SHALL contain an integer `schemaVersion` (currently `1`), an `updatedAt` timestamp in ISO 8601 UTC, and an `apps` array.

#### Scenario: Valid catalog
- **WHEN** `catalog/catalog.json` is validated against `catalog/schema.json`
- **THEN** validation succeeds

#### Scenario: Missing schema version
- **WHEN** a catalog document has no `schemaVersion`
- **THEN** schema validation fails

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

### Requirement: GitHub release source
An entry with source `type: "github"` SHALL give `repo` (`owner/name`), `assetPattern` (a regular expression matched against release asset file names) and `includePrerelease` (boolean). The app's latest version SHALL be determinable from the repository's newest matching GitHub release (prereleases count only when `includePrerelease` is true), with no catalog edit per release.

#### Scenario: New GitHub release
- **WHEN** the repository publishes a new release with an asset matching `assetPattern`
- **THEN** that release's tag and asset are the app's latest version and APK, with no catalog change

#### Scenario: Invalid asset pattern
- **WHEN** `assetPattern` is not a valid regular expression
- **THEN** catalog validation fails and names the entry

### Requirement: HTML page source
An entry with source `type: "html"` SHALL give:
- `url`: an HTTPS page that always links to the current APK
- `apkPattern`: a regular expression matched against the link targets on that page, to find the APK
- `versionPattern`: a regular expression whose first capture group is the version, applied to the matched APK link

The app's latest version SHALL be determinable by reading that page, with no catalog edit per release.

#### Scenario: New version published on the page
- **WHEN** the page at `url` starts linking to a newer APK, e.g. `/dl/v1.8.0/PokeDaisy-1.8.0.apk`
- **THEN** that link is the app's latest APK and `1.8.0` is its latest version, with no catalog change

#### Scenario: Version pattern without a group
- **WHEN** `versionPattern` has no capture group or is not a valid regular expression
- **THEN** catalog validation fails and names the entry

### Requirement: No distribution of games or system files
The catalog SHALL NOT link to ROMs, BIOS files, firmware, or copyrighted game data. Where an app needs such files, its `setup` text SHALL say what the user must supply and how, without providing it.

#### Scenario: App that needs user files
- **WHEN** an app requires a game ROM or game data
- **THEN** its entry's `setup` text names the files the user must supply and links only to the app's own documentation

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

### Requirement: Version name pattern
An app entry MAY have `versionNamePattern`, a regular expression whose group 1 is the part of the installed app's version name to compare with release tags. It is for apps whose version names differ from their tags in a way lenient comparison gets wrong. Catalog validation SHALL check that it compiles and has a group 1.

#### Scenario: Pattern applied
- **WHEN** an entry has `versionNamePattern` `^build-(\d+)` and the installed version name is `build-42-release`
- **THEN** `42` is compared with the latest release tag

#### Scenario: Invalid pattern
- **WHEN** an entry's `versionNamePattern` does not compile, or has no group 1
- **THEN** catalog validation fails and names the entry
