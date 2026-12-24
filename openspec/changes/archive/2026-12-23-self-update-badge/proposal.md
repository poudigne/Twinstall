# Proposal

## Why

A newer Twinstall release is only signalled by the Start legend text ("Menu · Twinstall update"), which is easy to miss among the other legend chips. A mark beside the version number in the header, where the user already looks for Twinstall's version, makes it visible at a glance.

Roadmap: Milestone 15, `self-update-badge` (a follow-up to the self-update work of Milestones 9 and 14).

## What Changes

- The browse header shows an update mark right after "Version X.Y.Z" whenever a newer Twinstall release is available. It uses the same condition as the existing Start legend ("Menu · Twinstall update"): Twinstall's primary action is Update for the current update channel.
- The mark is the same one installed catalog cards use for an update (filled circle with an up arrow), sized to the version text, with the content description "Update available".
- It disappears while the update downloads and installs, when the user is up to date, when the lookup failed, and when a nightly user is on the Stable channel with no newer release (no update is offered then).
- The Start legend and the About row keep their current texts.

Out of scope:
- Making the mark focusable or pressable: it is an indicator only; Start → About remains the way to update (controller-first, no new focus target in the header).
- Marks for catalog apps in the header, a count of pending updates, or animation.
- Any change to when Twinstall looks up its releases.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `self-update`: new requirement "Update mark in the header" (the existing "Update indicator" texts are unchanged).

## Impact

- `ui/browse/BrowseScreen.kt` (`Header`), `ui/browse/AppCard.kt` (`UpdateMark` takes a size).
- Tests: `SelfUpdateTest` (header mark shown / hidden).
- `docs/PROJECT_PLAN.md`: Milestone 15 row. README mention of the Start legend, if any.
