# Proposal

## Why

The catalog has 67 entries in a fixed order, and users can't tell which apps are popular or recently updated. A server that counts Twinstall installs or likes would start at zero and need hosting. GitHub already publishes what's needed for most entries: how many times each release APK was downloaded, how many stars the project has, and when it last released. Collecting those numbers once a night, outside the app, gives every user a useful sort with no backend and no privacy questions.

## What Changes

- A nightly GitHub Action (plus manual run) reads, for every `github`-sourced catalog entry: total downloads of the APK assets matching its `assetPattern` across all releases, the repository's stars, and the date of its latest matching release. It writes them to `stats.json` and publishes it on a dedicated `stats` branch, which it overwrites each run. `main` is protected and gets no automated commits.
- The app downloads `stats.json` at launch, next to the catalog, with a conditional request, and keeps the last copy. It's optional: without it the catalog works exactly as today.
- New **Sort** row in the Start menu: Catalog order (default), A–Z, Most downloaded, Most starred, Recently updated. A cycles through the values. The choice is remembered across launches.
- The header's catalog line shows the active sort when it isn't the catalog order, for example "67 apps · catalog of Dec 21, 2026 · Most downloaded".
- Entries without a number for the chosen sort (`html` and `page` sources, or before stats are loaded) keep catalog order after the ones that have it. The Installed tab keeps apps with an update first and sorts within each group.
- The details show "12.3k downloads · 450 stars" under the release line when stats exist for the app.

Out of scope:
- Twinstall's own install counts, likes or ratings (no backend).
- The filter panel and "most recently added" sort from milestone 9 (`sort-and-filter`), which stay there. This change takes over milestone 9's "last updated" sort.
- Stats for `html` and `page` sources.

Roadmap: a new milestone 14 (`catalog-stats-sort`), pulling the sort part of milestone 9 forward. Milestone 9 keeps the filters and the "added" sort.

## Capabilities

### New Capabilities

- `catalog-stats`: the nightly stats collection, the `stats.json` format and where it's published, and how the app fetches and keeps it.

### Modified Capabilities

- `catalog-browsing`: new "Sort order" requirement (sorting the grid, the header indicator, entries without stats) and "Popularity in the details".
- `app-settings`: the Twinstall menu offers Sort in addition to Settings.

## Impact

- New: `.github/workflows/stats.yml`, `catalog/tools/collect_stats.py` (same resolution rules as `check_sources.py`), a `stats` branch.
- App: a stats repository (fetch, ETag, cache) built like `CatalogRepository`; a sort setting in `Settings`; sorting in `BrowseLogic.filterApps`; the Sort row in the Start menu; header and details text; strings.
- Tests: stats parsing and fetch fallback, sorting rules, menu row, header and details text; the collector script against fixtures.
- Docs: README (sorting), `docs/PROJECT_PLAN.md` (milestones 9 and 14).
- No new dependencies. No user data leaves the device.
