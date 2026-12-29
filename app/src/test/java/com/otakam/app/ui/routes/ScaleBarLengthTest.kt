package com.otakam.app.ui.routes

import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** La barre d'echelle : sa longueur a l'ecran, au sol, vaut la distance qu'elle annonce. */
class ScaleBarLengthTest {

    /** Metres par dp sur la carte (tuiles de 512 dp), sans passer par MapLibre. */
    private fun metersPerDp(latitude: Double, zoom: Double) = 40_075_016.686 / 512 * cos(latitude * PI / 180) / 2.0.pow(zoom)

    @Test fun `bar length on the ground matches its label at every zoom`() {
        for (zoom in 3..20) {
            val ground = metersPerDp(44.565, zoom.toDouble())
            val (distance, width) = scaleBarLength(144.dp, ground)
            assertEquals("zoom $zoom", distance, width.value * ground, distance * 0.001)
            assertTrue("zoom $zoom", width <= 144.dp)
        }
    }

    /** Embrun, zoom 18,31 : l'application annoncait 50 m la ou le site mesurait un peu moins de 17 m. */
    @Test fun `street view announces twenty meters and not fifty`() {
        val (distance, width) = scaleBarLength(144.dp, metersPerDp(44.565, 18.31))
        assertEquals(20.0, distance, 0.0)
        assertEquals(116f, width.value, 2f)
    }
}
