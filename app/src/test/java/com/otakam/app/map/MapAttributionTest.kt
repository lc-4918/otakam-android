package com.otakam.app.map

import com.otakam.app.data.db.ProviderEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MapAttributionTest {
    private fun map(id: String, attribution: String?) = ProviderEntity(id = id, name = id, groupName = "Monde",
        type = "XYZ", urlTemplate = "https://t/{z}/{x}/{y}", attribution = attribution)

    @Test fun `links and plain text are told apart`() {
        assertEquals(
            listOf(AttributionSegment("Data from "), AttributionSegment("© OpenStreetMap", "https://osm.org/copyright?a=1&b=2"),
                AttributionSegment(", ODbL")),
            MapAttribution.segments("Data from <a target='_blank' href=\"https://osm.org/copyright?a=1&amp;b=2\">&copy; <b>OpenStreetMap</b></a>, ODbL"),
        )
    }

    @Test fun `a bare address becomes a link`() {
        assertEquals(
            listOf(AttributionSegment("EOX "), AttributionSegment("https://cloudless.eox.at", "https://cloudless.eox.at"),
                AttributionSegment(" (2016)")),
            MapAttribution.segments("EOX https://cloudless.eox.at (2016)"),
        )
    }

    /** Un fichier importe ne doit pas pouvoir lancer autre chose qu'une page web. */
    @Test fun `an address that is not a web page stays plain text`() {
        listOf("javascript:alert(1)", "intent://x#Intent;end", "file:///sdcard/x", "tel:123").forEach { address ->
            assertNull(address, MapAttribution.segments("<a href=\"$address\">Carte</a>").single().url)
        }
    }

    @Test fun `numeric entities are decoded and broken ones kept`() {
        assertEquals("© © &#99999999;", MapAttribution.segments("&#169; &#xA9; &#99999999;").single().text)
    }

    @Test fun `each source is named once, in stacking order`() {
        val maps = listOf(map("a", "OMT · OSM"), map("b", null), map("c", "  "), map("d", "OSM · AF3V"))
        assertEquals(listOf("OMT", "OSM", "AF3V"), MapAttribution.credits(maps))
    }

    @Test fun `the year token takes the current year`() {
        assertEquals("BKG (2031)", MapAttribution.of(map("de", "BKG ({YEAR})"), year = 2031))
        assertNull(MapAttribution.of(map("empty", "")))
    }
}
