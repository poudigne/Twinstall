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
`versionName` SHALL be `MAJOR.MINOR.PATCH` for a release and `MAJOR.MINOR.PATCH-nightly.N` for a nightly. `versionCode` SHALL be `(MAJOR*10000 + MINOR*100 + PATCH) * 1000 + S`, where `S` is 999 for a release and `min(N, 998)` for a nightly, so every later release has a higher code, and a nightly is above the release before it and below the release it leads to.

#### Scenario: First release
- **WHEN** the v1 release was built, before nightlies existed
- **THEN** its version name was `1.0.0` and its version code 10000, the formula used up to 1.1.1

#### Scenario: Release code
- **WHEN** release 1.1.2 is built
- **THEN** its version name is `1.1.2` and its version code is 10102999, above 1.1.1's 10101

#### Scenario: Nightly between releases
- **WHEN** a nightly is built 7 commits after tag `v1.1.2`, with the Gradle version still 1.1.2
- **THEN** its version name is `1.1.3-nightly.7` and its version code is 10103007, above 1.1.2 and below the 1.1.3 release

### Requirement: Release workflow
Pushing a tag `vMAJOR.MINOR.PATCH` SHALL run a workflow that fails unless the tag equals `v` + `versionName`, builds the signed release APK, verifies its signature, and publishes a GitHub Release for the tag with the APK named `twinstall-vMAJOR.MINOR.PATCH.apk` and a `.sha256` file. Its generated notes SHALL leave out pull requests labelled `catalog`.

#### Scenario: Matching tag
- **WHEN** the maintainer pushes tag `v1.0.0` while `versionName` is `1.0.0` and the signing secrets are set
- **THEN** a GitHub Release `v1.0.0` is published with `twinstall-v1.0.0.apk` and `twinstall-v1.0.0.apk.sha256`

#### Scenario: Mismatched tag
- **WHEN** the maintainer pushes tag `v1.0.1` while `versionName` is `1.0.0`
- **THEN** the workflow fails before building and publishes nothing

#### Scenario: Catalog PRs left out
- **WHEN** release v1.1.2 includes a merged PR that only marked a game playable and one that fixed the app
- **THEN** its notes list the app fix and not the catalog PR

### Requirement: Nightly builds
A workflow SHALL run every night and on demand. When `main` has nothing outside `catalog/` changed since the commit of the `nightly` release, it SHALL publish nothing. Otherwise it SHALL build, lint and test like CI, build the release APK signed with the release key, verify it, and replace the GitHub pre-release tagged `nightly` (moved to that commit) with `twinstall-<versionName>.apk` and its `.sha256`.

#### Scenario: Code changed
- **WHEN** an app fix was merged since the last nightly
- **THEN** the next run publishes a `nightly` pre-release for the new commit and the previous nightly is gone

#### Scenario: Only the catalog changed
- **WHEN** only catalog PRs were merged since the last nightly
- **THEN** the run builds and publishes nothing

#### Scenario: Stable latest unaffected
- **WHEN** a nightly is published after release v1.1.2
- **THEN** GitHub's latest release is still v1.1.2

### Requirement: Nightly version
A nightly's version base SHALL be the Gradle version when tag `v<base>` doesn't exist yet, otherwise the same version with the next patch, and `N` SHALL be the number of commits since the latest `v*` tag.

#### Scenario: After a version bump
- **WHEN** the Gradle version was bumped to 1.2.0, not tagged yet, 3 commits after `v1.1.2`
- **THEN** the nightly is `1.2.0-nightly.3`

### Requirement: Catalog pull requests are labelled
A workflow SHALL label a pull request `catalog` when every file it changes is under `catalog/`, and remove the label when it changes anything else, creating the label if missing.

#### Scenario: Catalog-only PR
- **WHEN** a PR changes only `catalog/catalog.json`
- **THEN** it has the `catalog` label

#### Scenario: Mixed PR
- **WHEN** a labelled PR gets a commit that changes app code
- **THEN** the `catalog` label is removed
