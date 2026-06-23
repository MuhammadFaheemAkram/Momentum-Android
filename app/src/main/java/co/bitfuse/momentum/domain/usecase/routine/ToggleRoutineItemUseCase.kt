package co.bitfuse.momentum.domain.usecase.routine

import co.bitfuse.momentum.domain.model.Routine
import co.bitfuse.momentum.domain.repository.RoutineRepository
import javax.inject.Inject

class ToggleRoutineItemUseCase @Inject constructor(
    private val routineRepository: RoutineRepository,
) {
    suspend operator fun invoke(
        routine: Routine,
        itemId: String,
    ) {
        routineRepository.upsertRoutine(
            routine.copy(
                items = routine.items.map { item ->
                    if (item.id == itemId) {
                        item.copy(isCompleted = !item.isCompleted)
                    } else {
                        item
                    }
                },
            ),
        )
    }
}
