package co.bitfuse.momentum.domain.usecase.notification

import co.bitfuse.momentum.core.worker.ReminderScheduler
import co.bitfuse.momentum.domain.model.Reminder
import javax.inject.Inject

class ScheduleReminderUseCase @Inject constructor(
    private val reminderScheduler: ReminderScheduler,
) {
    operator fun invoke(reminder: Reminder) {
        reminderScheduler.scheduleHabitReminder(reminder)
    }
}
