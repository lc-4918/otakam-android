package com.otakam.app.domain.geo

import com.otakam.app.data.imp.LayerImporter
import com.otakam.app.domain.model.PointFeature
import com.otakam.app.domain.model.PropValue
import com.otakam.app.domain.model.RouteStep
import com.otakam.app.domain.model.TrackPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** Les etapes proposees pour une trace qui n'en a pas garde. Robolectric pour lire de vrais GPX. */
@RunWith(RobolectricTestRunner::class)
class RouteStepDeductionTest {

    /** Un degre de latitude, tel que TrackMath le mesure. */
    private val metersPerDegree = TrackMath.haversine(5.0, 45.0, 5.0, 46.0)

    /** Droit vers le nord, un point tous les 100 m. */
    private fun straight(km: Double): List<TrackPoint> {
        val count = (km * 10).toInt()
        return List(count + 1) { TrackPoint(5.0, 45.0 + it * 100.0 / metersPerDegree) }
    }

    private fun marker(name: String, km: Double, metersEast: Double = 0.0) = PointFeature(
        name, 5.0 + metersEast / 78_700.0, 45.0 + km * 1000 / metersPerDegree, linkedMapOf("name" to PropValue.Text(name)),
    )

    private fun List<RouteStep>.kilometers() = map { Math.round(it.alongM / 100) / 10.0 }
    private fun List<RouteStep>.names() = map { it.lines.singleOrNull().orEmpty() }

    private fun assertWellFormed(steps: List<RouteStep>, line: List<TrackPoint>) {
        assertTrue(steps.size in 2..RouteStepDeduction.MAX_MIDDLE_STEPS + 2)
        assertEquals(0.0, steps.first().alongM, 0.0)
        assertEquals(TrackEdit.lengthM(line), steps.last().alongM, 0.5)
        assertEquals(line.first().lon to line.first().lat, steps.first().lon to steps.first().lat)
        assertEquals(line.last().lon to line.last().lat, steps.last().lon to steps.last().lat)
        assertTrue(steps.zipWithNext().all { (step, next) -> step.alongM < next.alongM })
    }

    // ---------- Sans point nomme ----------

    @Test fun `a very short trace has only its two ends`() {
        assertEquals(listOf(0.0, 0.1), RouteStepDeduction.deduce(straight(0.1), emptyList()).kilometers())
    }

    @Test fun `a short trace has middle steps too`() {
        assertEquals(listOf(0.0, 0.1, 0.2, 0.3, 0.4), RouteStepDeduction.deduce(straight(0.4), emptyList()).kilometers())
        assertEquals(listOf(0.0, 0.1, 0.2), RouteStepDeduction.deduce(straight(0.2), emptyList()).kilometers())
        assertEquals(11, RouteStepDeduction.deduce(straight(1.0), emptyList()).size)
        assertEquals(listOf(0.0, 0.5, 1.0, 1.5, 2.0, 2.5, 3.0), RouteStepDeduction.deduce(straight(3.0), emptyList()).kilometers())
    }

    @Test fun `less than two points give nothing`() {
        assertTrue(RouteStepDeduction.deduce(emptyList(), emptyList()).isEmpty())
        assertTrue(RouteStepDeduction.deduce(straight(1.0).take(1), emptyList()).isEmpty())
    }

    @Test fun `points all at the same place give two ends`() {
        val still = List(5) { TrackPoint(5.0, 45.0) }
        assertEquals(listOf(0.0, 0.0), RouteStepDeduction.deduce(still, emptyList()).map { it.alongM })
    }

    @Test fun `steps fall on round distances and have no name`() {
        val steps = RouteStepDeduction.deduce(straight(78.4), emptyList())
        assertEquals(listOf(0.0, 10.0, 20.0, 30.0, 40.0, 50.0, 60.0, 70.0, 78.4), steps.kilometers())
        assertTrue(steps.all { it.lines.isEmpty() })
    }

    @Test fun `no step stands right before the arrival`() {
        assertEquals(listOf(0.0, 0.5, 1.0, 1.5, 2.0, 2.5, 3.1), RouteStepDeduction.deduce(straight(3.1), emptyList()).kilometers())
    }

    @Test fun `hundreds of kilometers stay within the limit`() {
        val line = straight(831.0)
        val steps = RouteStepDeduction.deduce(line, emptyList())
        assertWellFormed(steps, line)
        assertEquals((1..8).map { it * 100.0 }, steps.kilometers().drop(1).dropLast(1))
    }

    // ---------- Points nommes ----------

    @Test fun `a named point near the trace becomes a step on the trace`() {
        val steps = RouteStepDeduction.deduce(straight(20.0), listOf(marker("Col", 7.3, metersEast = 40.0)))
        val pass = steps.single { it.lines == listOf("Col") }
        assertEquals(7300.0, pass.alongM, 1.0)
        assertEquals("sur le trace, pas a cote", 5.0, pass.lon, 1e-9)
        assertTrue("pas d'etape a 7 ou 8 km, trop pres", steps.kilometers().none { it == 7.0 || it == 8.0 })
    }

    @Test fun `a named point far from the trace is left out`() {
        val steps = RouteStepDeduction.deduce(straight(20.0), listOf(marker("Village", 7.3, metersEast = 60.0)))
        assertTrue(steps.names().all { it.isEmpty() })
    }

