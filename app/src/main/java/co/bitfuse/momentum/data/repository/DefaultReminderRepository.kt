package co.bitfuse.momentum.data.repository

import co.bitfuse.momentum.core.database.dao.HabitDao
import co.bitfuse.momentum.core.sync.SyncCodecs
import co.bitfuse.momentum.domain.model.Reminder
import co.bitfuse.momentum.domain.repository.ReminderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Reminders = habits with a reminder time (Phase 8A). v1 had a separate
 * `reminders` table that only the fake API filled; now a reminder is part of
 * its habit (reminderEnabled + reminderTime), so it syncs with it, and it
 * fires on the habit's own days (a Mon/Wed/Fri habit isn't reminded on Tuesday).
 * The phone schedules them itself, so they work offline.
 */
class DefaultReminderRepository @Inject constructor(
    private val habitDao: HabitDao,
) : ReminderRepository {
    override fun observeReminders(enabledOnly: Boolean): Flow<List<Reminder>> =
        habitDao.observeHabits().map { habits ->
            habits
                .filter { it.reminderTime != null && (!enabledOnly || it.reminderEnabled) }
                .map { habit ->
                    val (hours, minutes) = habit.reminderTime!!.split(":").map { it.toInt() }
                    Reminder(
                        id = habit.id,
                        habitId = habit.id,
                        title = habit.title,
                        hour = hours,
                        minute = minutes,
                        enabled = habit.reminderEnabled,
                        daysOfWeek = if (habit.scheduleKind == "WEEKDAYS") {
                            SyncCodecs.csvToInts(habit.weekdaysCsv).toSet()
                        } else {
                            (1..7).toSet()
                        },
                    )
                }
        }
}
