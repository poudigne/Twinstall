## ADDED Requirements

### Requirement: Download page apps have no updates
An installed app with a `page` source SHALL never have an update: it SHALL NOT be looked up at launch or in background checks, SHALL show the installed marker and never the update mark, SHALL NOT count toward the Installed tab's update count, and SHALL NOT be announced in an update notification.

#### Scenario: Installed download page app at launch
- **WHEN** a `page` app is installed and Twinstall launches
- **THEN** its card shows the installed marker, it appears in the Installed tab, and the Installed tab's update count doesn't include it

#### Scenario: Background check
- **WHEN** the background check runs and a `page` app is installed
- **THEN** no update notification mentions it
