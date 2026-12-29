package com.otakam.app.geocode

import com.otakam.app.domain.model.RouteStep
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/** Le nom des etapes deduites : l'adresse, sinon la distance depuis le depart. */
class RouteStepNamingTest {

    private val requests = ArrayList<Pair<Double, Double>>()

    private fun step(alongKm: Int, lon: Double, vararg lines: String) =
        RouteStep(lines.toList(), lon, 45.0, alongM = alongKm * 1000.0)

    private fun name(steps: List<RouteStep>, answer: (attempt: Int, lon: Double) -> List<String>?) = runBlocking {
        RouteStepNaming.name(steps, { "km ${(it / 1000).toInt()}" }) { lon, lat ->
            requests += lon to lat
            answer(requests.size, lon)
        }.map { it.lines }
    }

    @Test fun `an unnamed step takes its address, a named one keeps its name and asks nothing`() {
        val names = name(listOf(step(0, 5.0), step(5, 5.1, "Refuge"), step(9, 5.2))) { _, lon -> listOf("Rue $lon", "Die") }
        assertEquals(listOf(listOf("Rue 5.0", "Die"), listOf("Refuge"), listOf("Rue 5.2", "Die")), names)
        assertEquals(2, requests.size)
    }

    @Test fun `a place without address takes its distance, the next ones are still asked`() {
        val names = name(listOf(step(0, 5.0), step(5, 5.1), step(9, 5.2))) { _, lon -> if (lon == 5.1) emptyList() else listOf("Die") }
        assertEquals(listOf(listOf("Die"), listOf("km 5"), listOf("Die")), names)
    }

    @Test fun `a silent service is asked twice, then no more`() {
        val names = name(listOf(step(0, 5.0), step(5, 5.1), step(9, 5.2))) { _, _ -> null }
        assertEquals(listOf(listOf("km 0"), listOf("km 5"), listOf("km 9")), names)
        assertEquals(2, requests.size)
    }

    @Test fun `a first failure does not lose the address`() {
        assertEquals(listOf(listOf("Die")), name(listOf(step(0, 5.0))) { attempt, _ -> if (attempt == 1) null else listOf("Die") })
    }

    @Test fun `the two ends of a loop are asked once`() {
        assertEquals(listOf(listOf("Die"), listOf("Die")), name(listOf(step(0, 5.0), step(9, 5.0))) { _, _ -> listOf("Die") })
        assertEquals(1, requests.size)
    }
}
