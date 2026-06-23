package co.bitfuse.momentum.domain.repository

import co.bitfuse.momentum.domain.model.Routine
import kotlinx.coroutines.flow.Flow

interface RoutineRepository {
    fun observeRoutines(): Flow<List<Routine>>
    suspend fun upsertRoutine(routine: Routine)
    suspend fun deleteRoutine(id: String)
    suspend fun syncRoutines()
}
