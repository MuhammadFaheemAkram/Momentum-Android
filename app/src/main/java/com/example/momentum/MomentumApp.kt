package com.example.momentum

import android.app.Application
import androidx.work.Configuration
import com.example.momentum.core.notification.MomentumNotificationService
import com.example.momentum.core.worker.MomentumWorkerFactory
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class MomentumApp : Application(), Configuration.Provider {
    @Inject lateinit var notificationService: MomentumNotificationService
    @Inject lateinit var workerFactory: MomentumWorkerFactory

    override fun onCreate() {
        super.onCreate()
        notificationService.createNotificationChannels()
    }

    override fun getWorkManagerConfiguration(): Configuration =
        Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}
