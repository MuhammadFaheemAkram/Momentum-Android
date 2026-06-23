package co.bitfuse.momentum.domain.usecase.routine

import co.bitfuse.momentum.domain.model.Routine
import co.bitfuse.momentum.domain.repository.RoutineRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveRoutinesUseCase @Inject constructor(
    private val routineRepository: RoutineRepository,
) {
    operator fun invoke(): Flow<List<Routine>> = routineRepository.observeRoutines()
}
