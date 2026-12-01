package co.bitfuse.momentum.data.repository

import co.bitfuse.momentum.core.common.AppClock
import co.bitfuse.momentum.core.database.dao.HabitDao
import co.bitfuse.momentum.core.database.entity.HabitEntity
import co.bitfuse.momentum.core.network.NetworkException
import co.bitfuse.momentum.core.network.dto.CalendarDto
import co.bitfuse.momentum.core.network.dto.HabitStatsHolderDto
import co.bitfuse.momentum.core.readmodel.ReadModelRefresher
import co.bitfuse.momentum.core.readmodel.ReadModelKeys
import co.bitfuse.momentum.core.readmodel.ReadModelStore
import co.bitfuse.momentum.core.sync.Mutations
import co.bitfuse.momentum.core.sync.SyncCodecs
import co.bitfuse.momentum.core.sync.SyncEntity
import co.bitfuse.momentum.data.mapper.toDomain
import co.bitfuse.momentum.data.mapper.toEntity
import co.bitfuse.momentum.domain.model.CalendarDay
import co.bitfuse.momentum.domain.model.DayState
import co.bitfuse.momentum.domain.model.Habit
import co.bitfuse.momentum.domain.model.HabitCalendar
import co.bitfuse.momentum.domain.repository.HabitRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import java.time.LocalDate
import javax.inject.Inject

/**
 * Habits, offline-first (Phase 8A). Reads come from Room; every write goes
 * to Room AND the outbox in one transaction (LocalWriter), and the sync
 * engine sends it later. No method here waits for the network.
 *
 * Phase 8B: the streaks and rates are the SERVER's (cached GET /habits),
 * computed with the real schedule-aware rules, instead of 8A's local copy of
 * v1's simple rules. The habit itself still comes from sync.
 */
class DefaultHabitRepository @Inject constructor(
    private val habitDao: HabitDao,
    private val writer: LocalWriter,
    private val readModels: ReadModelStore,
    private val refresher: ReadModelRefresher,
    private val clock: AppClock,
) : HabitRepository {

    private val statsById = readModels.observe(ReadModelKeys.HABITS, ListSerializer(HabitStatsHolderDto.serializer()))
        .map { habits -> habits.orEmpty().associate { it.id to it.stats } }

    override fun observeHabits(includeArchived: Boolean): Flow<List<Habit>> {
        val habits = if (includeArchived) habitDao.observeHabitsIncludingArchived() else habitDao.observeHabits()
        return combine(habits, statsById) { rows, stats ->
            val today = clock.today()
            rows.map { it.toDomain(stats[it.id], today) }
        }
    }

    override fun observeHabit(id: String): Flow<Habit?> =
        combine(habitDao.observeHabit(id), statsById) { row, stats -> row?.toDomain(stats[id], clock.today()) }

    override fun observeCalendar(habitId: String): Flow<HabitCalendar?> =
        readModels.observe(ReadModelKeys.calendar(habitId), CalendarDto.serializer()).map { calendar ->
            calendar?.let {
                HabitCalendar(
                    days = it.days.map { day ->
                        CalendarDay(LocalDate.parse(day.date).toEpochDay(), DayState.fromKey(day.state), day.count)
                    },
                    totalCompletions = it.totalCompletions,
                )
            }
        }

    override suspend fun refreshCalendar(habitId: String): Boolean =
        try {
            refresher.refreshCalendar(habitId)
            true
        } catch (offline: NetworkException) {
            false
        }

    override suspend fun upsertHabit(habit: Habit) {
        writer.write {
            val before = habitDao.getHabit(habit.id)
            save(before, habit.toEntity(before))
        }
    }

    override suspend fun archiveHabit(id: String) = setArchived(id, archived = true)

    override suspend fun restoreHabit(id: String) = setArchived(id, archived = false)

    private suspend fun setArchived(id: String, archived: Boolean) {
        writer.write {
            val before = habitDao.getHabit(id) ?: return@write
            save(before, before.copy(isArchived = archived))
        }
    }

    /** The row + its mutation (only the changed fields), in the caller's transaction. */
    private suspend fun LocalWriter.Outbox.save(before: HabitEntity?, after: HabitEntity) {
        habitDao.upsertHabit(after)
        record(
            Mutations.upsert(
                SyncEntity.HABIT,
                SyncCodecs.habitKey(after.id),
                before?.let(SyncCodecs::habitFields),
                SyncCodecs.habitFields(after),
            ),
        )
    }

    /**
     * Deletes the habit. Its check-ins stay (as on the server, which keeps a
     * deleted habit's history); the screens only show check-ins of existing habits.
     */
    override suspend fun deleteHabit(id: String) {
        writer.write {
            val before = habitDao.getHabit(id) ?: return@write
            habitDao.deleteHabit(id)
            record(Mutations.delete(SyncEntity.HABIT, SyncCodecs.habitKey(id), SyncCodecs.habitFields(before)))
        }
    }
}
