package co.bitfuse.momentum.core.sync

import co.bitfuse.momentum.core.auth.AuthTokens
import co.bitfuse.momentum.core.auth.FakeTokenStore
import co.bitfuse.momentum.core.common.AppClock
import co.bitfuse.momentum.core.database.entity.PendingMutationEntity
import co.bitfuse.momentum.core.network.MomentumApi
import co.bitfuse.momentum.core.network.dto.ChangeDto
import co.bitfuse.momentum.core.network.dto.ChangesPageDto
import co.bitfuse.momentum.core.network.dto.MutationResultDto
import co.bitfuse.momentum.core.network.dto.PushRequestDto
import co.bitfuse.momentum.core.network.dto.PushResponseDto
import co.bitfuse.momentum.core.network.dto.UserDto
import co.bitfuse.momentum.di.NetworkModule
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/**
 * The sync engine's ORDER and SAFETY rules, on the JVM: a fake API scripted
 * per test, and an in-memory SyncStore with the same rules as RoomSyncStore
 * (RoomSyncStoreTest checks the real one on a device).
 */
class SyncEngineTest {
    private val json = NetworkModule.provideJson()
    private val store = InMemorySyncStore()
    private val api = FakeApi()
    private val readModels = object : co.bitfuse.momentum.core.readmodel.ReadModelRefresher {
        var calls = 0
        override suspend fun refreshAfterSync() {
            calls += 1
        }
        override suspend fun refreshCalendar(habitId: String) = false
        override suspend fun refreshNotifications() = false
    }
    private var now = 1_000L
    private val clock = object : AppClock {
        override fun currentTimeMillis() = now
    }

    private fun engine(dispatcher: TestDispatcher, loggedIn: Boolean = true) = SyncEngine(
        api = api,
        store = store,
        readModels = readModels,
        tokenStore = FakeTokenStore(if (loggedIn) AuthTokens("a", "r") else null),
        clock = clock,
        json = json,
        ioDispatcher = dispatcher,
    )

    // ------------------------------------------------------------ push

    @Test
    fun theOutboxGoesOldestFirstIn200sAndLeavesWhenAnswered() = runTest {
        repeat(450) { store.addPending("HABIT_ENTRY", mapOf("habitId" to "h", "localDate" to "d$it")) }

        val outcome = engine(UnconfinedTestDispatcher(testScheduler)).sync()

        assertEquals(listOf(200, 200, 50), api.pushes.map { it.mutations.size })
        assertEquals("d0", api.pushes[0].mutations.first().key["localDate"]) // oldest first
        assertEquals("d449", api.pushes[2].mutations.last().key["localDate"])
        assertEquals(0, store.pending.size)
        assertEquals(SyncOutcome.Synced(pushed = 450, pulled = 0, rejected = 0), outcome)
    }

    @Test
    fun aPushSendsTheStoredMutationExactly() = runTest {
        val mutation = store.addPending(
            "HABIT", mapOf("id" to "h1"),
            base = """{"title":"Walk"}""", fields = """{"title":"Run"}""",
        )

        engine(UnconfinedTestDispatcher(testScheduler)).sync()

        val sent = api.pushes.single().mutations.single()
        assertEquals(mutation.mutationId, sent.mutationId) // the SAME id on every retry: exactly-once
        assertEquals(JsonObject(mapOf("title" to JsonPrimitive("Walk"))), sent.base)
        assertEquals(JsonObject(mapOf("title" to JsonPrimitive("Run"))), sent.fields)
    }

    @Test
    fun theServersAnswerReplacesTheLocalRow() = runTest {
        store.addPending("HABIT", mapOf("id" to "h1"))
        api.answerTitle = "Run (merged)"

        engine(UnconfinedTestDispatcher(testScheduler)).sync()

        assertEquals("Run (merged)", store.rows.getValue("HABIT" to keyOf("id" to "h1"))["title"].toString().trim('"'))
    }

