# Twinstall

[![CI](https://github.com/poudigne/Twinstall/actions/workflows/ci.yml/badge.svg)](https://github.com/poudigne/Twinstall/actions/workflows/ci.yml)

A curated downloader and installer for games and apps recompiled for the **Retroid Pocket Duo** (Android 16), with a focus on titles that use its second screen.

Think [Obtainium](https://github.com/ImranR98/Obtainium), but with a curated catalog, built for a dual-screen handheld and a controller.

> **Status:** early development. You can browse the catalog (categories, search, details and setup instructions) with the controller. Installing comes next. See the [project plan](docs/PROJECT_PLAN.md) for the roadmap.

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

The app fetches the catalog from `main`. To try catalog changes from another branch, build with
`./gradlew assembleDebug -Ptwinstall.catalogUrl=https://raw.githubusercontent.com/poudigne/Twinstall/<branch>/catalog/catalog.json`.

## Adding an app to the catalog

The catalog is [`catalog/catalog.json`](catalog/catalog.json), described by [`catalog/schema.json`](catalog/schema.json). Each entry names a **source** that Twinstall reads to find the latest APK and version, so new releases never need a catalog edit:

- `github`: a repo whose releases include the APK. `assetPattern` picks the asset; set `includePrerelease` for beta-only projects.
- `html`: a page that always links to the current APK (like PokeDaisy's). `apkPattern` picks the link, `versionPattern`'s first group is the version.

Rules:
- `packageName` must be the APK's real application ID (check with `aapt2 dump badging <apk>`).
- `setup` says what the user must supply (their own ROM, game files…) and how. Never link to ROMs, BIOS, firmware or game data.
- Every URL is HTTPS.
- `screenshots` (optional): 3–5 images the project itself publishes (README, `docs/` or site images; raw GitHub URLs), ideally showing the second screen. Skip animated clips. Don't host screenshots in this repo.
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
| Right stick | Scroll the details (faster with more tilt) |
| L2 / R2 | Previous / next screenshot |
| X | Open the app's homepage |
| A | On a phone: open the details page. Elsewhere, reserved for installing (coming soon) |
| B | Close search or the details page; on the grid, exit |

There is no mode to enter: the details controls work wherever the details are shown, and the on-screen legends (top: grid, under the details: details) always show them in the same style.

**On the Retroid Pocket Duo** the grid uses the top screen and the focused app's details (with screenshots) show on the bottom screen, driven by the controls above. You can also scroll, swipe and tap the bottom screen directly. When you leave Twinstall, the bottom screen goes back to your launcher.

## Contributing

Features are planned with [OpenSpec](https://github.com/Fission-AI/OpenSpec). See `openspec/` and the [project plan](docs/PROJECT_PLAN.md).

Twinstall never distributes ROMs, BIOS files or copyrighted game assets. Catalog entries only describe what you need to supply yourself.
