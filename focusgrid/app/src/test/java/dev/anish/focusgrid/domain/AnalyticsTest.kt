package dev.anish.focusgrid.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class AnalyticsTest {

    // ── completionRate ────────────────────────────────────────────────────────

    @Test
    fun `completionRate zero when dueCount is zero`() {
        assertEquals(0.0, Analytics.completionRate(0, 0), 0.0001)
    }

    @Test
    fun `completionRate fifty percent`() {
        assertEquals(0.5, Analytics.completionRate(4, 2), 0.0001)
    }

    @Test
    fun `completionRate one hundred percent`() {
        assertEquals(1.0, Analytics.completionRate(3, 3), 0.0001)
    }

    @Test
    fun `completionRate capped at 1 when completed exceeds due`() {
        assertEquals(1.0, Analytics.completionRate(2, 5), 0.0001)
    }

    // ── focusMinutesPerDay ────────────────────────────────────────────────────

    @Test
    fun `focusMinutesPerDay empty sessions returns all zeros`() {
        val today = LocalDate.of(2026, 1, 7)
        val result = Analytics.focusMinutesPerDay(emptyList(), 7, today)
        assertEquals(7, result.size)
        result.values.forEach { assertEquals(0L, it) }
    }

    @Test
    fun `focusMinutesPerDay returns exactly lastNDays entries ending at today`() {
        val today = LocalDate.of(2026, 1, 7)
        val result = Analytics.focusMinutesPerDay(emptyList(), 7, today)
        assertEquals(LocalDate.of(2026, 1, 1), result.keys.first())
        assertEquals(today, result.keys.last())
        assertEquals(7, result.size)
    }

    @Test
    fun `focusMinutesPerDay multi session same day sums correctly`() {
        val today = LocalDate.of(2026, 1, 7)
        val sessions = listOf(
            SessionSpan(today, 30L),
            SessionSpan(today, 45L),
        )
        val result = Analytics.focusMinutesPerDay(sessions, 7, today)
        assertEquals(75L, result[today])
    }

    @Test
    fun `focusMinutesPerDay sessions outside range are ignored`() {
        val today = LocalDate.of(2026, 1, 7)
        val sessions = listOf(
            SessionSpan(LocalDate.of(2025, 12, 31), 60L), // before range
            SessionSpan(today, 20L),
        )
        val result = Analytics.focusMinutesPerDay(sessions, 7, today)
        assertEquals(20L, result[today])
        // Days other than today should be zero
        result.filterKeys { it != today }.values.forEach { assertEquals(0L, it) }
    }

    @Test
    fun `focusMinutesPerDay lastNDays 1 returns only today`() {
        val today = LocalDate.of(2026, 1, 7)
        val sessions = listOf(SessionSpan(today, 25L))
        val result = Analytics.focusMinutesPerDay(sessions, 1, today)
        assertEquals(1, result.size)
        assertEquals(25L, result[today])
    }
}
