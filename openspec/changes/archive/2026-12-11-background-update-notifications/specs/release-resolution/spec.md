## MODIFIED Requirements

### Requirement: Limit requests to sources
Twinstall SHALL resolve an app only when its release information is needed: its details are shown, it is installed or updated, it is installed and Twinstall launches or returns to the foreground, or a background update check runs. It SHALL reuse a result for at least 30 minutes, and SHALL send conditional requests (ETag) to GitHub, so browsing does not exhaust GitHub's rate limit. When the user has set a GitHub token, requests to GitHub SHALL send it.

#### Scenario: Browse back and forth
- **WHEN** the user moves away from an app and back within 30 minutes
- **THEN** its release information is shown again without a new request

#### Scenario: Rate limited
- **WHEN** GitHub answers that the rate limit is exhausted
- **THEN** the details say that the release can't be checked right now and when to retry, and the primary action is unavailable for that app

#### Scenario: Launch checks only installed apps
- **WHEN** Twinstall launches with 4 of 11 catalog apps installed and an empty cache
- **THEN** it looks up those 4 apps (plus the focused one) and no others

#### Scenario: Token raises the limit
- **WHEN** a GitHub token is set in Settings and Twinstall looks up a GitHub release
- **THEN** the request is authenticated with that token
