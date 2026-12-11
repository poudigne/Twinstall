## Why

In v1.0.0, pressing "Check for updates" in About gives no feedback. The check runs, but a forced lookup with a cached result never shows "Checking…", and when GitHub returns the same release About redraws identical text. The user can't tell whether anything happened.

## What Changes

- While a check started from About runs, About says "Checking for updates…" and the button reads "Checking…" (pressing it again does nothing). The checking state stays visible for at least a short moment, so a fast answer (GitHub's "not modified") still reads as a check.
- When it finishes, the status line ends with when it was checked: "Up to date. Checked at 8:51 PM." (in the device's time format). A newer release shows "Update to vX" as before.
- `ReleaseRepository` is unchanged; the checking state lives in the view model.

**Out of scope:** the catalog refresh on resume, About's visual design (the Start menu UI is to be reworked later).

## Capabilities

### New Capabilities
- None.

### Modified Capabilities
- `self-update`: "About" gains feedback for "Check for updates".

## Impact

- `BrowseViewModel` (checking state, check time), `SelfUpdateState`, `AboutDialog` and strings. Tests: Robolectric About test, view-model test.
