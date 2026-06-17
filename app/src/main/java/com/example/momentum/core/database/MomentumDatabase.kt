package com.example.momentum.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.momentum.core.database.dao.AchievementDao
import com.example.momentum.core.database.dao.GoalDao
import com.example.momentum.core.database.dao.HabitCompletionDao
import com.example.momentum.core.database.dao.HabitDao
import com.example.momentum.core.database.dao.ReminderDao
import com.example.momentum.core.database.dao.RoutineDao
import com.example.momentum.core.database.entity.AchievementEntity
import com.example.momentum.core.database.entity.GoalEntity
import com.example.momentum.core.database.entity.HabitCompletionEntity
import com.example.momentum.core.database.entity.HabitEntity
import com.example.momentum.core.database.entity.ReminderEntity
import com.example.momentum.core.database.entity.RoutineEntity
import com.example.momentum.core.database.entity.RoutineItemEntity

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
