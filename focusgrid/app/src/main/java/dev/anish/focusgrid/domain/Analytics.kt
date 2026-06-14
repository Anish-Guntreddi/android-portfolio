package dev.anish.focusgrid.domain

import java.time.LocalDate

data class SessionSpan(val date: LocalDate, val minutes: Long)

object Analytics {

    /**
     * Returns completion rate as a Double in [0.0, 1.0].
     * Returns 0.0 when dueCount == 0.
     */
    fun completionRate(dueCount: Int, completedCount: Int): Double {
        if (dueCount == 0) return 0.0
        return (completedCount.toDouble() / dueCount.toDouble()).coerceAtMost(1.0)
    }

    /**
     * Returns a map of [LocalDate] → total focus minutes for the last [lastNDays] days
     * ending at [today] (inclusive). Days with no sessions are zero-filled.
     * Exactly [lastNDays] entries are returned.
     */
    fun focusMinutesPerDay(
        sessions: List<SessionSpan>,
        lastNDays: Int,
        today: LocalDate,
    ): Map<LocalDate, Long> {
        val result = LinkedHashMap<LocalDate, Long>()
        for (i in (lastNDays - 1) downTo 0) {
            result[today.minusDays(i.toLong())] = 0L
        }
        for (session in sessions) {
            if (result.containsKey(session.date)) {
                result[session.date] = result[session.date]!! + session.minutes
            }
        }
        return result
    }
}
