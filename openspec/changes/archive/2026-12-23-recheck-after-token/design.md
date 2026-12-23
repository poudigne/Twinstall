# Design

## Context

`ReleaseRepository` keeps one in-memory entry per app. A success expires after 30 minutes. A failure expires after 1 minute, except a `RateLimited` failure, which lasts until GitHub's `X-RateLimit-Reset`. `resolve()` returns the cached entry while it's fresh. `GitHubResolver` reads the token from `Settings` on every request, so the token is used as soon as it's saved. The cached failure is what blocks it.

`BrowseViewModel` resolves Twinstall itself at start, the installed apps whenever the installed set changes, and the selected app when the selection settles. None of these run again when the token changes. Settings saves the token through `MainActivity.settingsActions.saveToken`, which calls `Settings.setGithubToken`.

## Goals / Non-Goals

**Goals:**
- A saved or cleared token takes effect at once for the apps on screen and the installed ones.
- Successful results stay cached, so the change doesn't spend requests.

**Non-Goals:**
- Clearing ETag bodies, or changing TTLs.
- The background `UpdateChecker`: each run is a fresh pass, and it doesn't share this in-memory cache with the browser.

## Decisions

- **`ReleaseRepository.forgetFailures()`** removes every failure entry from the cache. It leaves `releases` (the published state) as it is: the next `resolve()` replaces the `Failed` info with fresh results. Since the cached entry is gone, `resolve()` publishes `Loading` first, so the details show "Checking…" again. This is better than `force = true` on every app, which would also re-request successes.
- **`BrowseViewModel.tokenChanged()`** calls `forgetFailures()`, then launches `resolve()` for `SelfUpdate.app`, every installed catalog app that isn't a `page` app, and the selected app. It is the same set as launch, so it reuses the same filtering. Apps with a fresh success are answered from the cache and cost no request.
- **Hook:** `MainActivity.saveToken` calls `viewModel.tokenChanged()` after `settings.setGithubToken`. An alternative was to observe `settings.githubToken` in the view model or the Application. The explicit call is simpler to test, and the dialog is the only place that changes the token. A 401 doesn't change the token (it only marks it rejected), so it doesn't trigger a recheck.
- **Concurrency:** `resolve()` already serialises per app with a mutex. A lookup in flight when the token changes may still store a failure made without the token. That's a rare race, and it expires on the normal TTL or the next token change.

UI and controller: no new screens or inputs. After saving in the token dialog (D-pad, A), the details on the bottom screen, or in the list-detail pane on single-screen devices, show "Checking…" and then the result. Nothing changes for touch or controller.

## Risks / Trade-offs

- [Saving a token several times quickly re-checks the failed apps each time] → Each recheck covers at most the installed apps plus 2, and successes are cached, so the cost is small.
- [A recheck that is still rate limited (e.g. the token was rejected, falling back to anonymous) shows the same error again] → That's correct, and Settings already reports "Rejected by GitHub".
