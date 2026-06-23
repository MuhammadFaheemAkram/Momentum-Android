package co.bitfuse.momentum.domain.usecase.notification

import co.bitfuse.momentum.core.worker.ReminderScheduler
import javax.inject.Inject

class CancelPlatformWorkUseCase @Inject constructor(
    private val reminderScheduler: ReminderScheduler,
) {
    operator fun invoke() {
        reminderScheduler.cancelAll()
    }
}
