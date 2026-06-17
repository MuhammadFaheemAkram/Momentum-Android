package com.example.momentum.feature.createhabit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.momentum.domain.model.HabitCategory
import com.example.momentum.domain.model.HabitFrequency
import com.example.momentum.domain.usecase.habit.CreateHabitUseCase
import com.example.momentum.domain.usecase.habit.HabitFormInput
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CreateHabitUiState(
    val title: String = "",
    val description: String = "",
    val selectedCategory: HabitCategory = HabitCategory.HEALTH,
    val selectedFrequency: FrequencyOption = FrequencyOption.DAILY,
    val reminderEnabled: Boolean = true,
    val reminderTimeMinutes: Int = 20 * 60 + 30,
    val goalCount: Int = 1,
    val isSaving: Boolean = false,
    val titleError: String? = null,
    val frequencyError: String? = null,
    val goalCountError: String? = null,
)

enum class FrequencyOption(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    CUSTOM("Mon/Wed/Fri"),
}

sealed interface CreateHabitEffect {
    data object NavigateBack : CreateHabitEffect
    data class ShowSnackbar(val message: String) : CreateHabitEffect
}

@HiltViewModel
class CreateHabitViewModel @Inject constructor(
    private val createHabit: CreateHabitUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(CreateHabitUiState())
    val uiState: StateFlow<CreateHabitUiState> = _uiState

    private val effects = Channel<CreateHabitEffect>(Channel.BUFFERED)
    val effect = effects.receiveAsFlow()

    fun updateTitle(value: String) {
        _uiState.update { it.copy(title = value, titleError = null) }
    }

    fun updateDescription(value: String) {
        _uiState.update { it.copy(description = value) }
    }

    fun selectCategory(category: HabitCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun selectFrequency(frequency: FrequencyOption) {
        _uiState.update { it.copy(selectedFrequency = frequency, frequencyError = null) }
    }

    fun setReminderEnabled(enabled: Boolean) {
        _uiState.update { it.copy(reminderEnabled = enabled) }
    }

    fun saveHabit() {
        val current = _uiState.value
        val input = current.toFormInput()
        val validation = createHabit.validate(input)
        if (!validation.isValid) {
            _uiState.update {
                it.copy(
                    titleError = validation.titleError,
                    frequencyError = validation.frequencyError,
                    goalCountError = validation.goalCountError,
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            createHabit(input)
                .onSuccess {
                    _uiState.update { state -> state.copy(isSaving = false) }
                    effects.send(CreateHabitEffect.NavigateBack)
                }
                .onFailure { throwable ->
                    _uiState.update { state -> state.copy(isSaving = false) }
                    effects.send(
                        CreateHabitEffect.ShowSnackbar(
                            throwable.message ?: "Unable to save habit.",
                        ),
                    )
                }
        }
    }
}

private fun CreateHabitUiState.toFormInput(): HabitFormInput =
    HabitFormInput(
        title = title,
        description = description,
        category = selectedCategory,
        frequency = when (selectedFrequency) {
            FrequencyOption.DAILY -> HabitFrequency.Daily
            FrequencyOption.WEEKLY -> HabitFrequency.Weekly
            FrequencyOption.CUSTOM -> HabitFrequency.CustomDays(setOf(1, 3, 5))
        },
        reminderEnabled = reminderEnabled,
        reminderTimeMinutes = if (reminderEnabled) reminderTimeMinutes else null,
        goalCount = goalCount,
        colorHex = selectedCategory.defaultColorHex(),
        iconName = selectedCategory.defaultIconName(),
    )

private fun HabitCategory.defaultColorHex(): String =
    when (this) {
        HabitCategory.HEALTH -> "#047C7A"
        HabitCategory.FITNESS -> "#B94E48"
        HabitCategory.LEARNING -> "#33658A"
        HabitCategory.PRODUCTIVITY -> "#6A5ACD"
        HabitCategory.READING -> "#FFB84D"
        HabitCategory.FINANCE -> "#2F855A"
        HabitCategory.PERSONAL -> "#805AD5"
    }

private fun HabitCategory.defaultIconName(): String =
    when (this) {
        HabitCategory.HEALTH -> "favorite"
        HabitCategory.FITNESS -> "fitness_center"
        HabitCategory.LEARNING -> "school"
        HabitCategory.PRODUCTIVITY -> "task_alt"
        HabitCategory.READING -> "menu_book"
        HabitCategory.FINANCE -> "account_balance_wallet"
        HabitCategory.PERSONAL -> "person"
    }
