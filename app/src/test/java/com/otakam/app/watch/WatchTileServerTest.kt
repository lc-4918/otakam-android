package com.otakam.app.watch

import com.otakam.app.watch.WatchTiles.WatchTile
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URL

/** Le serveur sur une vraie socket de bouclage, interroge comme le ferait Garmin Connect Mobile. */
class WatchTileServerTest {

    private val pixels = byteArrayOf(9, 8, 7, 6)
    private lateinit var server: WatchTileServer

    @Before fun startServer() {
        val routes = WatchRoutes("Essai", 15.0, listOf(WatchTile(1, 2)), { pixels })
        server = WatchTileServer(routes, port = 0).also { it.start() }
    }

    @After fun stopServer() = server.close()

    private fun get(path: String, port: Int = server.localPort): HttpURLConnection =
        URL("http://127.0.0.1:$port$path").openConnection() as HttpURLConnection

    @Test fun `manifest is served as json`() {
        val connection = get("/watch/manifest")
        assertEquals(200, connection.responseCode)
        assertEquals("application/json", connection.contentType)
        val body = connection.inputStream.use { it.readBytes() }.toString(Charsets.UTF_8)
        assertEquals("""{"version":3,"name":"Essai","zoom":15.0,"tilePixels":128,"palette":[${WatchTilePixels.PALETTE.joinToString(",")}],"tileCount":1,"pointCount":0,"turnCount":0}""", body)
    }

    @Test fun `tile pixels arrive intact`() {
        val connection = get("/watch/tile/15/1/2")
        assertEquals(200, connection.responseCode)
        assertEquals("application/json", connection.contentType)
        val body = connection.inputStream.use { it.readBytes() }.toString(Charsets.UTF_8)
        assertEquals("""{"x":1,"y":2,"pixels":"CQgHBg=="}""", body)
    }

    @Test fun `several requests in a row are answered`() {
        repeat(3) { assertEquals(200, get("/watch/manifest").responseCode) }
        assertEquals(404, get("/watch/tile/15/5/5").responseCode)
        assertEquals(200, get("/watch/manifest").responseCode)
    }

    /**
     * Le processeur est charge expres : le fil du serveur tarde alors a sortir de accept(), et le port reste un
     * instant en ecoute apres la fermeture. Sans charge, le defaut ne se voyait qu'une fois sur mille environ.
     */
    @Test fun `a closed server never answers even when the processor is busy`() {
        val keepBusy = java.util.concurrent.atomic.AtomicBoolean(true)
        val busyThreads = List(Runtime.getRuntime().availableProcessors() * 2) {
            kotlin.concurrent.thread(isDaemon = true) { while (keepBusy.get()) Unit }
        }
        try {
            var answersAfterClose = 0
            repeat(40) {
                val routes = WatchRoutes("Essai", 15.0, listOf(WatchTile(1, 2)), { pixels })
                val closingServer = WatchTileServer(routes, port = 0)
                closingServer.start()
                val port = closingServer.localPort
                assertEquals(200, get("/watch/manifest", port).responseCode)
                closingServer.close()
                if (runCatching { get("/watch/manifest", port).responseCode }.isSuccess) answersAfterClose++
            }
            assertEquals(0, answersAfterClose)
        } finally {
            keepBusy.set(false)
            busyThreads.forEach { it.join() }
        }
    }
}
