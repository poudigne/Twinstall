## Context

- Entries are `CatalogApp` (kotlinx.serialization, `ignoreUnknownKeys = true`); enums like `Category` and `DualScreen` fail the whole entry when unknown, which the "Tolerant parsing" requirement allows for those fields but must not happen for `platforms` or `compatibility`.
- Cards show a bottom badge slot (`DualScreenBadge` plus the installed/update mark, or download progress). The details pane has a header line ("Game · Can use a second screen"), then sections (Setup, Tags, Installed from).
- `filterApps` builds each tab's list; `BrowseUiState.updateCount` counts updates over catalog apps.
- The catalog validator runs the JSON Schema plus extra rules (`validate_catalog.py`), with valid/invalid fixtures under `catalog/tools/fixtures/`.

## Goals / Non-Goals

**Goals:** standard platform values that can't drift; a compatibility status the user can update after testing; older app versions keep working with new values.

**Non-Goals:** filters (Milestone 9); other devices; a tag vocabulary.

## Decisions

### Catalog format
- `platforms`: `{"type": "array", "minItems": 1, "uniqueItems": true, "items": {"enum": [...25 values]}}` in `$defs/platform`.
- `compatibility`: `{"type": "object", "required": ["status"], "additionalProperties": false, "properties": {"status": {"enum": ["playable","working","untested","broken"]}, "testedVersion": {"type": "string", "minLength": 1}, "note": {"type": "string", "minLength": 1, "maxLength": 300}}}`, plus an `if status = untested then not testedVersion/note` rule. Required at the entry level.
- **Single source of truth:** the canonical list lives in the `catalog-format` spec (with display names); `schema.json` mirrors it; the app's `Platform` enum mirrors it too. A unit test parses `schema.json` and checks that the app's enum has exactly the schema's values, so the three can't drift. CLAUDE.md links to the spec section rather than copying the list.
- **`schemaVersion` stays 1:** fields are additive and v1.0.0 ignores unknown keys. A catalog with `compatibility` therefore still loads on the released app (broken entries simply show there, which is acceptable until users update).

### Parsing (tolerant)
- `CatalogApp.platforms: List<Platform>` via a custom serializer: decode a `List<String>`, map each through `Platform.fromId`, drop unknowns.
- `CatalogApp.compatibility: Compatibility = Compatibility()` (default status `UNTESTED`), `status` decoded with a lenient serializer (unknown → `UNTESTED`).
- Display names: string resources per `Platform` (`platform_gba` = "Game Boy Advance"…), not hard-coded, for later translation.

### UI
- **Card badge:** a small chip in the existing badge row, before the dual-screen chip: "Playable" (green), "Working" (amber), "Untested" (grey outline), "Broken" (red, only for installed broken entries). Colors come from the theme where possible (secondary for playable; tertiary/amber and error for the others).
  - Space check on the Duo: the row currently fits "Opt. 2 screens" plus the mark on a ~375 dp card; with a third chip it may not. Decision: if the row overflows, the compatibility badge moves to the card's top-left corner as a small pill. Checked on the Duo in task 3.1.
- **Details:** the header line gains the platforms ("Game · Can use a second screen · Game Boy Advance, Game Boy Color"), or a separate "Platforms" line when long; a "Compatibility on the Duo" section with the status, "Tested with vX", and the note. Untested: "Not tested on the Retroid Pocket Duo yet."
- **Hiding broken:** `BrowseViewModel` drops broken entries that aren't installed before `filterApps` (so tabs, search, counts and selection all agree). Installed broken entries stay. The header's "N apps" counts visible entries.

### Data for the 11 current entries
| id | platforms | status |
|---|---|---|
| pokedaisy | gb, gbc, gba, nds | from the user |
| gbaduo | gba, gbc, gb | from the user |
| retrods | snes, ps1 | from the user |
| duolauncher | (none) | from the user |
| ff7-recomp | pc | from the user |
| re2-recomp | pc | from the user |
| khdays-358 | nds | from the user |
| melonds | nds | from the user |
| azahar | 3ds | from the user |
| ship-of-harkinian | n64 | from the user |
| 2-ship-2-harkinian | n64 | from the user |

Entries the user hasn't tested start as `untested`.

## Single screen and controller-only input
- Nothing new to operate: the badge and details are read-only. On narrow screens the details page shows the same sections.

## Risks / Trade-offs
- **[The released v1.0.0 shows broken entries]** → Until users update; acceptable, and broken entries should be rare in the catalog.
- **[Three copies of the platform list]** → The schema-vs-enum test catches drift; the spec is the reference.
- **[Card space]** → Fallback placement decided above, checked on the Duo.

## Open Questions
- The compatibility status of each current entry (task 2.2 asks the user).
