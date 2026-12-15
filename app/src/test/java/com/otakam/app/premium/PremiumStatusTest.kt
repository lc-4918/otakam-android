package com.otakam.app.premium

import com.otakam.app.account.Account
import com.otakam.app.account.AccountState
import com.otakam.app.basemap.BasemapAccessState
import com.otakam.app.basemap.BasemapRight
import org.junit.Assert.assertEquals
import org.junit.Test

class PremiumStatusTest {
    private val now = 1_000_000L
    private fun signedIn(watchApp: Boolean) =
        AccountState.SignedIn(Account(1, "luc", "luc@example.com", watchApp = watchApp))

    @Test fun `free right and signed out, nothing is open`() {
        assertEquals(PremiumStatus(), PremiumStatus.of(BasemapAccessState(BasemapRight.FREE), AccountState.SignedOut, now))
    }

    @Test fun `a premium right in progress opens premium`() {
        val status = PremiumStatus.of(BasemapAccessState(BasemapRight.PREMIUM, untilMs = now + 1), signedIn(false), now)
        assertEquals(PremiumStatus(premium = true, watchApp = false, signedIn = true), status)
    }

    @Test fun `an ended premium right no longer opens premium`() {
        val status = PremiumStatus.of(BasemapAccessState(BasemapRight.PREMIUM, untilMs = now), signedIn(false), now)
        assertEquals(false, status.premium)
    }

    @Test fun `the watch app follows the signed in account only`() {
        assertEquals(true, PremiumStatus.of(BasemapAccessState(), signedIn(true), now).watchApp)
        assertEquals(false, PremiumStatus.of(BasemapAccessState(), AccountState.SignedOut, now).watchApp)
    }

    private fun withTrial(available: Boolean, until: String?) = AccountState.SignedIn(
        Account(1, "luc", "luc@example.com", trialAvailable = available, trialUntil = until),
    )

    @Test fun `a signed in account that never tried can start the trial`() {
        val status = PremiumStatus.of(BasemapAccessState(), withTrial(available = true, until = null), now)
        assertEquals(true, status.signedIn)
        assertEquals(true, status.trialAvailable)
        assertEquals(false, status.trialActive)
        assertEquals(false, status.trialFeaturesOpen)
        assertEquals(false, status.trialEnded)
    }

    @Test fun `a trial in progress opens the trial features but is not premium`() {
        // now = 1 000 000 ms apres 1970 : 1970-01-01T00:16:40Z. L'essai finit une seconde plus tard.
        val status = PremiumStatus.of(BasemapAccessState(), withTrial(available = false, until = "1970-01-01T00:16:41Z"), now)
        assertEquals(true, status.trialActive)
        assertEquals(true, status.trialFeaturesOpen)
        assertEquals(false, status.premium)
        assertEquals(1_001_000L, status.trialUntilMs)
    }

    @Test fun `an ended trial closes the trial features`() {
        val status = PremiumStatus.of(BasemapAccessState(), withTrial(available = false, until = "1970-01-01T00:16:40Z"), now)
        assertEquals(false, status.trialActive)
        assertEquals(false, status.trialFeaturesOpen)
        assertEquals(true, status.trialEnded)
    }

    @Test fun `an unreadable trial end counts as no trial`() {
        val status = PremiumStatus.of(BasemapAccessState(), withTrial(available = false, until = "demain"), now)
        assertEquals(null, status.trialUntilMs)
        assertEquals(false, status.trialActive)
    }
}
