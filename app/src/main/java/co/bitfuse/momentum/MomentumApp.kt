package co.bitfuse.momentum

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import co.bitfuse.momentum.core.auth.SessionState
import co.bitfuse.momentum.core.auth.TokenStore
import co.bitfuse.momentum.core.sync.SyncScheduler
import androidx.work.Configuration
import co.bitfuse.momentum.core.notification.MomentumNotificationService
import co.bitfuse.momentum.core.worker.MomentumWorkerFactory
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class MomentumApp : Application(), Configuration.Provider {
    @Inject lateinit var notificationService: MomentumNotificationService
    @Inject lateinit var workerFactory: MomentumWorkerFactory
    @Inject lateinit var syncScheduler: SyncScheduler
    @Inject lateinit var tokenStore: TokenStore

    override fun onCreate() {
        super.onCreate()
        notificationService.createNotificationChannels()
        // Phase 8B: sync whenever the app comes to the FOREGROUND (the phone is
        // picked up). Measured live: another device's check-in otherwise waited
        // for the next trigger, up to the 15-minute periodic sync.
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) {
                    if (tokenStore.session.value is SessionState.LoggedIn) syncScheduler.requestSync()
                }
            },
        )
    }

    override fun getWorkManagerConfiguration(): Configuration =
        Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}
