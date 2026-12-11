# Twinstall: Project Plan

## Vision
Twinstall is a curated downloader and installer for the **Retroid Pocket Duo** (Android 16, API 36). It lists games recompiled for the device, especially ones that use the Duo's second screen (e.g. PokeDaisy), and installs and updates them directly.

| | Obtainium | GAFT | **Twinstall** |
|---|---|---|---|
| Catalog | You add sources yourself | Curated (AYN Thor) | Curated (Retroid Pocket Duo) |
| Installs APKs | Yes | No (links to GitHub) | Yes |
| Updates | Yes | No | Yes |
| Dual-screen UI | No | No (website) | Yes |

## v1 scope
- Browse the catalog: categories, search, details, screenshots
- Per-game setup instructions (e.g. "requires your own ROM dump"). Info only; no ROM handling.
- Download and install APKs from GitHub releases, or from a project's own download page (`html` source, e.g. PokeDaisy)
- Track installed apps and show available updates
- Background update checks with notifications
- Full controller navigation
- Dual screen: browse on top, details on the bottom, single-screen fallback

**Out of scope for v1:** other source types (GitLab, F-Droid, fixed direct links), user-added sources, ROM or asset downloads, accounts, and the Play Store.

## Architecture

### Repo layout
```
Twinstall/
  app/                  Android app (single Gradle module to start)
  catalog/catalog.json  the feed, served via raw.githubusercontent.com (and bundled in each APK)
  catalog/schema.json   JSON Schema; CI's "Catalog valid" check validates PRs against it
  catalog/tools/        validate_catalog.py (offline checks, run in CI), check_sources.py (live source check)
  docs/  openspec/  CLAUDE.md
```

### Catalog format
`catalog/schema.json` is the source of truth; `openspec/specs/catalog-format` has the rules. Versions are never stored: each entry's `source` says how to find the latest APK and version, so the catalog only changes when an app is added or its source moves.

