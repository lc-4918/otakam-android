package com.otakam.app.poi

import com.otakam.app.domain.model.PoiCategory
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Le serveur Otakam d'abord, les instances publiques en secours, et jamais l'un pour l'autre a tort. */
class OsmPoiServerTest {
    private val cell = PoiCells.of(13.4, 52.5)
    private val categories = setOf(PoiCategory.BARS)
    private val cafe = """{"elements":[{"type":"way","id":7,"lat":52.51,"lon":13.41,"tags":{"amenity":"cafe"}}]}"""
    private val fromPublic = Overpass.Fetched(emptyList(), failed = true)
    private var publicBudgets = mutableListOf<Int?>()

    private fun fetch(
        body: String?, base: String = "", wanted: Set<PoiCategory> = categories, budgetMs: Int? = 30_000,
    ) = runBlocking {
        OsmPoiServer.fetch(base, cell, wanted, budgetMs, askServer = { body }, askPublic = { publicBudgets += it; fromPublic })
    }

    @Test fun `a covered cell never reaches a public server`() {
        assertEquals(listOf("osm:way/7"), fetch(cafe).pois.map { it.uuid })
        assertTrue(publicBudgets.isEmpty())
    }

    @Test fun `a covered and empty cell is an answer`() {
        assertEquals(Overpass.Fetched(emptyList(), failed = false), fetch("""{"elements":[]}"""))
        assertTrue(publicBudgets.isEmpty())
    }

    @Test fun `no answer or a foreign page falls back within the remaining budget`() {
        assertEquals(fromPublic, fetch(null))
        assertEquals(fromPublic, fetch("<html>Wifi</html>"))
        assertEquals(2, publicBudgets.size)
        assertTrue(publicBudgets.all { it!! in 1..30_000 })
        fetch(null, budgetMs = null)
        assertNull(publicBudgets.last())
    }

    @Test fun `a chosen instance is asked alone`() {
        assertEquals(fromPublic, fetch(cafe, base = "https://my.instance/api/interpreter"))
        assertEquals(1, publicBudgets.size)
    }

    @Test fun `categories unknown to OpenStreetMap ask nobody`() {
        assertFalse(fetch(null, wanted = setOf(PoiCategory.HERITAGE_VILLAGES)).failed)
        assertTrue(publicBudgets.isEmpty())
    }

    @Test fun `the address names the cell`() {
        assertEquals("https://otakam.com/api/v1/poi/openstreetmap?cell=134_525",
            OsmPoiServer.cellUrl("https://otakam.com/", PoiCell(134, 525)))
    }

    /**
     * Les etiquettes du serveur, copie de `categories.json` du depot otakam-web. Un ecart ici : changer aussi ce
     * fichier, relancer l'etape 46 sur le serveur, puis seulement publier l'application.
     */
    @Test fun `the server prepares the same tags`() {
        assertEquals(SERVER_SELECTORS.split(Regex("\\s+")).toSet(), PoiCategory.entries.flatMap { it.osm }.toSet())
    }

    private companion object {
        val SERVER_SELECTORS = """
        amenity=bar amenity=bicycle_rental amenity=bicycle_repair_station amenity=boat_rental
        amenity=bus_station amenity=cafe amenity=charging_station amenity=drinking_water amenity=fast_food
        amenity=marketplace amenity=pub amenity=public_bath amenity=restaurant amenity=sanitary_dump_station
        amenity=toilets amenity=water_point craft=winery highway=rest_area historic=archaeological_site
        historic=castle historic=monument historic=ruins leisure=fitness_centre leisure=picnic_table
        leisure=sauna leisure=slipway leisure=sports_centre leisure=swimming_area leisure=water_park
        man_made=water_tap natural=beach railway=station shop=bicycle shop=convenience shop=farm shop=general
        shop=greengrocer shop=grocery shop=supermarket shop=wine sport=canoe tourism=alpine_hut
        tourism=apartment tourism=camp_site tourism=chalet tourism=guest_house tourism=hostel tourism=hotel
        tourism=information,information=office tourism=motel tourism=museum tourism=picnic_site
        tourism=theme_park tourism=wilderness_hut tourism=zoo
        """.trim()
    }
}
