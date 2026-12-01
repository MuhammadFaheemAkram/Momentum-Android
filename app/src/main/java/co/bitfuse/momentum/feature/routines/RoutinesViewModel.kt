package co.bitfuse.momentum.feature.routines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.bitfuse.momentum.domain.model.Routine
import co.bitfuse.momentum.domain.model.RoutineItem
import co.bitfuse.momentum.domain.model.RoutinePeriod
import co.bitfuse.momentum.domain.usecase.sync.RequestSyncUseCase
import co.bitfuse.momentum.domain.usecase.routine.CreateRoutineUseCase
import co.bitfuse.momentum.domain.usecase.routine.DeleteRoutineUseCase
import co.bitfuse.momentum.domain.usecase.routine.MoveDirection
import co.bitfuse.momentum.domain.usecase.routine.MoveRoutineItemUseCase
import co.bitfuse.momentum.domain.usecase.routine.ObserveRoutinesUseCase
import co.bitfuse.momentum.domain.usecase.routine.RoutineFormInput
import co.bitfuse.momentum.domain.usecase.routine.ToggleRoutineItemUseCase
import co.bitfuse.momentum.domain.usecase.routine.UpdateRoutineUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RoutinesUiState(
    val isLoading: Boolean = true,
    val routines: List<RoutineUiModel> = emptyList(),
    val form: RoutineFormUiState = RoutineFormUiState(),
    val errorMessage: String? = null,
)

data class RoutineUiModel(
    val id: String,
    val title: String,
    val description: String,
    val period: RoutinePeriod,
    val periodLabel: String,
    val items: List<RoutineItemUiModel>,
    val progress: Float,
)

data class RoutineItemUiModel(
    val id: String,
    val title: String,
    val sortOrder: Int,
    val isCompleted: Boolean,
)

data class RoutineFormUiState(
    val expanded: Boolean = false,
    val editingRoutineId: String? = null,
    val title: String = "",
    val description: String = "",
    val period: RoutinePeriod = RoutinePeriod.MORNING,
    val itemsText: String = "Wake up\nStretch\nPlan day",
    val titleError: String? = null,
    val itemsError: String? = null,
    val isSaving: Boolean = false,
)

