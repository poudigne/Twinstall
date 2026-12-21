# Tasks

## 1. Catalog format

- [x] 1.1 Add `pageSource` (`type: "page"`, `url` as `httpsUrl`, no other fields) to `catalog/schema.json`'s `source.oneOf`, the `mod` category, and require `packageName` unless the source is `page`; `validate_catalog.py`'s duplicate check ignores missing package names (verify: `python catalog/tools/validate_catalog.py` passes; scratch copies: a `page` mod without `packageName` passes; `http://`, an extra field, or a `github` entry without `packageName` fails and names the entry)
- [x] 1.2 `check_sources.py`: report `page` entries as `manual download (<url>)` without fetching the URL, still checking icon and screenshots (verify: `check_sources.py --only <page entry>` from a scratch catalog prints the manual line and exits 0)
- [x] 1.3 Document the type in the README's "Adding an app to the catalog" and in `docs/PROJECT_PLAN.md`'s catalog format section, and add milestone 13 `manual-download-source` to the roadmap (verify: read the rendered sections)

## 2. App model and resolution

- [x] 2.1 Add `AppSource.Page(url)` (`@SerialName("page")`), `Category.MOD`, `packageName` defaulting to `""` (accepted only for `Page`), `CatalogApp.isDownloadPage`/`isLinkOnly` helpers and the host label (host without leading `www.`) (verify: `CatalogParserTest` parses a `page` mod without a package, still skips a `github` entry without one and an unknown source type)
- [x] 2.2 `ReleaseRepository.resolve` returns without a network call for `Page`, and the browser's installed-app lookups and `UpdateChecker` skip `Page` apps (verify: `ReleaseRepositoryTest` and `UpdateChecker`/`BrowseViewModelTest` tests show no resolver call and no notification for a `page` app)
- [x] 2.3 Run `./gradlew testDebugUnitTest` (verify: passes)

## 3. Actions, details and menu

- [x] 3.0 Mods tab after Games, with its label string (verify: `BrowseLogicTest` for the tab order and filtering, R1 from Games selects Mods)
- [x] 3.1 `PrimaryAction.GET_FROM_PAGE`: a `Page` app not installed gives it, installed gives `OPEN`; `MainActivity` opens the URL in the browser; button "Get it on <host>", legend "Get it" (verify: `PrimaryAction` unit tests, and a Robolectric test of the button and legend text)
- [x] 3.2 `ReleaseRow` shows "Download from <host>" for `Page` apps instead of the version line or spinner (verify: `AppCardAndDetailsTest` case)
- [x] 3.3 `MenuAction.OPEN_PAGE` ("Open download page") before Uninstall for an installed `Page` app; no menu for link-only entries; choosing it opens the page (verify: menu unit tests for the order, the first focused row and the empty link-only menu)
- [x] 3.4 Run `./gradlew assembleDebug lint testDebugUnitTest` (verify: passes)

## 4. Stardual Valley entry and Duo check

- [x] 4.1 Add the Stardual Valley entry: category `mod`, `page` source to the Nexus page, no `packageName`, description from the mod page, setup (Stardew Valley 1.6 from Google Play, SMAPI 4.0+, copy the `StardualValley` folder into SMAPI's `Mods` folder), `dualScreen: native`, `compatibility: untested` (verify: `validate_catalog.py` passes and `check_sources.py --only stardual-valley` prints the manual line)
- [x] 4.2 On the Duo, with a dev build pointed at this branch's catalog: Stardual Valley shows in All and Mods, the details show "Download from nexusmods.com", A opens the Nexus page in the browser, no installed marker even with Stardew installed, Select opens nothing, and the D-pad still drives the grid after returning (verify: screenshots of both screens)
- [x] 4.3 Installed `page` app with a package name, using a scratch catalog entry pointing at an installed app: installed marker, A opens it, Select lists "Open download page" and "Uninstall", not in the update count (verify: screenshots of both screens)

## Workflow follow-up

- Archive the change on the branch (`openspec archive manual-download-source`), then open the PR.
