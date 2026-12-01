package co.bitfuse.momentum.data.repository

import co.bitfuse.momentum.core.network.dto.AchievementDto
import co.bitfuse.momentum.core.readmodel.ReadModelKeys
import co.bitfuse.momentum.core.readmodel.ReadModelStore
import co.bitfuse.momentum.domain.model.Achievement
import co.bitfuse.momentum.domain.repository.AchievementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import java.time.Instant
import javax.inject.Inject

/**
 * Phase 8B: badges are the SERVER's (GET /achievements, cached). The server
 * unlocks them inside the check-in's transaction, exactly once (backend
 * Phase 3), for every device at the same time. 8A's local catalogue, rules
 * engine and AchievementCheckWorker are gone: one set of rules, on the server.
 */
class DefaultAchievementRepository @Inject constructor(
    private val readModels: ReadModelStore,
) : AchievementRepository {
    override fun observeAchievements(): Flow<List<Achievement>> =
        readModels.observe(ReadModelKeys.ACHIEVEMENTS, ListSerializer(AchievementDto.serializer())).map { badges ->
            badges.orEmpty().mapIndexed { index, badge ->
                Achievement(
                    id = badge.code,
                    title = badge.title,
                    description = badge.description,
                    unlocked = badge.unlocked,
                    unlockedAt = badge.unlockedAt?.let { Instant.parse(it).toEpochMilli() },
                    sortOrder = index,
                    progress = badge.progress,
                    threshold = badge.threshold,
                )
            }
        }
}
