package com.otakam.app.routing

import com.otakam.app.domain.model.RoutingPrefs
import com.otakam.app.domain.model.RoutingProfile
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import java.util.UUID
import kotlin.concurrent.thread

/**
 * "Aucun itineraire" seulement quand le moteur a refuse le trajet ; tout le reste parle du reseau (retour de
 * Luc du 21/12/2026, en zone de mauvaise couverture).
 */
class RouteOutcomeTest {

    @Test fun `only a 4xx answer of the engine is a refusal`() {
        assertTrue(RouteOutcome.isRefusal(400))
        assertTrue(RouteOutcome.isRefusal(404))
        assertFalse("rien n'a abouti", RouteOutcome.isRefusal(0))
        assertFalse("delai", RouteOutcome.isRefusal(408))
        assertFalse("trop de demandes", RouteOutcome.isRefusal(429))
        assertFalse("panne du service", RouteOutcome.isRefusal(500))
        assertFalse("passerelle", RouteOutcome.isRefusal(504))
        assertFalse("portail Wi-Fi en 200", RouteOutcome.isRefusal(200))
    }

    @Test fun `without internet, a refusal from online is said as a network problem`() {
        assertEquals(RouteOutcome.Unreachable,
            RouteOutcome.settle(RouteOutcome.NoRoute, internet = false, localAnsweredNoRoute = false))
        assertEquals(RouteOutcome.NoRoute,
            RouteOutcome.settle(RouteOutcome.NoRoute, internet = true, localAnsweredNoRoute = false))
    }

    @Test fun `the phone that answered with all its data wins over the missing network`() {
        assertEquals(RouteOutcome.NoRoute,
            RouteOutcome.settle(RouteOutcome.Unreachable, internet = false, localAnsweredNoRoute = true))
        assertEquals(RouteOutcome.NoRoute,
            RouteOutcome.settle(RouteOutcome.NoRoute, internet = false, localAnsweredNoRoute = true))
        assertEquals(RouteOutcome.Unreachable,
            RouteOutcome.settle(RouteOutcome.Unreachable, internet = false, localAnsweredNoRoute = false))
    }

    /* ---------- BRouter en ligne, face a un faux service ---------- */

    private var server: ServerSocket? = null

    @After fun stop() { server?.close() }

    /**
     * Un faux BRouter sur une socket (le serveur HTTP du JDK n'est pas sur le chemin des tests Android) : le
     * depot du profil reussit, le calcul rend [status] et [body].
     */
    private fun brouterAnswering(status: Int, body: String): String {
        val socket = ServerSocket(0, 50, InetAddress.getLoopbackAddress())
        server = socket
        thread(isDaemon = true) {
            while (!socket.isClosed) {
                val client = runCatching { socket.accept() }.getOrNull() ?: break
                client.use { connection ->
                    val input = connection.getInputStream()
                    val headerLines = mutableListOf<String>()
                    val line = StringBuilder()
                    while (true) {
                        val byte = input.read()
                        if (byte < 0) break
                        if (byte == '\n'.code) {
                            val text = line.toString().trimEnd('\r')
                            line.clear()
                            if (text.isEmpty()) break
                            headerLines += text
                        } else line.append(byte.toChar())
                    }
                    val length = headerLines.firstOrNull { it.startsWith("Content-Length:", ignoreCase = true) }
                        ?.substringAfter(':')?.trim()?.toIntOrNull() ?: 0
                    repeat(length) { input.read() }
                    val isDeposit = headerLines.firstOrNull().orEmpty().startsWith("POST")
                    val (code, answer) = if (isDeposit) 200 to """{"profileid":"custom_${UUID.randomUUID()}"}"""
                        else status to body
                    val bytes = answer.toByteArray()
                    val output = connection.getOutputStream()
                    output.write(("HTTP/1.1 $code Test\r\nContent-Length: ${bytes.size}\r\n" +
                        "Content-Type: text/plain\r\nConnection: close\r\n\r\n").toByteArray())
                    output.write(bytes)
                    output.flush()
                }
            }
        }
        return "http://127.0.0.1:${socket.localPort}/brouter"
    }

    private fun route(base: String): RouteOutcome = runBlocking {
        // Un texte de profil neuf a chaque fois : le depot n'est pas repris du cache d'un autre test.
        Brouter.route(base, listOf(44.0 to 2.0, 44.01 to 2.01), RoutingProfile.entries.first(),
            RoutingPrefs.Balanced, "---context:global\n# ${UUID.randomUUID()}\n")
    }

    @Test fun `brouter refusing the route says no route`() {
        assertEquals(RouteOutcome.NoRoute, route(brouterAnswering(400, "target island detected")))
    }

    @Test fun `a gateway error says the network, not no route`() {
        assertEquals(RouteOutcome.Unreachable, route(brouterAnswering(504, "Gateway Timeout")))
    }

    @Test fun `a captive portal page says the network, not no route`() {
        assertEquals(RouteOutcome.Unreachable, route(brouterAnswering(200, "<html>Connectez-vous au Wi-Fi</html>")))
    }
}
