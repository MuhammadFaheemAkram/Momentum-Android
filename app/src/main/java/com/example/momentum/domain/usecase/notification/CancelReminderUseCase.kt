package com.example.momentum.domain.usecase.notification

import com.example.momentum.core.worker.ReminderScheduler
import javax.inject.Inject

class CancelReminderUseCase @Inject constructor(
    private val reminderScheduler: ReminderScheduler,
) {
    operator fun invoke(reminderId: String) {
        reminderScheduler.cancelHabitReminder(reminderId)
    }
}
