# Design

## Context

`AppSource` is a sealed interface with `GitHub` and `Html`. `ReleaseRepository.router` maps each source to a resolver, and three places call `ReleaseRepository.resolve`: the browser (focused app, and installed apps at launch/foreground in `BrowseViewModel`), the background `UpdateChecker` (through `TwinstallApplication`), and `DownloadWorker`. The primary action comes from `primaryAction(installed, release, download, record, pattern)` in `apps/PrimaryAction.kt`: no resolved release with nothing installed gives `UNAVAILABLE`. `CatalogParser` skips entries with an unknown source type, so released versions (≤ 1.1.1) will drop a `page` entry instead of failing.

## Goals / Non-Goals

**Goals:**
- One new source type that never touches the network, with the rest of the app (installed state, Open, Uninstall, Installed tab) unchanged.
- Controller-only: A opens the page, Select → "Open download page" for installed apps.

**Non-Goals:**
- A generic "external action" system, or several links per entry.
- Opening the page inside Twinstall (a WebView): the user signs in with their own browser.

## Decisions

- **`AppSource.Page(url)` with `@SerialName("page")`.** It's a third case of the sealed interface, not a flag on the other sources. The schema gets `pageSource` with `type` and `url` (`httpsUrl`), `additionalProperties: false`. Alternative considered: reusing `homepage` with a `source: null`. Rejected because `source` is required everywhere, and the homepage (project page) and download page can differ.
- **Optional `packageName` as an empty string, not a nullable type.** 58 call sites key on `packageName`. `CatalogApp.packageName` keeps type `String`, defaulting to `""`; the parser accepts a missing value only for `Page` sources and skips other entries without one (as today). No installed package is ever `""`, so installed lookups, the Installed tab, the installed marker and the menu stay false/empty for link-only entries without touching each call site. `CatalogApp.isLinkOnly` (Page with blank package) is used where intent matters (primary action, menu). Alternative: `String?` everywhere. Rejected as a large, risky diff for one kind of entry. The schema requires `packageName` through an `if source.type != page then required` rule, and `validate_catalog.py`'s duplicate check ignores missing values.
- **`Category.MOD` and a Mods tab** after Games, following the existing category tabs. Released versions skip entries with an unknown category, so no compatibility concern.
- **Never resolved, short-circuited in one place.** `ReleaseRepository.resolve` returns immediately for `Page`, without a network call, and publishes nothing. Callers that loop over installed apps (`BrowseViewModel` launch checks, `UpdateChecker`) skip `Page` apps before calling it, so nothing is logged as a failure. A `CatalogApp.isDownloadPage` extension keeps the check readable.
- **New `PrimaryAction.GET_FROM_PAGE`.** `primaryAction` takes the source kind: a `Page` app with nothing installed gives `GET_FROM_PAGE` instead of `UNAVAILABLE`, and installed gives `OPEN` (there's never a release, so never `UPDATE`). `MainActivity` handles it like the homepage button: `ACTION_VIEW` on the URL. The button text is "Get it on <host>"; the legend says "Get it" to keep the header short. The host comes from `Uri.parse(url).host` with a leading `www.` removed.
- **Details line.** `ReleaseRow` shows "Download from <host>" for `Page` apps instead of the version line or the "Checking the latest version…" spinner.
- **Menu.** `menuActions` adds `MenuAction.OPEN_PAGE` ("Open download page") before Uninstall for an installed `Page` app. `hasUpdate`/`isSkipped` are already false for it, because it never has a resolved release.
- **Tools.** `check_sources.py` prints `page: manual download (<url>)` and doesn't fetch the URL; Nexus answers automated requests with 403. Icon and screenshot checks still run. `validate_catalog.py` needs no code change: the schema covers it.

Single screen and controller: the action is the same primary action on every layout. On a narrow screen A opens the details page first, as for other apps, and A there opens the browser. Returning from the browser refreshes the installed state through the existing foreground refresh.

## Risks / Trade-offs

- [The user installs an APK whose package name doesn't match the entry] → Twinstall won't recognise it as installed. A `page` entry for an APK must use the real package name, read from the installed app on the Duo before adding the entry.
- [Link-only mods never show as installed or updated] → accepted; the mod's setup text says where it goes and Nexus/SMAPI handle mod updates.
- [The site changes the URL] → the page opens to a 404. `check_sources.py` can't detect it for Nexus. Accepted: the homepage button still works, and users can report it.
- [No update notice] → users of `page` apps must check the site themselves. "Open download page" in the menu makes that one press away.

## Migration Plan

Released Twinstall versions skip the new entry (unknown source type and category, missing `packageName`), so the catalog can ship the entry as soon as this change merges; it appears once users update Twinstall. No data migration.

## Open Questions

- Stardual Valley's icon and screenshots: the mod folder ships `icon-512.png`, but hosting icons in this repo is against the catalog rules. Use a Nexus image URL if the user provides one, or the letter tile. This only affects the entry.
