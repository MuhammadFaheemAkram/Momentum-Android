package com.example.momentum.domain.usecase.habit

import com.example.momentum.domain.model.Habit
import com.example.momentum.domain.repository.HabitRepository
import javax.inject.Inject

class UpdateHabitUseCase @Inject constructor(
    private val habitRepository: HabitRepository,
) {
    suspend operator fun invoke(habit: Habit) {
        habitRepository.upsertHabit(habit)
    }
}
