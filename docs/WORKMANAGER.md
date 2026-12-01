# WorkManager

> **Phase 8A (`feature/api-binding`):** `FakeCloudSyncWorker` is replaced by `SyncWorker` (push the outbox, then pull changes), scheduled by `WorkManagerSyncScheduler`: debounced after edits, at start, and every 15 minutes, with a network constraint and backoff. See [PHASE_8A_SUMMARY.md](PHASE_8A_SUMMARY.md) and [BACKEND_INTEGRATION.md](BACKEND_INTEGRATION.md). The text below describes the v1 app on `main`.

Momentum uses WorkManager for reminder and maintenance jobs that should survive process death and app restarts.

## Scheduler Abstraction

`ReminderScheduler` is the domain-facing contract. `WorkManagerReminderScheduler` is the Android implementation.

This keeps features and use cases from depending directly on WorkManager APIs.

## Unique Work Names

Defined in `WorkNames`:

- `daily_summary`
- `achievement_check`
- `fake_cloud_sync`
- `habit_reminder_<reminderId>`

Habit reminder requests are tagged with `habit_reminder` so all reminder jobs can be cancelled together.

## Workers

### HabitReminderWorker

Runs periodic habit reminder work and dispatches a habit reminder notification with input data.

### DailySummaryWorker

Reads analytics data and dispatches the daily summary notification.

### AchievementCheckWorker

Evaluates achievement rules against current progress.

### FakeCloudSyncWorker

Demonstrates a network-constrained sync boundary without requiring a real backend.

## Scheduling

- Habit reminders use one-day periodic work and an initial delay calculated from reminder hour and minute.
- Daily summary runs daily at the configured summary time in the scheduler.
- Achievement checks run daily after an initial 30-minute delay.
- Fake cloud sync runs every 12 hours and requires network connectivity.

`ExistingPeriodicWorkPolicy.REPLACE` is used so changed reminder settings replace stale jobs.

## Worker Factory

`MomentumApp` implements `Configuration.Provider` and returns a configuration with `MomentumWorkerFactory`.

The manifest removes the default WorkManager startup initializer:

```xml
<provider
    android:name="androidx.startup.InitializationProvider"
    android:authorities="${applicationId}.androidx-startup"
    tools:node="remove" />
```

This lets WorkManager use the custom factory for dependency-aware workers.

## Testing Notes

Current unit tests cover `ReminderDelayCalculator`. Future coverage should use WorkManager test APIs to verify:

- Unique work names
- Input data
- Constraints
- Cancellation behavior
- Worker success paths with fake repositories and fake notification service
