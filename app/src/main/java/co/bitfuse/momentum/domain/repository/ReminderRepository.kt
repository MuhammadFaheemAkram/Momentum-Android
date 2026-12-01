package co.bitfuse.momentum.domain.repository

import co.bitfuse.momentum.domain.model.Reminder
import kotlinx.coroutines.flow.Flow

/**
 * Phase 8A: reminders are no longer a table of their own (v1's table was only
 * ever filled by the fake API). A reminder IS a habit's reminderEnabled +
 * reminderTime, on the habit's days, so it syncs with the habit.
 */
interface ReminderRepository {
    fun observeReminders(enabledOnly: Boolean = false): Flow<List<Reminder>>
}
