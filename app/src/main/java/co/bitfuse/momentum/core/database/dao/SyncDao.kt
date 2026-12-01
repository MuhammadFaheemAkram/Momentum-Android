package co.bitfuse.momentum.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import co.bitfuse.momentum.core.database.entity.PendingMutationEntity
import co.bitfuse.momentum.core.database.entity.SyncStateEntity
import kotlinx.coroutines.flow.Flow

/** The outbox and the sync cursor (Phase 8A). Used by core/sync/RoomSyncStore.kt. */
@Dao
interface SyncDao {
    @Insert
    suspend fun insertMutation(mutation: PendingMutationEntity)

    /** The oldest pending edits: a push sends them in the order they were made. */
    @Query("SELECT * FROM pending_mutations ORDER BY seq ASC LIMIT :limit")
    suspend fun oldestMutations(limit: Int): List<PendingMutationEntity>

    @Query("DELETE FROM pending_mutations WHERE seq IN (:seqs)")
    suspend fun deleteMutations(seqs: List<Long>)

    /** Is there an edit of this row still waiting to be sent? */
    @Query("SELECT COUNT(*) FROM pending_mutations WHERE entity = :entity AND keyJson = :keyJson")
    suspend fun countPendingFor(entity: String, keyJson: String): Int

    @Query("SELECT COUNT(*) FROM pending_mutations")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM pending_mutations")
    suspend fun pendingCount(): Int

    @Query("SELECT * FROM sync_state WHERE id = 1")
    suspend fun getState(): SyncStateEntity?

    @Query("SELECT * FROM sync_state WHERE id = 1")
    fun observeState(): Flow<SyncStateEntity?>

    @Upsert
    suspend fun upsertState(state: SyncStateEntity)

    // ------------------------------------------------ a full re-download (409)
    // Every synced table, NOT the outbox: edits made here still have to reach the server.

    @Query("DELETE FROM habits")
    suspend fun wipeHabits()

    @Query("DELETE FROM habit_entries")
    suspend fun wipeEntries()

    @Query("DELETE FROM routines")
    suspend fun wipeRoutines()

    @Query("DELETE FROM routine_items")
    suspend fun wipeItems()

    @Query("DELETE FROM routine_checks")
    suspend fun wipeChecks()

    @Query("DELETE FROM goals")
    suspend fun wipeGoals()

    @Query("DELETE FROM goal_progress")
    suspend fun wipeProgress()

    @Query("DELETE FROM account_settings")
    suspend fun wipeAccountSettings()
}
