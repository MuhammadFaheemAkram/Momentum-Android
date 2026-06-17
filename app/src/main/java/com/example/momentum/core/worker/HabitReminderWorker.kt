package com.example.momentum.core.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.momentum.core.notification.MomentumNotificationService
import com.example.momentum.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first

class HabitReminderWorker(
    appContext: Context,
    params: WorkerParameters,
    private val notificationService: MomentumNotificationService,
    private val settingsRepository: SettingsRepository,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val settings = settingsRepository.observeSettings().first()
        if (!settings.notificationsEnabled) return Result.success()

        val reminderId = inputData.getString(WorkInputKeys.REMINDER_ID).orEmpty()
        val title = inputData.getString(WorkInputKeys.REMINDER_TITLE) ?: "Habit reminder"
        notificationService.showHabitReminder(
            notificationId = reminderId.hashCode(),
            title = title,
            message = "A small repeatable action is waiting for you.",
        )
        return Result.success()
    }
}
