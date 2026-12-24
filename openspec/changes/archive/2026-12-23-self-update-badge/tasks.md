# Tasks

## 1. Header mark

- [x] 1.1 Give `UpdateMark` a `diameter` parameter (default 22 dp, cards unchanged) and show it in `Header` after the version text when `selfUpdateAvailable`, tag `update-twinstall-self`. Verify: `./gradlew assembleDebug` builds.
- [x] 1.2 Tests in `SelfUpdateTest`: the mark exists beside the version when a newer release is resolved, and doesn't when up to date or while the update downloads. Verify: `./gradlew testDebugUnitTest --tests "*SelfUpdate*"` passes.

## 2. Docs and checks

- [x] 2.1 `docs/PROJECT_PLAN.md`: Milestone 15 row for `self-update-badge`; README line about the update indicator if one exists. Verify: the row renders in the roadmap table.
- [x] 2.2 Full CI command `./gradlew assembleDebug lint testDebugUnitTest` passes and `openspec validate --all` passes.
- [x] 2.3 On the Duo (dev build, which is older than the latest release so an update is offered): screenshot the top screen and confirm the mark sits beside "Version …" and reads clearly; after updating or with no newer release, it is gone.

## Workflow follow-up

- Archive the change on the branch, then open the PR.
