# Twinstall

A curated downloader and installer for games and apps recompiled for the **Retroid Pocket Duo** (Android 16 / API 36), especially titles that use its second screen (e.g. PokeDaisy). Unlike Obtainium (generic source tracker) or GAFT (a link list for the AYN Thor), Twinstall browses a curated catalog and installs and updates the APKs itself.

The living roadmap and architecture are in `docs/PROJECT_PLAN.md`. Read it before starting a new change.

## Stack
- Kotlin + Jetpack Compose, Gradle Kotlin DSL with a version catalog (`gradle/libs.versions.toml`)
- minSdk 29, targetSdk 36
- OkHttp + kotlinx.serialization (network/JSON), Room (local state), WorkManager (background checks)
- Package: `io.github.poudigne.twinstall`

## Repo layout
```
app/        Android app (single module for now)
catalog/    catalog.json (the feed), schema.json, assets/
docs/       PROJECT_PLAN.md and other docs
openspec/   specs (current behavior) and changes (planned work)
```

## Workflow: OpenSpec
Every feature or behavior change goes through OpenSpec:
1. `openspec-propose` creates `openspec/changes/<name>/` (proposal, specs, design, tasks)
2. Review the proposal, then `openspec-apply-change` implements the tasks
3. `openspec-archive-change` merges the specs into `openspec/specs/`. Do this on the feature branch **before** the PR is merged, so propose, apply and archive all land in the same PR.

`main` is protected: no direct pushes, even for admins. Every change goes through a PR that needs two passing checks: "Build, lint, test" and "OpenSpec archived" (fails while any change outside `openspec/changes/archive/` is active). The PR must also be up to date with `main`.

Roadmap milestones map one-to-one to change names (see `docs/PROJECT_PLAN.md`). Don't write feature code without a change.

## Rules
- **Never distribute ROMs, BIOS files, or copyrighted game assets.** Catalog entries may only describe what the user must supply (`setup` field).
- **Controller-first UX:** every screen must be fully usable with the D-pad, A/B, and the shoulder buttons. Touch is optional.
- **Dual screen:** design for top screen = browse, bottom screen = details. The Retroid Pocket Duo is the target: verify on the Duo. Other devices (phones, emulators) are best-effort: keep the cheap single-screen fallbacks that already exist, but phone polish and phone/emulator checks are optional, and a phone-only crash is not a release blocker.
- Catalog changes must validate against `catalog/schema.json`.
- **Catalog `platforms`:** use only the canonical values in `openspec/specs/catalog-format/spec.md` ("Canonical Nintendo platform values" and "Canonical other platform values"). Games: the platform the playable version comes from (`pc` for PC versions). Emulators: the systems they play. Omit for other apps. A new platform needs the spec, `schema.json` and the app's `Platform` enum updated together.
- **Catalog `compatibility`:** the status on the Duo (`playable`, `working`, `untested`, `broken`). New entries are `untested` until the user tests them; record `testedVersion` and a short `note` when a status comes from a test.

## Commands
Shells started before the toolchain was installed may lack the env vars. In that case, prefix commands with
`export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr" ANDROID_HOME="$LOCALAPPDATA/Android/Sdk"`.

```sh
./gradlew assembleDebug lint testDebugUnitTest   # what CI runs
adb install -r app/build/outputs/apk/debug/app-debug.apk   # "Twinstall Dev", package io.github.poudigne.twinstall.dev, beside the release
openspec validate --all
```
- `gh` lives at `/c/Program Files/GitHub CLI/gh.exe` if it isn't on PATH.
- CI: `.github/workflows/ci.yml` (JDK 25, same as the Android Studio JBR). Claude works on a branch, opens PRs, and never merges them.

## Build notes
- `compileSdk` is 37.2 because current AndroidX/Compose libraries require it. `targetSdk` stays **36** on purpose (the Duo runs Android 16). `OldTargetApi` is suppressed in `app/lint.xml`.
- AGP 9 has built-in Kotlin support, so there is no `org.jetbrains.kotlin.android` plugin. Only the Compose compiler plugin is applied.
