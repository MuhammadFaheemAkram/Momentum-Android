package co.bitfuse.momentum.feature.achievements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.bitfuse.momentum.domain.model.Achievement
import co.bitfuse.momentum.domain.model.Habit
import co.bitfuse.momentum.domain.model.HabitCompletion
import co.bitfuse.momentum.domain.repository.CompletionRepository
import co.bitfuse.momentum.domain.usecase.achievement.EvaluateAchievementRulesUseCase
import co.bitfuse.momentum.domain.usecase.achievement.ObserveAchievementsUseCase
import co.bitfuse.momentum.domain.usecase.achievement.UnlockAchievementUseCase
import co.bitfuse.momentum.domain.usecase.analytics.CalculateConsistencyScoreUseCase
import co.bitfuse.momentum.domain.usecase.sync.RequestSyncUseCase
import co.bitfuse.momentum.domain.usecase.habit.ObserveHabitsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AchievementsUiState(
    val isLoading: Boolean = true,
    val achievements: List<AchievementUiModel> = emptyList(),
    val unlockedCount: Int = 0,
    val totalCount: Int = 0,
    val nextBadgeTitle: String = "Keep going",
    val errorMessage: String? = null,
)

data class AchievementUiModel(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean,
    val progress: Float,
    val progressText: String,
)

@HiltViewModel
class AchievementsViewModel @Inject constructor(
    observeAchievements: ObserveAchievementsUseCase,
    observeHabits: ObserveHabitsUseCase,
    completionRepository: CompletionRepository,
    private val evaluateAchievementRules: EvaluateAchievementRulesUseCase,
    private val unlockAchievement: UnlockAchievementUseCase,
    private val calculateConsistencyScore: CalculateConsistencyScoreUseCase,
    private val requestSync: RequestSyncUseCase,
) : ViewModel() {
    private val controls = MutableStateFlow(AchievementsControls())
    private val habitsFlow = observeHabits()
    private val completionsFlow = completionRepository.observeCompletions()
    private val achievementsFlow = observeAchievements()

    val uiState = combine(
        achievementsFlow,
        habitsFlow,
        completionsFlow,
        controls,
    ) { achievements, habits, completions, controls ->
        val consistencyScore = calculateConsistencyScore(habits)
        val uiModels = achievements.map { achievement ->
            achievement.toUiModel(habits, completions, consistencyScore)
        }
        AchievementsUiState(
            isLoading = controls.isStarting,
            achievements = uiModels,
            unlockedCount = uiModels.count { it.unlocked },
            totalCount = uiModels.size,
            nextBadgeTitle = uiModels.firstOrNull { !it.unlocked }?.title ?: "All unlocked",
            errorMessage = controls.errorMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AchievementsUiState(),
    )

    init {
        viewModelScope.launch {
            runCatching { requestSync() } // Phase 8A: the screen shows Room at once; a sync refreshes it
                .onFailure { throwable ->
                    controls.update {
                        it.copy(
                            isStarting = false,
                            errorMessage = throwable.message ?: "Unable to load achievements.",
                        )
                    }
                }
                .onSuccess {
                    controls.update { it.copy(isStarting = false, errorMessage = null) }
                }
        }

        viewModelScope.launch {
            combine(
                achievementsFlow,
                habitsFlow,
                completionsFlow,
            ) { achievements, habits, completions ->
                val earned = evaluateAchievementRules(
                    habits = habits,
                    completions = completions,
                    consistencyScore = calculateConsistencyScore(habits),
                )
                achievements
                    .filter { achievement -> !achievement.unlocked && achievement.id in earned }
                    .map(Achievement::id)
            }.collect { earnedLockedIds ->
                earnedLockedIds.forEach { id -> unlockAchievement(id) }
            }
        }
    }
}

private data class AchievementsControls(
    val isStarting: Boolean = true,
    val errorMessage: String? = null,
)

private fun Achievement.toUiModel(
    habits: List<Habit>,
    completions: List<HabitCompletion>,
    consistencyScore: Float,
): AchievementUiModel {
    val completedCount = completions.count { !it.skipped }
    val longestStreak = habits.maxOfOrNull { maxOf(it.currentStreak, it.longestStreak) } ?: 0
    val progress = when (id) {
        "achievement_first_completion" -> completedCount.toFloat()
        "achievement_7_day_streak" -> longestStreak.toFloat() / 7f
        "achievement_30_day_streak" -> longestStreak.toFloat() / 30f
        "achievement_100_completions" -> completedCount.toFloat() / 100f
        "achievement_productivity_master" -> consistencyScore / 90f
        else -> if (unlocked) 1f else 0f
    }.coerceIn(0f, 1f)
    val progressText = when (id) {
        "achievement_first_completion" -> "$completedCount/1 completion"
        "achievement_7_day_streak" -> "$longestStreak/7 streak days"
        "achievement_30_day_streak" -> "$longestStreak/30 streak days"
        "achievement_100_completions" -> "$completedCount/100 completions"
        "achievement_productivity_master" -> "${consistencyScore.toInt()}/90 consistency"
        else -> if (unlocked) "Complete" else "In progress"
    }
    return AchievementUiModel(
        id = id,
        title = title,
        description = description,
        unlocked = unlocked,
        progress = progress,
        progressText = progressText,
    )
}
