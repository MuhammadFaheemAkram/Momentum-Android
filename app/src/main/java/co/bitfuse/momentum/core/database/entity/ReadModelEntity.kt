package co.bitfuse.momentum.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Phase 8B: the server's READ MODELS, cached as JSON (Room v3).
 *
 * The API computes streaks, rates, the dashboard, analytics, badge
 * progress and calendars (backend Phases 2, 3 and 6) with rules the phone
 * would otherwise have to copy, and keep copying. The phone stores the
 * last answer of each endpoint here, so every screen opens instantly and
 * works offline, showing "as of the last sync".
 *
 *   key      "habits", "dashboard", "analytics", "achievements", "goals",
 *            "notifications", "calendar:<habitId>"
 *   etag     the response's ETag: the next request sends If-None-Match,
 *            and an unchanged answer comes back as an empty 304 (backend Phase 4)
 *   json     the body, decoded when read (core/readmodel/ReadModelStore.kt)
 */
@Entity(tableName = "read_models")
data class ReadModelEntity(
    @PrimaryKey val key: String,
    val etag: String?,
    val json: String,
    val fetchedAtMillis: Long,
)
