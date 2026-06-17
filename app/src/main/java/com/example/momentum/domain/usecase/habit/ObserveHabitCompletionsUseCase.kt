package com.example.momentum.domain.usecase.habit

import com.example.momentum.domain.model.HabitCompletion
import com.example.momentum.domain.repository.CompletionRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveHabitCompletionsUseCase @Inject constructor(
    private val completionRepository: CompletionRepository,
) {
    operator fun invoke(habitId: String): Flow<List<HabitCompletion>> =
        completionRepository.observeCompletions(habitId)
}
