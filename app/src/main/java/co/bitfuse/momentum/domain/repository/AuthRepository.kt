package co.bitfuse.momentum.domain.repository

import kotlinx.coroutines.flow.Flow

/** Phase 8A: logging in and out of the Momentum API (ported from Evently Android). */
interface AuthRepository {
    /** null = still checking the stored tokens, true = logged in, false = logged out. */
    fun observeIsLoggedIn(): Flow<Boolean?>

    suspend fun login(email: String, password: String)

    /** Creates the account (with the phone's time zone), then logs in with it. */
    suspend fun register(fullName: String, email: String, password: String)

    suspend fun logout()
}
