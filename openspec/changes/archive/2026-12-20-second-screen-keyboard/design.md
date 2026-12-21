# Design

## Context

The details on the second display are a `Presentation` window with `FLAG_NOT_FOCUSABLE`, so a tap on the bottom screen never moves key focus away from the grid (see the `dual-screen` spec). On the Duo the system puts the IME window on the bottom screen (display 2). Android stacks the IME just above the display's IME layering target, which must be a window that may use an input method. A `FLAG_NOT_FOCUSABLE` window cannot, so the layering target becomes the secondary home launcher underneath, and the details window covers the keyboard. `dumpsys input_method` reports the keyboard shown while nothing is visible.

## Goals / Non-Goals

**Goals:**
- The keyboard is visible and usable on the bottom screen while searching.
- The details window keeps never taking key focus.

**Non-Goals:**
- Moving the keyboard to the top screen, or a custom in-app keyboard.
- Changing the search flow itself.

## Decisions

- **Add `FLAG_ALT_FOCUSABLE_IM` alongside `FLAG_NOT_FOCUSABLE`.** With both flags, `WindowManager.LayoutParams.mayUseInputMethod()` is true, so the details window becomes the IME layering target on its display and the keyboard is stacked above it, while the window stays non-focusable. Verified on the Duo with `dumpsys window` (`imeLayeringTarget in display# 2` is the details window) and screenshots.
- **Alternative: hide the details window while the search is open.** Also deterministic, but the bottom screen loses the details (and flashes back on close) for no gain; kept as a fallback if the flag misbehaves on another firmware.

## Risks / Trade-offs

- [The keyboard covers the lower half of the details while typing] → Expected: nothing is being read while typing, and the details come back in full when the search closes.
- [Other dual-screen firmware places the IME differently] → The flag only matters when the IME is on the details' display; elsewhere it has no effect.
