package co.bitfuse.momentum.domain.usecase.notification

import co.bitfuse.momentum.core.worker.ReminderScheduler
import co.bitfuse.momentum.domain.repository.ReminderRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.first

class ScheduleEnabledRemindersUseCase @Inject constructor(
    private val reminderRepository: ReminderRepository,
    private val reminderScheduler: ReminderScheduler,
) {
    suspend operator fun invoke() {
        reminderRepository.observeReminders(enabledOnly = true)
            .first()
            .forEach(reminderScheduler::scheduleHabitReminder)
    }
}
