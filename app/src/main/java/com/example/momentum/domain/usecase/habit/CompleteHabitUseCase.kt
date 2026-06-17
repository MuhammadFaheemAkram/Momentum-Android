package com.example.momentum.domain.usecase.habit

import com.example.momentum.domain.repository.CompletionRepository
import javax.inject.Inject

class CompleteHabitUseCase @Inject constructor(
    private val completionRepository: CompletionRepository,
) {
    suspend operator fun invoke(habitId: String) {
        completionRepository.completeHabit(habitId)
    }
}
