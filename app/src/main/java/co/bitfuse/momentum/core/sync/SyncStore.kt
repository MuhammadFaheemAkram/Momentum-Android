package co.bitfuse.momentum.core.sync

import co.bitfuse.momentum.core.database.entity.PendingMutationEntity
import co.bitfuse.momentum.core.network.dto.ChangeDto
import co.bitfuse.momentum.core.network.dto.MutationResultDto

/**
 * What the sync engine needs from the local database (Phase 8A).
 *
 * An interface, so SyncEngineTest runs on the JVM with an in-memory fake
 * (no emulator); RoomSyncStore is the real one, tested on a device. Each
 * method that changes data is ONE transaction in RoomSyncStore.
 */
interface SyncStore {
    /** The oldest pending edits, in the order they were made. */
    suspend fun oldestPending(limit: Int): List<PendingMutationEntity>

    /**
     * After a push answered: delete the [sent] mutations and apply each
     * result's row, EXCEPT for rows with a newer edit still pending (made
     * while the push was in flight): those keep the local value, which goes
     * up with the next push.
     */
    suspend fun completePush(sent: List<PendingMutationEntity>, results: List<MutationResultDto>)

    /** The cursor: "I have every change up to this version". */
    suspend fun since(): Long

    /** Apply one page of the change feed and move the cursor, together. Rows with pending edits are skipped. */
    suspend fun applyPage(changes: List<ChangeDto>, nextSince: Long)

    /**
     * 409 SYNC_RESET_REQUIRED: forget every synced row and the cursor
     * (the outbox stays: those edits still have to reach the server).
     */
    suspend fun resetForRedownload()

    /** Record when the last sync finished, and a message for the user (or null). */
    suspend fun markSynced(atMillis: Long, error: String?)
}
