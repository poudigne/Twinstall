# Tasks

## 1. Catalog format and validation

- [ ] 1.1 Write `catalog/schema.json` (Draft 2020-12): document fields, app fields, enums, the `github` and `html` source variants (a `oneOf` on `type`), and HTTPS-only URL patterns. Verify that a hand-written minimal catalog with one entry of each source type validates, and that `http://`, an unknown category and a missing `schemaVersion` each fail.
- [ ] 1.2 Write `catalog/tools/validate_catalog.py`: schema validation, unique `id`/`packageName`, regexes compile, `versionPattern` has a group, and `<id>.<field>: <problem>` output. Verify it against small fixtures in `catalog/tools/fixtures/` (valid, duplicate id, duplicate package, bad regex, no version group). Each one passes or fails with the expected message.
- [ ] 1.3 Write `catalog/tools/check_sources.py` (stdlib only, optional `GITHUB_TOKEN`): resolve `github` and `html` sources to version plus APK URL, and exit non-zero on any failure. Verify it on a one-entry PokeDaisy catalog: it prints a 1.7.x version and a `pokedaisy.com/dl/...apk` URL.

## 2. Seed catalog

- [ ] 2.1 Write `catalog/catalog.json` with the 11 seed entries from proposal.md. Confirm each `packageName` from the project's build files or manifest, write `setup` text that names what the user must supply (no links to ROMs, BIOS or game data), and set `dualScreen`, `minSdk`, `homepage` and `tags`. Verify that `validate_catalog.py` passes.
- [ ] 2.2 Run `check_sources.py` on the full catalog and fix patterns until every entry resolves. Drop any entry that can't resolve and record why under this task. Verify with a run where every entry exits successfully, and paste the summary under this task.

## 3. CI

- [ ] 3.1 Add the `Catalog valid` job to `.github/workflows/ci.yml` (setup-python, `pip install jsonschema`, run `validate_catalog.py`). Verify on the PR that it passes, and that a temporary commit with a duplicate id makes it fail with the entry named (then revert it).
- [ ] 3.2 Add "Catalog valid" to the required status checks on `main` with `gh api`. Verify by reading the protection back: three required checks.

## 4. App: catalog data layer

- [ ] 4.1 Add dependencies to the version catalog: OkHttp, kotlinx-serialization-json plus its Gradle plugin, kotlinx-coroutines, lifecycle-viewmodel-compose, and (test) MockWebServer, kotlinx-coroutines-test. Add the `INTERNET` permission and `BuildConfig.CATALOG_URL`. Verify that `./gradlew assembleDebug` succeeds.
- [ ] 4.2 Implement the catalog models and parser (per-entry decoding, skipping invalid entries, schema-version check). Verify with unit tests for: a valid document, an unknown field, an unknown source type (skipped), a bad entry among good ones, not JSON, and a newer `schemaVersion`.
- [ ] 4.3 Add a unit test that parses the real `catalog/catalog.json` with the app parser (no skipped entries) and compiles every pattern with `java.util.regex`. Verify that `./gradlew testDebugUnitTest` passes.
- [ ] 4.4 Bundle the catalog: a Gradle copy task into generated assets. Verify that `catalog.json` is inside the built APK (`aapt2 dump` or unzip listing).
- [ ] 4.5 Implement the repository: saved file plus ETag, bundled fallback, picking the newer `updatedAt`, conditional fetch, atomic replace, and states (live, offline-saved, offline-bundled, update-failed, needs-app-update). Verify with MockWebServer tests for 200, 304, network error, corrupt body and newer schema, each asserting the resulting state and the saved file.

## 5. App: home screen status

- [ ] 5.1 Add `TwinstallApplication` and `CatalogViewModel`, and show the status text on `HomeScreen` with string resources. Keep the formatting in a pure function with unit tests for each state. Verify that `./gradlew assembleDebug lint testDebugUnitTest` passes.
- [ ] 5.2 Check on devices. On the Duo, the status shows the live catalog count and date. With Wi-Fi off and a relaunch, it shows "offline: saved". After clearing app data with Wi-Fi still off, it shows "offline: bundled". Focus stays on the button and B exits. Repeat the live check on the API 29 emulator.

## 6. Docs

- [ ] 6.1 Update `docs/PROJECT_PLAN.md` (the catalog format with both source types, and v1 scope now includes `html` sources) and `README.md` ("Adding an app to the catalog": schema, setup rules, running both scripts). Verify that every documented command runs as written and that `openspec validate --all` passes.

## Workflow follow-up

- Archive this change on the branch (`openspec-archive-change`), so the "OpenSpec archived" check passes. Mark Milestone 2 done in `docs/PROJECT_PLAN.md`, push, and open the PR.
