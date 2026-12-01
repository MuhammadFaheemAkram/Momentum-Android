package co.bitfuse.momentum.feature.analytics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.bitfuse.momentum.core.designsystem.component.MetricCard
import co.bitfuse.momentum.core.designsystem.component.MomentumCard
import co.bitfuse.momentum.core.designsystem.component.SectionHeader
import co.bitfuse.momentum.feature.common.SyncNote

@Composable
fun AnalyticsScreen(
    viewModel: AnalyticsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val report = state.report

    if (state.isLoading && report.weeklyProgress.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = androidx.compose.ui.Alignment.Center,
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
            // Phase 8B: computed by the server (GET /analytics), cached for offline.
            SectionHeader(title = "Analytics", action = "From the server")
            SyncNote(state.sync)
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
                    title = "Completion rate",
                    value = "${(report.completionRate * 100).toInt()}%",
                    supportingText = "Habit average",
                    icon = Icons.Filled.CheckCircle,
                    modifier = Modifier.weight(1f),
                )
                MetricCard(
                    title = "Consistency",
                    value = report.consistencyScore.toInt().toString(),
                    supportingText = "Score",
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item {
            MomentumCard {
                Text(text = "Weekly progress", style = MaterialTheme.typography.titleLarge)
                WeeklyProgressChart(values = report.weeklyProgress.map { it.completionRate })
                Text(
                    text = report.weeklyReportText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(
                    title = "Current streak",
                    value = "${report.currentStreak}d",
                    supportingText = "Across habits",
                    icon = Icons.AutoMirrored.Filled.ShowChart,
                    modifier = Modifier.weight(1f),
                )
                MetricCard(
                    title = "Monthly pace",
                    value = report.monthlyCompletions.toString(),
                    supportingText = "Completions",
                    icon = Icons.Filled.BarChart,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(
                    title = "Top habit",
                    value = report.mostSuccessfulHabitTitle,
                    supportingText = "Best rate",
                    icon = Icons.Filled.CheckCircle,
                    modifier = Modifier.weight(1f),
                )
                MetricCard(
                    title = "Achievements",
                    value = report.achievementsText,
                    supportingText = "Unlocked",
                    icon = Icons.Filled.EmojiEvents,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item {
            MomentumCard {
                Text(text = "Weekly details", style = MaterialTheme.typography.titleLarge)
                report.weeklyProgress.forEach { day ->
                    Text(
                        text = "${day.label}: ${day.completionCount}/${day.scheduledCount} completions",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyProgressChart(values: List<Float>) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val track = MaterialTheme.colorScheme.surfaceVariant
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(168.dp),
    ) {
        if (values.isEmpty()) return@Canvas
        val gap = 10.dp.toPx()
        val barWidth = (size.width - gap * (values.size - 1)) / values.size
        values.forEachIndexed { index, value ->
            val x = index * (barWidth + gap)
            val barHeight = size.height * value
            drawRoundRect(
                color = track,
                topLeft = Offset(x, 0f),
                size = Size(barWidth, size.height),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
            )
            drawRoundRect(
                color = blendedColor(primary, secondary, value),
                topLeft = Offset(x, size.height - barHeight),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
            )
        }
    }
}

private fun blendedColor(
    primary: Color,
    secondary: Color,
    value: Float,
): Color = if (value > 0.8f) secondary else primary
