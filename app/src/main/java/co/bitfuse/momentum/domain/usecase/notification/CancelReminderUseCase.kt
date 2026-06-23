package co.bitfuse.momentum.domain.usecase.notification

import co.bitfuse.momentum.core.worker.ReminderScheduler
import javax.inject.Inject

class CancelReminderUseCase @Inject constructor(
    private val reminderScheduler: ReminderScheduler,
) {
    operator fun invoke(reminderId: String) {
        reminderScheduler.cancelHabitReminder(reminderId)
    }
}
