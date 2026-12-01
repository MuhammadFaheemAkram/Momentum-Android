package co.bitfuse.momentum.core.sync

import co.bitfuse.momentum.core.auth.TokenStore
import co.bitfuse.momentum.core.common.AppClock
import co.bitfuse.momentum.core.common.IoDispatcher
import co.bitfuse.momentum.core.database.entity.PendingMutationEntity
import co.bitfuse.momentum.core.network.ApiException
import co.bitfuse.momentum.core.network.MomentumApi
import co.bitfuse.momentum.core.network.NetworkException
import co.bitfuse.momentum.core.network.apiCall
import co.bitfuse.momentum.core.network.dto.MutationDto
import co.bitfuse.momentum.core.network.dto.PushRequestDto
import co.bitfuse.momentum.core.readmodel.ReadModelRefresher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import javax.inject.Inject
import javax.inject.Singleton

/** How a sync ended. The worker decides from it whether to retry. */
sealed interface SyncOutcome {
    data class Synced(val pushed: Int, val pulled: Int, val rejected: Int) : SyncOutcome

    /** No network or the server didn't answer: try again later; the outbox keeps everything. */
    data class Offline(val cause: Throwable) : SyncOutcome

    /** No session (logged out, or the refresh token was rejected): nothing to do. */
    data object NotLoggedIn : SyncOutcome

    /** The server answered with an unexpected error (e.g. 500). */
    data class Failed(val cause: Throwable) : SyncOutcome
}

/**
 * THE SYNC ENGINE (Phase 8A): one sync = PUSH, then PULL.
 *
 *   1. PUSH  the outbox, oldest first, 200 at a time (POST /sync/push).
 *            Each result carries the row as the server now has it (merged
 *            with other devices' edits): the local copy is replaced by it.
 *            Then the sent mutations leave the outbox.
 *   2. PULL  every change after the cursor (GET /sync/changes), page by page;
 *            each page and the new cursor are saved in one transaction.
 *   3. READ MODELS (8B): fetch the server's computed answers again (streaks,
 *            dashboard, badges), now that they include this phone's edits.
 *
 * Why push first: the pull then brings back the merged result of this
 * phone's own edits too, and nothing pulled can overwrite an edit that
 * hasn't been sent (rows with pending edits are skipped anyway: SyncStore).
 *
 * SAFE TO INTERRUPT ANYWHERE. Killed after the server applied a push but
 * before the answer arrived? The mutations are still in the outbox and go
 * again with the SAME mutationIds: the server returns its stored answers
 * (`replayed`) and applies nothing twice (backend Phase 5). Killed mid-pull?
 * The cursor only moves with the page it belongs to.
 *
 * ONE AT A TIME: a Mutex, because the worker and "Sync now" could both
 * start one, and two concurrent pushes of the same outbox rows would apply
 * their answers in a random order.
 *
 * Kotlin analogy: a repository's "refresh" that also uploads, run by
 * WorkManager (core/sync/SyncWorker.kt).
 */
@Singleton
class SyncEngine @Inject constructor(
    private val api: MomentumApi,
    private val store: SyncStore,
    private val readModels: ReadModelRefresher,
    private val tokenStore: TokenStore,
    private val clock: AppClock,
    private val json: Json,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    private val mutex = Mutex()

    /** When the read models were last fetched (in memory: a new process fetches again). */
    private var lastReadModelRefresh: Long? = null

    suspend fun sync(): SyncOutcome = withContext(ioDispatcher) {
        mutex.withLock {
            if (tokenStore.currentTokensBlocking() == null) return@withLock SyncOutcome.NotLoggedIn
            try {
                val push = pushAll()
                val pulled = pullAll()
                store.markSynced(clock.currentTimeMillis(), push.rejectedMessage)
                // Phase 8B: the server has this phone's edits now, so its streaks,
                // dashboard and badges include them: fetch them again (mostly 304s).
                // Skipped when this sync moved nothing and they were fetched less than a
                // minute ago: measured live, 4 syncs queued while offline ran back to back
                // and each re-fetched all 6 models (24 requests, all 304s).
                val now = clock.currentTimeMillis()
                val changed = push.sent > 0 || pulled > 0
                if (changed || lastReadModelRefresh == null || now - lastReadModelRefresh!! > READ_MODELS_FRESH_MILLIS) {
                    try {
                        readModels.refreshAfterSync()
                        lastReadModelRefresh = now
                    } catch (offlineMeanwhile: NetworkException) {
                        // The sync itself succeeded; the next one refreshes them.
                    }
                }
                SyncOutcome.Synced(push.sent, pulled, push.rejected)
            } catch (offline: NetworkException) {
                SyncOutcome.Offline(offline)
            } catch (error: ApiException) {
                if (error.httpStatus == 401) SyncOutcome.NotLoggedIn else SyncOutcome.Failed(error)
            }
        }
    }

    private data class PushSummary(val sent: Int, val rejected: Int, val rejectedMessage: String?)

    private suspend fun pushAll(): PushSummary {
        var sent = 0
        var rejected = 0
        var rejectedMessage: String? = null
        while (true) {
            val batch = store.oldestPending(PUSH_BATCH_SIZE)
            if (batch.isEmpty()) break
            val response = apiCall(json) { api.push(PushRequestDto(batch.map { it.toDto() })) }
            store.completePush(batch, response.results)
            sent += batch.size
            for (result in response.results.filter { it.status == "REJECTED" }) {
                // The server's row (if any) already replaced the local one; tell the user why.
                rejected += 1
                rejectedMessage = "The server rejected a change (${result.entity}): ${result.error?.message ?: "invalid"}"
            }
        }
        return PushSummary(sent, rejected, rejectedMessage)
    }

    private suspend fun pullAll(): Int {
        var since = store.since()
        var bootstrap = since == 0L
        var firstPage = true
        var pulled = 0
        var resetOnce = false
        while (true) {
            val page = try {
                apiCall(json) {
                    // bootstrap=true only on the NEXT pages of a download that started at 0.
                    api.getChanges(since, PULL_PAGE_SIZE, if (bootstrap && !firstPage) true else null)
                }
            } catch (error: ApiException) {
                if (error.httpStatus != 409 || error.code != "SYNC_RESET_REQUIRED" || resetOnce) throw error
                // The server can no longer tell this phone what changed (it purged
                // deletions, or was restored from a backup): start over from 0.
                resetOnce = true
                store.resetForRedownload()
                since = 0L
                bootstrap = true
                firstPage = true
                continue
            }
            store.applyPage(page.changes, page.nextSince)
            pulled += page.changes.size
            since = page.nextSince
            firstPage = false
            if (!page.hasMore) return pulled
        }
    }

    private fun PendingMutationEntity.toDto() = MutationDto(
        mutationId = mutationId,
        entity = entity,
        op = op,
        key = json.decodeFromString<Map<String, String>>(keyJson),
        base = baseJson?.let { json.decodeFromString(JsonObject.serializer(), it) },
        fields = json.decodeFromString(JsonObject.serializer(), fieldsJson),
    )

    companion object {
        const val PUSH_BATCH_SIZE = 200 // the API's maximum per push
        const val PULL_PAGE_SIZE = 500
        const val READ_MODELS_FRESH_MILLIS = 60_000L
    }
}
