package com.otakam.app.basemap

import com.otakam.app.account.HttpResponse
import com.otakam.app.account.ScriptedServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.coroutines.flow.toList
import java.time.Instant

/** Un stockage en memoire. */
class MemoryBasemapAccessStore(var saved: BasemapAccessStore.Saved? = null) : BasemapAccessStore {
    override fun load() = saved
    override fun save(saved: BasemapAccessStore.Saved) { this.saved = saved }
}

/**
 * Le droit au fond Otakam cote application : l'essai lance avec l'attestation, le compte premium sans, le jeton
 * renouvele avant sa fin ou apres un refus, et la fin du droit qui retire tout.
 */
class BasemapAccessTest {

    private val now = Instant.parse("2026-12-14T10:00:00Z").toEpochMilli()
    private var clock = now
    private val server = ScriptedServer()
    private val store = MemoryBasemapAccessStore()
    private var session: String? = null
    private val attested = mutableListOf<String>()
    private var integrityToken: String? = "from-google"

    private fun access() = BasemapAccess(
        api = BasemapAccessApi("https://otakam.test", "0.53.0", server),
        store = store,
        deviceId = { "3f2a9c41d07be5a8" },
        session = { session },
        attestor = { nonce -> attested += nonce; integrityToken },
        nowMs = { clock },
        io = Dispatchers.Unconfined,
    )

    private fun iso(ms: Long) = Instant.ofEpochMilli(ms).toString()
    private val hour = 3600_000L
    private val day = 24 * hour

    private fun grant(access: String, until: Long?, trialAvailable: Boolean, token: String? = null, tokenEnd: Long? = null) =
        HttpResponse(200, emptyMap(), """{"access":"$access","until":${until?.let { "\"${iso(it)}\"" } ?: "null"},""" +
            """"trialAvailable":$trialAvailable,"token":${token?.let { "\"$it\"" } ?: "null"},""" +
            """"tokenExpiresAt":${tokenEnd?.let { "\"${iso(it)}\"" } ?: "null"}}""")

    private fun problem(status: Int, code: String) = HttpResponse(status, emptyMap(), """{"status":$status,"code":"$code"}""")

    private val challenge = HttpResponse(200, emptyMap(), """{"nonce":"defi-1"}""")

    private fun paths() = server.requests.map { it.url.substringAfter("/api/v1/basemap") }

    @Test fun `a new phone has no right and its trial is available`() = runBlocking {
        server.reply = { grant("NONE", null, trialAvailable = true) }
        val access = access()
        access.refresh()
        assertEquals(BasemapRight.NONE, access.state.value.right)
        assertTrue(access.state.value.trialAvailable)
        assertNull(access.currentToken())
        assertEquals(listOf("/status"), paths())
        // L'identifiant de l'appareil voyage dans le corps, avec la version de l'application.
        val request = server.requests.single()
        assertTrue(request.body!!.contains("3f2a9c41d07be5a8"))
        assertEquals("0.53.0", request.headers["X-Otakam-App-Version"])
    }

    @Test fun `starting the trial sends the attestation of the server challenge`() = runBlocking {
        server.reply = { request ->
            when {
                request.url.endsWith("/challenge") -> challenge
                else -> grant("TRIAL", now + 7 * day, false, token = "jeton-1", tokenEnd = now + 6 * hour)
            }
        }
        val access = access()
        assertEquals(TrialOutcome.STARTED, access.startTrial())
        assertEquals(listOf("/challenge", "/trial"), paths())
        assertEquals(listOf("defi-1"), attested)
        assertTrue(server.requests.last().body!!.contains("\"nonce\":\"defi-1\""))
        assertTrue(server.requests.last().body!!.contains("\"integrityToken\":\"from-google\""))

        assertEquals(BasemapRight.TRIAL, access.state.value.right)
        assertEquals(7, access.state.value.trialDaysLeft(clock))
        assertEquals("jeton-1", access.currentToken())
        // Garde pour le lancement suivant.
        assertEquals("jeton-1", store.saved?.token)
        assertEquals(BasemapRight.TRIAL, access().state.value.right)
    }

    @Test fun `a refused trial says why`() = runBlocking {
        val cases = mapOf(
            problem(409, "trial_used") to TrialOutcome.ALREADY_USED,
            problem(403, "device_not_genuine") to TrialOutcome.NOT_GENUINE,
            problem(503, "integrity_unavailable") to TrialOutcome.UNAVAILABLE,
            problem(500, "boom") to TrialOutcome.FAILED,
        )
        for ((answer, outcome) in cases) {
            server.reply = { request -> if (request.url.endsWith("/challenge")) challenge else answer }
            val access = access()
            assertEquals(outcome, access.startTrial())
            assertNull(access.currentToken())
        }
        assertFalse(access().state.value.trialAvailable)
        server.offline = true
        assertEquals(TrialOutcome.OFFLINE, access().startTrial())
    }

