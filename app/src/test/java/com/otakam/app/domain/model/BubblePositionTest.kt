package com.otakam.app.domain.model

import com.otakam.app.data.db.SettingsEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class BubblePositionTest {
    /** La cle est persistee en base (settings.bubblePosition) : la changer casserait les reglages. */
    @Test fun `chaque position a une cle stable et unique`() {
        val keys = BubblePosition.entries.map { it.key }
        assertEquals(keys.size, keys.toSet().size)
        assertEquals("auto", BubblePosition.AUTO.key)
        assertEquals("bottom_right", BubblePosition.BOTTOM_RIGHT.key)
        assertEquals(10, BubblePosition.entries.size)     // AUTO + grille 3x3
    }

    /** Defaut d'une installation neuve : AUTO depuis la base 102 (2026-12-15), le seul placement hors
     *  premium. La cle est verifiee telle quelle : BubblePosition.of retombe silencieusement sur AUTO, et
     *  une cle mal ecrite dans SettingsEntity passerait sinon inapercue. */
    @Test fun `le defaut des reglages est auto`() {
        assertEquals("auto", SettingsEntity().bubblePosition)
        assertEquals(BubblePosition.AUTO, BubblePosition.of(SettingsEntity().bubblePosition))
    }

    @Test fun `of retrouve chaque position par sa cle`() {
        BubblePosition.entries.forEach { assertEquals(it, BubblePosition.of(it.key)) }
    }

    /** Valeur inconnue ou absente : on retombe sur AUTO plutot que de planter (base d'une version future,
     *  reglage jamais ecrit, ou valeur corrompue). */
    @Test fun `of retombe sur AUTO si la cle est inconnue ou nulle`() {
        assertEquals(BubblePosition.AUTO, BubblePosition.of(null))
        assertEquals(BubblePosition.AUTO, BubblePosition.of(""))
        assertEquals(BubblePosition.AUTO, BubblePosition.of("nord-nord-ouest"))
        assertEquals(BubblePosition.AUTO, BubblePosition.of("TOP_LEFT"))   // casse differente
    }
}