    @Test fun `named points at both ends name the departure and the arrival`() {
        val steps = RouteStepDeduction.deduce(straight(5.0), listOf(marker("Gare", 0.02), marker("Refuge", 4.98)))
        assertEquals("Gare", steps.names().first())
        assertEquals("Refuge", steps.names().last())
        assertEquals(1, steps.names().count { it == "Gare" })
        assertEquals(1, steps.names().count { it == "Refuge" })
    }

    @Test fun `too many named points are spread over the whole trace`() {
        val line = straight(100.0)
        val steps = RouteStepDeduction.deduce(line, List(200) { marker("Point $it", 0.25 + it * 0.5) })
        assertWellFormed(steps, line)
        assertEquals(RouteStepDeduction.MAX_MIDDLE_STEPS, steps.names().count { it.isNotEmpty() })
        assertTrue(steps.zipWithNext().all { (step, next) -> next.alongM - step.alongM < 20_000 })
    }

    @Test fun `named points grouped in one place leave steps for the rest`() {
        val line = straight(100.0)
        val steps = RouteStepDeduction.deduce(line, List(30) { marker("Point $it", 1.0 + it * 0.1) })
        assertWellFormed(steps, line)
        assertTrue(steps.zipWithNext().all { (step, next) -> next.alongM - step.alongM < 25_000 })
    }

    /** Sept points nommes au debut : les trois etapes qui restent vont dans le grand vide, pas entre eux. */
    @Test fun `the steps left go to the largest gap`() {
        val line = straight(100.0)
        val steps = RouteStepDeduction.deduce(line, List(7) { marker("Point $it", 6.0 + it * 6) })
        assertWellFormed(steps, line)
        assertEquals(7, steps.names().count { it.isNotEmpty() })
        assertEquals(3, steps.filter { it.alongM > 45_000 && it.lines.isEmpty() }.size - 1)
        assertTrue(steps.zipWithNext().all { (step, next) -> next.alongM - step.alongM <= 20_100 })
    }

    // ---------- Boucle, aller-retour ----------

    @Test fun `on a round trip a named point counts at its first passage`() {
        val outward = straight(10.0)
        // Le retour passe trois metres plus pres du point.
        val line = outward + outward.dropLast(1).asReversed().map { it.copy(lon = it.lon + 3 / 78_700.0) }
        val steps = RouteStepDeduction.deduce(line, listOf(marker("Pont", 4.0, metersEast = 10.0)))
        assertWellFormed(steps, line)
        assertEquals(4000.0, steps.single { it.lines == listOf("Pont") }.alongM, 5.0)
        assertTrue("des etapes au retour aussi", steps.count { it.alongM > 10_500 } >= 3)
    }

    @Test fun `a much closer second passage wins over the first`() {
        val outward = straight(10.0)
        val line = outward + outward.asReversed().map { it.copy(lon = it.lon + 45 / 78_700.0) }
        val steps = RouteStepDeduction.deduce(line, listOf(marker("Source", 4.0, metersEast = 45.0)))
        assertEquals(16_045.0, steps.single { it.lines == listOf("Source") }.alongM, 10.0)
    }

    @Test fun `a loop starts and ends at the same place`() {
        val side = straight(5.0)
        val east = List(51) { TrackPoint(5.0 + it * 100 / 78_700.0, side.last().lat) }
        val line = side + east + east.asReversed().map { TrackPoint(it.lon, 45.0) }
        val steps = RouteStepDeduction.deduce(line, listOf(marker("Parking", 0.0)))
        assertWellFormed(steps, line)
        assertEquals("Parking", steps.names().first())
        assertEquals("Parking", steps.names().last())
        assertEquals(2, steps.names().count { it == "Parking" })
    }

    // ---------- Nom d'un point ----------

    @Test fun `the name comes before the elevation written first`() {
        val point = PointFeature("p", 5.0, 45.0, linkedMapOf("ele" to PropValue.Text("812"), "name" to PropValue.Text(" Refuge ")))
        assertEquals("Refuge", RouteStepDeduction.nameOf(point))
    }

    @Test fun `without a name the first text is used, never an elevation nor a symbol`() {
        val own = PointFeature("p", 5.0, 45.0, linkedMapOf("Lieu" to PropValue.Text("Source\nfraiche")))
        assertEquals("Source", RouteStepDeduction.nameOf(own))
        val bare = PointFeature("p", 5.0, 45.0, linkedMapOf("ele" to PropValue.Text("812"), "sym" to PropValue.Text("Flag")))
        assertNull(RouteStepDeduction.nameOf(bare))
    }

    // ---------- Vraies traces ----------

    @Test fun `real traces open with their deduced steps without any change`() {
        val names = listOf("wikiloc_soreze-fontbruno-arfons-berniquaut.gpx", "orux_test.gpx", "test_locus.gpx")
        val files = names.map { it to javaClass.classLoader!!.getResourceAsStream("fichiers/$it")!!.readBytes() } +
            File("src/main/assets/demo/ev1-nantes-hendaye.gpx").let { it.name to it.readBytes() }
        files.forEach { (name, bytes) ->
            val layer = LayerImporter.parse(bytes, name)
            val line = layer.lines.single()
            val steps = RouteStepDeduction.deduce(line, layer.points)
            assertWellFormed(steps, line)
            val stops = steps.mapIndexed { index, step -> RouteStop(index.toLong(), step.lon, step.lat) }
            val opened = RouteLegs.open(LegSource(line, original = true), stops, steps.map { it.alongM })
            assertEquals(name, line, opened.assemble().points)
            assertTrue(name, opened.plan(stops).requests.isEmpty())
        }
    }
}
