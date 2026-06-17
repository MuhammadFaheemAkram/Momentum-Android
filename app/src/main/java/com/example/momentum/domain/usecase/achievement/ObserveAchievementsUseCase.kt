package com.example.momentum.domain.usecase.achievement

import com.example.momentum.domain.model.Achievement
import com.example.momentum.domain.repository.AchievementRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveAchievementsUseCase @Inject constructor(
    private val achievementRepository: AchievementRepository,
) {
    operator fun invoke(): Flow<List<Achievement>> = achievementRepository.observeAchievements()
}
