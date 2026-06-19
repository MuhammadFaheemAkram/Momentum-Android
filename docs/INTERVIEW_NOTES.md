# Interview Notes

These answers use Momentum as the concrete example. They are concise starting points; in an interview, follow each answer with a trade-off or a file you can discuss.

## Architecture and State

### Why use MVVM here?

MVVM separates rendering from coordination. Compose screens render immutable state and send events, while ViewModels survive configuration changes, collect repository streams, call use cases, and expose screen state. That keeps recomposition cheap and prevents Android UI code from owning persistence logic.

### Why expose immutable `StateFlow`?

Only the ViewModel should mutate its state. Exposing `StateFlow` lets the UI observe current and future values without being able to write them. It also gives Compose a stable, lifecycle-aware state source.

### Why use `collectAsStateWithLifecycle`?

It stops active collection when the screen lifecycle is not in a collecting state. That avoids unnecessary upstream work and ties Flow observation to Android visibility safely.

### How are one-time events handled?

Create Habit and Habit Detail send navigation and snackbar effects through a `Channel` exposed as a Flow. These events should be consumed once, while screen data belongs in `StateFlow`. A production review should still consider delivery semantics if the UI is temporarily absent.

### How are loading, empty, success, and error states represented?

Feature `UiState` data classes carry loading and error fields alongside content lists or models. Compose selects shared loading, empty, or error components based on that state. Errors from seed or mutation calls are captured in ViewModels rather than thrown through composables.

## Domain and Data

### Why use repository interfaces?

They hide whether data comes from Room, DataStore, a fake API, or a future real backend. Domain and feature code depend on capabilities, while data implementations own storage and mapping details. This also lets unit tests use small fakes.

### Why have use cases when repositories already exist?

Repositories describe data operations; use cases express application behavior and rules. `CreateHabitUseCase` validates input, streak use cases calculate sequences, and achievement use cases encode thresholds. Thin delegating use cases are a trade-off: they preserve a uniform boundary but can add ceremony.

### Why separate DTO, entity, domain, and UI models?

They change for different reasons. An API can rename fields, a Room entity needs indexes and storage-friendly types, a domain model should express business concepts, and a UI model may carry formatted text. Mapping pays a small code cost to prevent one schema change from rippling through the app.

### Why is Room the source of truth?

Screens observe Room even after fake network synchronization. This provides stable offline behavior and one observable product-data source. A sync response is persisted first, then naturally reaches the UI through DAO Flow emissions.

### Why use both Room and DataStore?

Room is designed for structured, related, queryable records such as habits and completions. DataStore is suited to a small preference state such as theme and notification settings. Putting all records in DataStore would make relationships and queries awkward; putting simple preferences in Room would add unnecessary schema work.

### What does offline-first mean in this app?

Core reads and writes operate on the local database, so habits, goals, routines, achievements, and reminders remain available without a network. The fake API populates Room rather than bypassing it. The current sample does not yet implement production conflict resolution or durable sync metadata.

### How would you replace the fake API with a real backend?

Keep `HabitApiService` as the seam, add a Retrofit implementation and remote DTOs, then make repository sync transactional and failure-aware. Add authentication, timestamps or versions, tombstones, durable sync status, retries, and explicit conflict rules. UI and domain contracts should require little or no change.

## Android Platform

### How does dependency injection help?

Hilt creates the object graph and makes dependencies explicit through constructors. Modules decide which repository, fake API, notification service, and scheduler implementation satisfies each interface. The same boundaries let tests pass fake repositories or a fixed clock.

### How does navigation work?

Routes are centralized in `MomentumDestination`; the app shell owns the `NavController`; the graph connects routes to screens. Screens receive navigation lambdas rather than depending on the controller. Habit Detail uses a typed string argument name, `habitId`, although a future version could adopt type-safe route serialization.

### Why wrap notifications?

`MomentumNotificationService` keeps Android framework details and permission checks outside workers and features. Workers ask for a domain-relevant notification action, making them easier to understand and eventually easier to test.

### Why wrap WorkManager in `ReminderScheduler`?

Scheduling intent belongs to application behavior, while request builders, constraints, policies, and unique work names are Android details. The abstraction prevents these details from spreading into ViewModels and use cases.

### How are workers injected?

`MomentumApp` provides a custom WorkManager `Configuration`, and `MomentumWorkerFactory` constructs the four workers with repositories, analytics, achievement logic, and notification services. The manifest removes WorkManager's default initializer so this factory is used.

### What notification-permission gap remains?

The app declares `POST_NOTIFICATIONS` and checks permission before posting on Android 13+, but no Compose flow requests that runtime permission from the user. A robust implementation would explain the benefit, request at an appropriate moment, and handle denial without pretending notifications are active.

## Testing and Scale

### What is tested today?

There are 23 JUnit host tests covering habit, streak, goal, routine, achievement, analytics, settings, and reminder-delay rules. They use small fake repositories. There are no ViewModel, repository, Room, worker integration, navigation, or Compose UI tests yet.

### What would you test next?

Start with Room DAO and repository tests because persistence is the source of truth. Then test ViewModel state/effects, scheduler request construction, worker outcomes, and critical Compose flows such as creating and completing a habit.

### How would you scale the project?

First preserve package boundaries and add tests around contracts. If build times or team ownership justify it, split design system, database, network, domain, and features into Gradle modules. Add a real sync engine, migrations, observability, type-safe navigation, accessibility checks, and CI coverage gates only as product complexity demands them.

### What trade-off does the single-module structure make?

It keeps a portfolio project easy to build and explore but does not enforce dependencies at compile time. Packages communicate intent; Gradle modules would enforce it more strongly at the cost of configuration and build-graph complexity.

### What would you improve before calling it production-ready?

Implement real search and notification permission UX, add database migrations and broad test coverage, design durable synchronization, audit accessibility, secure any backend credentials, add crash/metrics observability, verify backup behavior, and establish signed release automation.