    @Test fun `a premium account gets its token without attestation`() = runBlocking {
        session = "session-1"
        server.reply = { request ->
            if (request.url.endsWith("/status")) grant("PREMIUM", null, true)
            else grant("PREMIUM", null, true, token = "jeton-p", tokenEnd = now + 6 * hour)
        }
        val access = access()
        access.refresh()
        assertEquals(listOf("/status", "/token"), paths())
        assertTrue(attested.isEmpty())
        assertEquals("session-1", server.requests.last().headers["X-Auth-Token"])
        assertEquals("jeton-p", access.currentToken())
        assertTrue(access.state.value.entitledAt(clock))
        assertNull(access.state.value.trialDaysLeft(clock))
    }

    @Test fun `the token is renewed before its end, with a fresh attestation during the trial`() = runBlocking {
        store.saved = BasemapAccessStore.Saved(BasemapRight.TRIAL, now + 3 * day, false, "jeton-1", now + 2 * hour)
        server.reply = { request ->
            if (request.url.endsWith("/challenge")) challenge
            else grant("TRIAL", now + 3 * day, false, token = "jeton-2", tokenEnd = now + 8 * hour)
        }
        val access = access()
        access.renewIfDue()
        assertTrue("encore deux heures : rien a faire", server.requests.isEmpty())

        clock = now + 2 * hour - 10 * 60_000
        access.renewIfDue()
        assertEquals(listOf("/challenge", "/token"), paths())
        assertEquals("jeton-2", access.currentToken())
    }

    @Test fun `a trial that ends closes the right even offline`() = runBlocking {
        store.saved = BasemapAccessStore.Saved(BasemapRight.TRIAL, now + hour, false, "jeton-1", now + hour)
        server.offline = true
        val access = access()
        assertEquals("jeton-1", access.currentToken())
        clock = now + hour + 1
        assertNull("le jeton ne sert plus apres la fin du droit", access.currentToken())
        access.renewIfDue()
        assertEquals(BasemapRight.NONE, access.state.value.right)
        assertNull(store.saved?.token)
    }

    @Test fun `offline, the last known right stays`() = runBlocking {
        store.saved = BasemapAccessStore.Saved(BasemapRight.PREMIUM, null, true, "jeton-p", now + 5 * hour)
        server.offline = true
        val access = access()
        access.refresh()
        assertEquals(BasemapRight.PREMIUM, access.state.value.right)
        assertEquals("jeton-p", access.currentToken())
    }

    @Test fun `a server that says no right removes the token`() = runBlocking {
        store.saved = BasemapAccessStore.Saved(BasemapRight.PREMIUM, null, false, "jeton-p", now + 5 * hour)
        server.reply = { grant("NONE", null, false) }
        val access = access()
        access.refresh()
        assertEquals(BasemapRight.NONE, access.state.value.right)
        assertNull(access.currentToken())
        assertNull(store.saved?.token)
    }

    @Test fun `a refused tile replaces the token once and asks the map to redraw`() = runBlocking {
        store.saved = BasemapAccessStore.Saved(BasemapRight.PREMIUM, null, false, "jeton-1", now + 5 * hour)
        session = "session-1"
        server.reply = { grant("PREMIUM", null, false, token = "jeton-2", tokenEnd = now + 6 * hour) }
        val access = access()
        access.replaceRefused("jeton-1")
        assertEquals("jeton-2", access.currentToken())
        assertEquals(1, access.state.value.tokenRevision)
        // Un refus arrive apres coup pour l'ancien jeton : rien ne bouge.
        access.replaceRefused("jeton-1")
        assertEquals(1, server.requests.size)
        assertEquals(1, access.state.value.tokenRevision)
    }

    @Test fun `days left count a started day`() {
        val state = BasemapAccessState(BasemapRight.TRIAL, now + 6 * day + hour, false)
        assertEquals(7, state.trialDaysLeft(now))
        assertEquals(1, state.trialDaysLeft(now + 6 * day))
        assertNull(state.trialDaysLeft(now + 7 * day))
        assertNull(BasemapAccessState(BasemapRight.PREMIUM, null, false).trialDaysLeft(now))
    }

    /** Les zones du telephone, vues du droit : ce qui est demande et ce qui est renouvele. */
    private class Zones(val ids: MutableList<String>, var locked: Boolean = false) : OfflineZoneKeys {
        val renewed = mutableListOf<Pair<Map<String, ByteArray>, Long>>()
        override fun zoneIds() = ids.toList()
        override fun hasLockedZones() = locked
        override fun renew(keys: Map<String, ByteArray>, validUntilMs: Long) {
            renewed += keys to validUntilMs
        }
    }

