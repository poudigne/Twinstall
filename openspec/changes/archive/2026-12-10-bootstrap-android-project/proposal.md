# Proposal

## Why

Twinstall has a plan but no code, repository or build. Every later milestone (catalog, browsing UI, dual screen, install, updates) needs a runnable Android app, a public GitHub repo, and CI that catches broken builds before they merge. This is **Milestone 1** of `docs/PROJECT_PLAN.md`.

## What Changes

- Create the Android project: Gradle Kotlin DSL, version catalog (`gradle/libs.versions.toml`), Gradle wrapper, and a single `app` module using Jetpack Compose.
- App identity: application ID `io.github.poudigne.twinstall`, name "Twinstall", minSdk 29, targetSdk 36 (compileSdk 37.2).
- A minimal Compose shell: one screen with the app name and version, a Material 3 dark theme, and a focusable element so controller input works from launch.
- A sample unit test, so the test pipeline has something to run.
- Initialize git with a `.gitignore` for Android/Gradle/IDE files. Create the **public** repo `poudigne/Twinstall` and push `main`.
- GitHub Actions workflow: on pull requests and pushes to `main`, run `assembleDebug`, `lint` and `testDebugUnitTest`, and upload the debug APK and lint report as artifacts.
- Local toolchain setup on the dev machine (JDK 17 + Android SDK 36). Nothing is installed yet.

**Out of scope:** catalog feed and schema (Milestone 2), real screens and navigation (Milestone 3), dual-screen support (Milestone 4), networking, install and update logic, release signing and publishing (Milestone 8), branch protection rules, and app icon artwork beyond the default adaptive icon.

## Capabilities

### New Capabilities
- `app-shell`: what the installed app is (identity, supported Android versions) and what it shows and accepts on launch, including controller input.
- `continuous-integration`: the automated checks that run on every pull request and push to `main`, and what they produce.

### Modified Capabilities
None. No specs exist yet.

## Impact

- New: `settings.gradle.kts`, `build.gradle.kts`, `gradle/` (wrapper + version catalog), `app/`, `.github/workflows/ci.yml`, `.gitignore`, `README.md`.
- Updates `CLAUDE.md` "Commands" with the real build/test commands.
- External: creates the GitHub repo `poudigne/Twinstall`. Pushing workflow files needs the `workflow` scope on the `gh` token, which the current token lacks.
- Dev machine: installs Android Studio (bundles a JDK) and Android SDK platform 36.
