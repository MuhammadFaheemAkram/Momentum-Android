package co.bitfuse.momentum.di

import co.bitfuse.momentum.data.auth.DefaultAuthRepository
import co.bitfuse.momentum.data.repository.DefaultAccountSettingsRepository
import co.bitfuse.momentum.data.repository.DefaultNotificationRepository
import co.bitfuse.momentum.data.repository.DefaultSearchRepository
import co.bitfuse.momentum.data.repository.DefaultAchievementRepository
import co.bitfuse.momentum.data.repository.DefaultAnalyticsRepository
import co.bitfuse.momentum.data.repository.DefaultCompletionRepository
import co.bitfuse.momentum.data.repository.DefaultGoalRepository
import co.bitfuse.momentum.data.repository.DefaultHabitRepository
import co.bitfuse.momentum.data.repository.DefaultReminderRepository
import co.bitfuse.momentum.data.repository.DefaultRoutineRepository
import co.bitfuse.momentum.data.repository.DefaultSyncRepository
import co.bitfuse.momentum.data.settings.DefaultSettingsRepository
import co.bitfuse.momentum.domain.repository.AccountSettingsRepository
import co.bitfuse.momentum.domain.repository.AchievementRepository
import co.bitfuse.momentum.domain.repository.NotificationRepository
import co.bitfuse.momentum.domain.repository.SearchRepository
import co.bitfuse.momentum.domain.repository.AnalyticsRepository
import co.bitfuse.momentum.domain.repository.AuthRepository
import co.bitfuse.momentum.domain.repository.CompletionRepository
import co.bitfuse.momentum.domain.repository.GoalRepository
import co.bitfuse.momentum.domain.repository.HabitRepository
import co.bitfuse.momentum.domain.repository.ReminderRepository
import co.bitfuse.momentum.domain.repository.RoutineRepository
import co.bitfuse.momentum.domain.repository.SettingsRepository
import co.bitfuse.momentum.domain.repository.SyncRepository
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
    abstract fun bindAuthRepository(repository: DefaultAuthRepository): AuthRepository

    @Binds
    @Singleton
    abstract fun bindSyncRepository(repository: DefaultSyncRepository): SyncRepository

    @Binds
    @Singleton
    abstract fun bindAccountSettingsRepository(repository: DefaultAccountSettingsRepository): AccountSettingsRepository

    @Binds
    @Singleton
    abstract fun bindNotificationRepository(repository: DefaultNotificationRepository): NotificationRepository

    @Binds
    @Singleton
    abstract fun bindSearchRepository(repository: DefaultSearchRepository): SearchRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(repository: DefaultSettingsRepository): SettingsRepository
}
