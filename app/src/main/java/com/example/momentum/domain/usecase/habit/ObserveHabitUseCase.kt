package com.example.momentum.domain.usecase.habit

import com.example.momentum.domain.model.Habit
import com.example.momentum.domain.repository.HabitRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveHabitUseCase @Inject constructor(
    private val habitRepository: HabitRepository,
) {
    operator fun invoke(id: String): Flow<Habit?> = habitRepository.observeHabit(id)
}
