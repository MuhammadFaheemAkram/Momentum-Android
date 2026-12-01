package co.bitfuse.momentum.domain.repository

import kotlinx.coroutines.flow.Flow

/** What the Settings screen shows about sync (Phase 8A). */
data class SyncStatus(
    /** Edits on this phone that haven't reached the server yet. */
    val pendingChanges: Int,
    /** When the last sync finished (epoch millis), or null. */
    val lastSyncedAtMillis: Long?,
    /** e.g. "The server rejected a change (HABIT): ...", or null. */
    val lastError: String?,
)

interface SyncRepository {
    fun observeStatus(): Flow<SyncStatus>

    /** Ask for a sync now (it runs in WorkManager, when there's a network). */
    fun syncNow()

    /** Ask for a sync soon: several requests within 2 s become ONE sync (screens opening). */
    fun requestSync()
}
