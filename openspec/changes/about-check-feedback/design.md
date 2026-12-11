## Context

`checkSelf()` calls `ReleaseRepository.resolve(force = true)`. The repository publishes `ReleaseInfo.Loading` only when nothing is cached, so a forced re-check goes straight from Resolved to the same Resolved: no state change, no recomposition.

## Decisions

- **State in the view model, not the repository.** `selfCheck: SelfCheck` (`checking: Boolean`, `checkedAt: Instant?`) is a `MutableStateFlow` combined into `BrowseUiState` and passed into `SelfUpdateState`. Publishing `Loading` from the repository on every forced resolve would also blank the release for the Start legend and the details while checking; a separate flag avoids that.
- **Minimum visible time:** the check takes at least 600 ms (`delay` for the remainder), so a 304 that answers in 50 ms still shows "Checking…". A second press while checking is ignored.
- **Check time:** recorded when the check ends (success or failure), shown with `DateFormat.getTimeFormat(context)` as "Checked at {time}." appended to the status line. Not persisted: it's feedback for this session.
- **Button:** "Checking…" and disabled while checking; focus stays on it (the D-pad still works, A does nothing).

## Risks / Trade-offs

- **[600 ms feels slow]** → Short enough not to annoy, long enough to read; adjustable in one constant.
