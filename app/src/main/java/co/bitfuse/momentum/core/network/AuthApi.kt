package co.bitfuse.momentum.core.network

import co.bitfuse.momentum.core.network.dto.RefreshRequestDto
import co.bitfuse.momentum.core.network.dto.RegisterRequestDto
import co.bitfuse.momentum.core.network.dto.TokenResponseDto
import co.bitfuse.momentum.core.network.dto.UserDto
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

/**
 * Login, registration and token refresh (Phase 8A, ported from Evently Android).
 *
 * Uses a SEPARATE OkHttp client with NO AuthInterceptor and NO
 * TokenAuthenticator: if refreshing went through the authenticator, a 401
 * from /auth/refresh would try to refresh again, forever.
 */
interface AuthApi {
    /**
     * OAuth2 password flow: FORM data, and the field is called "username"
     * even though it holds the email.
     */
    @FormUrlEncoded
    @POST("auth/login")
    suspend fun login(
        @Field("username") email: String,
        @Field("password") password: String,
    ): TokenResponseDto

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequestDto): UserDto

    /**
     * A blocking `Call`, not `suspend`: it's used from OkHttp's Authenticator,
     * which runs on an OkHttp background thread and must return a value
     * directly (no coroutines there).
     */
    @POST("auth/refresh")
    fun refresh(@Body request: RefreshRequestDto): Call<TokenResponseDto>

    @POST("auth/logout")
    suspend fun logout(@Body request: RefreshRequestDto)
}
