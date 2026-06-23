package co.bitfuse.momentum.domain.usecase.habit

import co.bitfuse.momentum.domain.model.Habit
import co.bitfuse.momentum.domain.repository.HabitRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveHabitUseCase @Inject constructor(
    private val habitRepository: HabitRepository,
) {
    operator fun invoke(id: String): Flow<Habit?> = habitRepository.observeHabit(id)
}
