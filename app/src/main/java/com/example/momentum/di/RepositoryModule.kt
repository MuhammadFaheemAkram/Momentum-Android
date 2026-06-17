package com.example.momentum.di

import com.example.momentum.data.repository.DefaultAchievementRepository
import com.example.momentum.data.repository.DefaultAnalyticsRepository
import com.example.momentum.data.repository.DefaultCompletionRepository
import com.example.momentum.data.repository.DefaultGoalRepository
import com.example.momentum.data.repository.DefaultHabitRepository
import com.example.momentum.data.repository.DefaultReminderRepository
import com.example.momentum.data.repository.DefaultRoutineRepository
import com.example.momentum.data.settings.DefaultSettingsRepository
import com.example.momentum.domain.repository.AchievementRepository
import com.example.momentum.domain.repository.AnalyticsRepository
import com.example.momentum.domain.repository.CompletionRepository
import com.example.momentum.domain.repository.GoalRepository
import com.example.momentum.domain.repository.HabitRepository
import com.example.momentum.domain.repository.ReminderRepository
import com.example.momentum.domain.repository.RoutineRepository
import com.example.momentum.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindHabitRepository(repository: DefaultHabitRepository): HabitRepository

    @Binds
    @Singleton
    abstract fun bindCompletionRepository(repository: DefaultCompletionRepository): CompletionRepository

    @Binds
    @Singleton
    abstract fun bindRoutineRepository(repository: DefaultRoutineRepository): RoutineRepository

    @Binds
    @Singleton
    abstract fun bindGoalRepository(repository: DefaultGoalRepository): GoalRepository

    @Binds
    @Singleton
    abstract fun bindAchievementRepository(
        repository: DefaultAchievementRepository,
    ): AchievementRepository

    @Binds
    @Singleton
    abstract fun bindAnalyticsRepository(repository: DefaultAnalyticsRepository): AnalyticsRepository

    @Binds
    @Singleton
    abstract fun bindReminderRepository(repository: DefaultReminderRepository): ReminderRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(repository: DefaultSettingsRepository): SettingsRepository
}
