package co.bitfuse.momentum.domain.repository

import co.bitfuse.momentum.domain.model.Achievement
import kotlinx.coroutines.flow.Flow

interface AchievementRepository {
    fun observeAchievements(): Flow<List<Achievement>>
    suspend fun upsertAchievement(achievement: Achievement)
    suspend fun unlockAchievement(id: String)
    suspend fun syncAchievements()
}
