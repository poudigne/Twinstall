# Tasks

## 1. Settings and token

- [x] 1.1 `settings/Settings`: SharedPreferences-backed `updateInterval` (OFF, H6, H12, H24; default H24), `githubToken`, and `tokenRejected` as StateFlows. Changing the token clears `tokenRejected`. Verify with a Robolectric test: defaults, persistence across instances, and that clearing the token works.
- [x] 1.2 `GitHubResolver` token: an `Authorization: Bearer` header when set, and on a 401 report it and retry once without the token. Wire it from `Settings` in `TwinstallApplication`. Verify with MockWebServer tests: the header is sent, the 401 retry succeeds anonymously and reports the rejection, and nothing is sent without a token.

## 2. Background check

- [x] 2.1 `updates/UpdateChecker`: refresh the catalog, installed apps and tracking, resolve the installed apps, and return the found updates. Verify with a unit test using fake sources: an outdated app is found, up-to-date and uninstalled apps are not.
- [x] 2.2 `UpdateNotifier`: the `updates` channel, deduplication (`newUpdates(previous, found)`) stored in SharedPreferences, one summary notification listing the current updates, nothing without permission, and a tap that opens the Installed tab. Verify with unit tests for deduplication (new, same, newer, dropped) and a Robolectric test that a notification is posted with the right text and is not posted again for the same releases.
- [x] 2.3 `UpdateCheckWorker` and `UpdateSchedule` (unique periodic work, UPDATE policy, network and battery-not-low constraints, Off cancels), applied at app start and on interval change. Verify with a work-testing test: the worker runs the checker and notifier and succeeds, and the schedule enqueues or cancels by interval.
- [x] 2.4 Open the Installed tab from the notification: the `open_tab` extra, `singleTop`, handled in `onCreate` and `onNewIntent`. Verify with a Robolectric test that the intent selects INSTALLED.

## 3. UI

- [x] 3.1 Start opens the Twinstall menu (Settings, Close), with the "Start Menu" legend. Verify with a Robolectric test: Start opens the menu, B closes it, and the legend.
- [x] 3.2 Settings dialog: the interval row cycles and persists and reschedules, the token row opens the token dialog (save, clear, cancel; shows Not set, Set or Rejected), and the notifications row opens Android's settings. Verify with Robolectric tests for the first row focused, cycling, the token states, and the notifications intent. Done. The token dialog's text field can't be laid out in a dialog window under Robolectric's legacy graphics (it never settles); the Robolectric test covers the token states through the settings actions, and entering, saving and clearing a token was checked on the Duo (4.2).

## 4. Devices (Duo)

- [x] 4.1 Make GBADuo outdated (adb-install v1.0.5) and force the periodic job (`adb shell cmd jobscheduler run -f`). Check the notification ("1 update available", GBADuo v1.0.6), that tapping it opens Twinstall on the Installed tab, and that forcing the job again posts nothing new. Capture. Done on the Duo. WorkManager won't run periodic work before its time even when JobScheduler forces the job, so a debug-only receiver runs the same worker now (`adb shell am broadcast -n io.github.poudigne.twinstall/.updates.DebugCheckNowReceiver`; in `src/debug`, not in release builds). With GBADuo 1.0.5 installed it posted "1 update available / GBADuo v1.0.6" on the `updates` channel; tapping it opened Twinstall on the Installed tab; a second run posted nothing.
- [x] 4.2 Start, then Settings with the controller: cycle the interval (check `dumpsys jobscheduler` reflects it, and Off cancels it), open the notifications row and come back. Capture both screens. Done: Start, then A on Settings with the first row focused; cycling showed Off (no job scheduled), 6 h (job at +6h) and back to 24 h (+24h). Token: typed, saved (row "Set", only a masked field ever), a lookup with this invalid token got 401, fell back to anonymous and showed "Rejected by GitHub"; then cleared with D-pad and A. Notifications row opened Android's notification settings for Twinstall; B came back. Found and fixed: a password manager's autofill popup (LastPass) took key focus from the token dialog (autofill is now off for it), and D-pad down from the field moved focus in the screen behind (the dialog read the activity's focus manager).

- [x] 4.3 Skipped releases (from Milestone 6's "Skip this version", merged in): `UpdateChecker` reads the skips and leaves skipped releases out. Verify with a unit test: a skipped release isn't found, the next one is. Done.

## 5. Docs

- [x] 5.1 `README.md` (background checks, the notification, Settings, the token and how to create one) and `docs/PROJECT_PLAN.md` (Start in the controller mapping, and the `updates/` and `settings/` packages). Verify that `openspec validate --all` passes.

## Workflow follow-up

- Leave the change unarchived for the user's review (they asked not to archive). After review: archive on the branch, mark Milestone 7 done, and mark the PR ready.
