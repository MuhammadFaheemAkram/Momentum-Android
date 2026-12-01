package co.bitfuse.momentum.domain.repository

import co.bitfuse.momentum.domain.model.Achievement
import kotlinx.coroutines.flow.Flow

/** Phase 8B: the SERVER's badges (definitions, progress, unlocks), cached for offline. */
interface AchievementRepository {
    fun observeAchievements(): Flow<List<Achievement>>
}
