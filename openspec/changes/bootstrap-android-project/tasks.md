# Tasks

## 1. Local toolchain

- [x] 1.1 Install Android Studio (`winget install Google.AndroidStudio`), complete first-run setup, and install SDK Platform 35, Build-Tools 35 and Platform-Tools. Verify that `"%LOCALAPPDATA%\Android\Sdk\platform-tools\adb" version` and the bundled JBR `java -version` (17+) both run.
- [x] 1.2 Set user env vars `ANDROID_HOME` (SDK path) and `JAVA_HOME` (Android Studio `jbr`), and add `platform-tools` to PATH. Verify by restarting Claude Code and running `adb version` and `java -version` from Bash.

## 2. Git and GitHub repository

- [x] 2.1 Add `.gitignore` (Gradle, build outputs, `local.properties`, `.idea/`, `*.iml`, `*.jks`, `*.keystore`, `.DS_Store`). Run `git init -b main` and commit the existing `CLAUDE.md`, `docs/` and `openspec/`. Verify with `git log --oneline` (1 commit) and `git status` (clean).
- [x] 2.2 Create the public repo with `gh repo create poudigne/Twinstall --public --source . --push --description "..."`. Verify with `gh repo view poudigne/Twinstall --json visibility,defaultBranchRef` (PUBLIC, main).
- [x] 2.3 Create branch `bootstrap-android-project` for the rest of this change. Verify with `git branch --show-current`.

## 3. Gradle project skeleton

- [x] 3.1 Write `settings.gradle.kts`, root `build.gradle.kts`, `gradle.properties` (AndroidX, parallel, caching, non-transitive R) and `gradle/libs.versions.toml`, using the latest stable AGP/Kotlin/Compose-BOM versions checked against the official compatibility tables.
- [x] 3.2 Generate the Gradle wrapper using a Gradle distribution downloaded to the scratchpad (not the repo), with `distributionSha256Sum` set. Verify that `./gradlew --version` runs from the repo root.
- [x] 3.3 Write `app/build.gradle.kts`: namespace and applicationId `io.github.poudigne.twinstall`, compileSdk/targetSdk 35, minSdk 29, versionCode 1, versionName "0.1.0", Compose and BuildConfig enabled, JVM toolchain 17, lint `abortOnError = true`. Verify that `./gradlew :app:help` configures without errors.

## 4. App shell

- [x] 4.1 Add `AndroidManifest.xml` (label "Twinstall", default adaptive launcher icon, `MainActivity` as the only LAUNCHER activity) and `TwinstallTheme` (Material 3 dark). Verify that `./gradlew assembleDebug` succeeds.
- [x] 4.2 Implement `HomeScreen`, showing "Twinstall", the version label from `BuildConfig.VERSION_NAME`, and one element that takes focus at launch with a visible focus border. Put version-label formatting in a pure function. Verify that `./gradlew assembleDebug` succeeds.
- [x] 4.3 Add a JUnit test for the version-label function. Verify that `./gradlew testDebugUnitTest` passes and that a deliberately broken assertion makes it fail (then revert).
- [x] 4.4 Run `./gradlew lint` and fix or justify every error. Verify that lint exits 0 and its report shows 0 errors.
- [x] 4.5 On-device/emulator check: install on an API 36 emulator (and the Duo if connected) with `adb install -r`. Confirm the launcher shows "Twinstall", the version is visible, the D-pad shows focus without touch, and B/Back exits. If B doesn't exit on the Duo, add an explicit key mapping and re-check. Also install on an API 29 emulator to confirm minSdk.
  - 2026-12-10, Duo (Android 16 / API 36, build `sun`): passed. Installed with `adb install -r`. Label "Twinstall" and "Version 0.1.0" are visible on the top screen, the D-pad shows the focus border with no touch, and the physical B button exits to the launcher, so no extra key mapping is needed. Re-checked after the targetSdk 36 bump (predictive back on by default): same result, and B still exits.
  - 2026-12-10, emulators (WHPX): passed on the `Pixel_9` AVD (API 36.0, Google Play x86_64) and the `Pixel_4` AVD (API 29, Google Play x86). On both, the app installs and launches, shows the name and version, shows the focus border after a D-pad press, and gamepad B returns to the launcher.
  - Fix found during this check: with the system in light mode, the status bar icons were dark on our dark background. `MainActivity` now passes `SystemBarStyle.dark` for both bars. Re-checked on API 29: light icons, and the navigation bar is transparent.
- [x] 4.6 Raise `targetSdk` from 35 to 36, because the Duo runs Android 16, and update the spec, design, proposal, `openspec/config.yaml`, `CLAUDE.md`, `README.md` and `docs/PROJECT_PLAN.md` to match. Verify that `./gradlew assembleDebug lint testDebugUnitTest` passes, lint reports no issues (`OldTargetApi` stays suppressed because compileSdk is 37), and the Duo check in 4.5 still passes.

## 5. Continuous integration

- [x] 5.1 Ask the user to run `gh auth refresh -h github.com -s workflow`. Verify that `gh auth status` lists the `workflow` scope.
- [x] 5.2 Write `.github/workflows/ci.yml` (pull_request + push on main, concurrency cancel, `contents: read`, setup-java Temurin 25, setup-gradle, `./gradlew assembleDebug lint testDebugUnitTest`, upload the APK artifact and, with `if: always()`, the lint and test reports). Verify that GitHub accepts the workflow and starts a run on push.
- [x] 5.3 Commit, push the branch and open a PR to `main` with `gh pr create`. Verify with `gh pr checks --watch` that CI passes and the run offers the APK, lint and test artifacts.
- [x] 5.4 Negative check: push a temporary commit with a failing test and confirm CI fails on the PR and the test report artifact is still uploaded. Then revert it and confirm CI is green again.

## 6. Documentation

- [x] 6.1 Add `README.md` (what Twinstall is, status, how to build, link to `docs/PROJECT_PLAN.md`) and replace the `CLAUDE.md` "Commands" section with the real commands. Verify that every documented command runs as written.
  - 2026-12-10: ran every command in the README and `CLAUDE.md` (the CI command, then `assembleDebug`, `testDebugUnitTest`, `lint` and `adb install -r` one at a time, plus `openspec validate --all`). All passed.
- [x] 6.2 Mark Milestone 1 as in review in `docs/PROJECT_PLAN.md`, and confirm `openspec validate bootstrap-android-project --strict` passes.

## Workflow follow-up

- The user reviews and merges the PR (Claude does not merge).
- After the merge, archive the change with `openspec-archive-change` and mark Milestone 1 done in `docs/PROJECT_PLAN.md`.
