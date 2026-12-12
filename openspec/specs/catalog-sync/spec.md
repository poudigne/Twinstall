# catalog-sync Specification

## Purpose

Defines how the Twinstall app obtains the catalog: where it fetches it from, how it keeps a usable copy offline, how it copes with format changes and bad entries, and what catalog status it shows the user.

## Requirements

### Requirement: Fetch the published catalog
On launch, the app SHALL fetch the catalog from the published `catalog/catalog.json` on the `main` branch of the Twinstall GitHub repository (via `raw.githubusercontent.com`). It SHALL use a conditional request, so an unchanged catalog is not downloaded again.

#### Scenario: Catalog changed upstream
- **WHEN** the app launches with network access and the published catalog has changed since the last fetch
- **THEN** the app downloads it, and its entries replace the previous copy

#### Scenario: Catalog unchanged
- **WHEN** the app launches and the server reports the catalog is unchanged
- **THEN** the app keeps its current copy without downloading the body again

### Requirement: Offline use
The app SHALL keep the last successfully parsed catalog on the device, and SHALL ship with a bundled copy of the catalog taken at build time. When the network fetch fails, the app SHALL use the saved copy, or the bundled copy if it has never fetched one.

#### Scenario: Offline after a successful fetch
- **WHEN** the app launches without network access after a previous successful fetch
- **THEN** it shows the apps from the saved catalog and indicates that it is offline

#### Scenario: First launch offline
- **WHEN** the app is launched for the first time without network access
- **THEN** it shows the apps from the bundled catalog and indicates that it is offline

#### Scenario: Corrupt download
- **WHEN** the downloaded catalog is not valid JSON
- **THEN** the app keeps its previous copy and reports that the update failed

### Requirement: Tolerant parsing
The app SHALL ignore fields it does not know. It SHALL skip individual entries that are invalid (missing required fields, unknown category or source type) while keeping the rest of the catalog. Within an entry, it SHALL ignore `platforms` values it does not know, and SHALL treat a missing `compatibility` or an unknown `status` as untested, keeping the entry.

#### Scenario: Entry with an unknown source type
- **WHEN** the catalog contains an entry whose source `type` this app version does not support
- **THEN** that entry is skipped and every other valid entry is available

#### Scenario: Unknown field
- **WHEN** an entry contains a field this app version does not know
- **THEN** the entry is parsed normally

#### Scenario: Unknown platform value
- **WHEN** an entry lists `"platforms": ["n64", "virtualboy"]` and this app version doesn't know `virtualboy`
- **THEN** the entry is kept with Nintendo 64 as its only platform

#### Scenario: Unknown compatibility status
- **WHEN** an entry's `compatibility.status` is a value this app version doesn't know, or `compatibility` is missing
- **THEN** the entry is kept and shown as untested

### Requirement: Schema version compatibility
The app SHALL accept catalogs whose `schemaVersion` is less than or equal to the version it supports. For a newer `schemaVersion`, it SHALL keep its current copy and tell the user to update Twinstall.

#### Scenario: Newer catalog format
- **WHEN** the fetched catalog has a `schemaVersion` greater than the app supports
- **THEN** the app keeps its current catalog and shows a message that Twinstall needs an update to read the new catalog

### Requirement: Catalog status on the home screen
The catalog browser's header SHALL show the catalog status in text: the number of available apps and the catalog's `updatedAt` date, plus whether the copy is live, offline (saved or bundled), or failed to update. The status SHALL NOT be focusable.

#### Scenario: Live catalog
- **WHEN** the fetch succeeds
- **THEN** the header shows the number of apps and the catalog date

#### Scenario: Offline catalog
- **WHEN** the fetch fails and a saved or bundled copy is used
- **THEN** the header shows the number of apps, the catalog date, and that the catalog is offline
