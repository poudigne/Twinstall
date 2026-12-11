# Tasks

## 1. App

- [x] 1.1 `BrowseViewModel`: `SelfCheck` state (checking, checkedAt), `checkSelf()` sets checking, resolves with `force = true`, waits for at least 600 ms in total, records the time; ignored while checking. `SelfUpdateState` gains `checking` and `checkedAt`. Verify with a view-model test (checking during, time after, second press ignored). Done.
- [x] 1.2 `AboutDialog`: "Checking for updates…" and a disabled "Checking…" button while checking; "Checked at <time>." appended after. Verify with a Robolectric test (up to date → press → Checking… → Up to date. Checked at …). Done.

## 2. Devices (Duo)

- [x] 2.1 On the Duo: Start → About → A on "Check for updates" shows "Checking…", then "Up to date. Checked at <time>.". (The installed release build has a different key, so check on a debug build installed after uninstalling it, then reinstall the release.) Done on the Duo with the dev build (installed beside the release, see dev-build-side-by-side): A on Check for updates showed "Checking for updates…" with the button reading "Checking…", then "Up to date. Checked at 4:07 PM." with the button back.

## 3. Docs

- [x] 3.1 README (About: "Check for updates" shows when it last checked). `openspec validate --all` passes. Done.
