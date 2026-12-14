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
import java.time.Instant

/** Un stockage en memoire. */
class MemoryBasemapAccessStore(var saved: BasemapAccessStore.Saved? = null) : BasemapAccessStore {
    override fun load() = saved
    override fun save(saved: BasemapAccessStore.Saved) { this.saved = saved }
}

/**
 * Le droit au fond Otakam cote application : gratuit pour tout telephone, le compte premium reconnu, le jeton
 * renouvele avant sa fin ou apres un refus, et la fin d'un compte premium qui ramene au fond gratuit.
 */
class BasemapAccessTest {

    private val now = Instant.parse("2026-12-14T10:00:00Z").toEpochMilli()
    private var clock = now
    private val server = ScriptedServer()
    private val store = MemoryBasemapAccessStore()
    private var session: String? = null

    private fun access(zones: OfflineZoneKeys? = null) = BasemapAccess(
        api = BasemapAccessApi("https://otakam.test", "0.53.0", server),
        store = store,
        deviceId = { "3f2a9c41d07be5a8" },
        session = { session },
        offlineZones = zones,
        nowMs = { clock },
        io = Dispatchers.Unconfined,
    )

    private fun iso(ms: Long) = Instant.ofEpochMilli(ms).toString()
    private val hour = 3600_000L
    private val day = 24 * hour

    private fun grant(access: String, until: Long?, token: String? = null, tokenEnd: Long? = null) =
        HttpResponse(200, emptyMap(), """{"access":"$access","until":${until?.let { "\"${iso(it)}\"" } ?: "null"},""" +
            """"trialAvailable":false,"token":${token?.let { "\"$it\"" } ?: "null"},""" +
            """"tokenExpiresAt":${tokenEnd?.let { "\"${iso(it)}\"" } ?: "null"}}""")

    private fun paths() = server.requests.map { it.url.substringAfter("/api/v1/basemap") }

    @Test fun `a new phone has the free basemap at once and gets its token without attestation`() = runBlocking {
        server.reply = { request ->
            if (request.url.endsWith("/status")) grant("FREE", null)
            else grant("FREE", null, token = "jeton-1", tokenEnd = now + 6 * hour)
        }
        val access = access()
        // Avant toute reponse : le fond s'affiche deja.
        assertTrue(access.state.value.entitledAt(clock))
        assertFalse(access.state.value.premiumAt(clock))

        access.refresh()
        assertEquals(listOf("/status", "/token"), paths())
        assertEquals(BasemapRight.FREE, access.state.value.right)
        assertEquals("jeton-1", access.currentToken())
        // Le premier jeton redessine la carte, dont les tuiles avaient ete lues sans lui.
        assertEquals(1, access.state.value.tokenRevision)
        // L'identifiant de l'appareil voyage dans le corps, avec la version de l'application ; ni defi ni attestation.
        val tokenRequest = server.requests.last()
        assertTrue(tokenRequest.body!!.contains("3f2a9c41d07be5a8"))
        assertFalse(tokenRequest.body!!.contains("nonce"))
        assertEquals("0.53.0", tokenRequest.headers["X-Otakam-App-Version"])
        // Garde pour le lancement suivant.
        assertEquals("jeton-1", store.saved?.token)
        assertEquals(BasemapRight.FREE, access().state.value.right)
    }

    @Test fun `a premium account is recognised with its session`() = runBlocking {
        session = "session-1"
        server.reply = { request ->
            if (request.url.endsWith("/status")) grant("PREMIUM", null)
            else grant("PREMIUM", null, token = "jeton-p", tokenEnd = now + 6 * hour)
        }
        val access = access()
        access.refresh()
        assertEquals("session-1", server.requests.last().headers["X-Auth-Token"])
        assertEquals("jeton-p", access.currentToken())
        assertTrue(access.state.value.premiumAt(clock))
    }

    @Test fun `the token is renewed before its end`() = runBlocking {
        store.saved = BasemapAccessStore.Saved(BasemapRight.FREE, null, "jeton-1", now + 2 * hour)
        server.reply = { grant("FREE", null, token = "jeton-2", tokenEnd = now + 8 * hour) }
        val access = access()
        access.renewIfDue()
        assertTrue("encore deux heures : rien a faire", server.requests.isEmpty())

        clock = now + 2 * hour - 10 * 60_000
        access.renewIfDue()
        assertEquals(listOf("/token"), paths())
        assertEquals("jeton-2", access.currentToken())
    }

    @Test fun `a premium account that ends goes back to the free basemap even offline`() = runBlocking {
        store.saved = BasemapAccessStore.Saved(BasemapRight.PREMIUM, now + hour, "jeton-1", now + hour)
        server.offline = true
        val access = access()
        assertTrue(access.state.value.premiumAt(clock))
        clock = now + hour + 1
        access.renewIfDue()
        assertEquals(BasemapRight.FREE, access.state.value.right)
        assertTrue(access.state.value.entitledAt(clock))
        assertFalse(access.state.value.premiumAt(clock))
        assertEquals(BasemapRight.FREE, store.saved?.right)
    }

    @Test fun `offline, the last known right stays`() = runBlocking {
        store.saved = BasemapAccessStore.Saved(BasemapRight.PREMIUM, null, "jeton-p", now + 5 * hour)
        server.offline = true
        val access = access()
        access.refresh()
        assertEquals(BasemapRight.PREMIUM, access.state.value.right)
        assertEquals("jeton-p", access.currentToken())
    }

