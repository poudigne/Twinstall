# Design

## Context

The catalog is a static file on `main`, fetched by `CatalogRepository` (ETag, saved copy, bundled fallback). `main` is protected: no direct pushes, even from Actions. `catalog/tools/check_sources.py` already resolves `github` sources with the same rules as the app. The browser filters with `filterApps` in `BrowseLogic.kt` (category, search, installed with updates first). The Start menu (`SettingsUi.kt`) has Settings and About; `Settings` stores preferences in `SharedPreferences`.

## Goals / Non-Goals

**Goals:**
- Numbers that exist today (no count from zero), refreshed daily, with no server to run.
- Sorting that degrades gracefully: no stats means today's behavior.

**Non-Goals:**
- Exact or real-time numbers. Daily is enough.
- Counting only Twinstall users.

## Decisions

- **Publish on an orphan `stats` branch, force-pushed.** The workflow commits `stats.json` alone on a branch with no history and force-pushes it (`contents: write` permission). `main` stays protected and its history clean. Raw URL: `https://raw.githubusercontent.com/poudigne/Twinstall/stats/stats.json`, a build config field `STATS_URL` like `CATALOG_URL` (overridable with `-Ptwinstall.statsUrl`). Alternatives: committing to `main` (blocked by protection, noisy history), a GitHub Release asset (an extra release that would confuse self-update), GitHub Pages (more setup). Make sure branch protection rules don't cover `stats`.
- **Collector in Python next to the other tools.** `catalog/tools/collect_stats.py` reuses the pattern logic of `check_sources.py`: list releases with `per_page=100` and paginate, skip drafts and (unless allowed) prereleases, sum `download_count` of assets matching `assetPattern`, take the newest matching release's `published_at`, and read `stargazers_count` from the repo. It runs with the workflow's `GITHUB_TOKEN` (1,000 requests an hour; about 70 repos × 2–3 requests). One failing repo is logged and skipped. It can run locally with `--out` to a scratch file.
- **Schedule:** `cron: "17 6 * * *"` (daily, off the hour) plus `workflow_dispatch`. Note: GitHub disables scheduled workflows after 60 days without repository activity; any push re-enables it.
- **App: `StatsRepository`**, a small copy of `CatalogRepository`'s fetch-with-ETag-and-save logic, without a bundled copy. It exposes `StateFlow<CatalogStats?>` (`Map<String, AppStats>`). It refreshes at launch next to the catalog, in parallel. Parsing is lenient (kotlinx.serialization, `ignoreUnknownKeys`).
- **Sorting in `filterApps`.** A `SortOrder` enum (`CATALOG`, `NAME`, `DOWNLOADS`, `STARS`, `UPDATED`) and the stats map go in. Sorting is a stable `sortedWith` on (has value first, then value descending, or name for A–Z using the existing `fold` for case and accents), applied after filtering. For Installed, the "update first" key comes before the sort key. Selection logic already keeps the selected app when it's still visible, so changing the sort doesn't jump the details.
- **Setting.** `Settings.sortOrder` persisted under a new key, default `CATALOG`, exposed as a `StateFlow` the view model combines into `BrowseUiState`.
- **Start menu.** A first row "Sort: <name>" whose A cycles `SortOrder.next()`. The menu stays open so users can press A again and watch the grid change behind it. Focus starts on Sort, so Settings moves one row down. Existing tests that press Start then A for Settings move down first.
- **Header and details.** The catalog status line appends " · <sort name>" when not `CATALOG`. The details add a `PopularityRow` under `ReleaseRow` when stats exist: downloads abbreviated (`1.2k`, `12.3k`, `1.2M`, plain below 1,000), stars plain.

Single screen and controller: the Sort row is in the same Start menu on every layout. Sorting changes only the order of the grid; the D-pad, focus and selection rules are unchanged, and touch isn't needed.

## Risks / Trade-offs

- [Download counts include every source (Obtainium, browsers, PCs)] → accepted. The label says "downloads", not "installs".
- [Projects that delete old releases lose their history] → numbers can drop. Accepted.
- [`stats` force-push removes history] → intended; the file is fully regenerated daily.
- [Scheduled workflow silently disabled after 60 inactive days] → the app keeps its last stats. A manual run or any push re-enables it; the README says so.
- [Sort row first changes Start → A from Settings to Sort] → a muscle-memory change for existing users. Accepted: Sort is the more frequent action, and the row label makes it obvious.

## Migration Plan

Merge, then run the workflow once by hand (`workflow_dispatch`) so `stats` exists before users update. Released Twinstall versions don't fetch stats and are unaffected. Rollback: disable the workflow; the app falls back to catalog order.
