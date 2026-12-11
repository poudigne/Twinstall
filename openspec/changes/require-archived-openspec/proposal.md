## Why

`main` has no protection, so commits can be pushed straight to it without CI. OpenSpec changes were also archived in a separate PR after the feature merged, which leaves `main` with specs that don't describe the merged behavior. Every change should arrive on `main` through a pull request, already archived.

## What Changes

- Protect `main` on GitHub: changes arrive only through a pull request, required CI checks must pass, the branch must be up to date, and force pushes and deletion are blocked. This applies to admins too.
- Add a CI job, **OpenSpec archived**, that fails when `openspec/changes/` contains any change other than `archive/`. A pull request can then only merge once its OpenSpec change is archived and its specs are synced to `openspec/specs/`.
- Make both CI jobs required status checks on `main`.
- Update the workflow docs (`CLAUDE.md`, `docs/PROJECT_PLAN.md`): archive the change on the feature branch before merging, not after.

## Capabilities

### New Capabilities
None.

### Modified Capabilities
- `continuous-integration`: adds the archived-change check and the `main` branch protection rules.

## Impact

- `.github/workflows/ci.yml`: new lightweight job.
- GitHub repository settings: branch protection on `main` (applied with `gh api`, not stored in the repo).
- Workflow: a proposal can no longer merge on its own. Propose, apply and archive all land in the same PR.
