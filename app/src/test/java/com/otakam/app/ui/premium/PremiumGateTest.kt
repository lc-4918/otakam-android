package com.otakam.app.ui.premium

import com.otakam.app.account.Account
import com.otakam.app.premium.PremiumStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PremiumGateTest {
    private val premium = PremiumStatus(premium = true, signedIn = true)
    private val trial = PremiumStatus(signedIn = true, trialActive = true, trialUntilMs = Long.MAX_VALUE)

    @Test fun `in premium the action runs and nothing is offered`() {
        val gate = PremiumGate { premium }
        var runs = 0
        gate.require(PremiumFeature.POI) { runs++ }
        gate.require(PremiumFeature.SYNC) { runs++ }
        assertEquals(2, runs)
        assertNull(gate.offered)
    }

    @Test fun `without premium the offer opens instead of the action`() {
        val gate = PremiumGate { PremiumStatus() }
        var runs = 0
        gate.require(PremiumFeature.POI) { runs++ }
        assertEquals(0, runs)
        assertEquals(PremiumFeature.POI, gate.offered)
        // L'action attend l'essai, s'il commence depuis la popup.
        gate.pendingAction?.invoke()
        assertEquals(1, runs)
        gate.dismiss()
        assertNull(gate.offered)
        assertNull(gate.pendingAction)
    }

    @Test fun `the gate reads the status at each tap`() {
        var status = PremiumStatus()
        val gate = PremiumGate { status }
        var runs = 0
        gate.require(PremiumFeature.POI) { runs++ }
        status = premium
        gate.require(PremiumFeature.POI) { runs++ }
        assertEquals(1, runs)
    }

    /** Le tableau de bord, l'alerte d'eloignement et la recherche de lieu sont gratuits (Luc, 2026-12-15), le mode expert (2026-12-21) et la retouche des traces (2026-12-22) aussi. */
    @Test fun `dashboard, off-track alert, place search and track editing are not premium features`() {
        val names = PremiumFeature.entries.map { it.name }
        listOf("DASHBOARD", "OFF_TRACK_ALERT", "PLACE_SEARCH", "ADVANCED_SETTINGS", "TRACK_EDIT").forEach { assertFalse(it, it in names) }
    }

    /** L'essai ouvre les fonctions qui s'essaient, pas l'itineraire hors ligne (Luc, 2026-12-15). */
    @Test fun `the trial opens every trial feature but not offline routing`() {
        val gate = PremiumGate { trial }
        val trialFeatures = PremiumFeature.entries.filter { it.trial }
        assertEquals(listOf(PremiumFeature.POI), trialFeatures)
        var runs = 0
        trialFeatures.forEach { gate.require(it) { runs++ } }
        assertEquals(trialFeatures.size, runs)
        assertNull(gate.offered)
        assertTrue(gate.trialFeaturesOpen)
        assertFalse(gate.premium)

        gate.require(PremiumFeature.SYNC) { runs++ }
        assertEquals(trialFeatures.size, runs)
        assertEquals(PremiumFeature.SYNC, gate.offered)
        // La publication non plus : premium seulement, sans essai (Luc, 2026-12-21).
        gate.require(PremiumFeature.PUBLISH) { runs++ }
        assertEquals(trialFeatures.size, runs)
        assertEquals(PremiumFeature.PUBLISH, gate.offered)
    }

    /** L'essai demande avant la connexion part avec un compte gratuit, jamais avec un compte premium ni deux fois. */
    @Test fun `the requested trial starts after sign-in for a free account only`() {
        val free = Account(id = 8, username = "essai", email = "essai@otakam.test", trialAvailable = true)
        assertTrue(startsTrialAfterSignIn(free))
        assertFalse(startsTrialAfterSignIn(free.copy(premium = true)))
        assertFalse(startsTrialAfterSignIn(free.copy(trialAvailable = false)))
    }
}
