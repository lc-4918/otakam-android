package com.otakam.app.ui.routes

import com.otakam.app.data.db.SettingsEntity
import com.otakam.app.premium.PremiumStatus
import com.otakam.app.ui.tour.GuidedTour
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Le bouton des points d'interet suit le reglage ET le compte (Luc, 2026-12-25). */
class PoiButtonShownTest {
    private val enabled = SettingsEntity(poiEnabled = true)
    private val signedOut = PremiumStatus()
    private val premium = PremiumStatus(premium = true, signedIn = true)
    private val trial = PremiumStatus(signedIn = true, trialActive = true, trialUntilMs = Long.MAX_VALUE)

    @Test fun `signed out, the button is absent even when its setting is on`() {
        assertFalse(poiButtonShown(enabled, signedOut, tour = null))
    }

    @Test fun `premium or trial shows it when the setting is on`() {
        assertTrue(poiButtonShown(enabled, premium, tour = null))
        assertTrue(poiButtonShown(enabled, trial, tour = null))
        assertFalse(poiButtonShown(SettingsEntity(poiEnabled = false), premium, tour = null))
    }

    @Test fun `the personalize tour shows it to everyone`() {
        assertTrue(poiButtonShown(settingsDuringTour(SettingsEntity(), GuidedTour.PERSONALIZE), signedOut, GuidedTour.PERSONALIZE))
        assertFalse(poiButtonShown(enabled, signedOut, GuidedTour.RECORDING))
    }
}
