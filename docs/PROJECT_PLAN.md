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
- Download and install APKs from GitHub releases
- Track installed apps and show available updates
- Background update checks with notifications
- Full controller navigation
- Dual screen: browse on top, details on the bottom, single-screen fallback

**Out of scope for v1:** non-GitHub sources (GitLab, F-Droid, direct links), user-added sources, ROM or asset downloads, accounts, and the Play Store.

## Architecture

### Repo layout
```
Twinstall/
  app/                  Android app (single Gradle module to start)
  catalog/catalog.json  the feed, served via raw.githubusercontent.com
  catalog/schema.json   JSON Schema; CI validates PRs against it
  catalog/assets/       icons/screenshots (or hotlinked from game repos)
  docs/  openspec/  CLAUDE.md
```

### Catalog format (draft)
```json
{
  "schemaVersion": 1,
  "updatedAt": "2026-12-10T00:00:00Z",
  "apps": [
    {
      "id": "pokedaisy",
      "name": "PokeDaisy",
      "packageName": "<from the APK>",
      "category": "game",
      "description": "…",
      "dualScreen": "native",
      "source": {
        "type": "github",
        "repo": "<owner>/<repo>",
        "assetPattern": ".*\\.apk$",
        "includePrerelease": false
      },
      "icon": "https://…",
      "screenshots": ["https://…"],
      "setup": "Markdown: which files the user must supply and the steps",
      "tags": ["pokemon", "recomp"],
      "minSdk": 29,
      "homepage": "https://github.com/<owner>/<repo>"
    }
  ]
}
```
- `category`: `game` | `emulator` | `app` | `tool`
- `dualScreen`: `native` (built for two screens) | `optional` | `none`

### App packages (`app/src/main/java/.../twinstall/`)
| Package | Responsibility |
|---|---|
| `catalog/` | Fetch and cache the feed (OkHttp + ETag, kotlinx.serialization). Keep the last good copy for offline use. |
| `github/` | GitHub Releases API client. Picks the asset with `assetPattern`. Handles rate limits: 60 req/h unauthenticated, ETag conditional requests, optional personal token in Settings. |
| `install/` | Download to cache with progress, then install through a `PackageInstaller` session. Needs `REQUEST_INSTALL_PACKAGES` and handles the "install unknown apps" permission flow. |
| `tracking/` | Room DB of tracked apps. Reads installed `versionName`/`versionCode` with `PackageManager` and compares them to the release tag (lenient semver). |
| `updates/` | Periodic WorkManager check that posts notifications (`POST_NOTIFICATIONS` permission). |
| `dualscreen/` | Detect the second display with `DisplayManager` and render details on it through a Compose-hosted `Presentation`. On one display, fall back to a list-detail layout. |
| `ui/` | Compose screens (Catalog, Details, Installed/Updates, Settings) and focus handling for D-pad, A/B and shoulder buttons. |

### Key risk: how the Duo exposes its second screen
We don't yet know whether the bottom screen is a secondary `Display` that `Presentation` can use, or whether it needs `ActivityOptions.setLaunchDisplayId`. We also don't know how input focus is routed between the two screens. Milestone 4 starts with a small spike activity on the real device to settle this.

## Roadmap
Each milestone is one OpenSpec change (`openspec-propose` → `openspec-apply-change` → `openspec-archive-change`), delivered in one PR. The change is archived on the branch before merging. CI's "OpenSpec archived" check and the `main` branch protection enforce this.

| # | Change | Outcome | Status |
|---|---|---|---|
| 1 | `bootstrap-android-project` | Gradle (Kotlin DSL, version catalog), Compose, minSdk 29 / targetSdk 36, app runs; git repo; GitHub Actions build + lint | ✅ Done ([PR #1](https://github.com/poudigne/Twinstall/pull/1), archived 2026-12-10) |
| 2 | `catalog-feed` | schema.json + catalog.json seeded with real entries (PokeDaisy, …); CI schema validation; app fetches and caches the feed | ☐ |
| 3 | `catalog-browsing-ui` | Grid, categories, search, details incl. setup instructions; full controller navigation | ☐ |
| 4 | `dual-screen-details` | On-device spike, then list on top + details/screenshots on bottom; single-screen fallback | ☐ |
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
- The seed list of games for the catalog (PokeDaisy plus others)
