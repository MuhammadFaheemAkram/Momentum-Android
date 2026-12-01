package co.bitfuse.momentum.core.worker

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import co.bitfuse.momentum.core.notification.MomentumNotificationService
import co.bitfuse.momentum.core.sync.SyncEngine
import co.bitfuse.momentum.core.sync.SyncWorker
import co.bitfuse.momentum.domain.repository.AchievementRepository
import co.bitfuse.momentum.domain.repository.AnalyticsRepository
import co.bitfuse.momentum.domain.repository.CompletionRepository
import co.bitfuse.momentum.domain.repository.SettingsRepository
import co.bitfuse.momentum.domain.usecase.achievement.EvaluateAchievementRulesUseCase
import co.bitfuse.momentum.domain.usecase.analytics.CalculateConsistencyScoreUseCase
import co.bitfuse.momentum.domain.usecase.habit.ObserveHabitsUseCase
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MomentumWorkerFactory @Inject constructor(
    private val notificationService: MomentumNotificationService,
    private val analyticsRepository: AnalyticsRepository,
    private val settingsRepository: SettingsRepository,
    private val observeHabits: ObserveHabitsUseCase,
    private val completionRepository: CompletionRepository,
    private val achievementRepository: AchievementRepository,
    private val evaluateAchievementRules: EvaluateAchievementRulesUseCase,
    private val calculateConsistencyScore: CalculateConsistencyScoreUseCase,
    // Phase 8A: a Provider, not the engine itself. The engine needs the network
    // stack, and WorkManager creates this factory very early (app start).
    private val syncEngine: javax.inject.Provider<SyncEngine>,
) : WorkerFactory() {
    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? =
        when (workerClassName) {
            HabitReminderWorker::class.java.name -> HabitReminderWorker(
                appContext = appContext,
                params = workerParameters,
                notificationService = notificationService,
                settingsRepository = settingsRepository,
            )

            DailySummaryWorker::class.java.name -> DailySummaryWorker(
                appContext = appContext,
                params = workerParameters,
                notificationService = notificationService,
                analyticsRepository = analyticsRepository,
                settingsRepository = settingsRepository,
            )

            AchievementCheckWorker::class.java.name -> AchievementCheckWorker(
                appContext = appContext,
                params = workerParameters,
                observeHabits = observeHabits,
                completionRepository = completionRepository,
                achievementRepository = achievementRepository,
                evaluateAchievementRules = evaluateAchievementRules,
                calculateConsistencyScore = calculateConsistencyScore,
            )

            SyncWorker::class.java.name -> SyncWorker(
                appContext = appContext,
                params = workerParameters,
                syncEngine = syncEngine.get(),
            )

            else -> null
        }
}
