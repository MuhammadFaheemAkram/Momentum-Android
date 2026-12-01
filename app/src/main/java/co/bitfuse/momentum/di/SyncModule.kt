package co.bitfuse.momentum.di

import co.bitfuse.momentum.core.readmodel.DefaultReadModelRefresher
import co.bitfuse.momentum.core.readmodel.ReadModelRefresher
import co.bitfuse.momentum.core.sync.RoomSyncStore
import co.bitfuse.momentum.core.sync.SyncScheduler
import co.bitfuse.momentum.core.sync.SyncStore
import co.bitfuse.momentum.core.sync.WorkManagerSyncScheduler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Phase 8A: the sync engine's parts (core/sync/). */
@Module
@InstallIn(SingletonComponent::class)
abstract class SyncModule {
    @Binds
    @Singleton
    abstract fun bindSyncStore(store: RoomSyncStore): SyncStore

    @Binds
    @Singleton
    abstract fun bindReadModelRefresher(refresher: DefaultReadModelRefresher): ReadModelRefresher

    @Binds
    @Singleton
    abstract fun bindSyncScheduler(scheduler: WorkManagerSyncScheduler): SyncScheduler
}
