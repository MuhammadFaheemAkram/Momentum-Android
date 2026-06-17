package com.example.momentum.domain.usecase.notification

import com.example.momentum.core.worker.ReminderScheduler
import com.example.momentum.domain.repository.ReminderRepository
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
