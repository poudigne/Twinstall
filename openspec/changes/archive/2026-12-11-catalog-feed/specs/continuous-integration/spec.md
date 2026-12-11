## ADDED Requirements

### Requirement: CI validates the catalog
The CI workflow SHALL run a **Catalog valid** check on every pull request and push to `main`. It SHALL validate `catalog/catalog.json` against `catalog/schema.json`, and enforce the catalog rules a schema cannot express (unique ids and package names, valid regular expressions with a version capture group). It SHALL fail and name the offending entry when any rule is broken. The check SHALL NOT depend on third-party sites being reachable.

#### Scenario: Catalog breaks the schema
- **WHEN** a pull request changes `catalog/catalog.json` so that it no longer validates against the schema
- **THEN** the "Catalog valid" check fails and its log names the failing entry and field

#### Scenario: Duplicate package name
- **WHEN** a pull request adds an entry whose `packageName` is already used
- **THEN** the "Catalog valid" check fails and names both entries

## MODIFIED Requirements

### Requirement: Main accepts changes only through pull requests
The `main` branch SHALL accept changes only through a pull request whose required checks ("Build, lint, test", "OpenSpec archived" and "Catalog valid") pass against the latest `main`. Direct pushes, force pushes and branch deletion SHALL be rejected, including for administrators.

#### Scenario: Direct push to main
- **WHEN** anyone pushes a commit directly to `main`
- **THEN** GitHub rejects the push

#### Scenario: Pull request with a failing required check
- **WHEN** a pull request's "Build, lint, test", "OpenSpec archived" or "Catalog valid" check fails
- **THEN** the pull request cannot be merged
