package com.otakam.app.routing

import com.otakam.app.domain.geo.LegSource
import com.otakam.app.domain.geo.RouteLegs
import com.otakam.app.domain.geo.RouteStop
import com.otakam.app.domain.model.TrackPoint
import com.otakam.app.domain.model.WaySegment
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Le calcul des seuls troncons manquants, et ce qui reste quand l'un d'eux echoue. */
class LegRoutingTest {

    private val tracePoints = List(5) { index -> TrackPoint(5.70 + index * 0.01, 45.0, 500.0) }
    private val stops = tracePoints.mapIndexed { index, point -> RouteStop(index.toLong(), point.lon, point.lat) }
    private val opened = LegSource(tracePoints, original = true).let { source ->
        RouteLegs.open(source, stops, List(5) { source.lengthM * it / 4 })
    }
    private val moved = stops.toMutableList().also { it[2] = it[2].copy(lat = 45.01) }

    private fun answer(points: List<Pair<Double, Double>>) = RouteOutcome.Done(
        RouteResult(1000.0, 120.0, points.map { (lat, lon) -> TrackPoint(lon, lat, 490.0) },
            listOf(WaySegment(1000.0, "highway=track"))),
        offline = true,
    )

    @Test fun `only the missing legs are asked for, latitude first`() = runTest {
        val asked = mutableListOf<List<Pair<Double, Double>>>()
        val outcome = LegRouting.complete(opened.plan(moved)) { points -> asked += points; answer(points) }
        assertEquals(2, asked.size)
        assertEquals(45.0, asked[0][0].first, 1e-6)
        assertEquals(5.71, asked[0][0].second, 1e-6)
        assertEquals(45.01 to 5.72, asked[0][1])
        val route = (outcome as LegRouting.Outcome.Done).route
        assertEquals(moved, route.stops)
        assertTrue(route.assemble().offline)
        assertEquals("highway=track", route.legs[1].source.ways.single().tags)
        assertEquals(120.0, route.legs[1].source.seconds!!, 0.0)
    }

    @Test fun `nothing to compute asks nothing`() = runTest {
        val outcome = LegRouting.complete(opened.plan(stops.drop(1))) { error("aucune demande attendue") }
        assertEquals(tracePoints.drop(1), (outcome as LegRouting.Outcome.Done).route.assemble().points)
    }

    @Test fun `one failed leg gives its reason, stops the others and leaves the route as it was`() = runTest {
        for ((refusal, expected) in listOf(
            RouteOutcome.NoRoute to LegRouting.Outcome.NoRoute,
            RouteOutcome.Unreachable to LegRouting.Outcome.Unreachable,
            RouteOutcome.Done(RouteResult(0.0, 0.0)) to LegRouting.Outcome.NoRoute,
        )) {
            var askedCount = 0
            assertEquals(expected, LegRouting.complete(opened.plan(moved)) { askedCount++; refusal })
            assertEquals(1, askedCount)
            assertEquals(tracePoints, opened.assemble().points)
        }
    }

    @Test fun `two steps at the same place do not need the engine`() = runTest {
        val here = RouteStop(10, 5.80, 45.02)
        val plan = opened.planAll(listOf(stops[0], here, here.copy(id = 11)))
        var askedCount = 0
        val outcome = LegRouting.complete(plan) { points -> askedCount++; answer(points) }
        assertEquals(1, askedCount)
        assertEquals(2, (outcome as LegRouting.Outcome.Done).route.legs.size)
    }
}
