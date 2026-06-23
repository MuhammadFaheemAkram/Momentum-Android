package co.bitfuse.momentum.domain.usecase.achievement

import co.bitfuse.momentum.domain.model.Achievement
import co.bitfuse.momentum.domain.repository.AchievementRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveAchievementsUseCase @Inject constructor(
    private val achievementRepository: AchievementRepository,
) {
    operator fun invoke(): Flow<List<Achievement>> = achievementRepository.observeAchievements()
}
