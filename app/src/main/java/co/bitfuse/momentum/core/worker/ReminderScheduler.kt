package co.bitfuse.momentum.core.worker

import co.bitfuse.momentum.domain.model.Reminder

interface ReminderScheduler {
    fun scheduleHabitReminder(reminder: Reminder)
    fun cancelHabitReminder(reminderId: String)
    fun scheduleDailySummary()
    fun scheduleAchievementChecks()
    fun scheduleFakeCloudSync()
    fun cancelAll()
}
