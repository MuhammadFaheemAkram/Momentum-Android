package com.example.momentum.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.momentum.core.database.entity.HabitEntity
import kotlinx.coroutines.flow.Flow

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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(habit: HabitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabits(habits: List<HabitEntity>)

    @Query(
        """
        UPDATE habits
        SET currentStreak = :currentStreak,
            longestStreak = :longestStreak,
            completionRate = :completionRate,
            updatedAt = :updatedAt
        WHERE id = :habitId
        """,
    )
    suspend fun updateStats(
        habitId: String,
        currentStreak: Int,
        longestStreak: Int,
        completionRate: Float,
        updatedAt: Long,
    )

    @Query("UPDATE habits SET isArchived = :archived, updatedAt = :updatedAt WHERE id = :habitId")
    suspend fun setArchived(
        habitId: String,
        archived: Boolean,
        updatedAt: Long,
    )

    @Query("DELETE FROM habits WHERE id = :habitId")
    suspend fun deleteHabit(habitId: String)
}
