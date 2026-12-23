package com.otakam.app.data.publication

import org.junit.Assert.assertEquals
import org.junit.Test

class HiddenAuthorsTest {
    @Test fun `an author is hidden once, then shown again`() {
        val hidden = HiddenAuthors.hide(HiddenAuthors.hide(HiddenAuthors.hide("", "alice"), "bob, le grand"), "alice")
        assertEquals(listOf("alice", "bob, le grand"), HiddenAuthors.parse(hidden))
        assertEquals(listOf("bob, le grand"), HiddenAuthors.parse(HiddenAuthors.show(hidden, "alice")))
        assertEquals("", HiddenAuthors.show("alice", "alice"))
    }

    @Test fun `nothing stored or a blank author hides nobody`() {
        assertEquals(emptyList<String>(), HiddenAuthors.parse(""))
        assertEquals("alice", HiddenAuthors.hide("alice", " "))
    }
}
