package co.bitfuse.momentum.feature.achievements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.bitfuse.momentum.domain.model.Achievement
import co.bitfuse.momentum.domain.usecase.achievement.ObserveAchievementsUseCase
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

data class AchievementsUiState(
    val isLoading: Boolean = true,
    val achievements: List<AchievementUiModel> = emptyList(),
    val unlockedCount: Int = 0,
    val totalCount: Int = 0,
    val nextBadgeTitle: String = "Keep going",
    /** Phase 8B: pending edits make the server's numbers lag (feature/common/SyncNote.kt). */
    val sync: SyncStatus? = null,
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
    observeSyncStatus: ObserveSyncStatusUseCase,
    private val requestSync: RequestSyncUseCase,
) : ViewModel() {
    private val controls = MutableStateFlow(AchievementsControls())

    /**
     * Phase 8B: the server's badges, progress included ("4 of 7"). 8A's local
     * rules engine (and its unlock-on-screen-open loop) is gone: the server
     * unlocks a badge inside the check-in's transaction, once, for every device.
     */
    val uiState = combine(
        observeAchievements(),
        observeSyncStatus(),
        controls,
    ) { achievements, sync, controls ->
        val uiModels = achievements.map { it.toUiModel() }
        AchievementsUiState(
            isLoading = controls.isStarting,
            achievements = uiModels,
            unlockedCount = uiModels.count { it.unlocked },
            totalCount = uiModels.size,
            nextBadgeTitle = uiModels.firstOrNull { !it.unlocked }?.title ?: "All unlocked",
            sync = sync,
            errorMessage = controls.errorMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AchievementsUiState(),
    )

    init {
        viewModelScope.launch {
            runCatching { requestSync() } // a sync also refreshes the server's numbers (Phase 8B)
            controls.update { it.copy(isStarting = false, errorMessage = null) }
        }
    }
}

private data class AchievementsControls(
    val isStarting: Boolean = true,
    val errorMessage: String? = null,
)

private fun Achievement.toUiModel(): AchievementUiModel =
    AchievementUiModel(
        id = id,
        title = title,
        description = description,
        unlocked = unlocked,
        progress = if (threshold <= 0) 0f else (progress.toFloat() / threshold).coerceIn(0f, 1f),
        progressText = if (unlocked) "Unlocked" else "$progress/$threshold",
    )
