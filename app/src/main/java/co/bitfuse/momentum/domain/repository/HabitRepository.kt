package co.bitfuse.momentum.domain.repository

import co.bitfuse.momentum.domain.model.Habit
import co.bitfuse.momentum.domain.model.HabitCalendar
import kotlinx.coroutines.flow.Flow

interface HabitRepository {
    fun observeHabits(includeArchived: Boolean = false): Flow<List<Habit>>
    fun observeHabit(id: String): Flow<Habit?>
    suspend fun upsertHabit(habit: Habit)
    suspend fun archiveHabit(id: String)
    suspend fun restoreHabit(id: String)
    suspend fun deleteHabit(id: String)

    /** Phase 8B: the server's heatmap for one habit (cached); null until first fetched. */
    fun observeCalendar(habitId: String): Flow<HabitCalendar?>

    /** Fetch the calendar again (online); false when offline. */
    suspend fun refreshCalendar(habitId: String): Boolean
}
