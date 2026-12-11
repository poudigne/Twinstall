## Why

Twinstall can browse the catalog but not install anything yet. This is **Milestone 5 (`release-resolution-and-install`)** in `docs/PROJECT_PLAN.md`, the step that makes it an installer: find each app's latest release from its source, download the APK and install it. A has been reserved for this since Milestone 4.

## What Changes

- **Release resolution in the app.** For the focused app, Twinstall finds the latest version and APK with the same rules as `catalog/tools/check_sources.py`:
  - `github`: the newest release (prereleases only when allowed) with an asset matching `assetPattern`.
  - `html`: the first link on the page matching `apkPattern`, with the version from `versionPattern`.

  Results are cached, and GitHub requests use ETags to stay well under the 60-requests-per-hour anonymous limit. The details show the latest version, release date and download size, or why resolution failed.
- **Installed state, basic.** Twinstall reads the installed version of each catalog app from Android (no database). The app's primary action is then:
  - **Install** when the app is not installed.
  - **Update** when the installed version differs from the latest.
  - **Open** when it is up to date.
  - **Cancel** while it is queued or downloading.

  Installed cards get a discreet installed badge, visible without focus. Tracking, "Update available" badges and the Installed tab stay in Milestone 6.
- **A = primary action** in every layout. On the Duo and on wide screens A runs it for the focused app without moving focus. On narrow screens A opens the details page, where A runs it. The header legend shows the current action's label.
- **Background downloads, one at a time, queued.** A download continues when you leave Twinstall and shows a progress notification. Pressing A on other apps queues them. Progress shows on the card and in the details. Downloads are checked against the size the source reports, and against the SHA-256 digest when GitHub provides one, before installing.
- **Install through `PackageInstaller`.** Twinstall asks for the "install unknown apps" permission when needed, with a controller-usable path to the system setting. It hands the APK to Android's install confirmation, and reports failures clearly: signature conflict with an existing install, incompatible device, out of space, or a download error. Downloaded APKs are deleted after install or cancel. Updates of apps Twinstall installed may skip the confirmation where Android allows it (Android 12 and later).

**Out of scope:** update tracking and badges, the Installed tab and version history (Milestone 6); background update checks and the GitHub token setting (Milestone 7); Twinstall updating itself (Milestone 8); uninstalling; and non-APK packages (split APKs, XAPK).

## Capabilities

### New Capabilities
- `release-resolution`: finding an app's latest version and APK in the app, covering both source types, caching, rate limits, and what the details show.
- `app-install`: installed state, the primary action, the download queue and background downloads, verification, the install flow and permission, failures and cleanup.

### Modified Capabilities
- `catalog-browsing`: A runs the focused app's primary action on wide layouts ("Two-pane layout on wide screens"), and the legend shows the action ("Controller-only operation").
- `dual-screen`: "Details controls": A is now the primary action instead of reserved.

## Impact

- App:
  - New packages `release/` (GitHub and HTML resolvers, cache), `install/` (download worker, queue, `PackageInstaller` session, install-result receiver) and `apps/` (installed-version lookup).
  - `BrowseViewModel` gains per-app resolution and install state.
  - Cards and details gain progress and an action row.
- New dependency: WorkManager (`work-runtime-ktx`) for downloads that continue in the background.
- Manifest:
  - `REQUEST_INSTALL_PACKAGES`, `POST_NOTIFICATIONS` (Android 13+), `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_DATA_SYNC`, and `UPDATE_PACKAGES_WITHOUT_USER_ACTION`.
  - `QUERY_ALL_PACKAGES`, needed to see the installed version of any catalog app. Fine for a sideloaded app; Twinstall is not on the Play Store.
- Docs: `README.md` (installing, permissions) and `docs/PROJECT_PLAN.md` (controller mapping: A).
