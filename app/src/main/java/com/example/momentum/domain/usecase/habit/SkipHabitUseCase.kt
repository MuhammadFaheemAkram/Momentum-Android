package com.example.momentum.domain.usecase.habit

import com.example.momentum.domain.repository.CompletionRepository
import javax.inject.Inject

class SkipHabitUseCase @Inject constructor(
    private val completionRepository: CompletionRepository,
) {
    suspend operator fun invoke(habitId: String) {
        completionRepository.skipHabit(habitId)
    }
}
