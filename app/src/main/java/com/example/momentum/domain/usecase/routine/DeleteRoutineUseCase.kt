package com.example.momentum.domain.usecase.routine

import com.example.momentum.domain.repository.RoutineRepository
import javax.inject.Inject

class DeleteRoutineUseCase @Inject constructor(
    private val routineRepository: RoutineRepository,
) {
    suspend operator fun invoke(routineId: String) {
        routineRepository.deleteRoutine(routineId)
    }
}
