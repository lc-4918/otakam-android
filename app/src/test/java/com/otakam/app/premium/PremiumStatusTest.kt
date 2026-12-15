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
        assertEquals(PremiumStatus(premium = true, watchApp = false), status)
    }

    @Test fun `an ended premium right no longer opens premium`() {
        val status = PremiumStatus.of(BasemapAccessState(BasemapRight.PREMIUM, untilMs = now), signedIn(false), now)
        assertEquals(false, status.premium)
    }

    @Test fun `the watch app follows the signed in account only`() {
        assertEquals(true, PremiumStatus.of(BasemapAccessState(), signedIn(true), now).watchApp)
        assertEquals(false, PremiumStatus.of(BasemapAccessState(), AccountState.SignedOut, now).watchApp)
    }
}
