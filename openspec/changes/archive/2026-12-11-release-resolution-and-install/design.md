# Design

## Context

- **Already built:**
  - Browsing (Milestones 3 and 4): `BrowseViewModel`, `BrowseScreen`, `AppDetailsPane`, and the second screen.
  - A is reserved for installing, and `TwinstallApplication.httpClient` is a shared OkHttp client.
  - The catalog's two source types are defined in `catalog-format`. `catalog/tools/check_sources.py` already implements the resolution rules in Python.
- **Not there yet:** persistence beyond files, WorkManager, and install permissions.
- **Target device:** the Retroid Pocket Duo (Android 16, API 36). Other devices are best-effort.
- APKs range from a few MB to about 90 MB (FF7Recomp, RE2).

Requirements are in `specs/release-resolution`, `specs/app-install` and the `catalog-browsing` and `dual-screen` deltas.

## Goals / Non-Goals

**Goals:**
- Install and update any catalog app from the controller, with clear progress and failures.
- Downloads survive leaving the app, one at a time, in a queue.
- Stay far below GitHub's anonymous rate limit while browsing.

**Non-Goals:**
- Robust version ordering and update badges (Milestone 6). Here, "Update" means the installed version differs from the latest.
- Periodic checks and a GitHub token (Milestone 7).
- Self-update (Milestone 8).
- Split APKs or XAPK, and uninstalling.

## Decisions

