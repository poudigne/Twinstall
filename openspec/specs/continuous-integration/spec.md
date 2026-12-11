# continuous-integration Specification

## Purpose

Defines the automated checks that run on the public GitHub repository for every change, so broken builds, lint errors and failing tests are caught before they reach `main`.

## Requirements

### Requirement: CI runs on pull requests and main
The repository SHALL run the CI workflow on every pull request targeting `main` and on every push to `main`.

#### Scenario: Pull request opened
- **WHEN** a pull request targeting `main` is opened or updated
- **THEN** the CI workflow runs and its result is shown on the pull request

#### Scenario: Push to main
- **WHEN** a commit is pushed or merged to `main`
- **THEN** the CI workflow runs on that commit

### Requirement: CI builds, lints and tests the app
The CI workflow SHALL build the debug APK, run Android lint and run the unit tests, and SHALL fail if any of the three fails.

#### Scenario: Failing unit test
- **WHEN** a pushed commit contains a failing unit test
- **THEN** the CI run is marked failed

#### Scenario: Lint error
- **WHEN** a pushed commit introduces an Android lint error
- **THEN** the CI run is marked failed

#### Scenario: All checks pass
- **WHEN** the app builds, lint reports no errors and all unit tests pass
- **THEN** the CI run is marked successful

### Requirement: CI publishes build outputs
Each CI run that gets past the build SHALL upload the debug APK, and each run SHALL upload the lint and test reports as downloadable artifacts, including when checks fail.

#### Scenario: Download APK from a run
- **WHEN** a CI run succeeds
- **THEN** the run page offers the debug APK as a downloadable artifact

#### Scenario: Inspect a failing run
- **WHEN** a CI run fails during lint or tests
- **THEN** the lint and test reports are still available as artifacts of that run

### Requirement: OpenSpec changes are archived before merge
The CI workflow SHALL fail when `openspec/changes/` contains any directory other than `archive/`, so a pull request can only merge after its OpenSpec change is archived and its specs are synced.

#### Scenario: Active change in a pull request
- **WHEN** a pull request contains `openspec/changes/<name>/` that is not under `archive/`
- **THEN** the "OpenSpec archived" check fails and names the active change

#### Scenario: Change archived
- **WHEN** every change in the pull request has been moved to `openspec/changes/archive/`
- **THEN** the "OpenSpec archived" check passes

### Requirement: Main accepts changes only through pull requests
The `main` branch SHALL accept changes only through a pull request whose required checks ("Build, lint, test", "OpenSpec archived" and "Catalog valid") pass against the latest `main`. Direct pushes, force pushes and branch deletion SHALL be rejected, including for administrators.

#### Scenario: Direct push to main
- **WHEN** anyone pushes a commit directly to `main`
- **THEN** GitHub rejects the push

#### Scenario: Pull request with a failing required check
- **WHEN** a pull request's "Build, lint, test", "OpenSpec archived" or "Catalog valid" check fails
- **THEN** the pull request cannot be merged

### Requirement: CI validates the catalog
The CI workflow SHALL run a **Catalog valid** check on every pull request and push to `main`. It SHALL validate `catalog/catalog.json` against `catalog/schema.json`, and enforce the catalog rules a schema cannot express (unique ids and package names, valid regular expressions with a version capture group). It SHALL fail and name the offending entry when any rule is broken. The check SHALL NOT depend on third-party sites being reachable.

#### Scenario: Catalog breaks the schema
- **WHEN** a pull request changes `catalog/catalog.json` so that it no longer validates against the schema
- **THEN** the "Catalog valid" check fails and its log names the failing entry and field

#### Scenario: Duplicate package name
- **WHEN** a pull request adds an entry whose `packageName` is already used
- **THEN** the "Catalog valid" check fails and names both entries
