package co.bitfuse.momentum.core.readmodel

import co.bitfuse.momentum.core.common.AppClock
import co.bitfuse.momentum.core.database.MomentumDatabase
import co.bitfuse.momentum.core.database.entity.ReadModelEntity
import co.bitfuse.momentum.core.network.apiCall
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import retrofit2.HttpException
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

/**
 * THE READ-MODEL CACHE (Phase 8B): the server's computed answers, kept in Room.
 *
 *   screen  ── observe("dashboard") ──> Room ──> decoded DashboardDto   (instant, offline too)
 *   after each sync / on screen open:
 *           refresh("dashboard") ──> GET /dashboard  If-None-Match: W/"fbb0..."
 *                                      304: nothing changed, no body  -> keep the cached JSON
 *                                      200: new JSON + new ETag       -> store -> the Flow emits
 *
 * Two kinds of data, two strategies:
 *   - FACTS (habits, check-ins, ...) are SYNCED: edited offline, merged.
 *   - DERIVED numbers (streaks, consistency, badge progress) are READ from
 *     the server and cached: the rules live in ONE place (the API), and the
 *     phone shows the last answer, marked "as of the last sync" while
 *     edits are pending (feature/common/SyncNote.kt).
 *
 * Android analogy: an OkHttp HTTP cache, but explicit: it also works fully
 * offline (OkHttp's cache would revalidate first), and it's a Room Flow.
 */
@Singleton
class ReadModelStore @Inject constructor(
    database: MomentumDatabase,
    private val json: Json,
    private val clock: AppClock,
) {
    private val dao = database.readModelDao()

    /** The cached answer for [key], decoded; null until the first successful fetch. */
    fun <T> observe(key: String, serializer: KSerializer<T>): Flow<T?> =
        dao.observe(key)
            .map { it?.json }
            .distinctUntilChanged()
            .map { text -> text?.let { json.decodeFromString(serializer, it) } }

    suspend fun <T> current(key: String, serializer: KSerializer<T>): T? =
        dao.get(key)?.let { json.decodeFromString(serializer, it.json) }

    suspend fun keysStartingWith(prefix: String): List<String> = dao.keysStartingWith(prefix)

    /**
     * Fetch [key] again, sending the cached ETag. Returns true when the JSON
     * changed. Throws NetworkException offline (the caller decides), ApiException on an error.
     */
    suspend fun refresh(key: String, fetch: suspend (etag: String?) -> Response<JsonElement>): Boolean {
        val cached = dao.get(key)
        val response = apiCall(json) {
            fetch(cached?.etag).also { if (!it.isSuccessful && it.code() != NOT_MODIFIED) throw HttpException(it) }
        }
        val now = clock.currentTimeMillis()
        if (response.code() == NOT_MODIFIED && cached != null) {
            dao.touch(key, now)
            return false
        }
        val text = response.body()?.toString() ?: return false
        dao.upsert(ReadModelEntity(key, response.headers()["ETag"], text, now))
        return cached?.json != text
    }

    private companion object {
        const val NOT_MODIFIED = 304
    }
}
