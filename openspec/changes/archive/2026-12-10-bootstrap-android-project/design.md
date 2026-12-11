# Design

## Context

The repo has only `CLAUDE.md`, `docs/PROJECT_PLAN.md` and `openspec/`. It has no git, no Gradle project and no remote. The dev machine (Windows 11) has git 2.56 and `gh` 2.106.1, logged in as `poudigne` with scopes `repo, read:org, gist`. It has **no JDK and no Android SDK**. See proposal.md for why this change exists and specs/ for the required behavior.

## Goals / Non-Goals

**Goals:**
- A build layout that later milestones can extend without restructuring.
- The same build commands locally and in CI, through the Gradle wrapper.
- CI that stays fast, so it doesn't slow down every PR.

**Non-Goals:**
- Multi-module split (`:core`, `:feature-*`). We'll revisit when the app grows past about 10k lines.
- Release builds, signing, R8 tuning (Milestone 8).
- Instrumented tests or an emulator in CI. Device checks stay manual for now.
- Static analysis beyond Android lint (ktlint/detekt can come later).

## Decisions

### Toolchain: Android Studio on the dev machine
Install Android Studio (`winget install Google.AndroidStudio`). It bundles a JDK (JBR 17+), the SDK manager and the emulator. Milestone 4 needs the emulator's simulated secondary display. Set `JAVA_HOME` to the bundled JBR and `ANDROID_HOME` to `%LOCALAPPDATA%\Android\Sdk`, then install build-tools and the API 36 emulator image (AGP installs the compile platform itself).
- *Alternative:* Temurin JDK 17 plus the command-line SDK tools only. Lighter, but we'd still need the emulator, and it means more manual PATH setup.

### Build: Gradle Kotlin DSL, version catalog, single module
- `settings.gradle.kts` uses `dependencyResolutionManagement` with `google()` and `mavenCentral()` and declares `:app`.
- All plugin and library versions go in `gradle/libs.versions.toml`, with no inline versions.
- Use the latest stable AGP, Kotlin (with the Compose compiler Gradle plugin `org.jetbrains.kotlin.plugin.compose`), and Compose BOM at implementation time. Check them against the official release notes, and record the chosen versions in the catalog only.
- Bytecode target 17 via `compileOptions`, with no JVM toolchain. Gradle runs on Android Studio's bundled JBR (JDK 25, found at implementation time), and CI uses Temurin 25 to match.
- `compileSdk` 37.2 (`release(37) { minorApiLevel = 2 }`), because current AndroidX/Compose require at least 37.1. `targetSdk` is 36 as the spec requires, matching the Duo (Android 16). AGP auto-installs the platform.
- AGP 9 has built-in Kotlin, so only the Compose compiler plugin is applied.
- The Gradle wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/*`) is committed. We generate it once with a downloaded Gradle distribution, run from a scratch directory outside the repo, and `distributionSha256Sum` pins the wrapper's download.
- *Alternative:* Android Studio's "New Project" wizard. Faster, but it adds template noise (example instrumented tests, unused themes) and isn't reproducible from the CLI.

### App shell
- `MainActivity` (a `ComponentActivity`) is the only `LAUNCHER` activity and calls `setContent { TwinstallTheme { HomeScreen() } }` with edge-to-edge enabled.
- `TwinstallTheme` is a Material 3 dark theme. Handhelds are mostly used in dim settings, and a fixed dark scheme keeps screenshots consistent. Dynamic color is off for now.
- `HomeScreen` shows "Twinstall" and `BuildConfig.VERSION_NAME` (`buildFeatures.buildConfig = true`). It has one focusable button-like element that calls `FocusRequester.requestFocus()` on first composition and draws a visible focus border. This sets the controller-first pattern that Milestone 3 will build on.
- **Controller input:** Android turns `KEYCODE_BUTTON_B` into Back when an app doesn't handle it. We use that default instead of custom key handling, and confirm it on the device. If the Duo doesn't do this, we add an explicit `onKeyEvent` mapping in the same task.
- **Single screen / second screen:** the shell runs only on the default display. Nothing uses the second display until Milestone 4, so single-screen devices behave the same as the Duo.
- `versionCode = 1`, `versionName = "0.1.0"`. Release versioning comes in Milestone 8.

### Tests
- JUnit 4 is the unit test framework (AGP default). One test in `app/src/test` covers a small pure function (e.g. formatting the version label), so `testDebugUnitTest` checks something real.
- Lint config: `abortOnError = true`, `warningsAsErrors = false`. `lint.xml` stays at the defaults, plus any justified suppressions.

### Git and GitHub
- `git init -b main`. The first commit on `main` holds the existing docs and openspec files plus `.gitignore`. Create the repo with `gh repo create poudigne/Twinstall --public --source . --push`.
- This change is implemented on branch `bootstrap-android-project` and merged through a PR, so the new CI checks itself before merging.
- The `gh` token lacks the `workflow` scope, which GitHub requires to push `.github/workflows/*`. The user runs `gh auth refresh -h github.com -s workflow` once before the workflow file is pushed.

### CI: one GitHub Actions job
`.github/workflows/ci.yml` on `ubuntu-latest`:
1. `actions/checkout`
2. `actions/setup-java` (Temurin 25, matching the local JBR)
3. `gradle/actions/setup-gradle`, which adds caching and validates the wrapper
4. `./gradlew assembleDebug lint testDebugUnitTest --stacktrace`
5. `actions/upload-artifact` for the APK (`app/build/outputs/apk/debug/*.apk`), and for lint and test reports with `if: always()`

Triggers are `pull_request` (branches: main) and `push` (branches: main). `concurrency` cancels superseded runs on the same ref. Permissions are `contents: read`. Actions are pinned to major versions.
- *Alternative:* separate jobs for build, lint and test. That gives clearer red/green status but triples setup time, and one job is enough at this size.

## Risks / Trade-offs

- [Latest-stable versions drift or clash, such as AGP vs. Gradle vs. Kotlin] → Use the official compatibility tables, and confirm `./gradlew assembleDebug` locally before pushing.
- [The Duo doesn't map BUTTON_B to Back] → Check on the device in the verification task. The fix is a small key handler.
- [Public repo exposes anything committed] → `.gitignore` covers `local.properties`, `*.jks`/`*.keystore` and `.idea/`. Signing secrets only arrive in Milestone 8, through repo secrets.
- [CI minutes] → Public repos get free Actions minutes. Gradle caching keeps runs short.

## Migration Plan

This is a greenfield project, so there's nothing to migrate. Rollback means deleting the branch or closing the PR. `main` keeps only the docs commit until the PR merges.