@HiltViewModel
class RoutinesViewModel @Inject constructor(
    observeRoutines: ObserveRoutinesUseCase,
    private val createRoutine: CreateRoutineUseCase,
    private val deleteRoutine: DeleteRoutineUseCase,
    private val moveRoutineItem: MoveRoutineItemUseCase,
    private val toggleRoutineItem: ToggleRoutineItemUseCase,
    private val updateRoutine: UpdateRoutineUseCase,
    private val requestSync: RequestSyncUseCase,
) : ViewModel() {
    private val controls = MutableStateFlow(RoutinesControls())
    private var latestRoutines: List<Routine> = emptyList()
    private val routinesFlow = observeRoutines().onEach { latestRoutines = it }

    val uiState = combine(
        routinesFlow,
        controls,
    ) { routines, controls ->
        RoutinesUiState(
            isLoading = controls.isStarting,
            routines = routines.map { it.toUiModel() },
            form = controls.form,
            errorMessage = controls.errorMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RoutinesUiState(),
    )

    init {
        viewModelScope.launch {
            runCatching { requestSync() } // Phase 8A: the screen shows Room at once; a sync refreshes it
                .onFailure { throwable ->
                    controls.update {
                        it.copy(
                            isStarting = false,
                            errorMessage = throwable.message ?: "Unable to load routines.",
                        )
                    }
                }
                .onSuccess {
                    controls.update { it.copy(isStarting = false, errorMessage = null) }
                }
        }
    }

    fun setFormExpanded(expanded: Boolean) {
        controls.update {
            it.copy(
                form = if (expanded) {
                    it.form.copy(expanded = true)
                } else {
                    RoutineFormUiState()
                },
            )
        }
    }

    fun editRoutine(routineId: String) {
        val routine = latestRoutines.firstOrNull { it.id == routineId } ?: return
        controls.update {
            it.copy(
                form = RoutineFormUiState(
                    expanded = true,
                    editingRoutineId = routine.id,
                    title = routine.title,
                    description = routine.description,
                    period = routine.period,
                    itemsText = routine.items
                        .sortedBy { item -> item.sortOrder }
                        .joinToString(separator = "\n") { item -> item.title },
                ),
            )
        }
    }

    fun updateTitle(value: String) {
        controls.update { it.copy(form = it.form.copy(title = value, titleError = null)) }
    }

    fun updateDescription(value: String) {
        controls.update { it.copy(form = it.form.copy(description = value)) }
    }

    fun selectPeriod(period: RoutinePeriod) {
        controls.update { it.copy(form = it.form.copy(period = period)) }
    }

    fun updateItemsText(value: String) {
        controls.update { it.copy(form = it.form.copy(itemsText = value, itemsError = null)) }
    }

    fun saveRoutine() {
        val form = controls.value.form
        val input = form.toInput()
        val existing = form.editingRoutineId?.let { id -> latestRoutines.firstOrNull { it.id == id } }
        val validation = if (existing == null) {
            createRoutine.validate(input)
        } else {
            updateRoutine.validate(input)
        }
        if (!validation.isValid) {
            controls.update {
                it.copy(
                    form = it.form.copy(
                        titleError = validation.titleError,
                        itemsError = validation.itemsError,
                    ),
                )
            }
            return
        }

        viewModelScope.launch {
            controls.update { it.copy(form = it.form.copy(isSaving = true)) }
            val result = if (existing == null) {
                createRoutine(input)
            } else {
                updateRoutine(existing, input)
            }
            result
                .onSuccess {
                    controls.update { state ->
                        state.copy(form = RoutineFormUiState(expanded = false), errorMessage = null)
                    }
                }
                .onFailure { throwable ->
                    controls.update { state ->
                        state.copy(
                            form = state.form.copy(isSaving = false),
                            errorMessage = throwable.message ?: "Unable to save routine.",
                        )
                    }
                }
        }
    }

    fun toggleItem(
        routineId: String,
        itemId: String,
    ) {
        val routine = latestRoutines.firstOrNull { it.id == routineId } ?: return
        viewModelScope.launch { toggleRoutineItem(routine, itemId) }
    }

    fun moveItem(
        routineId: String,
        itemId: String,
        direction: MoveDirection,
    ) {
        val routine = latestRoutines.firstOrNull { it.id == routineId } ?: return
        viewModelScope.launch { moveRoutineItem(routine, itemId, direction) }
    }

    fun delete(routineId: String) {
        viewModelScope.launch { deleteRoutine(routineId) }
    }
}

private data class RoutinesControls(
    val isStarting: Boolean = true,
    val form: RoutineFormUiState = RoutineFormUiState(),
    val errorMessage: String? = null,
)

private fun RoutineFormUiState.toInput(): RoutineFormInput =
    RoutineFormInput(
        title = title,
        description = description,
        period = period,
        items = itemsText.lines(),
    )

private fun Routine.toUiModel(): RoutineUiModel {
    val sortedItems = items.sortedBy { it.sortOrder }
    val progress = if (sortedItems.isEmpty()) {
        0f
    } else {
        sortedItems.count { it.isCompleted }.toFloat() / sortedItems.size.toFloat()
    }
    return RoutineUiModel(
        id = id,
        title = title,
        description = description,
        period = period,
        periodLabel = period.name.lowercase().replaceFirstChar { it.uppercase() },
        items = sortedItems.map { it.toUiModel() },
        progress = progress,
    )
}

private fun RoutineItem.toUiModel(): RoutineItemUiModel =
    RoutineItemUiModel(
        id = id,
        title = title,
        sortOrder = sortOrder,
        isCompleted = isCompleted,
    )
