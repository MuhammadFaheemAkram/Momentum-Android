package co.bitfuse.momentum.core.network

import co.bitfuse.momentum.core.network.dto.ChangesPageDto
import co.bitfuse.momentum.core.network.dto.PushRequestDto
import co.bitfuse.momentum.core.network.dto.PushResponseDto
import co.bitfuse.momentum.core.network.dto.UserDto
import co.bitfuse.momentum.core.network.dto.SearchResultDto
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * The Momentum API, for a logged-in user (Phase 8A). Every call goes
 * through the @AuthenticatedClient OkHttp: the token is added, and a 401 is
 * refreshed and retried once (core/auth/TokenAuthenticator.kt).
 *
 * 8A: SYNC. Every habit, check-in, routine and goal travels through
 * /sync/changes and /sync/push, never through the per-resource REST endpoints.
 *
 * 8B: the server's READ MODELS (computed answers) and search. The cached ones
 * return Response<JsonElement>: the raw JSON is stored as is
 * (core/readmodel/ReadModelStore.kt), and a Response can be a 304 with no body.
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

    // ------------------------------------------------------------- read models (8B)
    // `etag` = the cached ETag. Unchanged -> 304 Not Modified, no body (backend Phase 4).

    /** Every habit with its `stats` (schedule-aware streaks and rates, backend Phase 2). */
    @GET("habits")
    suspend fun getHabits(@Header("If-None-Match") etag: String?): Response<JsonElement>

    @GET("dashboard")
    suspend fun getDashboard(@Header("If-None-Match") etag: String?): Response<JsonElement>

    @GET("analytics")
    suspend fun getAnalytics(@Header("If-None-Match") etag: String?): Response<JsonElement>

    @GET("achievements")
    suspend fun getAchievements(@Header("If-None-Match") etag: String?): Response<JsonElement>

    /** Goals with the CURRENT window's progress (HABIT goals are counted by the server). */
    @GET("goals")
    suspend fun getGoals(@Header("If-None-Match") etag: String?): Response<JsonElement>

    /** One habit's heatmap: whole weeks, one state per day (DONE, SKIPPED, MISSED, ...). */
    @GET("habits/{habitId}/calendar")
    suspend fun getCalendar(
        @Path("habitId") habitId: String,
        @Query("weeks") weeks: Int,
        @Header("If-None-Match") etag: String?,
    ): Response<JsonElement>

    /** The pushes the server SENT (the 21:00 summary, nudges, badges), newest first. */
    @GET("notifications")
    suspend fun getNotifications(@Query("limit") limit: Int): Response<JsonElement>

    /** Habits, goals, routines and their items whose title or description match. */
    @GET("search")
    suspend fun search(@Query("q") query: String): List<SearchResultDto>
}
