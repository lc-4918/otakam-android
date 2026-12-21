package com.otakam.app.ui.components

import com.otakam.app.ui.routes.MapInsetsState
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Un cadrage degage la premiere rangee de boutons en haut et la colonne sur les cotes, et non toute la colonne en
 * haut (retour de Luc du 21/12/2026 : 792 px pris en haut, 345 px laisses au trajet).
 */
class FitFrameTest {

    @Test fun `the top of a framing is the first row of buttons, not the whole column`() {
        val insets = MapInsetsState()
        insets.topControlsPx = 792
        insets.topRowBottomPx = 300
        assertEquals(300, insets.framingTopPx(statusBarPx = 117))
        // Avant la mesure des boutons : la barre de statut.
        assertEquals(117, MapInsetsState().framingTopPx(statusBarPx = 117))
    }

    @Test fun `the sides clear the button column, the margin staying the minimum`() {
        assertEquals(170 + FitFrame.ColumnGapPx, FitFrame.sidePx(170))
        assertEquals(FitMarginPx, FitFrame.sidePx(40))
        assertEquals(FitMarginPx, FitFrame.sidePx(0))
    }
}