    @Test
    fun anEditMadeDuringThePushIsNotOverwrittenByItsAnswer() = runTest {
        store.addPending("HABIT", mapOf("id" to "h1"))
        store.rows["HABIT" to keyOf("id" to "h1")] = record("title" to "Run")
        // While the push is in flight, the user edits the habit again.
        api.duringPush = {
            store.rows["HABIT" to keyOf("id" to "h1")] = record("title" to "Sprint")
            store.addPending("HABIT", mapOf("id" to "h1"))
        }
        api.answerTitle = "Run"
        api.onlyFirstPushHook = true

        engine(UnconfinedTestDispatcher(testScheduler)).sync()

        // The loop pushed the second edit too (it's in the outbox), so all went up, in order.
        assertEquals(2, api.pushes.size)
        assertEquals(0, store.pending.size)
        // After the FIRST answer the local "Sprint" was kept (a newer edit was pending); the
        // second answer is the server's latest state for the row.
        assertEquals(listOf("skipped", "applied"), store.pushApplyLog)
    }

    @Test
    fun aSuccessfulSyncRefreshesTheReadModelsAnOfflineOneDoesNot() = runTest {
        engine(UnconfinedTestDispatcher(testScheduler)).sync()
        assertEquals(1, readModels.calls) // after the pull: the server's numbers include our edits

        store.addPending("HABIT", mapOf("id" to "h1"))
        api.pushFailure = IOException("no network")
        engine(UnconfinedTestDispatcher(testScheduler)).sync()
        assertEquals(1, readModels.calls)
    }

    @Test
    fun syncsThatMoveNothingDontRefetchFreshReadModels() = runTest {
        val engine = engine(UnconfinedTestDispatcher(testScheduler))
        engine.sync()
        engine.sync() // nothing pushed, nothing pulled, 0 s later
        engine.sync()
        assertEquals(1, readModels.calls)

        store.addPending("HABIT", mapOf("id" to "h1"))
        engine.sync() // an edit went up: the server's numbers changed
        assertEquals(2, readModels.calls)

        now += 61_000
        engine.sync() // nothing moved, but a minute passed (another device, a new day)
        assertEquals(3, readModels.calls)
    }

    @Test
    fun offlineKeepsTheOutboxForTheNextTry() = runTest {
        store.addPending("HABIT", mapOf("id" to "h1"))
        api.pushFailure = IOException("no network")

        val outcome = engine(UnconfinedTestDispatcher(testScheduler)).sync()

        assertTrue(outcome is SyncOutcome.Offline)
        assertEquals(1, store.pending.size) // nothing lost; same mutationId next time
        assertNull(store.lastSyncedAt)
    }

    @Test
    fun aRejectedEditIsReportedAndTheRowFollowsTheServer() = runTest {
        store.addPending("HABIT", mapOf("id" to "h1"))
        store.rows["HABIT" to keyOf("id" to "h1")] = record("title" to "")
        api.reject = true

        val outcome = engine(UnconfinedTestDispatcher(testScheduler)).sync()

        assertEquals(SyncOutcome.Synced(pushed = 1, pulled = 0, rejected = 1), outcome)
        assertTrue(store.lastError!!.contains("Title is required"))
        assertTrue(("HABIT" to keyOf("id" to "h1")) !in store.rows) // the server has no such row
    }

    // ------------------------------------------------------------ pull

    @Test
    fun aFirstDownloadPagesWithBootstrapOnTheNextPages() = runTest {
        api.pages += page(1, 2, hasMore = true)
        api.pages += page(3, 4, hasMore = true)
        api.pages += page(5, 5, hasMore = false)

        val outcome = engine(UnconfinedTestDispatcher(testScheduler)).sync()

        assertEquals(listOf(0L to null, 2L to true, 4L to true), api.pulls)
        assertEquals(5L, store.since)
        assertEquals(5, store.rows.size)
        assertEquals(SyncOutcome.Synced(pushed = 0, pulled = 5, rejected = 0), outcome)
    }

