## Purpose

Popularity and freshness numbers for catalog apps, collected from GitHub outside the app once a night and published as a file the app can sort with, with no Twinstall server.

## ADDED Requirements

### Requirement: Nightly stats collection
A scheduled GitHub Actions workflow SHALL run once a day and on demand. For every catalog entry with a `github` source it SHALL record the total download count of the release assets matching `assetPattern` across all of the repository's releases (drafts excluded, prereleases only when `includePrerelease` is true), the repository's star count, and the publish date of the newest matching release.

#### Scenario: Downloads across releases
- **WHEN** GBADuo has releases v1.0.5 and v1.0.6 whose matching APKs were downloaded 400 and 250 times, plus a non-matching asset downloaded 90 times
- **THEN** its recorded downloads are 650

#### Scenario: One repository fails
- **WHEN** one entry's repository can't be read (deleted, renamed or rate limited)
- **THEN** that entry is left out of the stats, the others are still published, and the run's log names the failing entry

### Requirement: Stats file
The workflow SHALL publish `stats.json` on the repository's `stats` branch, replacing the previous file, without committing to `main`. The file SHALL hold `generatedAt` (ISO 8601 UTC) and `apps`, an object keyed by catalog `id` whose values have `downloads` and `stars` (non-negative integers) and `updatedAt` (ISO 8601 UTC, omitted when there's no matching release).

#### Scenario: Published file
- **WHEN** the nightly run finishes
- **THEN** `https://raw.githubusercontent.com/poudigne/Twinstall/stats/stats.json` serves the new numbers, and `main` has no new commit

### Requirement: Stats in the app
The app SHALL fetch `stats.json` at launch with a conditional request and keep the last successfully parsed copy on the device. Stats SHALL be optional: if the file is missing, unreachable or invalid, the app SHALL use its saved copy or none, and the catalog SHALL work as without stats. Unknown fields and unknown app ids SHALL be ignored.

#### Scenario: Stats unavailable
- **WHEN** the app has never fetched stats and the stats file can't be reached
- **THEN** the catalog loads normally, and sorts that need stats keep catalog order

#### Scenario: Invalid stats
- **WHEN** the downloaded stats file is not valid JSON
- **THEN** the app keeps its previous stats
