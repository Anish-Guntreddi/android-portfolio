package dev.anish.knowflow.domain

/**
 * Builds a safe FTS4 MATCH expression from raw user input. All characters with
 * FTS syntax meaning (quotes, parentheses, operators) are stripped so the user
 * cannot produce a malformed MATCH expression; the last token becomes a prefix
 * query. Returns "" when nothing searchable remains — callers must not pass ""
 * to MATCH.
 */
object FtsQuery {

    fun sanitize(raw: String): String {
        val cleaned = buildString(raw.length) {
            for (c in raw) append(if (c.isLetterOrDigit() || c.isWhitespace()) c else ' ')
        }
        val tokens = cleaned.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return ""
        return (tokens.dropLast(1) + (tokens.last() + "*")).joinToString(" ")
    }
}
