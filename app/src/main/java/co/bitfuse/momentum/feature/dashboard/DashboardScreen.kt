package co.bitfuse.momentum.feature.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import co.bitfuse.momentum.core.designsystem.component.MetricCard
import co.bitfuse.momentum.core.designsystem.component.MomentumCard
import co.bitfuse.momentum.core.designsystem.component.SectionHeader
import co.bitfuse.momentum.core.designsystem.component.TimelineRow
import co.bitfuse.momentum.feature.common.SyncNote

@Composable
fun DashboardScreen(
    onCreateHabit: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenHabit: (String) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.isLoading && state.todayHabits.isEmpty()) {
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
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            MomentumCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Today's momentum",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "${state.summary.activeHabits} active habits. " +
                                (state.todayText.ifEmpty { "Keep the day small, visible, and winnable." }),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        SyncNote(state.sync)
                    }
                    CircularProgressIndicator(
                        progress = { state.summary.todayCompletionRate },
                        modifier = Modifier.height(76.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surface,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = onCreateHabit) {
                        Text("Plan habit")
                    }
                    OutlinedButton(onClick = onOpenHabits) {
                        Text("Review list")
                    }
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
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(
                    title = "Completion",
                    value = "${(state.summary.todayCompletionRate * 100).toInt()}%",
                    supportingText = "Today",
                    icon = Icons.Filled.CheckCircle,
                    modifier = Modifier.weight(1f),
                )
                MetricCard(
                    title = "Current streak",
                    value = state.summary.currentStreak.toString(),
                    supportingText = "Best active run",
                    icon = Icons.Filled.LocalFireDepartment,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(
                    title = "Active goals",
                    value = state.activeGoals.toString(),
                    supportingText = "In progress",
                    icon = Icons.Filled.Flag,
                    modifier = Modifier.weight(1f),
                )
                MetricCard(
                    title = "Consistency",
                    value = state.summary.consistencyScore.toInt().toString(),
                    supportingText = "From habit rates",
                    icon = Icons.AutoMirrored.Filled.ShowChart,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            SectionHeader(title = "Today's habits", action = "${state.todayHabits.size} shown")
        }
        if (state.todayHabits.isEmpty()) {
            item {
                EmptyState(
                    title = "No habits yet",
                    message = "Create your first habit to start building momentum.",
                    icon = Icons.Filled.Today,
                )
            }
        } else {
            items(
                items = state.todayHabits,
                key = { it.habit.id },
            ) { habit ->
                HabitProgressRow(
                    habit = habit,
                    onOpenHabit = { onOpenHabit(habit.habit.id) },
                    onComplete = { viewModel.complete(habit.habit.id) },
                )
            }
        }

        item {
            SectionHeader(title = "Weekly progress")
            MomentumCard {
                state.weeklyProgress.forEachIndexed { index, day ->
                    TimelineRow(
                        title = day.label,
                        supportingText = day.detail,
                        icon = if (index == state.weeklyProgress.lastIndex) {
                            Icons.Filled.Today
                        } else {
                            Icons.Filled.CheckCircle
                        },
                    )
                    if (index != state.weeklyProgress.lastIndex) {
                        HorizontalDivider()
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Upcoming reminders")
            if (state.upcomingReminders.isEmpty()) {
                EmptyState(
                    title = "No reminders scheduled",
                    message = "Enable reminders on a habit to see them here.",
                    icon = Icons.Filled.Notifications,
                )
            } else {
                MomentumCard {
                    state.upcomingReminders.forEachIndexed { index, reminder ->
                        TimelineRow(
                            title = reminder.title,
                            supportingText = reminder.time,
                            icon = Icons.Filled.Notifications,
                        )
                        if (index != state.upcomingReminders.lastIndex) {
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitProgressRow(
    habit: DashboardHabitUiModel,
    onOpenHabit: () -> Unit,
    onComplete: () -> Unit,
) {
    MomentumCard(
        modifier = Modifier.clickable(onClick = onOpenHabit),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(text = habit.habit.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = habit.habit.category,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (habit.completedToday) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Completed today",
                    tint = MaterialTheme.colorScheme.primary,
                )
            } else {
                IconButton(onClick = onComplete) {
                    Icon(imageVector = Icons.Filled.Check, contentDescription = "Complete habit")
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LinearProgressIndicator(
                progress = { habit.habit.completionRate },
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${(habit.habit.completionRate * 100).toInt()}%",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
