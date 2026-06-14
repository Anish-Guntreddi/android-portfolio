package dev.anish.knowflow.domain

/**
 * Extracts [[wiki-link]] targets from markdown.
 *
 * Rules:
 *  - `[[Title]]` -> "Title", `[[Title|alias]]` -> "Title" (target before the pipe)
 *  - Inner whitespace is trimmed; blank targets and unclosed brackets are ignored
 *  - Links inside fenced code blocks (```...```) and inline code spans (`...`) are ignored
 *  - Results are deduplicated case-insensitively, first-seen casing wins, order preserved
 */
object WikiLinkParser {

    private val LINK_REGEX = Regex("""\[\[([^\[\]]+)]]""")

    fun extractLinks(body: String): List<String> {
        val searchable = stripCodeRegions(body)
        val seen = LinkedHashMap<String, String>()
        for (match in LINK_REGEX.findAll(searchable)) {
            val target = match.groupValues[1].substringBefore('|').trim()
            if (target.isEmpty()) continue
            seen.putIfAbsent(target.lowercase(), target)
        }
        return seen.values.toList()
    }

    /**
     * Replaces fenced code blocks and inline code spans with spaces so that link
     * positions outside code are unaffected. A fence is a line starting with ```
     * and runs to the next fence line (or end of text if unclosed).
     */
    private fun stripCodeRegions(body: String): String {
        val sb = StringBuilder(body.length)
        var inFence = false
        for (line in body.lineSequence()) {
            val isFenceDelimiter = line.trimStart().startsWith("```")
            if (isFenceDelimiter) {
                inFence = !inFence
                sb.append(" ".repeat(line.length)).append('\n')
                continue
            }
            if (inFence) {
                sb.append(" ".repeat(line.length)).append('\n')
            } else {
                sb.append(stripInlineCode(line)).append('\n')
            }
        }
        return sb.toString()
    }

    /**
     * Blanks inline code spans. Per CommonMark, a span opened by a run of N
     * backticks is closed only by the next run of exactly N backticks, so
     * `` `[[x]]` `` and ``` ``[[x]]`` ``` are both code.
     */
    private fun stripInlineCode(line: String): String {
        val chars = line.toCharArray()
        var i = 0
        while (i < chars.size) {
            if (chars[i] != '`') {
                i++
                continue
            }
            var openEnd = i
            while (openEnd + 1 < chars.size && chars[openEnd + 1] == '`') openEnd++
            val runLen = openEnd - i + 1

            var j = openEnd + 1
            var closeEnd = -1
            while (j < chars.size) {
                if (chars[j] == '`') {
                    var k = j
                    while (k + 1 < chars.size && chars[k + 1] == '`') k++
                    if (k - j + 1 == runLen) {
                        closeEnd = k
                        break
                    }
                    j = k + 1
                } else {
                    j++
                }
            }
            if (closeEnd == -1) {
                i = openEnd + 1 // no matching close — literal backticks
            } else {
                for (m in i..closeEnd) chars[m] = ' '
                i = closeEnd + 1
            }
        }
        return String(chars)
    }
}
