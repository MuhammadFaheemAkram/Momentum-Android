package com.example.momentum.data.repository

import com.example.momentum.core.common.AppClock
import com.example.momentum.core.common.IoDispatcher
import com.example.momentum.core.database.dao.AchievementDao
import com.example.momentum.core.network.HabitApiService
import com.example.momentum.data.mapper.toDomain
import com.example.momentum.data.mapper.toEntity
import com.example.momentum.domain.model.Achievement
import com.example.momentum.domain.repository.AchievementRepository
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class DefaultAchievementRepository @Inject constructor(
    private val achievementDao: AchievementDao,
    private val apiService: HabitApiService,
    private val clock: AppClock,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : AchievementRepository {
    override fun observeAchievements(): Flow<List<Achievement>> =
        achievementDao.observeAchievements()
            .map { achievements -> achievements.map { it.toDomain() } }

    override suspend fun upsertAchievement(achievement: Achievement) {
        withContext(ioDispatcher) {
            achievementDao.upsertAchievement(achievement.toEntity())
        }
    }

    override suspend fun unlockAchievement(id: String) {
        withContext(ioDispatcher) {
            achievementDao.unlockAchievement(id, clock.currentTimeMillis())
        }
    }

    override suspend fun syncAchievements() {
        withContext(ioDispatcher) {
            achievementDao.upsertAchievements(apiService.syncAchievements().map { it.toEntity() })
        }
    }
}
