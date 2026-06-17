package com.example.momentum.feature.habitdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.momentum.domain.model.HabitCompletion
import com.example.momentum.domain.usecase.habit.ArchiveHabitUseCase
import com.example.momentum.domain.usecase.habit.CompleteHabitUseCase
import com.example.momentum.domain.usecase.habit.DeleteHabitUseCase
import com.example.momentum.domain.usecase.habit.ObserveHabitCompletionsUseCase
import com.example.momentum.domain.usecase.habit.ObserveHabitUseCase
import com.example.momentum.domain.usecase.habit.SkipHabitUseCase
import com.example.momentum.feature.habits.HabitUiModel
import com.example.momentum.feature.habits.toUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HabitDetailUiState(
    val isLoading: Boolean = true,
    val habit: HabitUiModel? = null,
    val completions: List<CompletionHistoryUiModel> = emptyList(),
    val errorMessage: String? = null,
) {
    val totalCompletions: Int
        get() = completions.count { !it.skipped }
}

data class CompletionHistoryUiModel(
    val dateEpochDay: Long,
    val label: String,
    val skipped: Boolean,
)

sealed interface HabitDetailEffect {
    data object NavigateBack : HabitDetailEffect
    data class ShowSnackbar(val message: String) : HabitDetailEffect
}

@HiltViewModel
class HabitDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeHabit: ObserveHabitUseCase,
    observeCompletions: ObserveHabitCompletionsUseCase,
    private val completeHabit: CompleteHabitUseCase,
    private val skipHabit: SkipHabitUseCase,
    private val archiveHabit: ArchiveHabitUseCase,
    private val deleteHabit: DeleteHabitUseCase,
) : ViewModel() {
    private val habitId: String = checkNotNull(savedStateHandle["habitId"])

    val uiState = combine(
        observeHabit(habitId),
        observeCompletions(habitId),
    ) { habit, completions ->
        HabitDetailUiState(
            isLoading = false,
            habit = habit?.toUiModel(),
            completions = completions.map { it.toUiModel() },
            errorMessage = if (habit == null) "Habit not found." else null,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HabitDetailUiState(),
    )

    private val effects = Channel<HabitDetailEffect>(Channel.BUFFERED)
    val effect = effects.receiveAsFlow()

    fun complete() {
        viewModelScope.launch { completeHabit(habitId) }
    }

    fun skip() {
        viewModelScope.launch { skipHabit(habitId) }
    }

    fun archive() {
        viewModelScope.launch {
            archiveHabit(habitId)
            effects.send(HabitDetailEffect.NavigateBack)
        }
    }

    fun delete() {
        viewModelScope.launch {
            deleteHabit(habitId)
            effects.send(HabitDetailEffect.NavigateBack)
        }
    }
}

private fun HabitCompletion.toUiModel(): CompletionHistoryUiModel =
    CompletionHistoryUiModel(
        dateEpochDay = completedDate,
        label = "Day $completedDate",
        skipped = skipped,
    )
