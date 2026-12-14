package com.otakam.app.map

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BrowserHillshadeTest {

    /** La valeur de la rampe a un zoom entier. */
    private fun JSONArray.at(zoom: Int): Double {
        for (index in 3 until length() step 2) if (getDouble(index) == zoom.toDouble()) return getDouble(index + 1)
        error("pas d'arret au zoom $zoom")
    }

    @Test fun `le renfort mesure est nul jusqu au zoom 9 puis vaut 2,4 des le zoom 11`() {
        assertEquals(1.0, BrowserHillshade.boost(5.0), 1e-9)
        assertEquals(1.0, BrowserHillshade.boost(9.0), 1e-9)
        assertEquals(1.7, BrowserHillshade.boost(10.0), 1e-9)
        assertEquals(2.4, BrowserHillshade.boost(11.0), 1e-9)
        assertEquals(2.4, BrowserHillshade.boost(15.0), 1e-9)
    }

    @Test fun `une rampe par zoom est renforcee arret par arret et bornee a 1`() {
        val style = JSONArray("""["interpolate", ["linear"], ["zoom"], 9, 0.27, 13, 0.23, 15, 0.5, 18, 0]""")
        val ramp = BrowserHillshade.boosted(style)!!
        assertEquals(0.27, ramp.at(9), 1e-9)
        assertEquals(0.23 * 2.4, ramp.at(13), 1e-9)
        assertEquals(1.0, ramp.at(15), 1e-9)
        assertEquals(0.0, ramp.at(18), 1e-9)
        assertEquals(0.27, ramp.at(4), 1e-9)
    }

    @Test fun `un nombre et l ancienne ecriture par arrets sont lus, le reste est laisse tel quel`() {
        assertEquals(0.2 * 2.4, BrowserHillshade.boosted(0.2)!!.at(12), 1e-9)
        assertEquals(0.3 * 2.4, BrowserHillshade.boosted(JSONObject("""{"stops":[[10,0.1],[14,0.5]]}"""))!!.at(12), 1e-9)
        assertNull(BrowserHillshade.boosted(JSONArray("""["step", ["zoom"], 0.2, 12, 0.4]""")))
    }

    @Test fun `seul le relief PMTiles du style est renforce, pas le relief de l application`() {
        val style = """{"version":8,"sources":{
            "terrain":{"type":"raster-dem","url":"pmtiles://https://otakam.com/fond/tiles/terrain.pmtiles","encoding":"terrarium","tileSize":256,"maxzoom":10},
            "dem":{"type":"raster-dem","tiles":["https://s3.amazonaws.com/elevation-tiles-prod/terrarium/{z}/{x}/{y}.png"],"encoding":"terrarium"}},
            "layers":[
              {"id":"relief","type":"hillshade","source":"terrain","paint":{"hillshade-exaggeration":0.22,"hillshade-shadow-color":"#333"}},
              {"id":"hillshade","type":"hillshade","source":"dem","paint":{"hillshade-exaggeration":0.3}}]}"""
        val layers = BasemapLayers.parse(style).layers.associateBy { it.id }
        @Suppress("UNCHECKED_CAST")
        val relief = layers.getValue("relief").paint.getValue("hillshade-exaggeration") as Array<Any?>
        assertEquals("interpolate", relief[0])
        assertEquals("#333", layers.getValue("relief").paint["hillshade-shadow-color"])
        assertEquals(0.3f, layers.getValue("hillshade").paint["hillshade-exaggeration"])
    }
}
