package co.bitfuse.momentum.domain.repository

import co.bitfuse.momentum.domain.model.AccountSettings
import co.bitfuse.momentum.domain.model.AppNotification
import co.bitfuse.momentum.domain.model.SearchHit
import kotlinx.coroutines.flow.Flow

/** Phase 8B: the server's account settings, synced offline-first like any row. */
interface AccountSettingsRepository {
    /** null until the first download. */
    fun observe(): Flow<AccountSettings?>

    suspend fun update(change: (AccountSettings) -> AccountSettings)

    /** If the phone's time zone differs from the account's, update the account (the server's "today" follows). */
    suspend fun syncTimeZone()
}

/** Phase 8B: the pushes the server sent (cached; online refresh). */
interface NotificationRepository {
    fun observeNotifications(): Flow<List<AppNotification>?>

    /** false when offline. */
    suspend fun refresh(): Boolean
}

/** Phase 8B: search on the server; offline, titles in Room. */
interface SearchRepository {
    /** Pair(results, fromServer). */
    suspend fun search(query: String): Pair<List<SearchHit>, Boolean>
}
