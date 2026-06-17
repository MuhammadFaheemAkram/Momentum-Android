package com.example.momentum.di

import com.example.momentum.core.network.FakeHabitApiService
import com.example.momentum.core.network.HabitApiService
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class NetworkModule {
    @Binds
    @Singleton
    abstract fun bindHabitApiService(service: FakeHabitApiService): HabitApiService
}
