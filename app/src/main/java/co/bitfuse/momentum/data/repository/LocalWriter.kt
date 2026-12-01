package co.bitfuse.momentum.data.repository

import androidx.room.withTransaction
import co.bitfuse.momentum.core.common.AppClock
import co.bitfuse.momentum.core.common.IoDispatcher
import co.bitfuse.momentum.core.database.MomentumDatabase
import co.bitfuse.momentum.core.database.entity.PendingMutationEntity
import co.bitfuse.momentum.core.sync.LocalMutation
import co.bitfuse.momentum.core.sync.SyncCodecs
import co.bitfuse.momentum.core.sync.SyncScheduler
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * EVERY local edit goes through here (Phase 8A): the offline-first write path.
 *
 *   writer.write {
 *       val before = habitDao.getHabit(id)
 *       habitDao.upsertHabit(after)                                   // 1. the row
 *       record(Mutations.upsert(HABIT, key, before?.fields, after.fields))  // 2. the outbox
 *   }                                                                 // ONE transaction
 *   -> the UI updates at once (Room's Flows), with or without a network
 *   -> a sync is requested (debounced): the edit reaches the server later
 *
 * The user never waits for the network, and an edit can't be lost: the row
 * and its mutation commit together, or neither does.
 */
@Singleton
class LocalWriter @Inject constructor(
    private val database: MomentumDatabase,
    private val syncScheduler: SyncScheduler,
    private val clock: AppClock,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    /** Inside `write { }`: add the edit's mutation to the outbox (null = nothing changed). */
    inner class Outbox {
        var recorded = 0
            private set

        suspend fun record(mutation: LocalMutation?) {
            if (mutation == null) return
            database.syncDao().insertMutation(
                PendingMutationEntity(
                    mutationId = UUID.randomUUID().toString(),
                    entity = mutation.entity,
                    op = mutation.op,
                    keyJson = SyncCodecs.keyJson(mutation.key),
                    baseJson = mutation.base?.toString(),
                    fieldsJson = mutation.fields.toString(),
                    createdAtMillis = clock.currentTimeMillis(),
                ),
            )
            recorded += 1
        }
    }

    suspend fun <T> write(block: suspend Outbox.() -> T): T {
        val outbox = Outbox()
        val result = withContext(ioDispatcher) {
            database.withTransaction { outbox.block() }
        }
        if (outbox.recorded > 0) syncScheduler.requestSync()
        return result
    }
}
