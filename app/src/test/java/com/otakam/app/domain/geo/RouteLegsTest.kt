package com.otakam.app.domain.geo

import com.otakam.app.domain.model.TrackPoint
import com.otakam.app.domain.model.WaySegment
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Le decoupage d'une trace en troncons : ce qui se garde, ce qui se calcule, et l'assemblage. */
class RouteLegsTest {

    /** 41 points vers l'est, un tous les 79 m environ, en montee reguliere, avec des heures. */
    private val tracePoints = List(41) { index ->
        TrackPoint(5.70 + index * 0.001, 45.0, 500.0 + index, timeMs = 1_000_000L + index * 60_000L)
    }
    private val trace = LegSource(tracePoints, original = true, seconds = 4000.0)

    private fun stopAt(id: Long, vertex: Int) = RouteStop(id, tracePoints[vertex].lon, tracePoints[vertex].lat)
    private fun beside(id: Long, vertex: Int, degreesNorth: Double = 0.01) =
        RouteStop(id, tracePoints[vertex].lon, tracePoints[vertex].lat + degreesNorth)

    private val stops = listOf(stopAt(1, 0), stopAt(2, 10), stopAt(3, 20), stopAt(4, 30), stopAt(5, 40))
    private fun opened(from: List<RouteStop> = stops, vertices: List<Int> = listOf(0, 10, 20, 30, 40)) =
        RouteLegs.open(trace, from, vertices.map { TrackEdit.lengthM(tracePoints.take(it + 1)) })

    /** Un calcul du moteur : du depart a l'arrivee par un point au milieu, a [elevation] metres. */
    private fun engine(request: RouteLegs.Request, elevation: Double? = 300.0) = LegSource(
        listOf(
            TrackPoint(request.fromLon, request.fromLat, elevation),
            TrackPoint((request.fromLon + request.toLon) / 2, (request.fromLat + request.toLat) / 2 + 0.002, elevation),
            TrackPoint(request.toLon, request.toLat, elevation),
        ),
        original = false, seconds = 60.0,
    )

    private fun RouteLegs.change(newStops: List<RouteStop>): RouteLegs = plan(newStops).run { complete(requests.map { engine(it) }) }
    private fun RouteLegs.Plan.toCompute() = requests.map { it.legIndex }

    // ---------- Ouvrir ----------

    @Test fun `an opened trace is assembled point for point, times included`() {
        assertEquals(tracePoints, opened().assemble().points)
        assertEquals(4000.0, opened().assemble().seconds!!, 1e-6)
        assertTrue(opened().plan(stops).requests.isEmpty())
    }

    @Test fun `steps between two vertices add no point to the trace`() {
        val between = RouteStop(2, 5.7105, 45.0)
        val route = RouteLegs.open(trace, listOf(stops[0], between, stops[4]), listOf(0.0, 827.0, trace.lengthM))
        assertEquals(tracePoints, route.assemble().points)
    }

    // ---------- Deplacer ----------

    @Test fun `moving a middle step computes its two legs and nothing else`() {
        val plan = opened().plan(stops.toMutableList().also { it[2] = beside(3, 20) })
        assertEquals(listOf(1, 2), plan.toCompute())
        val (before, after) = plan.requests
        assertEquals("le calcul part du trace garde", tracePoints[10].lon, before.fromLon, 1e-9)
        assertEquals(45.01, before.toLat, 1e-9)
        assertEquals(45.01, after.fromLat, 1e-9)
        assertEquals(tracePoints[30].lon, after.toLon, 1e-9)

        val points = plan.complete(plan.requests.map { engine(it) }).assemble().points
        val withoutTimes = tracePoints.map { it.copy(timeMs = null) }
        assertEquals(withoutTimes.take(11), points.take(11))
        assertEquals(withoutTimes.takeLast(11), points.takeLast(11))
    }

