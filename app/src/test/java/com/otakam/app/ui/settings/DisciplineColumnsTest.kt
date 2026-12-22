package com.otakam.app.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Test

/** Les disciplines par rangee, a l'import et a la fin d'un enregistrement : aucun mot ne se coupe au milieu. */
class DisciplineColumnsTest {
    private fun columns(longestWord: Float, available: Float = 260f) =
        disciplineColumns(longestWord, available, spacingPx = 4f, cellPaddingPx = 2f)

    @Test fun `des libelles courts tiennent sur une rangee`() = assertEquals(5, columns(40f))

    @Test fun `un mot plus large qu'une case passe a trois, deux puis une par rangee`() {
        assertEquals(3, columns(60f))
        assertEquals(2, columns(100f))
        assertEquals(1, columns(200f))
    }

    @Test fun `la limite est la largeur exacte de la case`() {
        // (260 - 4 x 4) / 5 - 2 x 2 = 44,8
        assertEquals(5, columns(44.8f))
        assertEquals(3, columns(44.9f))
    }

    @Test fun `un libelle se coupe aux espaces et apres un trait d'union`() {
        assertEquals(listOf("Bicicleta", "de", "montaña"), unbreakableParts("Bicicleta de montaña"))
        assertEquals(listOf("Mendi-", "ibilaldia"), unbreakableParts("Mendi-ibilaldia"))
    }
}
