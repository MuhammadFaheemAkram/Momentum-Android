package co.bitfuse.momentum.domain.usecase.habit

import co.bitfuse.momentum.domain.model.Habit
import co.bitfuse.momentum.domain.repository.HabitRepository
import javax.inject.Inject

class UpdateHabitUseCase @Inject constructor(
    private val habitRepository: HabitRepository,
) {
    suspend operator fun invoke(habit: Habit) {
        habitRepository.upsertHabit(habit)
    }
}
