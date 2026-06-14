package dev.anish.focusgrid.domain

import java.time.LocalDate

object RecurrenceEngine {

    /**
     * Returns the first [count] occurrence dates of [rule] anchored at [anchor],
     * on or after [from]. If [from] is before [anchor] it is treated as [anchor].
     */
    fun nextOccurrences(
        rule: RecurrenceRule,
        anchor: LocalDate,
        from: LocalDate,
        count: Int,
    ): List<LocalDate> {
        if (count <= 0) return emptyList()
        val start = if (from < anchor) anchor else from
        return when (rule) {
            is RecurrenceRule.Daily -> {
                require(rule.interval >= 1) { "Daily interval must be >= 1" }
                val results = mutableListOf<LocalDate>()
                // Find first k where anchor + k*interval >= start
                val daysDiff = java.time.temporal.ChronoUnit.DAYS.between(anchor, start)
                val k0 = if (daysDiff <= 0) 0L else {
                    (daysDiff + rule.interval - 1) / rule.interval
                }
                var k = k0
                while (results.size < count) {
                    results += anchor.plusDays(k * rule.interval)
                    k++
                }
                results
            }

            is RecurrenceRule.Weekly -> {
                require(rule.days.isNotEmpty()) { "Weekly days must not be empty" }
                val results = mutableListOf<LocalDate>()
                var candidate = start
                // We need to search week by week; iterate day by day is simple enough for count <= hundreds
                while (results.size < count) {
                    if (candidate.dayOfWeek in rule.days) {
                        results += candidate
                    }
                    candidate = candidate.plusDays(1)
                }
                results
            }

            is RecurrenceRule.Monthly -> {
                require(rule.dayOfMonth in 1..31) { "Monthly dayOfMonth must be in 1..31" }
                val results = mutableListOf<LocalDate>()
                // Start checking from anchor's month
                var month = anchor.withDayOfMonth(1)
                while (results.size < count) {
                    val candidate = month.withDayOfMonth(
                        minOf(rule.dayOfMonth, month.lengthOfMonth())
                    )
                    if (candidate >= anchor && candidate >= start) {
                        results += candidate
                    }
                    month = month.plusMonths(1)
                }
                results
            }
        }
    }

    /**
     * Returns true if [rule] anchored at [anchor] produces an occurrence on [date].
     */
    fun occursOn(rule: RecurrenceRule, anchor: LocalDate, date: LocalDate): Boolean {
        if (date < anchor) return false
        return when (rule) {
            is RecurrenceRule.Daily -> {
                require(rule.interval >= 1) { "Daily interval must be >= 1" }
                val diff = java.time.temporal.ChronoUnit.DAYS.between(anchor, date)
                diff % rule.interval == 0L
            }

            is RecurrenceRule.Weekly -> {
                require(rule.days.isNotEmpty()) { "Weekly days must not be empty" }
                date.dayOfWeek in rule.days
            }

            is RecurrenceRule.Monthly -> {
                require(rule.dayOfMonth in 1..31) { "Monthly dayOfMonth must be in 1..31" }
                val clamped = minOf(rule.dayOfMonth, date.lengthOfMonth())
                date.dayOfMonth == clamped
            }
        }
    }
}
