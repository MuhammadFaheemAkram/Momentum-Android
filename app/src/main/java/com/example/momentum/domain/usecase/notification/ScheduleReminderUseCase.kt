package com.example.momentum.domain.usecase.notification

import com.example.momentum.core.worker.ReminderScheduler
import com.example.momentum.domain.model.Reminder
import javax.inject.Inject

class ScheduleReminderUseCase @Inject constructor(
    private val reminderScheduler: ReminderScheduler,
) {
    operator fun invoke(reminder: Reminder) {
        reminderScheduler.scheduleHabitReminder(reminder)
    }
}
