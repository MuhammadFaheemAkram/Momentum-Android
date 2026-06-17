package com.example.momentum.core.worker

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import com.example.momentum.core.notification.MomentumNotificationService
import com.example.momentum.data.repository.DemoDataSeeder
import com.example.momentum.domain.repository.AchievementRepository
import com.example.momentum.domain.repository.AnalyticsRepository
import com.example.momentum.domain.repository.CompletionRepository
import com.example.momentum.domain.repository.SettingsRepository
import com.example.momentum.domain.usecase.achievement.EvaluateAchievementRulesUseCase
import com.example.momentum.domain.usecase.analytics.CalculateConsistencyScoreUseCase
import com.example.momentum.domain.usecase.habit.ObserveHabitsUseCase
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
    private val demoDataSeeder: DemoDataSeeder,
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

            FakeCloudSyncWorker::class.java.name -> FakeCloudSyncWorker(
                appContext = appContext,
                params = workerParameters,
                demoDataSeeder = demoDataSeeder,
            )

            else -> null
        }
}
