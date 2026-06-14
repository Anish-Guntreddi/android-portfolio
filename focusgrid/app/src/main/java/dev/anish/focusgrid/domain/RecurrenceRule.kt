package dev.anish.focusgrid.domain

import java.time.DayOfWeek

sealed interface RecurrenceRule {

    data class Daily(val interval: Int) : RecurrenceRule
    data class Weekly(val days: Set<DayOfWeek>) : RecurrenceRule
    data class Monthly(val dayOfMonth: Int) : RecurrenceRule

    fun encode(): String = when (this) {
        is Daily -> "D:$interval"
        is Weekly -> "W:${days.sortedBy { it.value }.joinToString(",") { it.name.take(3) }}"
        is Monthly -> "M:$dayOfMonth"
    }

    companion object {
        fun decode(encoded: String): RecurrenceRule {
            val colon = encoded.indexOf(':')
            require(colon > 0) { "Invalid encoded rule: $encoded" }
            val type = encoded.substring(0, colon)
            val value = encoded.substring(colon + 1)
            return when (type) {
                "D" -> Daily(value.toInt())
                "W" -> Weekly(
                    value.split(",").map { token ->
                        DayOfWeek.entries.first { it.name.take(3) == token }
                    }.toSet()
                )
                "M" -> Monthly(value.toInt())
                else -> error("Unknown rule type: $type")
            }
        }
    }
}
