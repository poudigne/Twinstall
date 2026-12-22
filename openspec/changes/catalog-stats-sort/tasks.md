# Tasks

## 1. Stats collection

- [ ] 1.1 `catalog/tools/collect_stats.py`: for each `github` entry, sum matching asset downloads across all releases (paginated, drafts skipped, prereleases only if allowed), newest matching `published_at`, repo stars; skip and log failing entries; write `{generatedAt, apps: {id: {downloads, stars, updatedAt?}}}` to `--out` (verify: run locally with `GITHUB_TOKEN` from `gh auth token` into the scratchpad; GBADuo's downloads equal the sum shown by `gh api` for its matching assets; a fixture with a missing repo is skipped and logged)
- [ ] 1.2 `.github/workflows/stats.yml`: daily cron and `workflow_dispatch`, `contents: write`, runs the collector and force-pushes `stats.json` alone to an orphan `stats` branch (verify: `actionlint`-style review, and after merge a manual run publishes `https://raw.githubusercontent.com/poudigne/Twinstall/stats/stats.json` with no commit on `main`)
- [ ] 1.3 README: how sorting and the stats work, the `stats` branch, re-running the workflow; `docs/PROJECT_PLAN.md`: milestone 14 and milestone 9's reduced scope (verify: read the rendered sections)

## 2. App: stats and sorting

- [ ] 2.1 `CatalogStats` model and lenient parser; `StatsRepository` (ETag, saved copy, no bundled copy, never fails the catalog); `STATS_URL` build config (`-Ptwinstall.statsUrl`); refreshed at launch with the catalog (verify: unit tests for parsing, unknown fields/ids, invalid JSON keeps the previous copy, unreachable leaves stats null)
- [ ] 2.2 `SortOrder` and `Settings.sortOrder` (persisted, default Catalog order) (verify: unit test that the value survives a new `Settings` instance)
- [ ] 2.3 Sorting in `filterApps`: A–Z with case/accent folding, downloads/stars/updated descending, missing values after in catalog order, Installed keeps updates first (verify: `BrowseLogicTest` cases for each sort, missing stats, Installed grouping, search results sorted)
- [ ] 2.4 Wire stats and sort into `BrowseViewModel`/`BrowseUiState`; changing the sort keeps the selected app (verify: `BrowseViewModelTest`)
- [ ] 2.5 Run `./gradlew testDebugUnitTest` (verify: passes)

## 3. App: UI

- [ ] 3.1 Start menu: "Sort: <name>" first row, A cycles and keeps the menu open; update existing Start-menu tests for the new first row (verify: Robolectric test of the row text after A, and Settings still opens)
- [ ] 3.2 Header catalog line appends " · <sort name>" when not Catalog order (verify: `CatalogStatusLineTest`)
- [ ] 3.3 Details popularity line "12.3k downloads · 450 stars", absent without stats; number abbreviation (verify: unit test of the formatter and a details test with and without stats)
- [ ] 3.4 Run `./gradlew assembleDebug lint testDebugUnitTest` (verify: passes)

## 4. Duo check

- [ ] 4.1 With a dev build using a stats file published from this branch's collector (temporary branch or `-Ptwinstall.statsUrl`): Start → Sort cycles through every value with A, the grid reorders behind the menu, the header shows the sort, the details show downloads and stars, and the sort survives a restart (verify: screenshots of both screens)
- [ ] 4.2 Without stats (`statsUrl` pointing to a missing file, app data cleared): the catalog loads, stats sorts keep catalog order, no popularity line (verify: screenshots)

## Workflow follow-up

- Archive the change on the branch (`openspec archive catalog-stats-sort`), then open the PR.
- After merging, run the Stats workflow once by hand so the `stats` branch exists.