    @Test fun `moving the start or the arrival computes one leg`() {
        assertEquals(listOf(0), opened().plan(listOf(beside(1, 0)) + stops.drop(1)).toCompute())
        assertEquals(listOf(3), opened().plan(stops.dropLast(1) + beside(5, 40)).toCompute())
    }

    @Test fun `a step slid along the trace computes nothing and changes no point`() {
        val plan = opened().plan(stops.toMutableList().also { it[2] = stopAt(3, 24) })
        assertTrue(plan.requests.isEmpty())
        assertEquals(tracePoints, plan.complete(emptyList()).assemble().points)
    }

    @Test fun `a computed leg starts from the trace, not from a step lying beside it`() {
        val offTrace = RouteStop(2, tracePoints[10].lon, 45.0001)
        val route = opened(from = listOf(stops[0], offTrace) + stops.drop(2))
        val request = route.plan(listOf(stops[0], offTrace, beside(3, 20)) + stops.drop(3)).requests.first()
        assertEquals(45.0, request.fromLat, 1e-9)
    }

    // ---------- Ajouter ----------

    @Test fun `a step added on the trace cuts a leg without any computation`() {
        val added = RouteStop(9, 5.7255, 45.00005)
        val plan = opened().plan(stops.toMutableList().also { it.add(3, added) })
        assertTrue(plan.requests.isEmpty())
        val route = plan.complete(emptyList())
        assertEquals(5, route.legs.size)
        assertEquals("le point insere ne reste pas dans le trace", tracePoints, route.assemble().points)
    }

    @Test fun `a step added beside the trace computes its two legs`() {
        assertEquals(listOf(2, 3), opened().plan(stops.toMutableList().also { it.add(3, beside(9, 25)) }).toCompute())
    }

    @Test fun `past the reach of a finger, a step is beside the trace`() {
        fun requestsFor(degreesNorth: Double) =
            opened().plan(stops.toMutableList().also { it.add(3, beside(9, 25, degreesNorth)) }).requests.size
        assertEquals(0, requestsFor(0.0001))
        assertEquals(2, requestsFor(0.0002))
    }

    // ---------- Retirer ----------

    @Test fun `removing an untouched step joins its two legs without any computation`() {
        val route = opened().plan(stops.filter { it.id != 3L }).also { assertTrue(it.requests.isEmpty()) }.complete(emptyList())
        assertEquals(3, route.legs.size)
        assertEquals(tracePoints, route.assemble().points)
    }

    @Test fun `removing a step that was moved computes the leg between its neighbours`() {
        val moved = opened().change(stops.toMutableList().also { it[2] = beside(3, 20) })
        assertEquals(listOf(1), moved.plan(stops.filter { it.id != 3L }).toCompute())
    }

    @Test fun `removing a step added on a computed leg gives that leg back`() {
        val moved = opened().change(stops.toMutableList().also { it[2] = beside(3, 20) })
        val middle = moved.legs[1].source.points[1]
        val cut = moved.change(moved.stops.toMutableList().also { it.add(2, RouteStop(9, middle.lon, middle.lat)) })
        assertSame(moved.legs[1].source, cut.legs[1].source)
        val joined = cut.plan(moved.stops).also { assertTrue(it.requests.isEmpty()) }.complete(emptyList())
        assertEquals(moved.legs, joined.legs)
    }

    @Test fun `removing the start keeps the rest of the trace`() {
        val route = opened().plan(stops.drop(1)).also { assertTrue(it.requests.isEmpty()) }.complete(emptyList())
        assertEquals(tracePoints.drop(10), route.assemble().points)
    }

    // ---------- Reordonner ----------

    @Test fun `swapping two steps computes only the legs with a new neighbour`() {
        val longer = listOf(0, 5, 10, 15, 20, 30, 40)
        val longerStops = longer.mapIndexed { index, vertex -> stopAt(index + 1L, vertex) }
        val swapped = longerStops.toMutableList().also { it.add(3, it.removeAt(2)) }
        assertEquals(listOf(1, 2, 3), opened(longerStops, longer).plan(swapped).toCompute())
    }

