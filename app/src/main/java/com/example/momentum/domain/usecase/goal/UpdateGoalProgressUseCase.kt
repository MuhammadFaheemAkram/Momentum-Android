package com.example.momentum.domain.usecase.goal

import com.example.momentum.domain.repository.GoalRepository
import javax.inject.Inject

class UpdateGoalProgressUseCase @Inject constructor(
    private val goalRepository: GoalRepository,
) {
    suspend operator fun invoke(
        goalId: String,
        currentCount: Int,
        targetCount: Int,
    ) {
        goalRepository.updateGoalProgress(
            id = goalId,
            currentCount = currentCount.coerceIn(0, targetCount),
        )
    }
}
