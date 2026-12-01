package co.bitfuse.momentum.data.repository

import co.bitfuse.momentum.core.common.AppClock
import co.bitfuse.momentum.core.common.IoDispatcher
import co.bitfuse.momentum.core.database.dao.AchievementDao
import co.bitfuse.momentum.data.mapper.toDomain
import co.bitfuse.momentum.data.mapper.toEntity
import co.bitfuse.momentum.domain.model.Achievement
import co.bitfuse.momentum.domain.model.AchievementCatalog
import co.bitfuse.momentum.domain.repository.AchievementRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Badges, still LOCAL in 8A (the API's achievements, with server-side
 * unlocks, arrive in 8B). v1 got the five definitions from the fake API;
 * now they come from AchievementCatalog and are added if missing whenever
 * the list is observed (also after logout wiped the database).
 */
class DefaultAchievementRepository @Inject constructor(
    private val achievementDao: AchievementDao,
    private val clock: AppClock,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : AchievementRepository {
    override fun observeAchievements(): Flow<List<Achievement>> =
        achievementDao.observeAchievements()
            .onStart { withContext(ioDispatcher) { achievementDao.insertMissing(AchievementCatalog.all.map { it.toEntity() }) } }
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
}
