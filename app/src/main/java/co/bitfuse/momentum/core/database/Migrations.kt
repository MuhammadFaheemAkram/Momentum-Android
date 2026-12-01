package co.bitfuse.momentum.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Room migrations (Phase 8B).
 *
 * v1 -> v2 (8A) was destructive: v1 only held fake demo data. From v2 on,
 * the database holds the OUTBOX: edits the user made offline that exist
 * NOWHERE else. Dropping the database on an app update would silently lose
 * them, so every schema change from here on is a real migration, tested in
 * MigrationTest (androidTest) against the exported schemas in app/schemas/.
 */
object Migrations {
    /**
     * v2 -> v3: + read_models (the server's computed answers, cached);
     * - achievements (8A's local badge copies; the badges are the server's now).
     * The CREATE TABLE is copied from app/schemas/.../3.json: Room checks
     * the result against that schema when the app opens the database.
     */
    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `read_models` (`key` TEXT NOT NULL, `etag` TEXT, " +
                    "`json` TEXT NOT NULL, `fetchedAtMillis` INTEGER NOT NULL, PRIMARY KEY(`key`))",
            )
            db.execSQL("DROP TABLE IF EXISTS `achievements`")
        }
    }

    val ALL = arrayOf(MIGRATION_2_3)
}
