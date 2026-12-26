# Twinstall

[![CI](https://github.com/poudigne/Twinstall/actions/workflows/ci.yml/badge.svg)](https://github.com/poudigne/Twinstall/actions/workflows/ci.yml)

A curated downloader and installer for games and apps recompiled for the **Retroid Pocket Duo** (Android 16), with a focus on titles that use its second screen.

Think [Obtainium](https://github.com/ImranR98/Obtainium), but with a curated catalog, built for a dual-screen handheld and a controller.

> **Status:** early development. You can browse the catalog with the controller; install, update, open and uninstall its apps; and get notified about updates in the background. Twinstall updates itself from Start → About. See the [project plan](docs/PROJECT_PLAN.md) for the roadmap.

## Installing Twinstall

Download `twinstall-vX.Y.Z.apk` from the [latest release](https://github.com/poudigne/Twinstall/releases/latest) on the Duo (or copy it over), open it, and allow your browser or file manager to install apps when Android asks. After that, Twinstall keeps itself up to date: press **Start**, then **About** to see its version and install a new release. **Check for updates** there looks again right away and says when it last checked. When there is one, the header shows an update mark beside the version and "Menu · Twinstall update", and the background check notifies you too.

Maintainers: see [docs/RELEASING.md](docs/RELEASING.md) for signing and publishing.

## Building

Requirements: Android Studio (it bundles the JDK) with the Android SDK installed. `JAVA_HOME` and `ANDROID_HOME` must be set, or a `local.properties` file must contain `sdk.dir`.

```sh
./gradlew assembleDebug        # APK in app/build/outputs/apk/debug/
./gradlew testDebugUnitTest    # unit tests
./gradlew lint                 # Android lint
```

Install on a connected device or emulator:

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Debug builds are **Twinstall Dev** (package `io.github.poudigne.twinstall.dev`, amber icon marked DEV, "Twinstall (dev)" and version `X.Y.Z-dev` in the app). They install next to the release Twinstall instead of replacing it, each with its own settings. In a dev build, About's Update installs or updates the release app.

The app fetches the catalog from `main`. To try catalog changes from another branch, build with
`./gradlew assembleDebug -Ptwinstall.catalogUrl=https://raw.githubusercontent.com/poudigne/Twinstall/<branch>/catalog/catalog.json`.

## Adding an app to the catalog

The catalog is [`catalog/catalog.json`](catalog/catalog.json), described by [`catalog/schema.json`](catalog/schema.json). Each entry names a **source** that Twinstall reads to find the latest APK and version, so new releases never need a catalog edit:

- `github`: a repo whose releases include the APK. `assetPattern` picks the asset; set `includePrerelease` for beta-only projects.
- `html`: a page that always links to the current APK (like PokeDaisy's). `apkPattern` picks the link, `versionPattern`'s first group is the version.
- `page`: a page where users download it themselves, for sites that need an account (like Nexus Mods). Only `url`. Twinstall never downloads from it or checks it for updates: A shows "Get it on <site>" and opens the page in the browser. Leave out `packageName` when there's no APK to detect (a mod, category `mod`); the entry is then link-only and never shows as installed.

Rules:
- `packageName` must be the APK's real application ID (check with `aapt2 dump badging <apk>`). Only `page` entries may leave it out.
- `category`: `game`, `emulator`, `app`, `tool` or `mod` (a mod for another game, such as a SMAPI mod).
- `setup` says what the user must supply (their own ROM, game files…) and how. Never link to ROMs, BIOS, firmware or game data.
- Every URL is HTTPS.
- `screenshots` (optional): 3–5 images the project itself publishes (README, `docs/` or site images; raw GitHub URLs), ideally showing the second screen. Skip animated clips. Don't host screenshots in this repo.
- `platforms` (optional): for a game, the platform its playable version comes from (e.g. `["wii"]`, `["pc"]` for a PC version); for an emulator, the systems it plays (e.g. `["gba", "gbc", "gb"]`). Use only the canonical values listed in the `catalog-format` spec (`openspec/specs/catalog-format/spec.md`, "Canonical … platform values"); the schema rejects others. Leave it out for other apps and tools.
- `compatibility` (required): `status` on the Retroid Pocket Duo, `playable` (plays through), `working` (runs, with issues: say which in `note`), `untested` (not tried yet) or `broken` (doesn't start or isn't usable: say why in `note`), plus `testedVersion` (the release tag tested) and `note` once tested. New entries start as `{ "status": "untested" }`. Broken entries are hidden in the app unless installed.
- `icon`: link the project's own icon (PNG, WebP, JPEG or SVG), e.g. the raw GitHub URL of `mipmap-xxxhdpi/ic_launcher.png`, or the site's `apple-touch-icon.png`. Leave it out if the project publishes no image file: the app shows a lettered tile instead. Don't host icons in this repo.

Check your entry before opening a PR (needs Python 3 and `pip install jsonschema`):

```sh
python catalog/tools/validate_catalog.py                     # what CI's "Catalog valid" check runs
python catalog/tools/check_sources.py --only <id>            # resolves the live source: prints version + APK URL
```

`check_sources.py` contacts GitHub and the apps' sites, checks that each `icon` and screenshot serves an image, and warns about entries without one. Set `GITHUB_TOKEN` to avoid GitHub's anonymous rate limit.

## Controls

| Button | Action |
|---|---|
| D-pad | Move through the grid (the details follow the focused app) |
| L1 / R1 | Previous / next category |
| Y | Search |
| Select | More options for the focused app (Open without updating, Skip this version, Uninstall) |
| Start | Twinstall menu (Settings) |
| Right stick | Scroll the details (faster with more tilt) |
| L2 / R2 | Previous / next screenshot |
| X | Open the app's homepage |
| A | The focused app's action: **Install**, **Update**, **Open** or **Cancel** (the header shows which). On a phone, A opens the details page first, and A there runs the action |
| B | Close search or the details page; on the grid, exit |

There is no mode to enter: the details controls work wherever the details are shown, and the on-screen legends (top: grid, under the details: details) always show them in the same style.

## Installing and updating

Twinstall finds each app's latest release at its source (GitHub releases, or the project's download page): for installed apps at launch and whenever you come back, for the others when you look at them. The details show the version, date and size. A then:

- **Install**: downloads the APK, checks it (size, GitHub's SHA-256 checksum when published, and that it is the catalog's app), and hands it to Android, which asks you to confirm.
- **Update**: a newer release exists (see below). Android asks to confirm, except for apps Twinstall installed itself on Android 12 and later.
- **Open**: the app is up to date.
- **Cancel**: stops a queued or running download.

Downloads run one at a time; pressing A on more apps queues them. They keep going when you leave Twinstall, with a progress notification, and the install prompt waits until you come back (or tap its notification). Progress shows on the card and in the details. If an install fails, the details say why: for example, an app installed from another source with a different signature must be uninstalled first.

### Installed apps and updates

Installed catalog apps carry a small check on their card; apps with an update carry an up arrow instead. The **Installed** tab (right after All) lists every installed catalog app, updates first, and counts the updates ("Installed · 2").

How Twinstall decides there's an update:
- **Apps Twinstall installed:** it remembers the release it installed (channel, tag, file, date) and offers an update only when the channel's newest release is a later one. Version names don't matter, so an app that calls itself `2127.1-vanilla` is still up to date on release `2127.1`.
- **Apps installed elsewhere** (e.g. by Obtainium, or sideloaded): when the installed APK is exactly the latest release (its SHA-256 matches the one GitHub publishes for the release file), Twinstall records it as if it had installed it, so an app whose version name doesn't follow its release tags (Balatro Dual Screen reports `0.1` for `v1.0`) shows no false update. Otherwise their version name is compared with the latest tag, leniently: numbers in order, alpha < beta < rc < release, other suffixes ignored. A catalog entry can add `versionNamePattern` for an app this still gets wrong.

Every app has one channel ("stable") for now; tracking is ready for more (nightly, beta) later.

### More options (Select)

A always updates an app that has an update. Press **Select** for the rest:
- **Open without updating** starts the installed copy as it is.
- **Skip vX** hides that release: no update mark, no count, A opens the app. The next release is offered again, and **Offer vX again** undoes the skip.

### Background checks and Settings

Twinstall checks your installed catalog apps for updates in the background (every 24 hours by default, on any network, not on low battery) and posts one notification when there are new ones, e.g. "2 updates available: GBADuo v1.0.7, RetroDS v1.2.1". Tapping it opens the Installed tab. Each release is announced once.

Press **Start**, then **Settings**:
- **Check for updates:** Off, every 6, 12 or 24 hours (A changes it).
- **Twinstall updates:** **Stable** (default) or **Nightly** (A switches). Nightly also offers the nightly build of `main`, published each night when the app changed: newer features, less tested. Twinstall offers whichever is newer, the nightly or a release. Switching back to Stable on a nightly keeps that build until a newer release is out (Android can't downgrade), and About says so. Catalog apps aren't affected.
- **GitHub token:** optional. A GitHub [personal access token](https://github.com/settings/tokens) with no scopes raises GitHub's limit from 60 to 5,000 checks per hour, useful on shared networks. It stays on the device, is never shown again, and if GitHub rejects it Settings says so and Twinstall carries on without it.
- **Notifications:** opens Android's notification settings for Twinstall.

For testing on a device, debug builds can run the background check at once: `adb shell am broadcast -n io.github.poudigne.twinstall.dev/io.github.poudigne.twinstall.updates.DebugCheckNowReceiver`.

### Uninstalling

Press **Select** on an installed app, then **A** on **Uninstall**; Android asks to confirm. A single mis-press can't remove anything. (On touch screens, the details have a **More** button.)

### Permissions

| Permission | Why |
|---|---|
| Install unknown apps (`REQUEST_INSTALL_PACKAGES`) | To install and update catalog apps. Twinstall explains it and opens the setting before the first install. |
| Notifications (`POST_NOTIFICATIONS`) | Download progress and "Tap to install" when Twinstall is in the background. Asked on the first download; optional. |
| See installed apps (`QUERY_ALL_PACKAGES`) | To tell whether each catalog app is installed and at which version. Twinstall is sideloaded, not on the Play Store. |
| Foreground service (data sync) | To keep a download running when you leave Twinstall. |
| Uninstall (`REQUEST_DELETE_PACKAGES`) | To ask Android to uninstall an app from the Select menu. Android always confirms. |
| Update without asking (`UPDATE_PACKAGES_WITHOUT_USER_ACTION`) | Lets Android 12+ skip the confirmation for updates of apps Twinstall installed. |

**On the Retroid Pocket Duo** the grid uses the top screen and the focused app's details (with screenshots) show on the bottom screen, driven by the controls above. You can also scroll, swipe and tap the bottom screen directly. When you leave Twinstall, the bottom screen goes back to your launcher.

## Contributing

Features are planned with [OpenSpec](https://github.com/Fission-AI/OpenSpec). See `openspec/` and the [project plan](docs/PROJECT_PLAN.md).

Twinstall never distributes ROMs, BIOS files or copyrighted game assets. Catalog entries only describe what you need to supply yourself.
