package co.bitfuse.momentum.domain.usecase.notification

import co.bitfuse.momentum.core.worker.ReminderScheduler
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
