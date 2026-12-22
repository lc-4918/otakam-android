package com.otakam.app.ui.tour

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TourPlacementTest {
    private fun place(hole: Rect?, height: Int = 200, bottom: Int = 780) = TourPlacement.bubble(
        hole, width = 340, height = height, screenWidth = 400, top = 30, bottom = bottom, gap = 14, sideMargin = 12, tailMargin = 28,
    )

    @Test fun `au-dessus de l'element quand la place y est`() {
        val bubble = place(Rect(330f, 600f, 390f, 660f))
        assertEquals(TourPlacement.Side.ABOVE, bubble.side)
        assertEquals(600 - 14 - 200, bubble.top)
        // Contre le bord droit, la pointe reste dans la bulle.
        assertEquals(400 - 12 - 340, bubble.left)
        assertEquals(360 - 48, bubble.left + bubble.tailX - 48)
    }

    @Test fun `en dessous sinon`() {
        val bubble = place(Rect(10f, 40f, 60f, 90f))
        assertEquals(TourPlacement.Side.BELOW, bubble.side)
        assertEquals(90 + 14, bubble.top)
        assertEquals(12, bubble.left)
        assertTrue(bubble.tailX >= 28)
    }

    @Test fun `sur un ecran trop bas, du cote le plus grand et jamais hors de l'ecran`() {
        val low = place(Rect(10f, 150f, 200f, 340f), bottom = 350)
        assertEquals(TourPlacement.Side.OVER, low.side)
        assertEquals(30, low.top)
        val high = place(Rect(10f, 40f, 200f, 200f), bottom = 350)
        assertEquals(350 - 200, high.top)
    }

    @Test fun `au milieu quand l'element n'est pas a l'ecran`() {
        val bubble = place(null)
        assertEquals(30, bubble.left)
        assertEquals(30 + (780 - 30 - 200) / 2, bubble.top)
    }
}
