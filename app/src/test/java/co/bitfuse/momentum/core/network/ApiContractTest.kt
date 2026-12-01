package co.bitfuse.momentum.core.network

import co.bitfuse.momentum.core.network.dto.ApiErrorDto
import co.bitfuse.momentum.core.network.dto.ChangesPageDto
import co.bitfuse.momentum.core.network.dto.PushResponseDto
import co.bitfuse.momentum.core.network.dto.TokenResponseDto
import co.bitfuse.momentum.core.sync.SyncCodecs
import co.bitfuse.momentum.core.sync.SyncEntity
import co.bitfuse.momentum.di.NetworkModule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * CONTRACT TESTS: real responses of the Momentum API, recorded on 2026-12-01
 * from the running server (a throwaway account, deleted afterwards), into
 * app/src/test/resources/api/. They're decoded with the app's OWN Json
 * settings, DTOs and codecs. If the API renames a field, this fails here,
 * not in a user's sync.
 */
class ApiContractTest {
    private val json = NetworkModule.provideJson()

    private fun read(name: String): String =
        checkNotNull(javaClass.classLoader?.getResource("api/$name")) { "Missing fixture $name" }.readText()

    @Test
    fun aFirstDownloadHasEveryKindOfRowAndEachDecodes() {
        val page = json.decodeFromString(ChangesPageDto.serializer(), read("changes_bootstrap.json"))

        assertEquals(
            setOf("SETTINGS", "HABIT", "HABIT_ENTRY", "ROUTINE", "ROUTINE_ITEM", "ROUTINE_CHECK", "GOAL", "GOAL_PROGRESS"),
            page.changes.map { it.entity }.toSet(),
        )
        assertFalse(page.hasMore)
        assertEquals(page.changes.maxOf { it.version }, page.nextSince)
        assertTrue(page.changes.none { it.deleted }) // a bootstrap sends no tombstones

        for (change in page.changes) {
            val record = change.record!!
            when (change.entity) {
                SyncEntity.SETTINGS -> assertEquals(1, SyncCodecs.settingsFromRecord(record, json).weekStart)
                SyncEntity.HABIT -> {
                    val habit = SyncCodecs.habitFromRecord(record, json)
                    assertEquals("WEEKDAYS", habit.scheduleKind)
                    assertEquals("1,3,5", habit.weekdaysCsv)
                    assertEquals("07:30", habit.reminderTime)
                    assertEquals("2026-11-01", habit.startDate)
                    assertEquals(change.version, habit.version)
                    // The key is what the outbox compares: the same as the record's id.
                    assertEquals(SyncCodecs.habitKey(habit.id), change.key)
                }
                SyncEntity.HABIT_ENTRY -> {
                    val entry = SyncCodecs.entryFromRecord(record, json)
                    assertEquals("2026-11-30", entry.localDate)
                    assertEquals(SyncCodecs.entryKey(entry.habitId, entry.localDate), change.key)
                }
                SyncEntity.ROUTINE -> assertEquals("MORNING", SyncCodecs.routineFromRecord(record, json).period)
                SyncEntity.ROUTINE_ITEM -> assertEquals("V", SyncCodecs.itemFromRecord(record, json).rank)
                SyncEntity.ROUTINE_CHECK -> {
                    val check = SyncCodecs.checkFromRecord(record, json)
                    assertEquals(SyncCodecs.checkKey(check.itemId, check.localDate), change.key)
                }
                SyncEntity.GOAL -> assertEquals("MANUAL", SyncCodecs.goalFromRecord(record, json).mode)
                SyncEntity.GOAL_PROGRESS -> {
                    val progress = SyncCodecs.progressFromRecord(record, json)
                    assertEquals(SyncCodecs.progressKey(progress.goalId, progress.periodStart), change.key)
                }
            }
        }
    }

    @Test
    fun aPushAnswerHasEveryStatus() {
        val results = json.decodeFromString(PushResponseDto.serializer(), read("push_results.json")).results

        val (applied, merged, conflict, rejected, undo, replay) = results
        assertEquals("APPLIED", applied.status)
        // MERGED: this phone's +1 (base 0 -> 1) on top of the server's 1 = 2.
        assertEquals("MERGED", merged.status)
        assertEquals(2, SyncCodecs.progressFromRecord(merged.record!!, json).count)
        // CONFLICT: the rename's base didn't match; the server's title stays, and comes back.
        assertEquals("CONFLICT", conflict.status)
        assertEquals("FIELDS", conflict.reason)
        assertEquals(listOf("title"), conflict.conflicts)
        assertEquals("Drink water", SyncCodecs.habitFromRecord(conflict.record!!, json).title)
        // REJECTED: an empty title; nothing stored, so the phone removes its copy.
        assertEquals("REJECTED", rejected.status)
        assertEquals("VALIDATION_ERROR", rejected.error!!.code)
        assertTrue(rejected.deleted)
        assertNull(rejected.version)
        // An undo: the row is gone (a tombstone with a new version).
        assertTrue(undo.deleted)
        assertNull(undo.record)
        // The same mutationId sent again: the STORED answer, nothing applied twice.
        assertTrue(replay.replayed)
        assertEquals(applied.mutationId, replay.mutationId)
        assertEquals(applied.version, replay.version)
    }

    @Test
    fun theResetErrorDecodes() {
        val error = json.decodeFromString(ApiErrorDto.serializer(), read("error_sync_reset.json"))
        assertEquals("SYNC_RESET_REQUIRED", error.code)
    }

    @Test
    fun theTokenResponseDecodes() {
        val tokens = json.decodeFromString(TokenResponseDto.serializer(), read("login.json"))
        assertEquals("bearer", tokens.tokenType)
        assertEquals(3600L, tokens.expiresIn)
    }

    private operator fun <T> List<T>.component6(): T = this[5]
}
