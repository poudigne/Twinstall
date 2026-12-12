## MODIFIED Requirements

### Requirement: Tolerant parsing
The app SHALL ignore fields it does not know. It SHALL skip individual entries that are invalid (missing required fields, unknown category or source type) while keeping the rest of the catalog. Within an entry, it SHALL ignore `platforms` values it does not know, and SHALL treat a missing `compatibility` or an unknown `status` as untested, keeping the entry.

#### Scenario: Entry with an unknown source type
- **WHEN** the catalog contains an entry whose source `type` this app version does not support
- **THEN** that entry is skipped and every other valid entry is available

#### Scenario: Unknown field
- **WHEN** an entry contains a field this app version does not know
- **THEN** the entry is parsed normally

#### Scenario: Unknown platform value
- **WHEN** an entry lists `"platforms": ["n64", "virtualboy"]` and this app version doesn't know `virtualboy`
- **THEN** the entry is kept with Nintendo 64 as its only platform

#### Scenario: Unknown compatibility status
- **WHEN** an entry's `compatibility.status` is a value this app version doesn't know, or `compatibility` is missing
- **THEN** the entry is kept and shown as untested
