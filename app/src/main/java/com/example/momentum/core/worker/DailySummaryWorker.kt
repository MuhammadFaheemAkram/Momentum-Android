package com.example.momentum.core.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.momentum.core.notification.MomentumNotificationService
import com.example.momentum.domain.repository.AnalyticsRepository
import com.example.momentum.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first

class DailySummaryWorker(
    appContext: Context,
    params: WorkerParameters,
    private val notificationService: MomentumNotificationService,
    private val analyticsRepository: AnalyticsRepository,
    private val settingsRepository: SettingsRepository,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val settings = settingsRepository.observeSettings().first()
        if (!settings.notificationsEnabled) return Result.success()

        val summary = analyticsRepository.observeProductivitySummary().first()
        notificationService.showDailySummary(
            notificationId = DAILY_SUMMARY_NOTIFICATION_ID,
            completionRate = summary.todayCompletionRate,
            activeHabits = summary.activeHabits,
            currentStreak = summary.currentStreak,
        )
        return Result.success()
    }

    companion object {
        private const val DAILY_SUMMARY_NOTIFICATION_ID = 10_001
    }
}
