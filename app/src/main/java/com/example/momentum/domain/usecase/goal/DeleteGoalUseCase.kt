package com.example.momentum.domain.usecase.goal

import com.example.momentum.domain.repository.GoalRepository
import javax.inject.Inject

class DeleteGoalUseCase @Inject constructor(
    private val goalRepository: GoalRepository,
) {
    suspend operator fun invoke(goalId: String) {
        goalRepository.deleteGoal(goalId)
    }
}
