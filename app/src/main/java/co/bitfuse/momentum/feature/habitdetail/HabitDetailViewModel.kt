package co.bitfuse.momentum.feature.habitdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.bitfuse.momentum.domain.model.HabitCompletion
import co.bitfuse.momentum.domain.usecase.habit.ArchiveHabitUseCase
import co.bitfuse.momentum.domain.usecase.habit.CompleteHabitUseCase
import co.bitfuse.momentum.domain.usecase.habit.DeleteHabitUseCase
import co.bitfuse.momentum.domain.usecase.habit.ObserveHabitCompletionsUseCase
import co.bitfuse.momentum.domain.usecase.habit.ObserveHabitUseCase
import co.bitfuse.momentum.domain.usecase.habit.SkipHabitUseCase
import co.bitfuse.momentum.feature.habits.HabitUiModel
import co.bitfuse.momentum.feature.habits.toUiModel
import co.bitfuse.momentum.domain.model.HabitCalendar
import co.bitfuse.momentum.domain.repository.HabitRepository
import co.bitfuse.momentum.domain.repository.SyncStatus
import co.bitfuse.momentum.domain.usecase.sync.ObserveSyncStatusUseCase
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
    /** Phase 8B: the server's heatmap (whole weeks, oldest first); null until fetched once. */
    val calendar: HabitCalendar? = null,
    val sync: SyncStatus? = null,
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
    private val habitRepository: HabitRepository,
    observeSyncStatus: ObserveSyncStatusUseCase,
    private val completeHabit: CompleteHabitUseCase,
    private val skipHabit: SkipHabitUseCase,
    private val archiveHabit: ArchiveHabitUseCase,
    private val deleteHabit: DeleteHabitUseCase,
) : ViewModel() {
    private val habitId: String = checkNotNull(savedStateHandle["habitId"])

    val uiState = combine(
        observeHabit(habitId),
        observeCompletions(habitId),
        habitRepository.observeCalendar(habitId),
        observeSyncStatus(),
    ) { habit, completions, calendar, sync ->
        HabitDetailUiState(
            isLoading = false,
            habit = habit?.toUiModel(),
            completions = completions.map { it.toUiModel() },
            calendar = calendar,
            sync = sync,
            errorMessage = if (habit == null) "Habit not found." else null,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HabitDetailUiState(),
    )

    init {
        // Phase 8B: fetch the heatmap (offline: the cached one stays). After that,
        // every sync refreshes it too (core/readmodel/ReadModelRefresher.kt).
        viewModelScope.launch { habitRepository.refreshCalendar(habitId) }
    }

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
        // Phase 8A/8B: a real date (v1 printed "Day 20788", the raw epoch day).
        label = java.time.LocalDate.ofEpochDay(completedDate)
            .format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM yyyy")),
        skipped = skipped,
    )
