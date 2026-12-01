package co.bitfuse.momentum.core.common

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/**
 * THE clock (tests replace it).
 *
 * Phase 8A FIX: v1 computed today as `currentTimeMillis() / 86_400_000`,
 * the day number in UTC. In Karachi (UTC+5) a check-in at 03:00 local time
 * is still "yesterday" in UTC, so it landed on the wrong day and broke the
 * streak. (The API's time lab, /lab/time, reproduces this bug.) A habit day
 * is a LOCAL date in the user's zone, and that's what the API stores.
 */
interface AppClock {
    fun currentTimeMillis(): Long

    /** The phone's time zone (the API keeps the same zone in the account settings). */
    fun zone(): ZoneId = ZoneId.systemDefault()

    /** Today, in the user's zone. */
    fun today(): LocalDate = Instant.ofEpochMilli(currentTimeMillis()).atZone(zone()).toLocalDate()

    /**
     * Today as a day number, for the domain code that counts in epoch days.
     * It's the epoch day OF THE LOCAL DATE (not of the UTC day), so it changes
     * at local midnight.
     */
    fun todayEpochDay(): Long = today().toEpochDay()
}

class SystemAppClock @Inject constructor() : AppClock {
    override fun currentTimeMillis(): Long = System.currentTimeMillis()
}
