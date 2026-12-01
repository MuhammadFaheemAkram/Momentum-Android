# Architecture

> **Phase 8A (`feature/api-binding`):** the fake API, `DemoDataSeeder` and DTOs are replaced by Retrofit (`MomentumApi`, `AuthApi`), `LocalWriter` (row + outbox in one transaction) and the `core/sync` engine. See [PHASE_8A_SUMMARY.md](PHASE_8A_SUMMARY.md) and [BACKEND_INTEGRATION.md](BACKEND_INTEGRATION.md). The text below describes the v1 app on `main`.

Momentum is a single-module Android application organized into clean-architecture-inspired package layers. The boundaries are visible and testable without adding the Gradle complexity of a multi-module project.

## Architectural Goals

- Keep core workflows available offline.
- Keep composables free of persistence and platform API details.
- Keep business rules testable without Android framework dependencies.
- Keep fake network data replaceable without changing feature code.
- Make each feature package understandable in isolation.

## Layers

### UI Layer

Packages under `feature/` contain Compose screens, feature-specific UI models, and Hilt ViewModels. Route-level composables obtain a ViewModel, collect its immutable `StateFlow` with `collectAsStateWithLifecycle`, render state, and forward user events. Smaller composables receive values and callbacks so they remain reusable and preview-friendly.

Implemented feature packages are `dashboard`, `habits`, `createhabit`, `habitdetail`, `routines`, `goals`, `achievements`, `analytics`, `search`, and `settings`. Search currently renders a placeholder rather than a functional global search.

### ViewModel Layer

Hilt ViewModels coordinate use cases and convert domain models into screen-specific immutable `UiState` values. Most combine repository `Flow`s with private control state and expose the result through `stateIn(SharingStarted.WhileSubscribed(...))`.

Loading, empty, error, and content presentations are represented by fields in state and rendered by shared design-system components. Business calculations stay in use cases or repositories rather than composables.

### Domain Layer

The `domain/` package contains Android-independent models, repository contracts, and focused use cases. It owns rules such as habit validation, streak calculation, goal progress clamping, routine item ordering, achievement evaluation, analytics generation, notification scheduling intent, and settings updates.

### Repository Layer

Repository interfaces live in `domain/repository`; implementations live in `data/repository` or `data/settings`. This dependency direction lets ViewModels and use cases depend on stable contracts rather than Room, DataStore, or the fake API.

Repository implementations map data and preserve Room as the product-data source of truth. Synced DTOs are written to Room, and the UI continues observing DAO `Flow`s instead of receiving network responses directly.

### Data Layer

- Room stores habits, completions, routines and their items, goals, achievements, and reminders.
- Preferences DataStore stores dark mode, dynamic color, notification state, default reminder time, and first-launch completion.
- `FakeHabitApiService` returns deterministic DTOs with a simulated delay.
- Mapper functions translate DTO → entity and entity → domain model.
- `DemoDataSeeder` serializes the initial fake synchronization with a `Mutex`.

### Core and Platform Layer

The `core/` package contains shared infrastructure:

- `common`: clock and dispatcher abstractions
- `database`: Room database, DAOs, entities, and relations
- `datastore`: preference keys
- `designsystem`: theme and reusable Compose components
- `navigation`: route catalog, app shell, and navigation graph
- `network`: fake API contract, implementation, and demo records
- `notification`: notification abstraction, channels, and Android implementation
- `worker`: scheduler abstraction, WorkManager implementation, workers, names, and factory

### Dependency Injection

Hilt modules under `di/` provide repository bindings, Room and its DAOs, DataStore, coroutine dispatchers, clock, fake API, notification service, and scheduler abstractions. `MomentumApp` is the Hilt application entry point and supplies custom WorkManager configuration.

## Data Flow

```text
Compose UI
  -> user action
ViewModel
  -> use case
Repository contract
  -> repository implementation
Room / DataStore / fake API
  -> Flow of mapped domain models
ViewModel StateFlow
  -> lifecycle-aware collection
Compose UI
```

Fake synchronization has a one-way data boundary:

```text
FakeHabitApiService -> DTO -> mapper -> Room entity -> DAO -> domain model -> UI state
```

Workers follow the same rule: they call repositories and notification abstractions instead of reaching into UI code or database internals.

## Navigation

`MomentumDestination` is the central route catalog. `MomentumAppShell` owns the `NavHostController`, Material 3 drawer, bottom navigation, top bar, and create-habit floating action button. `MomentumNavGraph` maps routes to screens and declares the `habitId` argument for Habit Detail. Bottom-bar navigation saves and restores destination state.

## One-Time Effects

Create Habit and Habit Detail use `Channel` plus `receiveAsFlow` for navigation and snackbar effects. This keeps transient actions separate from durable screen state and prevents them from replaying merely because Compose recomposes.

## App Startup

`MomentumApp` creates notification channels and supplies a `Configuration` containing `MomentumWorkerFactory`. The manifest removes WorkManager's default initializer so the custom worker factory can be used.

`MainActivity` observes persisted settings and applies dark theme and dynamic color choices to `MomentumTheme`.

## Platform Boundaries

- `MomentumNotificationService` hides `NotificationManager` and permission checks.
- `ReminderScheduler` hides WorkManager request construction and cancellation.
- `AppClock` makes time-dependent domain logic replaceable in tests.
- Dispatcher qualifiers keep background execution explicit.
- `MomentumWorkerFactory` creates workers with required repositories and services.

## Known Gaps

- Global search is a placeholder.
- Room DAO, repository, ViewModel, worker integration, and Compose UI tests are not implemented.
- Notification permission is checked before delivery, but the app has no user-facing runtime permission request flow.
- Fake cloud sync demonstrates the boundary but does not reconcile with a real backend.
- The project is package-layered inside one Gradle module rather than physically modularized.
