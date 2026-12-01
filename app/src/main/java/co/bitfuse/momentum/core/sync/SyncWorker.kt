package co.bitfuse.momentum.core.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/**
 * Runs one sync in the background (Phase 8A). Created by
 * core/worker/MomentumWorkerFactory.kt, scheduled by WorkManagerSyncScheduler.
 *
 * WorkManager is the right tool because a sync must happen even when the
 * app is closed (an edit made just before the user swiped the app away),
 * must wait for a network, and must retry with backoff when the server is
 * down. All three are WorkManager features: Constraints and Result.retry().
 */
class SyncWorker(
    appContext: Context,
    params: WorkerParameters,
    private val syncEngine: SyncEngine,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result =
        when (syncEngine.sync()) {
            is SyncOutcome.Synced, SyncOutcome.NotLoggedIn -> Result.success()
            // Offline or a server error: WorkManager tries again later (backoff).
            // The outbox keeps every edit in the meantime.
            is SyncOutcome.Offline, is SyncOutcome.Failed ->
                if (runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure()
        }

    private companion object {
        // The periodic sync (every 15 min) takes over after that.
        const val MAX_ATTEMPTS = 8
    }
}
