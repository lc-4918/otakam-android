package com.otakam.app.map.offline

import com.otakam.app.data.seed.Providers
import com.otakam.app.map.CommunityBasemap
import com.otakam.app.ui.offline.offlineDownloadAvailable
import com.otakam.app.watch.WatchTileSource
import com.otakam.app.watch.WatchTiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Les cartes livrees qui ne se telechargent pas. Sentinel-2 d'EOX s'affiche sans se telecharger, les photos aeriennes de l'IGN se telechargent. */
class BulkDownloadPolicyTest {

    private val seeded = Providers.defaults()
    private val withRetired = seeded + Providers.retired()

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
            val provider = withRetired.first { it.id == id }
            assertTrue(id, BulkDownloadPolicy.forbids(provider))
            assertFalse(id, offlineDownloadAvailable(id, withRetired))
            // Meme rendue opaque, la carte ne part pas vers la montre : c'est le service qui refuse.
            assertFalse(id, WatchTileSource.supports(provider.copy(transparent = false)))
        }
    }

    /** Une carte ajoutee a la main sur le meme service suit la meme regle, quel que soit son identifiant. */
    @Test fun `the service decides, not the identifier`() {
        listOf("pl", "af3v").forEach { id ->
            val provider = withRetired.first { it.id == id }
            assertTrue(id, BulkDownloadPolicy.forbids(provider.copy(id = "custom", builtin = false)))
        }
    }

    /** Une ancienne liste de cartes peut ramener les cartes retirees : elles restent hors du telechargement. */
    @Test fun `the retired maps stay out of bulk download when restored`() {
        Providers.retired().forEach { assertTrue(it.id, BulkDownloadPolicy.forbids(it)) }
    }

    /** La carte belge n'est plus livree, mais une ancienne liste de cartes peut la ramener. */
    @Test fun `the retired Belgian map stays out of bulk download when restored`() {
        assertTrue(seeded.none { it.id == "be" })
        val restored = seeded.first { it.id == "at" }
            .copy(id = "be", urlTemplate = "https://cartoweb.wmts.ngi.be/1.0.0/topo/default/3857/{z}/{y}/{x}.png")
        assertTrue(BulkDownloadPolicy.forbids(restored))
    }

    /** Le style d'OpenFreeMap ne se range pas en tuiles, mais ses tuiles servent toujours a l'envoi vers la montre. */
    @Test fun `the watch keeps its OpenFreeMap source`() {
        assertTrue(WatchTileSource.supports(com.otakam.app.watch.vector.WatchOsmSource.provider("Otakam")))
    }

    /** L'accord de Freemap : zoom 16 et 10 000 tuiles au plus, meme pour une carte ajoutee a la main avec un jeton. */
    @Test fun `Freemap Outdoor can be downloaded within the limits of its service`() {
        val freemap = seeded.first { it.id == "freemap_outdoor" }
        assertTrue(offlineDownloadAvailable("freemap_outdoor", seeded))
        assertTrue(WatchTileSource.supports(freemap))
        assertEquals(listOf(WatchTiles.Detail.FINE), WatchTileSource.availableDetails(freemap))
        listOf(freemap, freemap.copy(id = "custom", builtin = false, maxZoom = 20, urlTemplate = freemap.urlTemplate + "@2x?token=x")).forEach {
            assertEquals(BulkDownloadPolicy.Limits(maxZoom = 16, maxTiles = 10_000), BulkDownloadPolicy.limitsOf(it))
            assertEquals(16, BulkDownloadPolicy.maxDownloadZoom(it))
        }
    }

    @Test fun `a service without limits keeps the zoom of the map`() {
        val ortho = seeded.first { it.id == Providers.IGN_ORTHO_ID }
        assertEquals(null, BulkDownloadPolicy.limitsOf(ortho))
        assertEquals(ortho.maxZoom, BulkDownloadPolicy.maxDownloadZoom(ortho))
    }

    @Test fun `the other shipped maps keep their offline download`() {
        val refused = seeded.filter { BulkDownloadPolicy.forbids(it) }.map { it.id }.toSet()
        assertEquals(setOf("osm", "otakam", "pl", "no", "ch",
            "openfreemap", Providers.SENTINEL2_ID, CommunityBasemap.PROVIDER_ID), refused)
    }
}
