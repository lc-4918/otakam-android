package com.otakam.app.ui.components

import com.otakam.app.domain.model.TrackPoint
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** L'apercu de la retouche, tel que la carte le recoit : un objet par role, filtre par "kind". */
@RunWith(RobolectricTestRunner::class)
class EditOverlayTest {

    private val line = listOf(TrackPoint(6.0, 45.0), TrackPoint(6.01, 45.0))

    private fun kinds(overlay: EditOverlay): List<String> {
        val features = JSONObject(overlay.toGeoJson()).getJSONArray("features")
        return (0 until features.length()).map { features.getJSONObject(it).getJSONObject("properties").getString("kind") }
    }

    @Test fun `un apercu sans rien a montrer est vide`() {
        assertTrue(EditOverlay().isEmpty)
        // Une jonction d'un seul point n'a rien a dessiner.
        assertTrue(EditOverlay(bridge = listOf(line[0])).isEmpty)
        assertFalse(EditOverlay(starts = listOf(line[0])).isEmpty)
    }

    @Test fun `chaque role porte son kind`() {
        val overlay = EditOverlay(
            directionLines = listOf(line), starts = listOf(line.first()), ends = listOf(line.last()),
            partLines = listOf(line), partColor = "#2F9E44", bridge = line, bridgeEnds = line,
        )
        assertEquals(
            listOf("dir", "part", "bridge", "start", "end", "joint", "joint"),
            kinds(overlay),
        )
    }

    /** La couleur du second morceau voyage avec lui : c'est celle qu'il prendra une fois coupe. */
    @Test fun `le second morceau porte sa future couleur`() {
        val json = JSONObject(EditOverlay(partLines = listOf(line), partColor = "#9C36B5").toGeoJson())
        val props = json.getJSONArray("features").getJSONObject(0).getJSONObject("properties")
        assertEquals("#9C36B5", props.getString("color"))
    }

    @Test fun `une ligne d'un seul point n'est pas emise`() {
        assertEquals(emptyList<String>(), kinds(EditOverlay(directionLines = listOf(listOf(line[0])))))
    }
}
