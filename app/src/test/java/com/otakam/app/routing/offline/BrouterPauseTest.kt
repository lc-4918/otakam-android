package com.otakam.app.routing.offline

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.nio.file.Files
import kotlin.concurrent.thread

/** Android qui interrompt les telechargements (six heures par jour), et l'utilisateur qui les arrete. */
class BrouterPauseTest {

    private val dir: File = Files.createTempDirectory("pause").toFile()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    /** Envoie un gros fichier au compte-gouttes : le transfert reste en cours jusqu'a son arret. */
    private val slowServer = ServerSocket(0, 50, InetAddress.getLoopbackAddress())
    private val url = "http://127.0.0.1:${slowServer.localPort}/"
    private val pyrenees = BrouterZones.byId("pyrenees")!!

    @Before fun serve() {
        thread(isDaemon = true) {
            while (!slowServer.isClosed) {
                val socket = runCatching { slowServer.accept() }.getOrNull() ?: break
                thread(isDaemon = true) {
                    runCatching {
                        socket.use {
                            val output = it.getOutputStream()
                            output.write("HTTP/1.1 200 OK\r\nContent-Length: 1000000\r\n\r\n".toByteArray())
                            while (!slowServer.isClosed) {
                                output.write(1)
                                output.flush()
                                Thread.sleep(10)
                            }
                        }
                    }
                }
            }
        }
    }

    @After fun cleanUp() {
        slowServer.close()
        scope.cancel()
        dir.deleteRecursively()
    }

    private fun downloads() = BrouterDownloads(BrouterSegments(dir, url, url), scope)

    private fun BrouterDownloads.awaitIdle() = runBlocking {
        withTimeout(30_000) { state.first { it.pending.isEmpty() && it.current == null } }
    }

    private fun BrouterDownloads.awaitTransfer() = runBlocking {
        withTimeout(30_000) { state.first { it.current != null } }
    }

    @Test fun `une zone en pause n'est ni un echec ni un oubli, elle reprend`() {
        val downloads = downloads()
        downloads.downloadZone(pyrenees)
        downloads.awaitTransfer()
        downloads.pauseAll()
        val paused = downloads.awaitIdle()
        assertTrue(paused.zoneFailed.isEmpty())
        assertTrue(paused.finished.isEmpty())
        assertTrue(downloads.hasPausedZones())
        assertTrue("au lancement suivant aussi", downloads().hasPendingOnDisk())
        downloads.resumePending()
        assertEquals(setOf("pyrenees"), downloads.state.value.pending.keys)
        assertFalse(downloads.hasPausedZones())
    }

    @Test fun `une zone arretee par l'utilisateur ne reprend pas`() {
        val downloads = downloads()
        downloads.downloadZone(pyrenees)
        downloads.awaitTransfer()
        downloads.cancelAllZones()
        val stopped = downloads.awaitIdle()
        assertTrue(stopped.zoneFailed.isEmpty())
        assertFalse(downloads.hasPausedZones())
        runBlocking { withTimeout(10_000) { while (downloads.hasPendingOnDisk()) kotlinx.coroutines.delay(20) } }
    }
}
