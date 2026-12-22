package com.otakam.app.data.publication

import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ce qui part du telephone quand on publie : les lignes, rien d'autre. */
class PublicationDocumentTest {

    private val layer = """
        {"type":"FeatureCollection","features":[
          {"type":"Feature","properties":{"coordTimes":["2026-12-22T08:00:00Z","2026-12-22T08:10:00Z"]},
           "geometry":{"type":"LineString","coordinates":[[5.72,45.19,210],[5.73,45.20,260]]}},
          {"type":"Feature","properties":{"photo":{"__t":"image","path":"/data/user/0/com.otakam.app/files/images/a.jpg"}},
           "geometry":{"type":"Point","coordinates":[5.72,45.19]}},
          {"type":"Feature","properties":{},
           "geometry":{"type":"MultiLineString","coordinates":[[[5.74,45.21]],[[5.74,45.21],[5.75,45.22]]]}}
        ]}
    """.trimIndent()

    @Test fun `only the lines leave the phone, without points nor properties`() {
        val document = PublicationDocument.linesOnly(layer)!!
        val features = document["features"]!!.jsonArray
        assertEquals(2, features.size)
        features.forEach { feature ->
            assertTrue(feature.jsonObject["properties"]!!.jsonObject.isEmpty())
        }
        assertEquals("LineString", features[0].jsonObject["geometry"]!!.jsonObject["type"]!!.jsonPrimitive.content)
        // L'altitude reste : la page publique en tire le denivele.
        assertEquals("260", features[0].jsonObject["geometry"]!!.jsonObject["coordinates"]!!.jsonArray[1].jsonArray[2]
            .jsonPrimitive.content)
        // Une partie d'un seul point ne fait pas une ligne.
        assertEquals(1, features[1].jsonObject["geometry"]!!.jsonObject["coordinates"]!!.jsonArray.size)
        val text = document.toString()
        assertTrue("aucun chemin du telephone", "/data/user" !in text)
        assertTrue("aucun temps", "coordTimes" !in text)
    }

    @Test fun `a layer of points only has nothing to publish`() {
        assertNull(PublicationDocument.linesOnly(
            """{"type":"FeatureCollection","features":[{"type":"Feature","properties":{},"geometry":{"type":"Point","coordinates":[5.7,45.1]}}]}"""))
        assertNull(PublicationDocument.linesOnly("""{"type":"FeatureCollection","features":[]}"""))
    }

    @Test fun `the proposed discipline follows the recording, then the settings`() {
        assertEquals(PublicationDiscipline.HIKING, PublicationDocument.disciplineOf("foot", "mtb"))
        assertEquals(PublicationDiscipline.MOUNTAIN_BIKE, PublicationDocument.disciplineOf(null, "mtb"))
        assertEquals(PublicationDiscipline.TREKKING_BIKE, PublicationDocument.disciplineOf("gravel", null))
        assertEquals(PublicationDiscipline.TREKKING_BIKE, PublicationDocument.disciplineOf("road", "foot"))
    }
}
