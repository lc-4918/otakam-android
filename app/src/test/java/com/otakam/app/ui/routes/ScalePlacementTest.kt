package com.otakam.app.ui.routes

import org.junit.Assert.assertEquals
import org.junit.Test

/** L'echelle ne se pose jamais sur la colonne de boutons de gauche (mesures relevees sur le S10e, 2026-12-24). */
class ScalePlacementTest {
    private val insets = MapInsetsState().apply {
        leftButtonsBottomPx = 1149
        leftButtonsRightPx = 168
    }

    private fun scaleStart() = insets.scaleStartPx(screenHeightPx = 2280, rowPx = 168, marginPx = 48, gapPx = 24)

    @Test fun `sans rien en bas, l'echelle reste au bord`() {
        assertEquals(48, scaleStart())
    }

    @Test fun `montee a hauteur des boutons par le tableau de bord, elle passe a leur droite`() {
        insets.dashboardPx = 1190
        assertEquals(192, scaleStart())
    }

    @Test fun `juste sous le dernier bouton, elle reste au bord`() {
        insets.dashboardPx = 2280 - 168 - 1149
        assertEquals(48, scaleStart())
        insets.dashboardPx += 1
        assertEquals(192, scaleStart())
    }

    @Test fun `une colonne plus courte la laisse au bord malgre le tableau de bord`() {
        insets.leftButtonsBottomPx = 285
        insets.dashboardPx = 1190
        assertEquals(48, scaleStart())
    }
}
