# Tasks

## 1. Local toolchain

- [x] 1.1 Install Android Studio (`winget install Google.AndroidStudio`), complete first-run setup, and install SDK Platform 35, Build-Tools 35 and Platform-Tools. Verify that `"%LOCALAPPDATA%\Android\Sdk\platform-tools\adb" version` and the bundled JBR `java -version` (17+) both run.
- [x] 1.2 Set user env vars `ANDROID_HOME` (SDK path) and `JAVA_HOME` (Android Studio `jbr`), and add `platform-tools` to PATH. Verify by restarting Claude Code and running `adb version` and `java -version` from Bash.

## 2. Git and GitHub repository

- [ ] 2.1 Add `.gitignore` (Gradle, build outputs, `local.properties`, `.idea/`, `*.iml`, `*.jks`, `*.keystore`, `.DS_Store`). Run `git init -b main` and commit the existing `CLAUDE.md`, `docs/` and `openspec/`. Verify with `git log --oneline` (1 commit) and `git status` (clean).
- [ ] 2.2 Create the public repo with `gh repo create poudigne/Twinstall --public --source . --push --description "..."`. Verify with `gh repo view poudigne/Twinstall --json visibility,defaultBranchRef` (PUBLIC, main).
- [ ] 2.3 Create branch `bootstrap-android-project` for the rest of this change. Verify with `git branch --show-current`.

## 3. Gradle project skeleton

- [ ] 3.1 Write `settings.gradle.kts`, root `build.gradle.kts`, `gradle.properties` (AndroidX, parallel, caching, non-transitive R) and `gradle/libs.versions.toml`, using the latest stable AGP/Kotlin/Compose-BOM versions checked against the official compatibility tables.
- [ ] 3.2 Generate the Gradle wrapper using a Gradle distribution downloaded to the scratchpad (not the repo), with `distributionSha256Sum` set. Verify that `./gradlew --version` runs from the repo root.
- [ ] 3.3 Write `app/build.gradle.kts`: namespace and applicationId `io.github.poudigne.twinstall`, compileSdk/targetSdk 35, minSdk 29, versionCode 1, versionName "0.1.0", Compose and BuildConfig enabled, JVM toolchain 17, lint `abortOnError = true`. Verify that `./gradlew :app:help` configures without errors.

## 4. App shell

- [ ] 4.1 Add `AndroidManifest.xml` (label "Twinstall", default adaptive launcher icon, `MainActivity` as the only LAUNCHER activity) and `TwinstallTheme` (Material 3 dark). Verify that `./gradlew assembleDebug` succeeds.
- [ ] 4.2 Implement `HomeScreen`, showing "Twinstall", the version label from `BuildConfig.VERSION_NAME`, and one element that takes focus at launch with a visible focus border. Put version-label formatting in a pure function. Verify that `./gradlew assembleDebug` succeeds.
- [ ] 4.3 Add a JUnit test for the version-label function. Verify that `./gradlew testDebugUnitTest` passes and that a deliberately broken assertion makes it fail (then revert).
- [ ] 4.4 Run `./gradlew lint` and fix or justify every error. Verify that lint exits 0 and its report shows 0 errors.
- [ ] 4.5 On-device/emulator check: install on an API 35 emulator (and the Duo if connected) with `adb install -r`. Confirm the launcher shows "Twinstall", the version is visible, the D-pad shows focus without touch, and B/Back exits. If B doesn't exit on the Duo, add an explicit key mapping and re-check. Also install on an API 29 emulator to confirm minSdk.

## 5. Continuous integration

- [x] 5.1 Ask the user to run `gh auth refresh -h github.com -s workflow`. Verify that `gh auth status` lists the `workflow` scope.
- [ ] 5.2 Write `.github/workflows/ci.yml` (pull_request + push on main, concurrency cancel, `contents: read`, setup-java Temurin 17, setup-gradle, `./gradlew assembleDebug lint testDebugUnitTest`, upload the APK artifact and, with `if: always()`, the lint and test reports). Verify that the YAML parses (e.g. `python -c "import yaml,sys;yaml.safe_load(open(sys.argv[1]))"`).
- [ ] 5.3 Commit, push the branch and open a PR to `main` with `gh pr create`. Verify with `gh pr checks --watch` that CI passes and the run offers the APK, lint and test artifacts.
- [ ] 5.4 Negative check: push a temporary commit with a failing test and confirm CI fails on the PR and the test report artifact is still uploaded. Then revert it and confirm CI is green again.

## 6. Documentation

- [ ] 6.1 Add `README.md` (what Twinstall is, status, how to build, link to `docs/PROJECT_PLAN.md`) and replace the `CLAUDE.md` "Commands" section with the real commands. Verify that every documented command runs as written.
- [ ] 6.2 Mark Milestone 1 as in review in `docs/PROJECT_PLAN.md`, and confirm `openspec validate bootstrap-android-project --strict` passes.

## Workflow follow-up

- The user reviews and merges the PR (Claude does not merge).
- After the merge, archive the change with `openspec-archive-change` and mark Milestone 1 done in `docs/PROJECT_PLAN.md`.
