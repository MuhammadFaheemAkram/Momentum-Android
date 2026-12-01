package co.bitfuse.momentum.data.repository

import co.bitfuse.momentum.core.common.AppClock
import co.bitfuse.momentum.core.database.dao.RoutineDao
import co.bitfuse.momentum.core.database.entity.RoutineCheckEntity
import co.bitfuse.momentum.core.database.entity.RoutineEntity
import co.bitfuse.momentum.core.database.entity.RoutineItemEntity
import co.bitfuse.momentum.core.sync.Mutations
import co.bitfuse.momentum.core.sync.Ranks
import co.bitfuse.momentum.core.sync.SyncCodecs
import co.bitfuse.momentum.core.sync.SyncEntity
import co.bitfuse.momentum.data.mapper.toDomain
import co.bitfuse.momentum.domain.model.Routine
import co.bitfuse.momentum.domain.repository.RoutineRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

/**
 * Routines, offline-first (Phase 8A).
 *
 * The use cases still hand over a WHOLE routine (create, edit, tick an
 * item, move an item all call upsertRoutine). This repository works out
 * what actually changed, and records ONE mutation per changed row:
 *
 *   the routine's title/description/period changed   -> ROUTINE upsert
 *   an item was added / removed / renamed / moved     -> ROUTINE_ITEM upsert / delete
 *   an item was ticked / unticked today               -> ROUTINE_CHECK upsert / delete
 *
 * So moving one item sends ONE rank change (core/sync/Ranks.kt), and a
 * tick sends one check: another phone's edits to other rows merge cleanly.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DefaultRoutineRepository @Inject constructor(
    private val routineDao: RoutineDao,
    private val writer: LocalWriter,
    private val clock: AppClock,
) : RoutineRepository {

    override fun observeRoutines(): Flow<List<Routine>> =
        // flatMapLatest on a one-shot flow of "today": the ticks shown are today's.
        // (Re-read when the screen is opened again after midnight.)
        flowOf(clock.today().toString()).flatMapLatest { today ->
            combine(
                routineDao.observeRoutines(),
                routineDao.observeItems(),
                routineDao.observeChecksOn(today),
            ) { routines, items, checks ->
                val itemsByRoutine = items.groupBy { it.routineId }
                val checked = checks.map { it.itemId }.toSet()
                routines.map { it.toDomain(itemsByRoutine[it.id].orEmpty(), checked) }
            }
        }

    override suspend fun upsertRoutine(routine: Routine) {
        writer.write {
            val today = clock.today().toString()

            // 1. The routine itself.
            val beforeRoutine = routineDao.getRoutine(routine.id)
            val afterRoutine = RoutineEntity(
                id = routine.id,
                title = routine.title,
                description = routine.description,
                period = routine.period.name,
                version = beforeRoutine?.version ?: 0,
            )
            routineDao.upsertRoutine(afterRoutine)
            record(
                Mutations.upsert(
                    SyncEntity.ROUTINE,
                    SyncCodecs.routineKey(routine.id),
                    beforeRoutine?.let(SyncCodecs::routineFields),
                    SyncCodecs.routineFields(afterRoutine),
                ),
            )

            // 2. Items: removed ones, then the new order with as few rank changes as possible.
            val beforeItems = routineDao.getItems(routine.id).associateBy { it.id }
            val wanted = routine.items.sortedBy { it.sortOrder }
            for (gone in beforeItems.keys - wanted.map { it.id }.toSet()) {
                val item = beforeItems.getValue(gone)
                routineDao.deleteItem(gone)
                record(Mutations.delete(SyncEntity.ROUTINE_ITEM, SyncCodecs.itemKey(gone), SyncCodecs.itemFields(item)))
            }
            val ranks = Ranks.reassign(wanted.map { beforeItems[it.id]?.rank })
            wanted.forEachIndexed { index, item ->
                val before = beforeItems[item.id]
                val after = RoutineItemEntity(
                    id = item.id,
                    routineId = routine.id,
                    title = item.title,
                    rank = ranks[index],
                    linkedHabitId = item.linkedHabitId,
                    version = before?.version ?: 0,
                )
                routineDao.upsertItem(after)
                record(
                    Mutations.upsert(
                        SyncEntity.ROUTINE_ITEM,
                        SyncCodecs.itemKey(item.id),
                        before?.let(SyncCodecs::itemFields),
                        SyncCodecs.itemFields(after),
                    ),
                )

                // 3. Today's tick.
                val tick = routineDao.getCheck(item.id, today)
                if (item.isCompleted && tick == null) {
                    val check = RoutineCheckEntity(item.id, today, version = 0)
                    routineDao.upsertCheck(check)
                    record(
                        Mutations.upsert(
                            SyncEntity.ROUTINE_CHECK,
                            SyncCodecs.checkKey(item.id, today),
                            null,
                            SyncCodecs.checkFields(check),
                        ),
                    )
                } else if (!item.isCompleted && tick != null) {
                    routineDao.deleteCheck(item.id, today)
                    record(
                        Mutations.delete(
                            SyncEntity.ROUTINE_CHECK,
                            SyncCodecs.checkKey(item.id, today),
                            SyncCodecs.checkFields(tick),
                        ),
                    )
                }
            }
        }
    }

    /** Deletes the routine; as on the server, its items stay as rows but aren't shown. */
    override suspend fun deleteRoutine(id: String) {
        writer.write {
            val before = routineDao.getRoutine(id) ?: return@write
            routineDao.deleteRoutine(id)
            record(Mutations.delete(SyncEntity.ROUTINE, SyncCodecs.routineKey(id), SyncCodecs.routineFields(before)))
        }
    }
}
