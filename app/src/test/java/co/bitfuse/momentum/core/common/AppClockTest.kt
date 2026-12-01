package co.bitfuse.momentum.core.common

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Phase 8A: the v1 UTC-day bug, and its fix. The API's time lab
 * (/lab/time) shows the same case on the server side.
 */
class AppClockTest {
    private fun clockAt(instant: String, zone: String) = object : AppClock {
        override fun currentTimeMillis() = Instant.parse(instant).toEpochMilli()
        override fun zone(): ZoneId = ZoneId.of(zone)
    }

    @Test
    fun aCheckInAfterLocalMidnightIsOnTheLocalDay() {
        // 1 Dec, 01:30 in Karachi = 30 Nov, 20:30 UTC.
        val clock = clockAt("2026-11-30T20:30:00Z", "Asia/Karachi")

        assertEquals(LocalDate.of(2026, 12, 1), clock.today())
        assertEquals(LocalDate.of(2026, 12, 1).toEpochDay(), clock.todayEpochDay())
        // v1: currentTimeMillis() / 86_400_000 -> 30 Nov, the wrong day.
        val v1Day = clock.currentTimeMillis() / 86_400_000
        assertEquals(LocalDate.of(2026, 11, 30).toEpochDay(), v1Day)
    }

    @Test
    fun westOfUtcTheLocalDayIsBehind() {
        // 1 Dec, 02:00 UTC = 30 Nov, 21:00 in New York.
        assertEquals(LocalDate.of(2026, 11, 30), clockAt("2026-12-01T02:00:00Z", "America/New_York").today())
    }
}
