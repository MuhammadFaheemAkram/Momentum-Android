package co.bitfuse.momentum.core.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** When syncs happen (Phase 8A). An interface so repositories can be tested without WorkManager. */
interface SyncScheduler {
    /** After a local edit: sync soon (a burst of taps becomes ONE sync). */
    fun requestSync()

    /** Now: app start, "Sync now", after login. */
    fun syncNow()

    /** Every 15 minutes while logged in (catches edits made on other devices). */
    fun schedulePeriodic()

    /** At logout. */
    fun cancelAll()
}

/**
 * WorkManager-backed scheduling.
 *
 *   edit, edit, edit (within 2 s)  -> requestSync() x3 -> ONE sync, 2 s after the last edit
 *   no network                      -> the work waits (Constraints: CONNECTED)
 *   server down                     -> Result.retry() -> exponential backoff from 10 s
 *   a sync is already running       -> APPEND_OR_REPLACE: the new one runs AFTER it
 *                                      (REPLACE would cancel the running one mid-push;
 *                                      KEEP would drop it, and the last edit would wait
 *                                      up to 15 minutes for the periodic sync)
 *
 * The debounce is an in-memory coroutine delay; WorkManager itself has no
 * "debounce". If the app dies during those 2 s, the edit is still in the
 * outbox, and the next app start or the periodic sync sends it.
 */
@Singleton
class WorkManagerSyncScheduler @Inject constructor(
    @ApplicationContext context: Context,
) : SyncScheduler {
    // LAZY, on purpose (found by the first instrumented run: the app crashed at
    // start). Hilt builds this scheduler WHILE injecting MomentumApp (the worker
    // factory -> repositories -> LocalWriter -> here). WorkManager.getInstance()
    // asks MomentumApp for its configuration, which needs that worker factory,
    // not injected yet: UninitializedPropertyAccessException. Asking for
    // WorkManager only when a sync is first scheduled breaks the cycle.
    private val workManager by lazy { WorkManager.getInstance(context) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var debounce: Job? = null

    @Synchronized
    override fun requestSync() {
        debounce?.cancel()
        debounce = scope.launch {
            delay(DEBOUNCE_MILLIS)
            syncNow()
        }
    }

    override fun syncNow() {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(connected())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
            .build()
        workManager.enqueueUniqueWork(SYNC_NOW, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }

    override fun schedulePeriodic() {
        val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES) // WorkManager's minimum
            .setConstraints(connected())
            .build()
        workManager.enqueueUniquePeriodicWork(SYNC_PERIODIC, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    @Synchronized
    override fun cancelAll() {
        debounce?.cancel()
        workManager.cancelUniqueWork(SYNC_NOW)
        workManager.cancelUniqueWork(SYNC_PERIODIC)
    }

    private fun connected() = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    private companion object {
        const val DEBOUNCE_MILLIS = 2_000L
        const val SYNC_NOW = "sync_now"
        const val SYNC_PERIODIC = "sync_periodic"
    }
}
