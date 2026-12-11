## ADDED Requirements

### Requirement: OpenSpec changes are archived before merge
The CI workflow SHALL fail when `openspec/changes/` contains any directory other than `archive/`, so a pull request can only merge after its OpenSpec change is archived and its specs are synced.

#### Scenario: Active change in a pull request
- **WHEN** a pull request contains `openspec/changes/<name>/` that is not under `archive/`
- **THEN** the "OpenSpec archived" check fails and names the active change

#### Scenario: Change archived
- **WHEN** every change in the pull request has been moved to `openspec/changes/archive/`
- **THEN** the "OpenSpec archived" check passes

### Requirement: Main accepts changes only through pull requests
The `main` branch SHALL accept changes only through a pull request whose required checks ("Build, lint, test" and "OpenSpec archived") pass against the latest `main`. Direct pushes, force pushes and branch deletion SHALL be rejected, including for administrators.

#### Scenario: Direct push to main
- **WHEN** anyone pushes a commit directly to `main`
- **THEN** GitHub rejects the push

#### Scenario: Pull request with a failing required check
- **WHEN** a pull request's "Build, lint, test" or "OpenSpec archived" check fails
- **THEN** the pull request cannot be merged
