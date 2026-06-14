package dev.anish.knowflow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MarkdownExportTest {

    private fun roundTrip(note: ExportedNote) {
        assertEquals(note, MarkdownExport.fromMarkdown(MarkdownExport.toMarkdown(note)))
    }

    @Test
    fun `basic note round-trips`() {
        roundTrip(
            ExportedNote(
                title = "Welcome",
                body = "# Hello\n\nSome **markdown** here.",
                tags = listOf("guide", "intro"),
                createdAt = 1700000000000,
                updatedAt = 1700000001000,
                isFavorite = true,
            )
        )
    }

    @Test
    fun `body containing frontmatter delimiter round-trips`() {
        roundTrip(
            ExportedNote(
                title = "Tricky",
                body = "---\ntitle: fake\n---\nreal body continues",
                tags = emptyList(),
                createdAt = 1,
                updatedAt = 2,
                isFavorite = false,
            )
        )
    }

    @Test
    fun `title with comma newline and backslash round-trips`() {
        roundTrip(
            ExportedNote(
                title = "a,b\\c\nd",
                body = "body",
                tags = listOf("x,y", "z\\w"),
                createdAt = 0,
                updatedAt = 0,
                isFavorite = false,
            )
        )
    }

    @Test
    fun `empty body and no tags round-trips`() {
        roundTrip(
            ExportedNote("Empty", "", emptyList(), 5, 5, false)
        )
    }

    @Test
    fun `unicode content round-trips`() {
        roundTrip(
            ExportedNote("日本語 🎌", "körper мысли 🤖", listOf("ünïcode"), 9, 9, true)
        )
    }

    @Test
    fun `crlf line endings in body are preserved byte-exact`() {
        roundTrip(
            ExportedNote("Windows", "line1\r\nline2\r\nline3", emptyList(), 1, 2, false)
        )
    }

    @Test
    fun `leading and trailing spaces in title and tags are preserved`() {
        roundTrip(
            ExportedNote("  padded title  ", "body", listOf("  spaced tag  "), 1, 2, false)
        )
    }

    @Test
    fun `carriage return inside title is preserved`() {
        roundTrip(
            ExportedNote("a\rb", "body", emptyList(), 1, 2, false)
        )
    }

    @Test
    fun `text without frontmatter returns null`() {
        assertNull(MarkdownExport.fromMarkdown("just a plain file"))
    }

    @Test
    fun `unclosed frontmatter returns null`() {
        assertNull(MarkdownExport.fromMarkdown("---\ntitle: x\nno closing"))
    }

    @Test
    fun `missing title returns null`() {
        assertNull(MarkdownExport.fromMarkdown("---\ntags: a\n---\nbody"))
    }
}
