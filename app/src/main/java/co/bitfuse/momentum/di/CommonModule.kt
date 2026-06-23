package co.bitfuse.momentum.di

import co.bitfuse.momentum.core.common.AppClock
import co.bitfuse.momentum.core.common.IoDispatcher
import co.bitfuse.momentum.core.common.SystemAppClock
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

@Module
@InstallIn(SingletonComponent::class)
abstract class CommonBindingModule {
    @Binds
    abstract fun bindAppClock(clock: SystemAppClock): AppClock
}

@Module
@InstallIn(SingletonComponent::class)
object DispatchersModule {
    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO
}
