package com.otakam.app.elevation

import android.graphics.Bitmap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream

/**
 * Les altitudes lues dans les tuiles de relief. Une faute de geometrie y est muette : elle rend des altitudes voisines,
 * donc un profil plausible et faux.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TerrainTilesTest {
    private val size = TerrainTiles.TILE_SIZE

    private fun heights(metersAt: (column: Int, row: Int) -> Float) =
        TerrainTiles.Heights(FloatArray(size * size) { metersAt(it % size, it / size) })

    @Test fun `a pixel decodes to its terrarium altitude`() {
        assertEquals(0f, TerrainTiles.metersOf(0xFF800000.toInt()), 0f)
        assertEquals(4808.5f, TerrainTiles.metersOf(0xFF92C880.toInt()), 0f)
        assertEquals(-7f, TerrainTiles.metersOf(0xFF7FF900.toInt()), 0f)
    }

    /** Le sommet du mont Blanc, au zoom 12 : numero de tuile verifie sur le vrai service le 2026-12-23. */
    @Test fun `a point falls in the tile the service numbers from the north west`() {
        val summit = LonLat(6.8652, 45.8326)
        assertEquals(TerrainTiles.Tile(12, 2126, 1459), TerrainTiles.tileOf(summit, 12))
        assertEquals("https://s3.amazonaws.com/elevation-tiles-prod/terrarium/12/2126/1459.png",
            TerrainTiles.url(TerrainTiles.DEFAULT_URL, TerrainTiles.tileOf(summit, 12)))
    }

    /** L'adresse de l'ancien service, restee dans des reglages, ne doit pas etre interrogee. */
    @Test fun `a template without tile tokens falls back to the default service`() {
        val tile = TerrainTiles.Tile(3, 4, 2)
        assertTrue(TerrainTiles.url("https://portal.opentopography.org/API", tile).endsWith("/terrarium/3/4/2.png"))
        assertEquals("https://tiles.example.org/3/4/2.png", TerrainTiles.url("https://tiles.example.org/{z}/{x}/{y}.png", tile))
    }

    @Test fun `an altitude is interpolated between pixel centres`() {
        val slope = heights { column, row -> column * 10f + row * 100f }
        assertEquals(0.0, slope.sample(0.5, 0.5), 1e-6)
        assertEquals(5.0, slope.sample(1.0, 0.5), 1e-6)
        assertEquals(50.0, slope.sample(0.5, 1.0), 1e-6)
        // Au bord, le pixel du bord sert de voisin.
        assertEquals(0.0, slope.sample(0.0, 0.0), 1e-6)
        assertEquals(255 * 110.0, slope.sample(256.0, 256.0), 1e-6)
    }

    @Test fun `the bottom of the sea counts as sea level, a polder keeps its altitude`() {
        assertEquals(0.0, heights { _, _ -> -240f }.sample(10.0, 10.0), 0.0)
        assertEquals(-7.0, heights { _, _ -> -7f }.sample(10.0, 10.0), 0.0)
    }

    @Test fun `neighbouring points share one tile and a long track widens the zoom`() {
        val near = listOf(LonLat(8.0, 46.5), LonLat(8.001, 46.501))
        assertEquals(mapOf(TerrainTiles.tileOf(near[0], 12) to listOf(0, 1)), TerrainTiles.plan(near))
        val long = (0..200).map { LonLat(8.0 + it * 0.05, 46.5) }
        val plan = TerrainTiles.plan(long)!!
        assertEquals(setOf(11), plan.keys.map { it.zoom }.toSet())
        assertEquals(long.indices.toSet(), plan.values.flatten().toSet())
        assertNull(TerrainTiles.plan((0..600).map { LonLat(8.0 + it * 0.05, 46.5) }))
    }

    @Test fun `a received image gives its altitudes, anything else gives none`() {
        fun png(side: Int) = ByteArrayOutputStream().also { output ->
            Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFF92C880.toInt()) }
                .compress(Bitmap.CompressFormat.PNG, 100, output)
        }.toByteArray()
        assertEquals(4808.5, TerrainTiles.decode(png(size))!!.sample(100.0, 100.0), 1e-3)
        assertNull(TerrainTiles.decode(png(64)))
        assertNull(TerrainTiles.decode("<html>403</html>".toByteArray()))
    }
}
