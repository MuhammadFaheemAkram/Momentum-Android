package com.example.momentum.domain.usecase.achievement

import com.example.momentum.domain.repository.AchievementRepository
import javax.inject.Inject

class UnlockAchievementUseCase @Inject constructor(
    private val achievementRepository: AchievementRepository,
) {
    suspend operator fun invoke(id: String) {
        achievementRepository.unlockAchievement(id)
    }
}
