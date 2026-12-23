## MODIFIED Requirements

### Requirement: Built-in release source
Twinstall SHALL look for its own updates in its GitHub Releases (`poudigne/Twinstall`), a source built into the app, following its update channel. It SHALL NOT depend on the catalog, so a broken or missing catalog can't stop Twinstall from updating itself. Twinstall SHALL NOT appear among the catalog's apps, even if a catalog lists its package. It SHALL be checked at launch and by background checks, with the same resolver, cache and download queue as catalog apps.

#### Scenario: Catalog without Twinstall
- **WHEN** the catalog has no Twinstall entry and a newer Twinstall release is published
- **THEN** Twinstall still finds the update

#### Scenario: Old catalog listing Twinstall
- **WHEN** a saved catalog still lists Twinstall's package
- **THEN** no Twinstall card is shown in any tab

## ADDED Requirements

### Requirement: Releases per channel
On the Stable channel Twinstall SHALL consider only releases with asset `twinstall-vX.Y.Z.apk`. On the Nightly channel it SHALL also consider the `nightly` pre-release (asset `twinstall-X.Y.Z-nightly.N.apk`) and offer the newer of both. A release's version SHALL be read from its asset name.

#### Scenario: Stable ignores nightlies
- **WHEN** Twinstall 1.1.2 is on the Stable channel and nightly `1.1.3-nightly.4` is published
- **THEN** About says "Up to date."

#### Scenario: Nightly offered
- **WHEN** Twinstall 1.1.2 is on the Nightly channel and nightly `1.1.3-nightly.4` is published
- **THEN** About offers "Update to 1.1.3-nightly.4"

#### Scenario: Stable release reaches a nightly user
- **WHEN** Twinstall `1.1.3-nightly.9` is on the Nightly channel and release v1.1.3 is published after it
- **THEN** About offers "Update to v1.1.3"

### Requirement: Update channel
The user SHALL choose Twinstall's update channel, Stable (default) or Nightly, in Settings. Changing it SHALL look up Twinstall's latest release again at once. On Stable while running a nightly, Twinstall SHALL NOT offer an older release (Android can't downgrade), and About SHALL say it stays on this nightly until a newer stable release is out.

#### Scenario: Switch to Nightly
- **WHEN** the user sets the channel to Nightly while a nightly newer than the running release exists
- **THEN** the Start legend shows "Twinstall update" without restarting, and About offers the nightly

#### Scenario: Back to Stable on a nightly
- **WHEN** Twinstall `1.1.3-nightly.4` runs, the user sets the channel to Stable, and the latest release is v1.1.2
- **THEN** no update is offered, and About says Twinstall stays on this nightly until a newer stable release
