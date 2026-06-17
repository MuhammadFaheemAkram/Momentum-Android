package com.example.momentum.domain.usecase.routine

import com.example.momentum.domain.model.Routine
import com.example.momentum.domain.repository.RoutineRepository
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