```json
{
  "schemaVersion": 1,
  "updatedAt": "2026-12-11T00:00:00Z",
  "apps": [
    {
      "id": "pokedaisy",
      "name": "PokeDaisy",
      "packageName": "com.pokedaisy.app",
      "category": "game",
      "description": "…",
      "dualScreen": "native",
      "setup": "Markdown: which files the user must supply and the steps",
      "minSdk": 26,
      "homepage": "https://pokedaisy.com",
      "tags": ["pokemon", "companion"],
      "source": {
        "type": "html",
        "url": "https://pokedaisy.com/releases/latest",
        "apkPattern": "PokeDaisy-[0-9.]+\\.apk$",
        "versionPattern": "PokeDaisy-([0-9.]+)\\.apk$"
      }
    }
  ]
}
```
- `category`: `game` | `emulator` | `app` | `tool`
- `dualScreen`: `native` (built for two screens) | `optional` | `none`
- `source.type: "github"`: `repo`, `assetPattern`, `includePrerelease`. Latest = newest matching release.
- `source.type: "html"`: `url`, `apkPattern`, `versionPattern`. Latest = first link on the page matching `apkPattern`; group 1 of `versionPattern` is the version (same model as Obtainium's HTML source).
- Optional: `icon` (PNG, WebP, JPEG or SVG; omitted when the project publishes no image, and the app shows a letter tile), `screenshots`, `tags`. All URLs are HTTPS. Regexes are Java regexes kept within the subset Python also accepts.

### Controller mapping
| Button | Grid | Details | Search |
|---|---|---|---|
| D-pad | Move (details follow focus on wide screens) | Scroll / reach "Open homepage" | Down: back to the grid |
| A | Open details (wide: focus moves into the pane; narrow: full-screen page) | Activate the button | n/a |
| B | Exit the app | Back to the same card | Clear and close |
| L1 / R1 | Previous / next category (wraps) | same | same |
| Y | Open search | same | n/a |

Focus is always visible (3 dp border). Cards are focusable even in touch mode, so a controller user sees focus from launch.

### App packages (`app/src/main/java/.../twinstall/`)
| Package | Responsibility |
|---|---|
| `catalog/` | Fetch and cache the feed (OkHttp + ETag, kotlinx.serialization). Keep the last good copy for offline use, with a copy bundled in the APK for the first launch. |
| `github/` | GitHub Releases API client. Picks the asset with `assetPattern`. Handles rate limits: 60 req/h unauthenticated, ETag conditional requests, optional personal token in Settings. |
| `install/` | Download to cache with progress, then install through a `PackageInstaller` session. Needs `REQUEST_INSTALL_PACKAGES` and handles the "install unknown apps" permission flow. |
| `tracking/` | Room DB of tracked apps. Reads installed `versionName`/`versionCode` with `PackageManager` and compares them to the release tag (lenient semver). |
| `updates/` | Periodic WorkManager check that posts notifications (`POST_NOTIFICATIONS` permission). |
| `dualscreen/` | Detect the second display with `DisplayManager` and render details on it through a Compose-hosted `Presentation`. On one display, fall back to a list-detail layout. |
| `ui/` | Compose screens and focus handling for D-pad, A/B, Y and shoulder buttons. `ui/browse/`: the catalog browser (grid, categories, search, `AppDetailsPane`). Installed/Updates and Settings come later. |

### Key risk: how the Duo exposes its second screen
We don't yet know whether the bottom screen is a secondary `Display` that `Presentation` can use, or whether it needs `ActivityOptions.setLaunchDisplayId`. We also don't know how input focus is routed between the two screens. Milestone 4 starts with a small spike activity on the real device to settle this.

## Roadmap
Each milestone is one OpenSpec change (`openspec-propose` → `openspec-apply-change` → `openspec-archive-change`), delivered in one PR. The change is archived on the branch before merging. CI's "OpenSpec archived" check and the `main` branch protection enforce this.

| # | Change | Outcome | Status |
|---|---|---|---|
| 1 | `bootstrap-android-project` | Gradle (Kotlin DSL, version catalog), Compose, minSdk 29 / targetSdk 36, app runs; git repo; GitHub Actions build + lint | ✅ Done ([PR #1](https://github.com/poudigne/Twinstall/pull/1), archived 2026-12-10) |
| 2 | `catalog-feed` | schema.json + catalog.json seeded with real entries (PokeDaisy, …); CI schema validation; app fetches and caches the feed | ✅ Done ([PR #3](https://github.com/poudigne/Twinstall/pull/3), archived 2026-12-11) |
| 3 | `catalog-browsing-ui` | Grid, categories, search, details incl. setup instructions; full controller navigation | ✅ Done ([PR #4](https://github.com/poudigne/Twinstall/pull/4), archived 2026-12-11) |
| 4 | `dual-screen-details` | On-device spike, then list on top + details/screenshots on bottom; single-screen fallback. Move the self-contained `AppDetailsPane` from Milestone 3 to the bottom display | ☐ |
| 5 | `release-resolution-and-install` | GitHub release lookup, asset matching, download with progress, PackageInstaller install | ☐ |
| 6 | `installed-tracking-and-updates` | Room tracking, version compare, "Update available" badges, Installed tab | ☐ |
| 7 | `background-update-notifications` | WorkManager periodic check + notifications; settings for interval and token | ☐ |
| 8 | `release-v1` | App signing; Twinstall publishes its own APK on GitHub Releases and updates itself through its own catalog entry | ☐ |

## Verification strategy
- Unit tests: catalog parsing, asset-pattern matching, version comparison
- `./gradlew assembleDebug lint test` in CI
- Android emulator with a simulated secondary display (Extended controls → Displays)
- Real Retroid Pocket Duo through `adb install`
- `openspec validate --all` before archiving each change

## Open questions
- Whether to host the catalog in a separate repo later (for contributor PRs without app noise)
