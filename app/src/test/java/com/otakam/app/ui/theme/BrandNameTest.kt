package com.otakam.app.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Le nom "Otakam" s'affiche toujours dans sa police (Outfit), jusque dans les phrases ; le titre du menu
 * lateral vaut "Otakam" par defaut, anciens titres par defaut compris.
 */
class BrandNameTest {

    @Test fun `chaque occurrence du nom prend sa police, quelle que soit sa casse`() {
        val text = brandedText("Ouvrez Otakam puis otakam, et OTAKAM.")
        val ranges = text.spanStyles.filter { it.item == BrandNameStyle }.map { it.start to it.end }
        assertEquals(listOf(7 to 13, 19 to 25, 30 to 36), ranges)
        assertEquals("Ouvrez Otakam puis otakam, et OTAKAM.", text.text)
    }

    @Test fun `un texte sans le nom reste sans style`() {
        assertTrue(brandedText("Bibliothèque").spanStyles.isEmpty())
    }

    @Test fun `le nom seul est entierement dans sa police`() {
        val text = brandedText(BrandName)
        assertEquals(listOf(0 to BrandName.length), text.spanStyles.map { it.start to it.end })
    }
}
