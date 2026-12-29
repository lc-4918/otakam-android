package com.otakam.app.geocode

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.data.db.SettingsEntity
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Qui repond d'abord, de Photon ou de l'index des lieux, et ce qui part au geocodeur recherche eteinte. */
@RunWith(RobolectricTestRunner::class)
class PlaceSearchTest {

    @Test fun `sans reseau et avec un index, l'index repond d'abord`() {
        assertTrue(PlaceSearch.offlineFirst(serviceReachable = false, indexAvailable = true))
    }

    /** Sans index, rien ne remplace Photon : on l'interroge, et son echec s'affiche comme avant. */
    @Test fun `sans index, Photon reste interroge`() {
        assertFalse(PlaceSearch.offlineFirst(serviceReachable = false, indexAvailable = false))
    }

    @Test fun `avec le reseau, Photon repond d'abord`() {
        assertFalse(PlaceSearch.offlineFirst(serviceReachable = true, indexAvailable = true))
        assertFalse(PlaceSearch.offlineFirst(serviceReachable = true, indexAvailable = false))
    }

    /** Recherche de lieux eteinte : la commune d'un lieu public se demande, celle de l'utilisateur jamais. */
    @Test fun `recherche eteinte, seule la commune d'un lieu public est demandee au geocodeur`() {
        val requests = CopyOnWriteArrayList<String>()
        val server = ServerSocket(0, 5, InetAddress.getByName("127.0.0.1"))
        val body = """{"features":[{"geometry":{"coordinates":[5.2,44.7]},"properties":{"name":"Le Tunnel","city":"Saillans"}}]}"""
        thread(isDaemon = true) {
            // La fermeture du serveur, en fin de test, interrompt accept() et termine la boucle.
            runCatching {
                while (true) server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader()
                    requests += reader.readLine()
                    while (!reader.readLine().isNullOrEmpty()) Unit
                    val head = "HTTP/1.1 200 OK\r\nContent-Length: ${body.length}\r\nConnection: close\r\n\r\n"
                    socket.getOutputStream().apply { write((head + body).toByteArray()); flush() }
                }
            }
        }
        try {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val settings = SettingsEntity(
                geocodingEnabled = false, geocodingUrl = "http://127.0.0.1:${server.localPort}/api",
            )
            assertNull(runBlocking { PlaceSearch.townAt(context, settings, 5.2, 44.7) })
            assertNull(runBlocking { PlaceSearch.trackAddressAt(context, settings, 5.2, 44.7) })
            assertTrue("rien ne part pour une position", requests.isEmpty())
            assertEquals("Saillans", runBlocking { PlaceSearch.townOfPublicPlace(context, settings, 5.2, 44.7) })
            assertEquals(1, requests.size)
            val searchOn = settings.copy(geocodingEnabled = true)
            val address = runBlocking { PlaceSearch.trackAddressAt(context, searchOn, 5.2, 44.7) }
            assertEquals("Le Tunnel", address!!.first())
            assertEquals(2, requests.size)
        } finally {
            server.close()
        }
    }
}
