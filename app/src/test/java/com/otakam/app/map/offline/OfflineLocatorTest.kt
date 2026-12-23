package com.otakam.app.map.offline

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Le rectangle de la zone sur la vignette de localisation, dessine par-dessus une image rendue par MapLibre. */
@RunWith(RobolectricTestRunner::class)
class OfflineLocatorTest {
    private val imageWidth = (OfflineThumbnails.LOCATOR_SIZE_DP * OfflineThumbnails.LOCATOR_PIXEL_RATIO).toInt()

    @Test fun `the area is centred on the image`() {
        val rect = OfflineThumbnails.locatorRect(Bbox(west = 5.0, south = 44.0, east = 8.0, north = 47.0), imageWidth)
        assertEquals(imageWidth / 2f, rect.centerX(), 0.5f)
        assertEquals(imageWidth / 2f, rect.centerY(), 0.5f)
        // Trois degres sur 360, sur un monde de 512 * 2^5 pixels logiques, a deux pixels par pixel logique.
        assertEquals(3f / 360f * 512 * 32 * 2, rect.width(), 0.5f)
        assertTrue(rect.height() > rect.width())
    }

    @Test fun `a tiny area stays visible`() {
        val rect = OfflineThumbnails.locatorRect(Bbox(west = 6.0, south = 45.0, east = 6.001, north = 45.001), imageWidth)
        assertEquals(14f, rect.width(), 0.01f)
        assertEquals(14f, rect.height(), 0.01f)
    }

    /** CARTO demande une cle depuis septembre 2026 : la vignette ne doit plus l'appeler. */
    @Test fun `the locator map comes from OpenFreeMap`() {
        assertEquals("https://tiles.openfreemap.org/styles/positron", OfflineThumbnails.LOCATOR_STYLE_URL)
    }
}
