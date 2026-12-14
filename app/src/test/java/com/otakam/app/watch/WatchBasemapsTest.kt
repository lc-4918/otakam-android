package com.otakam.app.watch

import com.otakam.app.data.seed.Providers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchBasemapsTest {

    private fun sendable(providers: List<com.otakam.app.data.db.ProviderEntity> = Providers.defaults()) =
        WatchBasemaps.sendable(providers, planIgnName = "Plan IGN", osmName = "Otakam")

    @Test fun `the plan ign is offered once and drawn for the watch`() {
        assertEquals(listOf("plan_ign_vector"), sendable().filter { it.name == "Plan IGN" }.map { it.id })
    }

    @Test fun `the IGN aerial photos are offered as they are`() {
        assertTrue(sendable().any { it.id == "ign_ortho" })
    }

    @Test fun `a disabled basemap is not offered and the two watch basemaps always are`() {
        val disabled = Providers.defaults().map { it.copy(enabled = false) }
        assertEquals(listOf("plan_ign_vector", "otakam_osm"), sendable(disabled).map { it.id })
    }

    @Test fun `an ign map on the phone opens the dialog on the plan ign`() {
        assertEquals("plan_ign_vector", WatchBasemaps.initialId("plan_ign"))
        assertEquals("ign_ortho", WatchBasemaps.initialId("ign_ortho"))
    }
}
