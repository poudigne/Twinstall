# Design

## Context

- **Built in Milestones 5 and 6:**
  - `ReleaseRepository` (GitHub and HTML resolvers, cache, ETags).
  - `InstalledApps`, `TrackedInstalls` and `updateAvailable()`.
  - WorkManager, already used for downloads.
  - `POST_NOTIFICATIONS`, asked on the first download, and `InstallNotifications` with the `downloads` and `installs` channels.
  - The Select menu pattern (`AppMenuDialog`, `dialogButton`).
- **`CatalogRepository.refresh()`** loads the saved copy, then fetches, so a background worker can get the catalog without the UI.
- **Milestone 9** (v1.1) plans a sort and filter panel on Start or Select. Select became "More" in Milestone 6, so Start must stay extensible.
- **Planned while the user was away**, stacked on Milestone 6. Decisions below are recorded for review.

## Goals / Non-Goals

**Goals:**
- Updates are noticed without opening Twinstall.
- No notification spam: each release is notified once.
- A controller-usable Settings screen.
- An optional token, so heavy users or shared networks don't hit GitHub's limit.

**Non-Goals:**
- Automatic background installs.
- Per-app preferences.
- Sort and filter.

## Decisions

### Checker shared by UI and worker
- `updates/UpdateChecker` does one pass:
  1. `catalogRepository.refresh()` (saved copy on failure).
  2. `installedApps.refresh(catalog packages)`.
  3. `trackedInstalls.prune`.
  4. For each installed catalog app, `releaseRepository.resolve(app)` and `updateAvailable(...)`.
- It returns `List<FoundUpdate(appId, name, version)>`.
- It lives in `updates/` and uses the application singletons (`TwinstallApplication`).

### Worker and schedule
- **`UpdateCheckWorker`** (`CoroutineWorker`): runs the checker, then `UpdateNotifier.notifyNew(found)`. It returns `Result.success()`; on an exception it returns `retry()` (WorkManager backoff).
- **`UpdateSchedule.apply(context, interval)`:**
  - `enqueueUniquePeriodicWork("update-check", UPDATE, PeriodicWorkRequest(interval))` with constraints: network connected, battery not low.
  - `Off` cancels the unique work.
  - It's called in `TwinstallApplication.onCreate` (idempotent thanks to UPDATE) and whenever Settings changes the interval.
  - The initial delay equals the interval, so the first check doesn't run right at launch; the browser already checks at launch.
- **Intervals:** `OFF, H6, H12, H24`, default `H24`. WorkManager's minimum is 15 minutes, so all are valid.

### Notification and deduplication
- **`UpdateNotifier`:**
  - New channel `updates` ("App updates", default importance).
  - `notifyNew(found)` loads `notified` (appId to version, stored in SharedPreferences as JSON).
  - New entries are those whose version differs from the stored one. If any, it posts or replaces one notification (fixed id) listing all current updates, not only the new ones, so the list stays complete.
  - It then stores the current map. Apps no longer in `found` (updated or uninstalled) drop out.
  - Nothing is posted without permission; the map is still updated, so allowing notifications later doesn't replay old updates.
- **Tap:**
  - A `PendingIntent` to `MainActivity` with extra `open_tab=installed`.
  - `MainActivity` reads it in `onCreate` and `onNewIntent` and calls `viewModel.selectCategory(INSTALLED)`. `launchMode="singleTop"` makes `onNewIntent` work when Twinstall is already open.

### Settings store
- **`settings/Settings`:** a small class on SharedPreferences (`settings`), with `StateFlow`s for:
  - `updateInterval`
  - `githubToken: String?`
  - `tokenRejected: Boolean`
- **Why SharedPreferences, not DataStore:** three values, no new dependency.
- **The token** is stored in app-private storage. Android's app sandbox protects it, and the risk of plain storage on a personal handheld is low.
  - It's never logged, and the UI only shows "Set".
  - *Alternative:* the Android Keystore with encryption. That's more code for a token the user can revoke at any time; the risk is noted.

### Token in requests
- `GitHubResolver` takes `token: () -> String?`.
  - With a token, it adds `Authorization: Bearer <token>`.
  - On a 401 with a token, it calls `onTokenRejected()` (which sets `tokenRejected`) and retries once without it.
  - Changing the token clears `tokenRejected`.
- **ETag cache:** files keyed by repo are shared between authenticated and anonymous responses. GitHub's ETags are the same for both, and the release lists are public.

### UI: Start menu and Settings
- **Start:** `Key.ButtonStart` in the root key handler (key-up, both halves consumed) opens `TwinstallMenuDialog`. It reuses the AppMenu pattern: title "Twinstall", rows (Settings), and B or "Close". Milestone 9 adds rows here.
- **`SettingsDialog`:** a Compose `Dialog` (full-width card on the top screen) with three rows. Each row is a `dialogButton` showing label and value. The first row gets focus, and the D-pad moves between rows.
  - **Interval row:** A cycles to the next value.
  - **Token row:** A opens `TokenDialog`, a text field (on-screen keyboard or paste) with Save, Clear and Cancel; B cancels.
  - **Notifications row:** A opens `Settings.ACTION_APP_NOTIFICATION_SETTINGS`.
- **Legend:** "Start Menu" in the header, always enabled.

### Tests
- **Unit:**
  - Deduplication (`newUpdates(previous, found)`): new, same, newer, dropped.
  - `UpdateSchedule` intervals mapping.
  - `Settings` persistence (Robolectric SharedPreferences).
  - `GitHubResolver` token: MockWebServer checks the header, and the 401 retry without the token.
- **Worker:** `TestListenableWorkerBuilder` with a fake checker: the notifier gets the found updates, and success is returned.
- **Robolectric UI:**
  - Start opens the menu; A on Settings opens Settings with the first row focused.
  - A on the interval row cycles it and persists.
  - The token row shows "Set" after saving.
  - The "Start Menu" legend.
  - The notification intent selects the Installed tab.
- **Duo:**
  - Make an app outdated (adb-install an old GBADuo).
  - Run the periodic job now (`adb shell cmd jobscheduler run -f`).
  - Check the notification and that tapping it opens the Installed tab.
  - Run it again: no new notification.
  - Settings with the controller.

## Single screen and controller-only input

- The menu and Settings are dialogs on the window with key focus (the top screen on the Duo), driven with the D-pad, A and B.
- **Text entry:** the token needs the on-screen keyboard. It's optional and rare, and paste works.

## Risks / Trade-offs

- **[The Retroid ROM may limit background jobs (battery optimizations)]** → WorkManager uses JobScheduler with its own constraints. Checked on the Duo by forcing the job. Real-world timing can't be verified in one session.
- **[Token in plain app-private preferences]** → Acceptable for a revocable token on a personal device. Noted for the user's review.
- **[Notifications muted by the user]** → Checks still run, and the Installed tab shows updates.
- **[Many installed apps on GitHub]** → One request per app per check, mostly 304s (free).
