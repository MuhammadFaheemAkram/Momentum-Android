package co.bitfuse.momentum.core.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * The Kotlin port must give EXACTLY the API's ranks: the phone computes them
 * offline, the server stores them. The vector below is copied from the API's
 * tests/test_ranks.py (test_known_ranks).
 */
class RanksTest {
    @Test
    fun matchesTheServersTestVector() {
        val vector = listOf(
            Triple(null, null, "V"),
            Triple("V", null, "l"), // (31 + 62 + 1) / 2 = 47 -> "l": a half rounds UP
            Triple(null, "V", "G"),
            Triple("V", "l", "d"),
            Triple("V", "W", "VV"),
            Triple("V", "W5", "W"),
            Triple("z", null, "zV"),
            Triple("VV", "VW", "VVV"),
            Triple("1", "2", "1V"),
        )
        for ((before, after, expected) in vector) {
            assertEquals("between $before and $after", expected, Ranks.rankBetween(before, after))
        }
    }

    @Test
    fun aNewListMatchesTheServer() {
        // test_a_new_list: ranks_for(5) == ["V", "l", "t", "x", "z"]
        val ranks = mutableListOf<String>()
        repeat(5) { ranks += Ranks.rankBetween(ranks.lastOrNull(), null) }
        assertEquals(listOf("V", "l", "t", "x", "z"), ranks)
    }

    @Test
    fun invalidRanks() {
        assertFalse(Ranks.isValid(""))
        assertFalse(Ranks.isValid("V0"))
        assertFalse(Ranks.isValid("V-1"))
        assertFalse(Ranks.isValid("x".repeat(65)))
    }

    @Test
    fun anySequenceOfInsertsKeepsTheOrder() {
        // The API's Hypothesis property, with a seeded random instead.
        val random = Random(1)
        repeat(200) {
            val ranks = mutableListOf<String>()
            repeat(random.nextInt(1, 80)) {
                val index = random.nextInt(ranks.size + 1)
                val rank = Ranks.rankBetween(ranks.getOrNull(index - 1), ranks.getOrNull(index))
                assertTrue(Ranks.isValid(rank))
                ranks.add(index, rank)
            }
            assertEquals(ranks.sorted(), ranks)
            assertEquals(ranks.size, ranks.toSet().size)
        }
    }

    @Test
    fun movingOneItemChangesOneRank() {
        // Plan the day moved from last to first: only ITS rank changes (one mutation).
        val before = listOf("V", "l", "t", "x")
        val newOrder = listOf("x", "V", "l", "t") // the item ranked "x" is now first
        val after = Ranks.reassign(newOrder)

        assertEquals(listOf("V", "l", "t"), after.drop(1))
        assertTrue(after[0] < "V")
        assertEquals(1, after.zip(newOrder).count { (new, old) -> new != old })
        assertEquals(after.sorted(), after)
        assertEquals(before.size, after.size)
    }

    @Test
    fun newItemsGetRanksBetweenTheirNeighbours() {
        val after = Ranks.reassign(listOf("V", null, "l", null))
        assertEquals("V", after[0])
        assertEquals("l", after[2])
        assertEquals(after.sorted(), after)
        assertEquals(4, after.toSet().size)
    }
}
