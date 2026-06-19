# Phase 6 — Notifications, WorkManager, and Settings

## Phase Goal

Integrate Android platform behavior without leaking framework APIs into features: persist preferences, schedule durable background work, and deliver reminders through isolated notification services.

## What Was Implemented

- Preferences DataStore for dark mode, dynamic color, notifications, default reminder minutes, and first-launch completion
- Settings screen and ViewModel for theme, dynamic color, notification work, reminder time, and fake backup/sync status
- Three notification channels: habit reminders, daily summary, and missed habits
- Notification abstraction and Android implementation with permission checks
- Reminder scheduling and cancellation use cases
- WorkManager scheduler abstraction and implementation
- Periodic habit reminder, daily summary, achievement check, and fake cloud sync workers
- Unique work names, tags, replacement policies, delays, and network constraints
- Custom `MomentumWorkerFactory` and application WorkManager configuration
- Unit tests for reminder delay calculations and settings updates

The manifest declares `POST_NOTIFICATIONS`, but a user-facing Android 13+ runtime permission request is not implemented.

## Android Concepts Demonstrated

- Preferences DataStore as a reactive settings source
- Notification channels and safe permission-aware dispatch
- One-time and periodic WorkManager concepts, constraints, and unique work
- `CoroutineWorker` for suspending background operations
- Custom worker construction with dependencies
- Interfaces that isolate Android platform services from domain/feature code
- Applying persisted theme state at the activity root

## Data Flow

```text
SettingsScreen event -> SettingsViewModel -> settings use case
  -> SettingsRepository -> DataStore -> settings Flow
  -> MainActivity / SettingsViewModel -> theme and settings UI
```

```text
reminder preference -> scheduling use case -> ReminderScheduler
  -> WorkManager request -> HabitReminderWorker
  -> MomentumNotificationService -> NotificationManager/channel
```

```text
periodic work -> DailySummaryWorker / AchievementCheckWorker / FakeCloudSyncWorker
  -> repository or domain logic -> notification or Room update
```

## Important Files

- `core/datastore/SettingsPreferences.kt` — preference keys
- `data/settings/DefaultSettingsRepository.kt` — settings Flow and writes
- `feature/settings/SettingsScreen.kt` and `SettingsViewModel.kt` — platform controls
- `core/notification/` — channels, contract, and Android service
- `core/worker/ReminderScheduler.kt` — scheduling contract
- `core/worker/WorkManagerReminderScheduler.kt` — request construction
- `core/worker/*Worker.kt` — four background jobs
- `core/worker/MomentumWorkerFactory.kt` — dependency-aware worker creation
- `domain/usecase/notification/` — scheduling and cancellation intent
- `di/DataStoreModule.kt`, `NotificationModule.kt`, and `WorkerModule.kt` — dependency wiring
- `AndroidManifest.xml` — permission and custom WorkManager startup setup

## Important Classes

- `DefaultSettingsRepository` maps DataStore preferences to `UserSettings`.
- `WorkManagerReminderScheduler` owns Android scheduling details.
- `ReminderDelayCalculator` calculates the next reminder delay.
- `AndroidMomentumNotificationService` creates channels and posts notifications.
- `MomentumWorkerFactory` constructs workers with non-default dependencies.
- `SchedulePlatformWorkUseCase` starts summary, achievement, and fake-sync work.

## Interview Notes

**Why not call WorkManager from a composable?** Scheduling is application behavior with a lifecycle beyond one screen; the abstraction keeps it stable and testable.

**Why remove WorkManager's default initializer?** The app supplies a custom configuration and worker factory, so automatic default startup would bypass that setup.

**Why check permission inside the notification service?** Delivery must fail safely even if permission changes after scheduling. Permission-request UX still belongs in the UI layer.

## Learning Checklist

- [x] Trace a persisted theme toggle into `MomentumTheme`.
- [x] Explain unique periodic work and replacement policy.
- [x] Identify which work requires network connectivity.
- [x] Explain channel creation and Android 13+ permission behavior.
- [x] Run reminder and settings unit tests.

## Future Improvements

- Add notification permission rationale/request UI and settings reconciliation.
- Add WorkManager test APIs and worker integration tests.
- Respect time zones, daylight-saving changes, exact-time expectations, and device reboot cases explicitly.
- Replace fake backup status with real export/import or documented platform backup behavior.

Previous: [Phase 5 — Achievements and Analytics](PHASE_5_SUMMARY.md) · Next: [Phase 7 — Open-Source Polish](PHASE_7_SUMMARY.md)
