# Twinstall

A curated downloader and installer for games and apps recompiled for the **Retroid Pocket Duo** (Android 15 / API 35), especially titles that use its second screen (e.g. PokeDaisy). Unlike Obtainium (generic source tracker) or GAFT (a link list for the AYN Thor), Twinstall browses a curated catalog and installs and updates the APKs itself.

The living roadmap and architecture are in `docs/PROJECT_PLAN.md`. Read it before starting a new change.

## Stack
- Kotlin + Jetpack Compose, Gradle Kotlin DSL with a version catalog (`gradle/libs.versions.toml`)
- minSdk 29, targetSdk 35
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
3. `openspec-archive-change` merges the specs into `openspec/specs/` when done

Roadmap milestones map one-to-one to change names (see `docs/PROJECT_PLAN.md`). Don't write feature code without a change.

## Rules
- **Never distribute ROMs, BIOS files, or copyrighted game assets.** Catalog entries may only describe what the user must supply (`setup` field).
- **Controller-first UX:** every screen must be fully usable with the D-pad, A/B, and the shoulder buttons. Touch is optional.
- **Dual screen:** design for top screen = browse, bottom screen = details. Always provide a single-screen fallback.
- Catalog changes must validate against `catalog/schema.json`.

## Commands
Commands will be added here once `bootstrap-android-project` lands (expected: `./gradlew assembleDebug`, `./gradlew test`, `./gradlew lint`, `openspec validate --all`).
