package com.example.momentum.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.momentum.core.designsystem.component.MomentumCard
import com.example.momentum.core.designsystem.component.SectionHeader
import com.example.momentum.core.designsystem.component.TimelineRow

@Composable
fun SearchScreen() {
    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            OutlinedTextField(
                value = "",
                onValueChange = {},
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                },
                label = { Text("Search habits, routines, goals, and badges") },
                singleLine = true,
            )
        }
        item {
            SectionHeader(title = "Suggested filters")
            MomentumCard {
                androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Habits", "Routines", "Goals", "Badges").forEach { label ->
                        AssistChip(onClick = {}, label = { Text(label) })
                    }
                }
            }
        }
        items(searchResults) { result ->
            MomentumCard {
                TimelineRow(
                    title = result.title,
                    supportingText = "${result.type} | ${result.detail}",
                    icon = result.icon,
                )
            }
        }
    }
}

private data class SearchResult(
    val title: String,
    val type: String,
    val detail: String,
    val icon: ImageVector,
)

private val searchResults = listOf(
    SearchResult("Morning walk", "Habit", "Health category", Icons.Filled.CheckCircle),
    SearchResult("Evening routine", "Routine", "3 planned steps", Icons.Filled.Repeat),
    SearchResult("Complete 20 habits", "Goal", "15 of 20 complete", Icons.Filled.Flag),
    SearchResult("7 Day Streak", "Badge", "Unlocked", Icons.Filled.EmojiEvents),
)
