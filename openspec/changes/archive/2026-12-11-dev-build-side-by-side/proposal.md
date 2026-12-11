## Why

The Duo now runs the release-signed Twinstall v1.0.0. A debug build has a different signing key, so testing a change means uninstalling the release (losing its settings, skipped versions and install history) and reinstalling it afterwards. The user asked for both to live side by side, with the dev build easy to tell apart.

## What Changes

- Debug builds use the application ID `io.github.poudigne.twinstall.dev`, so they install next to the release instead of replacing it. Each keeps its own data.
- Their launcher name is "Twinstall Dev", and their icon has an amber background with "DEV" on the lower screen. Inside the app, the header and dialogs read "Twinstall (dev)" and the version "1.0.0-dev". Release builds are unchanged.
- Self-update keeps targeting the release package: in a dev build, About's "Update" installs or updates the release Twinstall, never the dev build, and neither build lists the other as a catalog app.

## Capabilities

### New Capabilities
- None.

### Modified Capabilities
- `app-shell`: "App identity" distinguishes release and debug builds.

## Impact

- `app/build.gradle.kts` (`applicationIdSuffix`), `app/src/debug/` (manifest label, icon foreground and background color), `SelfUpdate` (release package constant), README and CLAUDE.md commands that name the debug package.