    @Test
    fun anIncrementalPullNeverSaysBootstrap() = runTest {
        store.since = 40
        api.pages += page(41, 42, hasMore = true)
        api.pages += page(43, 43, hasMore = false)

        engine(UnconfinedTestDispatcher(testScheduler)).sync()

        assertEquals(listOf(40L to null, 42L to null), api.pulls)
    }

    @Test
    fun aPulledRowWithAPendingLocalEditIsSkipped() = runTest {
        api.pages += page(1, 1, hasMore = false)
        api.duringPush = {} // no outbox -> no push; the edit below is made "between" push and pull
        store.addPending("HABIT", mapOf("id" to "h1"), blockPush = true)

        engine(UnconfinedTestDispatcher(testScheduler)).sync()

        assertTrue(("HABIT" to keyOf("id" to "h1")) !in store.rows) // the local edit wins until it's pushed
        assertEquals(1L, store.since) // the cursor still moves
    }

    @Test
    fun syncResetRequiredWipesAndDownloadsEverythingAgain() = runTest {
        store.since = 900
        store.rows["HABIT" to keyOf("id" to "old")] = record("title" to "From a lost history")
        api.resetFirst = true
        api.pages += page(1, 2, hasMore = false)

        val outcome = engine(UnconfinedTestDispatcher(testScheduler)).sync()

        assertEquals(listOf(900L to null, 0L to null), api.pulls)
        assertEquals(setOf("h1", "h2"), store.rows.keys.map { it.second }.map { json.decodeFromString<Map<String, String>>(it).getValue("id") }.toSet())
        assertEquals(2L, store.since)
        assertTrue(outcome is SyncOutcome.Synced)
    }

    @Test
    fun loggedOutDoesNothing() = runTest {
        store.addPending("HABIT", mapOf("id" to "h1"))

        val outcome = engine(UnconfinedTestDispatcher(testScheduler), loggedIn = false).sync()

        assertEquals(SyncOutcome.NotLoggedIn, outcome)
        assertTrue(api.pushes.isEmpty() && api.pulls.isEmpty())
    }

    // ------------------------------------------------------------ helpers

    private fun keyOf(vararg pairs: Pair<String, String>) = SyncCodecs.keyJson(mapOf(*pairs))

    private fun record(vararg pairs: Pair<String, String>) = JsonObject(pairs.associate { it.first to JsonPrimitive(it.second) })

    private fun page(from: Long, to: Long, hasMore: Boolean) = ChangesPageDto(
        changes = (from..to).map { version ->
            ChangeDto("HABIT", version, deleted = false, key = mapOf("id" to "h$version"), record = record("title" to "Habit $version"))
        },
        nextSince = to,
        hasMore = hasMore,
    )

