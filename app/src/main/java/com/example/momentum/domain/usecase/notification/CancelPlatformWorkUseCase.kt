package com.example.momentum.domain.usecase.notification

import com.example.momentum.core.worker.ReminderScheduler
import javax.inject.Inject

class CancelPlatformWorkUseCase @Inject constructor(
    private val reminderScheduler: ReminderScheduler,
) {
    operator fun invoke() {
        reminderScheduler.cancelAll()
    }
}
