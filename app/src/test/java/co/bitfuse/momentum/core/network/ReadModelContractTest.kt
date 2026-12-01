package co.bitfuse.momentum.core.network

import co.bitfuse.momentum.core.network.dto.AchievementDto
import co.bitfuse.momentum.core.network.dto.AnalyticsDto
import co.bitfuse.momentum.core.network.dto.CalendarDto
import co.bitfuse.momentum.core.network.dto.DashboardDto
import co.bitfuse.momentum.core.network.dto.GoalProgressHolderDto
import co.bitfuse.momentum.core.network.dto.HabitStatsHolderDto
import co.bitfuse.momentum.core.network.dto.NotificationDto
import co.bitfuse.momentum.core.network.dto.SearchResultDto
import co.bitfuse.momentum.core.network.dto.SettingsRecordDto
import co.bitfuse.momentum.di.NetworkModule
import co.bitfuse.momentum.domain.model.DayState
import kotlinx.serialization.builtins.ListSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase 8B CONTRACT TESTS: the read endpoints' REAL answers, recorded on
 * 2026-12-01 from the running API (demo account) into
 * app/src/test/resources/api/, decoded with the app's own Json and DTOs.
 */
class ReadModelContractTest {
    private val json = NetworkModule.provideJson()

    private fun read(name: String): String =
        checkNotNull(javaClass.classLoader?.getResource("api/$name")) { "Missing fixture $name" }.readText()

    @Test
    fun habitsCarryTheServersScheduleAwareStats() {
        val habits = json.decodeFromString(ListSerializer(HabitStatsHolderDto.serializer()), read("habits.json"))

        assertEquals(5, habits.size)
        assertTrue(habits.all { it.stats.streakUnit in setOf("DAYS", "WEEKS") })
        // A Mon/Wed/Fri habit on a Tuesday (1 Dec 2026) isn't due: the server's verdict, by schedule.
        assertTrue(habits.any { !it.stats.dueToday })
        assertTrue(habits.any { it.stats.currentStreak > 0 })
    }

    @Test
    fun theDashboardAndAnalyticsDecode() {
        val dashboard = json.decodeFromString(DashboardDto.serializer(), read("dashboard.json"))
        assertEquals("2026-12-01", dashboard.date)
        assertEquals(7, dashboard.last7Days.size)
        assertEquals(dashboard.date, dashboard.last7Days.last().date) // oldest first, ending today
        assertTrue(dashboard.today.done <= dashboard.today.due)

        val analytics = json.decodeFromString(AnalyticsDto.serializer(), read("analytics.json"))
        // ONE consistency formula: the dashboard and analytics agree.
        assertEquals(dashboard.consistency, analytics.consistency)
    }

    @Test
    fun badgesCarryProgress() {
        val badges = json.decodeFromString(ListSerializer(AchievementDto.serializer()), read("achievements.json"))
        assertTrue(badges.isNotEmpty())
        assertTrue(badges.all { it.progress <= it.threshold })
        assertTrue(badges.filter { it.unlocked }.all { it.unlockedAt != null })
    }

    @Test
    fun goalsCarryTheCurrentWindow() {
        val goals = json.decodeFromString(ListSerializer(GoalProgressHolderDto.serializer()), read("goals.json"))
        assertEquals(3, goals.size)
        assertTrue(goals.all { it.progress.periodStart <= it.progress.periodEnd })
    }

    @Test
    fun aCalendarIsWholeWeeksWithKnownStates() {
        val calendar = json.decodeFromString(CalendarDto.serializer(), read("calendar.json"))
        assertEquals(0, calendar.days.size % 7)
        assertEquals(42, calendar.days.size) // weeks=6
        // Every state the server sends is one the app knows (no silent NOT_DUE fallbacks).
        assertTrue(calendar.days.all { day -> DayState.entries.any { it.name == day.state } })
        assertTrue(calendar.days.any { it.state == "FUTURE" })
    }

    @Test
    fun notificationsSearchAndSettingsDecode() {
        val notifications = json.decodeFromString(ListSerializer(NotificationDto.serializer()), read("notifications.json"))
        assertTrue(notifications.all { it.kind in setOf("DAILY_SUMMARY", "MISSED_HABITS", "ACHIEVEMENT") })

        val hits = json.decodeFromString(ListSerializer(SearchResultDto.serializer()), read("search.json"))
        assertTrue(hits.any { it.kind == "HABIT" } && hits.any { it.kind == "GOAL" })

        val settings = json.decodeFromString(SettingsRecordDto.serializer(), read("settings.json"))
        assertEquals("Asia/Karachi", settings.timeZone)
    }
}
