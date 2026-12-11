## MODIFIED Requirements

### Requirement: Catalog status on the home screen
The catalog browser's header SHALL show the catalog status in text: the number of available apps and the catalog's `updatedAt` date, plus whether the copy is live, offline (saved or bundled), or failed to update. The status SHALL NOT be focusable.

#### Scenario: Live catalog
- **WHEN** the fetch succeeds
- **THEN** the header shows the number of apps and the catalog date

#### Scenario: Offline catalog
- **WHEN** the fetch fails and a saved or bundled copy is used
- **THEN** the header shows the number of apps, the catalog date, and that the catalog is offline
