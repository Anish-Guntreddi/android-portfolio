package dev.anish.focusgrid.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class RecurrenceEngineTest {

    // ── Golden fixtures ───────────────────────────────────────────────────────

    // Fixture 1: Daily(1), anchor 2026-01-01, from 2026-01-01, count 3 → [01-01, 01-02, 01-03]
    @Test
    fun `fixture1 daily1 from anchor count3`() {
        val result = RecurrenceEngine.nextOccurrences(
            rule = RecurrenceRule.Daily(1),
            anchor = LocalDate.of(2026, 1, 1),
            from = LocalDate.of(2026, 1, 1),
            count = 3,
        )
        assertEquals(
            listOf(
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 1, 2),
                LocalDate.of(2026, 1, 3),
            ),
            result,
        )
    }

    // Fixture 2: Daily(3), anchor 2026-01-01, from 2026-01-05, count 3 → [01-07, 01-10, 01-13]
    @Test
    fun `fixture2 daily3 from 2026-01-05 count3 grid stays anchored`() {
        val result = RecurrenceEngine.nextOccurrences(
            rule = RecurrenceRule.Daily(3),
            anchor = LocalDate.of(2026, 1, 1),
            from = LocalDate.of(2026, 1, 5),
            count = 3,
        )
        assertEquals(
            listOf(
                LocalDate.of(2026, 1, 7),
                LocalDate.of(2026, 1, 10),
                LocalDate.of(2026, 1, 13),
            ),
            result,
        )
    }

    // Fixture 3: Weekly({MON,FRI}), anchor Thu 2026-01-01, from 2026-01-01, count 4
    //            → [01-02 Fri, 01-05 Mon, 01-09 Fri, 01-12 Mon]
    @Test
    fun `fixture3 weekly monFri anchor thu 2026-01-01 count4`() {
        val result = RecurrenceEngine.nextOccurrences(
            rule = RecurrenceRule.Weekly(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)),
            anchor = LocalDate.of(2026, 1, 1),
            from = LocalDate.of(2026, 1, 1),
            count = 4,
        )
        assertEquals(
            listOf(
                LocalDate.of(2026, 1, 2),
                LocalDate.of(2026, 1, 5),
                LocalDate.of(2026, 1, 9),
                LocalDate.of(2026, 1, 12),
            ),
            result,
        )
    }

    // Fixture 4: Monthly(31), anchor 2026-01-31, from 2026-02-01, count 4
    //            → [02-28, 03-31, 04-30, 05-31]  (clamping)
    @Test
    fun `fixture4 monthly31 anchor 2026-01-31 from 2026-02-01 count4 clamping`() {
        val result = RecurrenceEngine.nextOccurrences(
            rule = RecurrenceRule.Monthly(31),
            anchor = LocalDate.of(2026, 1, 31),
            from = LocalDate.of(2026, 2, 1),
            count = 4,
        )
        assertEquals(
            listOf(
                LocalDate.of(2026, 2, 28),
                LocalDate.of(2026, 3, 31),
                LocalDate.of(2026, 4, 30),
                LocalDate.of(2026, 5, 31),
            ),
            result,
        )
    }

    // Fixture 5: Monthly(31) in leap year 2028: from 2028-02-01, anchor 2028-01-31, count 1
    //            → [2028-02-29]
    @Test
    fun `fixture5 monthly31 leapYear2028 from 2028-02-01 count1`() {
        val result = RecurrenceEngine.nextOccurrences(
            rule = RecurrenceRule.Monthly(31),
            anchor = LocalDate.of(2028, 1, 31),
            from = LocalDate.of(2028, 2, 1),
            count = 1,
        )
        assertEquals(
            listOf(LocalDate.of(2028, 2, 29)),
            result,
        )
    }

    // Fixture 6: Daily(2), from BEFORE anchor (from 2025-12-01, anchor 2026-01-01), count 2
    //            → [01-01, 01-03]
    @Test
    fun `fixture6 daily2 from before anchor count2`() {
        val result = RecurrenceEngine.nextOccurrences(
            rule = RecurrenceRule.Daily(2),
            anchor = LocalDate.of(2026, 1, 1),
            from = LocalDate.of(2025, 12, 1),
            count = 2,
        )
        assertEquals(
            listOf(
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 1, 3),
            ),
            result,
        )
    }

    // Fixture 7: occursOn: Daily(3) anchor 01-01 → true for 01-04, false for 01-05
    @Test
    fun `fixture7 occursOn daily3 anchor 2026-01-01`() {
        val rule = RecurrenceRule.Daily(3)
        val anchor = LocalDate.of(2026, 1, 1)
        assertTrue(RecurrenceEngine.occursOn(rule, anchor, LocalDate.of(2026, 1, 4)))
        assertFalse(RecurrenceEngine.occursOn(rule, anchor, LocalDate.of(2026, 1, 5)))
    }

    // Fixture 8: Weekly occursOn date before anchor → false
    @Test
    fun `fixture8 weekly occursOn date before anchor returns false`() {
        val rule = RecurrenceRule.Weekly(setOf(DayOfWeek.MONDAY))
        val anchor = LocalDate.of(2026, 1, 5) // Monday
        assertFalse(RecurrenceEngine.occursOn(rule, anchor, LocalDate.of(2026, 1, 4)))
    }

    // Fixture 9: encode/decode round-trip for all three rule types
    @Test
    fun `fixture9 encode decode roundtrip all three types`() {
        val daily = RecurrenceRule.Daily(3)
        assertEquals(daily, RecurrenceRule.decode(daily.encode()))

        val weekly = RecurrenceRule.Weekly(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY))
        assertEquals(weekly, RecurrenceRule.decode(weekly.encode()))

        val monthly = RecurrenceRule.Monthly(31)
        assertEquals(monthly, RecurrenceRule.decode(monthly.encode()))
    }

    // Fixture 10: Daily(0) and Weekly(emptySet()) and Monthly(0) → IllegalArgumentException
    @Test(expected = IllegalArgumentException::class)
    fun `fixture10a daily0 throws IllegalArgumentException`() {
        RecurrenceEngine.nextOccurrences(
            rule = RecurrenceRule.Daily(0),
            anchor = LocalDate.of(2026, 1, 1),
            from = LocalDate.of(2026, 1, 1),
            count = 1,
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `fixture10b weeklyEmptySet throws IllegalArgumentException`() {
        RecurrenceEngine.nextOccurrences(
            rule = RecurrenceRule.Weekly(emptySet()),
            anchor = LocalDate.of(2026, 1, 1),
            from = LocalDate.of(2026, 1, 1),
            count = 1,
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `fixture10c monthly0 throws IllegalArgumentException`() {
        RecurrenceEngine.nextOccurrences(
            rule = RecurrenceRule.Monthly(0),
            anchor = LocalDate.of(2026, 1, 1),
            from = LocalDate.of(2026, 1, 1),
            count = 1,
        )
    }

    // ── Additional edge-case tests ────────────────────────────────────────────

    @Test
    fun `count zero returns empty list`() {
        val result = RecurrenceEngine.nextOccurrences(
            rule = RecurrenceRule.Daily(1),
            anchor = LocalDate.of(2026, 1, 1),
            from = LocalDate.of(2026, 1, 1),
            count = 0,
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun `occursOn daily anchor itself is true`() {
        val rule = RecurrenceRule.Daily(1)
        val anchor = LocalDate.of(2026, 1, 1)
        assertTrue(RecurrenceEngine.occursOn(rule, anchor, anchor))
    }

    @Test
    fun `occursOn monthly clamps to month length`() {
        val rule = RecurrenceRule.Monthly(31)
        val anchor = LocalDate.of(2026, 1, 31)
        // April has 30 days, so day 31 clamped to 30
        assertTrue(RecurrenceEngine.occursOn(rule, anchor, LocalDate.of(2026, 4, 30)))
        assertFalse(RecurrenceEngine.occursOn(rule, anchor, LocalDate.of(2026, 4, 29)))
    }
}
