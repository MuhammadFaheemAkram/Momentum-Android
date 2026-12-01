# Momentum

Momentum is an open-source Android habit and productivity app built as a portfolio-quality sample of modern Android engineering. It helps users create habits, track completions and streaks, organize routines, follow goals, unlock achievements, review analytics, and receive scheduled reminders while keeping core data offline-first.

The app has been implemented through **Phase 7: Open Source Polish**. On the `feature/api-binding` branch it syncs with the **Momentum API** (Phase 8A: offline-first two-way sync; Phase 8B: the server's streaks, dashboard, analytics and badges, cached for offline); see [docs/BACKEND_INTEGRATION.md](docs/BACKEND_INTEGRATION.md).

## Features

- Habit creation, archive, delete, completion, skip, and detail flows
- Current and longest streak calculations
- Dashboard summaries backed by Room data
- Daily, weekly, and monthly goals with progress tracking
- Morning and evening routines with editable checklist items
- Achievement rule engine with unlock progress
- Analytics reports, consistency scoring, weekly summaries, and report text
- DataStore-backed settings for theme, dynamic color, notifications, and reminder defaults
- Notification channels for habit reminders, daily summaries, and missed habit follow-ups
- WorkManager scheduling for reminders, daily summary, achievement checks, and fake cloud sync
- Offline-first persistence with Room as the local source of truth
- Hilt dependency injection across app, repositories, use cases, and workers

Search is present in the navigation shell as a placeholder screen and is tracked as future roadmap work.

## Screens

- Dashboard
- Habits
- Create Habit
- Habit Detail
- Routines
- Goals
- Achievements
- Analytics
- Search
- Settings

## Tech Stack

- Kotlin
- Jetpack Compose and Material 3
- Navigation Compose
- Hilt
- Coroutines and Flow
- Room
- DataStore Preferences
- WorkManager
- Android notification APIs
- JUnit for focused unit tests

## Architecture

Momentum uses a clean-architecture-inspired package layout. UI renders immutable state from ViewModels, domain use cases hold business rules, repositories isolate persistence concerns, and platform services are wrapped behind small abstractions.

```text
co/
  bitfuse/
    momentum/
      MomentumApp.kt
      MainActivity.kt
      core/
        common/
        database/
        datastore/
        designsystem/
        navigation/
        network/
        notification/
        worker/
      data/
        achievement/
        goal/
        habit/
        mapper/
        reminder/
        repository/
        routine/
        settings/
      domain/
        model/
        repository/
        usecase/
      feature/
        achievements/
        analytics/
        createhabit/
        dashboard/
        goals/
        habitdetail/
        habits/
        routines/
        search/
        settings/
      di/
```

More detail is available in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Notification Architecture

Notification delivery is hidden behind `MomentumNotificationService`. The Android implementation creates channels on app startup and checks notification permission before dispatching notifications.

```text
Settings or reminder data
  -> notification use case
  -> ReminderScheduler
  -> WorkManager
  -> MomentumNotificationService
  -> Android notification channel
```

See [docs/NOTIFICATION_SYSTEM.md](docs/NOTIFICATION_SYSTEM.md).

## WorkManager Architecture

Work is scheduled through `ReminderScheduler` and implemented by dedicated workers:

- `HabitReminderWorker`
- `DailySummaryWorker`
- `AchievementCheckWorker`
- `SyncWorker` (Phase 8A: push the outbox, then pull changes; replaces `FakeCloudSyncWorker`)

`MomentumApp` provides a custom `MomentumWorkerFactory` so workers can receive repository and notification dependencies through Hilt-created objects. See [docs/WORKMANAGER.md](docs/WORKMANAGER.md).

## Offline-First Sync (Phase 8A)

Room is the source of truth: every screen reads Room (Phase 8B: the server's computed numbers are cached there too, with ETags), and every edit writes the row **and** a pending mutation (the outbox) in one transaction, so it works without a network. A WorkManager `SyncWorker` pushes the outbox to the Momentum API and pulls other devices' changes; the server merges concurrent edits field by field. Details: [docs/BACKEND_INTEGRATION.md](docs/BACKEND_INTEGRATION.md) and [docs/PHASE_8A_SUMMARY.md](docs/PHASE_8A_SUMMARY.md).

DataStore stores the phone's own preferences (theme mode, dynamic color, notification state, default reminder time).

## Run the App

Requirements:

- Android Studio with JDK 21 support
- Android SDK 36 installed
- An emulator or device running Android 7.0 (API 24) or newer

Clone the repository, open its root directory in Android Studio, allow Gradle sync to finish, and run the `app` configuration. From a terminal, build the debug APK with:

```bash
./gradlew :app:assembleDebug
```

The app needs the Momentum API (`~/BitFuse/Python/momentum-api`, port 8004; the emulator reaches it at `10.0.2.2`). Another address: `./gradlew installDebug -PmomentumApiBaseUrl=http://<host>:8004/api/v1/`.

## Testing

Run the debug build:

```bash
./gradlew :app:assembleDebug
```

Run unit tests:

```bash
./gradlew :app:testDebugUnitTest
```

Run the instrumented tests (Room sync store; needs an emulator):

```bash
./gradlew :app:connectedDebugAndroidTest
```

Run lint:

```bash
./gradlew :app:lintDebug
```

Run the same local quality gate used by CI:

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

Current unit coverage includes habit validation, completion dispatch, streak calculations, goal progress, routine manipulation, achievement rules, analytics calculations, reminder delay math, and settings preference clamping. See [docs/TESTING.md](docs/TESTING.md).

## Screenshots

Screenshots are documented in [docs/SCREENSHOTS.md](docs/SCREENSHOTS.md). Add images under `docs/screenshots/` before publishing a public release.

> Screenshot gallery placeholder: Dashboard, Habits, Habit Detail, Routines, Goals, Achievements, Analytics, and Settings captures are still to be added.

## Learning Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Testing strategy and current coverage](docs/TESTING.md)
- [Learning notes](docs/LEARNING_NOTES.md)
- [Interview notes](docs/INTERVIEW_NOTES.md)
- [Data model](docs/DATA_MODEL.md)
- [Notification system](docs/NOTIFICATION_SYSTEM.md)
- [WorkManager](docs/WORKMANAGER.md)
- [Roadmap](docs/ROADMAP.md)

The original implementation journey is reverse-documented from the current codebase:

1. [Phase 1 — Foundation](docs/PHASE_1_SUMMARY.md)
2. [Phase 2 — Data Layer](docs/PHASE_2_SUMMARY.md)
3. [Phase 3 — Habits Core](docs/PHASE_3_SUMMARY.md)
4. [Phase 4 — Goals and Routines](docs/PHASE_4_SUMMARY.md)
5. [Phase 5 — Achievements and Analytics](docs/PHASE_5_SUMMARY.md)
6. [Phase 6 — Notifications, WorkManager, and Settings](docs/PHASE_6_SUMMARY.md)
7. [Phase 7 — Open-Source Polish](docs/PHASE_7_SUMMARY.md)
8. [Phase 8A — Auth and the Sync Engine](docs/PHASE_8A_SUMMARY.md)
9. [Phase 8B — Server Read Models and Multi-Device](docs/PHASE_8B_SUMMARY.md)

## Contributing

Contributions are welcome. Start with [CONTRIBUTING.md](CONTRIBUTING.md), open an issue for behavior changes, and keep pull requests focused enough to review comfortably.

## Roadmap

The implementation roadmap is tracked in [docs/ROADMAP.md](docs/ROADMAP.md). Completed phases:

- Phase 1: Foundation
- Phase 2: Data layer
- Phase 3: Habits core
- Phase 4: Goals and routines
- Phase 5: Achievements and analytics
- Phase 6: Notifications, WorkManager, and settings
- Phase 7: Open-source polish
- Phase 8A: Auth and the sync engine (Momentum API)
- Phase 8B: Server read models and multi-device

## License

Momentum is available under the MIT License. See [LICENSE](LICENSE).
