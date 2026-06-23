package co.bitfuse.momentum.core.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import co.bitfuse.momentum.data.repository.DemoDataSeeder

class FakeCloudSyncWorker(
    appContext: Context,
    params: WorkerParameters,
    private val demoDataSeeder: DemoDataSeeder,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        demoDataSeeder.seedAll()
        return Result.success()
    }
}
