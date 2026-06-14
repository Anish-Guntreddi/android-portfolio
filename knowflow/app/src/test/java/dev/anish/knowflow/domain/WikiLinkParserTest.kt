package dev.anish.knowflow.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class WikiLinkParserTest {

    @Test
    fun `simple link is extracted`() {
        assertEquals(listOf("Project Ideas"), WikiLinkParser.extractLinks("See [[Project Ideas]] for more."))
    }

    @Test
    fun `aliased link returns target before pipe`() {
        assertEquals(listOf("Project Ideas"), WikiLinkParser.extractLinks("See [[Project Ideas|my ideas]]."))
    }

    @Test
    fun `inner whitespace is trimmed`() {
        assertEquals(listOf("Project Ideas"), WikiLinkParser.extractLinks("[[  Project Ideas  ]]"))
    }

    @Test
    fun `multiple links preserve order`() {
        assertEquals(
            listOf("Alpha", "Beta", "Gamma"),
            WikiLinkParser.extractLinks("[[Alpha]] then [[Beta]] then [[Gamma]]")
        )
    }

    @Test
    fun `duplicates dedupe case-insensitively keeping first casing`() {
        assertEquals(
            listOf("Alpha"),
            WikiLinkParser.extractLinks("[[Alpha]] and again [[alpha]] and [[ALPHA]]")
        )
    }

    @Test
    fun `empty link is ignored`() {
        assertEquals(emptyList<String>(), WikiLinkParser.extractLinks("[[]] and [[   ]]"))
    }

    @Test
    fun `unclosed link is ignored`() {
        assertEquals(emptyList<String>(), WikiLinkParser.extractLinks("[[not closed"))
    }

    @Test
    fun `link inside fenced code block is ignored`() {
        val body = """
            Before
            ```
            [[Hidden]]
            ```
            [[Visible]]
        """.trimIndent()
        assertEquals(listOf("Visible"), WikiLinkParser.extractLinks(body))
    }

    @Test
    fun `link inside inline code span is ignored`() {
        assertEquals(
            listOf("Visible"),
            WikiLinkParser.extractLinks("Use `[[Hidden]]` syntax to link to [[Visible]]")
        )
    }

    @Test
    fun `unclosed fence suppresses links to end of text`() {
        val body = "```\n[[Hidden]]\n[[Also Hidden]]"
        assertEquals(emptyList<String>(), WikiLinkParser.extractLinks(body))
    }

    @Test
    fun `fence with language tag still counts as fence`() {
        val body = "```kotlin\nval x = \"[[Hidden]]\"\n```\n[[Visible]]"
        assertEquals(listOf("Visible"), WikiLinkParser.extractLinks(body))
    }

    @Test
    fun `link inside double-backtick code span is ignored`() {
        assertEquals(
            listOf("Visible"),
            WikiLinkParser.extractLinks("``[[Hidden]]`` and [[Visible]]")
        )
    }

    @Test
    fun `double-backtick span containing single backtick still hides link`() {
        assertEquals(
            listOf("Visible"),
            WikiLinkParser.extractLinks("`` ` [[Hidden]] `` then [[Visible]]")
        )
    }

    @Test
    fun `unpaired backtick does not swallow rest of line`() {
        assertEquals(listOf("Visible"), WikiLinkParser.extractLinks("a stray ` here [[Visible]]"))
    }

    @Test
    fun `nested brackets do not match`() {
        // [[A[[B]] — inner content contains '[', regex rejects; the well-formed [[B]] portion matches
        assertEquals(listOf("B"), WikiLinkParser.extractLinks("[[A[[B]]"))
    }

    @Test
    fun `empty body yields no links`() {
        assertEquals(emptyList<String>(), WikiLinkParser.extractLinks(""))
    }
}
