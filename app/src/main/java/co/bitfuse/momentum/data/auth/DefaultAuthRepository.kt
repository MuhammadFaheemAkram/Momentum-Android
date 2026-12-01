package co.bitfuse.momentum.data.auth

import co.bitfuse.momentum.core.auth.AuthTokens
import co.bitfuse.momentum.core.auth.SessionState
import co.bitfuse.momentum.core.auth.TokenStore
import co.bitfuse.momentum.core.common.IoDispatcher
import co.bitfuse.momentum.core.database.MomentumDatabase
import co.bitfuse.momentum.core.network.AuthApi
import co.bitfuse.momentum.core.network.apiCall
import co.bitfuse.momentum.core.network.dto.RefreshRequestDto
import co.bitfuse.momentum.core.network.dto.RegisterRequestDto
import co.bitfuse.momentum.core.sync.SyncEngine
import co.bitfuse.momentum.core.sync.SyncScheduler
import co.bitfuse.momentum.core.worker.ReminderScheduler
import co.bitfuse.momentum.domain.repository.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import java.time.ZoneId
import javax.inject.Inject

/**
 * Phase 8A: login, registration and logout (ported from Evently Android 8A).
 *
 * PRIVACY RULE: the local database belongs to ONE user. It's wiped at logout,
 * and again at every login (the previous session may have ended by token
 * expiry, without a logout), so a second person on the same phone never sees
 * the first person's habits. Their reminders are cancelled too.
 *
 * NEW IN MOMENTUM: the database also holds the OUTBOX, edits not yet on the
 * server. Logout first tries one last sync (10 s at most), so a user who
 * logs out right after checking in doesn't lose that check-in. The Settings
 * screen shows the pending count, and warns before logging out with any left.
 */
class DefaultAuthRepository @Inject constructor(
    private val authApi: AuthApi,
    private val tokenStore: TokenStore,
    private val database: MomentumDatabase,
    private val syncEngine: SyncEngine,
    private val syncScheduler: SyncScheduler,
    private val reminderScheduler: ReminderScheduler,
    private val json: Json,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : AuthRepository {

    override fun observeIsLoggedIn(): Flow<Boolean?> = tokenStore.session.map { state ->
        when (state) {
            SessionState.Loading -> null
            SessionState.LoggedOut -> false
            is SessionState.LoggedIn -> true
        }
    }

    override suspend fun login(email: String, password: String) {
        val response = apiCall(json) { authApi.login(email.trim().lowercase(), password) }
        clearLocalData()
        // The session flips to LoggedIn: SessionViewModel starts the first
        // download (bootstrap) and the 15-minute periodic sync.
        tokenStore.save(AuthTokens(response.accessToken, response.refreshToken))
    }

    override suspend fun register(fullName: String, email: String, password: String) {
        apiCall(json) {
            authApi.register(
                RegisterRequestDto(
                    email = email.trim().lowercase(),
                    password = password,
                    fullName = fullName.trim(),
                    // The phone's IANA zone ("Asia/Karachi"): the server's "today"
                    // for this user, and the zone of the 21:00 summary.
                    timeZone = ZoneId.systemDefault().id,
                ),
            )
        }
        login(email, password)
    }

    override suspend fun logout() {
        // One last push of the outbox. Offline or slow: give up after 10 s.
        withTimeoutOrNull(LAST_SYNC_TIMEOUT_MILLIS) { syncEngine.sync() }
        val tokens = withContext(ioDispatcher) { tokenStore.currentTokensBlocking() }
        if (tokens != null) {
            try {
                // Tell the server, so this refresh token can never be used again.
                apiCall(json) { authApi.logout(RefreshRequestDto(tokens.refreshToken)) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (offlineOrServerError: Exception) {
                // Log out locally anyway: the user asked to leave. The token
                // expires on its own (30 days).
            }
        }
        syncScheduler.cancelAll()
        tokenStore.clear()
        clearLocalData()
    }

    private suspend fun clearLocalData() = withContext(ioDispatcher) {
        database.clearAllTables() // the rows, the outbox and the sync cursor
        reminderScheduler.cancelAll()
    }

    private companion object {
        const val LAST_SYNC_TIMEOUT_MILLIS = 10_000L
    }
}
