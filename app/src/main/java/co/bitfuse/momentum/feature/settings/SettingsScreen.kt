package co.bitfuse.momentum.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.bitfuse.momentum.core.designsystem.component.MomentumCard
import co.bitfuse.momentum.core.designsystem.component.SectionHeader
import co.bitfuse.momentum.core.designsystem.component.TimelineRow

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = state.settings

    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SectionHeader(title = "Settings", action = "DataStore")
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
            MomentumCard {
                SettingSwitchRow(
                    title = "Dark mode",
                    description = "Persisted theme preference.",
                    icon = Icons.Filled.DarkMode,
                    checked = settings.darkModeEnabled,
                    onCheckedChange = viewModel::setDarkMode,
                )
                SettingSwitchRow(
                    title = "Dynamic color",
                    description = "Use Android system colors when available.",
                    icon = Icons.Filled.Palette,
                    checked = settings.dynamicColorEnabled,
                    onCheckedChange = viewModel::setDynamicColor,
                )
                SettingSwitchRow(
                    title = "Notifications",
                    description = "On this phone: habit reminders and the local daily summary.",
                    icon = Icons.Filled.Notifications,
                    checked = settings.notificationsEnabled,
                    onCheckedChange = viewModel::setNotifications,
                )
            }
        }
        item {
            SectionHeader(title = "Reminder preferences")
            MomentumCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TimelineRow(
                        title = "Default reminder",
                        supportingText = state.reminderTimeLabel,
                        icon = Icons.Filled.Schedule,
                        modifier = Modifier.weight(1f),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = { viewModel.shiftReminder(-15) }) {
                            Icon(imageVector = Icons.Filled.Remove, contentDescription = "Earlier reminder")
                        }
                        IconButton(onClick = { viewModel.shiftReminder(15) }) {
                            Icon(imageVector = Icons.Filled.RestartAlt, contentDescription = "Later reminder")
                        }
                    }
                }
            }
        }
        item {
            // Phase 8B: the server's settings, synced like any row (works offline too).
            SectionHeader(title = "Account (synced)")
            val account = state.account
            MomentumCard {
                if (account == null) {
                    Text("Shown after the first sync.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    SettingSwitchRow(
                        title = "Week starts on Sunday",
                        description = "Weekly goals and weekly habits count from this day.",
                        icon = Icons.Filled.Schedule,
                        checked = account.weekStart == 7,
                        onCheckedChange = viewModel::setWeekStartsOnSunday,
                    )
                    SettingSwitchRow(
                        title = "Server notifications",
                        description = "Pushes from the server: daily summary, missed habits, badges.",
                        icon = Icons.Filled.Notifications,
                        checked = account.notificationsEnabled,
                        onCheckedChange = viewModel::setServerNotifications,
                    )
                    SettingSwitchRow(
                        title = "Daily summary",
                        description = "At ${account.dailySummaryTime} in ${account.timeZone} (the zone follows this phone).",
                        icon = Icons.Filled.Info,
                        checked = account.dailySummaryEnabled,
                        onCheckedChange = viewModel::setDailySummary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.shiftDailySummary(-30) }) { Text("Summary 30 min earlier") }
                        OutlinedButton(onClick = { viewModel.shiftDailySummary(30) }) { Text("Later") }
                    }
                }
            }
        }
        item {
            SectionHeader(title = "Account and sync")
            MomentumCard {
                // Phase 8A: the real sync (replaces the "backup simulation").
                TimelineRow(
                    title = "Sync",
                    supportingText = state.syncLabel,
                    icon = Icons.Filled.CloudSync,
                )
                state.sync.lastError?.let { error ->
                    Text(text = error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = viewModel::syncNow) {
                        Icon(imageVector = Icons.Filled.CloudSync, contentDescription = null)
                        Text("Sync now")
                    }
                    OutlinedButton(onClick = viewModel::requestLogout, enabled = !state.isLoggingOut) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Text(if (state.isLoggingOut) "Logging out..." else "Log out")
                    }
                }
            }
            if (state.confirmLogout) {
                AlertDialog(
                    onDismissRequest = viewModel::dismissLogout,
                    title = { Text("Log out?") },
                    text = {
                        Text(
                            "${state.syncLabel}. Logging out tries one last sync; anything it can't send " +
                                "(no network) is lost from this phone.",
                        )
                    },
                    confirmButton = { TextButton(onClick = viewModel::confirmLogout) { Text("Log out") } },
                    dismissButton = { TextButton(onClick = viewModel::dismissLogout) { Text("Stay") } },
                )
            }
        }
        item {
            SectionHeader(title = "Maintenance")
            MomentumCard {
                TimelineRow(
                    title = "Reset progress",
                    supportingText = "Reserved for a confirmed destructive flow in a later polish pass.",
                    icon = Icons.Filled.RestartAlt,
                )
                TimelineRow(
                    title = "About Momentum",
                    supportingText = "Open-source Android habit and productivity sample.",
                    icon = Icons.Filled.Info,
                )
                AssistChip(onClick = {}, label = { Text("Version 1.0 Phase 8A") })
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    description: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
