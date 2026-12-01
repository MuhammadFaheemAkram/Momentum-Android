package co.bitfuse.momentum.core.sync

import co.bitfuse.momentum.core.database.entity.HabitEntity
import co.bitfuse.momentum.core.database.entity.HabitEntryEntity
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Mutations carry ONLY the changed fields, with their values before the edit (backend Phase 5). */
class MutationsTest {
    private val habit = HabitEntity(
        id = "7c9e6679-7425-40de-944b-e07fc1f90ae7", title = "Walk", description = "", category = "HEALTH",
        scheduleKind = "DAILY", weekdaysCsv = "", timesPerWeek = 1, targetPerDay = 1, colorHex = "#047C7A",
        iconName = "favorite", reminderEnabled = false, reminderTime = null, startDate = "2026-11-01",
        isArchived = false, version = 42,
    )

    @Test
    fun aNewRowSendsEveryFieldAndNoBase() {
        val mutation = Mutations.upsert(SyncEntity.HABIT, SyncCodecs.habitKey(habit.id), null, SyncCodecs.habitFields(habit))!!

        assertEquals("UPSERT", mutation.op)
        assertNull(mutation.base)
        assertEquals(11, mutation.fields.size)
        assertEquals(JsonObject(mapOf("kind" to JsonPrimitive("DAILY"))), mutation.fields["schedule"])
    }

    @Test
    fun anEditSendsOnlyTheChangedFieldsWithTheirOldValues() {
        val renamed = habit.copy(title = "Run", version = 43)
        val mutation = Mutations.upsert(
            SyncEntity.HABIT, SyncCodecs.habitKey(habit.id), SyncCodecs.habitFields(habit), SyncCodecs.habitFields(renamed),
        )!!

        assertEquals(JsonObject(mapOf("title" to JsonPrimitive("Walk"))), mutation.base)
        assertEquals(JsonObject(mapOf("title" to JsonPrimitive("Run"))), mutation.fields)
    }

    @Test
    fun theVersionIsNeverAFieldSoAnUnchangedRowSendsNothing() {
        val sameButNewerVersion = habit.copy(version = 99)
        assertNull(
            Mutations.upsert(SyncEntity.HABIT, SyncCodecs.habitKey(habit.id), SyncCodecs.habitFields(habit), SyncCodecs.habitFields(sameButNewerVersion)),
        )
    }

    @Test
    fun theScheduleIsOneFieldWithOnlyItsKindsKeys() {
        val weekdays = habit.copy(scheduleKind = "WEEKDAYS", weekdaysCsv = "1,3,5")
        val mutation = Mutations.upsert(
            SyncEntity.HABIT, SyncCodecs.habitKey(habit.id), SyncCodecs.habitFields(habit), SyncCodecs.habitFields(weekdays),
        )!!

        assertEquals(setOf("schedule"), mutation.fields.keys)
        val schedule = mutation.fields["schedule"] as JsonObject
        assertEquals(JsonPrimitive("WEEKDAYS"), schedule["kind"])
        assertEquals(JsonArray(listOf(JsonPrimitive(1), JsonPrimitive(3), JsonPrimitive(5))), schedule["weekdays"])
        assertEquals(setOf("kind", "weekdays"), schedule.keys) // no timesPerWeek: the server would reject it
    }

    @Test
    fun anUndoCarriesTheCheckInAsItWasSeen() {
        val entry = HabitEntryEntity(habit.id, "2026-11-30", "DONE", 1, "", version = 7)
        val mutation = Mutations.delete(SyncEntity.HABIT_ENTRY, SyncCodecs.entryKey(habit.id, "2026-11-30"), SyncCodecs.entryFields(entry))

        assertEquals("DELETE", mutation.op)
        assertEquals(mapOf("habitId" to habit.id, "localDate" to "2026-11-30"), mutation.key)
        // The server compares this base: if another device changed the check-in meanwhile, the undo loses.
        assertEquals(setOf("status", "count", "note"), mutation.base!!.keys)
        assertEquals(JsonObject(emptyMap()), mutation.fields)
    }

    @Test
    fun keysAreComparableTextWhateverTheOrder() {
        assertEquals(
            SyncCodecs.keyJson(mapOf("localDate" to "2026-11-30", "habitId" to "h")),
            SyncCodecs.keyJson(mapOf("habitId" to "h", "localDate" to "2026-11-30")),
        )
    }
}
