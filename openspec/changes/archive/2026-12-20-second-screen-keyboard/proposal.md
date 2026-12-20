# Proposal

## Why

On the Retroid Pocket Duo, pressing Y opens the search field but no keyboard appears. The Duo shows the on-screen keyboard on the bottom screen, and Twinstall's details window there is stacked above the keyboard, hiding it. Search is unusable without a hardware keyboard.

## What Changes

- The on-screen keyboard shows on the bottom screen, above the app details, while the search field has focus.
- The details window on the second display stays unable to take key focus, so a tap on the bottom screen still leaves the controller driving the grid.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `dual-screen`: adds a requirement that the on-screen keyboard is visible above the second display's details while typing.

## Impact

- `app/.../dualscreen/SecondScreenDetails.kt`: window flags of the details presentation.
- No catalog, schema or dependency changes. Single-screen devices are unaffected (no presentation window).