    @Test fun `zone keys come with each token and are renewed until the end of the right`() = runBlocking {
        val zones = Zones(mutableListOf("0f8fad5b-d9cb-469f-a165-70867728950e"))
        val key = java.util.Base64.getEncoder().encodeToString(ByteArray(32) { 1 })
        session = "session-1"
        server.reply = { request ->
            when {
                request.url.endsWith("/status") -> grant("PREMIUM", null, true)
                else -> HttpResponse(200, emptyMap(), """{"access":"PREMIUM","until":"${iso(now + 30 * day)}",""" +
                    """"trialAvailable":true,"token":"jeton-1","tokenExpiresAt":"${iso(now + 6 * hour)}",""" +
                    """"zoneKeys":{"0f8fad5b-d9cb-469f-a165-70867728950e":"$key","7c9e6679-7425-40de-944b-e07fc1f90ae7":"$key"}}""")
            }
        }
        val access = BasemapAccess(
            api = BasemapAccessApi("https://otakam.test", "0.53.0", server), store = store,
            deviceId = { "3f2a9c41d07be5a8" }, session = { session }, attestor = { integrityToken },
            offlineZones = zones, nowMs = { clock }, io = Dispatchers.Unconfined,
        )
        access.refresh()
        val tokenRequest = server.requests.last { it.url.endsWith("/token") }
        assertTrue(tokenRequest.body!!.contains(""""zoneIds":["0f8fad5b-d9cb-469f-a165-70867728950e"]"""))
        assertEquals(now + 30 * day, zones.renewed.single().second)
        assertEquals(32, zones.renewed.single().first.getValue("0f8fad5b-d9cb-469f-a165-70867728950e").size)

        // Une zone neuve : sa cle est demandee avec un jeton neuf.
        val grant = access.zoneGrant("7c9e6679-7425-40de-944b-e07fc1f90ae7")!!
        assertEquals(32, grant.key.size)
        assertEquals(now + 30 * day, grant.validUntilMs)
        assertTrue(server.requests.last().body!!.contains("7c9e6679-7425-40de-944b-e07fc1f90ae7"))
    }

    /** Le droit revenu, une zone verrouillee se rouvre au controle suivant, sans attendre la fin du jeton. */
    @Test fun `a locked zone asks for its key without waiting for the token to end`() = runBlocking {
        val zones = Zones(mutableListOf("0f8fad5b-d9cb-469f-a165-70867728950e"))
        val key = java.util.Base64.getEncoder().encodeToString(ByteArray(32) { 1 })
        session = "session-1"
        server.reply = { request ->
            when {
                request.url.endsWith("/status") -> grant("PREMIUM", null, true)
                else -> HttpResponse(200, emptyMap(), """{"access":"PREMIUM","until":null,"trialAvailable":true,""" +
                    """"token":"jeton-1","tokenExpiresAt":"${iso(clock + 6 * hour)}",""" +
                    """"zoneKeys":{"0f8fad5b-d9cb-469f-a165-70867728950e":"$key"}}""")
            }
        }
        val access = BasemapAccess(
            api = BasemapAccessApi("https://otakam.test", "0.53.0", server), store = store,
            deviceId = { "3f2a9c41d07be5a8" }, session = { session }, attestor = { integrityToken },
            offlineZones = zones, nowMs = { clock }, io = Dispatchers.Unconfined,
        )
        access.refresh()
        val tokens = { server.requests.count { it.url.endsWith("/token") } }
        assertEquals(1, tokens())

        // Jeton encore frais, rien de verrouille : rien ne part.
        clock += hour
        access.renewIfDue()
        assertEquals(1, tokens())

        // Une zone verrouillee : un jeton neuf, avec sa cle.
        zones.locked = true
        access.renewIfDue()
        assertEquals(2, tokens())
        assertEquals(2, zones.renewed.size)

        // Toujours verrouillee (le serveur n'a pas pu la rouvrir) : pas avant un quart d'heure.
        clock += 5 * 60_000
        access.renewIfDue()
        assertEquals(2, tokens())
        clock += 10 * 60_000
        access.renewIfDue()
        assertEquals(3, tokens())
    }

    /** Le cache de la carte se vide a chaque fin du droit, jamais au lancement ni quand le droit arrive. */
    @Test fun `the end of the right is seen once per end`() = runBlocking {
        val states = kotlinx.coroutines.flow.flowOf(
            BasemapAccessState(BasemapRight.NONE, null, true),
            BasemapAccessState(BasemapRight.TRIAL, now + 7 * day, false),
            BasemapAccessState(BasemapRight.PREMIUM, null, false),
            BasemapAccessState(BasemapRight.NONE, null, false),
            BasemapAccessState(BasemapRight.NONE, null, false),
            BasemapAccessState(BasemapRight.PREMIUM, null, false),
            BasemapAccessState(BasemapRight.NONE, null, false),
        )
        assertEquals(2, states.rightEnds().toList().size)
    }
}
