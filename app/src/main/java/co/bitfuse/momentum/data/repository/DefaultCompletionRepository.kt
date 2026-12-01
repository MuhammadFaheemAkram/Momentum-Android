package co.bitfuse.momentum.data.repository

import co.bitfuse.momentum.core.common.AppClock
import co.bitfuse.momentum.core.database.dao.HabitDao
import co.bitfuse.momentum.core.database.entity.HabitEntryEntity
import co.bitfuse.momentum.core.sync.Mutations
import co.bitfuse.momentum.core.sync.SyncCodecs
import co.bitfuse.momentum.core.sync.SyncEntity
import co.bitfuse.momentum.data.mapper.toDomain
import co.bitfuse.momentum.domain.model.HabitCompletion
import co.bitfuse.momentum.domain.repository.CompletionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

/**
 * Check-ins (HABIT_ENTRY rows), offline-first (Phase 8A).
 *
 * The day is the user's LOCAL date (AppClock.today()), the fix for v1's UTC
 * day. A check-in's key is (habit, day): checking in twice on the same day
 * edits the same row, on every device, so two phones never create two
 * check-ins for one day.
 */
class DefaultCompletionRepository @Inject constructor(
    private val habitDao: HabitDao,
    private val writer: LocalWriter,
    private val clock: AppClock,
) : CompletionRepository {

    override fun observeCompletions(): Flow<List<HabitCompletion>> =
        habitDao.observeEntries().map { entries -> entries.map { it.toDomain() } }

    override fun observeCompletions(habitId: String): Flow<List<HabitCompletion>> =
        habitDao.observeEntriesForHabit(habitId).map { entries -> entries.map { it.toDomain() } }

    /** DONE with the habit's daily target as the count (e.g. 8 glasses of water). */
    override suspend fun completeHabit(habitId: String, dateEpochDay: Long?) {
        setEntry(habitId, dateEpochDay, status = "DONE")
    }

    /** SKIPPED: a neutral day on the server (no break, no credit). */
    override suspend fun skipHabit(habitId: String, dateEpochDay: Long?) {
        setEntry(habitId, dateEpochDay, status = "SKIPPED")
    }

    private suspend fun setEntry(habitId: String, dateEpochDay: Long?, status: String) {
        writer.write {
            val habit = habitDao.getHabit(habitId) ?: return@write
            val day = (dateEpochDay?.let(LocalDate::ofEpochDay) ?: clock.today()).toString()
            val before = habitDao.getEntry(habitId, day)
            val after = HabitEntryEntity(
                habitId = habitId,
                localDate = day,
                status = status,
                count = if (status == "DONE") habit.targetPerDay else 0,
                note = before?.note ?: "",
                version = before?.version ?: 0,
            )
            habitDao.upsertEntry(after)
            record(
                Mutations.upsert(
                    SyncEntity.HABIT_ENTRY,
                    SyncCodecs.entryKey(habitId, day),
                    before?.let(SyncCodecs::entryFields),
                    SyncCodecs.entryFields(after),
                ),
            )
        }
    }
}
