package dev.anish.knowflow.domain

/** A note as represented in an exported markdown file. */
data class ExportedNote(
    val title: String,
    val body: String,
    val tags: List<String>,
    val createdAt: Long,
    val updatedAt: Long,
    val isFavorite: Boolean,
)

/**
 * Serializes notes to markdown files with a YAML-style frontmatter block and
 * parses them back. The round-trip is lossless: field values are escaped
 * (backslash, newline, carriage return, comma), the body is preserved
 * byte-for-byte (including \r\n line endings), and the frontmatter block is
 * only the one opened at character 0 and closed by the first following `---`
 * line — bodies containing `---` lines survive.
 */
object MarkdownExport {

    private const val DELIMITER = "---"

    fun toMarkdown(note: ExportedNote): String = buildString {
        appendLine(DELIMITER)
        appendLine("title: ${escape(note.title)}")
        appendLine("tags: ${note.tags.joinToString(",") { escape(it) }}")
        appendLine("createdAt: ${note.createdAt}")
        appendLine("updatedAt: ${note.updatedAt}")
        appendLine("favorite: ${note.isFavorite}")
        appendLine(DELIMITER)
        append(note.body)
    }

    fun fromMarkdown(text: String): ExportedNote? {
        val firstNl = text.indexOf('\n')
        if (firstNl == -1) return null
        if (text.substring(0, firstNl).removeSuffix("\r") != DELIMITER) return null

        val fields = mutableMapOf<String, String>()
        var pos = firstNl + 1
        var bodyStart = -1
        while (pos <= text.length) {
            val nl = text.indexOf('\n', pos)
            val rawLine = if (nl == -1) text.substring(pos) else text.substring(pos, nl)
            val line = rawLine.removeSuffix("\r")
            if (line == DELIMITER) {
                bodyStart = if (nl == -1) text.length else nl + 1
                break
            }
            val sep = line.indexOf(':')
            // Exactly one space follows the colon in our format; anything beyond
            // it (including further leading spaces) belongs to the value.
            if (sep > 0) {
                fields[line.substring(0, sep).trim()] = line.substring(sep + 1).removePrefix(" ")
            }
            if (nl == -1) return null // EOF without closing delimiter
            pos = nl + 1
        }
        if (bodyStart == -1) return null

        val title = fields["title"]?.let(::unescape) ?: return null
        return ExportedNote(
            title = title,
            body = text.substring(bodyStart),
            tags = fields["tags"].orEmpty()
                .split(',')
                .map(::unescape)
                .filter { it.isNotEmpty() },
            createdAt = fields["createdAt"]?.trim()?.toLongOrNull() ?: 0L,
            updatedAt = fields["updatedAt"]?.trim()?.toLongOrNull() ?: 0L,
            isFavorite = fields["favorite"]?.trim()?.toBooleanStrictOrNull() ?: false,
        )
    }

    // Escape characters that would corrupt field parsing: backslash, newlines, comma (tags).
    private fun escape(value: String): String = value
        .replace("\\", "\\\\")
        .replace("\r", "\\r")
        .replace("\n", "\\n")
        .replace(",", "\\c")

    private fun unescape(value: String): String {
        val sb = StringBuilder(value.length)
        var i = 0
        while (i < value.length) {
            val c = value[i]
            if (c == '\\' && i + 1 < value.length) {
                when (value[i + 1]) {
                    '\\' -> { sb.append('\\'); i += 2 }
                    'r' -> { sb.append('\r'); i += 2 }
                    'n' -> { sb.append('\n'); i += 2 }
                    'c' -> { sb.append(','); i += 2 }
                    else -> { sb.append(c); i++ }
                }
            } else {
                sb.append(c); i++
            }
        }
        return sb.toString()
    }
}
