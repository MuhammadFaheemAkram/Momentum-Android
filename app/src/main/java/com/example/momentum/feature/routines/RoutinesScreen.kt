package com.example.momentum.feature.routines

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
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.momentum.core.designsystem.component.EmptyState
import com.example.momentum.core.designsystem.component.MomentumCard
import com.example.momentum.core.designsystem.component.SectionHeader
import com.example.momentum.domain.model.RoutinePeriod
import com.example.momentum.domain.usecase.routine.MoveDirection

@Composable
fun RoutinesScreen(
    viewModel: RoutinesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.isLoading && state.routines.isEmpty()) {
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
                    Text(text = "Routines", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Bundle habits into repeatable morning and evening flows.",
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
                RoutineForm(
                    form = state.form,
                    onTitleChange = viewModel::updateTitle,
                    onDescriptionChange = viewModel::updateDescription,
                    onPeriodChange = viewModel::selectPeriod,
                    onItemsChange = viewModel::updateItemsText,
                    onSave = viewModel::saveRoutine,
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
            SectionHeader(title = "Active routines", action = "${state.routines.size} routines")
        }
        if (state.routines.isEmpty()) {
            item {
                EmptyState(
                    title = "No routines yet",
                    message = "Create a repeatable checklist for a part of your day.",
                    icon = Icons.Filled.Repeat,
                )
            }
        } else {
            items(
                items = state.routines,
                key = { it.id },
            ) { routine ->
                RoutineCard(
                    routine = routine,
                    onEdit = { viewModel.editRoutine(routine.id) },
                    onDelete = { viewModel.delete(routine.id) },
                    onToggleItem = { itemId -> viewModel.toggleItem(routine.id, itemId) },
                    onMoveUp = { itemId -> viewModel.moveItem(routine.id, itemId, MoveDirection.UP) },
                    onMoveDown = { itemId -> viewModel.moveItem(routine.id, itemId, MoveDirection.DOWN) },
                )
            }
        }
    }
}

@Composable
private fun RoutineForm(
    form: RoutineFormUiState,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onPeriodChange: (RoutinePeriod) -> Unit,
    onItemsChange: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    MomentumCard {
        Text(
            text = if (form.editingRoutineId == null) "New routine" else "Edit routine",
            style = MaterialTheme.typography.titleLarge,
        )
        OutlinedTextField(
            value = form.title,
            onValueChange = onTitleChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Title") },
            singleLine = true,
            isError = form.titleError != null,
            supportingText = { Text(form.titleError ?: "Example: Morning routine") },
        )
        OutlinedTextField(
            value = form.description,
            onValueChange = onDescriptionChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Description") },
            minLines = 2,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoutinePeriod.entries.forEach { period ->
                FilterChip(
                    selected = form.period == period,
                    onClick = { onPeriodChange(period) },
                    label = { Text(period.name.lowercase().replaceFirstChar { it.uppercase() }) },
                )
            }
        }
        OutlinedTextField(
            value = form.itemsText,
            onValueChange = onItemsChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Routine items") },
            minLines = 4,
            isError = form.itemsError != null,
            supportingText = { Text(form.itemsError ?: "One item per line") },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onSave,
                enabled = !form.isSaving,
            ) {
                Text(if (form.isSaving) "Saving" else "Save routine")
            }
            OutlinedButton(onClick = onCancel) {
                Text("Cancel")
            }
        }
    }
}

@Composable
private fun RoutineCard(
    routine: RoutineUiModel,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleItem: (String) -> Unit,
    onMoveUp: (String) -> Unit,
    onMoveDown: (String) -> Unit,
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
                Text(text = routine.title, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "${routine.periodLabel} | ${routine.items.size} steps",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (routine.description.isNotBlank()) {
                    Text(
                        text = routine.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(
                imageVector = when (routine.period) {
                    RoutinePeriod.MORNING -> Icons.Filled.WbSunny
                    RoutinePeriod.EVENING -> Icons.Filled.Bedtime
                    RoutinePeriod.CUSTOM -> Icons.Filled.Repeat
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        LinearProgressIndicator(
            progress = { routine.progress },
            modifier = Modifier.fillMaxWidth(),
        )
        SectionHeader(
            title = "Items",
            action = "${(routine.progress * 100).toInt()}%",
        )
        routine.items.forEachIndexed { index, item ->
            RoutineItemRow(
                item = item,
                canMoveUp = index > 0,
                canMoveDown = index < routine.items.lastIndex,
                onToggle = { onToggleItem(item.id) },
                onMoveUp = { onMoveUp(item.id) },
                onMoveDown = { onMoveDown(item.id) },
            )
            if (index != routine.items.lastIndex) {
                HorizontalDivider()
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(onClick = onEdit) {
                Icon(imageVector = Icons.Filled.Edit, contentDescription = "Edit routine")
            }
            IconButton(onClick = onDelete) {
                Icon(imageVector = Icons.Filled.Delete, contentDescription = "Delete routine")
            }
        }
    }
}

@Composable
private fun RoutineItemRow(
    item: RoutineItemUiModel,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggle: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = item.isCompleted,
            onCheckedChange = { onToggle() },
        )
        Text(
            text = item.title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            color = if (item.isCompleted) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
        IconButton(
            onClick = onMoveUp,
            enabled = canMoveUp,
        ) {
            Icon(imageVector = Icons.Filled.KeyboardArrowUp, contentDescription = "Move item up")
        }
        IconButton(
            onClick = onMoveDown,
            enabled = canMoveDown,
        ) {
            Icon(imageVector = Icons.Filled.KeyboardArrowDown, contentDescription = "Move item down")
        }
    }
}
