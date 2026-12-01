package co.bitfuse.momentum.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import co.bitfuse.momentum.core.database.entity.HabitEntity
import co.bitfuse.momentum.core.database.entity.HabitEntryEntity
import kotlinx.coroutines.flow.Flow

/**
 * Habits and their check-ins (Room v2, Phase 8A).
 *
 * @Upsert (Room 2.5+) = "UPDATE the row if it exists, else INSERT it". Unlike
 * v1's @Insert(REPLACE) it never DELETES first, so nothing cascades.
 */
@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE isArchived = 0 ORDER BY title ASC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY title ASC")
    fun observeHabitsIncludingArchived(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
    fun observeHabit(id: String): Flow<HabitEntity?>

    @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
    suspend fun getHabit(id: String): HabitEntity?

    @Upsert
    suspend fun upsertHabit(habit: HabitEntity)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabit(id: String)

    // ------------------------------------------------------------- entries
    // Only check-ins of habits that still exist: the server KEEPS the
    // check-ins of a deleted habit (its history), so the phone does too.

    @Query(
        """
        SELECT habit_entries.* FROM habit_entries
        JOIN habits ON habits.id = habit_entries.habitId
        ORDER BY localDate DESC
        """,
    )
    fun observeEntries(): Flow<List<HabitEntryEntity>>

    @Query("SELECT * FROM habit_entries WHERE habitId = :habitId ORDER BY localDate DESC")
    fun observeEntriesForHabit(habitId: String): Flow<List<HabitEntryEntity>>

    @Query("SELECT * FROM habit_entries WHERE habitId = :habitId AND localDate = :localDate LIMIT 1")
    suspend fun getEntry(habitId: String, localDate: String): HabitEntryEntity?

    @Upsert
    suspend fun upsertEntry(entry: HabitEntryEntity)

    @Query("DELETE FROM habit_entries WHERE habitId = :habitId AND localDate = :localDate")
    suspend fun deleteEntry(habitId: String, localDate: String)
}
