package co.bitfuse.momentum.di

import android.content.Context
import androidx.room.Room
import co.bitfuse.momentum.core.database.MomentumDatabase
import co.bitfuse.momentum.core.database.Migrations
import co.bitfuse.momentum.core.database.dao.GoalDao
import co.bitfuse.momentum.core.database.dao.HabitDao
import co.bitfuse.momentum.core.database.dao.ReadModelDao
import co.bitfuse.momentum.core.database.dao.RoutineDao
import co.bitfuse.momentum.core.database.dao.SyncDao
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
        )
            // Phase 8A: v1 -> v2 drops and recreates the tables. v1 only ever
            // held the fake API's demo data; the real data now lives on the
            // server and is downloaded at login. (Once real users have v2 data,
            // every later change needs a real Migration: the outbox may hold
            // edits that exist nowhere else.)
            .fallbackToDestructiveMigrationFrom(dropAllTables = true, 1)
            // Phase 8B: v2 -> v3 keeps every row, the outbox above all (core/database/Migrations.kt).
            .addMigrations(*Migrations.ALL)
            .build()

    @Provides
    fun provideHabitDao(database: MomentumDatabase): HabitDao = database.habitDao()

    @Provides
    fun provideRoutineDao(database: MomentumDatabase): RoutineDao = database.routineDao()

    @Provides
    fun provideGoalDao(database: MomentumDatabase): GoalDao = database.goalDao()

    @Provides
    fun provideReadModelDao(database: MomentumDatabase): ReadModelDao = database.readModelDao()

    @Provides
    fun provideSyncDao(database: MomentumDatabase): SyncDao = database.syncDao()
}
