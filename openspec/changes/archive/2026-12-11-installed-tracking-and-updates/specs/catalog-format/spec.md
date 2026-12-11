## ADDED Requirements

### Requirement: Version name pattern
An app entry MAY have `versionNamePattern`, a regular expression whose group 1 is the part of the installed app's version name to compare with release tags. It is for apps whose version names differ from their tags in a way lenient comparison gets wrong. Catalog validation SHALL check that it compiles and has a group 1.

#### Scenario: Pattern applied
- **WHEN** an entry has `versionNamePattern` `^build-(\d+)` and the installed version name is `build-42-release`
- **THEN** `42` is compared with the latest release tag

#### Scenario: Invalid pattern
- **WHEN** an entry's `versionNamePattern` does not compile, or has no group 1
- **THEN** catalog validation fails and names the entry
