package com.example.momentum.domain.usecase.notification

import com.example.momentum.core.worker.ReminderScheduler
import javax.inject.Inject

class SchedulePlatformWorkUseCase @Inject constructor(
    private val reminderScheduler: ReminderScheduler,
) {
    operator fun invoke() {
        reminderScheduler.scheduleDailySummary()
        reminderScheduler.scheduleAchievementChecks()
        reminderScheduler.scheduleFakeCloudSync()
    }
}
