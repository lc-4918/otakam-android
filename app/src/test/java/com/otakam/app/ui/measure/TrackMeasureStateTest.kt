package com.otakam.app.ui.measure

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackMeasureStateTest {

    private fun point(alongM: Double, layerId: Long = 1L) =
        MeasurePoint(layerId, "Boucle", 0, 6.0 + alongM / 100_000.0, 45.0, alongM)

    private fun measured(): TrackMeasureState = TrackMeasureState().apply {
        open(null)
        chooseStart(point(1000.0))
        chooseEnd(point(4000.0))
    }

    @Test fun openThenTwoPoints_givesTheResultAndAsksForFraming() {
        val state = measured()
        assertEquals(MeasureMode.RESULT, state.mode)
        assertEquals(3000.0, state.meters!!, 1e-9)
        assertEquals(1, state.frameRequests)
    }

    @Test fun theMeasureStaysOpen_aTapOnATrackStartsANewOne() {
        val state = measured()
        assertTrue("la regle reste allumee", state.active)
        state.chooseStart(point(200.0, layerId = 2L))
        assertEquals(MeasureMode.PICKING, state.mode)
        assertEquals(2L, state.start!!.layerId)
        assertNull("l'ancienne arrivee s'efface", state.end)
    }

    @Test fun close_leavesNothing() {
        val state = measured()
        state.close()
        assertEquals(MeasureMode.OFF, state.mode)
        assertNull(state.start)
        assertNull(state.end)
        assertNull(state.meters)
        assertNull(state.locked)
    }

    @Test fun pointsAreIgnoredWhenTheMeasureIsClosed() {
        val state = TrackMeasureState()
        state.chooseStart(point(0.0))
        assertNull("une lecture qui revient apres la fermeture ne pose rien", state.start)
    }

    @Test fun changeStart_clearsOnlyTheStart() {
        val state = TrackMeasureState()
        state.open(null)
        state.chooseStart(point(1000.0))
        state.changeStart()
        assertNull(state.start)
        assertTrue(state.picking)
    }

    @Test fun lockedTrack_survivesANewMeasure() {
        val state = TrackMeasureState()
        state.open(LockedTrack(7L, "Replat"))
        state.chooseStart(point(1000.0, layerId = 7L))
        state.chooseEnd(point(2000.0, layerId = 7L))
        state.restart()
        assertEquals(LockedTrack(7L, "Replat"), state.locked)
        assertNull(state.start)
        assertTrue(state.picking)
    }

    @Test fun dragMovesOnePoint_andReleaseAsksForFraming() {
        val state = measured()
        state.beginDrag(MeasureEnd.B)
        state.move(MeasureEnd.B, point(6000.0))
        assertEquals(5000.0, state.meters!!, 1e-9)
        assertEquals(MeasureEnd.B, state.dragging)
        state.endDrag()
        assertNull(state.dragging)
        assertEquals(2, state.frameRequests)
    }

    @Test fun swap_exchangesAAndB() {
        val state = measured()
        state.swap()
        assertEquals(4000.0, state.start!!.alongM, 1e-9)
        assertEquals(1000.0, state.end!!.alongM, 1e-9)
        assertEquals(3000.0, state.meters!!, 1e-9)
    }

    @Test fun secondPointWithoutStart_isIgnored() {
        val state = TrackMeasureState()
        state.open(null)
        state.chooseEnd(point(1000.0))
        assertNull(state.end)
        assertFalse(state.mode == MeasureMode.RESULT)
    }

    @Test fun noTrackTaps_count() {
        val state = TrackMeasureState()
        state.noTrackHere(); state.noTrackHere()
        assertEquals(2, state.noTrackTaps)
    }
}
