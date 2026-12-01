package co.bitfuse.momentum.core.readmodel

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import co.bitfuse.momentum.core.common.AppClock
import co.bitfuse.momentum.core.database.MomentumDatabase
import co.bitfuse.momentum.core.network.MomentumApi
import co.bitfuse.momentum.core.network.dto.AchievementDto
import co.bitfuse.momentum.core.notification.MomentumNotificationService
import co.bitfuse.momentum.di.NetworkModule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.Headers
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import retrofit2.Response
import java.lang.reflect.Proxy

/** Phase 8B: the read-model cache on the real Room: ETag / 304, and "new badge" notifications. */
@RunWith(AndroidJUnit4::class)
class ReadModelStoreTest {
    private lateinit var database: MomentumDatabase
    private lateinit var store: ReadModelStore
    private val json = NetworkModule.provideJson()
    private val clock = object : AppClock {
        override fun currentTimeMillis() = 1_000L
    }

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MomentumDatabase::class.java).build()
        store = ReadModelStore(database, json, clock)
    }

    @After
    fun tearDown() = database.close()

    private fun ok(body: String, etag: String): Response<JsonElement> =
        Response.success(json.parseToJsonElement(body), Headers.headersOf("ETag", etag))

    /**
     * What Retrofit hands over for a real 304: an "error" Response (not 2xx)
     * built from the raw OkHttp response. (Response.error(304, body) refuses
     * codes below 400, so the raw response is built by hand, as Retrofit does.)
     */
    private fun notModified(): Response<JsonElement> =
        Response.error(
            "".toResponseBody(null),
            okhttp3.Response.Builder()
                .code(304)
                .message("Not Modified")
                .protocol(okhttp3.Protocol.HTTP_1_1)
                .request(okhttp3.Request.Builder().url("http://localhost/dashboard").build())
                .build(),
        )

    @Test
    fun theCachedEtagIsSentAndA304KeepsTheBody() = runTest {
        val sentEtags = mutableListOf<String?>()

        assertTrue(store.refresh("dashboard") { sentEtags += it; ok("""{"n":1}""", "W/\"a\"") })
        assertFalse(store.refresh("dashboard") { sentEtags += it; notModified() })
        assertTrue(store.refresh("dashboard") { sentEtags += it; ok("""{"n":2}""", "W/\"b\"") })

        assertEquals(listOf(null, "W/\"a\"", "W/\"a\""), sentEtags) // If-None-Match = the last ETag
        assertEquals(JsonPrimitive(2), store.observe("dashboard", JsonElement.serializer()).first()!!.let {
            (it as kotlinx.serialization.json.JsonObject)["n"]
        })
    }

    @Test
    fun nothingCachedMeansNull() = runTest {
        assertNull(store.observe("analytics", JsonElement.serializer()).first())
    }

    @Test
    fun aBadgeUnlockedSinceTheLastAnswerIsNotifiedOnce() = runTest {
        val shown = mutableListOf<String>()
        val notifications = object : MomentumNotificationService {
            override fun createNotificationChannels() {}
            override fun showHabitReminder(notificationId: Int, title: String, message: String) {}
            override fun showDailySummary(notificationId: Int, completionRate: Float, activeHabits: Int, currentStreak: Int) {}
            override fun showMissedHabit(notificationId: Int, title: String, message: String) {}
            override fun showAchievementUnlocked(notificationId: Int, title: String, message: String) {
                shown += title
            }
        }
        var answer = badges(streakUnlocked = false)
        var version = 0
        val refresher = DefaultReadModelRefresher(fakeApi { version += 1; ok(answer, "W/\"$version\"") }, store, notifications)

        refresher.refreshAfterSync() // the first download: not news
        answer = badges(streakUnlocked = true)
        refresher.refreshAfterSync() // the streak badge unlocked on the server meanwhile
        refresher.refreshAfterSync() // still unlocked: not notified again

        assertEquals(listOf("Badge unlocked: Week Warrior"), shown)
        assertEquals(2, store.current(ReadModelKeys.ACHIEVEMENTS, ListSerializer(AchievementDto.serializer()))!!.count { it.unlocked })
    }

    private fun badges(streakUnlocked: Boolean) = """
        [{"code":"first_completion","title":"First Step","description":"d","threshold":1,"progress":1,"unlocked":true,"unlockedAt":"2026-12-01T05:35:22Z"},
         {"code":"streak_7","title":"Week Warrior","description":"d","threshold":7,"progress":${if (streakUnlocked) 7 else 6},
          "unlocked":$streakUnlocked,"unlockedAt":${if (streakUnlocked) "\"2026-12-02T05:00:00Z\"" else "null"}}]
    """.trimIndent()

    /** Every read endpoint answers with [answer]; the rest of the API isn't used here. */
    private fun fakeApi(answer: () -> Response<JsonElement>): MomentumApi =
        Proxy.newProxyInstance(MomentumApi::class.java.classLoader, arrayOf(MomentumApi::class.java)) { _, method, _ ->
            when (method.name) {
                "getHabits", "getDashboard", "getAnalytics", "getAchievements", "getGoals", "getNotifications", "getCalendar" -> answer()
                else -> error("not used: ${method.name}")
            }
        } as MomentumApi
}