    @Test fun `an out and back keeps each passage apart`() {
        val outAndBack = LegSource(tracePoints + tracePoints.dropLast(1).asReversed(), original = true)
        val hut = 1_000.0
        val route = RouteLegs.open(outAndBack, listOf(stopAt(1, 0), stopAt(2, 40), stopAt(3, 0)),
            listOf(0.0, outAndBack.lengthM / 2, outAndBack.lengthM))
        val spot = outAndBack.pointAt(outAndBack.lengthM - hut)
        val cut = route.plan(listOf(stopAt(1, 0), stopAt(2, 40), RouteStop(9, spot.lon, spot.lat), stopAt(3, 0)))
            .also { assertTrue(it.requests.isEmpty()) }.complete(emptyList())
        assertEquals("sur le retour, pas sur l'aller", outAndBack.lengthM - hut, cut.legs[1].endM, 1.0)
    }

    // ---------- La discipline ----------

    @Test fun `changing the discipline computes every leg between the steps themselves`() {
        val plan = opened().planAll()
        assertEquals(listOf(0, 1, 2, 3), plan.toCompute())
        val route = plan.complete(plan.requests.map { engine(it) })
        assertTrue(route.legs.none { it.source.original })
        assertEquals(240.0, route.assemble().seconds!!, 1e-6)
    }

    // ---------- Assembler ----------

    /** Le parcours, l'etape 3 deplacee, le moteur donnant [elevation] partout. */
    private fun movedWith(elevation: Double?): AssembledRoute {
        val plan = opened().plan(stops.toMutableList().also { it[2] = beside(3, 20) })
        return plan.complete(plan.requests.map { engine(it, elevation) }).assemble()
    }

    @Test fun `there is no elevation step where a computed leg meets the trace`() {
        // Le moteur est a 300 m la ou la trace est a 510 puis 530 : sans raccord, 200 m de denivele inventes.
        val track = TrackMath.compute(movedWith(300.0).points, maxPoints = 0, ignoreStops = false)
        assertEquals(40.0, track.stats.ascent, 0.5)
        assertEquals(0.0, track.stats.descent, 0.5)
        assertEquals(540.0, track.stats.max, 1e-6)
        assertFalse("les heures de passage tombent", track.hasTime)
    }

    @Test fun `a computed leg without elevations follows the line between its neighbours`() {
        val track = TrackMath.compute(movedWith(null).points, maxPoints = 0, ignoreStops = false)
        assertEquals(500.0, track.stats.min, 1e-6)
        assertEquals(40.0, track.stats.ascent, 0.5)
    }

    @Test fun `a new start keeps the climb of its computed leg`() {
        val plan = opened().plan(listOf(beside(1, 0)) + stops.drop(1))
        val request = plan.requests.single()
        val climbing = LegSource(listOf(TrackPoint(request.fromLon, request.fromLat, 200.0),
            TrackPoint(request.toLon, request.toLat, 320.0)), original = false)
        val points = plan.complete(listOf(climbing)).assemble().points
        assertEquals(390.0, points.first().ele!!, 1e-6)
        assertEquals(510.0, points[1].ele!!, 1e-6)
    }

    @Test fun `a trace without elevations does not get a piece of profile`() {
        val flat = LegSource(tracePoints.map { it.copy(ele = null) }, original = true)
        val route = RouteLegs.open(flat, stops, listOf(0, 10, 20, 30, 40).map { flat.lengthM * it / 40 })
            .change(stops.toMutableList().also { it[2] = beside(3, 20) })
        assertTrue(route.assemble().points.all { it.ele == null })
    }

