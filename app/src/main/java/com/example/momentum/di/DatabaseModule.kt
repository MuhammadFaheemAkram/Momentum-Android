package com.example.momentum.di

import android.content.Context
import androidx.room.Room
import com.example.momentum.core.database.MomentumDatabase
import com.example.momentum.core.database.dao.AchievementDao
import com.example.momentum.core.database.dao.GoalDao
import com.example.momentum.core.database.dao.HabitCompletionDao
import com.example.momentum.core.database.dao.HabitDao
import com.example.momentum.core.database.dao.ReminderDao
import com.example.momentum.core.database.dao.RoutineDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideMomentumDatabase(
        @ApplicationContext context: Context,
    ): MomentumDatabase =
        Room.databaseBuilder(
            context,
            MomentumDatabase::class.java,
            "momentum.db",
        ).build()

    @Provides
    fun provideHabitDao(database: MomentumDatabase): HabitDao = database.habitDao()

    @Provides
    fun provideHabitCompletionDao(database: MomentumDatabase): HabitCompletionDao =
        database.habitCompletionDao()

    @Provides
    fun provideRoutineDao(database: MomentumDatabase): RoutineDao = database.routineDao()

    @Provides
    fun provideGoalDao(database: MomentumDatabase): GoalDao = database.goalDao()

    @Provides
    fun provideAchievementDao(database: MomentumDatabase): AchievementDao = database.achievementDao()

    @Provides
    fun provideReminderDao(database: MomentumDatabase): ReminderDao = database.reminderDao()
}
