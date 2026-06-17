package com.example.momentum.feature.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.momentum.domain.model.AnalyticsReport
import com.example.momentum.domain.model.WeeklyProgress
import com.example.momentum.domain.usecase.analytics.GenerateWeeklyReportTextUseCase
import com.example.momentum.domain.usecase.analytics.ObserveAnalyticsUseCase
import com.example.momentum.domain.usecase.demo.SeedDemoDataUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AnalyticsUiState(
    val isLoading: Boolean = true,
    val report: AnalyticsReportUiModel = AnalyticsReportUiModel(),
    val errorMessage: String? = null,
)

data class AnalyticsReportUiModel(
    val completionRate: Float = 0f,
    val consistencyScore: Float = 0f,
    val currentStreak: Int = 0,
    val monthlyCompletions: Int = 0,
    val mostSuccessfulHabitTitle: String = "No habit data yet",
    val weeklyProgress: List<WeeklyProgressUiModel> = emptyList(),
    val weeklyReportText: String = "No weekly report yet.",
    val achievementsText: String = "0/0 unlocked",
)

data class WeeklyProgressUiModel(
    val label: String,
    val completionCount: Int,
    val scheduledCount: Int,
    val completionRate: Float,
)

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    observeAnalytics: ObserveAnalyticsUseCase,
    private val generateWeeklyReportText: GenerateWeeklyReportTextUseCase,
    private val seedDemoData: SeedDemoDataUseCase,
) : ViewModel() {
    private val controls = MutableStateFlow(AnalyticsControls())

    val uiState = combine(
        observeAnalytics(),
        controls,
    ) { report, controls ->
        AnalyticsUiState(
            isLoading = controls.isSeeding,
            report = report.toUiModel(generateWeeklyReportText(report)),
            errorMessage = controls.errorMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AnalyticsUiState(),
    )

    init {
        viewModelScope.launch {
            runCatching { seedDemoData() }
                .onFailure { throwable ->
                    controls.update {
                        it.copy(
                            isSeeding = false,
                            errorMessage = throwable.message ?: "Unable to load analytics.",
                        )
                    }
                }
                .onSuccess {
                    controls.update { it.copy(isSeeding = false, errorMessage = null) }
                }
        }
    }
}

private data class AnalyticsControls(
    val isSeeding: Boolean = true,
    val errorMessage: String? = null,
)

private fun AnalyticsReport.toUiModel(reportText: String): AnalyticsReportUiModel =
    AnalyticsReportUiModel(
        completionRate = completionRate,
        consistencyScore = consistencyScore,
        currentStreak = currentStreak,
        monthlyCompletions = monthlyCompletions,
        mostSuccessfulHabitTitle = mostSuccessfulHabitTitle ?: "No habit data yet",
        weeklyProgress = weeklyProgress.map { it.toUiModel() },
        weeklyReportText = reportText,
        achievementsText = "$unlockedAchievements/$totalAchievements unlocked",
    )

private fun WeeklyProgress.toUiModel(): WeeklyProgressUiModel =
    WeeklyProgressUiModel(
        label = label,
        completionCount = completionCount,
        scheduledCount = scheduledCount,
        completionRate = completionRate,
    )
