package co.bitfuse.momentum.core.sync

/**
 * FRACTIONAL INDEXING (Phase 8A): the Kotlin port of the API's app/domain/ranks.py.
 *
 * Routine items are ordered by a string `rank`. To move an item, give it a
 * rank that sorts BETWEEN its new neighbours; no other item changes. So two
 * phones that move DIFFERENT items offline both keep their move after the
 * sync (v1's sortOrder 0, 1, 2 renumbered every item in between, and the
 * two renumberings conflicted).
 *
 *   rankBetween(null, null)  -> "V"   the first item
 *   rankBetween("V", null)   -> "l"   append
 *   rankBetween(null, "V")   -> "G"   prepend
 *   rankBetween("V", "W")    -> "VV"  no digit between V and W: one level deeper
 *
 * The digits are base 62 (0-9, A-Z, a-z), which sort in this order as plain
 * bytes. Kotlin's String.compareTo compares UTF-16 code units: for these
 * ASCII characters that's the same byte order as the server's COLLATE "C".
 *
 * It must give EXACTLY the server's answers (the phone computes ranks
 * offline, the server checks and stores them): RanksTest uses the API's
 * own test vector from tests/test_ranks.py.
 */
object Ranks {
    const val DIGITS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"
    private const val BASE = 62
    private const val MAX_RANK_LENGTH = 64

    /** Non-empty, only base-62 digits, and not ending in "0" ("V" and "V0" would be the same place). */
    fun isValid(rank: String): Boolean =
        rank.length in 1..MAX_RANK_LENGTH &&
            rank.all { it in DIGITS } &&
            !rank.endsWith("0")

    /** A rank strictly between [before] and [after]; null = the start / the end of the list. */
    fun rankBetween(before: String?, after: String?): String {
        require(before == null || isValid(before)) { "Invalid rank: $before" }
        require(after == null || isValid(after)) { "Invalid rank: $after" }
        if (before != null && after != null) {
            require(before < after) { "$before must sort before $after" }
        }
        return midpoint(before ?: "", after)
    }

    /** The base-62 fractions 0.low and 0.high ("" = 0, null = 1). */
    private fun midpoint(low: String, high: String?): String {
        if (high != null) {
            // Skip the common prefix: between "VAx" and "VAz" is "VA" + between "x" and "z".
            var shared = 0
            while (shared < high.length && (if (shared < low.length) low[shared] else '0') == high[shared]) {
                shared += 1
            }
            if (shared > 0) {
                return high.substring(0, shared) + midpoint(low.drop(shared), high.substring(shared))
            }
        }
        val lowDigit = if (low.isNotEmpty()) DIGITS.indexOf(low[0]) else 0
        val highDigit = if (high != null) DIGITS.indexOf(high[0]) else BASE
        if (highDigit - lowDigit > 1) {
            // Room for a digit in between: the middle one, a half rounding UP (as the server does).
            return DIGITS[(lowDigit + highDigit + 1) / 2].toString()
        }
        // Neighbouring digits (like V and W).
        if (high != null && high.length > 1) {
            // high is longer (e.g. "W5"): its first digit alone ("W") already sorts below it.
            return high[0].toString()
        }
        // Keep low's digit and look for room one level deeper.
        return DIGITS[lowDigit].toString() + midpoint(low.drop(1), null)
    }

    /**
     * Ranks for a list in a NEW order, changing as few items as possible
     * (used when the user reorders, or adds and removes items, in one edit).
     *
     * The items whose current ranks are already in increasing order along the
     * new list (the LONGEST INCREASING SUBSEQUENCE) keep their ranks; only the
     * others get a new rank between their neighbours. Moving one item up or
     * down therefore changes exactly ONE rank: one mutation, one row on the
     * server, and another phone's move of a different item survives the sync.
     *
     * [current]: each item's rank in the new order, or null for a new item.
     */
    fun reassign(current: List<String?>): List<String> {
        val keep = longestIncreasing(current)
        val result = arrayOfNulls<String>(current.size)
        for (index in current.indices) {
            if (index in keep) result[index] = current[index]
        }
        var previous: String? = null
        for (index in current.indices) {
            if (result[index] == null) {
                val nextKept = (index + 1 until current.size).firstOrNull { it in keep }?.let { current[it] }
                result[index] = rankBetween(previous, nextKept)
            }
            previous = result[index]
        }
        return result.map { it!! }
    }

    /** Indices of one longest strictly increasing run of non-null ranks (O(n²): routines have ~10 items). */
    private fun longestIncreasing(ranks: List<String?>): Set<Int> {
        val length = IntArray(ranks.size)
        val previousIndex = IntArray(ranks.size) { -1 }
        var best = -1
        for (index in ranks.indices) {
            val rank = ranks[index] ?: continue
            length[index] = 1
            for (earlier in 0 until index) {
                val earlierRank = ranks[earlier] ?: continue
                if (earlierRank < rank && length[earlier] + 1 > length[index]) {
                    length[index] = length[earlier] + 1
                    previousIndex[index] = earlier
                }
            }
            if (best == -1 || length[index] > length[best]) best = index
        }
        val kept = mutableSetOf<Int>()
        var cursor = best
        while (cursor != -1) {
            kept += cursor
            cursor = previousIndex[cursor]
        }
        return kept
    }
}
