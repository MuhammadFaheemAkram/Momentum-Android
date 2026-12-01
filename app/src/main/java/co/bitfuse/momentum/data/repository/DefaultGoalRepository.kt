package co.bitfuse.momentum.data.repository

import co.bitfuse.momentum.core.common.AppClock
import co.bitfuse.momentum.core.database.dao.GoalDao
import co.bitfuse.momentum.core.database.dao.HabitDao
import co.bitfuse.momentum.core.database.entity.GoalEntity
import co.bitfuse.momentum.core.database.entity.GoalProgressEntity
import co.bitfuse.momentum.core.sync.Mutations
import co.bitfuse.momentum.core.sync.SyncCodecs
import co.bitfuse.momentum.core.sync.SyncEntity
import co.bitfuse.momentum.data.mapper.toDomain
import co.bitfuse.momentum.domain.model.Goal
import co.bitfuse.momentum.domain.repository.GoalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

/**
 * Goals, offline-first (Phase 8A).
 *
 * A goal's progress is counted PER WINDOW (this day / week / month), in
 * goal_progress rows keyed by the window's first day. A new week has no row
 * yet, so the count starts at 0 by itself: no reset job (v1's counter never reset).
 *
 * "+1" stores the NEW total with the old one as `base`: the server adds the
 * difference to its own total, so +1 on two offline phones gives +2, not +1
 * (backend Phase 5's add_increments).
 */
class DefaultGoalRepository @Inject constructor(
    private val goalDao: GoalDao,
    private val habitDao: HabitDao,
    private val writer: LocalWriter,
    private val clock: AppClock,
) : GoalRepository {

    override fun observeGoals(): Flow<List<Goal>> =
        combine(
            goalDao.observeGoals(),
            goalDao.observeProgress(),
            habitDao.observeEntries(),
            goalDao.observeAccountSettings(),
        ) { goals, progress, entries, settings ->
            val weekStart = settings?.weekStart ?: MONDAY
            val today = clock.today()
            goals.map { goal ->
                val (start, end) = window(goal.period, today, weekStart)
                val count = when (goal.mode) {
                    // Counted from check-ins (goals made on another device or in Swagger).
                    // An approximation until 8B shows the server's own progress.
                    "HABIT" -> entries.count { it.habitId == goal.habitId && it.status == "DONE" && it.localDate.inWindow(start, end) }
                    "ALL_HABITS" -> entries.count { it.status == "DONE" && it.localDate.inWindow(start, end) }
                    else -> progress.firstOrNull { it.goalId == goal.id && it.periodStart == start.toString() }?.count ?: 0
                }
                goal.toDomain(count, end)
            }
        }

    override suspend fun upsertGoal(goal: Goal) {
        writer.write {
            val before = goalDao.getGoal(goal.id)
            val after = GoalEntity(
                id = goal.id,
                title = goal.title,
                description = goal.description,
                period = goal.period.name,
                targetCount = goal.targetCount,
                mode = before?.mode ?: "MANUAL", // the app creates MANUAL goals
                habitId = before?.habitId,
                version = before?.version ?: 0,
            )
            goalDao.upsertGoal(after)
            record(
                Mutations.upsert(
                    SyncEntity.GOAL,
                    SyncCodecs.goalKey(goal.id),
                    before?.let(SyncCodecs::goalFields),
                    SyncCodecs.goalFields(after),
                ),
            )
        }
    }

    override suspend fun updateGoalProgress(id: String, currentCount: Int) {
        val weekStart = goalDao.observeAccountSettings().first()?.weekStart ?: MONDAY
        writer.write {
            val goal = goalDao.getGoal(id) ?: return@write
            if (goal.mode != "MANUAL") return@write // the server counts those from check-ins
            val start = window(goal.period, clock.today(), weekStart).first.toString()
            val before = goalDao.getProgress(id, start)
            val after = GoalProgressEntity(id, start, currentCount.coerceAtLeast(0), before?.version ?: 0)
            goalDao.upsertProgress(after)
            record(
                Mutations.upsert(
                    SyncEntity.GOAL_PROGRESS,
                    SyncCodecs.progressKey(id, start),
                    before?.let(SyncCodecs::progressFields),
                    SyncCodecs.progressFields(after),
                ),
            )
        }
    }

    override suspend fun deleteGoal(id: String) {
        writer.write {
            val before = goalDao.getGoal(id) ?: return@write
            goalDao.deleteGoal(id)
            record(Mutations.delete(SyncEntity.GOAL, SyncCodecs.goalKey(id), SyncCodecs.goalFields(before)))
        }
    }

    companion object {
        private const val MONDAY = 1

        /**
         * (first day, last day) of the window containing [day]: the same rule
         * as the API's app/domain/periods.py, so both agree on periodStart.
         * [weekStart] is an ISO weekday (1 = Monday) from the account settings.
         */
        fun window(period: String, day: LocalDate, weekStart: Int): Pair<LocalDate, LocalDate> = when (period) {
            "DAILY" -> day to day
            "WEEKLY" -> {
                val start = day.minusDays(((day.dayOfWeek.value - weekStart + 7) % 7).toLong())
                start to start.plusDays(6)
            }
            else -> day.withDayOfMonth(1) to day.with(TemporalAdjusters.lastDayOfMonth())
        }

        private fun String.inWindow(start: LocalDate, end: LocalDate): Boolean =
            this >= start.toString() && this <= end.toString()
    }
}
