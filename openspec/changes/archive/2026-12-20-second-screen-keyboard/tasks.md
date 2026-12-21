# Tasks

## 1. Implementation

- [x] 1.1 Add `FLAG_ALT_FOCUSABLE_IM` next to `FLAG_NOT_FOCUSABLE` on the details presentation window and document why in its KDoc (verify: `./gradlew assembleDebug lint testDebugUnitTest` passes)

## 2. Duo check

- [x] 2.1 On the Duo, press Y: the keyboard shows on the bottom screen above the details (verify: bottom-screen screenshot; `dumpsys window` shows the details window as `imeLayeringTarget` on display 2)
- [x] 2.2 Type on the bottom-screen keyboard: the top screen's search field fills and the grid filters (verify: top-screen screenshot)
- [x] 2.3 Close search with B, tap the bottom screen, press D-pad right: grid focus moves and the details follow (verify: screenshots of both screens)

## Workflow follow-up

- Archive the change on the branch, then open the PR.
