package co.bitfuse.momentum.feature.notifications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import co.bitfuse.momentum.core.designsystem.component.EmptyState
import co.bitfuse.momentum.core.designsystem.component.MomentumCard
import co.bitfuse.momentum.core.designsystem.component.SectionHeader
import co.bitfuse.momentum.core.designsystem.component.TimelineRow
import co.bitfuse.momentum.domain.model.AppNotification
import co.bitfuse.momentum.domain.repository.NotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import javax.inject.Inject

data class NotificationsUiState(
    /** null = never downloaded (first open while offline). */
    val notifications: List<AppNotification>? = null,
    /** false after a refresh that couldn't reach the server: the list is the cached one. */
    val online: Boolean = true,
)

/**
 * Phase 8B: the pushes the SERVER sent (GET /notifications): the 21:00
 * summary in the user's zone, missed-habit nudges, badges (backend Phase 7).
 * Cached, so the inbox opens offline too; refreshed when opened and after
 * every sync.
 */
@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val repository: NotificationRepository,
) : ViewModel() {
    private val online = MutableStateFlow(true)

    val uiState = combine(repository.observeNotifications(), online) { list, isOnline ->
        NotificationsUiState(list, isOnline)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotificationsUiState())

    init {
        viewModelScope.launch { online.value = repository.refresh() }
    }
}

@Composable
fun NotificationsScreen(viewModel: NotificationsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val notifications = state.notifications
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            SectionHeader(title = "From the server", action = if (state.online) "" else "Offline: saved list")
        }
        if (notifications.isNullOrEmpty()) {
            item {
                EmptyState(
                    title = if (notifications == null) "Not downloaded yet" else "Nothing yet",
                    message = "The daily summary, missed-habit nudges and badges the server sends appear here.",
                    icon = Icons.Filled.NotificationsActive,
                )
            }
        } else {
            items(notifications, key = { it.id }) { notification ->
                MomentumCard {
                    TimelineRow(
                        title = notification.title,
                        supportingText = notification.body,
                        icon = when (notification.kind) {
                            "ACHIEVEMENT" -> Icons.Filled.EmojiEvents
                            "MISSED_HABITS" -> Icons.Filled.Schedule
                            else -> Icons.Filled.Today
                        },
                    )
                    Text(
                        text = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(notification.sentAtMillis)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
