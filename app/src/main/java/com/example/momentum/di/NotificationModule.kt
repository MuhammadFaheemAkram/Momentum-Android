package com.example.momentum.di

import com.example.momentum.core.notification.AndroidMomentumNotificationService
import com.example.momentum.core.notification.MomentumNotificationService
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class NotificationModule {
    @Binds
    @Singleton
    abstract fun bindMomentumNotificationService(
        service: AndroidMomentumNotificationService,
    ): MomentumNotificationService
}
