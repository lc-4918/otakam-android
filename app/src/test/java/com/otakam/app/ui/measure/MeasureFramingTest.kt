package com.otakam.app.ui.measure

import com.otakam.app.ui.measure.MeasureFraming.Area
import com.otakam.app.ui.measure.MeasureFraming.Plan
import org.junit.Assert.assertEquals
import org.junit.Test

class MeasureFramingTest {

    /** Un ecran de 400 x 800 dont la feuille recouvre le bas a partir de 600, marges deduites. */
    private val area = Area(left = 40f, top = 80f, right = 360f, bottom = 560f)

    @Test fun everythingVisible_theMapStays() {
        assertEquals(Plan.Stay, MeasureFraming.plan(listOf(100f to 200f, 300f to 500f), area))
    }

    @Test fun pointUnderTheSheet_theMapSlidesUpJustEnough() {
        // B a 620, sous la feuille : on remonte de 60, pas davantage.
        assertEquals(Plan.Pan(0f, -60f), MeasureFraming.plan(listOf(200f to 300f, 150f to 620f), area))
    }

    @Test fun pointUnderTheTopButtons_theMapSlidesDown() {
        assertEquals(Plan.Pan(0f, 30f), MeasureFraming.plan(listOf(200f to 50f, 200f to 400f), area))
    }

    @Test fun pointOffTheSides_theMapSlidesSideways() {
        assertEquals(Plan.Pan(30f, 0f), MeasureFraming.plan(listOf(10f to 300f, 200f to 300f), area))
        assertEquals(Plan.Pan(-40f, 0f), MeasureFraming.plan(listOf(400f to 300f, 200f to 300f), area))
    }

    @Test fun portionTallerThanTheArea_isFitted() {
        assertEquals(Plan.Fit, MeasureFraming.plan(listOf(200f to 0f, 200f to 700f), area))
    }

    @Test fun portionWiderThanTheArea_isFitted() {
        assertEquals(Plan.Fit, MeasureFraming.plan(listOf(0f to 300f, 400f to 300f), area))
    }

    @Test fun nothingToShow_orNoRoomLeft_theMapStays() {
        assertEquals(Plan.Stay, MeasureFraming.plan(emptyList(), area))
        assertEquals(Plan.Stay, MeasureFraming.plan(listOf(200f to 700f), Area(40f, 600f, 360f, 580f)))
    }
}
