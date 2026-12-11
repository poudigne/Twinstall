# app-release Specification

## Purpose

Defines how Twinstall's release APK is signed, versioned and published on GitHub Releases.

## Requirements

### Requirement: Release signing
The release build SHALL be signed with the keystore, alias and passwords given in the environment, and SHALL never require them to be committed. Without them, the release build SHALL still succeed, unsigned.

#### Scenario: Signed release
- **WHEN** `assembleRelease` runs with `TWINSTALL_KEYSTORE`, `TWINSTALL_KEYSTORE_PASSWORD`, `TWINSTALL_KEY_ALIAS` and `TWINSTALL_KEY_PASSWORD` set
- **THEN** the release APK is signed with that key and passes `apksigner verify`

#### Scenario: No signing configuration
- **WHEN** `assembleRelease` runs without those variables
- **THEN** the build succeeds and produces an unsigned APK

### Requirement: Versioning
`versionName` SHALL be `MAJOR.MINOR.PATCH`, and `versionCode` SHALL be `MAJOR*10000 + MINOR*100 + PATCH`, so every later release has a higher code. The first release is `1.0.0` (code 10000).

#### Scenario: First release
- **WHEN** the v1 release is built
- **THEN** its version name is `1.0.0` and its version code is 10000

### Requirement: Release workflow
Pushing a tag `vMAJOR.MINOR.PATCH` SHALL run a workflow that fails unless the tag equals `v` + `versionName`, builds the signed release APK, verifies its signature, and publishes a GitHub Release for the tag with the APK named `twinstall-vMAJOR.MINOR.PATCH.apk` and a `.sha256` file.

#### Scenario: Matching tag
- **WHEN** the maintainer pushes tag `v1.0.0` while `versionName` is `1.0.0` and the signing secrets are set
- **THEN** a GitHub Release `v1.0.0` is published with `twinstall-v1.0.0.apk` and `twinstall-v1.0.0.apk.sha256`

#### Scenario: Mismatched tag
- **WHEN** the maintainer pushes tag `v1.0.1` while `versionName` is `1.0.0`
- **THEN** the workflow fails before building and publishes nothing
