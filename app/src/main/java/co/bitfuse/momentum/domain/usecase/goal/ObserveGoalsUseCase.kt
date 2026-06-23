package co.bitfuse.momentum.domain.usecase.goal

import co.bitfuse.momentum.domain.model.Goal
import co.bitfuse.momentum.domain.repository.GoalRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveGoalsUseCase @Inject constructor(
    private val goalRepository: GoalRepository,
) {
    operator fun invoke(): Flow<List<Goal>> = goalRepository.observeGoals()
}
