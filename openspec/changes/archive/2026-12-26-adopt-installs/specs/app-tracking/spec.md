## ADDED Requirements

### Requirement: Latest release recognized by its hash
For an installed app without a valid record, when its latest release publishes a SHA-256 for its APK and it equals the SHA-256 of the installed APK, Twinstall SHALL record that release as if it had installed it (tag, asset, publish date, installed version code), before deciding whether the app has an update. Otherwise (different hash, unreadable APK, split APKs, no published SHA-256), no record SHALL be written and the lenient comparison SHALL apply.

#### Scenario: Latest release installed elsewhere, quirky version name
- **WHEN** Balatro Dual Screen was sideloaded from release `v1.0`, reports version name `0.1`, has no record, and `v1.0` is its latest release with a published SHA-256 equal to the installed APK's
- **THEN** Twinstall records `v1.0` for it, and it has no update

#### Scenario: Older release installed elsewhere
- **WHEN** GBADuo `1.0.7` was installed elsewhere and its latest release `v1.0.8` publishes a SHA-256 that differs from the installed APK's
- **THEN** no record is written, and GBADuo has an update

#### Scenario: Next release after recognition
- **WHEN** Balatro Dual Screen was recognized as `v1.0` and `v1.1` is published later
- **THEN** Balatro Dual Screen has an update

#### Scenario: No published hash
- **WHEN** PokeDaisy (an `html` source, no SHA-256) is installed without a record
- **THEN** no record is written and its version name is compared leniently

### Requirement: Installed APK hashed once per version
Twinstall SHALL hash an installed APK at most once per installed version (package, version code and last update time), and reuse that hash in later checks until the app is updated or reinstalled.

#### Scenario: Same version next check
- **WHEN** Minish Cap Dual Screen's APK was hashed and a later check runs with the same version installed
- **THEN** the APK is not read again

#### Scenario: App updated
- **WHEN** Minish Cap Dual Screen is updated to another version code
- **THEN** the next check hashes the new APK