    /** A scripted server. */
    private inner class FakeApi : MomentumApi {
        val pushes = mutableListOf<PushRequestDto>()
        val pulls = mutableListOf<Pair<Long, Boolean?>>()
        val pages = ArrayDeque<ChangesPageDto>()
        var pushFailure: Exception? = null
        var reject = false
        var resetFirst = false
        var answerTitle = "From the server"
        var duringPush: (suspend () -> Unit)? = null
        var onlyFirstPushHook = false

        override suspend fun getMe() = UserDto("u", "u@example.com", "U")

        // The read endpoints (8B) aren't the engine's business: the refresher is faked above.
        override suspend fun getHabits(etag: String?) = error("not used")
        override suspend fun getDashboard(etag: String?) = error("not used")
        override suspend fun getAnalytics(etag: String?) = error("not used")
        override suspend fun getAchievements(etag: String?) = error("not used")
        override suspend fun getGoals(etag: String?) = error("not used")
        override suspend fun getCalendar(habitId: String, weeks: Int, etag: String?) = error("not used")
        override suspend fun getNotifications(limit: Int) = error("not used")
        override suspend fun search(query: String) = error("not used")

        override suspend fun getChanges(since: Long, limit: Int, bootstrap: Boolean?): ChangesPageDto {
            pulls += since to bootstrap
            if (resetFirst) {
                resetFirst = false
                val body = """{"detail":"Start again from 0.","code":"SYNC_RESET_REQUIRED"}"""
                throw HttpException(Response.error<Any>(409, body.toResponseBody("application/json".toMediaType())))
            }
            return pages.removeFirstOrNull() ?: ChangesPageDto(emptyList(), since, hasMore = false)
        }

        override suspend fun push(request: PushRequestDto): PushResponseDto {
            pushFailure?.let { throw it }
            pushes += request
            duringPush?.invoke()
            if (onlyFirstPushHook) duringPush = null
            return PushResponseDto(
                request.mutations.map { mutation ->
                    MutationResultDto(
                        mutationId = mutation.mutationId,
                        status = if (reject) "REJECTED" else "APPLIED",
                        entity = mutation.entity,
                        key = mutation.key,
                        version = if (reject) null else 1,
                        deleted = reject,
                        record = if (reject) null else record("title" to answerTitle),
                        error = if (reject) co.bitfuse.momentum.core.network.dto.MutationErrorDto("VALIDATION_ERROR", "Title is required.") else null,
                    )
                },
            )
        }
    }
}

/** The same rules as RoomSyncStore, in memory. Rows are (entity, keyJson) -> record. */
private class InMemorySyncStore : SyncStore {
    val rows = linkedMapOf<Pair<String, String>, JsonObject>()
    val pending = mutableListOf<PendingMutationEntity>()
    private val blocked = mutableSetOf<Long>()
    var since = 0L
    var lastSyncedAt: Long? = null
    var lastError: String? = null
    val pushApplyLog = mutableListOf<String>()
    private var nextSeq = 1L

    fun addPending(
        entity: String,
        key: Map<String, String>,
        base: String? = null,
        fields: String = "{}",
        blockPush: Boolean = false,
    ): PendingMutationEntity {
        val mutation = PendingMutationEntity(
            seq = nextSeq++, mutationId = java.util.UUID.randomUUID().toString(), entity = entity, op = "UPSERT",
            keyJson = SyncCodecs.keyJson(key), baseJson = base, fieldsJson = fields, createdAtMillis = 0,
        )
        pending += mutation
        if (blockPush) blocked += mutation.seq
        return mutation
    }

    private fun hasPending(entity: String, key: Map<String, String>) =
        pending.any { it.entity == entity && it.keyJson == SyncCodecs.keyJson(key) }

    override suspend fun oldestPending(limit: Int) = pending.filter { it.seq !in blocked }.sortedBy { it.seq }.take(limit)

    override suspend fun completePush(sent: List<PendingMutationEntity>, results: List<MutationResultDto>) {
        pending.removeAll { mutation -> sent.any { it.seq == mutation.seq } }
        for (result in results) {
            if (hasPending(result.entity, result.key)) {
                pushApplyLog += "skipped"
                continue
            }
            pushApplyLog += "applied"
            apply(result.entity, result.key, result.deleted, result.record)
        }
    }

    override suspend fun since() = since

    override suspend fun applyPage(changes: List<ChangeDto>, nextSince: Long) {
        for (change in changes) {
            if (hasPending(change.entity, change.key)) continue
            apply(change.entity, change.key, change.deleted, change.record)
        }
        since = nextSince
    }

    override suspend fun resetForRedownload() {
        rows.clear()
        since = 0
    }

    override suspend fun markSynced(atMillis: Long, error: String?) {
        lastSyncedAt = atMillis
        lastError = error
    }

    private fun apply(entity: String, key: Map<String, String>, deleted: Boolean, record: JsonObject?) {
        val id = entity to SyncCodecs.keyJson(key)
        if (deleted || record == null) rows.remove(id) else rows[id] = record
    }
}
