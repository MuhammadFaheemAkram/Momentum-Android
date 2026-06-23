package co.bitfuse.momentum.domain.usecase.routine

import co.bitfuse.momentum.domain.repository.RoutineRepository
import javax.inject.Inject

class DeleteRoutineUseCase @Inject constructor(
    private val routineRepository: RoutineRepository,
) {
    suspend operator fun invoke(routineId: String) {
        routineRepository.deleteRoutine(routineId)
    }
}
