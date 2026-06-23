package co.bitfuse.momentum.domain.usecase.goal

import co.bitfuse.momentum.domain.repository.GoalRepository
import javax.inject.Inject

class DeleteGoalUseCase @Inject constructor(
    private val goalRepository: GoalRepository,
) {
    suspend operator fun invoke(goalId: String) {
        goalRepository.deleteGoal(goalId)
    }
}
