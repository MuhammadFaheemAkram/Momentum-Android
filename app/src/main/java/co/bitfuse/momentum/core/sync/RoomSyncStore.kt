package co.bitfuse.momentum.core.sync

import androidx.room.withTransaction
import co.bitfuse.momentum.core.database.MomentumDatabase
import co.bitfuse.momentum.core.database.entity.PendingMutationEntity
import co.bitfuse.momentum.core.database.entity.SyncStateEntity
import co.bitfuse.momentum.core.network.dto.ChangeDto
import co.bitfuse.momentum.core.network.dto.MutationResultDto
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The SyncStore on Room (Phase 8A). Every method that writes is ONE
 * transaction: a crash halfway leaves the database as it was before, and
 * the next sync simply does that step again (pushes are idempotent by
 * mutationId; a page re-applies the same versions).
 */
@Singleton
class RoomSyncStore @Inject constructor(
    private val database: MomentumDatabase,
    private val json: Json,
) : SyncStore {
    private val syncDao = database.syncDao()
    private val habitDao = database.habitDao()
    private val routineDao = database.routineDao()
    private val goalDao = database.goalDao()

    override suspend fun oldestPending(limit: Int): List<PendingMutationEntity> = syncDao.oldestMutations(limit)

    override suspend fun completePush(sent: List<PendingMutationEntity>, results: List<MutationResultDto>) {
        database.withTransaction {
            syncDao.deleteMutations(sent.map { it.seq })
            for (result in results) {
                if (hasPending(result.entity, result.key)) continue // a newer local edit wins until it's pushed
                applyRow(result.entity, result.key, result.deleted, result.record)
            }
        }
    }

    override suspend fun since(): Long = syncDao.getState()?.since ?: 0L

    override suspend fun applyPage(changes: List<ChangeDto>, nextSince: Long) {
        database.withTransaction {
            for (change in changes) {
                if (hasPending(change.entity, change.key)) continue
                applyRow(change.entity, change.key, change.deleted, change.record)
            }
            val state = syncDao.getState() ?: SyncStateEntity(since = 0, lastSyncedAtMillis = null, lastError = null)
            syncDao.upsertState(state.copy(since = nextSince))
        }
    }

    override suspend fun resetForRedownload() {
        database.withTransaction {
            syncDao.wipeHabits()
            syncDao.wipeEntries()
            syncDao.wipeRoutines()
            syncDao.wipeItems()
            syncDao.wipeChecks()
            syncDao.wipeGoals()
            syncDao.wipeProgress()
            syncDao.wipeAccountSettings()
            val state = syncDao.getState() ?: SyncStateEntity(since = 0, lastSyncedAtMillis = null, lastError = null)
            syncDao.upsertState(state.copy(since = 0))
        }
    }

    override suspend fun markSynced(atMillis: Long, error: String?) {
        val state = syncDao.getState() ?: SyncStateEntity(since = 0, lastSyncedAtMillis = null, lastError = null)
        syncDao.upsertState(state.copy(lastSyncedAtMillis = atMillis, lastError = error))
    }

    private suspend fun hasPending(entity: String, key: Map<String, String>): Boolean =
        syncDao.countPendingFor(entity, SyncCodecs.keyJson(key)) > 0

    /**
     * Make the local copy match the server's row: upsert it, or remove it
     * when [deleted]. Unknown entities are ignored, so an older app keeps
     * working when the server adds a new kind of row.
     */
    private suspend fun applyRow(entity: String, key: Map<String, String>, deleted: Boolean, record: JsonObject?) {
        val row = if (deleted) null else record ?: return
        when (entity) {
            SyncEntity.SETTINGS -> row?.let { goalDao.upsertAccountSettings(SyncCodecs.settingsFromRecord(it, json)) }
            SyncEntity.HABIT ->
                if (row == null) habitDao.deleteHabit(key.getValue("id"))
                else habitDao.upsertHabit(SyncCodecs.habitFromRecord(row, json))
            SyncEntity.HABIT_ENTRY ->
                if (row == null) habitDao.deleteEntry(key.getValue("habitId"), key.getValue("localDate"))
                else habitDao.upsertEntry(SyncCodecs.entryFromRecord(row, json))
            SyncEntity.ROUTINE ->
                if (row == null) routineDao.deleteRoutine(key.getValue("id"))
                else routineDao.upsertRoutine(SyncCodecs.routineFromRecord(row, json))
            SyncEntity.ROUTINE_ITEM ->
                if (row == null) routineDao.deleteItem(key.getValue("id"))
                else routineDao.upsertItem(SyncCodecs.itemFromRecord(row, json))
            SyncEntity.ROUTINE_CHECK ->
                if (row == null) routineDao.deleteCheck(key.getValue("itemId"), key.getValue("localDate"))
                else routineDao.upsertCheck(SyncCodecs.checkFromRecord(row, json))
            SyncEntity.GOAL ->
                if (row == null) goalDao.deleteGoal(key.getValue("id"))
                else goalDao.upsertGoal(SyncCodecs.goalFromRecord(row, json))
            SyncEntity.GOAL_PROGRESS ->
                if (row == null) goalDao.deleteProgress(key.getValue("goalId"), key.getValue("periodStart"))
                else goalDao.upsertProgress(SyncCodecs.progressFromRecord(row, json))
        }
    }
}
