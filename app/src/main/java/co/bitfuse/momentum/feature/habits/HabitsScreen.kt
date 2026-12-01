package co.bitfuse.momentum.feature.habits

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.bitfuse.momentum.core.designsystem.component.EmptyState
import co.bitfuse.momentum.core.designsystem.component.MomentumCard
import co.bitfuse.momentum.core.designsystem.component.SectionHeader

@Composable
fun HabitsScreen(
    onCreateHabit: () -> Unit,
    onOpenHabit: (String) -> Unit,
    viewModel: HabitsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.isLoading && state.habits.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Habit library",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = "Search, filter, complete, skip, or archive tracked habits.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(onClick = onCreateHabit) {
                    Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                    Text("Create")
                }
            }
        }

        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::updateSearchQuery,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                },
                label = { Text("Search habits") },
                singleLine = true,
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(habitCategoryFilters) { category ->
                    FilterChip(
                        selected = state.selectedCategory == category,
                        onClick = { viewModel.selectCategory(category) },
                        label = { Text(category) },
                    )
                }
            }
        }

        state.errorMessage?.let { message ->
            item {
                MomentumCard(containerColor = MaterialTheme.colorScheme.errorContainer) {
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "Active habits",
                action = "${state.filteredHabits.size} shown",
            )
        }

        if (state.filteredHabits.isEmpty()) {
            item {
                EmptyState(
                    title = "No habits found",
                    message = "Create a habit or adjust the current search and filter.",
                    icon = Icons.Filled.CheckCircle,
                )
            }
        } else {
            items(
                items = state.filteredHabits,
                key = { it.id },
            ) { habit ->
                HabitListCard(
                    habit = habit,
                    onOpenHabit = { onOpenHabit(habit.id) },
                    onComplete = { viewModel.complete(habit.id) },
                    onSkip = { viewModel.skip(habit.id) },
                    onArchive = { viewModel.archive(habit.id) },
                )
            }
        }
    }
}

@Composable
private fun HabitListCard(
    habit: HabitUiModel,
    onOpenHabit: () -> Unit,
    onComplete: () -> Unit,
    onSkip: () -> Unit,
    onArchive: () -> Unit,
) {
    MomentumCard(
        modifier = Modifier.clickable(onClick = onOpenHabit),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(text = habit.title, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "${habit.category} | ${habit.frequency}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "${habit.currentStreak}${habit.streakUnit}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
        }
        LinearProgressIndicator(
            progress = { habit.completionRate },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(onClick = onComplete) {
                Icon(imageVector = Icons.Filled.Check, contentDescription = "Complete habit")
            }
            IconButton(onClick = onSkip) {
                Icon(imageVector = Icons.Filled.SkipNext, contentDescription = "Skip habit")
            }
            IconButton(onClick = onArchive) {
                Icon(imageVector = Icons.Filled.Archive, contentDescription = "Archive habit")
            }
        }
    }
}
