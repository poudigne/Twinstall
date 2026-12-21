## ADDED Requirements

### Requirement: Download page apps are not resolved
For an app with a `page` source, Twinstall SHALL NOT look up a latest release or contact the page. Where other apps show their latest version, date and size, the details SHALL show "Download from <host>", where <host> is the page URL's host without a leading `www.`.

#### Scenario: Details of a download page app
- **WHEN** the details of an app whose source is `page` with url `https://www.nexusmods.com/stardewvalley/mods/55498` are shown
- **THEN** they show "Download from nexusmods.com", with no version, date, size or "Checking the latest version…"

#### Scenario: No request to the page
- **WHEN** a `page` app is focused, installed, or included in a background check
- **THEN** Twinstall makes no request to its page URL
