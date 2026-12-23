package com.otakam.app.map.offline

import com.otakam.app.data.seed.Providers
import com.otakam.app.map.CommunityBasemap
import com.otakam.app.ui.offline.offlineDownloadAvailable
import com.otakam.app.watch.WatchTileSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Les cartes livrees qui ne se telechargent pas. Sentinel-2 d'EOX s'affiche sans se telecharger, les photos aeriennes de l'IGN se telechargent. */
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

    /** Le geoportail polonais exclut la collecte automatique d'images, l'AF3V ne publie aucune licence. */
    @Test fun `Poland and AF3V are shown but never downloaded in bulk`() {
        listOf("pl", "af3v").forEach { id ->
            val provider = seeded.first { it.id == id }
            assertTrue(id, BulkDownloadPolicy.forbids(provider))
            assertFalse(id, offlineDownloadAvailable(id, seeded))
            // Meme rendue opaque, la carte ne part pas vers la montre : c'est le service qui refuse.
            assertFalse(id, WatchTileSource.supports(provider.copy(transparent = false)))
        }
    }

    /** Une carte ajoutee a la main sur le meme service suit la meme regle, quel que soit son identifiant. */
    @Test fun `the service decides, not the identifier`() {
        listOf("pl", "af3v").forEach { id ->
            val provider = seeded.first { it.id == id }
            assertTrue(id, BulkDownloadPolicy.forbids(provider.copy(id = "custom", builtin = false)))
        }
    }

    @Test fun `the other shipped maps keep their offline download`() {
        val refused = seeded.filter { BulkDownloadPolicy.forbids(it) }.map { it.id }.toSet()
        assertEquals(setOf("osm", "otakam", "pl", "af3v", Providers.SENTINEL2_ID, CommunityBasemap.PROVIDER_ID), refused)
    }
}
