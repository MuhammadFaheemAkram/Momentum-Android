package co.bitfuse.momentum.di

import co.bitfuse.momentum.BuildConfig
import co.bitfuse.momentum.core.auth.AuthInterceptor
import co.bitfuse.momentum.core.auth.EncryptedTokenStore
import co.bitfuse.momentum.core.auth.TokenAuthenticator
import co.bitfuse.momentum.core.auth.TokenStore
import co.bitfuse.momentum.core.network.AuthApi
import co.bitfuse.momentum.core.network.MomentumApi
import co.bitfuse.momentum.core.network.RedactingHttpLogger
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton

/** The client WITH tokens: interceptor + authenticator. For MomentumApi. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AuthenticatedClient

/** The client WITHOUT tokens. For AuthApi (login, register, refresh, logout). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class PublicClient

/**
 * Phase 8A: the real network stack (it replaces FakeHabitApiService). Ported from Evently Android.
 *
 *   MomentumApi -> Retrofit -> @AuthenticatedClient OkHttp
 *                                  AuthInterceptor      adds "Bearer <token>"
 *                                  TokenAuthenticator   on 401: refresh + retry once
 *                                      uses AuthApi -> Retrofit -> @PublicClient OkHttp (no tokens)
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        // The API sends fields the app doesn't use (createdAt, updatedAt, ...): ignore them.
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = true
    }

    private fun loggingInterceptor(): HttpLoggingInterceptor =
        HttpLoggingInterceptor(RedactingHttpLogger()).apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
            redactHeader("Authorization")
        }

    private fun baseClient(): OkHttpClient.Builder = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        // A push of 200 mutations is one transaction on the server: allow it time.
        .readTimeout(30, TimeUnit.SECONDS)

    @Provides
    @Singleton
    @PublicClient
    fun providePublicClient(): OkHttpClient = baseClient()
        .addInterceptor(loggingInterceptor())
        .build()

    @Provides
    @Singleton
    @AuthenticatedClient
    fun provideAuthenticatedClient(
        authInterceptor: AuthInterceptor,
        tokenAuthenticator: TokenAuthenticator,
    ): OkHttpClient = baseClient()
        .addInterceptor(authInterceptor)
        .addInterceptor(loggingInterceptor()) // after auth, so the log shows the header (redacted)
        .authenticator(tokenAuthenticator)
        .build()

    private fun retrofit(client: OkHttpClient, json: Json): Retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    @Provides
    @Singleton
    fun provideAuthApi(@PublicClient client: OkHttpClient, json: Json): AuthApi =
        retrofit(client, json).create(AuthApi::class.java)

    @Provides
    @Singleton
    fun provideMomentumApi(@AuthenticatedClient client: OkHttpClient, json: Json): MomentumApi =
        retrofit(client, json).create(MomentumApi::class.java)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class AuthModule {
    @Binds
    @Singleton
    abstract fun bindTokenStore(store: EncryptedTokenStore): TokenStore
}
