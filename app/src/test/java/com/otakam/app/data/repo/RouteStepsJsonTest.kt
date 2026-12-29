package com.otakam.app.data.repo

import com.otakam.app.data.imp.LayerImporter
import com.otakam.app.data.publication.PublicationDocument
import com.otakam.app.domain.model.PointFeature
import com.otakam.app.domain.model.PropValue
import com.otakam.app.domain.model.RouteStep
import com.otakam.app.domain.model.TrackPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Les etapes d'un itineraire dans le fichier de sa couche, et ce qui en sort. */
class RouteStepsJsonTest {

    private val line = listOf(TrackPoint(5.70, 45.0, 200.0, 1000L), TrackPoint(5.72, 45.0, 250.0, 2000L))
    private val marker = PointFeature("f0", 5.71, 45.0, linkedMapOf("name" to PropValue.Text("Source")))
    private val steps = listOf(
        RouteStep(listOf("12 rue des Lilas", "Vizille"), 5.70, 45.0),
        RouteStep(listOf("Col \"du\" Lautaret"), 5.71, 45.001, mapPicked = true, alongM = 787.25),
        RouteStep(emptyList(), 5.72, 45.0, alongM = 1573.4),
    )

    /** Le fichier d'une couche dont la ligne porte [property] a la place des etapes. */
    private fun fileWith(property: String) =
        """{"type":"FeatureCollection","features":[{"type":"Feature","properties":{"routeSteps":$property},""" +
            """"geometry":{"type":"LineString","coordinates":[[5.7,45.0],[5.72,45.0]]}}]}"""

    @Test fun `the steps survive a round trip and stay out of the markers`() {
        val parsed = LayerGeoJson.parse(LayerGeoJson.write(listOf(marker), listOf(line), steps))
        assertEquals(steps, parsed.steps)
        assertEquals(listOf(line), parsed.lines)
        assertEquals(listOf(marker), parsed.points)
    }

    /** Un fichier ecrit avant que les etapes ne soient gardees, tel qu'il est sur les telephones. */
    @Test fun `a file written before the steps reads as before and is written the same`() {
        val before = """{"type":"FeatureCollection","features":[{"type":"Feature","properties":{"coordTimes":""" +
            """["1970-01-01T00:00:01Z","1970-01-01T00:00:02Z"]},"geometry":{"type":"LineString","coordinates":""" +
            """[[5.7,45.0,200.0],[5.72,45.0,250.0]]}}]}"""
        val parsed = LayerGeoJson.parse(before)
        assertEquals(listOf(line), parsed.lines)
        assertTrue(parsed.steps.isEmpty())
        assertEquals(before, LayerGeoJson.write(parsed.points, parsed.lines, parsed.steps))
        assertEquals(before, LayerGeoJson.withoutSteps(before))
    }

    @Test fun `a line in several parts has no steps`() {
        assertFalse(LayerGeoJson.write(emptyList(), listOf(line, line), steps).contains("routeSteps"))
    }

    @Test fun `unreadable steps never prevent the line from being read`() {
        listOf(
            "null", "[]", "\"text\"", "{}",
            """{"version":1}""",
            """{"version":2,"steps":[{"name":["A"],"lon":5.7,"lat":45,"alongM":0},{"name":["B"],"lon":5.7,"lat":45,"alongM":9}]}""",
            """{"version":1,"steps":[{"name":["A"],"lon":5.7,"lat":45,"alongM":0}]}""",
            """{"version":1,"steps":[{"name":["A"],"lon":5.7,"lat":45,"alongM":9},{"name":["B"],"lon":5.7,"lat":45,"alongM":0}]}""",
            """{"version":1,"steps":[{"name":["A"],"lon":5.7,"lat":95,"alongM":0},{"name":["B"],"lon":5.7,"lat":45,"alongM":9}]}""",
            """{"version":1,"steps":[3,{"name":["B"],"lon":5.7,"lat":45,"alongM":9}]}""",
        ).forEach { property ->
            val parsed = LayerGeoJson.parse(fileWith(property))
            assertEquals(property, 2, parsed.lines.single().size)
            assertTrue(property, parsed.steps.isEmpty())
        }
    }

    @Test fun `neither the map, an exported file nor a publication shows the steps`() {
        val stored = LayerGeoJson.write(listOf(marker), listOf(line), steps)
        assertTrue("Lilas" in stored)
        val exported = LayerGeoJson.withoutSteps(stored)
        assertEquals(LayerGeoJson.write(listOf(marker), listOf(line)), exported)
        assertFalse("Lilas" in LayerGeoJson.writeForMap(listOf(marker), listOf(line)))
        assertFalse("Lilas" in PublicationDocument.linesOnly(stored).toString())
    }

    /** L'importeur ne connait pas les etapes, comme une version plus ancienne : il lit la trace sans elles. */
    @Test fun `a reader that does not know the steps still reads the trace`() {
        val stored = LayerGeoJson.write(listOf(marker), listOf(line), steps)
        val imported = LayerImporter.parse(stored.toByteArray(), "Col.geojson")
        assertEquals(listOf(line), imported.lines)
        assertEquals(1, imported.points.size)
        assertEquals("Col", imported.name)
    }

    /** Vingt-cinq etapes, le plus que le panneau accepte, pesent peu devant les 16 Mo d'un envoi. */
    @Test fun `the steps weigh little in the synchronized file`() {
        val full = List(25) { index -> RouteStep(listOf("Une adresse assez longue, numero $index", "Commune", "Pays"),
            5.123456789, 45.123456789, mapPicked = true, alongM = index * 1234.56789) }
        val added = LayerGeoJson.write(emptyList(), listOf(line), full).length - LayerGeoJson.write(emptyList(), listOf(line)).length
        assertTrue("$added caracteres", added < 10_000)
    }
}
