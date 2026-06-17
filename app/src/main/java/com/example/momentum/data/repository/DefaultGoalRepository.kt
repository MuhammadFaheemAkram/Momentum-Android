package com.example.momentum.data.repository

import com.example.momentum.core.common.AppClock
import com.example.momentum.core.common.IoDispatcher
import com.example.momentum.core.database.dao.GoalDao
import com.example.momentum.core.network.HabitApiService
import com.example.momentum.data.mapper.toDomain
import com.example.momentum.data.mapper.toEntity
import com.example.momentum.domain.model.Goal
import com.example.momentum.domain.repository.GoalRepository
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class DefaultGoalRepository @Inject constructor(
    private val goalDao: GoalDao,
    private val apiService: HabitApiService,
    private val clock: AppClock,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : GoalRepository {
    override fun observeGoals(): Flow<List<Goal>> =
        goalDao.observeGoals().map { goals -> goals.map { it.toDomain() } }

    override suspend fun upsertGoal(goal: Goal) {
        withContext(ioDispatcher) {
            goalDao.upsertGoal(goal.toEntity(clock.currentTimeMillis()))
        }
    }

    override suspend fun updateGoalProgress(
        id: String,
        currentCount: Int,
    ) {
        withContext(ioDispatcher) {
            val goal = goalDao.getGoal(id) ?: return@withContext
            goalDao.updateProgress(
                goalId = id,
                currentCount = currentCount,
                completed = currentCount >= goal.targetCount,
                updatedAt = clock.currentTimeMillis(),
            )
        }
    }

    override suspend fun deleteGoal(id: String) {
        withContext(ioDispatcher) {
            goalDao.deleteGoal(id)
        }
    }

    override suspend fun syncGoals() {
        withContext(ioDispatcher) {
            val now = clock.currentTimeMillis()
            goalDao.upsertGoals(apiService.syncGoals().map { it.toEntity(now) })
        }
    }
}
