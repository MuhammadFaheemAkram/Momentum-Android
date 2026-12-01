# Learning Notes

This guide connects the Android concepts in Momentum to concrete code in the repository. It describes the current implementation rather than the larger feature list from the original prompt.

## MVVM in This Project

Each implemented feature has a Compose screen and a Hilt ViewModel. The screen renders immutable state and reports user intent; the ViewModel coordinates use cases and prepares display-ready state. For example, `HabitsScreen` does not query Room or calculate filters—it collects `HabitsViewModel.uiState` and invokes ViewModel event functions.

MVVM is valuable here because configuration changes and recomposition do not become business events. The ViewModel owns ongoing state, while Compose can redraw freely.

## Jetpack Compose and State Hoisting

Route-level composables obtain ViewModels and collect state with `collectAsStateWithLifecycle`. Reusable components under `core/designsystem/component` and smaller feature composables accept values and callbacks. This is state hoisting: ownership stays above the rendering component, which makes UI pieces easier to reuse and test.

Material 3 supplies the app shell, drawer, navigation bar, cards, chips, dialogs, progress indicators, and theming. `MomentumTheme` applies the persisted dark-mode and dynamic-color settings.

## Flow, StateFlow, and Coroutines

Room DAOs and DataStore expose cold `Flow`s. ViewModels combine those streams with screen controls, map them into `UiState`, and convert them to hot `StateFlow`s using `stateIn`. Compose collects the result only while its lifecycle is active.

Suspending writes run in `viewModelScope`. Repository implementations use an injected I/O dispatcher where appropriate. This keeps long-running work away from the main thread and automatically cancels feature work when its ViewModel is cleared.

## Immutable State and One-Time Effects

Screen state is represented by data classes such as `DashboardUiState` and `CreateHabitUiState`. ViewModels expose `StateFlow`, not the mutable state holder, so callers cannot change state behind the ViewModel's back.

Create Habit and Habit Detail use a `Channel` exposed through `receiveAsFlow` for snackbar and navigation effects. Durable data belongs in state; a one-time instruction does not.

## Repository Pattern and Use Cases

Domain repository interfaces define what the app can do without saying how data is stored. Data-layer implementations know about DAOs, DataStore, DTOs, and mappers. This means a feature can observe `HabitRepository` without depending on Room.

Use cases give business actions names and focused test surfaces. Examples include:

- `CreateHabitUseCase` validates and constructs a habit.
- `CalculateCurrentStreakUseCase` and `CalculateLongestStreakUseCase` implement date-sequence rules.
- `UpdateGoalProgressUseCase` clamps progress to valid bounds.
- `EvaluateAchievementRulesUseCase` decides which badges qualify.
- `GenerateWeeklyReportUseCase` aggregates completion history.

Some use cases are thin delegators. That is acceptable when they preserve a consistent domain boundary, but unnecessary layers should not be added merely for symmetry.

## Model Separation and Mapping

Momentum separates network DTOs, Room entities, domain models, and selected UI models:

```text
Fake API DTO -> Room entity -> domain model -> feature UI model
```

Each representation serves a different concern. DTOs can follow an API contract; entities can include database indexes and storage-friendly strings; domain models can use enums and sealed types; UI models can contain formatted labels and progress values. Mapper files prevent those concerns from leaking across layers.

## Hilt Dependency Injection

`@HiltAndroidApp` starts the graph in `MomentumApp`, `@AndroidEntryPoint` enables injection in `MainActivity`, and `@HiltViewModel` creates feature ViewModels. Modules bind repository interfaces and provide infrastructure such as Room, DataStore, dispatchers, the fake API, notification service, and scheduler.

Constructor injection makes dependencies visible and lets tests replace repositories or the clock with small fakes.

## Room and Offline-First Data

`MomentumDatabase` contains seven entities and six DAOs. DAO queries return `Flow`, so a Room write automatically propagates through repositories and ViewModels to Compose.

Offline-first here means the UI's product data comes from Room. Fake network synchronization writes into Room; it is not a second state source observed directly by the UI. This is a simple source-of-truth design, although production synchronization would also need conflict rules and sync metadata.

## DataStore Preferences

Preferences DataStore stores small settings: dark mode, dynamic color, notifications, default reminder time, and first-launch completion. `DefaultSettingsRepository` maps preferences into `UserSettings`. UI code never reads DataStore keys directly.

