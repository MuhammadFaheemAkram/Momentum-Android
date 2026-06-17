package com.example.momentum.feature.habits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.momentum.domain.model.HabitCategory
import com.example.momentum.domain.usecase.demo.SeedDemoDataUseCase
import com.example.momentum.domain.usecase.habit.ArchiveHabitUseCase
import com.example.momentum.domain.usecase.habit.CompleteHabitUseCase
import com.example.momentum.domain.usecase.habit.ObserveHabitsUseCase
import com.example.momentum.domain.usecase.habit.SkipHabitUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HabitsUiState(
    val isLoading: Boolean = true,
    val habits: List<HabitUiModel> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: String = "All",
    val errorMessage: String? = null,
) {
    val filteredHabits: List<HabitUiModel>
        get() = habits.filter { habit ->
            val matchesSearch = searchQuery.isBlank() ||
                habit.title.contains(searchQuery, ignoreCase = true) ||
                habit.description.contains(searchQuery, ignoreCase = true)
            val matchesCategory = selectedCategory == "All" || habit.category == selectedCategory
            matchesSearch && matchesCategory
        }
}

@HiltViewModel
class HabitsViewModel @Inject constructor(
    observeHabits: ObserveHabitsUseCase,
    private val completeHabit: CompleteHabitUseCase,
    private val skipHabit: SkipHabitUseCase,
    private val archiveHabit: ArchiveHabitUseCase,
    private val seedDemoData: SeedDemoDataUseCase,
) : ViewModel() {
    private val controls = MutableStateFlow(HabitsControls())

    val uiState = combine(
        observeHabits(),
        controls,
    ) { habits, controls ->
        HabitsUiState(
            isLoading = controls.isSeeding,
            habits = habits.map { it.toUiModel() },
            searchQuery = controls.searchQuery,
            selectedCategory = controls.selectedCategory,
            errorMessage = controls.errorMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HabitsUiState(),
    )

    init {
        viewModelScope.launch {
            runCatching { seedDemoData() }
                .onFailure { throwable ->
                    controls.update {
                        it.copy(
                            isSeeding = false,
                            errorMessage = throwable.message ?: "Unable to load demo habits.",
                        )
                    }
                }
                .onSuccess {
                    controls.update { it.copy(isSeeding = false, errorMessage = null) }
                }
        }
    }

    fun updateSearchQuery(value: String) {
        controls.update { it.copy(searchQuery = value) }
    }

    fun selectCategory(value: String) {
        val normalized = if (value == "All") {
            value
        } else {
            HabitCategory.entries.firstOrNull { it.displayName == value }?.displayName ?: "All"
        }
        controls.update { it.copy(selectedCategory = normalized) }
    }

    fun complete(habitId: String) {
        viewModelScope.launch { completeHabit(habitId) }
    }

    fun skip(habitId: String) {
        viewModelScope.launch { skipHabit(habitId) }
    }

    fun archive(habitId: String) {
        viewModelScope.launch { archiveHabit(habitId) }
    }
}

private data class HabitsControls(
    val isSeeding: Boolean = true,
    val searchQuery: String = "",
    val selectedCategory: String = "All",
    val errorMessage: String? = null,
)
