package co.bitfuse.momentum.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * THE OUTBOX (Phase 8A): one row per offline edit not yet confirmed by the server.
 *
 * A repository writes the changed row AND this mutation in ONE Room
 * transaction (data/repository/LocalWriter.kt). So the two can never
 * disagree: if the app dies a millisecond later, either both are on disk or
 * neither is. The sync engine sends them oldest first (`seq`) and deletes
 * them only after the server answered.
 *
 * Same idea as the server's notification outbox (backend Phase 7): what must
 * not be lost goes into the database first; sending happens later.
 */
@Entity(
    tableName = "pending_mutations",
    indices = [Index(value = ["entity", "keyJson"])],
)
data class PendingMutationEntity(
    /** Order of the edits. The server applies a push in this order. */
    @PrimaryKey(autoGenerate = true) val seq: Long = 0,
    /** Made once, resent unchanged on every retry: the server applies it exactly once. */
    val mutationId: String,
    val entity: String,
    /** UPSERT or DELETE. */
    val op: String,
    /** The row's key as JSON with sorted names, e.g. {"habitId":"..","localDate":".."}: comparable as text. */
    val keyJson: String,
    /** The changed fields' values BEFORE the edit (JSON object), or null for a new row. */
    val baseJson: String?,
    /** The new values (JSON object). */
    val fieldsJson: String,
    val createdAtMillis: Long,
)

/**
 * Where the last download stopped (one row, id = 1), stored in the SAME
 * database as the rows: a page of changes and the new cursor are saved in
 * one transaction. (In DataStore, a crash between the two would make the
 * next sync skip or repeat a page.)
 */
@Entity(tableName = "sync_state")
data class SyncStateEntity(
    @PrimaryKey val id: Int = 1,
    /** The server's nextSince: "I have everything up to this version". 0 = nothing yet. */
    val since: Long,
    val lastSyncedAtMillis: Long?,
    /** A message for the Settings screen, e.g. a mutation the server rejected. */
    val lastError: String?,
)
