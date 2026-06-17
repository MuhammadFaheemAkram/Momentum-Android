package com.example.momentum.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.momentum.core.common.AppClock
import com.example.momentum.domain.model.Habit
import com.example.momentum.domain.model.HabitCompletion
import com.example.momentum.domain.model.ProductivitySummary
import com.example.momentum.domain.model.Reminder
import com.example.momentum.domain.repository.AnalyticsRepository
import com.example.momentum.domain.repository.CompletionRepository
import com.example.momentum.domain.repository.ReminderRepository
import com.example.momentum.domain.usecase.demo.SeedDemoDataUseCase
import com.example.momentum.domain.usecase.goal.ObserveGoalsUseCase
import com.example.momentum.domain.usecase.habit.CompleteHabitUseCase
import com.example.momentum.domain.usecase.habit.ObserveHabitsUseCase
import com.example.momentum.feature.habits.HabitUiModel
import com.example.momentum.feature.habits.toUiModel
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
    private val seedDemoData: SeedDemoDataUseCase,
    private val clock: AppClock,
) : ViewModel() {
    private val controls = MutableStateFlow(DashboardControls())
    private val dashboardData = combine(
        observeHabits(),
        observeGoals(),
    ) { habits, goals ->
        DashboardData(
            habits = habits,
            activeGoals = goals.count { !it.completed },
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
            isLoading = controls.isSeeding,
            summary = summary.toUiModel(),
            todayHabits = dashboardData.habits.take(5).map { habit ->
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
            weeklyProgress = buildWeeklyProgress(completions),
            errorMessage = controls.errorMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(),
    )

    init {
        viewModelScope.launch {
            runCatching { seedDemoData() }
                .onFailure { throwable ->
                    controls.update {
                        it.copy(
                            isSeeding = false,
                            errorMessage = throwable.message ?: "Unable to load dashboard data.",
                        )
                    }
                }
                .onSuccess {
                    controls.update { it.copy(isSeeding = false, errorMessage = null) }
                }
        }
    }

    fun complete(habitId: String) {
        viewModelScope.launch { completeHabit(habitId) }
    }

    private fun buildWeeklyProgress(completions: List<HabitCompletion>): List<WeeklyProgressUiModel> {
        val today = clock.todayEpochDay()
        return (6 downTo 0).map { offset ->
            val day = today - offset
            val count = completions.count { it.completedDate == day && !it.skipped }
            WeeklyProgressUiModel(
                label = if (offset == 0) "Today" else "$offset days ago",
                detail = "$count completions",
            )
        }
    }
}

private data class DashboardControls(
    val isSeeding: Boolean = true,
    val errorMessage: String? = null,
)

private data class DashboardData(
    val habits: List<Habit>,
    val activeGoals: Int,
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
