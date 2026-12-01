package co.bitfuse.momentum.core.network

import co.bitfuse.momentum.core.network.dto.ChangesPageDto
import co.bitfuse.momentum.core.network.dto.PushRequestDto
import co.bitfuse.momentum.core.network.dto.PushResponseDto
import co.bitfuse.momentum.core.network.dto.UserDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * The Momentum API, for a logged-in user (Phase 8A). Every call goes
 * through the @AuthenticatedClient OkHttp: the token is added, and a 401 is
 * refreshed and retried once (core/auth/TokenAuthenticator.kt).
 *
 * 8A needs only SYNC: every habit, check-in, routine and goal travels through
 * these two endpoints, never through the per-resource REST endpoints. Phase
 * 8B adds the server's read models (dashboard, analytics, achievements).
 */
interface MomentumApi {
    @GET("auth/me")
    suspend fun getMe(): UserDto

    /**
     * Everything of mine that changed after `since`, oldest first.
     *
     * `bootstrap` = true on the NEXT pages of a first download (one that
     * started at since=0). Backend Phase 8: without it, after the server
     * purged old deletions, page 2 answered 409 and the download restarted
     * forever.
     *
     * 409 SYNC_RESET_REQUIRED: my `since` is no longer valid (the server
     * purged deletions after it, or was restored from a backup): wipe and
     * download everything again (core/sync/SyncEngine.kt).
     */
    @GET("sync/changes")
    suspend fun getChanges(
        @Query("since") since: Long,
        @Query("limit") limit: Int,
        @Query("bootstrap") bootstrap: Boolean?,
    ): ChangesPageDto

    /** Up to 200 offline edits, oldest first. Always 200: each mutation has its own result. */
    @POST("sync/push")
    suspend fun push(@Body request: PushRequestDto): PushResponseDto
}
