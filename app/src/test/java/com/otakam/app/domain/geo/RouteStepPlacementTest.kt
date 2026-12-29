package com.otakam.app.domain.geo

import com.otakam.app.domain.model.RouteStep
import com.otakam.app.domain.model.TrackPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** La position des etapes le long du trace, sur des formes ou le point le plus proche ne suffit pas. */
class RouteStepPlacementTest {

    private fun point(lon: Double, lat: Double) = TrackPoint(lon = lon, lat = lat)
    private fun step(name: String, lon: Double, lat: Double) = RouteStep(listOf(name), lon, lat)
    private fun distance(line: List<TrackPoint>, vertex: Int) = TrackEdit.lengthM(line.take(vertex + 1))

    @Test fun `the ends are at the ends and a step beside the line is projected on it`() {
        val line = listOf(point(5.70, 45.0), point(5.72, 45.0), point(5.74, 45.0))
        val placed = RouteStepPlacement.place(line, listOf(
            step("A", 5.7001, 45.001), step("B", 5.71, 45.002), step("C", 5.74, 45.0)))
        assertEquals(listOf("A", "B", "C"), placed.map { it.lines.single() })
        assertEquals(0.0, placed[0].alongM, 0.0)
        assertEquals(TrackEdit.lengthM(line) / 4, placed[1].alongM, 1.0)
        assertEquals(TrackEdit.lengthM(line), placed[2].alongM, 0.0)
        assertEquals("les coordonnees de l'etape ne bougent pas", 45.002, placed[1].lat, 0.0)
    }

    @Test fun `on an out and back, a step after the far end is placed on the way back`() {
        val line = listOf(point(5.70, 45.0), point(5.71, 45.0), point(5.72, 45.0), point(5.71, 45.0), point(5.70, 45.0))
        val start = step("start", 5.70, 45.0)
        val hut = step("hut", 5.71, 45.0)
        val summit = step("summit", 5.72, 45.0)
        val onTheWayBack = RouteStepPlacement.place(line, listOf(start, summit, hut, start))
        assertEquals(distance(line, 2), onTheWayBack[1].alongM, 1.0)
        assertEquals(distance(line, 3), onTheWayBack[2].alongM, 1.0)
        val onTheWayOut = RouteStepPlacement.place(line, listOf(start, hut, summit, start))
        assertEquals(distance(line, 1), onTheWayOut[1].alongM, 1.0)
        val twice = RouteStepPlacement.place(line, listOf(start, hut, summit, hut, start))
        listOf(1, 2, 3).forEach { vertex -> assertEquals(distance(line, vertex), twice[vertex].alongM, 1.0) }
    }

    @Test fun `on a loop, the start and the arrival share a place but not a position`() {
        val line = listOf(point(5.70, 45.0), point(5.72, 45.0), point(5.72, 45.02), point(5.70, 45.0))
        val placed = RouteStepPlacement.place(line, listOf(
            step("home", 5.70, 45.0), step("corner", 5.72, 45.02), step("home", 5.70, 45.0)))
        assertEquals(0.0, placed.first().alongM, 0.0)
        assertEquals(distance(line, 2), placed[1].alongM, 1.0)
        assertEquals(TrackEdit.lengthM(line), placed.last().alongM, 0.0)
    }

    @Test fun `two steps on one long segment never go backwards`() {
        val line = listOf(point(5.70, 45.0), point(5.80, 45.0))
        val placed = RouteStepPlacement.place(line, listOf(
            step("A", 5.70, 45.0), step("B", 5.76, 45.0), step("C", 5.74, 45.0), step("D", 5.80, 45.0)))
        assertTrue(placed.zipWithNext().all { (previous, next) -> previous.alongM <= next.alongM })
    }

    @Test fun `a long trace with as many steps as the panel accepts is placed quickly`() {
        val line = List(50_000) { index -> point(5.0 + index * 0.0001, 45.0) }
        val steps = List(25) { index -> step("$index", 5.0 + index * 0.2083, 45.0) }
        val startedAt = System.nanoTime()
        val placed = RouteStepPlacement.place(line, steps)
        val elapsedMs = (System.nanoTime() - startedAt) / 1_000_000
        assertEquals(TrackEdit.lengthM(line) * 12 * 0.2083 / 4.9999, placed[12].alongM, 5.0)
        assertTrue("$elapsedMs ms", elapsedMs < 5_000)
    }

    @Test fun `there is nothing to place without two steps or without a line`() {
        val steps = listOf(step("A", 5.70, 45.0), step("B", 5.71, 45.0))
        assertTrue(RouteStepPlacement.place(listOf(point(5.70, 45.0)), steps).isEmpty())
        assertTrue(RouteStepPlacement.place(listOf(point(5.70, 45.0), point(5.71, 45.0)), steps.take(1)).isEmpty())
    }

    @Test fun `reversing twice gives the same steps back`() {
        val steps = listOf(step("A", 5.7, 45.0), step("B", 5.71, 45.0).copy(alongM = 300.0), step("C", 5.72, 45.0).copy(alongM = 1000.0))
        val reversed = RouteStepPlacement.reverse(steps, 1000.0)
        assertEquals(listOf("C", "B", "A"), reversed.map { it.lines.single() })
        assertEquals(listOf(0.0, 700.0, 1000.0), reversed.map { it.alongM })
        assertEquals(steps, RouteStepPlacement.reverse(reversed, 1000.0))
    }
}