    @Test fun `the duration is unknown as soon as one leg does not have it`() {
        val timeless = LegSource(tracePoints, original = true)
        val route = RouteLegs.open(timeless, listOf(stops[0], stops[4]), listOf(0.0, timeless.lengthM))
        assertNull(route.assemble().seconds)
        assertEquals("la moitie gardee compte pour sa longueur", 4000.0 / 2 + 2 * 60.0,
            opened().change(stops.toMutableList().also { it[2] = beside(3, 20) }).assemble().seconds!!, 1.0)
    }

    @Test fun `ways are cut with the trace and stay in place around a computed leg`() {
        val half = trace.lengthM / 2
        val route = opened().withOriginalWays(listOf(WaySegment(half, "highway=track"), WaySegment(half, "highway=path")))
            .change(stops.toMutableList().also { it[2] = beside(3, 20) })
        val assembled = route.assemble()
        val length = TrackEdit.lengthM(assembled.points)
        assertEquals(length, assembled.ways.sumOf { it.meters }, 0.2)
        assertEquals(trace.lengthM / 4, assembled.ways.first { it.tags == "highway=track" }.meters, 0.1)
        assertEquals("highway=path", assembled.ways.last().tags)
        assertEquals("les voies du calcul sont inconnues ici", length - half,
            assembled.ways.filter { it.tags.isEmpty() }.sumOf { it.meters }, 0.2)
        assertEquals(tracePoints.take(11).map { it.lon }, assembled.points.take(11).map { it.lon })
    }

    @Test fun `without any known way there is nothing to show`() {
        assertTrue(opened().change(stops.toMutableList().also { it[2] = beside(3, 20) }).assemble().ways.isEmpty())
    }

    // ---------- Le critere de la session ----------

    @Test fun `whatever the changes, the legs away from them keep the very same points`() {
        val random = Random(20261229)
        repeat(200) {
            var route = opened()
            var nextId = 100L
            repeat(12) {
                val before = route
                val current = before.stops.toMutableList()
                val rank = random.nextInt(current.size)
                val touched: Set<Long>
                when (random.nextInt(4)) {
                    0 -> { touched = setOf(current[rank].id); current[rank] = beside(current[rank].id, random.nextInt(41), random.nextDouble(-0.02, 0.02)) }
                    1 -> {
                        val spot = before.legs[random.nextInt(before.legs.size)].let { leg -> leg.source.pointAt((leg.startM + leg.endM) / 2) }
                        val offset = if (random.nextBoolean()) 0.0 else 0.01
                        touched = setOf(nextId)
                        current.add(rank.coerceAtLeast(1), RouteStop(nextId++, spot.lon, spot.lat + offset))
                    }
                    2 -> { if (current.size <= 2) return@repeat; touched = setOf(current.removeAt(rank).id) }
                    else -> { touched = setOf(current[rank].id); current.add(random.nextInt(current.size), current.removeAt(rank)) }
                }
                val after = before.change(current)
                assertEquals(current, after.stops)
                before.legs.forEachIndexed { index, leg ->
                    val from = before.stops[index]
                    val to = before.stops[index + 1]
                    if (from.id in touched || to.id in touched) return@forEachIndexed
                    val newIndex = after.stops.indexOf(from)
                    if (after.stops.getOrNull(newIndex + 1) != to) return@forEachIndexed
                    assertEquals(leg.points, after.legs[newIndex].points)
                }
                // Le trace d'origine garde toujours ses points : seules la position et l'altitude comptent ici.
                val known = tracePoints.map { Triple(it.lon, it.lat, it.ele) }.toSet()
                val shown = after.assemble().points.map { Triple(it.lon, it.lat, it.ele) }.toSet()
                after.legs.filter { it.source.original }.flatMap { it.points }.map { Triple(it.lon, it.lat, it.ele) }
                    .filter { it in known }.forEach { assertTrue(it in shown) }
                assertTrue(after.assemble().points.zipWithNext().none { (previous, next) -> previous == next })
                route = after
            }
        }
    }

