package co.bitfuse.momentum.data.repository

import co.bitfuse.momentum.core.common.AppClock
import co.bitfuse.momentum.core.database.dao.GoalDao
import co.bitfuse.momentum.core.database.entity.GoalEntity
import co.bitfuse.momentum.core.database.entity.GoalProgressEntity
import co.bitfuse.momentum.core.network.dto.GoalProgressHolderDto
import co.bitfuse.momentum.core.readmodel.ReadModelKeys
import co.bitfuse.momentum.core.readmodel.ReadModelStore
import co.bitfuse.momentum.core.sync.Mutations
import co.bitfuse.momentum.core.sync.SyncCodecs
import co.bitfuse.momentum.core.sync.SyncEntity
import co.bitfuse.momentum.data.mapper.toDomain
import co.bitfuse.momentum.domain.model.Goal
import co.bitfuse.momentum.domain.repository.GoalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.serialization.builtins.ListSerializer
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
 * Phase 8B: goals that COUNT CHECK-INS (HABIT / ALL_HABITS) show the server's
 * progress (GET /goals, cached), and have no +/- (isManual = false).
 *
 * "+1" stores the NEW total with the old one as `base`: the server adds the
 * difference to its own total, so +1 on two offline phones gives +2, not +1
 * (backend Phase 5's add_increments).
 */
class DefaultGoalRepository @Inject constructor(
    private val goalDao: GoalDao,
    private val writer: LocalWriter,
    private val readModels: ReadModelStore,
    private val clock: AppClock,
) : GoalRepository {

    override fun observeGoals(): Flow<List<Goal>> =
        combine(
            goalDao.observeGoals(),
            goalDao.observeProgress(),
            goalDao.observeAccountSettings(),
            readModels.observe(ReadModelKeys.GOALS, ListSerializer(GoalProgressHolderDto.serializer())),
        ) { goals, progress, settings, serverGoals ->
            val weekStart = settings?.weekStart ?: MONDAY
            val today = clock.today()
            val serverProgress = serverGoals.orEmpty().associate { it.id to it.progress }
            goals.map { goal ->
                val (start, end) = window(goal.period, today, weekStart)
                val manual = goal.mode == "MANUAL"
                val count = if (manual) {
                    // MANUAL: the phone's own count (synced, offline-first) for this window.
                    progress.firstOrNull { it.goalId == goal.id && it.periodStart == start.toString() }?.count ?: 0
                } else {
                    // HABIT / ALL_HABITS (Phase 8B): the SERVER counts the check-ins with its rules
                    // (8A approximated it on the phone). Only if it's for the same window.
                    serverProgress[goal.id]?.takeIf { it.periodStart == start.toString() }?.count ?: 0
                }
                goal.toDomain(count, end).copy(isManual = manual)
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

    }
}
