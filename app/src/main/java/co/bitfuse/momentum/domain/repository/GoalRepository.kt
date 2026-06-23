package co.bitfuse.momentum.domain.repository

import co.bitfuse.momentum.domain.model.Goal
import kotlinx.coroutines.flow.Flow

interface GoalRepository {
    fun observeGoals(): Flow<List<Goal>>
    suspend fun upsertGoal(goal: Goal)
    suspend fun updateGoalProgress(id: String, currentCount: Int)
    suspend fun deleteGoal(id: String)
    suspend fun syncGoals()
}
