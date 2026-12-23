package com.otakam.app.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Le titre de groupe de l'onglet Carte, d'apres l'element de liste en tete. */
class GroupTitleAtTest {
    private val starts = listOf(1 to "Boutons", 5 to "GPS")

    private fun titleAt(index: Int, offset: Int) = groupTitleAt(index, offset, starts, barHeightPx = 26f)

    @Test fun `avant le premier groupe, aucun titre`() = assertNull(titleAt(0, 100))

    @Test fun `le titre encore visible n'est pas repete`() = assertNull(titleAt(1, 25))

    @Test fun `le titre passe sous la barre prend le relais`() = assertEquals("Boutons", titleAt(1, 26))

    @Test fun `au milieu d'un groupe, son titre reste`() = assertEquals("Boutons", titleAt(4, 0))

    @Test fun `le groupe suivant remplace le precedent`() = assertEquals("GPS", titleAt(6, 0))
}
