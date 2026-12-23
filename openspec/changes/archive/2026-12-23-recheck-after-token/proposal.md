# Proposal

## Why

When GitHub's anonymous rate limit is reached, Twinstall remembers the "rate limited" result until GitHub's reset time. Saving a GitHub token in Settings doesn't clear it, so apps keep showing "GitHub limits how often Twinstall can check. Try again after 10:32." for up to an hour, even though an authenticated check would now succeed. The only workaround is to force-stop Twinstall.

## What Changes

- Saving or clearing the GitHub token makes Twinstall forget every remembered failed lookup (rate limited, unreachable, no matching APK, and so on). It keeps successful results, which are still valid.
- Right after the token changes, Twinstall looks up again the apps that need it now: Twinstall itself, the installed catalog apps and the focused app. These lookups use the new token, so update marks and the details recover without a restart.
- Apps that are not installed and not focused are still only looked up when they're needed.

Out of scope:
- Forgetting successful results or the stored ETags.
- Changing the background update check, which already builds its own lookups each run.
- Testing the token before saving it.
- A shared `releases.json` that avoids per-user rate limits (a separate idea).

Roadmap: a follow-up fix to Milestone 7 (`background-update-notifications`, which added the token setting). It isn't a new milestone.

## Capabilities

### New Capabilities
(none)

### Modified Capabilities
- `release-resolution`: adds a requirement that changing the GitHub token drops remembered failures and looks up the needed apps again right away.

## Impact

- `release/ReleaseRepository.kt`: a new `forgetFailures()`.
- `ui/browse/BrowseViewModel.kt`: a new `tokenChanged()` that forgets the failures and re-resolves Twinstall itself, the installed apps and the selected app.
- `MainActivity.kt`: `saveToken` calls it after `Settings.setGithubToken`.
- Tests: `ReleaseRepositoryTest` and `BrowseViewModelTest`.
- No catalog, schema or dependency changes.
