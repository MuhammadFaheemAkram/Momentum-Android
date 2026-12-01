package co.bitfuse.momentum.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Phase 8B: an app update must never lose the OUTBOX (edits made offline,
 * not yet on the server). Creates a REAL v2 database from the exported
 * schema (app/schemas/.../2.json), migrates it to v3, and lets Room check
 * the result against 3.json.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), MomentumDatabase::class.java)

    @Test
    fun v2ToV3KeepsTheOutboxAndTheRows() {
        helper.createDatabase(DB, 2).apply {
            execSQL(
                "INSERT INTO habits (id, title, description, category, scheduleKind, weekdaysCsv, timesPerWeek, " +
                    "targetPerDay, colorHex, iconName, reminderEnabled, reminderTime, startDate, isArchived, version) " +
                    "VALUES ('h1', 'Drink water', '', 'HEALTH', 'DAILY', '', 1, 8, NULL, NULL, 0, NULL, '2026-11-01', 0, 42)",
            )
            execSQL(
                "INSERT INTO pending_mutations (mutationId, entity, op, keyJson, baseJson, fieldsJson, createdAtMillis) " +
                    "VALUES ('m1', 'HABIT_ENTRY', 'UPSERT', '{\"habitId\":\"h1\",\"localDate\":\"2026-12-01\"}', NULL, " +
                    "'{\"status\":\"DONE\",\"count\":8,\"note\":\"\"}', 1)",
            )
            execSQL("INSERT INTO sync_state (id, since, lastSyncedAtMillis, lastError) VALUES (1, 77, NULL, NULL)")
            execSQL("INSERT INTO achievements (id, title, description, unlocked, unlockedAt, sortOrder) VALUES ('a', 't', 'd', 1, 5, 0)")
            close()
        }

        // Runs MIGRATION_2_3, then validates every table against 3.json.
        val db = helper.runMigrationsAndValidate(DB, 3, true, *Migrations.ALL)

        db.query("SELECT mutationId, fieldsJson FROM pending_mutations").use {
            assertTrue(it.moveToFirst())
            assertEquals("m1", it.getString(0)) // the unsent edit survived the update
            assertEquals("{\"status\":\"DONE\",\"count\":8,\"note\":\"\"}", it.getString(1))
        }
        db.query("SELECT title, version FROM habits").use {
            assertTrue(it.moveToFirst())
            assertEquals("Drink water", it.getString(0))
            assertEquals(42L, it.getLong(1))
        }
        db.query("SELECT since FROM sync_state").use {
            assertTrue(it.moveToFirst())
            assertEquals(77L, it.getLong(0)) // no re-download needed after the update
        }
        db.query("SELECT COUNT(*) FROM read_models").use {
            assertTrue(it.moveToFirst())
            assertEquals(0, it.getInt(0))
        }
        db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'achievements'").use {
            assertEquals(0, it.count) // the local badge copies are gone
        }
    }

    private companion object {
        const val DB = "migration-test.db"
    }
}
