package com.example.momentum.domain.usecase.habit

import com.example.momentum.domain.repository.HabitRepository
import javax.inject.Inject

class DeleteHabitUseCase @Inject constructor(
    private val habitRepository: HabitRepository,
) {
    suspend operator fun invoke(id: String) {
        habitRepository.deleteHabit(id)
    }
}
