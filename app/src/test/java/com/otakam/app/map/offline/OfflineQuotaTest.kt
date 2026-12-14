package com.otakam.app.map.offline

import com.otakam.app.data.db.ProviderEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** La limite de 1 Go des cartes telechargees sans compte premium. */
class OfflineQuotaTest {

    @get:Rule val folder = TemporaryFolder()

    private fun mbtiles(id: String, file: String) =
        ProviderEntity(id, "Carte $id", "Local", "MBTILES", file, builtin = false)

    @Test fun `only maps downloaded in the app count, imported ones do not`() {
        val dir = folder.newFolder("mbtiles")
        dir.resolve("vallee.mbtiles").writeBytes(ByteArray(3000))
        dir.resolve("importee.mbtiles").writeBytes(ByteArray(5000))
        val elsewhere = folder.newFile("ailleurs.mbtiles").apply { writeBytes(ByteArray(700)) }
        val providers = listOf(
            mbtiles("dl_1", "vallee.mbtiles"),
            mbtiles("mb_2", "importee.mbtiles"),
            mbtiles("dl_3", "mbtiles://${elsewhere.absolutePath}"),
            mbtiles("dl_4", "absente.mbtiles"),
            ProviderEntity("dl_xyz", "Pas une carte locale", "Monde", "XYZ", "https://x/{z}/{x}/{y}.png"),
        )
        assertTrue(OfflineQuota.isDownloaded(providers[0]))
        assertFalse(OfflineQuota.isDownloaded(providers[1]))
        assertFalse(OfflineQuota.isDownloaded(providers[4]))
        assertEquals(3700L, OfflineQuota.downloadedBytes(providers, dir))
    }

    @Test fun `what is left never goes below zero and a premium account has no limit`() {
        assertEquals(600_000_000L, OfflineQuota.remainingBytes(400_000_000L, premium = false))
        assertEquals(0L, OfflineQuota.remainingBytes(1_300_000_000L, premium = false))
        assertNull(OfflineQuota.remainingBytes(1_300_000_000L, premium = true))
    }

    @Test fun `a download fits when it does not go past what is left`() {
        assertTrue(OfflineQuota.fits(600_000_000L, 600_000_000L))
        assertFalse(OfflineQuota.fits(600_000_001L, 600_000_000L))
        assertTrue(OfflineQuota.fits(5_000_000_000L, null))
        assertEquals("1.0 Go", TileMath.formatSize(OfflineQuota.FREE_LIMIT_BYTES).replace(',', '.'))
    }

    @Test fun `the gauge shows past 100 MB used or when the download does not fit`() {
        // 50 Mo utilises, petite zone : rien.
        assertFalse(OfflineQuota.gaugeShown(950_000_000L, 10_000_000L))
        // 150 Mo utilises : la jauge.
        assertTrue(OfflineQuota.gaugeShown(850_000_000L, 10_000_000L))
        assertTrue(OfflineQuota.gaugeShown(850_000_000L, null))
        // Peu utilise mais la zone ne tient pas : la jauge dit pourquoi le bouton se ferme.
        assertTrue(OfflineQuota.gaugeShown(950_000_000L, 960_000_000L))
        // Pile au seuil : pas encore.
        assertFalse(OfflineQuota.gaugeShown(900_000_000L, 0L))
        // Compte premium : jamais.
        assertFalse(OfflineQuota.gaugeShown(null, 5_000_000_000L))
    }
}
