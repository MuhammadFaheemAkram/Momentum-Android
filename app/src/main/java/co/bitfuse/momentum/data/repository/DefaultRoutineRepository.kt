package co.bitfuse.momentum.data.repository

import co.bitfuse.momentum.core.common.AppClock
import co.bitfuse.momentum.core.common.IoDispatcher
import co.bitfuse.momentum.core.database.dao.RoutineDao
import co.bitfuse.momentum.core.network.HabitApiService
import co.bitfuse.momentum.data.mapper.toDomain
import co.bitfuse.momentum.data.mapper.toEntity
import co.bitfuse.momentum.data.mapper.toItemEntities
import co.bitfuse.momentum.domain.model.Routine
import co.bitfuse.momentum.domain.repository.RoutineRepository
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class DefaultRoutineRepository @Inject constructor(
    private val routineDao: RoutineDao,
    private val apiService: HabitApiService,
    private val clock: AppClock,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : RoutineRepository {
    override fun observeRoutines(): Flow<List<Routine>> =
        routineDao.observeRoutinesWithItems()
            .map { routines -> routines.map { it.toDomain() } }

    override suspend fun upsertRoutine(routine: Routine) {
        withContext(ioDispatcher) {
            val now = clock.currentTimeMillis()
            routineDao.upsertRoutineWithItems(
                routine = routine.toEntity(now),
                items = routine.toItemEntities(),
            )
        }
    }

    override suspend fun deleteRoutine(id: String) {
        withContext(ioDispatcher) {
            routineDao.deleteRoutine(id)
        }
    }

    override suspend fun syncRoutines() {
        withContext(ioDispatcher) {
            val now = clock.currentTimeMillis()
            apiService.syncRoutines().forEach { dto ->
                routineDao.upsertRoutineWithItems(
                    routine = dto.toEntity(now),
                    items = dto.toItemEntities(),
                )
            }
        }
    }
}
