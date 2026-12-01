package co.bitfuse.momentum.feature.goals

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import co.bitfuse.momentum.core.designsystem.component.MetricCard
import co.bitfuse.momentum.core.designsystem.component.MomentumCard
import co.bitfuse.momentum.core.designsystem.component.SectionHeader
import co.bitfuse.momentum.domain.model.GoalPeriod

@Composable
fun GoalsScreen(
    viewModel: GoalsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.isLoading && state.goals.isEmpty()) {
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
                    Text(text = "Goals", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Track daily, weekly, and monthly progress from one place.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(onClick = { viewModel.setFormExpanded(true) }) {
                    Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                    Text("New")
                }
            }
        }

        if (state.form.expanded) {
            item {
                GoalForm(
                    form = state.form,
                    onTitleChange = viewModel::updateTitle,
                    onDescriptionChange = viewModel::updateDescription,
                    onPeriodChange = viewModel::selectPeriod,
                    onTargetChange = viewModel::updateTargetCount,
                    onSave = viewModel::saveGoal,
                    onCancel = { viewModel.setFormExpanded(false) },
                )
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
                    title = "Completed",
                    value = "${state.completedGoals}/${state.goals.size}",
                    supportingText = "Active goals",
                    icon = Icons.Filled.CheckCircle,
                    modifier = Modifier.weight(1f),
                )
                MetricCard(
                    title = "Weekly",
                    value = state.weeklyGoals.size.toString(),
                    supportingText = "In progress",
                    icon = Icons.Filled.CalendarMonth,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            SectionHeader(title = "Progress", action = "${state.goals.size} goals")
        }
        if (state.goals.isEmpty()) {
            item {
                EmptyState(
                    title = "No goals yet",
                    message = "Create a target to make progress visible.",
                    icon = Icons.Filled.Flag,
                )
            }
        } else {
            items(
                items = state.goals,
                key = { it.id },
            ) { goal ->
                GoalProgressCard(
                    goal = goal,
                    onIncrement = { viewModel.increment(goal.id) },
                    onDecrement = { viewModel.decrement(goal.id) },
                    onDelete = { viewModel.delete(goal.id) },
                )
            }
        }
    }
}

@Composable
private fun GoalForm(
    form: GoalFormUiState,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onPeriodChange: (GoalPeriod) -> Unit,
    onTargetChange: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    MomentumCard {
        Text(text = "New goal", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = form.title,
            onValueChange = onTitleChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Title") },
            singleLine = true,
            isError = form.titleError != null,
            supportingText = { Text(form.titleError ?: "Example: Complete 20 habits") },
        )
        OutlinedTextField(
            value = form.description,
            onValueChange = onDescriptionChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Description") },
            minLines = 2,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GoalPeriod.entries.forEach { period ->
                FilterChip(
                    selected = form.period == period,
                    onClick = { onPeriodChange(period) },
                    label = { Text(period.name.lowercase().replaceFirstChar { it.uppercase() }) },
                )
            }
        }
        OutlinedTextField(
            value = form.targetCount,
            onValueChange = onTargetChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Target count") },
            singleLine = true,
            isError = form.targetCountError != null,
            supportingText = { Text(form.targetCountError ?: "How many completions are needed?") },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onSave,
                enabled = !form.isSaving,
            ) {
                Text(if (form.isSaving) "Saving" else "Save goal")
            }
            OutlinedButton(onClick = onCancel) {
                Text("Cancel")
            }
        }
    }
}

@Composable
private fun GoalProgressCard(
    goal: GoalUiModel,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onDelete: () -> Unit,
) {
    MomentumCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(text = goal.title, style = MaterialTheme.typography.titleLarge)
                Text(
                    // Phase 8A: the end of the CURRENT window (v1 printed the raw epoch day number).
                    text = "${goal.periodLabel} goal | Ends ${goal.dueDateEpochDay?.let { java.time.LocalDate.ofEpochDay(it).format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM")) } ?: "-"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (goal.description.isNotBlank()) {
                    Text(
                        text = goal.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(imageVector = Icons.Filled.Delete, contentDescription = "Delete goal")
            }
        }
        LinearProgressIndicator(
            progress = { goal.progress },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${goal.currentCount}/${goal.targetCount}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            AssistChip(
                onClick = {},
                label = { Text(goal.status) },
            )
            if (goal.isManual) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onDecrement) {
                        Icon(imageVector = Icons.Filled.Remove, contentDescription = "Decrease progress")
                    }
                    IconButton(onClick = onIncrement) {
                        Icon(imageVector = Icons.Filled.Add, contentDescription = "Increase progress")
                    }
                }
            } else {
                // Phase 8B: counted by the server from check-ins (8A showed buttons that did nothing).
                Text("From check-ins", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
