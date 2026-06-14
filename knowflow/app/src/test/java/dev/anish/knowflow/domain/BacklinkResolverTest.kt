package dev.anish.knowflow.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class BacklinkResolverTest {

    private val welcome = NoteRef(1, "Welcome", listOf("Markdown Tips", "Project Ideas"))
    private val ideas = NoteRef(2, "Project Ideas", listOf("Markdown Tips"))
    private val tips = NoteRef(3, "Markdown Tips", emptyList())
    private val all = listOf(welcome, ideas, tips)

    @Test
    fun `notes linking to target are returned`() {
        assertEquals(listOf(welcome, ideas), BacklinkResolver.resolve(all, tips))
    }

    @Test
    fun `matching is case-insensitive`() {
        val shouter = NoteRef(4, "Shouter", listOf("MARKDOWN TIPS"))
        assertEquals(listOf(shouter), BacklinkResolver.resolve(listOf(shouter, tips), tips))
    }

    @Test
    fun `target is never its own backlink`() {
        val selfLinker = NoteRef(5, "Loop", listOf("Loop"))
        assertEquals(emptyList<NoteRef>(), BacklinkResolver.resolve(listOf(selfLinker), selfLinker))
    }

    @Test
    fun `no links yields empty result`() {
        assertEquals(emptyList<NoteRef>(), BacklinkResolver.resolve(all, welcome))
    }

    @Test
    fun `blank target title yields empty result`() {
        val blank = NoteRef(6, "  ", emptyList())
        assertEquals(emptyList<NoteRef>(), BacklinkResolver.resolve(all, blank))
    }
}
