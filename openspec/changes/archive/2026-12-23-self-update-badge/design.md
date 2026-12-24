# Design

## Context

`Header` in `BrowseScreen.kt` already receives `selfUpdateAvailable` (from `SelfUpdateState.updateAvailable`, true when Twinstall's primary action is Update) to choose the Start legend text. Catalog cards draw their update mark with `UpdateMark(appId)` in `AppCard.kt`: a 22 dp Canvas circle in `primary` with an `onPrimary` arrow, test tag `update-<appId>`.

## Goals / Non-Goals

**Goals:**
- One source of truth: the header mark, the Start legend and the About row follow the same `updateAvailable`.
- Visually the same mark as on cards, so users already know its meaning.

**Non-Goals:**
- No new state, view-model field, or resolution logic.

## Decisions

- **Reuse `UpdateMark`, add a `diameter` parameter (default 22 dp).** The header uses about 16 dp so the circle matches the `labelMedium` version text height without making the header row taller. Alternative: a Material icon; rejected because the project has no icon dependency and the cards' mark already exists.
- **Placement:** in the header `Row`, after the version `Text`, with a 6 dp gap, vertically centred. Test tag `update-twinstall-self` (from `SelfUpdate.ID`), content description from `badge_update` ("Update available").
- **Not focusable, no click.** The header has no focus targets today; Start → About is the update path and the legend already says so. Touch users can still open Start's menu as before.
- **Single-screen / narrow layouts:** the version text and the mark are in the same `Row` in every layout; on narrow screens the status line already moves to its own line, so the extra 22 dp fits. Controller-only input is unaffected since nothing new is focusable.

## Risks / Trade-offs

- [The mark's 16 dp circle may read small on the Duo's top screen] → check on the Duo; bump to 18 dp if it doesn't read clearly.
- [A nightly user on Stable might expect a mark] → no update is offered then (Android can't downgrade), so no mark is correct; About explains it.
