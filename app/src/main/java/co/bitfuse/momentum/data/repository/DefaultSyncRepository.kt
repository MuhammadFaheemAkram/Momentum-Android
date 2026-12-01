package co.bitfuse.momentum.data.repository

import co.bitfuse.momentum.core.database.dao.SyncDao
import co.bitfuse.momentum.core.sync.SyncScheduler
import co.bitfuse.momentum.domain.repository.SyncRepository
import co.bitfuse.momentum.domain.repository.SyncStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/** Sync status for the Settings screen, straight from the outbox and the sync_state row (Phase 8A). */
class DefaultSyncRepository @Inject constructor(
    private val syncDao: SyncDao,
    private val syncScheduler: SyncScheduler,
) : SyncRepository {
    override fun observeStatus(): Flow<SyncStatus> =
        combine(syncDao.observePendingCount(), syncDao.observeState()) { pending, state ->
            SyncStatus(pending, state?.lastSyncedAtMillis, state?.lastError)
        }

    override fun syncNow() = syncScheduler.syncNow()

    override fun requestSync() = syncScheduler.requestSync()
}
