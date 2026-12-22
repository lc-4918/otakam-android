package com.otakam.app.poi

import com.otakam.app.domain.model.PoiCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SwimmingSpotsTest {

    private val spot = SwimmingSpots.parse(sequenceOf("La Pavera\t40.043058\t-3.553648")).single()
    private val cell = PoiCells.of(spot.lon, spot.lat)

    @Test fun `une ligne donne un lieu de baignade`() {
        assertEquals("La Pavera", spot.label)
        assertEquals(PoiCategory.SWIMMING, spot.category)
        assertEquals(40.043058, spot.lat, 0.0)
        assertEquals(-3.553648, spot.lon, 0.0)
    }

    @Test fun `une ligne illisible est ignoree`() {
        assertTrue(SwimmingSpots.parse(sequenceOf("", "Presa\tx\t-3.5", "Presa\t40.0")).toList().isEmpty())
    }

    @Test fun `seules les cellules regardees en montrent`() {
        assertEquals(listOf(spot), SwimmingSpots.addTo(emptyList(), listOf(spot), setOf(cell)))
        assertTrue(SwimmingSpots.addTo(emptyList(), listOf(spot), emptySet()).isEmpty())
    }

    @Test fun `un lieu deja connu d'OpenStreetMap ne se pose qu'une fois`() {
        val samePlace = spot.copy(uuid = "osm:node/1", label = "")
        val bar = spot.copy(uuid = "osm:node/2", category = PoiCategory.BARS)
        assertEquals(listOf(spot, bar), SwimmingSpots.addTo(listOf(samePlace, bar), listOf(spot), setOf(cell)))
    }

    /** L'index livre : chaque ligne se lit, en Espagne (Canaries comprises), et aucun identifiant ne se repete. */
    @Test fun `l'index embarque est complet`() {
        val lines = File("src/main/assets/${SwimmingSpots.ASSET}").readLines()
        val spots = SwimmingSpots.parse(lines.asSequence())
        assertEquals(lines.size, spots.size)
        assertTrue(spots.size > 500)
        assertEquals(spots.size, spots.distinctBy { it.uuid }.size)
        assertTrue(spots.all { it.lat in 27.0..44.0 && it.lon in -18.5..4.5 })
    }
}
