package com.example.momentum.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.momentum.core.database.entity.HabitCompletionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitCompletionDao {
    @Query("SELECT * FROM habit_completions ORDER BY completedDateEpochDay DESC")
    fun observeCompletions(): Flow<List<HabitCompletionEntity>>

    @Query(
        """
        SELECT * FROM habit_completions
        WHERE habitId = :habitId
        ORDER BY completedDateEpochDay DESC
        """,
    )
    fun observeCompletionsForHabit(habitId: String): Flow<List<HabitCompletionEntity>>

    @Query(
        """
        SELECT * FROM habit_completions
        WHERE habitId = :habitId
        ORDER BY completedDateEpochDay DESC
        """,
    )
    suspend fun getCompletionsForHabit(habitId: String): List<HabitCompletionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompletion(completion: HabitCompletionEntity)

    @Query("DELETE FROM habit_completions WHERE id = :completionId")
    suspend fun deleteCompletion(completionId: String)
}
