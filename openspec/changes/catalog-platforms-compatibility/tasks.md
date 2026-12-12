# Tasks

## 1. Catalog format

- [x] 1.1 `schema.json`: `$defs/platform` (the 25 values), optional `platforms`, required `compatibility` (status, testedVersion, note, the untested rule). Fixtures: valid entries with platforms and each status; invalid for an unknown platform, an unknown status, a missing `compatibility`, and an untested entry with a note. Verify: `validate_catalog.py` passes on valid fixtures and fails with a named entry on each invalid one. Done: four new invalid fixtures (unknown platform, unknown status, missing compatibility, untested with a note), `valid.json` covers playable, working and broken; every fixture gives the expected result and the problems name the entry.

## 2. Catalog data

- [x] 2.1 Add `platforms` to the 11 entries (the design's table) and `compatibility` with `untested` for all. Verify: `validate_catalog.py` passes. Done.
- [x] 2.2 Ask the user for the status (and tested version, note) of each entry they've tested on the Duo; update those entries. Verify: `validate_catalog.py` passes. Done: the user reported PokeDaisy and GBADuo as playable (no tested version given); the rest stay untested.

- [x] 2.3 (Added at the user's request) Re-add Brawl Recompiled from PR #12 with `platforms: [wii]` and `compatibility: broken` (tested `builder-v0.5.9`, crashed building on 8 GB; `builder-v0.5.10` claims 8 GB support, to be retested). Verify: `validate_catalog.py` passes and `check_sources.py --only brawl-recompiled` resolves. Done (resolves `builder-v0.5.10`). Then, at the user's request, set to `untested` (v0.5.10 is untested on the Duo, and a hidden broken entry couldn't be installed to retest it); the 8 GB history moved into `setup`, since untested entries take no note.

## 3. App

- [x] 3.1 `Platform` enum with display-name strings and a tolerant list serializer; `Compatibility` with a lenient status (missing or unknown → untested). Verify with unit tests: unknown platform dropped, unknown status and missing compatibility give untested, and the enum matches `schema.json`'s platform values exactly. Done: `Platform`/`PlatformListSerializer`, `Compatibility` with a lenient status, display names as `platform_*` strings; `PlatformTest` (unknown platform dropped, missing/unknown status untested, enum equals the schema's list).
- [x] 3.2 Hide broken entries unless installed (before `filterApps`), so tabs, search, counts and the header count agree. Verify with unit tests: broken not installed is hidden everywhere; broken installed stays in All, its category and Installed. Done: `withoutHiddenBroken` applied before filtering; `BrowseViewModelTest.brokenEntriesAreHiddenUnlessInstalled`.
- [x] 3.3 Card status badge and details (platforms line, "Compatibility on the Duo" section). Verify with Robolectric tests (badge text per status, details lines), then on the Duo: badge fits the card (or moves to the corner fallback), details read well on the bottom screen. Capture both screens. Done: `CompatibilityUiTest` (badge per status, platforms line, compatibility section, untested text). On the Duo (dev build on this branch's catalog): the badge row had no room, so the pill sits in the card's top-left corner (the design's fallback); "Untested" got a solid background to stay readable where it overlaps the icon's edge. Header shows "11 apps" (Brawl, broken and not installed, hidden). The bottom screen shows "Game Boy Advance · Game Boy Color · Game Boy" under the category line.

## 4. Docs

- [x] 4.1 README ("Adding an app to the catalog": `platforms`, `compatibility`, the statuses), CLAUDE.md (a pointer to the canonical platform values ("Canonical ... platform values" requirements) in `openspec/specs/catalog-format/spec.md` and the status meanings, to be used for every new entry), PROJECT_PLAN (Milestone 12; Milestone 9 gains platform and compatibility filters, including showing broken entries). Verify that `openspec validate --all` passes. Done.
