package co.bitfuse.momentum.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.bitfuse.momentum.core.common.AppClock
import co.bitfuse.momentum.domain.model.Habit
import co.bitfuse.momentum.domain.model.HabitCompletion
import co.bitfuse.momentum.domain.model.ProductivitySummary
import co.bitfuse.momentum.domain.model.Reminder
import co.bitfuse.momentum.domain.repository.AnalyticsRepository
import co.bitfuse.momentum.domain.repository.CompletionRepository
import co.bitfuse.momentum.domain.repository.ReminderRepository
import co.bitfuse.momentum.domain.usecase.sync.RequestSyncUseCase
import co.bitfuse.momentum.domain.usecase.goal.ObserveGoalsUseCase
import co.bitfuse.momentum.domain.usecase.habit.CompleteHabitUseCase
import co.bitfuse.momentum.domain.usecase.habit.ObserveHabitsUseCase
import co.bitfuse.momentum.feature.habits.HabitUiModel
import co.bitfuse.momentum.feature.habits.toUiModel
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

data class DashboardUiState(
    val isLoading: Boolean = true,
    val summary: ProductivitySummaryUiModel = ProductivitySummaryUiModel(),
    val todayHabits: List<DashboardHabitUiModel> = emptyList(),
    val activeGoals: Int = 0,
    val upcomingReminders: List<ReminderUiModel> = emptyList(),
    val weeklyProgress: List<WeeklyProgressUiModel> = emptyList(),
    /** Phase 8B: "2 of 3 due habits done" from the server's dashboard. */
    val todayText: String = "",
    val sync: SyncStatus? = null,
    val errorMessage: String? = null,
)

data class ProductivitySummaryUiModel(
    val todayCompletionRate: Float = 0f,
    val activeHabits: Int = 0,
    val currentStreak: Int = 0,
    val consistencyScore: Float = 0f,
)

data class DashboardHabitUiModel(
    val habit: HabitUiModel,
    val completedToday: Boolean,
)

data class ReminderUiModel(
    val title: String,
    val time: String,
)

data class WeeklyProgressUiModel(
    val label: String,
    val detail: String,
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    observeHabits: ObserveHabitsUseCase,
    observeGoals: ObserveGoalsUseCase,
    analyticsRepository: AnalyticsRepository,
    completionRepository: CompletionRepository,
    reminderRepository: ReminderRepository,
    private val completeHabit: CompleteHabitUseCase,
    private val requestSync: RequestSyncUseCase,
    observeSyncStatus: ObserveSyncStatusUseCase,
    private val clock: AppClock,
) : ViewModel() {
    private val controls = MutableStateFlow(DashboardControls())
    private val dashboardData = combine(
        observeHabits(),
        observeGoals(),
        observeSyncStatus(),
    ) { habits, goals, sync ->
        DashboardData(
            habits = habits,
            activeGoals = goals.count { !it.completed },
            sync = sync,
        )
    }

    val uiState = combine(
        dashboardData,
        analyticsRepository.observeProductivitySummary(),
        completionRepository.observeCompletions(),
        reminderRepository.observeReminders(enabledOnly = true),
        controls,
    ) { dashboardData, summary, completions, reminders, controls ->
        val today = clock.todayEpochDay()
        val completedToday = completions
            .filter { it.completedDate == today && !it.skipped }
            .map(HabitCompletion::habitId)
            .toSet()
        DashboardUiState(
            isLoading = controls.isStarting,
            summary = summary.toUiModel(),
            // Phase 8B: only habits DUE today (by schedule, the server's verdict):
            // v1 listed the first 5 habits, due or not.
            todayHabits = dashboardData.habits.filter { it.dueToday }.take(5).map { habit ->
                DashboardHabitUiModel(
                    habit = habit.toUiModel(),
                    completedToday = completedToday.contains(habit.id),
                )
            },
            activeGoals = dashboardData.activeGoals,
            upcomingReminders = reminders
                .filter(Reminder::enabled)
                .sortedWith(compareBy({ it.hour }, { it.minute }))
                .take(3)
                .map { it.toUiModel() },
            // Phase 8B: the server's last 7 days (due vs done per day), not a local count.
            weeklyProgress = summary.last7Days.map { day ->
                WeeklyProgressUiModel(
                    label = day.label,
                    detail = if (day.scheduledCount == 0) "Nothing due" else "${day.completionCount} of ${day.scheduledCount} done",
                )
            },
            todayText = if (summary.isAvailable) "${summary.todayDone} of ${summary.todayDue} due habits done" else "",
            sync = dashboardData.sync,
            errorMessage = controls.errorMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(),
    )

    init {
        viewModelScope.launch {
            runCatching { requestSync() } // Phase 8A: the screen shows Room at once; a sync refreshes it
                .onFailure { throwable ->
                    controls.update {
                        it.copy(
                            isStarting = false,
                            errorMessage = throwable.message ?: "Unable to load dashboard data.",
                        )
                    }
                }
                .onSuccess {
                    controls.update { it.copy(isStarting = false, errorMessage = null) }
                }
        }
    }

    fun complete(habitId: String) {
        viewModelScope.launch { completeHabit(habitId) }
    }
}

private data class DashboardControls(
    val isStarting: Boolean = true,
    val errorMessage: String? = null,
)

private data class DashboardData(
    val habits: List<Habit>,
    val activeGoals: Int,
    val sync: SyncStatus,
)

private fun ProductivitySummary.toUiModel(): ProductivitySummaryUiModel =
    ProductivitySummaryUiModel(
        todayCompletionRate = todayCompletionRate,
        activeHabits = activeHabits,
        currentStreak = currentStreak,
        consistencyScore = consistencyScore,
    )

private fun Reminder.toUiModel(): ReminderUiModel =
    ReminderUiModel(
        title = title,
        time = "%02d:%02d".format(hour, minute),
    )
