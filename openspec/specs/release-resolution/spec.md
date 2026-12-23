# release-resolution Specification

## Purpose

Defines how the Twinstall app finds an app's latest version and APK from the app's catalog source, how it limits requests to the source, and what it tells the user about the release.

## Requirements

### Requirement: Resolve the latest release
For a catalog app, Twinstall SHALL determine its latest version and APK URL from its source with the catalog-format rules: for `github`, the newest non-draft matching release (prereleases only if allowed), versioned by its tag; for `html`, the first page link matching `apkPattern`, versioned by `versionPattern` group 1. It SHALL also report the download size and release date when the source provides them.

#### Scenario: GitHub app
- **WHEN** the details of a GitHub-sourced app are shown and its newest matching release is `v1.0.6` with asset `gbaduo-v1.0.6.apk`
- **THEN** the details show version `v1.0.6`, its release date and the asset's size

#### Scenario: HTML app
- **WHEN** the details of PokeDaisy are shown and its page links to `/dl/v1.7.0/PokeDaisy-1.7.0.apk`
- **THEN** the details show version `1.7.0`, and the download URL is that link resolved against the page

#### Scenario: Prerelease-only project
- **WHEN** an app's entry allows prereleases and its only matching releases are prereleases
- **THEN** the newest prerelease is used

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

### Requirement: Resolution failures are explained
When resolution fails, the details SHALL say why in plain words (no network, source unreachable, no matching APK, page changed), and the primary action SHALL be unavailable until a later resolution succeeds.

#### Scenario: No matching asset
- **WHEN** an app's newest releases have no asset matching `assetPattern`
- **THEN** the details say that no installable APK was found for this app

### Requirement: Download page apps are not resolved
For an app with a `page` source, Twinstall SHALL NOT look up a latest release or contact the page. Where other apps show their latest version, date and size, the details SHALL show "Download from <host>", where <host> is the page URL's host without a leading `www.`.

#### Scenario: Details of a download page app
- **WHEN** the details of an app whose source is `page` with url `https://www.nexusmods.com/stardewvalley/mods/55498` are shown
- **THEN** they show "Download from nexusmods.com", with no version, date, size or "Checking the latest version…"

#### Scenario: No request to the page
- **WHEN** a `page` app is focused, installed, or included in a background check
- **THEN** Twinstall makes no request to its page URL

### Requirement: Token change rechecks failed lookups
When the user saves or clears the GitHub token, Twinstall SHALL forget every remembered failed lookup, including rate limited ones, and SHALL keep successful results. It SHALL then look up Twinstall itself, the installed catalog apps and the focused app again right away, with the new token. Other apps SHALL still be looked up only when needed.

#### Scenario: Token added while rate limited
- **WHEN** MD Companion's details say GitHub limits checks until 10:32, and the user saves a GitHub token in Settings at 9:50
- **THEN** MD Companion is looked up again with the token, and its details show the latest release without restarting Twinstall

#### Scenario: Successful results are kept
- **WHEN** GBADuo's latest release was found 5 minutes ago and the user saves a GitHub token
- **THEN** GBADuo's result is reused and isn't requested again

#### Scenario: Token cleared
- **WHEN** an installed app's lookup failed and the user clears the token
- **THEN** that app is looked up again, anonymously
