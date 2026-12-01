package co.bitfuse.momentum.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import co.bitfuse.momentum.core.database.dao.GoalDao
import co.bitfuse.momentum.core.database.dao.HabitDao
import co.bitfuse.momentum.core.database.dao.ReadModelDao
import co.bitfuse.momentum.core.database.dao.RoutineDao
import co.bitfuse.momentum.core.database.dao.SyncDao
import co.bitfuse.momentum.core.database.entity.AccountSettingsEntity
import co.bitfuse.momentum.core.database.entity.GoalEntity
import co.bitfuse.momentum.core.database.entity.GoalProgressEntity
import co.bitfuse.momentum.core.database.entity.HabitEntity
import co.bitfuse.momentum.core.database.entity.HabitEntryEntity
import co.bitfuse.momentum.core.database.entity.PendingMutationEntity
import co.bitfuse.momentum.core.database.entity.ReadModelEntity
import co.bitfuse.momentum.core.database.entity.RoutineCheckEntity
import co.bitfuse.momentum.core.database.entity.RoutineEntity
import co.bitfuse.momentum.core.database.entity.RoutineItemEntity
import co.bitfuse.momentum.core.database.entity.SyncStateEntity

/**
 * Version 2 (Phase 8A): the synced tables of the Momentum API + the outbox
 * and the sync cursor. See core/database/entity/HabitEntity.kt for what
 * changed from v1 and why.
 *
 * Version 3 (Phase 8B): + read_models (the server's computed answers, cached);
 * - achievements (badges are the server's now). A REAL migration this time
 * (core/database/Migrations.kt): v2 holds the outbox, edits that exist
 * nowhere else, so dropping the database is no longer an option.
 */
@Database(
    entities = [
        HabitEntity::class,
        HabitEntryEntity::class,
        RoutineEntity::class,
        RoutineItemEntity::class,
        RoutineCheckEntity::class,
        GoalEntity::class,
        GoalProgressEntity::class,
        AccountSettingsEntity::class,
        PendingMutationEntity::class,
        SyncStateEntity::class,
        ReadModelEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
abstract class MomentumDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun routineDao(): RoutineDao
    abstract fun goalDao(): GoalDao
    abstract fun readModelDao(): ReadModelDao
    abstract fun syncDao(): SyncDao
}
