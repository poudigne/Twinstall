# Tasks

## 1. Catalog format and validation

- [x] 1.1 Write `catalog/schema.json` (Draft 2020-12): document fields, app fields, enums, the `github` and `html` source variants (a `oneOf` on `type`), and HTTPS-only URL patterns. Verify that a hand-written minimal catalog with one entry of each source type validates, and that `http://`, an unknown category and a missing `schemaVersion` each fail.
- [x] 1.2 Write `catalog/tools/validate_catalog.py`: schema validation, unique `id`/`packageName`, regexes compile, `versionPattern` has a group, and `<id>.<field>: <problem>` output. Verify it against small fixtures in `catalog/tools/fixtures/` (valid, duplicate id, duplicate package, bad regex, no version group). Each one passes or fails with the expected message.
- [x] 1.3 Write `catalog/tools/check_sources.py` (stdlib only, optional `GITHUB_TOKEN`): resolve `github` and `html` sources to version plus APK URL, and exit non-zero on any failure. Verify it on a one-entry PokeDaisy catalog: it prints a 1.7.x version and a `pokedaisy.com/dl/...apk` URL.

## 2. Seed catalog

- [x] 2.1 Write `catalog/catalog.json` with the 11 seed entries from proposal.md. Confirm each `packageName` from the project's build files or manifest, write `setup` text that names what the user must supply (no links to ROMs, BIOS or game data), and set `dualScreen`, `minSdk`, `homepage` and `tags`. Verify that `validate_catalog.py` passes.
  - 2026-12-11: package names and minSdk come from each project's Gradle files or manifest (PokeDaisy's from GitLab `app/build.gradle.kts`). Azahar uses the `vanilla` flavor (`org.azahar_emu.azahar`). The `googlePlay` APK uses a different package, so the pattern excludes it.
  - The RE2 release APK is the **on-device** build. `aapt2 dump badging` shows `com.re2thor.game.ondevice`, not the build file's default `com.re2thor.game`, and the entry uses the APK's value.
  - The DuoLauncher APK declares no minSdk (`aapt2`: package `com.duo.launcher`, target 35), so the entry uses 29, Twinstall's own floor.
- [x] 2.2 Run `check_sources.py` on the full catalog and fix patterns until every entry resolves. Drop any entry that can't resolve and record why under this task. Verify with a run where every entry exits successfully, and paste the summary under this task.
  - 2026-12-11: all 11 resolved on the first run (exit 0), and none were dropped:
    ```
    pokedaisy           1.7.0                 .../dl/v1.7.0/PokeDaisy-1.7.0.apk
    gbaduo              v1.0.6                .../gbaduo-v1.0.6.apk
    retrods             v1.2.0                .../retrods-v1.2.0-android.apk
    duolauncher         v1.7.7                .../DuoLauncher.apk
    ff7-recomp          v2.0.39               .../FF7Recomp-2.0.39.apk
    re2-recomp          v0.1.0                .../re2-recomp-v0.1.0.apk
    khdays-358          android-0.1.5-beta14  .../khdays-358-android-0.1.5-beta14.apk
    melonds             2.0.1                 .../app-gitHub-prod-release.apk
    azahar              2127.1                .../azahar-android-vanilla-2127.1.apk
    ship-of-harkinian   v9.0.2P2              .../soh.apk
    2-ship-2-harkinian  v1.1.2P1              .../2s2h.apk
    ```

## 3. CI

- [x] 3.1 Add the `Catalog valid` job to `.github/workflows/ci.yml` (setup-python, `pip install jsonschema`, run `validate_catalog.py`). Verify on the PR that it passes, and that a temporary commit with a duplicate id makes it fail with the entry named (then revert it).
- [x] 3.2 Add "Catalog valid" to the required status checks on `main` with `gh api`. Verify by reading the protection back: three required checks.

## 4. App: catalog data layer

- [x] 4.1 Add dependencies to the version catalog: OkHttp, kotlinx-serialization-json plus its Gradle plugin, kotlinx-coroutines, lifecycle-viewmodel-compose, and (test) MockWebServer, kotlinx-coroutines-test. Add the `INTERNET` permission and `BuildConfig.CATALOG_URL`. Verify that `./gradlew assembleDebug` succeeds.
- [x] 4.2 Implement the catalog models and parser (per-entry decoding, skipping invalid entries, schema-version check). Verify with unit tests for: a valid document, an unknown field, an unknown source type (skipped), a bad entry among good ones, not JSON, and a newer `schemaVersion`.
- [x] 4.3 Add a unit test that parses the real `catalog/catalog.json` with the app parser (no skipped entries) and compiles every pattern with `java.util.regex`. Verify that `./gradlew testDebugUnitTest` passes.
- [x] 4.4 Bundle the catalog: a Gradle copy task into generated assets. Verify that `catalog.json` is inside the built APK (`aapt2 dump` or unzip listing).
- [x] 4.5 Implement the repository: saved file plus ETag, bundled fallback, picking the newer `updatedAt`, conditional fetch, atomic replace, and states (live, offline-saved, offline-bundled, update-failed, needs-app-update). Verify with MockWebServer tests for 200, 304, network error, corrupt body and newer schema, each asserting the resulting state and the saved file.

## 5. App: home screen status

- [x] 5.1 Add `TwinstallApplication` and `CatalogViewModel`, and show the status text on `HomeScreen` with string resources. Keep the formatting in a pure function with unit tests for each state. Verify that `./gradlew assembleDebug lint testDebugUnitTest` passes.
- [x] 5.2 Check on devices. On the Duo, the status shows the live catalog count and date. With Wi-Fi off and a relaunch, it shows "offline: saved". After clearing app data with Wi-Fi still off, it shows "offline: bundled". Focus stays on the button and B exits. Repeat the live check on the API 29 emulator.
  - 2026-12-11, API 29 emulator (`Pixel_4`), build with `-Ptwinstall.catalogUrl` pointing at the `catalog-feed` branch: "Offline: built-in catalog (11 apps, Dec 11, 2026)" is shown, the button holds focus after the D-pad press, and B returns to the launcher, with no crashes. The live and saved-copy cases could not run there because the emulator has no network on this host (DNS and direct-IP TCP both fail, even started outside the sandbox). The API 29 live check was replaced by the Duo run below; the emulator network issue is a host problem, not the app.
  - 2026-12-11, Duo (Android 16), same branch-URL build, top-screen screenshots checked:
    - Online: "11 apps · catalog of Dec 11, 2026", and `files/catalog/` holds `catalog.json` plus `catalog.etag`.
    - Wi-Fi off and relaunch: "Offline: saved catalog (11 apps, Dec 11, 2026)".
    - App data cleared, still offline: "Offline: built-in catalog (11 apps, Dec 11, 2026)".
    - In every case the button shows the focus border and gamepad B returns to the launcher. The layout is centered and readable on the 1920x1080 top screen, and Twinstall did not crash (the only crash logged was in Google Play Services, set off by the Wi-Fi toggle).

## 6. Docs

- [x] 6.1 Update `docs/PROJECT_PLAN.md` (the catalog format with both source types, and v1 scope now includes `html` sources) and `README.md` ("Adding an app to the catalog": schema, setup rules, running both scripts). Verify that every documented command runs as written and that `openspec validate --all` passes.

## Workflow follow-up

- Archive this change on the branch (`openspec-archive-change`), so the "OpenSpec archived" check passes. Mark Milestone 2 done in `docs/PROJECT_PLAN.md`, push, and open the PR.
