package co.bitfuse.momentum.domain.usecase.habit

import co.bitfuse.momentum.domain.repository.HabitRepository
import javax.inject.Inject

class DeleteHabitUseCase @Inject constructor(
    private val habitRepository: HabitRepository,
) {
    suspend operator fun invoke(id: String) {
        habitRepository.deleteHabit(id)
    }
}
