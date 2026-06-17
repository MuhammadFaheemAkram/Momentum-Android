package com.example.momentum.domain.usecase.habit

import com.example.momentum.domain.model.Habit
import com.example.momentum.domain.repository.HabitRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveHabitsUseCase @Inject constructor(
    private val habitRepository: HabitRepository,
) {
    operator fun invoke(includeArchived: Boolean = false): Flow<List<Habit>> =
        habitRepository.observeHabits(includeArchived)
}
