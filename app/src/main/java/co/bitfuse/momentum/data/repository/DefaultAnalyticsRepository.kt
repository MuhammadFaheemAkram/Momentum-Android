package co.bitfuse.momentum.data.repository

import co.bitfuse.momentum.core.network.dto.AchievementDto
import co.bitfuse.momentum.core.network.dto.AnalyticsDto
import co.bitfuse.momentum.core.network.dto.DashboardDto
import co.bitfuse.momentum.core.network.dto.DayProgressDto
import co.bitfuse.momentum.core.readmodel.ReadModelKeys
import co.bitfuse.momentum.core.readmodel.ReadModelStore
import co.bitfuse.momentum.domain.model.AnalyticsReport
import co.bitfuse.momentum.domain.model.ProductivitySummary
import co.bitfuse.momentum.domain.model.WeeklyProgress
import co.bitfuse.momentum.domain.repository.AnalyticsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject

/**
 * Phase 8B: the dashboard and analytics are the SERVER's (GET /dashboard,
 * GET /analytics), cached in Room. 8A computed them on the phone with v1's
 * rules (two different "consistency" formulas, every habit due every day);
 * the API has ONE definition of each number (backend Phase 6), and Android
 * and iOS now both show it.
 */
class DefaultAnalyticsRepository @Inject constructor(
    private val readModels: ReadModelStore,
) : AnalyticsRepository {

    override fun observeProductivitySummary(): Flow<ProductivitySummary> =
        readModels.observe(ReadModelKeys.DASHBOARD, DashboardDto.serializer()).map { dashboard ->
            if (dashboard == null) {
                ProductivitySummary(0f, 0, 0, 0f, isAvailable = false)
            } else {
                ProductivitySummary(
                    todayCompletionRate = (dashboard.today.rate ?: 0.0).toFloat(),
                    activeHabits = dashboard.activeHabits,
                    currentStreak = dashboard.bestCurrentStreak?.length ?: 0,
                    consistencyScore = (dashboard.consistency ?: 0).toFloat(),
                    todayDue = dashboard.today.due,
                    todayDone = dashboard.today.done,
                    last7Days = dashboard.last7Days.map { it.toWeeklyProgress(dashboard.date) },
                )
            }
        }

    override fun observeAnalyticsReport(): Flow<AnalyticsReport> =
        combine(
            readModels.observe(ReadModelKeys.ANALYTICS, AnalyticsDto.serializer()),
            readModels.observe(ReadModelKeys.ACHIEVEMENTS, ListSerializer(AchievementDto.serializer())),
        ) { analytics, achievements ->
            val last7 = analytics?.last7Days.orEmpty()
            val due = last7.sumOf { it.due }
            AnalyticsReport(
                completionRate = if (due == 0) 0f else last7.sumOf { it.done }.toFloat() / due,
                consistencyScore = (analytics?.consistency ?: 0).toFloat(),
                currentStreak = analytics?.bestCurrentStreak?.length ?: 0,
                monthlyCompletions = analytics?.last30DaysCompletions ?: 0,
                mostSuccessfulHabitTitle = analytics?.mostConsistentHabit?.title,
                weeklyProgress = last7.map { it.toWeeklyProgress(analytics?.asOf) },
                unlockedAchievements = achievements.orEmpty().count { it.unlocked },
                totalAchievements = achievements.orEmpty().size,
            )
        }

    private fun DayProgressDto.toWeeklyProgress(today: String?): WeeklyProgress {
        val day = LocalDate.parse(date)
        return WeeklyProgress(
            label = if (date == today) "Today" else day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
            completionCount = done,
            scheduledCount = due,
            completionRate = (rate ?: 0.0).toFloat(),
        )
    }
}
