package dev.anish.knowflow.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FtsQueryTest {

    @Test
    fun `normal tokens get prefix star on last`() {
        assertEquals("hello wor*", FtsQuery.sanitize("hello wor"))
    }

    @Test
    fun `double quote cannot reach the match expression`() {
        assertEquals("a*", FtsQuery.sanitize("\"a"))
        assertEquals("", FtsQuery.sanitize("\""))
    }

    @Test
    fun `fts syntax characters are stripped`() {
        // '*', '(', ')', '-', ':' all become separators; remaining letter
        // tokens form a valid expression
        assertEquals("cat dog*", FtsQuery.sanitize("cat*() -dog:"))
        assertEquals("title note*", FtsQuery.sanitize("title:note"))
    }

    @Test
    fun `pure punctuation yields empty`() {
        assertEquals("", FtsQuery.sanitize("!!! *() -"))
    }

    @Test
    fun `blank input yields empty`() {
        assertEquals("", FtsQuery.sanitize("   "))
    }

    @Test
    fun `unicode letters survive`() {
        assertEquals("日本語*", FtsQuery.sanitize("日本語"))
    }
}
