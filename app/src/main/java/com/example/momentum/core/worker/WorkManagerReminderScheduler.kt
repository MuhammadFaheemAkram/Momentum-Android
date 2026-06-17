package com.example.momentum.core.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.momentum.domain.model.Reminder
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkManagerReminderScheduler @Inject constructor(
    @ApplicationContext context: Context,
    private val delayCalculator: ReminderDelayCalculator,
) : ReminderScheduler {
    private val workManager = WorkManager.getInstance(context)

    override fun scheduleHabitReminder(reminder: Reminder) {
        if (!reminder.enabled) {
            cancelHabitReminder(reminder.id)
            return
        }

        val request = PeriodicWorkRequestBuilder<HabitReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(
                delayCalculator.calculateInitialDelayMillis(reminder.hour, reminder.minute),
                TimeUnit.MILLISECONDS,
            )
            .setInputData(
                workDataOf(
                    WorkInputKeys.REMINDER_ID to reminder.id,
                    WorkInputKeys.REMINDER_TITLE to reminder.title,
                ),
            )
            .addTag(WorkNames.TAG_REMINDER)
            .build()

        workManager.enqueueUniquePeriodicWork(
            WorkNames.habitReminder(reminder.id),
            ExistingPeriodicWorkPolicy.REPLACE,
            request,
        )
    }

    override fun cancelHabitReminder(reminderId: String) {
        workManager.cancelUniqueWork(WorkNames.habitReminder(reminderId))
    }

    override fun scheduleDailySummary() {
        val request = PeriodicWorkRequestBuilder<DailySummaryWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(
                delayCalculator.calculateInitialDelayMillis(hour = 21, minute = 0),
                TimeUnit.MILLISECONDS,
            )
            .build()
        workManager.enqueueUniquePeriodicWork(
            WorkNames.DAILY_SUMMARY,
            ExistingPeriodicWorkPolicy.REPLACE,
            request,
        )
    }

    override fun scheduleAchievementChecks() {
        val request = PeriodicWorkRequestBuilder<AchievementCheckWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(30, TimeUnit.MINUTES)
            .build()
        workManager.enqueueUniquePeriodicWork(
            WorkNames.ACHIEVEMENT_CHECK,
            ExistingPeriodicWorkPolicy.REPLACE,
            request,
        )
    }

    override fun scheduleFakeCloudSync() {
        val request = PeriodicWorkRequestBuilder<FakeCloudSyncWorker>(12, TimeUnit.HOURS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .build()
        workManager.enqueueUniquePeriodicWork(
            WorkNames.FAKE_CLOUD_SYNC,
            ExistingPeriodicWorkPolicy.REPLACE,
            request,
        )
    }

    override fun cancelAll() {
        workManager.cancelUniqueWork(WorkNames.DAILY_SUMMARY)
        workManager.cancelUniqueWork(WorkNames.ACHIEVEMENT_CHECK)
        workManager.cancelUniqueWork(WorkNames.FAKE_CLOUD_SYNC)
        workManager.cancelAllWorkByTag(WorkNames.TAG_REMINDER)
    }
}