    @Test fun `a server that says no right removes the token`() = runBlocking {
        store.saved = BasemapAccessStore.Saved(BasemapRight.FREE, null, "jeton-1", now + 5 * hour)
        server.reply = { grant("NONE", null) }
        val access = access()
        access.refresh()
        assertEquals(BasemapRight.NONE, access.state.value.right)
        assertNull(access.currentToken())
        assertNull(store.saved?.token)
    }

    @Test fun `a refused tile replaces the token once and asks the map to redraw`() = runBlocking {
        store.saved = BasemapAccessStore.Saved(BasemapRight.FREE, null, "jeton-1", now + 5 * hour)
        server.reply = { grant("FREE", null, token = "jeton-2", tokenEnd = now + 6 * hour) }
        val access = access()
        access.replaceRefused("jeton-1")
        assertEquals("jeton-2", access.currentToken())
        assertEquals(1, access.state.value.tokenRevision)
        // Un refus arrive apres coup pour l'ancien jeton : rien ne bouge.
        access.replaceRefused("jeton-1")
        assertEquals(1, server.requests.size)
        assertEquals(1, access.state.value.tokenRevision)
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

    @Test fun `zone keys come with each token and are valid for a month, whatever the end of the premium account`() = runBlocking {
        val zones = Zones(mutableListOf("0f8fad5b-d9cb-469f-a165-70867728950e"))
        val key = java.util.Base64.getEncoder().encodeToString(ByteArray(32) { 1 })
        session = "session-1"
        server.reply = { request ->
            when {
                request.url.endsWith("/status") -> grant("PREMIUM", now + 3 * day)
                else -> HttpResponse(200, emptyMap(), """{"access":"PREMIUM","until":"${iso(now + 3 * day)}",""" +
                    """"token":"jeton-1","tokenExpiresAt":"${iso(now + 6 * hour)}",""" +
                    """"zoneKeys":{"0f8fad5b-d9cb-469f-a165-70867728950e":"$key","7c9e6679-7425-40de-944b-e07fc1f90ae7":"$key"}}""")
            }
        }
        val access = access(zones)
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

    /** Une zone verrouillee (cle echue, horloge reculee) se rouvre au controle suivant, sans attendre la fin du jeton. */
    @Test fun `a locked zone asks for its key without waiting for the token to end`() = runBlocking {
        val zones = Zones(mutableListOf("0f8fad5b-d9cb-469f-a165-70867728950e"))
        val key = java.util.Base64.getEncoder().encodeToString(ByteArray(32) { 1 })
        session = "session-1"
        server.reply = { request ->
            when {
                request.url.endsWith("/status") -> grant("FREE", null)
                else -> HttpResponse(200, emptyMap(), """{"access":"FREE","until":null,""" +
                    """"token":"jeton-1","tokenExpiresAt":"${iso(clock + 6 * hour)}",""" +
                    """"zoneKeys":{"0f8fad5b-d9cb-469f-a165-70867728950e":"$key"}}""")
            }
        }
        val access = access(zones)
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

    /**
     * Les fins du droit, signalees au moment du passage. Le scope d'essai n'avance jamais : start n'y fait
     * qu'enregistrer l'appel, et les demandes au serveur se font ici a la main.
     */
    private fun BasemapAccess.countingEnds(): () -> Int {
        var ends = 0
        start(kotlinx.coroutines.test.TestScope(), kotlinx.coroutines.flow.emptyFlow()) { ends++ }
        return { ends }
    }

    /** Le cache de la carte se vide a chaque fin du droit : un refus du serveur, signale une fois. */
    @Test fun `a refusal from the server ends the right once`() = runBlocking {
        store.saved = BasemapAccessStore.Saved(BasemapRight.FREE, null, null, null)
        server.reply = { request ->
            if (request.url.endsWith("/status")) grant("FREE", null)
            else HttpResponse(401, emptyMap(), """{"code":"basemap_not_entitled"}""")
        }
        val access = access()
        val ends = access.countingEnds()
        access.refresh()
        assertEquals(BasemapRight.NONE, access.state.value.right)
        assertEquals(1, ends())
        // Deja sans droit : un serveur qui le redit n'annonce pas une nouvelle fin.
        server.reply = { grant("NONE", null) }
        access.refresh()
        assertEquals(1, ends())
    }

    /** Le statut qui dit "aucun droit" est aussi une fin. */
    @Test fun `a status without right ends the right`() = runBlocking {
        store.saved = BasemapAccessStore.Saved(BasemapRight.PREMIUM, null, "jeton-1", now + 5 * hour)
        server.reply = { grant("NONE", null) }
        val access = access()
        val ends = access.countingEnds()
        access.refresh()
        assertEquals(1, ends())
    }

    /** L'etat lu au lancement n'est pas une fin, ni le retour d'un compte premium au fond gratuit. */
    @Test fun `neither the saved state nor the end of a premium account is an end of the right`() = runBlocking {
        store.saved = BasemapAccessStore.Saved(BasemapRight.NONE, null, null, null)
        server.reply = { grant("NONE", null) }
        val withoutRight = access()
        val noEnds = withoutRight.countingEnds()
        withoutRight.refresh()
        assertEquals(0, noEnds())

        store.saved = BasemapAccessStore.Saved(BasemapRight.PREMIUM, now + hour, "jeton-1", now + hour)
        server.offline = true
        val premium = access()
        val premiumEnds = premium.countingEnds()
        clock = now + hour + 1
        premium.renewIfDue()
        assertEquals(BasemapRight.FREE, premium.state.value.right)
        assertEquals(0, premiumEnds())
    }
}
