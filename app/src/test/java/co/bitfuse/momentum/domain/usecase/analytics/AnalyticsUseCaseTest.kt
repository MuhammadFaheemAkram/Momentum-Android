package co.bitfuse.momentum.domain.usecase.analytics

import co.bitfuse.momentum.domain.model.AnalyticsReport
import co.bitfuse.momentum.domain.model.WeeklyProgress
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Phase 8B: the consistency score and the weekly numbers are the SERVER's now
 * (ApiContractTest / ReadModelMappingTest). What's still computed on the phone
 * is the sentence built from them.
 */
class AnalyticsUseCaseTest {
    @Test
    fun reportTextNamesBestDayAndHabit() {
        val text = GenerateWeeklyReportTextUseCase()(
            AnalyticsReport(
                completionRate = 1f,
                consistencyScore = 90f,
                currentStreak = 1,
                monthlyCompletions = 1,
                mostSuccessfulHabitTitle = "Read",
                weeklyProgress = listOf(
                    WeeklyProgress("Mon", completionCount = 1, scheduledCount = 2, completionRate = 0.5f),
                    WeeklyProgress("Today", completionCount = 2, scheduledCount = 2, completionRate = 1f),
                ),
                unlockedAchievements = 1,
                totalAchievements = 5,
            ),
        )

        assertEquals("Best day: Today at 100%. Most successful habit: Read.", text)
    }

    @Test
    fun anEmptyReportSaysSo() {
        val text = GenerateWeeklyReportTextUseCase()(AnalyticsReport(0f, 0f, 0, 0, null, emptyList(), 0, 0))
        assertEquals("Best day: No tracked day yet. Most successful habit: No habit data yet.", text)
    }
}
