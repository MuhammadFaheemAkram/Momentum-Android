# Notification System

Momentum uses Android notification channels and a small service abstraction so notification behavior stays outside UI code.

## Channels

Channels are defined in `MomentumNotificationChannels`:

- `habit_reminders`
- `daily_summary`
- `missed_habits`

`MomentumApp` calls `MomentumNotificationService.createNotificationChannels()` during startup.

## Service Contract

`MomentumNotificationService` exposes:

- `showHabitReminder`
- `showDailySummary`
- `showMissedHabit`
- `createNotificationChannels`

`AndroidMomentumNotificationService` builds Android notifications, creates the launcher content intent, checks `POST_NOTIFICATIONS` on Android 13 and later, and handles a possible `SecurityException` if permission changes during dispatch.

## Runtime Permission

The manifest declares:

```xml
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
```

The settings model stores whether notifications are enabled. Runtime permission prompting is intentionally separate from the notification service so UI can decide when to request permission.

## Reminder Flow

```text
Reminder data
  -> ScheduleReminderUseCase
  -> ReminderScheduler
  -> WorkManager unique periodic work
  -> HabitReminderWorker
  -> MomentumNotificationService.showHabitReminder
```

## Daily Summary Flow

```text
Settings action or platform scheduling
  -> SchedulePlatformWorkUseCase
  -> ReminderScheduler.scheduleDailySummary
  -> DailySummaryWorker
  -> AnalyticsRepository
  -> MomentumNotificationService.showDailySummary
```

## Testing Notes

Current tests cover scheduling delay math. Future tests should add:

- Permission-denied notification dispatch behavior
- Worker notification calls with fake notification service
- Settings-driven enable and disable behavior
