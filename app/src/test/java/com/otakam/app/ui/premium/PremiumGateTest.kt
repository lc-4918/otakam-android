package com.otakam.app.ui.premium

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PremiumGateTest {
    @Test fun `in premium the action runs and nothing is offered`() {
        val gate = PremiumGate { true }
        var runs = 0
        gate.require(PremiumFeature.POI) { runs++ }
        assertEquals(1, runs)
        assertNull(gate.offered)
    }

    @Test fun `without premium the offer opens instead of the action`() {
        val gate = PremiumGate { false }
        var runs = 0
        gate.require(PremiumFeature.TRACK_EDIT) { runs++ }
        assertEquals(0, runs)
        assertEquals(PremiumFeature.TRACK_EDIT, gate.offered)
        gate.dismiss()
        assertNull(gate.offered)
    }

    @Test fun `the gate reads premium at each tap`() {
        var premium = false
        val gate = PremiumGate { premium }
        var runs = 0
        gate.require(PremiumFeature.DASHBOARD) { runs++ }
        premium = true
        gate.require(PremiumFeature.DASHBOARD) { runs++ }
        assertEquals(1, runs)
    }
}
