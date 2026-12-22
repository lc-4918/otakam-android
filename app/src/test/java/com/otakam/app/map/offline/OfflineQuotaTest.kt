package com.otakam.app.map.offline

import com.otakam.app.data.db.ProviderEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** La limite de 4 Go des cartes telechargees sans compte premium. */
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
        assertEquals(600_000_000L, OfflineQuota.remainingBytes(3_400_000_000L, premium = false))
        assertEquals(0L, OfflineQuota.remainingBytes(4_300_000_000L, premium = false))
        assertNull(OfflineQuota.remainingBytes(1_300_000_000L, premium = true))
    }

    @Test fun `a download fits when it does not go past what is left`() {
        assertTrue(OfflineQuota.fits(600_000_000L, 600_000_000L))
        assertFalse(OfflineQuota.fits(600_000_001L, 600_000_000L))
        assertTrue(OfflineQuota.fits(5_000_000_000L, null))
        assertEquals("4.0 Go", TileMath.formatSize(OfflineQuota.FREE_LIMIT_BYTES, java.util.Locale.FRENCH).replace(',', '.'))
    }

    @Test fun `the maximum mentions what is left only once maps are downloaded`() {
        // Rien de telecharge : "Maximum 4 Go", sans reste a dire.
        assertNull(OfflineQuota.remainingToMention(OfflineQuota.FREE_LIMIT_BYTES))
        // 3,6 Go deja telecharges : il reste 400 Mo, a dire avec la limite totale.
        assertEquals(400_000_000L, OfflineQuota.remainingToMention(400_000_000L))
        // Tout est pris : il ne reste rien.
        assertEquals(0L, OfflineQuota.remainingToMention(0L))
    }

    @Test fun `a round size is written without a zero decimal`() {
        assertEquals("4 Go", TileMath.formatSizeRound(OfflineQuota.FREE_LIMIT_BYTES, java.util.Locale.FRENCH))
        assertEquals("1 Go", TileMath.formatSizeRound(1_000_000_000L, java.util.Locale.FRENCH))
        assertEquals("400 Mo", TileMath.formatSizeRound(400_000_000L, java.util.Locale.FRENCH))
        assertEquals("1.5 Go", TileMath.formatSizeRound(1_500_000_000L, java.util.Locale.FRENCH).replace(',', '.'))
        assertEquals("12 Ko", TileMath.formatSizeRound(12_000L, java.util.Locale.FRENCH))
    }
}
