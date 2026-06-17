package com.example.momentum.domain.repository

import com.example.momentum.domain.model.Routine
import kotlinx.coroutines.flow.Flow

interface RoutineRepository {
    fun observeRoutines(): Flow<List<Routine>>
    suspend fun upsertRoutine(routine: Routine)
    suspend fun deleteRoutine(id: String)
    suspend fun syncRoutines()
}
