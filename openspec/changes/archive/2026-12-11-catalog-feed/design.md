# Design

## Context

The app is still the Milestone 1 shell: one `HomeScreen` and no networking, persistence or DI. The catalog lives in this repo and is served raw from GitHub (see proposal.md). Requirements are in `specs/catalog-format`, `specs/catalog-sync` and `specs/continuous-integration`. CI already has two required checks on a protected `main`.

## Goals / Non-Goals

**Goals:**
- A catalog format that later milestones can resolve to "latest APK + version" with no per-release edits, for both GitHub and plain web pages.
- Catalog mistakes caught in PRs, before any device sees them.
- The app always has a usable catalog: live, saved, or bundled.

**Non-Goals:**
- Actually resolving releases or downloading APKs in the app (Milestone 5). The source check script resolves sources, but only as a maintainer tool.
- Background refresh (WorkManager, Milestone 7). The app only fetches on launch.
- A DI framework or Room. Plain constructors and files are enough for one feed.

## Decisions

### Source types mirror Obtainium's GitHub and HTML sources
`source` is a tagged union on `type`:
- **`github`**: `repo`, `assetPattern`, `includePrerelease`.
- **`html`**: `url`, `apkPattern`, `versionPattern`. Links are taken from `href` attributes on the page, resolved against the page URL, and matched against `apkPattern`. The first match is the APK. `versionPattern` group 1, applied to that link, is the version.

PokeDaisy's own "Add to Obtainium" config uses exactly this shape: page `https://pokedaisy.com/releases/latest`, APK regex `PokeDaisy-[0-9.]+\.apk`, version regex `PokeDaisy-([0-9.]+)\.apk`. That makes it a proven shape that sites already publish.
- *Alternative:* a `direct` source with a fixed URL and version. Rejected because every release would need a catalog edit, and the user wants new versions detected automatically.
- *Alternative:* store Obtainium's JSON verbatim. Rejected because it has many optional knobs we don't need, and it would couple our schema to theirs.

**Regex dialect:** patterns are Java regular expressions (`java.util.regex`), because the app evaluates them. Authors should keep to the subset Java and Python share. CI compiles every pattern with both engines (see below).

### Validation: a Python script in CI plus a JVM test
- `catalog/tools/validate_catalog.py` uses `jsonschema` (Draft 2020-12) for the schema, then checks unique `id` and `packageName`, compiles every regex with Python's `re`, and requires a capture group in `versionPattern`. It prints `<id>.<field>: <problem>` and exits non-zero. It runs as the **Catalog valid** CI job (setup-python, `pip install jsonschema`), so it takes seconds.
- A JVM unit test parses the real `catalog/catalog.json` with the app's own parser and compiles every pattern with `java.util.regex`. That catches Java-only regex differences, and drift between the schema and the app's model. It runs in the existing **Build, lint, test** job.
- *Alternative:* validate with `ajv-cli` (Node). Rejected because Python is already on the runner, and it lets the validator and the source check share code.

### Source check: a maintainer script, not a CI gate
`catalog/tools/check_sources.py` (stdlib only) resolves every entry against its live source and prints `id  version  apkUrl` or the error. For GitHub it uses the Releases API, with `GITHUB_TOKEN` if set to avoid the 60-requests-per-hour limit. For HTML it fetches the page and applies the patterns as described above. It exits non-zero on any failure. It is used when seeding and when adding apps, and documented in the README. It isn't in required CI because a third-party outage must not block unrelated PRs.

### App: catalog package
`app/.../twinstall/catalog/`:
- **Model** (`kotlinx.serialization`): `Catalog`, `CatalogApp`, and a sealed `AppSource` with `GitHub` and `Html` subclasses, using the `type` discriminator. `Json { ignoreUnknownKeys = true }`.
- **Parser**: parses the document into a `JsonObject`, checks `schemaVersion` (`SUPPORTED_SCHEMA_VERSION = 1`), then decodes each element of `apps` one at a time, catching failures per entry. Bad entries are dropped and counted. A whole-document failure (not JSON, newer schema) is an error that leaves the current copy untouched.
- **Repository**: holds `StateFlow<CatalogState>`. On start it loads the saved copy (`filesDir/catalog/catalog.json` plus `catalog.etag`) or, failing that, the bundled asset, whichever has the newer `updatedAt`. Then it fetches with OkHttp and sends `If-None-Match` when an ETag is known:
  - `304`: mark the copy live.
  - `200`: parse it. On success, write the file to a temp name and rename it over the old one (an atomic replace), save the ETag, and mark the copy live.
  - Error or failed parse: keep the copy and set the status to offline or update failed.
- **URL**: `BuildConfig.CATALOG_URL` = `https://raw.githubusercontent.com/poudigne/Twinstall/main/catalog/catalog.json`.
- **Bundled snapshot**: a Gradle `Copy` task copies `catalog/catalog.json` into a generated assets directory registered through `androidComponents { onVariants { sources.assets?.addGeneratedSourceDirectory(...) } }`. Every build therefore ships the catalog as of its commit.
- **Wiring**: a small `TwinstallApplication` creates the repository once. `CatalogViewModel` exposes the state to Compose. There is no DI framework.
- *Alternative:* Room or DataStore for the cache. Rejected because the catalog is one document, and a file plus an ETag is simpler. Room arrives with tracking in Milestone 6.

### Home screen status
One extra `Text` under the version, e.g. "11 apps · catalog of 2026-12-11", "Offline: saved catalog (11 apps, 2026-12-11)" or "Catalog update failed; using saved copy". It is plain, non-focusable text, so the D-pad focus stays on the existing button and B still exits. The layout is unchanged on a single screen. Dual-screen placement waits for Milestone 4, and the status stays on the main screen.

### CI and branch protection
A new job, `catalog: Catalog valid`, goes in `ci.yml`. Once it has reported on the PR, branch protection on `main` is updated with `gh api` to require it alongside the existing two checks.

## Risks / Trade-offs

- **[An HTML page changes layout and the patterns stop matching]** → The source check script finds it, and the fix is a catalog edit. Each `html` entry's patterns are anchored to the APK file name, not the page structure.
- **[A regex accepted by Python but not by Java, or the other way round]** → Both engines compile every pattern in CI (the Python job and the JVM test).
- **[raw.githubusercontent.com caches for about 5 minutes]** → Acceptable. A catalog merge reaches devices within minutes.
- **[A new APK hides the version only in the file name]** → `versionPattern` applies to the APK link, which is where both PokeDaisy and GitHub assets carry it. Sources that don't fit are out of scope for v1.
- **[The seed facts came from automated research]** → Each entry is checked against its live source with the source check script before it's committed. Package names are confirmed from the repo build files, and the per-app task records them.

## Migration Plan

There is no existing catalog or user data. Rollback means reverting the PR. The bundled snapshot means old builds keep working even if the published feed is broken.
