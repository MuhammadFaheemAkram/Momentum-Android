package co.bitfuse.momentum.feature.habitdetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import co.bitfuse.momentum.domain.model.DayState
import co.bitfuse.momentum.domain.model.HabitCalendar
import co.bitfuse.momentum.feature.common.SyncNote
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.bitfuse.momentum.core.designsystem.component.EmptyState
import co.bitfuse.momentum.core.designsystem.component.MetricCard
import co.bitfuse.momentum.core.designsystem.component.MomentumCard
import co.bitfuse.momentum.core.designsystem.component.SectionHeader
import co.bitfuse.momentum.core.designsystem.component.TimelineRow

@Composable
fun HabitDetailScreen(
    onNavigateBack: () -> Unit,
    viewModel: HabitDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.effect.collect { effect ->
            when (effect) {
                HabitDetailEffect.NavigateBack -> onNavigateBack()
                is HabitDetailEffect.ShowSnackbar -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    if (state.isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val habit = state.habit
    if (habit == null) {
        EmptyState(
            title = "Habit not found",
            message = state.errorMessage ?: "This habit may have been deleted.",
            icon = Icons.Filled.Info,
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            MomentumCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                Text(
                    text = habit.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = habit.description.ifBlank { "No description yet." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = "${habit.category} | ${habit.frequency}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = viewModel::complete) {
                        Icon(imageVector = Icons.Filled.Check, contentDescription = null)
                        Text("Complete")
                    }
                    OutlinedButton(onClick = viewModel::skip) {
                        Icon(imageVector = Icons.Filled.SkipNext, contentDescription = null)
                        Text("Skip")
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(
                    title = "Current streak",
                    value = "${habit.currentStreak}${habit.streakUnit}",
                    supportingText = "By its schedule (server)",
                    icon = Icons.Filled.LocalFireDepartment,
                    modifier = Modifier.weight(1f),
                )
                MetricCard(
                    title = "Longest streak",
                    value = "${habit.longestStreak}${habit.streakUnit}",
                    supportingText = "Personal best",
                    icon = Icons.Filled.Event,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            MomentumCard {
                SectionHeader(title = "Statistics", action = "${state.totalCompletions} completions")
                Text(
                    text = "Completion rate",
                    style = MaterialTheme.typography.titleMedium,
                )
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { habit.completionRate },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "${(habit.completionRate * 100).toInt()}%",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        item {
            // Phase 8B: the server's calendar, one cell per day, 7 per row.
            MomentumCard {
                SectionHeader(title = "Last 6 weeks", action = state.calendar?.let { "${it.totalCompletions} all time" } ?: "")
                SyncNote(state.sync)
                val calendar = state.calendar
                if (calendar == null) {
                    Text("Shown after the first sync.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    CalendarGrid(calendar)
                }
            }
        }

        item {
            SectionHeader(title = "Completion history")
        }
        if (state.completions.isEmpty()) {
            item {
                EmptyState(
                    title = "No history yet",
                    message = "Complete or skip this habit to start building history.",
                    icon = Icons.Filled.Event,
                )
            }
        } else {
            items(
                items = state.completions,
                key = { "${it.dateEpochDay}_${it.skipped}" },
            ) { completion ->
                MomentumCard {
                    TimelineRow(
                        title = completion.label,
                        supportingText = if (completion.skipped) "Skipped" else "Completed",
                        icon = if (completion.skipped) Icons.Filled.SkipNext else Icons.Filled.Check,
                    )
                }
            }
        }

        item {
            SectionHeader(title = "Manage habit")
            MomentumCard {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = {}) {
                        Icon(imageVector = Icons.Filled.Edit, contentDescription = null)
                        Text("Edit")
                    }
                    OutlinedButton(onClick = viewModel::archive) {
                        Icon(imageVector = Icons.Filled.Archive, contentDescription = null)
                        Text("Archive")
                    }
                }
                HorizontalDivider()
                OutlinedButton(onClick = viewModel::delete) {
                    Icon(imageVector = Icons.Filled.Delete, contentDescription = null)
                    Text("Delete")
                }
            }
        }
    }
}

/**
 * Phase 8B: the heatmap. The STATE of each day is the server's verdict with
 * the habit's rules: a Tuesday of a Mon/Wed/Fri habit is NOT_DUE (not a gap),
 * a skip is neutral, today without a check-in is PENDING (today's grace).
 */
@Composable
private fun CalendarGrid(calendar: HabitCalendar) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        calendar.days.chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEach { day ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp)
                            .background(day.state.color(), RoundedCornerShape(4.dp)),
                    )
                }
            }
        }
        Text(
            text = "Done · partly done · skipped · missed · not due",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DayState.color(): Color = when (this) {
    DayState.DONE -> MaterialTheme.colorScheme.primary
    DayState.PARTIAL -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
    DayState.SKIPPED -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
    DayState.MISSED -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
    DayState.PENDING -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
    DayState.NOT_DUE, DayState.BEFORE_START -> MaterialTheme.colorScheme.surfaceVariant
    DayState.FUTURE -> Color.Transparent
}
