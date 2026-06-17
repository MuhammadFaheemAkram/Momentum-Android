package com.example.momentum.feature.createhabit

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.momentum.core.designsystem.component.MomentumCard
import com.example.momentum.core.designsystem.component.SectionHeader
import com.example.momentum.core.designsystem.component.TimelineRow
import com.example.momentum.domain.model.HabitCategory

@Composable
fun CreateHabitScreen(
    onNavigateBack: () -> Unit,
    viewModel: CreateHabitViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.effect.collect { effect ->
            when (effect) {
                CreateHabitEffect.NavigateBack -> onNavigateBack()
                is CreateHabitEffect.ShowSnackbar -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            MomentumCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                Text(
                    text = "Design a habit that is easy to repeat.",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = "Saved habits now flow through validation, use cases, repositories, and Room.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }

        item {
            SectionHeader(title = "Habit details")
            MomentumCard {
                OutlinedTextField(
                    value = state.title,
                    onValueChange = viewModel::updateTitle,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Title") },
                    singleLine = true,
                    isError = state.titleError != null,
                    supportingText = {
                        Text(state.titleError ?: "Example: Read 20 pages")
                    },
                )
                OutlinedTextField(
                    value = state.description,
                    onValueChange = viewModel::updateDescription,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Description") },
                    minLines = 3,
                )
            }
        }

        item {
            SectionHeader(title = "Category")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(HabitCategory.entries) { category ->
                    FilterChip(
                        selected = state.selectedCategory == category,
                        onClick = { viewModel.selectCategory(category) },
                        label = { Text(category.displayName) },
                    )
                }
            }
        }

        item {
            SectionHeader(title = "Frequency")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FrequencyOption.entries.forEach { option ->
                    FilterChip(
                        selected = state.selectedFrequency == option,
                        onClick = { viewModel.selectFrequency(option) },
                        label = { Text(option.label) },
                    )
                }
            }
            state.frequencyError?.let { error ->
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        item {
            SectionHeader(title = "Reminder")
            MomentumCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(text = "Habit reminder", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Notify me before the day gets crowded.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.reminderEnabled,
                        onCheckedChange = viewModel::setReminderEnabled,
                    )
                }
                TimelineRow(
                    title = "Start date",
                    supportingText = "Today",
                    icon = Icons.Filled.CalendarMonth,
                )
                TimelineRow(
                    title = "Reminder time",
                    supportingText = "%02d:%02d".format(
                        state.reminderTimeMinutes / 60,
                        state.reminderTimeMinutes % 60,
                    ),
                    icon = Icons.Filled.AccessTime,
                )
                AssistChip(
                    onClick = {},
                    label = { Text("Goal count: ${state.goalCount} completion per day") },
                )
            }
        }

        item {
            Button(
                onClick = viewModel::saveHabit,
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isSaving,
            ) {
                Icon(imageVector = Icons.Filled.Save, contentDescription = null)
                Text(if (state.isSaving) "Saving" else "Save habit")
            }
        }
    }
}
