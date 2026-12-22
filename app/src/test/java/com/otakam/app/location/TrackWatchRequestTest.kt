package com.otakam.app.location

import com.otakam.app.domain.geo.AutoFollow
import com.otakam.app.domain.geo.RecordingPhase
import com.otakam.app.domain.model.Sample
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** "Suivre" : la trace demandee se rejoint, puis se suit des la premiere position dessus. */
class TrackWatchRequestTest {

    private val threshold = 50.0

    // Une ligne droite vers le nord, de 1112 m.
    private fun line(lon: Double) = listOf(
        Sample(0.0, 0.0, 0.0, null, lon, 45.2),
        Sample(1112.0, 0.0, 0.0, null, lon, 45.21),
    )

    private fun candidate(layerId: Long, lon: Double = 5.7, index: Int = 0, count: Int = 1) =
        FollowCatalog.candidate(layerId, "Trace", index, count, line(lon))

    private fun request(vararg candidates: AutoFollow.Candidate) =
        TrackWatch.request(TrackWatch.FollowRequest(candidates.first().id, "Trace", candidates.toList()))

    private fun step(lat: Double, lon: Double = 5.7, accuracyM: Double = 5.0, arm: Boolean = true) =
        TrackWatch.stepRequest(lat, lon, accuracyM, threshold, nowMs = 1_000L, arm = arm)

    @Before @After fun reset() {
        TrackWatch.stop()
        TrackWatch.setDashboard(false)
        TrackWatch.stop()
        TrackWatch.acceptRouteAlert()
        FollowCatalog.setRoute(null, "")
    }

    @Test fun `on the track, the first fix starts following with the alert armed`() {
        request(candidate(7))
        assertTrue(TrackWatch.dashboard.value)
        assertTrue(TrackWatch.dashboardRequested.value)
        assertTrue(step(45.205))
        assertEquals(7L, TrackWatch.followed.value?.layerId)
        assertEquals(556.0, TrackWatch.alongM.value!!, 5.0)
        assertTrue(TrackWatch.armed.value)
        assertNull("plus rien a rejoindre", TrackWatch.requested.value)
        assertNull(TrackWatch.requestedAwayM.value)
        assertTrue("le tableau de bord reste", TrackWatch.dashboardRequested.value)
    }

    @Test fun `far away, the distance is published and following waits`() {
        request(candidate(7))
        assertNull(TrackWatch.requestedAwayM.value)
        assertFalse(step(45.2, lon = 5.71))
        assertEquals(784.0, TrackWatch.requestedAwayM.value!!, 10.0)
        assertNull(TrackWatch.followed.value)
        assertTrue(step(45.2))
    }

    @Test fun `a blurry fix gives a distance but never starts following`() {
        request(candidate(7))
        assertFalse(step(45.205, accuracyM = 200.0))
        assertNotNull(TrackWatch.requestedAwayM.value)
        assertNull(TrackWatch.followed.value)
    }

    @Test fun `the alert stays off when it is off in the settings`() {
        request(candidate(7))
        assertTrue(step(45.205, arm = false))
        assertFalse(TrackWatch.armed.value)
    }

    @Test fun `the nearest segment of the layer is the one followed`() {
        request(candidate(7, lon = 5.75, index = 0, count = 2), candidate(7, lon = 5.7, index = 1, count = 2))
        assertTrue(step(45.205))
        assertEquals(1, TrackWatch.followed.value?.trackIndex)
    }

    @Test fun `asking for another track drops the one being followed`() {
        request(candidate(7))
        step(45.205)
        request(candidate(8, lon = 5.72))
        assertNull(TrackWatch.followed.value)
        assertEquals(8L, TrackWatch.requested.value?.layerId)
    }

    @Test fun `asking again for the followed track does not start over`() {
        request(candidate(7))
        step(45.205)
        request(candidate(7))
        assertEquals(7L, TrackWatch.followed.value?.layerId)
        assertEquals(1_000L, TrackWatch.startedAtMs.value)
        assertNull(TrackWatch.requested.value)
    }

    /** L'itineraire s'accroche tout seul des qu'on est dessus : "Suivre" allume quand meme son alerte. */
    @Test fun `asking for a track already followed arms its alert`() {
        request(candidate(7))
        step(45.205, arm = false)
        TrackWatch.request(TrackWatch.FollowRequest(7, "Trace", listOf(candidate(7))), arm = true)
        assertTrue(TrackWatch.armed.value)
    }

    /** Accroche au depart puis eloigne, on demande a suivre : il faut rejoindre la trace, sans alerte. */
    @Test fun `asking for the followed track from away from it asks to join it`() {
        request(candidate(7))
        step(45.205)
        TrackWatch.step(780.0, threshold, 556.0)
        assertTrue(TrackWatch.alerting.value)
        request(candidate(7))
        assertNull(TrackWatch.followed.value)
        assertFalse(TrackWatch.alerting.value)
        assertEquals(7L, TrackWatch.requested.value?.layerId)
    }

    @Test fun `closing the dashboard forgets the request`() {
        request(candidate(7))
        TrackWatch.setDashboard(false)
        assertNull(TrackWatch.requested.value)
        assertFalse(TrackWatch.dashboardRequested.value)
        assertFalse(step(45.205))
    }

    @Test fun `a location cut keeps the request waiting`() {
        request(candidate(7))
        TrackWatch.stop(forgetBell = false)
        assertTrue(step(45.205))
    }

    @Test fun `a recalculated route is the one to join`() {
        val old = candidate(FollowCatalog.ROUTE_ID, lon = 5.7)
        FollowCatalog.setRoute(old.samples, "Trajet")
        request(old)
        FollowCatalog.setRoute(line(5.75), "Trajet")
        assertFalse(step(45.205, lon = 5.7))
        assertTrue(step(45.205, lon = 5.75))
        assertTrue(TrackWatch.followsRoute)
    }

    @Test fun `asking for the route lifts an earlier refusal of its alert`() {
        val route = candidate(FollowCatalog.ROUTE_ID)
        request(route)
        step(45.205)
        TrackWatch.stopFromNotification()
        assertTrue(TrackWatch.routeAlertDeclined)
        request(route)
        assertFalse(TrackWatch.routeAlertDeclined)
    }

    /** "Arreter" dans la notification, avant d'avoir rejoint l'itineraire : il ne se reaccroche pas seul. */
    @Test fun `stopping from the notification drops the request for good`() {
        request(candidate(FollowCatalog.ROUTE_ID))
        TrackWatch.stopFromNotification()
        assertNull(TrackWatch.requested.value)
        assertTrue(TrackWatch.routeAlertDeclined)
    }

    /** Telephone en poche, on marche vers la trace : le suivi doit pouvoir commencer ecran eteint. */
    @Test fun `a pending request keeps tracking with the screen off`() {
        assertFalse(BackgroundTracking.neededNow() && TrackRecorder.recording.value.phase == RecordingPhase.IDLE)
        request(candidate(7))
        assertTrue(BackgroundTracking.neededNow())
    }
}
