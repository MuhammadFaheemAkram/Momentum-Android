package co.bitfuse.momentum.feature.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.bitfuse.momentum.domain.model.Goal
import co.bitfuse.momentum.domain.model.GoalPeriod
import co.bitfuse.momentum.domain.usecase.sync.RequestSyncUseCase
import co.bitfuse.momentum.domain.usecase.goal.CreateGoalUseCase
import co.bitfuse.momentum.domain.usecase.goal.DeleteGoalUseCase
import co.bitfuse.momentum.domain.usecase.goal.GoalFormInput
import co.bitfuse.momentum.domain.usecase.goal.ObserveGoalsUseCase
import co.bitfuse.momentum.domain.usecase.goal.UpdateGoalProgressUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GoalsUiState(
    val isLoading: Boolean = true,
    val goals: List<GoalUiModel> = emptyList(),
    val form: GoalFormUiState = GoalFormUiState(),
    val errorMessage: String? = null,
) {
    val completedGoals: Int
        get() = goals.count { it.completed }

    val dailyGoals: List<GoalUiModel>
        get() = goals.filter { it.period == GoalPeriod.DAILY }

    val weeklyGoals: List<GoalUiModel>
        get() = goals.filter { it.period == GoalPeriod.WEEKLY }
}

data class GoalUiModel(
    val id: String,
    val title: String,
    val description: String,
    val period: GoalPeriod,
    val periodLabel: String,
    val targetCount: Int,
    val currentCount: Int,
    val progress: Float,
    val completed: Boolean,
    val dueDateEpochDay: Long?,
    val status: String,
    /** Phase 8B: false = the server counts it from check-ins: no +/- buttons. */
    val isManual: Boolean = true,
)

data class GoalFormUiState(
    val expanded: Boolean = false,
    val title: String = "",
    val description: String = "",
    val period: GoalPeriod = GoalPeriod.WEEKLY,
    val targetCount: String = "10",
    val titleError: String? = null,
    val targetCountError: String? = null,
    val isSaving: Boolean = false,
)

@HiltViewModel
class GoalsViewModel @Inject constructor(
    observeGoals: ObserveGoalsUseCase,
    private val createGoal: CreateGoalUseCase,
    private val updateGoalProgress: UpdateGoalProgressUseCase,
    private val deleteGoal: DeleteGoalUseCase,
    private val requestSync: RequestSyncUseCase,
) : ViewModel() {
    private val controls = MutableStateFlow(GoalsControls())

    val uiState = combine(
        observeGoals(),
        controls,
    ) { goals, controls ->
        GoalsUiState(
            isLoading = controls.isStarting,
            goals = goals.map { it.toUiModel() },
            form = controls.form,
            errorMessage = controls.errorMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GoalsUiState(),
    )

    init {
        viewModelScope.launch {
            runCatching { requestSync() } // Phase 8A: the screen shows Room at once; a sync refreshes it
                .onFailure { throwable ->
                    controls.update {
                        it.copy(
                            isStarting = false,
                            errorMessage = throwable.message ?: "Unable to load goals.",
                        )
                    }
                }
                .onSuccess {
                    controls.update { it.copy(isStarting = false, errorMessage = null) }
                }
        }
    }

    fun setFormExpanded(expanded: Boolean) {
        controls.update { it.copy(form = it.form.copy(expanded = expanded)) }
    }

    fun updateTitle(value: String) {
        controls.update {
            it.copy(form = it.form.copy(title = value, titleError = null))
        }
    }

    fun updateDescription(value: String) {
        controls.update { it.copy(form = it.form.copy(description = value)) }
    }

    fun selectPeriod(period: GoalPeriod) {
        controls.update { it.copy(form = it.form.copy(period = period)) }
    }

    fun updateTargetCount(value: String) {
        controls.update {
            it.copy(form = it.form.copy(targetCount = value.filter(Char::isDigit), targetCountError = null))
        }
    }

    fun saveGoal() {
        val form = controls.value.form
        val input = form.toInput()
        val validation = createGoal.validate(input)
        if (!validation.isValid) {
            controls.update {
                it.copy(
                    form = it.form.copy(
                        titleError = validation.titleError,
                        targetCountError = validation.targetCountError,
                    ),
                )
            }
            return
        }

        viewModelScope.launch {
            controls.update { it.copy(form = it.form.copy(isSaving = true)) }
            createGoal(input)
                .onSuccess {
                    controls.update { state ->
                        state.copy(form = GoalFormUiState(expanded = false), errorMessage = null)
                    }
                }
                .onFailure { throwable ->
                    controls.update { state ->
                        state.copy(
                            form = state.form.copy(isSaving = false),
                            errorMessage = throwable.message ?: "Unable to save goal.",
                        )
                    }
                }
        }
    }

    fun increment(goalId: String) {
        val goal = uiState.value.goals.firstOrNull { it.id == goalId } ?: return
        viewModelScope.launch {
            updateGoalProgress(goal.id, goal.currentCount + 1, goal.targetCount)
        }
    }

    fun decrement(goalId: String) {
        val goal = uiState.value.goals.firstOrNull { it.id == goalId } ?: return
        viewModelScope.launch {
            updateGoalProgress(goal.id, goal.currentCount - 1, goal.targetCount)
        }
    }

    fun delete(goalId: String) {
        viewModelScope.launch { deleteGoal(goalId) }
    }
}

private data class GoalsControls(
    val isStarting: Boolean = true,
    val form: GoalFormUiState = GoalFormUiState(),
    val errorMessage: String? = null,
)

private fun GoalFormUiState.toInput(): GoalFormInput =
    GoalFormInput(
        title = title,
        description = description,
        period = period,
        targetCount = targetCount.toIntOrNull() ?: 0,
    )

private fun Goal.toUiModel(): GoalUiModel {
    val progress = if (targetCount == 0) 0f else currentCount.toFloat() / targetCount.toFloat()
    return GoalUiModel(
        id = id,
        title = title,
        description = description,
        period = period,
        periodLabel = period.name.lowercase().replaceFirstChar { it.uppercase() },
        targetCount = targetCount,
        currentCount = currentCount,
        progress = progress.coerceIn(0f, 1f),
        completed = completed,
        dueDateEpochDay = dueDateEpochDay,
        isManual = isManual,
        status = when {
            completed -> "Completed"
            progress >= 0.75f -> "On track"
            progress >= 0.4f -> "Needs focus"
            else -> "Getting started"
        },
    )
}
