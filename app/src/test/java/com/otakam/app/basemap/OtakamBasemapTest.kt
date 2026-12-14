package com.otakam.app.basemap

import com.otakam.app.data.db.CompositeEntity
import com.otakam.app.data.db.ProviderEntity
import com.otakam.app.map.StyleBuilder
import com.otakam.app.map.compositeBasemapId
import com.otakam.app.map.offline.BulkDownloadPolicy
import com.otakam.app.ui.routes.usableProviders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OtakamBasemapTest {

    private val otakam = ProviderEntity(OtakamBasemap.PROVIDER_ID, "Otakam", "Monde", "VECTOR", OtakamBasemap.STYLE_URL)
    private val osm = ProviderEntity("osm", "OpenStreetMap", "Monde", "XYZ", "https://tile.openstreetmap.org/{z}/{x}/{y}.png")

    @Test fun `the names follow the app language, Spanish for Catalan and Basque, English otherwise`() {
        assertEquals("fr", OtakamBasemap.styleLanguage("fr"))
        assertEquals("de", OtakamBasemap.styleLanguage("de"))
        assertEquals("es", OtakamBasemap.styleLanguage("ca"))
        assertEquals("es", OtakamBasemap.styleLanguage("eu"))
        assertEquals("en", OtakamBasemap.styleLanguage("pt"))
        assertEquals("https://otakam.com/fond/style/basemap-it.json", StyleBuilder.resolve(OtakamBasemap.STYLE_URL, null, "it"))
    }

    @Test fun `the basemap is shown alone or in a composite`() {
        val withOtakam = CompositeEntity(id = 4, name = "Otakam + AF3V", backgroundProviderId = OtakamBasemap.PROVIDER_ID,
            foregroundProviderId = "af3v")
        val without = CompositeEntity(id = 5, name = "OSM + AF3V", backgroundProviderId = "osm", foregroundProviderId = "af3v")
        val composites = listOf(withOtakam, without)
        assertTrue(OtakamBasemap.isShownBy(OtakamBasemap.PROVIDER_ID, composites))
        assertTrue(OtakamBasemap.isShownBy(compositeBasemapId(4), composites))
        assertFalse(OtakamBasemap.isShownBy(compositeBasemapId(5), composites))
        assertFalse(OtakamBasemap.isShownBy("osm", composites))
        assertFalse(OtakamBasemap.isShownBy(compositeBasemapId(99), composites))
    }

    @Test fun `without the right the map cannot use it, and it never downloads in bulk`() {
        assertEquals(listOf(otakam, osm), usableProviders(listOf(otakam, osm), otakamOpen = true))
        assertEquals(listOf(osm), usableProviders(listOf(otakam, osm), otakamOpen = false))
        assertTrue(BulkDownloadPolicy.forbids(otakam))
        assertEquals("https://otakam.com/fond/tiles/", OtakamBasemap.tilesPrefix("https://otakam.com/"))
    }

    @Test fun `its thumbnail is a fixed picture, which needs no token`() {
        assertEquals(com.otakam.app.R.drawable.otakam_preview_mountain, OtakamBasemap.fixedThumbnail(OtakamBasemap.PROVIDER_ID))
        assertEquals(null, OtakamBasemap.fixedThumbnail("osm"))
    }
}
