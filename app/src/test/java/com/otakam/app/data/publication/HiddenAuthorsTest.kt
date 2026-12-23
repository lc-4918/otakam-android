package com.otakam.app.data.publication

import org.junit.Assert.assertEquals
import org.junit.Test

class HiddenAuthorsTest {
    private val alice = HiddenAuthor("id-a", "alice")
    private val bob = HiddenAuthor("id-b", "bob")

    @Test fun `an author is hidden once, then shown again`() {
        val hidden = HiddenAuthors.hide(HiddenAuthors.hide(HiddenAuthors.hide("", alice), bob), alice)
        assertEquals(listOf(alice, bob), HiddenAuthors.parse(hidden))
        assertEquals(listOf(bob), HiddenAuthors.parse(HiddenAuthors.show(hidden, alice)))
        assertEquals("", HiddenAuthors.show(HiddenAuthors.hide("", alice), alice))
    }

    /** Renomme, c'est le meme auteur ; un autre qui reprend son ancien pseudonyme ne l'est pas. */
    @Test fun `the identifier decides, not the name`() {
        val hidden = HiddenAuthors.hide("", alice)
        assertEquals(hidden, HiddenAuthors.hide(hidden, alice.copy(name = "alice2")))
        assertEquals(2, HiddenAuthors.parse(HiddenAuthors.hide(hidden, HiddenAuthor("id-c", "alice"))).size)
    }

    @Test fun `without an identifier the name is used`() {
        val unidentified = HiddenAuthor("", "alice")
        val hidden = HiddenAuthors.hide("", unidentified)
        assertEquals(listOf(unidentified), HiddenAuthors.parse(hidden))
        assertEquals(hidden, HiddenAuthors.hide(hidden, unidentified))
    }

    @Test fun `nothing stored or a blank author hides nobody`() {
        assertEquals(emptyList<HiddenAuthor>(), HiddenAuthors.parse(""))
        assertEquals("", HiddenAuthors.hide("", HiddenAuthor("id-a", " ")))
    }
}
