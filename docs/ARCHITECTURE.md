# Architecture

Momentum is organized around clear boundaries between UI, domain logic, data access, and Android platform services.

## Goals

- Keep core workflows available offline.
- Keep composables free of persistence and platform API details.
- Keep business rules testable without Android framework dependencies.
- Make feature packages easy to read and change independently.

## Layers

### UI Layer

Feature packages under `feature/` contain Compose screens and Hilt ViewModels. ViewModels expose immutable StateFlow state and one-time UI effects where needed. Screens render state and send user events back to the ViewModel.

Examples:

- `feature/dashboard`
- `feature/habits`
- `feature/habitdetail`
- `feature/routines`
- `feature/goals`
- `feature/achievements`
- `feature/analytics`
- `feature/settings`

### Domain Layer

The `domain/` package contains models, repository contracts, and use cases. This layer owns business rules such as habit validation, streak calculations, goal progress, routine item ordering, achievement rules, analytics generation, notification scheduling intent, and settings updates.

### Data Layer

The `data/` package implements repository contracts. It maps between Room entities, fake network DTOs, and domain models. Room remains the source of truth for app data.

### Core Layer

The `core/` package contains shared infrastructure:

- `common`: clocks and dispatcher qualifiers
- `database`: Room database, DAOs, entities, and relations
- `datastore`: preference keys
- `designsystem`: theme and reusable UI components
- `navigation`: app destinations and shell
- `network`: fake API service and demo data
- `notification`: notification service abstraction and Android implementation
- `worker`: WorkManager scheduler, workers, and worker factory

### Dependency Injection

Hilt modules under `di/` provide repositories, Room, DataStore, dispatchers, clock, notification services, and WorkManager scheduler abstractions. `MomentumApp` is the Hilt application entry point and provides WorkManager configuration.

## Data Flow

```text
Composable
  -> ViewModel event
  -> Use case
  -> Repository interface
  -> Room/DataStore/fake API implementation
  -> Flow/domain model
  -> ViewModel state
  -> Composable
```

Workers follow the same rule: they call repositories and notification abstractions rather than directly reaching into UI or database internals.

## App Startup

`MomentumApp` creates notification channels and supplies a custom WorkManager `Configuration`. The default WorkManager initializer is removed in the manifest so workers can be created through `MomentumWorkerFactory`.

`MainActivity` observes persisted settings and applies dark theme and dynamic color choices to `MomentumTheme`.

## Boundary Rules

- Composables do not call DAOs, DataStore, WorkManager, or NotificationManager directly.
- Use cases should be small and focused on one behavior.
- Repositories isolate persistence and mapping details.
- Android platform APIs are wrapped in core abstractions before feature code uses them.
- Domain tests should not require a device or emulator.

## Known Gaps

- Search is currently a placeholder UI surface.
- Room DAO and Compose UI tests are documented but not yet implemented.
- Fake cloud sync demonstrates boundaries but does not talk to a real backend.
