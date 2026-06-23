package co.bitfuse.momentum.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import co.bitfuse.momentum.core.database.dao.AchievementDao
import co.bitfuse.momentum.core.database.dao.GoalDao
import co.bitfuse.momentum.core.database.dao.HabitCompletionDao
import co.bitfuse.momentum.core.database.dao.HabitDao
import co.bitfuse.momentum.core.database.dao.ReminderDao
import co.bitfuse.momentum.core.database.dao.RoutineDao
import co.bitfuse.momentum.core.database.entity.AchievementEntity
import co.bitfuse.momentum.core.database.entity.GoalEntity
import co.bitfuse.momentum.core.database.entity.HabitCompletionEntity
import co.bitfuse.momentum.core.database.entity.HabitEntity
import co.bitfuse.momentum.core.database.entity.ReminderEntity
import co.bitfuse.momentum.core.database.entity.RoutineEntity
import co.bitfuse.momentum.core.database.entity.RoutineItemEntity

@Database(
    entities = [
        HabitEntity::class,
        HabitCompletionEntity::class,
        RoutineEntity::class,
        RoutineItemEntity::class,
        GoalEntity::class,
        AchievementEntity::class,
        ReminderEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class MomentumDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun habitCompletionDao(): HabitCompletionDao
    abstract fun routineDao(): RoutineDao
    abstract fun goalDao(): GoalDao
    abstract fun achievementDao(): AchievementDao
    abstract fun reminderDao(): ReminderDao
}
