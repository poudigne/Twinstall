# Proposal

## Why

Some dual-screen titles are only published on sites that require an account to download, so Twinstall can't fetch them. The first one is Stardual Valley, a SMAPI mod for the Android Stardew Valley that turns the second screen into a live dashboard (https://www.nexusmods.com/stardewvalley/mods/55498). It isn't even an APK: it's a mod folder copied into SMAPI's `Mods` folder, so there's nothing for Android to install or detect. Today the only choice is to leave such titles out of the catalog. Users would rather find them in Twinstall, read the setup, and be sent to the download page.

## What Changes

- New catalog source type `page`, with one field: `url`, the HTTPS page where the user downloads the app or mod themselves. Twinstall never downloads from it, never reads it and never resolves a version for it.
- When such an app is not installed, the primary action is **Get it on <host>** (for example "Get it on nexusmods.com"). A opens the page in the device's browser.
- `packageName` becomes optional for `page` entries. Without it the entry is **link-only** (mods, or anything Android can't detect): it never shows as installed and A always opens the page.
- New category `mod` (mods for another game or app, like SMAPI mods), with a **Mods** tab after Games.
- When a `page` entry with a `packageName` is installed, Twinstall treats it like other installed apps: Open, the installed marker, the Installed tab, and Uninstall in the Select menu. It never offers an update, shows no update mark, sends no update notification and doesn't count toward the Installed tab's update count.
- The Select menu of an installed `page` app adds **Open download page**, so the user can check for a new version on the site.
- The details show "Download from <host>" where other apps show "Latest: <version> · <date> · <size>".
- `check_sources.py` reports `page` entries as manual without fetching them, since sites like Nexus refuse automated requests. `schema.json`, the README's catalog section and the project plan document the new type.
- Add the Stardual Valley entry: category `mod`, `page` source, no `packageName`, setup explaining Stardew Valley 1.6 from Google Play, SMAPI 4.0+ and copying the mod folder.
- Older Twinstall versions skip entries with an unknown source type or category, or without a `packageName` (catalog-sync spec), so the new entry doesn't break them.

Out of scope:
- Signing in to sites, storing credentials, or scraping pages behind a login.
- Detecting new versions on the page or showing whether an installed `page` app is out of date.
- Installing an APK the user downloaded in the browser through Twinstall. Android's own installer handles it.
- Installing mods (copying files into SMAPI's folder) or detecting whether a mod is installed.

Roadmap: this is a catalog extension outside the planned milestones, added to the plan as milestone 13 (`manual-download-source`), like milestone 12 was.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `catalog-format`: new "Download page source" requirement for `source.type: "page"`; "App entry fields" gains the `mod` category and makes `packageName` optional for `page` entries.
- `catalog-browsing`: "Categories" gains the Mods tab.
- `release-resolution`: `page` sources are never resolved, and the details show where to download instead of a version.
- `app-install`: the primary action is "Get it on <host>" for a `page` app that isn't installed (always, for one without a `packageName`), and opens the page.
- `app-tracking`: a `page` app never has an update. It isn't looked up at launch and shows no update mark.
- `app-menu`: an installed `page` app's menu has "Open download page" before Uninstall.

## Impact

- Catalog: `catalog/schema.json` (new `pageSource`, `mod` category, `packageName` required unless the source is `page`), `validate_catalog.py` (duplicate check skips missing package names), `catalog/catalog.json` (Stardual Valley), `catalog/tools/check_sources.py`, README "Adding an app to the catalog", `docs/PROJECT_PLAN.md`.
- App: `AppSource.Page` and `Category.MOD` in `CatalogModels`, optional `packageName` in `CatalogParser`, the Mods tab, `ReleaseRepository` and launch/background checks skip `page`, `PrimaryAction` gets a `GET_FROM_PAGE` value, `MainActivity` opens the URL, `ReleaseRow`/`AppDetailsPane` show the host, `AppMenu` adds "Open download page", the legend label, strings.
- Tests: parser, primary action, view model (no resolve, no update count), menu, details text.
- No new dependencies. No change to self-update.
