package com.example.momentum.core.worker

import com.example.momentum.domain.model.Reminder

interface ReminderScheduler {
    fun scheduleHabitReminder(reminder: Reminder)
    fun cancelHabitReminder(reminderId: String)
    fun scheduleDailySummary()
    fun scheduleAchievementChecks()
    fun scheduleFakeCloudSync()
    fun cancelAll()
}
