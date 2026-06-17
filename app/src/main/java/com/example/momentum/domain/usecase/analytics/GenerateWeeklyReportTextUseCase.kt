package com.example.momentum.domain.usecase.analytics

import com.example.momentum.domain.model.AnalyticsReport
import javax.inject.Inject

class GenerateWeeklyReportTextUseCase @Inject constructor() {
    operator fun invoke(report: AnalyticsReport): String {
        val bestDay = report.weeklyProgress.maxByOrNull { it.completionRate }
        val bestDayText = bestDay?.let { "${it.label} at ${(it.completionRate * 100).toInt()}%" }
            ?: "No tracked day yet"
        val bestHabit = report.mostSuccessfulHabitTitle ?: "No habit data yet"
        return "Best day: $bestDayText. Most successful habit: $bestHabit."
    }
}
