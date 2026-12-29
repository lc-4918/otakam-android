package com.otakam.app.basemap.offline

import androidx.test.core.app.ApplicationProvider
import com.otakam.app.basemap.ZoneGrant
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException

/** Le telechargement d'une zone du fond, contre un serveur simule. */
@RunWith(RobolectricTestRunner::class)
class OfflineZoneDownloaderTest {

    private val now = 1_000_000_000_000L
    private val store = OfflineZoneStore(
        File(ApplicationProvider.getApplicationContext<android.app.Application>().filesDir, "dl-${System.nanoTime()}"),
        FakeVault { now },
    ) { now }
    private val requested = mutableListOf<String>()
    private val bodies = mutableListOf<JSONObject>()
    private val prefetched = mutableListOf<String>()
    private var token: String? = "jeton-1"
    private var zoneStatus = 200
    private var cutAfterFirstArchive = false

    private fun stream(archive: String, vararg tiles: Triple<Int, Int, Int>): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).run {
            write("OTKZ".toByteArray()); writeByte(1)
            val header = """{"archive":"$archive","extension":"mvt","compression":"gzip","minZoom":0,"maxZoom":14}""".toByteArray()
            writeInt(header.size); write(header)
            tiles.forEach { (z, x, y) -> writeByte(z); writeInt(x); writeInt(y); writeInt(1); writeByte(z) }
            writeByte(0xFF)
        }
        return bytes.toByteArray()
    }

    private val http = ZoneHttp { url, headers, body, read ->
        requested += url
        bodies += JSONObject(body)
        val archives = bodies.last().getJSONArray("archives")
        assertEquals("Bearer jeton-1", headers["Authorization"])
        when {
            url.contains("/estimate") -> {
                read("""{"tiles":3,"bytes":3,"maxBytes":2147483648}""".byteInputStream()); 200
            }
            archives.getString(0) == "courbes" && cutAfterFirstArchive -> throw IOException("cut")
            archives.getString(0) == "openmaptiles" -> {
                if (zoneStatus == 200) read(stream("openmaptiles", Triple(14, 8529, 5974), Triple(2, 2, 1)).inputStream())
                zoneStatus
            }
            else -> { read(stream("courbes", Triple(14, 8529, 5974)).inputStream()); 200 }
        }
    }

    private fun downloader() = OfflineZoneDownloader(
        serverUrl = "https://otakam.test", token = { token },
        zoneGrant = { ZoneGrant(ByteArray(32) { 7 }, now + 1000) },
        store = store, prefetch = { prefetched += it }, http = http, nowMs = { now },
    )

    @Test fun `a corridor sends the track and its width with every request`() = runBlocking {
        val corridor = ZoneCorridor(listOf(7.4100049 to 43.72, 7.42 to 43.73), 2_000.0)
        val estimate = (downloader().estimate(plan.archives, bbox, corridor) as ZoneResult.Done).value
        downloader().download("Monaco", plan, bbox, estimate, corridor) {}
        assertEquals(3, bodies.size)
        bodies.forEach {
            assertEquals(2_000.0, it.getDouble("radiusMeters"), 0.0)
            assertEquals("[[7.41,43.72],[7.42,43.73]]", it.getJSONArray("track").toString())
        }
    }

    @Test fun `the chosen zoom levels go with every request, all of them by default`() = runBlocking {
        val estimate = (downloader().estimate(plan.archives, bbox, zoomLevels = 8..12) as ZoneResult.Done).value
        downloader().download("Monaco", plan, bbox, estimate, zoomLevels = 8..12) {}
        assertEquals(3, bodies.size)
        bodies.forEach { assertEquals(8..12, it.getInt("minZoom")..it.getInt("maxZoom")) }
        downloader().estimate(plan.archives, bbox)
        assertEquals(0..14, bodies.last().getInt("minZoom")..bodies.last().getInt("maxZoom"))
    }

    @Test fun `a long recording is thinned to what the server accepts and keeps its ends`() {
        val recording = List(40_000) { index -> 5.0 + index * 1e-4 to 44.0 + if (index % 2 == 0) 0.0 else 0.002 }
        val sent = ZoneCorridor(recording, 1_000.0).simplifiedPoints()
        assertTrue("${sent.size} points", sent.size <= ZoneCorridor.MAX_POINTS)
        assertEquals(recording.first(), sent.first())
        assertEquals(recording.last(), sent.last())
    }

    private val plan = OtakamOfflinePlan(listOf("openmaptiles", "courbes"), listOf("https://otakam.test/fond/xyz/openmaptiles.json"))
    private val bbox = ZoneBbox(7.40, 43.70, 7.45, 43.76)

    @Test fun `estimates, downloads every archive, keeps the prefetched files, then shows the zone`() = runBlocking {
        val estimate = (downloader().estimate(plan.archives, bbox) as ZoneResult.Done).value
        assertEquals(3, estimate.tiles)
        assertEquals("https://otakam.test/api/v1/basemap/offline/estimate", requested.single())
        assertEquals("""["openmaptiles","courbes"]""", bodies.single().getJSONArray("archives").toString())
        assertEquals(7.40, bodies.single().getDouble("west"), 0.0)
        assertTrue("un rectangle ne porte pas de trace", !bodies.single().has("track"))

        val progress = mutableListOf<Long>()
        val zone = (downloader().download("Monaco", plan, bbox, estimate) { progress += it } as ZoneResult.Done).value
        assertEquals(listOf(1L, 2L, 3L), progress)
        assertEquals(3, zone.tiles)
        assertEquals(listOf("openmaptiles", "courbes"), zone.archives)
        assertEquals(now + 1000, zone.validUntilMs)
        assertEquals(listOf("https://otakam.test/fond/xyz/openmaptiles.json"), prefetched)
        assertArrayEquals(byteArrayOf(14), store.tile("courbes", 14, 8529, 5974))
        assertArrayEquals(byteArrayOf(2), store.tile("openmaptiles", 2, 2, 1))
    }

    @Test fun `a cut download leaves nothing behind`() = runBlocking {
        cutAfterFirstArchive = true
        val result = downloader().download("Monaco", plan, bbox, ZoneEstimate(3, 3, 10)) {}
        assertEquals(ZoneResult.Failed(ZoneFailure.OFFLINE), result)
        assertTrue(store.zones.value.isEmpty())
    }

    @Test fun `without a right or over the ceiling, nothing starts`() = runBlocking {
        assertEquals(ZoneResult.Failed(ZoneFailure.TOO_LARGE), downloader().download("Monaco", plan, bbox, ZoneEstimate(3, 11, 10)) {})
        token = null
        assertEquals(ZoneResult.Failed(ZoneFailure.NOT_ENTITLED), downloader().estimate(plan.archives, bbox))
        token = "jeton-1"
        zoneStatus = 401
        assertEquals(ZoneResult.Failed(ZoneFailure.NOT_ENTITLED), downloader().download("Monaco", plan, bbox, ZoneEstimate(3, 3, 10)) {})
        assertTrue(store.zones.value.isEmpty())
    }

    @Test fun `the plan comes from the published style`() {
        val style = JSONObject("""{"version":8,"sources":{
            "openmaptiles":{"type":"vector","url":"pmtiles://https://otakam.com/fond/tiles/openmaptiles-france-border-20261213.pmtiles"},
            "terrain-otakam":{"type":"raster-dem","url":"pmtiles://https://otakam.com/fond/tiles/terrain-europe-20261213.pmtiles"},
            "other":{"type":"raster","tiles":["https://example.org/{z}/{x}/{y}.png"]}},
            "layers":[
              {"id":"a","type":"symbol","layout":{"text-font":["Noto Sans Regular"]}},
              {"id":"b","type":"symbol","layout":{"text-font":["step",["zoom"],["literal",["Noto Sans Bold"]],12,["literal",["Noto Sans Italic"]]]}}]}""")
        val plan = OtakamOfflinePlan.of(style)
        assertEquals(listOf("openmaptiles-france-border-20261213", "terrain-europe-20261213"), plan.archives)
        assertTrue("https://otakam.com/fond/xyz/openmaptiles-france-border-20261213.json" in plan.prefetch)
        assertTrue("https://tiles.openfreemap.org/fonts/Noto%20Sans%20Regular/0-255.pbf" in plan.prefetch)
        assertEquals(1 + 6, plan.prefetch.size)
    }
}