    @Test fun `a long trace is cut quickly`() {
        val longLine = List(50_000) { index -> TrackPoint(5.0 + index * 0.0001, 45.0, 100.0) }
        val source = LegSource(longLine, original = true)
        val ends = listOf(RouteStop(1, 5.0, 45.0), RouteStop(2, longLine.last().lon, 45.0))
        val route = RouteLegs.open(source, ends, listOf(0.0, source.lengthM))
        val startedAt = System.nanoTime()
        val cut = route.plan(listOf(ends[0]) + List(23) { RouteStop(10L + it, 5.1 + it * 0.2, 45.0) } + ends[1])
        assertTrue(cut.requests.isEmpty())
        assertNotNull(cut.complete(emptyList()).assemble())
        assertTrue((System.nanoTime() - startedAt) / 1_000_000 < 3_000)
    }

    // ---------- Ouvrir et enregistrer ----------

    @Test fun `a step renumbered at the same place keeps its legs`() {
        // Une nouvelle arrivee : l'ancienne devient une etape neuve au meme point (cf. RoutePlannerState.setEnd).
        val farther = beside(5, 40)
        val wanted = stops.take(4) + stops[4].copy(id = 9) + farther
        val route = opened()
        assertEquals("sans reprise, le troncon d'avant se recalculerait", listOf(3, 4), route.plan(wanted).toCompute())
        val reused = route.reuseStops(wanted)
        assertEquals(stops, reused.take(5))
        assertEquals(farther, reused.last())
        assertEquals(listOf(4), route.plan(reused).toCompute())
    }

    @Test fun `both ends of a loop keep their own stop`() {
        val loop = listOf(RouteStop(1, 5.7, 45.0), RouteStop(2, 5.8, 45.0), RouteStop(3, 5.7, 45.0))
        val route = RouteLegs.open(trace, loop, listOf(0.0, 1500.0, trace.lengthM))
        assertEquals(loop, route.reuseStops(loop))
        assertEquals(loop, route.reuseStops(listOf(loop[0].copy(id = 7), loop[1], loop[2].copy(id = 8))))
    }

    @Test fun `the place of each step follows the assembled route`() {
        val route = opened().change(stops.toMutableList().also { it[2] = beside(3, 20) })
        val positions = route.stopPositionsM()
        assertEquals(5, positions.size)
        assertEquals(positions.sorted(), positions)
        assertEquals(TrackEdit.lengthM(route.assemble().points), positions.last(), 0.1)
        assertEquals(TrackEdit.lengthM(tracePoints.take(11)), positions[1], 0.1)
    }

    @Test fun `an edit in progress comes back from the disk point for point`() {
        val described = opened().withOriginalWays(listOf(WaySegment(1000.0, "highway=path")))
        val route = described.change(stops.toMutableList().also { it[2] = beside(3, 20) })
        val text = Json.encodeToString(route.saved())
        val restored = RouteLegs.restore(Json.decodeFromString<SavedRouteLegs>(text))!!
        assertEquals(route.assemble().points, restored.assemble().points)
        assertEquals(route.assemble().ways, restored.assemble().ways)
        assertEquals(route.assemble().seconds!!, restored.assemble().seconds!!, 1e-9)
        assertTrue(restored.plan(route.stops).requests.isEmpty())
        // Le trace d'origine n'est garde qu'une fois : retirer l'etape deplacee le recoud.
        assertEquals(3, route.saved().sources.size)
        assertEquals(tracePoints, RouteLegs.restore(opened().saved())!!.assemble().points)
    }

    @Test fun `a damaged edit is not restored`() {
        val saved = opened().saved()
        assertNull(RouteLegs.restore(saved.copy(legs = saved.legs.drop(1))))
        assertNull(RouteLegs.restore(saved.copy(sources = emptyList())))
        assertNull(RouteLegs.restore(saved.copy(sources = saved.sources.map { it.copy(lat = it.lat.drop(1)) })))
    }
}
