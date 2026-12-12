# Tasks

## 1. Catalog format

- [x] 1.1 `schema.json`: `$defs/platform` (the 25 values), optional `platforms`, required `compatibility` (status, testedVersion, note, the untested rule). Fixtures: valid entries with platforms and each status; invalid for an unknown platform, an unknown status, a missing `compatibility`, and an untested entry with a note. Verify: `validate_catalog.py` passes on valid fixtures and fails with a named entry on each invalid one. Done: four new invalid fixtures (unknown platform, unknown status, missing compatibility, untested with a note), `valid.json` covers playable, working and broken; every fixture gives the expected result and the problems name the entry.

## 2. Catalog data

- [x] 2.1 Add `platforms` to the 11 entries (the design's table) and `compatibility` with `untested` for all. Verify: `validate_catalog.py` passes. Done.
- [x] 2.2 Ask the user for the status (and tested version, note) of each entry they've tested on the Duo; update those entries. Verify: `validate_catalog.py` passes. Done: the user reported PokeDaisy and GBADuo as playable (no tested version given); the rest stay untested.

- [x] 2.3 (Added at the user's request) Re-add Brawl Recompiled from PR #12 with `platforms: [wii]` and `compatibility: broken` (tested `builder-v0.5.9`, crashed building on 8 GB; `builder-v0.5.10` claims 8 GB support, to be retested). Verify: `validate_catalog.py` passes and `check_sources.py --only brawl-recompiled` resolves. Done (resolves `builder-v0.5.10`).

## 3. App

- [ ] 3.1 `Platform` enum with display-name strings and a tolerant list serializer; `Compatibility` with a lenient status (missing or unknown → untested). Verify with unit tests: unknown platform dropped, unknown status and missing compatibility give untested, and the enum matches `schema.json`'s platform values exactly.
- [ ] 3.2 Hide broken entries unless installed (before `filterApps`), so tabs, search, counts and the header count agree. Verify with unit tests: broken not installed is hidden everywhere; broken installed stays in All, its category and Installed.
- [ ] 3.3 Card status badge and details (platforms line, "Compatibility on the Duo" section). Verify with Robolectric tests (badge text per status, details lines), then on the Duo: badge fits the card (or moves to the corner fallback), details read well on the bottom screen. Capture both screens.

## 4. Docs

- [ ] 4.1 README ("Adding an app to the catalog": `platforms`, `compatibility`, the statuses), CLAUDE.md (a pointer to the canonical platform values ("Canonical ... platform values" requirements) in `openspec/specs/catalog-format/spec.md` and the status meanings, to be used for every new entry), PROJECT_PLAN (Milestone 12; Milestone 9 gains platform and compatibility filters, including showing broken entries). Verify that `openspec validate --all` passes.
