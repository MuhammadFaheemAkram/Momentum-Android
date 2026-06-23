package co.bitfuse.momentum.data.repository

import co.bitfuse.momentum.core.common.AppClock
import co.bitfuse.momentum.core.common.IoDispatcher
import co.bitfuse.momentum.core.database.dao.HabitDao
import co.bitfuse.momentum.core.network.HabitApiService
import co.bitfuse.momentum.data.mapper.toDomain
import co.bitfuse.momentum.data.mapper.toEntity
import co.bitfuse.momentum.domain.model.Habit
import co.bitfuse.momentum.domain.repository.HabitRepository
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class DefaultHabitRepository @Inject constructor(
    private val habitDao: HabitDao,
    private val apiService: HabitApiService,
    private val clock: AppClock,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : HabitRepository {
    override fun observeHabits(includeArchived: Boolean): Flow<List<Habit>> {
        val source = if (includeArchived) {
            habitDao.observeHabitsIncludingArchived()
        } else {
            habitDao.observeHabits()
        }
        return source.map { habits -> habits.map { it.toDomain() } }
    }

    override fun observeHabit(id: String): Flow<Habit?> =
        habitDao.observeHabit(id).map { it?.toDomain() }

    override suspend fun upsertHabit(habit: Habit) {
        withContext(ioDispatcher) {
            habitDao.upsertHabit(habit.toEntity(clock.currentTimeMillis()))
        }
    }

    override suspend fun archiveHabit(id: String) {
        withContext(ioDispatcher) {
            habitDao.setArchived(id, archived = true, updatedAt = clock.currentTimeMillis())
        }
    }

    override suspend fun restoreHabit(id: String) {
        withContext(ioDispatcher) {
            habitDao.setArchived(id, archived = false, updatedAt = clock.currentTimeMillis())
        }
    }

    override suspend fun deleteHabit(id: String) {
        withContext(ioDispatcher) {
            habitDao.deleteHabit(id)
        }
    }

    override suspend fun syncHabits() {
        withContext(ioDispatcher) {
            val now = clock.currentTimeMillis()
            habitDao.upsertHabits(apiService.syncHabits().map { it.toEntity(now) })
        }
    }
}
