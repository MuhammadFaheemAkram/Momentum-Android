package com.example.momentum.core.worker

import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderDelayCalculatorTest {
    private val calculator = ReminderDelayCalculator()
    private val utc = TimeZone.getTimeZone("UTC")

    @Test
    fun calculatesDelayForLaterToday() {
        val now = millisAt(hour = 8, minute = 0)

        val delay = calculator.calculateInitialDelayMillis(
            hour = 9,
            minute = 30,
            nowMillis = now,
            timeZone = utc,
        )

        assertEquals(90 * 60 * 1000L, delay)
    }

    @Test
    fun rollsReminderToTomorrowWhenTimeHasPassed() {
        val now = millisAt(hour = 22, minute = 0)

        val delay = calculator.calculateInitialDelayMillis(
            hour = 21,
            minute = 0,
            nowMillis = now,
            timeZone = utc,
        )

        assertEquals(23 * 60 * 60 * 1000L, delay)
    }

    private fun millisAt(
        hour: Int,
        minute: Int,
    ): Long =
        Calendar.getInstance(utc).apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.JUNE)
            set(Calendar.DAY_OF_MONTH, 16)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
}
