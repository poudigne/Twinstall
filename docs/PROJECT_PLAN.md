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
- `category`: `game` | `emulator` | `app` | `tool` | `mod`
- `dualScreen`: `native` (built for two screens) | `optional` | `none`
- `source.type: "github"`: `repo`, `assetPattern`, `includePrerelease`. Latest = newest matching release.
- `source.type: "html"`: `url`, `apkPattern`, `versionPattern`. Latest = first link on the page matching `apkPattern`; group 1 of `versionPattern` is the version (same model as Obtainium's HTML source).
- `source.type: "page"`: `url` only. A page where the user downloads it themselves (sign-in sites like Nexus Mods). Never fetched or resolved: A opens the page in the browser, and the app never has an update. `packageName` is optional for these entries; without it (mods) the entry is link-only.
- Optional: `icon` (PNG, WebP, JPEG or SVG; omitted when the project publishes no image, and the app shows a letter tile), `screenshots`, `tags`. All URLs are HTTPS. Regexes are Java regexes kept within the subset Python also accepts.

### Controller mapping
No modes. Grid controls move focus; details controls act on the shown details (beside the grid, on the Duo's bottom screen, or on the phone page) **without** moving focus. Keys always reach the top window.

| Button | Grid | Details controls (any layout) | Search |
|---|---|---|---|
| D-pad | Move (details follow focus) | Narrow page only: scroll through sections | Down: back to the grid |
| Right stick (AXIS_RZ) | | Scroll, speed ∝ tilt² past a 0.2 dead zone | |
| L2 / R2 | | Previous / next screenshot | |
| X | | Open the homepage (always consumed: an unhandled X becomes Delete) | same |
| A | Wide/Duo: the focused app's primary action (Install, Update, Open, Cancel). Narrow: open the details page; A on the page runs the action | | n/a |
| B | Exit the app | Narrow page: back to the same card | Clear and close |
| L1 / R1 | Previous / next category (wraps) | same | same |
| Y | Open search | same | n/a |
| Select | "More options" menu for the focused app (Uninstall), D-pad + A to choose, B to close | | n/a |
| Start | Twinstall menu (Settings; Sort and filter in Milestone 9) | | n/a |

Focus is always visible (3 dp border); cards are focusable even in touch mode. Legends are button chips in one style (`ControlsLegend`): grid controls in the header, details controls in a footer pinned under the details (`DetailsControlsFooter`).

### App packages (`app/src/main/java/.../twinstall/`)
| Package | Responsibility |
|---|---|
| `catalog/` | Fetch and cache the feed (OkHttp + ETag, kotlinx.serialization). Keep the last good copy for offline use, with a copy bundled in the APK for the first launch. |
| `release/` | Latest release of an app from its source: `GitHubResolver` (releases API, `assetPattern`, prereleases, size, SHA-256 digest, ETag body cache, rate-limit errors) and `HtmlResolver` (first `apkPattern` link, `versionPattern`), the same rules as `catalog/tools/check_sources.py`. `ReleaseRepository` resolves on demand and caches results for 30 minutes. A personal token in Settings comes in Milestone 7. |
| `apps/` | Installed versions of catalog packages (`PackageManager`, `QUERY_ALL_PACKAGES`) and the primary action (Install, Update, Open, Cancel) from installed version, latest release and install job. |
| `install/` | `InstallManager`: a persisted download queue, per-app states, and install results. `DownloadWorker` (WorkManager, foreground `dataSync`) drains the queue one APK at a time; `ApkDownloader` verifies size and SHA-256; `PackageInstallerApkInstaller` checks the package name and commits a `PackageInstaller` session; `InstallResultReceiver` maps the outcome. `InstallPermissionGate` handles the "install unknown apps" permission. |
| `tracking/` | Room table of what Twinstall installed (`TrackedInstall`: channel, tag, asset, date, version code), pruned when an app is uninstalled or replaced. `updateAvailable` decides updates: the recorded release within its channel for Twinstall's installs, `compareVersions` (lenient: numbers, nightly < alpha < beta < rc < release, suffixes ignored) plus the catalog's optional `versionNamePattern` otherwise. `InstallRecognizer` + `ApkHashes`: an install made elsewhere whose APK SHA-256 equals the latest release's digest gets a record (hash cached per installed version in `filesDir/apk-hashes.json`). |
| `updates/` | `UpdateChecker` (one pass over the installed catalog apps, same rules as the browser), `UpdateCheckWorker` + `UpdateSchedule` (unique periodic work, interval from Settings, network and battery-not-low), `UpdateNotifier` (one summary notification on the `updates` channel, each release once, tap opens the Installed tab). Debug builds add `DebugCheckNowReceiver`. |
| `selfupdate/` | `SelfUpdate`: Twinstall's own release source, built in (not in the catalog), checked at launch, from About and by the background check. `SelfUpdate.app(channel)`: Stable (`twinstall-vX.Y.Z.apk`) or Nightly (also the rolling `nightly` pre-release, `twinstall-X.Y.Z-nightly.N.apk`, version read from the asset name, highest version wins). `SelfUpdateReceiver` (`MY_PACKAGE_REPLACED`): "Twinstall updated to X" after a self-update. About (Start menu) lives in `settings/SettingsUi.kt`. |
| `settings/` | `Settings` (SharedPreferences: update interval, update channel, GitHub token, token rejected) and the Start menu and Settings dialogs. The token goes to `GitHubResolver` as a Bearer header, with an anonymous retry on 401. Saving or clearing it forgets failed lookups (rate limits included) and looks up Twinstall, the installed apps and the selected app again. |
| `dualscreen/` | Detect the presentation display (`DisplayManager` listener), render the details on it through a non-focusable, Compose-hosted `Presentation`, and map the details buttons (X, L2, R2). On one display, the browser uses its list-detail layouts. |
| `ui/` | Compose screens and focus handling for D-pad, A/B, Y and shoulder buttons. `ui/browse/`: the catalog browser (grid, categories, search, `AppDetailsPane`). Installed/Updates and Settings come later. |

### Second screen: how the Duo exposes it (resolved in Milestone 4)
The bottom screen is display 2, "Built-in Screen#2": 1280×960 at 320 dpi (640×480 dp), `FLAG_PRESENTATION`, trusted, same display group as the top screen (display 0, 1920×1080 at 369 dpi). A `Presentation` draws on it over the Cocoon launcher's `ExternalDisplayActivity`, and dismissing it in `onStop` gives the screen back. Keys go to the top-focused display, which stays 0 **only if the presentation window is `FLAG_NOT_FOCUSABLE`**: otherwise one tap on the bottom screen moves key focus there. Touch still reaches a non-focusable presentation.

## Roadmap
Each milestone is one OpenSpec change (`openspec-propose` → `openspec-apply-change` → `openspec-archive-change`), delivered in one PR. The change is archived on the branch before merging. CI's "OpenSpec archived" check and the `main` branch protection enforce this.

| # | Change | Outcome | Status |
|---|---|---|---|
| 1 | `bootstrap-android-project` | Gradle (Kotlin DSL, version catalog), Compose, minSdk 29 / targetSdk 36, app runs; git repo; GitHub Actions build + lint | ✅ Done ([PR #1](https://github.com/poudigne/Twinstall/pull/1), archived 2026-12-10) |
| 2 | `catalog-feed` | schema.json + catalog.json seeded with real entries (PokeDaisy, …); CI schema validation; app fetches and caches the feed | ✅ Done ([PR #3](https://github.com/poudigne/Twinstall/pull/3), archived 2026-12-11) |
| 3 | `catalog-browsing-ui` | Grid, categories, search, details incl. setup instructions; full controller navigation | ✅ Done ([PR #4](https://github.com/poudigne/Twinstall/pull/4), archived 2026-12-11) |
| 4 | `dual-screen-details` | On-device spike, then list on top + details/screenshots on bottom; single-screen fallback. Move the self-contained `AppDetailsPane` from Milestone 3 to the bottom display | ✅ Done ([PR #5](https://github.com/poudigne/Twinstall/pull/5), archived 2026-12-11) |
| 5 | `release-resolution-and-install` | GitHub release lookup, asset matching, download with progress, PackageInstaller install | ✅ Done ([PR #6](https://github.com/poudigne/Twinstall/pull/6), archived 2026-12-11) |
| 6 | `installed-tracking-and-updates` | Room tracking, version compare (installed `versionName` and release tags differ per app, e.g. Azahar `2127.1-vanilla` vs tag `2127.1`: expect per-app quirks, possibly a catalog field to map them), "Update available" badges, Installed tab; uninstall from Twinstall (Android's confirmation, `REQUEST_DELETE_PACKAGES`), also offered when an update fails because the installed copy has a different signature | ✅ Done ([PR #8](https://github.com/poudigne/Twinstall/pull/8), archived 2026-12-11) |
| 7 | `background-update-notifications` | WorkManager periodic check + notifications; settings for interval and token | ✅ Done ([PR #9](https://github.com/poudigne/Twinstall/pull/9), archived 2026-12-11) |
| 8 | `release-v1` | App signing (keystore from secrets, never committed); version 1.0.0 (code = MAJOR*10000 + MINOR*100 + PATCH); a tag-triggered release workflow publishes `twinstall-vX.Y.Z.apk` + SHA-256 on GitHub Releases (see `docs/RELEASING.md`); Twinstall updates itself from a release source built into the app (Start → About), not a catalog entry | ✅ Done ([PR #10](https://github.com/poudigne/Twinstall/pull/10), archived 2026-12-11) |

### After v1
Planned for v1.1 and v1.2, once v1 is released. Same workflow: one OpenSpec change per milestone.

| # | Change | Outcome | Status |
|---|---|---|---|
| 9 | `sort-and-filter` | A sort/filter panel opened with Start or Select (D-pad and A to choose, B to close); the active choice shows in the header. Sort: A–Z, Z–A, last updated (latest release date, from Milestone 6's lookup of every app), most recently added (needs a new per-app `added` date in `catalog.json` and `schema.json`). Filter: installed, not installed, update available, platform (Milestone 12's `platforms`), compatibility (including showing broken entries, hidden by default). | ☐ |
| 10 | `update-changelog` | Show what changed in an available update: the release notes (GitHub release body, rendered as plain text or simple Markdown) in the details when an update is available, before updating. v1.1 or v1.2. | ☐ |
| 12 | `catalog-platforms-compatibility` | Catalog `platforms` (canonical values in the `catalog-format` spec) and `compatibility` on the Duo (`playable`, `working`, `untested`, `broken`, with tested version and note): status badge on cards, platforms and compatibility in the details, broken entries hidden unless installed. Done before Milestone 9 and before adding GAFT games. | ✅ Done ([PR #13](https://github.com/poudigne/Twinstall/pull/13), archived 2026-12-11) |
| 13 | `manual-download-source` | Catalog `page` source for apps and mods that need a sign-in to download (first: Stardual Valley on Nexus Mods): A opens the page, never resolved or updated; optional `packageName` (link-only entries); `mod` category with a Mods tab. | ✅ Done ([PR #23](https://github.com/poudigne/Twinstall/pull/23), archived 2026-12-21) |
| 14 | `nightly-builds` | Nightly workflow (rolling signed `nightly` pre-release of `main`, skipped when only `catalog/` changed); version code `(MAJOR*10000 + MINOR*100 + PATCH) * 1000 + S` (999 for a release, the commit count for a nightly); Settings → "Twinstall updates" Stable/Nightly for Twinstall itself; `nightly` ranks below alpha; catalog-only PRs labelled `catalog` and left out of release notes. | ✅ Done ([PR #32](https://github.com/poudigne/Twinstall/pull/32), archived 2026-12-23) |
| 15 | `self-update-badge` | Update mark (the cards' up-arrow circle) beside "Version X.Y.Z" in the header while a newer Twinstall release is available; same condition as the Start legend. | ✅ Done ([PR #34](https://github.com/poudigne/Twinstall/pull/34), archived 2026-12-23) |
| 16 | `adopt-installs` | Releases installed elsewhere recognized by the installed APK's SHA-256 against the release asset's digest, and recorded (no false updates for apps whose version names don't follow their tags); APK hashed once per installed version; the update notification names only new releases and a failed lookup no longer re-announces an app. | ✅ Done ([PR #36](https://github.com/poudigne/Twinstall/pull/36), archived 2026-12-26) |

## Verification strategy
- Unit tests: catalog parsing, asset-pattern matching, version comparison
- `./gradlew assembleDebug lint test` in CI
- Android emulator with a simulated secondary display (Extended controls → Displays)
- Real Retroid Pocket Duo through `adb install`
- `openspec validate --all` before archiving each change

## Open questions
- Whether to host the catalog in a separate repo later (for contributor PRs without app noise)