Room is appropriate for related structured records and queries; DataStore is appropriate for a small preference document. They are complementary rather than interchangeable.

## Navigation Compose

`MomentumDestination` defines routes. `MomentumAppShell` owns shared navigation chrome, and `MomentumNavGraph` maps routes to feature screens. Habit Detail demonstrates an argument-bearing route with `habitId`. Navigation lambdas are passed into screens, keeping the `NavController` out of feature ViewModels.

## Fake API and Demo Seeding

(The v1 app on `main`. Replaced by the real sync in Phase 8A: see "Offline-First Sync" below.)

`HabitApiService` is an interface. `FakeHabitApiService` returns deterministic DTOs with an artificial delay, and repository sync functions map and persist them. `DemoDataSeeder` coordinates all repository sync calls and uses a `Mutex` plus an in-memory flag to avoid duplicate work within one process.

A Retrofit implementation could replace the fake service, but production sync would need durable status and conflict handling beyond the current demonstration.

## WorkManager and Notifications

`ReminderScheduler` keeps WorkManager types out of domain and feature code. `WorkManagerReminderScheduler` constructs unique periodic work for reminders, summaries, achievement checks, and fake sync. `MomentumWorkerFactory` supplies dependencies to four `CoroutineWorker` implementations.

`MomentumNotificationService` keeps `NotificationManager` behind an interface. The Android implementation creates three channels, builds notifications, and checks the Android 13+ permission before delivery. The app declares the permission but does not yet present a runtime permission request UI.

## Testing Lessons

The current 23 JUnit tests target pure rules and use tiny fake repositories. This makes them fast and readable. The suite demonstrates a useful first testing layer, not complete coverage: Room, repositories, ViewModels, workers, navigation, and Compose still need dedicated tests.

See [TESTING.md](TESTING.md) for commands and the coverage matrix.

## Offline-First Sync (Phase 8A)

- **Outbox:** write the row and a pending mutation in ONE Room transaction; send later. The user never waits for the network, and an edit can't be lost between "saved" and "queued".
- **Diff-based mutations:** only the changed fields, with their previous values (`base`). The server merges two devices per field; a counter adds increments.
- **Exactly-once:** a `mutationId` made at edit time and resent unchanged on retries; the server stores and replays its answer.
- **Push, then pull.** Don't let a pulled or pushed-back row overwrite a newer pending local edit.
- **Cursor in the same database** as the data, saved in the page's transaction.
- **`@Insert(REPLACE)` is DELETE + INSERT:** with `ForeignKey(onDelete = CASCADE)` it deletes children. Use `@Upsert`.
- **A habit day is a local date:** never `millis / 86_400_000` (that's the UTC day).
- **WorkManager for sync:** network constraint, exponential backoff, unique work with `APPEND_OR_REPLACE`, plus an in-process debounce.
- **Hilt + WorkManager:** don't call `WorkManager.getInstance()` in a constructor that Hilt may run while injecting the `Application` (it asks the Application for its worker factory). Get it lazily.

## Server Read Models (Phase 8B)

- **Facts sync, numbers are read.** Check-ins and titles are edited offline and merged. Streaks, scores and badge progress come from the server, cached, so there's one rule set for every device.
- **ETag / 304:** store each answer with its ETag; send `If-None-Match`; an unchanged answer costs an empty 304.
- **Say when numbers are stale:** with pending edits, the screen says the numbers update after the next sync.
- **Real migrations once data is precious:** the outbox holds edits that exist nowhere else. Test with `MigrationTestHelper` and the exported schemas.
- **Removing `androidx.startup`'s provider** removes every initializer behind it (ProcessLifecycleOwner too). To stop only WorkManager's, remove its `<meta-data>`.
- **Debounce + mapLatest** for search: no request per keystroke, and no old answer overwriting a newer one.

## Practical Review Checklist

- Can the UI be redrawn from `UiState` alone?
- Is business logic outside composables?
- Does mutable state stay private to its owner?
- Do data-source types stop at the repository boundary?
- Is Room the source observed by product screens?
- Is a transient event modeled as an effect rather than durable state?
- Can time, storage, and platform services be replaced in tests?
- Does documentation distinguish implementation from roadmap?
