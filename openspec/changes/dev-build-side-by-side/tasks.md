# Tasks

## 1. Build

- [x] 1.1 `applicationIdSuffix = ".dev"` for debug; debug manifest label "Twinstall Dev"; debug icon foreground with "DEV" and an amber background; `SelfUpdate.RELEASE_PACKAGE` for the self-update target and `isSelf`. Verify: `assembleDebug lint testDebugUnitTest` passes, and `aapt2 dump badging` of the debug APK shows the `.dev` package and the "Twinstall Dev" label.

## 2. Devices (Duo)

- [x] 2.1 Install the debug build next to the release v1.0.0: both appear in the launcher, the dev one with its DEV icon; the release keeps its settings. Capture the launcher. Done: `pm list packages` shows both `io.github.poudigne.twinstall` (release v1.0.0, untouched) and `io.github.poudigne.twinstall.dev`; the launcher shows "Twinstall Dev" with the amber DEV icon.

## 3. Docs

- [x] 3.1 README (dev builds install beside the release; the debug broadcast command with the `.dev` package) and CLAUDE.md (adb commands). `openspec validate --all` passes.
