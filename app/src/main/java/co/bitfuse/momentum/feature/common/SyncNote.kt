package co.bitfuse.momentum.feature.common

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import co.bitfuse.momentum.domain.repository.SyncStatus

/**
 * Phase 8B: honesty about the SERVER's numbers.
 *
 * Streaks, the dashboard and badges are computed by the API. A check-in made
 * offline is on this phone at once, but the server's numbers only include it
 * after the next sync. Instead of pretending, the screens say so.
 * Shows nothing when everything is synced.
 */
@Composable
fun SyncNote(sync: SyncStatus?, modifier: Modifier = Modifier) {
    val text = when {
        sync == null -> return
        sync.pendingChanges == 1 -> "1 change isn't synced yet: these numbers will include it after the next sync."
        sync.pendingChanges > 1 -> "${sync.pendingChanges} changes aren't synced yet: these numbers will include them after the next sync."
        sync.lastSyncedAtMillis == null -> "Not synced yet: the numbers appear after the first sync."
        else -> return
    }
    Row(modifier = modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.CloudOff, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
