package com.otakam.app.map.offline

import com.otakam.app.data.seed.Providers
import com.otakam.app.ui.offline.offlineDownloadAvailable
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Les images satellite : Sentinel-2 d'EOX s'affiche sans se telecharger, les photos aeriennes de l'IGN se telechargent. */
class BulkDownloadPolicyTest {

    private val seeded = Providers.defaults()

    @Test fun `Sentinel-2 is shown but never downloaded in bulk`() {
        val sentinel = seeded.first { it.id == Providers.SENTINEL2_ID }
        assertTrue(sentinel.enabled)
        assertTrue(sentinel.urlTemplate.contains("s2cloudless_3857"))
        assertTrue(BulkDownloadPolicy.forbids(sentinel))
        assertFalse(offlineDownloadAvailable(Providers.SENTINEL2_ID, seeded))
    }

    @Test fun `the IGN aerial photos can be downloaded`() {
        val ortho = seeded.first { it.id == Providers.IGN_ORTHO_ID }
        assertFalse(BulkDownloadPolicy.forbids(ortho))
        assertTrue(offlineDownloadAvailable(Providers.IGN_ORTHO_ID, seeded))
    }
}
