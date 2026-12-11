## Why

Since Milestone 6, Twinstall shows updates for installed apps, but only while it's open. Users of a handheld rarely open an installer just to check, so updates go unnoticed. GitHub's anonymous limit (60 requests per hour) is also shared by everything on the same network, and a personal token raises it to 5,000.

This is **Milestone 7 (`background-update-notifications`)** in `docs/PROJECT_PLAN.md`: a periodic background check with notifications, and settings for the interval and the token.

Planned while the user was away, building on Milestone 6 (stacked PR). The decisions recorded here are for their review.

## What Changes

- **Periodic update check.**
  - A WorkManager periodic job checks every installed catalog app for updates, using Milestone 6's rules (recorded release per channel, or lenient comparison).
  - It runs on any network, not when the battery is low. The default is every 24 hours.
  - The schedule is set at app start and whenever the interval changes, and survives reboots.
- **Update notification.**
  - When the check finds updates the user hasn't been told about, it posts one summary notification, e.g. "2 updates available" with "GBADuo v1.0.7, RetroDS v1.2.1".
  - Tapping it opens Twinstall on the Installed tab.
  - An update is notified once per release: the same release isn't announced again on the next check, but a newer one is.
  - Nothing is posted without notification permission (asked on the first download since Milestone 5), or when the "Updates" channel is turned off in Android's settings.
- **Settings.**
  - **Start** opens a Twinstall menu with **Settings**. It's also the future home of Sort and filter (Milestone 9), so Start stays a menu.
  - The settings are a controller-usable list:
    - **Check for updates:** Off / every 6 / 12 / 24 hours. A cycles through the values.
    - **GitHub token:** not set / set. A opens an entry dialog; "Clear" removes it.
    - **Notifications:** on or off, with a shortcut to Android's notification settings for Twinstall.
  - Settings are stored on the device. The token is never logged or shown again after entry, only "set".
- **GitHub token.** When set, GitHub requests send it (`Authorization: Bearer`), raising the limit. A rejected token (401) is reported in Settings and the request is retried without it.

**Out of scope:**
- Installing updates automatically in the background.
- Per-app notification preferences.
- A token for other hosts.
- Sort and filter (Milestone 9).

## Capabilities

### New Capabilities
- `update-checks`: the periodic check, its schedule, the update notification and its deduplication.
- `app-settings`: the Start menu, the Settings screen (interval, token, notifications), and how settings are stored.

### Modified Capabilities
- `release-resolution`: "Limit requests to sources": background checks, and the optional token.
- `catalog-browsing`: "Controller-only operation": Start, and the "Start Menu" legend.

## Impact

- App:
  - New `updates/` package (`UpdateCheckWorker`, `UpdateNotifier`, scheduling).
  - New `settings/` package (`Settings` store on SharedPreferences, Settings UI).
  - `GitHubResolver` gains a token provider.
  - `MainActivity` handles the notification's "open Installed" intent.
  - `BrowseScreen` handles Start.
- No new dependency (WorkManager since Milestone 5) and no new permission (`POST_NOTIFICATIONS` since Milestone 5).
- Docs: `README.md` (background checks, settings, token) and `docs/PROJECT_PLAN.md` (Start in the controller mapping, the `updates/` and `settings/` packages).
