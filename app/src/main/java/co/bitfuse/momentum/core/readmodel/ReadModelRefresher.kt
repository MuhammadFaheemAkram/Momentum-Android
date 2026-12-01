package co.bitfuse.momentum.core.readmodel

import android.util.Log
import co.bitfuse.momentum.core.network.ApiException
import co.bitfuse.momentum.core.network.MomentumApi
import co.bitfuse.momentum.core.network.dto.AchievementDto
import co.bitfuse.momentum.core.notification.MomentumNotificationService
import kotlinx.serialization.builtins.ListSerializer
import javax.inject.Inject
import javax.inject.Singleton

/** The read models' keys, in one place. */
object ReadModelKeys {
    const val HABITS = "habits"
    const val DASHBOARD = "dashboard"
    const val ANALYTICS = "analytics"
    const val ACHIEVEMENTS = "achievements"
    const val GOALS = "goals"
    const val NOTIFICATIONS = "notifications"
    const val CALENDAR_PREFIX = "calendar:"
    const val CALENDAR_WEEKS = 6

    fun calendar(habitId: String) = CALENDAR_PREFIX + habitId
}

/**
 * When the read models are fetched again (Phase 8B). An interface so the
 * sync engine's JVM tests can pass a fake.
 */
interface ReadModelRefresher {
    /**
     * Right after a successful sync: the server now has this phone's edits,
     * so its streaks, dashboard and badges include them. Throws
     * NetworkException when offline (the sync engine ignores it).
     */
    suspend fun refreshAfterSync()

    /** One habit's heatmap (HabitDetail opened). Throws NetworkException offline. */
    suspend fun refreshCalendar(habitId: String): Boolean

    /** The inbox (Notifications opened). Throws NetworkException offline. */
    suspend fun refreshNotifications(): Boolean
}

/**
 * Fetches every cached read model again; most answers are an empty 304.
 *
 * NEW BADGES: the server unlocks a badge inside the check-in's transaction
 * (backend Phase 3) and pushes it through its provider (here a fake one,
 * backend Phase 7). This phone also notices it here, by comparing the badges
 * before and after, and shows a local notification.
 */
@Singleton
class DefaultReadModelRefresher @Inject constructor(
    private val api: MomentumApi,
    private val store: ReadModelStore,
    private val notifications: MomentumNotificationService,
) : ReadModelRefresher {

    override suspend fun refreshAfterSync() {
        refreshEach(ReadModelKeys.HABITS) { api.getHabits(it) }
        refreshEach(ReadModelKeys.DASHBOARD) { api.getDashboard(it) }
        refreshEach(ReadModelKeys.GOALS) { api.getGoals(it) }
        refreshEach(ReadModelKeys.ANALYTICS) { api.getAnalytics(it) }
        refreshAchievements()
        refreshEach(ReadModelKeys.NOTIFICATIONS) { api.getNotifications(NOTIFICATION_LIMIT) }
        // Calendars only for habits whose detail screen was opened before.
        for (key in store.keysStartingWith(ReadModelKeys.CALENDAR_PREFIX)) {
            val habitId = key.removePrefix(ReadModelKeys.CALENDAR_PREFIX)
            refreshEach(key) { api.getCalendar(habitId, ReadModelKeys.CALENDAR_WEEKS, it) }
        }
    }

    override suspend fun refreshCalendar(habitId: String) =
        store.refresh(ReadModelKeys.calendar(habitId)) { api.getCalendar(habitId, ReadModelKeys.CALENDAR_WEEKS, it) }

    override suspend fun refreshNotifications() =
        store.refresh(ReadModelKeys.NOTIFICATIONS) { api.getNotifications(NOTIFICATION_LIMIT) }

    private suspend fun refreshAchievements() {
        val serializer = ListSerializer(AchievementDto.serializer())
        val before = store.current(ReadModelKeys.ACHIEVEMENTS, serializer)
        if (!refreshEach(ReadModelKeys.ACHIEVEMENTS) { api.getAchievements(it) }) return
        // The first download isn't "news": only badges unlocked SINCE the last answer.
        val wasUnlocked = before?.filter { it.unlocked }?.map { it.code }?.toSet() ?: return
        for (badge in store.current(ReadModelKeys.ACHIEVEMENTS, serializer).orEmpty()) {
            if (badge.unlocked && badge.code !in wasUnlocked) {
                notifications.showAchievementUnlocked(badge.code.hashCode(), "Badge unlocked: ${badge.title}", badge.description)
            }
        }
    }

    /** One model; a server error on it doesn't stop the others (offline does: NetworkException). */
    private suspend fun refreshEach(key: String, fetch: suspend (String?) -> retrofit2.Response<kotlinx.serialization.json.JsonElement>): Boolean =
        try {
            store.refresh(key, fetch)
        } catch (error: ApiException) {
            Log.w("ReadModels", "Refreshing $key failed: ${error.code}")
            false
        }

    private companion object {
        const val NOTIFICATION_LIMIT = 50
    }
}
