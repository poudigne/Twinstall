## ADDED Requirements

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
