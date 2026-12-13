package com.tunturo.app.data.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Les cas de reference de la bibliotheque fractional-indexing : les memes que FractionalKeyTests.java (serveur)
 * et fractional-key.spec.ts (site), pour que l'application, le serveur et le site rangent pareil.
 */
class FractionalKeyTest {

    private fun expectBetween(before: String?, after: String?, expected: String) {
        assertEquals("$before / $after", expected, FractionalKey.between(before, after))
    }

    @Test fun `matches the reference cases`() {
        expectBetween(null, null, "a0")
        expectBetween(null, "a0", "Zz")
        expectBetween(null, "Zz", "Zy")
        expectBetween("a0", null, "a1")
        expectBetween("a1", null, "a2")
        expectBetween("a0", "a1", "a0V")
        expectBetween("a1", "a2", "a1V")
        expectBetween("a0V", "a1", "a0l")
        expectBetween("Zz", "a0", "ZzV")
        expectBetween("Zz", "a1", "a0")
        expectBetween(null, "Y00", "Xzzz")
        expectBetween("bzz", null, "c000")
        expectBetween("a0", "a0V", "a0G")
        expectBetween("a0", "a0G", "a08")
        expectBetween("b125", "b129", "b127")
        expectBetween("a0", "a1V", "a1")
        expectBetween("Zz", "a01", "a0")
        expectBetween(null, "a0V", "a0")
        expectBetween(null, "b999", "b99")
        expectBetween(null, "A000000000000000000000000001", "A000000000000000000000000000V")
        expectBetween("zzzzzzzzzzzzzzzzzzzzzzzzzzy", null, "zzzzzzzzzzzzzzzzzzzzzzzzzzz")
        expectBetween("zzzzzzzzzzzzzzzzzzzzzzzzzzz", null, "zzzzzzzzzzzzzzzzzzzzzzzzzzzV")
    }

    @Test fun `refuses invalid keys and reversed bounds`() {
        assertThrows(IllegalArgumentException::class.java) { FractionalKey.between(null, "A00000000000000000000000000") }
        assertThrows(IllegalArgumentException::class.java) { FractionalKey.between("a00", null) }
        assertThrows(IllegalArgumentException::class.java) { FractionalKey.between("a00", "a1") }
        assertThrows(IllegalArgumentException::class.java) { FractionalKey.between("0", "1") }
        assertThrows(IllegalArgumentException::class.java) { FractionalKey.between("a1", "a0") }
        assertTrue(FractionalKey.isValid("a0"))
        assertTrue(FractionalKey.isValid("a0V"))
        assertFalse(FractionalKey.isValid("a00"))
        assertFalse(FractionalKey.isValid("a-"))
        assertFalse(FractionalKey.isValid(""))
        assertFalse(FractionalKey.isValid(null))
    }

    @Test fun `appending a thousand times stays short`() {
        var key: String? = null
        repeat(1000) {
            val next = FractionalKey.between(key, null)
            key?.let { assertTrue(next > it) }
            key = next
        }
        assertTrue(key!!.length <= 3)
    }

    /** Le pire cas : toujours au meme endroit. Il tient sous la longueur maximale bien au-dela d'un usage reel. */
    @Test fun `inserting a thousand times at the same place stays under the maximum`() {
        val first = FractionalKey.between(null, null)
        val last = FractionalKey.between(first, null)
        val keys = mutableListOf(first, last)
        var upper = last
        repeat(1000) {
            val key = FractionalKey.between(first, upper)
            assertTrue(key > first && key < upper)
            keys.add(key)
            upper = key
        }
        assertTrue(keys.all { FractionalKey.isValid(it) })
        assertTrue(keys.maxOf { it.length } <= FractionalKey.MAX_LENGTH)
    }

    @Test fun `sequence gives increasing valid keys`() {
        val keys = FractionalKey.sequence(200)
        assertEquals(200, keys.size)
        assertEquals("a0", keys.first())
        assertEquals(keys.sorted(), keys)
        assertEquals(keys.size, keys.toSet().size)
        assertTrue(keys.all { FractionalKey.isValid(it) })
    }
}
