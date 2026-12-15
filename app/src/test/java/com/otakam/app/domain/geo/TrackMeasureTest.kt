package com.otakam.app.domain.geo

import com.otakam.app.domain.model.Sample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackMeasureTest {

    /** Trace est-ouest a latitude 45, un point tous les 0,001 deg (~78,7 m). */
    private fun track(n: Int = 5, lat: Double = 45.0): List<Sample> {
        var cum = 0.0
        return (0 until n).map { i ->
            if (i > 0) cum += TrackMath.haversine(6.0 + (i - 1) * 0.001, lat, 6.0 + i * 0.001, lat)
            Sample(x = cum, z = 0.0, slope = 0.0, t = null, lon = 6.0 + i * 0.001, lat = lat)
        }
    }

    @Test fun project_offTrack_fallsOnTheOrthogonalFoot() {
        val s = track()
        // Point pose au nord du 3e sommet : le pied de la perpendiculaire est ce sommet meme.
        val p = TrackMeasure.project(s, 6.002, 45.0005)!!
        assertEquals(6.002, p.lon, 1e-6)
        assertEquals(45.0, p.lat, 1e-6)
        assertEquals(s[2].x, p.alongM, 1.0)
        assertEquals(55.0, p.awayM, 5.0)          // 0,0005 deg de latitude ~ 55,6 m
    }

    @Test fun project_betweenTwoSamples_interpolatesKilometrage() {
        val s = track()
        val p = TrackMeasure.project(s, 6.0005, 45.0)!!
        assertEquals((s[0].x + s[1].x) / 2, p.alongM, 1.0)
        assertEquals(0.0, p.awayM, 1.0)
    }

    @Test fun project_beyondTheEnd_fallsOnTheEnd() {
        val s = track()
        // Loin derriere le depart, et loin devant l'arrivee : on retombe sur l'extremite la plus proche.
        val before = TrackMeasure.project(s, 5.990, 45.0)!!
        assertEquals(s.first().lon, before.lon, 1e-9)
        assertEquals(0.0, before.alongM, 1e-6)
        val after = TrackMeasure.project(s, 6.020, 45.0)!!
        assertEquals(s.last().lon, after.lon, 1e-9)
        assertEquals(s.last().x, after.alongM, 1e-6)
    }

    @Test fun project_picksTheNearestOfTwoTracks() {
        val north = track(lat = 45.0)
        val south = track(lat = 44.99)
        val lat = 44.9999   // tout proche de la trace nord
        val toNorth = TrackMeasure.project(north, 6.002, lat)!!
        val toSouth = TrackMeasure.project(south, 6.002, lat)!!
        assertTrue(toNorth.awayM < toSouth.awayM)
    }

    @Test fun project_emptyTrack_isNull() {
        assertNull(TrackMeasure.project(emptyList(), 6.0, 45.0))
    }

    /** Trace est-ouest qui monte de 10 m par point, horodatee a 60 s par point si [timed]. */
    private fun climb(n: Int = 5, timed: Boolean = false): List<Sample> =
        track(n).mapIndexed { i, s -> s.copy(z = 100.0 + 10.0 * i, t = if (timed) 60.0 * i else null) }

    @Test fun slice_keepsTheInnerSamplesAndInterpolatesBothEnds() {
        val s = track()
        val from = (s[0].x + s[1].x) / 2
        val to = (s[3].x + s[4].x) / 2
        val portion = TrackMeasure.slice(s, from, to)
        assertEquals(5, portion.size)                       // A, trois sommets, B
        assertEquals(6.0005, portion.first().lon, 1e-6)
        assertEquals(6.0035, portion.last().lon, 1e-6)
        assertEquals(0.0, portion.first().x, 1e-9)          // re-basee : part de 0 en A
        assertEquals(to - from, portion.last().x, 1e-6)
    }

    @Test fun slice_takenBackwards_runsFromAToB() {
        val s = track()
        val portion = TrackMeasure.slice(s, s[3].x, s[1].x)
        assertEquals(6.003, portion.first().lon, 1e-6)     // A est le point de depart de la mesure
        assertEquals(6.001, portion.last().lon, 1e-6)
        assertEquals(0.0, portion.first().x, 1e-9)
        assertEquals(s[3].x - s[1].x, portion.last().x, 1e-6)
        assertTrue(portion.zipWithNext().all { (a, b) -> b.x >= a.x })
    }

    @Test fun slice_beyondTheTrack_isClampedToItsEnds() {
        val s = track()
        val portion = TrackMeasure.slice(s, -100.0, s.last().x + 100.0)
        assertEquals(s.first().lon, portion.first().lon, 1e-9)
        assertEquals(s.last().lon, portion.last().lon, 1e-9)
        assertEquals(s.last().x, portion.last().x, 1e-6)
    }

    @Test fun slice_ofASinglePoint_isThatPoint() {
        val s = track()
        assertEquals(1, TrackMeasure.slice(s, s[2].x, s[2].x).size)
    }

    @Test fun slice_ofAnEmptyTrack_isEmpty() {
        assertTrue(TrackMeasure.slice(emptyList(), 0.0, 100.0).isEmpty())
    }

    @Test fun stats_forwardClimbs_backwardDescends() {
        val s = climb()
        val up = TrackMeasure.stats(TrackMeasure.slice(s, s[0].x, s[4].x), hasZ = true, hasTime = false)
        assertEquals(40.0, up.ascentM!!, 1e-6)
        assertEquals(0.0, up.descentM!!, 1e-6)
        val down = TrackMeasure.stats(TrackMeasure.slice(s, s[4].x, s[0].x), hasZ = true, hasTime = false)
        assertEquals(0.0, down.ascentM!!, 1e-6)
        assertEquals(40.0, down.descentM!!, 1e-6)
        assertEquals(up.meters, down.meters, 1e-6)
    }

    @Test fun stats_withoutTime_estimatesTheDuration_slowerUphill() {
        val s = climb()
        val up = TrackMeasure.stats(TrackMeasure.slice(s, s[0].x, s[4].x), hasZ = true, hasTime = false)
        val down = TrackMeasure.stats(TrackMeasure.slice(s, s[4].x, s[0].x), hasZ = true, hasTime = false)
        assertTrue(up.estimated)
        assertTrue(up.seconds!! > down.seconds!!)
    }

    @Test fun stats_withTime_givesTheMeasuredTime() {
        val s = climb(timed = true)
        val forward = TrackMeasure.stats(TrackMeasure.slice(s, s[1].x, s[3].x), hasZ = true, hasTime = true)
        assertFalse(forward.estimated)
        assertEquals(120.0, forward.seconds!!, 1e-6)
        // A rebours : toujours une duree positive, pas un temps qui recule.
        val backward = TrackMeasure.stats(TrackMeasure.slice(s, s[3].x, s[1].x), hasZ = true, hasTime = true)
        assertEquals(120.0, backward.seconds!!, 1e-6)
    }

    @Test fun stats_withoutElevation_announcesNeitherClimbNorDuration() {
        val s = track()
        val stats = TrackMeasure.stats(TrackMeasure.slice(s, s[0].x, s[4].x), hasZ = false, hasTime = false)
        assertNull(stats.ascentM)
        assertNull(stats.descentM)
        assertNull(stats.seconds)
        assertEquals(s[4].x, stats.meters, 1e-6)
    }
}
