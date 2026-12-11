# Tasks

## 1. Release resolution

- [x] 1.1 Implement `release/GitHubResolver` (releases list, draft/prerelease rules, `assetPattern`, size, digest, published date, ETag with stored body, rate-limit detection). Verify with MockWebServer unit tests using a trimmed real GBADuo releases response: newest match, prerelease handling (KH Days style), 304 reuse, rate limit with reset time, and no matching asset.
- [x] 1.2 Implement `release/HtmlResolver` (href collection, resolution against the final URL, `apkPattern`/`versionPattern`, HEAD for size). Verify with MockWebServer tests using a PokeDaisy-like page: a relative link resolves to an absolute URL and the version is read, and a page without a match gives `PageChanged`.
- [x] 1.3 Implement `ReleaseRepository` (30-minute cache, ETag files in `filesDir/releases/`, typed errors) and wire it into `BrowseViewModel` (resolve the selected app on demand). Verify with unit tests: cache hits within 30 minutes, a refetch after, and errors mapped.
- [x] 1.4 Show the release row in `AppDetailsPane` ("v1.0.6 · Dec 6 · 45 MB", or the error in plain words). Verify with Robolectric tests for a resolved app and for each error message.

## 2. Installed state and primary action

- [x] 2.1 Implement `apps/InstalledApps` (installed versionName per catalog package, refreshed on resume) with `QUERY_ALL_PACKAGES`, plus pure `normalizeVersion` and `primaryAction`. Verify with unit tests against every real tag format in the catalog (`v1.0.6`, `1.7.0`, `android-0.1.5-beta14`, `2127.1`, `v9.0.2P2`) and every action outcome.
- [x] 2.2 Show A with the action in the header legend, the action button in the details, and make A run it (Open launches the app) on wide layouts and the Duo, and on the page in narrow layouts. Verify with Robolectric tests: the legend label follows focus, and A calls the action without moving focus.

- [x] 2.3 Installed badge on cards: a discreet marker on installed apps' cards, visible without focus, cards keep equal heights. Build two placements (beside the "2 screens" chip, and in a card corner), capture both on the Duo, keep the one the user picks. Verify with a Robolectric test (installed card has the marker, others don't, heights equal). Done: both placements built and captured on the Duo; the user deferred the choice (visual only), so `InstalledBadgePlacement` in AppCard.kt keeps both, set to beside the chip for now. The test checks the placement in use.

## 3. Downloads

- [x] 3.1 Add WorkManager (`work-runtime-ktx`, and `work-testing` for tests). Add the manifest permissions (`REQUEST_INSTALL_PACKAGES`, `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, `UPDATE_PACKAGES_WITHOUT_USER_ACTION`) and `SystemForegroundService` with type `dataSync`. Verify that `./gradlew assembleDebug lint` passes.
- [x] 3.2 Implement `install/InstallQueue` (JSON file, `StateFlow`, add, cancel, head). Verify with unit tests: order, cancelling a queued item, and surviving a new instance (persistence).
- [x] 3.3 Implement the download engine (OkHttp stream to `cacheDir/downloads`, progress callback, cancellation between chunks, size and SHA-256 checks). Verify with MockWebServer tests: progress values, a size mismatch, a digest mismatch, and a cancel that deletes the partial file.
- [x] 3.4 Implement `DownloadWorker` (unique `downloads` work with APPEND_OR_REPLACE, see design, foreground progress notification, loop over the queue, re-enqueued on start when the queue isn't empty) and the per-app `DownloadState`. Verify with a `work-testing` test that two queued items are processed in order, and with Robolectric that the card shows Queued and a percentage.
- [x] 3.5 Request `POST_NOTIFICATIONS` on the first download (Android 13+), and continue without it if denied. Verify on the Duo in 5.1. Done: asked on the first download (after the install permission), granted with the controller; downloads run either way.

## 4. Install

- [x] 4.1 Unknown-apps permission gate: a dialog (A opens the setting, B cancels), `ACTION_MANAGE_UNKNOWN_APP_SOURCES`, and the pending request enqueued on resume once allowed. Verify with a Robolectric test that the dialog shows when not allowed and the request is enqueued after allowing.
- [x] 4.2 `PackageInstaller` session in the worker (package-name check through `getPackageArchiveInfo`, `setRequireUserAction` for our own updates on API 31+), `InstallResultReceiver`, and `InstallEvents` (the confirmation launched by `MainActivity` when started, otherwise a notification). Map the failure codes to messages and delete the APK afterwards. Verify with unit tests for the failure mapping and the package-name check (a fixture APK built in the test setup or a stubbed `PackageInfo`).

## 5. Devices (Duo)

- [x] 5.1 First install of GBADuo from the grid with A: the permission dialog, the setting, back to Twinstall, the notification permission, the download progress on the card and in the details, and the system confirmation operated with the D-pad and A. Afterwards GBADuo is installed and the action becomes Open; A opens it. Capture both screens. Done on the Duo (Android 16): the dialog had focus on "Open setting"; in the system setting the D-pad first lands on its back arrow, and Tab (not D-pad down) reaches the toggle when sent through adb, so check the physical D-pad there; the install continued on return without a restart; GBADuo v1.0.6 installed with Twinstall as installer of record, APK deleted, A opened it.
- [x] 5.2 Queue and background: A on Duo Launcher and then on RetroDS, then Home while downloading. The notification shows progress, and the queue finishes in order. Install prompts appear when returning, or come through the notification. Done: Duo Launcher (72 MB) then RetroDS (11 MB) downloaded in order; prompts showed one after the other on return; with Twinstall in the background the FF7Recomp download finished and a "Tap to install" notification was posted (cleared on return). Found and fixed: progress notifications were updated on every percent (379 rate-limit violations); now at most every 500 ms. Cancelling a prompt shows "Install cancelled." and deletes the APK.
- [x] 5.3 Cancel: A during a download stops it, the partial file is deleted (checked with `run-as ls`), and the action returns to Install. Done: a 37 MB .part file existed mid-download; after A no file was left, the queue was empty and the action was Install again.
- [x] 5.4 Update: install GBADuo v1.0.5 with `adb install` from its GitHub release, check that the action is Update, run it, and check that v1.0.6 is installed. Note whether the confirmation was skipped (the installer of record is adb, so it should not be). Done: adb-installed v1.0.5 showed Update; the system asked for confirmation (installer of record was adb) and v1.0.6 was installed. Skipping the confirmation for Twinstall's own installs is not checked on the device yet.
- [x] 5.5 Failures: turn Wi-Fi off and check the resolution error in the details. If an app installed from another source with a different signature is available on the Duo, check the signature-conflict message; otherwise record that the mapping is covered by unit tests only. Done: with Wi-Fi off, RE2 Recomp showed "No internet connection…" and Install was dimmed in the details and the legend. No catalog app on the Duo is installed from a source with a different signature, so the conflict message is covered by unit tests only. Seen: Azahar installed by Obtainium reports 2127.1-vanilla, so it shows Update against tag 2127.1 (the known risk in design.md).

## 6. Docs

- [x] 6.1 Update `README.md` (installing and updating, permissions and why each one is needed, downloads in the background) and `docs/PROJECT_PLAN.md` (A in the controller mapping, and the `release/`, `install/` and `apps/` packages). Verify that `openspec validate --all` passes.

## Workflow follow-up

- Archive this change on the branch (`openspec-archive-change`) before merging, mark Milestone 5 done in `docs/PROJECT_PLAN.md`, push, and mark the PR ready.
