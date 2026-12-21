package com.otakam.app.ui.planner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** La carte se cadre sur le parcours dans la place que laisse la bande, donc une fois celle-ci mesuree. */
class RouteFramingTest {
    @Test fun `framing waits for an expanded band to report its height`() {
        assertEquals(RouteFraming.UnmeasuredMs, RouteFraming.settleDelayMs(bandExpanded = true, bandHeightPx = 0))
        assertEquals(RouteFraming.SettledMs, RouteFraming.settleDelayMs(bandExpanded = true, bandHeightPx = 900))
    }

    @Test fun `a collapsed band does not delay framing`() {
        assertEquals(RouteFraming.SettledMs, RouteFraming.settleDelayMs(bandExpanded = false, bandHeightPx = 0))
    }

    /** Les totaux du parcours font grandir le panneau apres le cadrage : sa nouvelle hauteur le fait refaire. */
    @Test fun `a band that grows just after framing reframes the route`() {
        assertTrue(RouteFraming.followsBand(nowMs = 10_500, framedAtMs = 10_000, framedBandPx = 666, bandHeightPx = 959))
        // Une hauteur qui retombe aussi : c'est la place laissee qui compte.
        assertTrue(RouteFraming.followsBand(nowMs = 10_500, framedAtMs = 10_000, framedBandPx = 959, bandHeightPx = 666))
    }

    @Test fun `the same height, a late change or no framing do not reframe`() {
        assertFalse("meme hauteur", RouteFraming.followsBand(10_500, 10_000, 959, 959))
        assertFalse("trop tard : un geste sur la feuille",
            RouteFraming.followsBand(10_000 + RouteFraming.FollowWindowMs + 1, 10_000, 666, 959))
        assertFalse("pas de cadrage recent", RouteFraming.followsBand(10_500, Long.MIN_VALUE, 666, 959))
        assertFalse("bande rangee", RouteFraming.followsBand(10_500, 10_000, 666, 0))
    }
}
