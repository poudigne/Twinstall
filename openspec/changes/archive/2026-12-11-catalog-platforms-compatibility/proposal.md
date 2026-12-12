## Why

The catalog is about to grow from the GAFT list (64 candidates, mostly built for the AYN Thor), and two things are missing:
- **Platform:** which system each game comes from (Game Boy, Wii, PS3, PC…), in a standard form, so Milestone 9 can filter on it. Free-form `tags` can't do this reliably ("n64", "N64", "nintendo-64").
- **Compatibility on the Duo:** whether an entry is known to work on the Retroid Pocket Duo. Today an entry is either listed (implicitly "works") or not. The user wants to add untested entries, test them on the Duo, and update their status. Brawl Recompiled showed the need: it installs, then crashes on the Duo's 8 GB.

## What Changes

- **`platforms` (optional list):** the systems an entry relates to, from one fixed list defined in the `catalog-format` spec and enforced by `schema.json`. Games: the platform their version comes from (GoldenEye 007 → `xbox360`, FF9Recomp → `pc`). Emulators: the systems they play (melonDS → `nds`). Other apps: none. CLAUDE.md points to the list so every new entry uses the same values.
- **`compatibility` (required in the catalog):** `status` (`playable`, `working`, `untested` or `broken`, as tested on the Duo), plus an optional `testedVersion` and `note`.
- **In the app:**
  - The details show the platforms ("Game Boy Advance · Game Boy Color") and the compatibility (status, "Tested with v1.0.6", the note).
  - Every card shows a small status badge (Playable, Working, Untested); broken entries are **hidden** from the grid and search.
  - Unknown platform values are ignored, an unknown or missing status counts as Untested, so future values never break older app versions.
- **Catalog data:** the 11 current entries get their platforms; their statuses start as `untested` except where the user has already tested them (the user provides those).
- **Tooling:** `validate_catalog.py` reports unknown platforms or statuses through the schema.

**Out of scope:**
- The platform and compatibility *filters* (Milestone 9, `sort-and-filter`; its plan is updated to include them).
- Showing broken entries (needs that filter).
- Per-device compatibility for other handhelds.
- A shared vocabulary for the free-form `tags`.

**Roadmap:** a new post-v1 milestone, `catalog-platforms-compatibility` (Milestone 12), done before Milestone 9 and before adding GAFT games.

## Capabilities

### New Capabilities
- None.

### Modified Capabilities
- `catalog-format`: new `platforms` and `compatibility` fields and the canonical platform list.
- `catalog-sync`: tolerant parsing covers unknown platforms and statuses.
- `catalog-browsing`: platform and compatibility shown; broken entries hidden.

## Impact

- **Catalog:** `schema.json`, `catalog.json` (all 11 entries), `validate_catalog.py` fixtures. `schemaVersion` stays 1: the fields are additive, and older apps ignore unknown keys.
- **App:** `CatalogModels`/`CatalogParser` (tolerant platform list and status), `AppCard` (status badge), `AppDetailsPane` (platforms, compatibility), `BrowseViewModel` (hide broken), strings.
- **Docs:** README ("Adding an app to the catalog": the two fields), CLAUDE.md (pointer to the platform list and the status meanings), PROJECT_PLAN (Milestone 12, Milestone 9 filters).
