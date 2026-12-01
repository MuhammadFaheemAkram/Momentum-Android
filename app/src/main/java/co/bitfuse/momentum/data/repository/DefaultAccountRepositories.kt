package co.bitfuse.momentum.data.repository

import co.bitfuse.momentum.core.common.AppClock
import co.bitfuse.momentum.core.database.dao.GoalDao
import co.bitfuse.momentum.core.database.dao.HabitDao
import co.bitfuse.momentum.core.database.dao.RoutineDao
import co.bitfuse.momentum.core.database.entity.AccountSettingsEntity
import co.bitfuse.momentum.core.network.MomentumApi
import co.bitfuse.momentum.core.network.NetworkException
import co.bitfuse.momentum.core.network.apiCall
import co.bitfuse.momentum.core.network.dto.NotificationDto
import co.bitfuse.momentum.core.readmodel.ReadModelRefresher
import co.bitfuse.momentum.core.readmodel.ReadModelKeys
import co.bitfuse.momentum.core.readmodel.ReadModelStore
import co.bitfuse.momentum.core.sync.Mutations
import co.bitfuse.momentum.core.sync.SyncEntity
import co.bitfuse.momentum.domain.model.AccountSettings
import co.bitfuse.momentum.domain.model.AppNotification
import co.bitfuse.momentum.domain.model.SearchHit
import co.bitfuse.momentum.domain.model.SearchKind
import co.bitfuse.momentum.domain.repository.AccountSettingsRepository
import co.bitfuse.momentum.domain.repository.NotificationRepository
import co.bitfuse.momentum.domain.repository.SearchRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.time.Instant
import javax.inject.Inject

/**
 * Phase 8B: the account settings, OFFLINE-FIRST like every synced row.
 *
 * The SETTINGS row has no key ({}): one per user. A change is a mutation
 * with only the changed fields, so this phone changing the summary time and
 * another changing the week start both survive (backend Phase 5's merge).
 */
class DefaultAccountSettingsRepository @Inject constructor(
    private val goalDao: GoalDao,
    private val writer: LocalWriter,
    private val clock: AppClock,
) : AccountSettingsRepository {

    override fun observe(): Flow<AccountSettings?> = goalDao.observeAccountSettings().map { it?.toDomain() }

    override suspend fun update(change: (AccountSettings) -> AccountSettings) {
        val current = goalDao.observeAccountSettings().first() ?: return // not downloaded yet
        val wanted = change(current.toDomain())
        writer.write {
            val after = current.copy(
                timeZone = wanted.timeZone,
                weekStart = wanted.weekStart,
                notificationsEnabled = wanted.notificationsEnabled,
                dailySummaryEnabled = wanted.dailySummaryEnabled,
                dailySummaryTime = wanted.dailySummaryTime,
            )
            goalDao.upsertAccountSettings(after)
            record(Mutations.upsert(SyncEntity.SETTINGS, emptyMap(), current.fields(), after.fields()))
        }
    }

    /**
     * TIME ZONE FOLLOWS THE PHONE (as Evently 8B's TimeZoneSync): the server
     * decides "today" and sends the 21:00 summary in the account's zone. After
     * a flight from Karachi to London, the phone's zone changes; the account's
     * must too, or the server's day would end 5 hours early.
     */
    override suspend fun syncTimeZone() {
        val phoneZone = clock.zone().id
        update { if (it.timeZone == phoneZone) it else it.copy(timeZone = phoneZone) }
    }

    private fun AccountSettingsEntity.toDomain() =
        AccountSettings(timeZone, weekStart, notificationsEnabled, dailySummaryEnabled, dailySummaryTime)

    private fun AccountSettingsEntity.fields() = JsonObject(
        mapOf(
            "timeZone" to JsonPrimitive(timeZone),
            "weekStart" to JsonPrimitive(weekStart),
            "notificationsEnabled" to JsonPrimitive(notificationsEnabled),
            "dailySummaryEnabled" to JsonPrimitive(dailySummaryEnabled),
            "dailySummaryTime" to JsonPrimitive(dailySummaryTime),
        ),
    )
}

/** Phase 8B: the server's sent pushes (GET /notifications), cached for offline. */
class DefaultNotificationRepository @Inject constructor(
    private val readModels: ReadModelStore,
    private val refresher: ReadModelRefresher,
) : NotificationRepository {
    override fun observeNotifications(): Flow<List<AppNotification>?> =
        readModels.observe(ReadModelKeys.NOTIFICATIONS, ListSerializer(NotificationDto.serializer())).map { list ->
            list?.map { AppNotification(it.id, it.kind, it.title, it.body, Instant.parse(it.sentAt).toEpochMilli()) }
        }

    override suspend fun refresh(): Boolean =
        try {
            refresher.refreshNotifications()
            true
        } catch (offline: NetworkException) {
            false
        }
}

/**
 * Phase 8B: search. Online: GET /search (titles AND descriptions of habits,
 * goals, routines and their steps, backend Phase 3). Offline: titles of the
 * synced rows in Room, so search still works on a plane.
 */
class DefaultSearchRepository @Inject constructor(
    private val api: MomentumApi,
    private val habitDao: HabitDao,
    private val goalDao: GoalDao,
    private val routineDao: RoutineDao,
    private val json: Json,
) : SearchRepository {
    override suspend fun search(query: String): Pair<List<SearchHit>, Boolean> {
        val text = query.trim()
        if (text.length < MIN_LENGTH) return emptyList<SearchHit>() to true
        return try {
            apiCall(json) { api.search(text) }.map { SearchHit(SearchKind.fromKey(it.kind), it.id, it.title, it.routineId) } to true
        } catch (offline: NetworkException) {
            offlineSearch(text) to false
        }
    }

    private suspend fun offlineSearch(text: String): List<SearchHit> {
        fun String.matches() = contains(text, ignoreCase = true)
        val habits = habitDao.observeHabitsIncludingArchived().first().filter { it.title.matches() }
            .map { SearchHit(SearchKind.HABIT, it.id, it.title, null) }
        val goals = goalDao.observeGoals().first().filter { it.title.matches() }
            .map { SearchHit(SearchKind.GOAL, it.id, it.title, null) }
        val routines = routineDao.observeRoutines().first().filter { it.title.matches() }
            .map { SearchHit(SearchKind.ROUTINE, it.id, it.title, null) }
        val liveRoutines = routineDao.observeRoutines().first().map { it.id }.toSet()
        val items = routineDao.observeItems().first().filter { it.routineId in liveRoutines && it.title.matches() }
            .map { SearchHit(SearchKind.ROUTINE_ITEM, it.id, it.title, it.routineId) }
        return habits + goals + routines + items
    }

    private companion object {
        const val MIN_LENGTH = 2
    }
}
