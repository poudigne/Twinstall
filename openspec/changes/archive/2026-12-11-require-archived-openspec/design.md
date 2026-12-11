## Context

`main` is unprotected, and CI has one job ("Build, lint, test"). The repository is public, so classic branch protection is available on the free plan. It is a solo project: the PR author is the repo owner.

## Goals / Non-Goals

**Goals:** no direct commits to `main`, and no merge while an OpenSpec change is still active.

**Non-Goals:** required reviews (GitHub doesn't let authors approve their own PRs, so a solo owner could never merge), and a signed-commit or linear-history policy.

## Decisions

### Check: a shell step, not the OpenSpec CLI
The job lists the directories under `openspec/changes/` other than `archive` and fails if there are any. It needs no Node or OpenSpec install, so it finishes in seconds and has no network dependency.
- *Alternative:* `npx openspec list --json` and check `changes`. Same result, but it adds a dependency and a download to every run.

### Separate job, same workflow
A separate job, "OpenSpec archived", in `ci.yml` gives a clear, separately required status check, and it doesn't wait for the Gradle build.

### Branch protection: classic protection via `gh api`
`PUT repos/{owner}/{repo}/branches/main/protection` with:
- required status checks `Build, lint, test` and `OpenSpec archived`, `strict: true` (up to date with `main`)
- pull requests required, 0 approvals (see Non-Goals)
- `enforce_admins: true`, no force pushes, no deletion

These settings live in GitHub, not in the repo. The spec records them, and the apply step verifies them with `gh api`.

## Risks / Trade-offs

- **[Docs-only PRs need an archived change too]**: no. The check only fails on active changes, so a PR without any OpenSpec change passes.
- **[A proposal can't be merged for review on its own]**: intended. Review happens on the PR before archiving.
