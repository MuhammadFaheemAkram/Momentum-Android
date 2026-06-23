package co.bitfuse.momentum.di

import co.bitfuse.momentum.core.worker.ReminderScheduler
import co.bitfuse.momentum.core.worker.WorkManagerReminderScheduler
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
