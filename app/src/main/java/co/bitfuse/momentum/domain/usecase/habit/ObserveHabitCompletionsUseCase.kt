package co.bitfuse.momentum.domain.usecase.habit

import co.bitfuse.momentum.domain.model.HabitCompletion
import co.bitfuse.momentum.domain.repository.CompletionRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveHabitCompletionsUseCase @Inject constructor(
    private val completionRepository: CompletionRepository,
) {
    operator fun invoke(habitId: String): Flow<List<HabitCompletion>> =
        completionRepository.observeCompletions(habitId)
}
