package com.otakam.app.basemap.offline

import androidx.test.core.app.ApplicationProvider
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.zip.GZIPOutputStream

/** Les tuiles d'une zone servies a la place du reseau ; TileJSON et polices gardes pour le hors ligne. */
@RunWith(RobolectricTestRunner::class)
class OfflineTileInterceptorTest {

    private val now = 1_000_000_000_000L
    private val directory = File(ApplicationProvider.getApplicationContext<android.app.Application>().filesDir, "it-${System.nanoTime()}")
    private val store = OfflineZoneStore(File(directory, "zones"), FakeVault { now }) { now }
    private val network = mutableListOf<String>()
    private var offline = false

    private val client = OkHttpClient.Builder()
        .addInterceptor(OfflineTileInterceptor(store, PublicFileCache(File(directory, "copies"))))
        .addInterceptor { chain ->
            if (offline) throw IOException("no network")
            network += chain.request().url.toString()
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                .body("from-network".toByteArray().toResponseBody()).build()
        }
        .build()

    private fun get(url: String): Response = client.newCall(Request.Builder().url(url).build()).execute()

    private fun gzip(bytes: ByteArray) = ByteArrayOutputStream().also { GZIPOutputStream(it).use { gz -> gz.write(bytes) } }.toByteArray()

    @Test fun `a tile of a zone comes from the phone, decompressed`() {
        val key = ByteArray(32) { 3 }
        val id = "0f8fad5b-d9cb-469f-a165-70867728950e"
        store.writer(id, key).use { it.put("openmaptiles-x", 14, 8529, 5974, gzip("vector tile".toByteArray())) }
        store.commit(OfflineZone(id, "Monaco", 7.40, 43.70, 7.45, 43.76, now, 1, 1, listOf("openmaptiles-x"), now + 1000, null), key)

        get("https://otakam.com/fond/xyz/openmaptiles-x/14/8529/5974.mvt").use { response ->
            assertEquals(200, response.code)
            assertEquals("vector tile", response.body!!.string())
        }
        assertTrue(network.isEmpty())
        // Hors de la zone : le reseau.
        get("https://otakam.com/fond/xyz/openmaptiles-x/14/1/1.mvt").close()
        assertEquals(listOf("https://otakam.com/fond/xyz/openmaptiles-x/14/1/1.mvt"), network)
    }

    @Test fun `TileJSON and fonts are kept for when the network is gone`() {
        val tileJson = "https://otakam.com/fond/xyz/openmaptiles-x.json"
        val font = "https://tiles.openfreemap.org/fonts/Noto%20Sans%20Regular/0-255.pbf"
        get(tileJson).use { assertEquals("from-network", it.body!!.string()) }
        get(font).close()
        offline = true
        get(tileJson).use { assertArrayEquals("from-network".toByteArray(), it.body!!.bytes()) }
        get(font).use { assertEquals(200, it.code) }
        // Ce qui n'a jamais ete lu reste une erreur reseau.
        try {
            get("https://otakam.com/fond/xyz/other.json").close()
            throw AssertionError("expected IOException")
        } catch (_: IOException) {
        }
    }
}
