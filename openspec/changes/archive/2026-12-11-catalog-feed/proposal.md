## Why

Twinstall needs a catalog before it can browse, install or update anything. This is **Milestone 2 (`catalog-feed`)** in `docs/PROJECT_PLAN.md`. The catalog defines every later milestone's inputs, so its format must already describe how each app's **latest version is found automatically**. Curators should only touch the catalog to add apps, never to bump versions. Not every target app is on GitHub: PokeDaisy, the flagship dual-screen title, publishes its APK on its own site. That rules out a GitHub-only format.

## What Changes

- **`catalog/schema.json`** (JSON Schema): the catalog format, with `schemaVersion`, `updatedAt` and `apps[]`. Each app has an id, name, Android package name, category, description, dual-screen support, setup instructions (what the user must supply), tags, minSdk, homepage, an optional icon and screenshots, and a **source**:
  - `github`: `repo`, `assetPattern` (regex for the APK asset) and `includePrerelease`. The latest version comes from GitHub Releases.
  - `html`: `url` (a page that always links to the current APK), `apkPattern` (regex for the APK link on that page) and `versionPattern` (regex whose first group is the version). This is the same model as Obtainium's HTML source. The app re-reads the page to find new versions.
- **`catalog/catalog.json`**: seeded with real entries researched on 2026-12-11. Each is verified during implementation against its live source (the APK is found and the version is read):

  | App | Source | Category | Dual screen |
  |---|---|---|---|
  | PokeDaisy (`com.pokedaisy.app`) | html: pokedaisy.com/releases/latest | game (companion) | native |
  | GBADuo | github: khumam/gba-duo | emulator | native |
  | RetroDS | github: iosue-iulianus/retro-ds | emulator | native |
  | DuoLauncher | github: GenKnot/DuoLauncher | app | native |
  | FF7Recomp | github: bhuiyah/ff7-recomp-android | game | native |
  | RE2 Recomp | github: RetroWave64/re2-recomp | game | native |
  | KH 358/2 Days port | github: sonofskywalker3/khdays-358-android (prerelease) | game | native |
  | melonDS Android | github: rafaelvcaetano/melonDS-android | emulator | optional |
  | Azahar | github: azahar-emu/azahar | emulator | optional |
  | Ship of Harkinian Android | github: Waterdish/Shipwright-Android | game | none |
  | 2 Ship 2 Harkinian Android | github: Waterdish/2ship2harkinian-Android | game | none |

  No entry links to ROMs, BIOS or game data. The `setup` field only describes what the user must supply.
- **CI validation**: a new required check, **Catalog valid**, validates `catalog.json` against the schema and enforces the rules a schema can't express: unique ids and package names, and regexes that compile.
- **Source check script**: a local script checks each entry's live source and reports the version it finds. It is not part of required CI because it depends on third-party sites.
- **App: fetch and cache the feed** from `raw.githubusercontent.com` with conditional requests. The app keeps the last good copy for offline use and ships a bundled snapshot so the first launch works offline. It tolerates unknown fields, skips invalid entries and refuses a newer major `schemaVersion`.
- **Home screen**: shows the catalog status (how many apps, when it was updated, offline or error state) until the browsing UI arrives.
- **Project plan**: `html` sources move from "out of scope" into v1 scope.

**Out of scope:** browsing UI (Milestone 3), resolving releases and downloading or installing APKs (Milestone 5), and version comparison or update badges (Milestone 6). This change only *describes* sources. Also out: user-added sources, and source types other than `github` and `html`, such as GitLab or F-Droid.

## Capabilities

### New Capabilities
- `catalog-format`: the catalog file format, including app fields, the `github` and `html` source types, and content rules (unique ids, no ROM/BIOS distribution).
- `catalog-sync`: how the app gets the catalog. It fetches, caches, works offline, handles schema versions and reports catalog status to the user.

### Modified Capabilities
- `continuous-integration`: adds the required **Catalog valid** check.

## Impact

- New files: `catalog/schema.json`, `catalog/catalog.json`, a validation script and a source-check script under `catalog/`.
- App: new `catalog/` package. New dependencies: OkHttp, kotlinx.serialization (with its Gradle plugin), kotlinx-coroutines and lifecycle-viewmodel-compose, plus MockWebServer for tests. New `INTERNET` permission. `HomeScreen` shows the catalog status.
- CI: a new job in `.github/workflows/ci.yml`. Branch protection on `main` adds **Catalog valid** to the required checks.
- Docs: `docs/PROJECT_PLAN.md` (catalog format, v1 scope), `README.md` (how to add an app to the catalog).
