## 1. CI check

- [x] 1.1 Add the "OpenSpec archived" job to `.github/workflows/ci.yml`. It fails and lists every directory under `openspec/changes/` other than `archive`. Verify locally that the script fails while this change is active and passes once it is archived.

## 2. Branch protection

- [ ] 2.1 Protect `main` with `gh api`: required checks "Build, lint, test" and "OpenSpec archived" (strict), PR required with 0 approvals, `enforce_admins`, no force pushes or deletion. Verify by reading the protection back, and check that a direct `git push` to `main` is rejected.

## 3. Docs

- [ ] 3.1 Update `CLAUDE.md` and `docs/PROJECT_PLAN.md`: archive on the feature branch before merging, and `main` only accepts PRs. Verify that `openspec validate --all` passes.

## 4. Archive

- [ ] 4.1 Archive this change on the branch (sync the `continuous-integration` delta), push, and confirm both checks pass on the PR.
