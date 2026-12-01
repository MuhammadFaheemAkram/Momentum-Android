package co.bitfuse.momentum.core.sync

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import co.bitfuse.momentum.core.common.AppClock
import co.bitfuse.momentum.core.database.MomentumDatabase
import co.bitfuse.momentum.core.network.dto.ChangeDto
import co.bitfuse.momentum.data.repository.DefaultCompletionRepository
import co.bitfuse.momentum.data.repository.DefaultHabitRepository
import co.bitfuse.momentum.data.repository.LocalWriter
import co.bitfuse.momentum.di.NetworkModule
import co.bitfuse.momentum.domain.model.HabitCategory
import co.bitfuse.momentum.domain.model.HabitFrequency
import co.bitfuse.momentum.domain.model.Habit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * The REAL Room database (in memory) with the real repositories and
 * RoomSyncStore. Runs on a device/emulator: ./gradlew connectedDebugAndroidTest
 */
@RunWith(AndroidJUnit4::class)
class RoomSyncStoreTest {
    private lateinit var database: MomentumDatabase
    private lateinit var store: RoomSyncStore
    private lateinit var habits: DefaultHabitRepository
    private lateinit var checkIns: DefaultCompletionRepository
    private val json = NetworkModule.provideJson()
    private val requestedSyncs = mutableListOf<String>()

    private val clock = object : AppClock {
        override fun currentTimeMillis() = LocalDate.of(2026, 12, 1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        override fun zone() = ZoneOffset.UTC
    }

    private val scheduler = object : SyncScheduler {
        override fun requestSync() { requestedSyncs += "debounced" }
        override fun syncNow() {}
        override fun schedulePeriodic() {}
        override fun cancelAll() {}
    }

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MomentumDatabase::class.java).build()
        store = RoomSyncStore(database, json)
        val writer = LocalWriter(database, scheduler, clock, Dispatchers.IO)
        val noRefresher = object : co.bitfuse.momentum.core.readmodel.ReadModelRefresher {
            override suspend fun refreshAfterSync() {}
            override suspend fun refreshCalendar(habitId: String) = false
            override suspend fun refreshNotifications() = false
        }
        val readModels = co.bitfuse.momentum.core.readmodel.ReadModelStore(database, json, clock)
        habits = DefaultHabitRepository(database.habitDao(), writer, readModels, noRefresher, clock)
        checkIns = DefaultCompletionRepository(database.habitDao(), writer, clock)
    }

    @After
    fun tearDown() = database.close()

    private fun habit(title: String = "Drink water") = Habit(
        id = "7c9e6679-7425-40de-944b-e07fc1f90ae7", title = title, description = "", category = HabitCategory.HEALTH,
        frequency = HabitFrequency.Daily, currentStreak = 0, longestStreak = 0, completionRate = 0f,
        reminderEnabled = false, reminderTimeMinutes = null, startDateEpochDay = LocalDate.of(2026, 11, 1).toEpochDay(),
        goalCount = 1, colorHex = "#047C7A", iconName = "favorite", isArchived = false,
    )

    @Test
    fun anEditWritesTheRowAndItsMutationTogether() = runTest {
        habits.upsertHabit(habit())

        assertNotNull(database.habitDao().getHabit(habit().id))
        val outbox = database.syncDao().oldestMutations(10)
        assertEquals(listOf("HABIT"), outbox.map { it.entity })
        assertNull(outbox.single().baseJson) // a new habit: no base
        assertEquals(listOf("debounced"), requestedSyncs)
    }

    @Test
    fun editingAHabitKeepsItsCheckIns() = runTest {
        // v1's bug: @Insert(REPLACE) = DELETE + INSERT, and the DELETE cascaded
        // to the check-ins. v2: @Upsert updates in place, and there are no FKs.
        habits.upsertHabit(habit())
        checkIns.completeHabit(habit().id)

        habits.upsertHabit(habit(title = "Drink more water"))

        assertEquals(1, database.habitDao().observeEntriesForHabit(habit().id).first().size)
        val rename = database.syncDao().oldestMutations(10).last()
        assertEquals("""{"title":"Drink water"}""", rename.baseJson) // only the changed field
        assertEquals("""{"title":"Drink more water"}""", rename.fieldsJson)
    }

    @Test
    fun aCheckInIsOnTheLocalDate() = runTest {
        habits.upsertHabit(habit())
        checkIns.completeHabit(habit().id)

        val entry = database.habitDao().getEntry(habit().id, "2026-12-01")
        assertEquals("DONE", entry!!.status)
    }

    @Test
    fun aPulledPageSkipsRowsWithPendingEditsAndMovesTheCursor() = runTest {
        habits.upsertHabit(habit(title = "Mine, not pushed yet"))
        val serverHabit = JsonObject(
            mapOf(
                "id" to JsonPrimitive(habit().id), "title" to JsonPrimitive("Theirs"), "description" to JsonPrimitive(""),
                "category" to JsonPrimitive("HEALTH"), "schedule" to JsonObject(mapOf("kind" to JsonPrimitive("DAILY"))),
                "targetPerDay" to JsonPrimitive(1), "reminderEnabled" to JsonPrimitive(false),
                "startDate" to JsonPrimitive("2026-11-01"), "isArchived" to JsonPrimitive(false), "version" to JsonPrimitive(5),
            ),
        )

        store.applyPage(listOf(ChangeDto("HABIT", 5, false, mapOf("id" to habit().id), serverHabit)), nextSince = 5)

        assertEquals("Mine, not pushed yet", database.habitDao().getHabit(habit().id)!!.title)
        assertEquals(5L, store.since())
    }

    @Test
    fun aResetWipesTheRowsButKeepsTheOutbox() = runTest {
        habits.upsertHabit(habit())
        store.applyPage(emptyList(), nextSince = 900)

        store.resetForRedownload()

        assertNull(database.habitDao().getHabit(habit().id))
        assertEquals(1, database.syncDao().pendingCount()) // still has to reach the server
        assertEquals(0L, store.since())
    }
}
