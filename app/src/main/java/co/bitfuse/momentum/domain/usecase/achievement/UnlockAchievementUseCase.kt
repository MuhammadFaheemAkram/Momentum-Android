package co.bitfuse.momentum.domain.usecase.achievement

import co.bitfuse.momentum.domain.repository.AchievementRepository
import javax.inject.Inject

class UnlockAchievementUseCase @Inject constructor(
    private val achievementRepository: AchievementRepository,
) {
    suspend operator fun invoke(id: String) {
        achievementRepository.unlockAchievement(id)
    }
}
