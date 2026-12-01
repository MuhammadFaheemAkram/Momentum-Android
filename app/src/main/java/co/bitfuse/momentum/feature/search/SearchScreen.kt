package co.bitfuse.momentum.feature.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import co.bitfuse.momentum.core.designsystem.component.MomentumCard
import co.bitfuse.momentum.core.designsystem.component.TimelineRow
import co.bitfuse.momentum.domain.model.SearchHit
import co.bitfuse.momentum.domain.model.SearchKind
import co.bitfuse.momentum.domain.repository.SearchRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class SearchUiState(
    val query: String = "",
    val results: List<SearchHit> = emptyList(),
    /** false: the server couldn't be reached; these are Room title matches. */
    val fromServer: Boolean = true,
)

/**
 * Phase 8B: real search (v1's screen showed four hard-coded results).
 *
 *   typing -> debounce 300 ms -> GET /search?q=   (titles AND descriptions, server-side)
 *                       offline -> title matches in Room
 *
 * mapLatest cancels the previous request when the user keeps typing, so an
 * old, slow answer can never replace the newer one on screen.
 */
@OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: SearchRepository,
) : ViewModel() {
    private val query = MutableStateFlow("")

    private val results = query
        .debounce(SEARCH_DEBOUNCE_MILLIS)
        .distinctUntilChanged()
        .mapLatest { repository.search(it) }

    val uiState: StateFlow<SearchUiState> = combine(query, results) { text, (hits, fromServer) ->
        SearchUiState(text, hits, fromServer)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    fun onQueryChange(text: String) {
        query.value = text
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MILLIS = 300L
    }
}

@Composable
fun SearchScreen(
    onOpenHabit: (String) -> Unit,
    onOpenGoals: () -> Unit,
    onOpenRoutines: () -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(imageVector = Icons.Filled.Search, contentDescription = null) },
                label = { Text("Search habits, routines and goals") },
                singleLine = true,
            )
            if (!state.fromServer) {
                Text(
                    text = "Offline: matching titles on this phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(state.results, key = { "${it.kind}:${it.id}" }) { hit ->
            MomentumCard(
                modifier = Modifier.clickable {
                    when (hit.kind) {
                        SearchKind.HABIT -> onOpenHabit(hit.id)
                        SearchKind.GOAL -> onOpenGoals()
                        SearchKind.ROUTINE, SearchKind.ROUTINE_ITEM -> onOpenRoutines()
                    }
                },
            ) {
                TimelineRow(
                    title = hit.title,
                    supportingText = hit.kind.label,
                    icon = when (hit.kind) {
                        SearchKind.HABIT -> Icons.Filled.CheckCircle
                        SearchKind.GOAL -> Icons.Filled.Flag
                        SearchKind.ROUTINE, SearchKind.ROUTINE_ITEM -> Icons.Filled.Repeat
                    },
                )
            }
        }
    }
}
