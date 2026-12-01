package co.bitfuse.momentum.core.sync

import kotlinx.serialization.json.JsonObject

/**
 * One offline edit, before it's written to the outbox (Phase 8A).
 *
 * Pure Kotlin (no Room, no Android), so MutationsTest checks it on the JVM.
 */
data class LocalMutation(
    val entity: String,
    /** UPSERT or DELETE. */
    val op: String,
    val key: Map<String, String>,
    /** The changed fields' values before the edit; null = a new row. */
    val base: JsonObject?,
    val fields: JsonObject,
)

/**
 * Building mutations by DIFFING a row before and after an edit.
 *
 *   before  {"title": "Walk", "color": "#047C7A", ...}
 *   after   {"title": "Run",  "color": "#047C7A", ...}
 *   ->      base {"title": "Walk"}   fields {"title": "Run"}
 *
 * Only the CHANGED fields travel. That's what lets the server merge two
 * devices field by field (backend Phase 5): this phone renamed the habit,
 * the tablet changed its colour, both edits survive. Sending every field
 * would make the tablet's colour look like "this phone set the colour back".
 *
 * `base` is the value this phone had BEFORE the edit, which, if an earlier
 * edit of the same row is still queued, is that earlier edit's result. The
 * server applies a push in order, so the second edit's base matches the
 * first edit's outcome, and the phone never conflicts with itself.
 */
object Mutations {
    const val UPSERT = "UPSERT"
    const val DELETE = "DELETE"

    /** A new row ([before] null), or an edit. null when nothing changed: nothing to send. */
    fun upsert(entity: String, key: Map<String, String>, before: JsonObject?, after: JsonObject): LocalMutation? {
        if (before == null) {
            return LocalMutation(entity, UPSERT, key, base = null, fields = after)
        }
        val changedNames = after.keys.filter { name -> after[name] != before[name] }
        if (changedNames.isEmpty()) return null
        return LocalMutation(
            entity = entity,
            op = UPSERT,
            key = key,
            base = JsonObject(changedNames.associateWith { before.getValue(it) }),
            fields = JsonObject(changedNames.associateWith { after.getValue(it) }),
        )
    }

    /**
     * A delete. `base` = the row as this phone last saw it: for a check-in the
     * server compares it, and if another device changed the check-in
     * meanwhile, the undo loses (CONFLICT CHANGED_SINCE, backend Phase 5).
     */
    fun delete(entity: String, key: Map<String, String>, before: JsonObject?): LocalMutation =
        LocalMutation(entity, DELETE, key, base = before, fields = JsonObject(emptyMap()))
}
