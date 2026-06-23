package co.bitfuse.momentum

import android.app.Application
import androidx.work.Configuration
import co.bitfuse.momentum.core.notification.MomentumNotificationService
import co.bitfuse.momentum.core.worker.MomentumWorkerFactory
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
