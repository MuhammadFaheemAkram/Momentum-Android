package co.bitfuse.momentum.domain.usecase.habit

import co.bitfuse.momentum.domain.repository.CompletionRepository
import javax.inject.Inject

class SkipHabitUseCase @Inject constructor(
    private val completionRepository: CompletionRepository,
) {
    suspend operator fun invoke(habitId: String) {
        completionRepository.skipHabit(habitId)
    }
}
