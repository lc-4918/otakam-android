package com.otakam.app.basemap

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Les adresses du fond Otakam tuile par tuile. */
class OtakamTileUrlsTest {

    @Test fun `an archive of the basemap gives its tile and TileJSON addresses`() {
        val archive = OtakamTileUrls.archiveOf("pmtiles://https://otakam.com/fond/tiles/openmaptiles-france-border-20261213.pmtiles")!!
        assertEquals("openmaptiles-france-border-20261213", archive.name)
        assertEquals("https://otakam.com/fond/xyz/openmaptiles-france-border-20261213.json", archive.tileJson)
        assertEquals("https://otakam.com/fond/xyz/openmaptiles-france-border-20261213/{z}/{x}/{y}.mvt", archive.tiles("mvt"))
    }

    @Test fun `other addresses are not the basemap`() {
        assertNull(OtakamTileUrls.archiveOf("pmtiles://https://example.org/other.pmtiles"))
        assertNull(OtakamTileUrls.archiveOf("https://otakam.com/fond/tiles/a.pmtiles"))
        assertNull(OtakamTileUrls.archiveOf("pmtiles://https://otakam.com/fond/tiles/../secret.pmtiles"))
        assertNull(OtakamTileUrls.archiveOf(null))
    }

    @Test fun `reads a tile address and a TileJSON address`() {
        assertEquals(OtakamTileUrls.Tile("contours-europe-20261214", 14, 8529, 5974, "mvt"),
            OtakamTileUrls.tileOf("https://otakam.com/fond/xyz/contours-europe-20261214/14/8529/5974.mvt"))
        assertEquals("terrain-europe-20261213", OtakamTileUrls.tileJsonArchiveOf("https://otakam.com/fond/xyz/terrain-europe-20261213.json"))
        assertNull(OtakamTileUrls.tileOf("https://otakam.com/fond/tiles/a.pmtiles"))
        assertNull(OtakamTileUrls.tileOf("https://otakam.com/fond/xyz/a.json"))
        assertNull(OtakamTileUrls.tileJsonArchiveOf("https://otakam.com/fond/xyz/a/1/2/3.mvt"))
    }
}
