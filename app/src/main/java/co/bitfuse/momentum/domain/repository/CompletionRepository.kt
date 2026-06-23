package co.bitfuse.momentum.domain.repository

import co.bitfuse.momentum.domain.model.HabitCompletion
import kotlinx.coroutines.flow.Flow

interface CompletionRepository {
    fun observeCompletions(): Flow<List<HabitCompletion>>
    fun observeCompletions(habitId: String): Flow<List<HabitCompletion>>
    suspend fun completeHabit(habitId: String, dateEpochDay: Long? = null)
    suspend fun skipHabit(habitId: String, dateEpochDay: Long? = null)
}
