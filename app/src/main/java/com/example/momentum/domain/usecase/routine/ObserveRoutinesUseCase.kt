package com.example.momentum.domain.usecase.routine

import com.example.momentum.domain.model.Routine
import com.example.momentum.domain.repository.RoutineRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveRoutinesUseCase @Inject constructor(
    private val routineRepository: RoutineRepository,
) {
    operator fun invoke(): Flow<List<Routine>> = routineRepository.observeRoutines()
}
