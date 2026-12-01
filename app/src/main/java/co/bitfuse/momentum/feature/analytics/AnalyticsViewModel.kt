package co.bitfuse.momentum.feature.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.bitfuse.momentum.domain.model.AnalyticsReport
import co.bitfuse.momentum.domain.model.WeeklyProgress
import co.bitfuse.momentum.domain.usecase.analytics.GenerateWeeklyReportTextUseCase
import co.bitfuse.momentum.domain.usecase.analytics.ObserveAnalyticsUseCase
import co.bitfuse.momentum.domain.usecase.sync.RequestSyncUseCase
import co.bitfuse.momentum.domain.repository.SyncStatus
import co.bitfuse.momentum.domain.usecase.sync.ObserveSyncStatusUseCase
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
    val sync: SyncStatus? = null,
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
    private val requestSync: RequestSyncUseCase,
    observeSyncStatus: ObserveSyncStatusUseCase,
) : ViewModel() {
    private val controls = MutableStateFlow(AnalyticsControls())

    val uiState = combine(
        observeAnalytics(),
        observeSyncStatus(),
        controls,
    ) { report, sync, controls ->
        AnalyticsUiState(
            isLoading = controls.isStarting,
            report = report.toUiModel(generateWeeklyReportText(report)),
            sync = sync,
            errorMessage = controls.errorMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AnalyticsUiState(),
    )

    init {
        viewModelScope.launch {
            runCatching { requestSync() } // Phase 8A: the screen shows Room at once; a sync refreshes it
                .onFailure { throwable ->
                    controls.update {
                        it.copy(
                            isStarting = false,
                            errorMessage = throwable.message ?: "Unable to load analytics.",
                        )
                    }
                }
                .onSuccess {
                    controls.update { it.copy(isStarting = false, errorMessage = null) }
                }
        }
    }
}

private data class AnalyticsControls(
    val isStarting: Boolean = true,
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
