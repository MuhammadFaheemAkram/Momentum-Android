package com.example.momentum.di

import com.example.momentum.core.worker.ReminderScheduler
import com.example.momentum.core.worker.WorkManagerReminderScheduler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class WorkerModule {
    @Binds
    @Singleton
    abstract fun bindReminderScheduler(scheduler: WorkManagerReminderScheduler): ReminderScheduler
}
