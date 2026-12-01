package co.bitfuse.momentum.domain.usecase.sync

import co.bitfuse.momentum.domain.repository.SyncRepository
import co.bitfuse.momentum.domain.repository.SyncStatus
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Phase 8A: the Settings screen's "Sync now" button. */
class SyncNowUseCase @Inject constructor(
    private val syncRepository: SyncRepository,
) {
    operator fun invoke() = syncRepository.syncNow()
}

/**
 * Phase 8A: replaces SeedDemoDataUseCase. Every screen asks for a sync when
 * it opens, DEBOUNCED: the first version asked for an immediate one, and the
 * live run showed 11 GET /sync/changes for one check-in and a few screens.
 */
class RequestSyncUseCase @Inject constructor(
    private val syncRepository: SyncRepository,
) {
    operator fun invoke() = syncRepository.requestSync()
}

class ObserveSyncStatusUseCase @Inject constructor(
    private val syncRepository: SyncRepository,
) {
    operator fun invoke(): Flow<SyncStatus> = syncRepository.observeStatus()
}