### Resolution: a Kotlin port of `check_sources.py`, one rule set
`release/` holds a `ReleaseResolver` for each source type, returning `Resolution(version, apkUrl, sizeBytes?, sha256?, publishedAt?)` or a typed `ResolutionError` (`Offline`, `Unreachable`, `RateLimited(resetAt)`, `NoMatchingApk`, `PageChanged`):
- **GitHub:** `GET https://api.github.com/repos/{repo}/releases?per_page=30` (newest first). Skip drafts, and prereleases unless `includePrerelease`. Take the first release with an asset whose name matches `assetPattern` (`Regex.containsMatchIn`, the same as Python's `re.search`). Use the asset's `size`, `browser_download_url`, `digest` (`sha256:…` when GitHub provides it) and the release's `published_at`. Requests send `If-None-Match` with the stored ETag. A 304 reuses the stored body. A 403 or 429 with `X-RateLimit-Remaining: 0` gives `RateLimited(X-RateLimit-Reset)`.
- **HTML:** `GET url`, collect `href` attribute values with a small regex (`href\s*=\s*["']([^"']+)`), resolve each with `HttpUrl.resolve` against the final page URL, and take the first match of `apkPattern`. The version is group 1 of `versionPattern` on that URL. The size comes from a `HEAD` request's `Content-Length`, when present. No HTML parser dependency is added: this mirrors `check_sources.py`'s link collection, which the catalog entries were verified against.
- **`ReleaseRepository`:** an in-memory cache keyed by app id, valid for 30 minutes, plus ETag and body files in `filesDir/releases/` so that 304s work across launches. It resolves on demand: the focused app's details, and before a download.
- *Alternative:* resolve every app at launch. Rejected because 10 GitHub calls per launch adds up toward the 60-per-hour limit for no visible benefit.

### Installed state and the primary action: pure functions
- `apps/InstalledApps` reads `PackageManager.getPackageInfo(pkg, 0)` (versionName, longVersionCode) for each catalog package. It refreshes on `ON_RESUME` and after an install result. It needs `QUERY_ALL_PACKAGES`: the catalog changes at runtime, so a static `<queries>` list can't name the packages.
- `normalizeVersion(s)` drops everything before the first digit and lowercases (`v1.0.6` → `1.0.6`, `android-0.1.5-beta14` → `0.1.5-beta14`).
- `primaryAction(installed, resolution, job)`: a queued or downloading job gives Cancel. Otherwise: not installed gives Install, a normalized mismatch gives Update, and equal gives Open. A failed resolution gives Unavailable when the app isn't installed, and Open when it is.
- Both are unit-tested against the real tags in the catalog. Milestone 6 replaces equality with real ordering.

### Downloads: a persisted queue and one WorkManager worker
- **`install/InstallQueue`:** a small JSON file (`filesDir/install-queue.json`) listing `QueueItem(appId, packageName, apkUrl, version, sizeBytes?, sha256?)`, exposed as a `StateFlow`. Pressing A appends, or removes the item if it is already queued (Cancel).
- **`DownloadWorker`:** a `CoroutineWorker` enqueued as unique work `downloads` with `ExistingWorkPolicy.APPEND_OR_REPLACE`. Each worker drains the queue, and a later request appends another worker that finds the queue empty if the running one already took its item. (`KEEP` was the first plan, but a request arriving just as the running worker finds the queue empty and exits would be stranded.) It loops: take the head of the queue, `setForeground` (a progress notification, `dataSync` type), download to `cacheDir/downloads/<appId>.apk` with OkHttp and report progress through `setProgress`, verify, start the install (below), pop the item, and repeat until the queue is empty.
  - **Cancelling the head:** the queue removes it, and the worker sees the head change between chunks, stops, and deletes the partial file.
  - **The queue survives** process death and reboots, because it's a file. The worker is re-enqueued on app start when the queue isn't empty.
- **Verification:** the size (when known), the SHA-256 (when GitHub gives a digest), and `PackageManager.getPackageArchiveInfo(file).packageName == entry.packageName`.
- **UI state:** a `DownloadState` per app (Queued, Downloading(percent), Installing, Failed(reason)) is published by `InstallManager`, which owns the queue and the loop the worker runs. The worker runs in Twinstall's process, so it updates that state directly instead of going through `WorkInfo` progress.
- *Alternative:* a WorkManager chain with `APPEND`. Rejected because cancelling one link cancels everything after it, which breaks "cancel one queued app".

### Install: a `PackageInstaller` session, confirmation from the foreground
- **Before enqueueing** (A press, app in the foreground): if `!packageManager.canRequestPackageInstalls()`, show an explanation dialog (A opens the setting, B cancels), then open `Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES` for Twinstall. On `ON_RESUME`, if the permission is now allowed, enqueue the pending request. This logic lives in `InstallPermissionGate`; the waiting app id is saved in the activity's instance state, since Android may restart Twinstall when the setting changes. The worker therefore never meets a missing permission.
- **The worker** creates a session (`MODE_FULL_INSTALL`, `setAppPackageName`, `setInstallReason(USER)`). On API 31+ it sets `setRequireUserAction(USER_ACTION_NOT_REQUIRED)` for updates of packages whose installer of record is Twinstall (with `UPDATE_PACKAGES_WITHOUT_USER_ACTION`). It writes the APK and commits with a `PendingIntent` to `InstallResultReceiver` (not exported).
- **`InstallResultReceiver`:**
  - `STATUS_PENDING_USER_ACTION`: if Twinstall's UI is started (`ProcessLifecycleOwner`), emit the confirmation intent on an `InstallEvents` flow that `MainActivity` launches. Otherwise post a "Tap to install <app>" notification carrying it.
  - `STATUS_SUCCESS`: refresh the installed state.
  - Failures map to the spec's reasons: `STATUS_FAILURE_CONFLICT` and `_INCOMPATIBLE` mean signature or device problems, `_STORAGE` means out of space, and `_ABORTED` means the user cancelled.
  - The APK file is deleted when the session closes.
- The system confirmation dialog takes D-pad and A, so it's controller-usable, and it appears on the top screen.

### UI
- **Card:** a thin progress bar and a state label ("Queued", "42 %", "Installing") replace the badge row while a job is active.
- **Details:** a release row under the title ("v1.0.6 · Dec 6 · 45 MB", or the resolution error in plain words), and an action button (touch) with the same label as A. While downloading, a progress bar and "A Cancel".
- **Header legend:** the existing `ControlsLegend` adds `A <action>`, whose label follows the focused app. Same chip style; only the text changes.
- **Keys:**
  - Wide layouts and the Duo: A runs the primary action through the `BrowseScreen` card `onClick`. Focus never moves.
  - Narrow: A on a card opens the page as today; A on the page runs the action (page-level key handler).
  - Open launches `packageManager.getLaunchIntentForPackage`.
- `POST_NOTIFICATIONS` (Android 13+) is requested on the first download. If denied, downloads still run, without visible progress outside the app.

### Manifest
- `REQUEST_INSTALL_PACKAGES`, `QUERY_ALL_PACKAGES`, `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC` and `UPDATE_PACKAGES_WITHOUT_USER_ACTION`.
- WorkManager's `SystemForegroundService` is merged with `foregroundServiceType="dataSync"`, and `InstallResultReceiver` is not exported.

### Tests
- **Unit (JVM):**
  - Resolvers against MockWebServer, using trimmed real responses (GBADuo releases JSON, a PokeDaisy-like page): matching, prereleases, 304 reuse, rate limit, no match, page changed.
  - `normalizeVersion` and `primaryAction` against the real catalog tags.
  - `InstallQueue` add, cancel and persistence.
  - The download engine (progress, size and digest mismatch) with MockWebServer.
  - Install failure-code mapping.
- **Robolectric:** the details show the release row and errors; the legend shows "A Install"/"A Open"; A on wide layouts calls the primary action without moving focus.
- **Duo (the real test):**
  - The first install, including the unknown-apps permission flow.
  - Queueing two apps and leaving the app mid-download.
  - Cancel, Open, and Update from an older version.

## Single screen and controller-only input

- **Duo and wide screens:** A acts on the focused card. Narrow screens use the details page (best-effort, per `CLAUDE.md`).
- **Controller-only:**
  - Every step has a button: A for the action, then the system dialogs, which are D-pad-navigable.
  - The permission explanation uses A and B.
  - Progress and states are always visible on the card and in the details.

## Risks / Trade-offs

- **[The install confirmation can't show while Twinstall is in the background]** → A notification carries it. Tapping it, or returning to Twinstall, shows it.
- **[GitHub `digest` is missing on older releases]** → Then only the size is checked. The package-name check still applies to every download.
- **[An HTML source without Content-Length]** → The download shows indeterminate progress, and only the package-name check applies.
- **[An app installed from another source with a different signature]** → It can't be updated. Twinstall explains that it has to be uninstalled first, and Twinstall doesn't uninstall anything itself.
- **[Version strings differ in format (`2127.1` vs versionName `2127.1-…`)]** → After normalization, a difference shows "Update". The worst case is an unnecessary update offer, which Milestone 6's real comparison fixes.
- **[`QUERY_ALL_PACKAGES`]** → Acceptable for a sideloaded app. It would need review only if Twinstall went to the Play Store, which is out of scope.
- **[dataSync foreground services are time-limited on Android 15+]** (6 h per day) → Far above our download sizes.
