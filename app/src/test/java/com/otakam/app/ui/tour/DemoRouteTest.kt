package com.otakam.app.ui.tour

import com.otakam.app.domain.geo.TrackMath
import com.otakam.app.geocode.GeocodePlace
import com.otakam.app.routing.RouteOutcome
import com.otakam.app.routing.RouteResult
import com.otakam.app.ui.planner.StepTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Le parcours d'exemple livre avec l'application : c'est le vrai fichier qu'on lit ici. */
class DemoRouteTest {
    private val demoRoute = DemoRoute.parse(File("src/main/assets/tours/demo-route.json").readText())

    private fun route(vararg places: DemoPlace): RouteResult =
        (demoRoute.route(places.map { StepTarget.Place(it.place) }) as RouteOutcome.Done).result

    @Test fun `n'importe quels deux lieux se relient, dans les deux sens`() {
        for (from in DemoPlace.entries) for (to in DemoPlace.entries) {
            if (from == to) continue
            val points = route(from, to).points
            assertTrue("$from-$to", TrackMath.haversine(points.first().lon, points.first().lat, from.place.lon, from.place.lat) < 300)
            assertTrue("$from-$to", TrackMath.haversine(points.last().lon, points.last().lat, to.place.lon, to.place.lat) < 300)
            assertTrue(points.all { it.ele != null })
        }
    }

    @Test fun `les troncons se suivent sans saut ni point double`() {
        val points = route(*DemoPlace.entries.toTypedArray()).points
        val gaps = points.zipWithNext { a, b -> TrackMath.haversine(a.lon, a.lat, b.lon, b.lat) }
        assertTrue(gaps.max() < 1_500)
        assertEquals(0, gaps.count { it == 0.0 })
    }

    @Test fun `remettre les etapes dans l'ordre raccourcit le parcours`() {
        val wrong = route(*RoutePlannerTourScript.WrongOrder.toTypedArray())
        val right = route(*RoutePlannerTourScript.RightOrder.toTypedArray())
        assertTrue(wrong.meters > right.meters + 5_000)
        assertTrue(wrong.seconds > right.seconds)
    }

    @Test fun `un lieu etranger a l'exemple ne donne pas de parcours`() {
        val stranger = StepTarget.Place(GeocodePlace("Ailleurs", 2.0, 48.0))
        assertEquals(RouteOutcome.NoRoute, demoRoute.route(listOf(StepTarget.Place(DemoPlace.ANNECY.place), stranger)))
    }
}
