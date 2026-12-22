package com.otakam.app.data.publication

import com.otakam.app.data.sync.BinaryResponse
import com.otakam.app.data.sync.BinaryTransport
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

/** Le calque Communaute : la liste du serveur, sa copie dans la bibliotheque, son cache et la fiche. */
class CommunityTracksTest {

    @get:Rule val folder = TemporaryFolder()

    private val list = """{"type":"FeatureCollection","features":[
        {"type":"Feature","properties":{"id":"a1","uid":"u1","name":"Boucle de la Bastille","discipline":"MOUNTAIN_BIKE",
         "country":"france","lengthMeters":12400,"author":"alice"},
         "geometry":{"type":"LineString","coordinates":[[5.72,45.19],[5.73,45.20]]}},
        {"type":"Feature","properties":{"id":"b2","name":"Sans discipline connue","discipline":"SKI","author":"bob"},
         "geometry":{"type":"LineString","coordinates":[[5.7,45.1],[5.8,45.2]]}},
        {"type":"Feature","properties":{"name":"Sans identifiant"},
         "geometry":{"type":"LineString","coordinates":[[5.7,45.1],[5.8,45.2]]}}]}"""

    @Test fun `la liste du serveur donne les traces par identifiant`() {
        val tracks = CommunityTracks.parse(list)
        assertEquals(setOf("a1", "b2"), tracks.keys)
        val first = tracks.getValue("a1")
        assertEquals("Boucle de la Bastille", first.name)
        assertEquals(PublicationDiscipline.MOUNTAIN_BIKE, first.discipline)
        assertEquals(12400, first.lengthMeters)
        assertEquals("alice", first.author)
        assertNull(tracks.getValue("b2").discipline)
        assertTrue(CommunityTracks.parse("pas du json").isEmpty())
    }

    @Test fun `chaque discipline du site a sa discipline dans la bibliotheque`() {
        assertEquals("foot", CommunityTracks.routingProfileOf(PublicationDiscipline.HIKING))
        assertEquals("mtb", CommunityTracks.routingProfileOf(PublicationDiscipline.MOUNTAIN_BIKE))
        assertEquals("hybrid", CommunityTracks.routingProfileOf(PublicationDiscipline.TREKKING_BIKE))
        assertNull(CommunityTracks.routingProfileOf(null))
    }

    private val detailJson = """{"publication":{"id":"a1","name":"Boucle de la Bastille","description":"Belle vue",
        "author":"alice","lengthMeters":12400,"ascentMeters":640,"pageUrl":"https://otakam.com/traces/a1"},
        "geometry":{"type":"FeatureCollection","features":[
          {"type":"Feature","properties":{"coordTimes":["t1","t2"]},"geometry":{"type":"LineString","coordinates":[[5.72,45.19,210],[5.73,45.20,250]]}},
          {"type":"Feature","properties":{},"geometry":{"type":"LineString","coordinates":[[5.74,45.21],[5.75,45.22]]}},
          {"type":"Feature","properties":{"name":"Col"},"geometry":{"type":"Point","coordinates":[5.73,45.2]}}]}}"""

    private fun detail() = Json { ignoreUnknownKeys = true }.decodeFromString(CommunityTrackDetail.serializer(), detailJson)

    @Test fun `la copie dans la bibliotheque cite l auteur et la licence et garde lignes et points`() {
        val document = CommunityTracks.libraryDocument(detail(), "Publiee par alice, CC BY-SA 4.0.")
        assertNotNull(document)
        val features = Json.parseToJsonElement(document!!).jsonObject.getValue("features").jsonArray
        assertEquals(3, features.size)
        val first = features[0].jsonObject.getValue("properties").jsonObject
        assertEquals("Boucle de la Bastille", first.getValue("name").jsonPrimitive.content)
        assertEquals("Belle vue\n\nPubliee par alice, CC BY-SA 4.0.", first.getValue("description").jsonPrimitive.content)
        assertEquals("https://otakam.com/traces/a1", first.getValue("link").jsonPrimitive.content)
        assertFalse(first.containsKey("coordTimes"))
        // Le nom ne se pose qu'une fois, le point garde le sien.
        assertFalse(features[1].jsonObject.getValue("properties").jsonObject.containsKey("name"))
        assertEquals("Col", features[2].jsonObject.getValue("properties").jsonObject.getValue("name").jsonPrimitive.content)
    }

    @Test fun `la copie lue a l import porte le nom, la description et le lien`() {
        val document = CommunityTracks.libraryDocument(detail(), "CC BY-SA 4.0")!!
        val parsed = com.otakam.app.data.imp.LayerImporter.parse(document.toByteArray(), "communaute.geojson")
        assertEquals("Boucle de la Bastille", parsed.name)
        assertEquals("Belle vue\n\nCC BY-SA 4.0", parsed.description)
        assertEquals("https://otakam.com/traces/a1", parsed.link)
        assertEquals(2, parsed.lines.size)
        assertEquals(1, parsed.points.size)
    }

    @Test fun `une trace sans ligne ne donne pas de copie`() {
        val pointsOnly = detail().copy(geometry = Json.parseToJsonElement(
            """{"type":"FeatureCollection","features":[{"type":"Feature","properties":{},"geometry":{"type":"Point","coordinates":[5.7,45.2]}}]}"""))
        assertNull(CommunityTracks.libraryDocument(pointsOnly, "CC BY-SA 4.0"))
    }

    @Test fun `la liste gardee sert tant qu elle a moins de dix minutes`() = runBlocking {
        var now = 1_000_000L
        var fetches = 0
        val store = CommunityTrackStore({ fetches++; list }, folder.root.resolve("community/tracks.geojson")) { now }
        assertNull(store.cached())
        assertEquals(setOf("a1", "b2"), store.refresh()!!.tracks.keys)
        assertEquals(1, fetches)
        now += CommunityTrackStore.MAX_AGE_MS - 1
        assertTrue(store.refresh()!!.fromCache)
        assertEquals(1, fetches)
        now += 2
        assertFalse(store.refresh()!!.fromCache)
        assertEquals(2, fetches)
        assertFalse(store.refresh(force = false)!!.tracks.isEmpty())
    }

    @Test fun `sans reseau la liste gardee reste, et rien sans liste gardee`() = runBlocking {
        val file = folder.root.resolve("community/tracks.geojson")
        val offline = CommunityTrackStore({ throw IOException("hors ligne") }, file)
        assertNull(offline.refresh())
        CommunityTrackStore({ list }, file).refresh()
        val snapshot = CommunityTrackStore({ throw IOException("hors ligne") }, file, now = { Long.MAX_VALUE }).refresh()
        assertTrue(snapshot!!.fromCache)
        assertEquals(2, snapshot.tracks.size)
        // Une reponse illisible ne remplace pas la liste gardee.
        val garbled = CommunityTrackStore({ "<html>erreur</html>" }, file, now = { Long.MAX_VALUE }).refresh()
        assertEquals(2, garbled!!.tracks.size)
    }

    private class Request(val method: String, val path: String, val headers: Map<String, String>, val body: String?)

    private class FakeServer(val respond: (Request) -> BinaryResponse) : BinaryTransport {
        val requests = mutableListOf<Request>()
        override fun send(method: String, url: String, headers: Map<String, String>, body: ByteArray?): BinaryResponse {
            val request = Request(method, url.removePrefix("https://otakam.test"), headers, body?.toString(Charsets.UTF_8))
            requests += request
            return respond(request)
        }
    }

    @Test fun `la liste et la fiche se demandent sans compte`() = runBlocking {
        val server = FakeServer { request ->
            BinaryResponse(200, emptyMap(), (if (request.path.endsWith("/community")) list else detailJson).toByteArray())
        }
        val api = PublicationApi("https://otakam.test", "1.0.0", server)
        assertEquals(list, api.community())
        val outcome = CommunityTrackService(api) { null }.detail("a1")
        assertEquals(640, (outcome as CommunityOutcome.Done).value.publication.ascentMeters)
        assertEquals(listOf("/api/v1/publications/community", "/api/v1/publications/a1"), server.requests.map { it.path })
        assertTrue(server.requests.none { it.headers.containsKey("X-Auth-Token") })
    }

    @Test fun `la fiche d une trace retiree ou hors ligne`() = runBlocking {
        val gone = CommunityTrackService(PublicationApi("https://otakam.test", "1.0.0", FakeServer {
            BinaryResponse(404, emptyMap(), """{"code":"publication_not_found"}""".toByteArray())
        })) { null }
        assertEquals(CommunityOutcome.Gone, gone.detail("a1"))
        val offline = CommunityTrackService(PublicationApi("https://otakam.test", "1.0.0", { _, _, _, _ ->
            throw IOException("hors ligne")
        })) { null }
        assertEquals(CommunityOutcome.Offline, offline.detail("a1"))
    }

    @Test fun `le signalement part avec la session, et pas sans`() = runBlocking {
        val server = FakeServer { request ->
            if (request.body!!.contains("PRIVACY")) BinaryResponse(204, emptyMap(), ByteArray(0))
            else BinaryResponse(409, emptyMap(), """{"code":"already_reported"}""".toByteArray())
        }
        val api = PublicationApi("https://otakam.test", "1.0.0", server)
        assertEquals(CommunityOutcome.SignedOut, CommunityTrackService(api) { null }.report("a1", "PRIVACY", ""))
        assertTrue(server.requests.isEmpty())
        val service = CommunityTrackService(api) { "session" }
        assertEquals(CommunityOutcome.Done(Unit), service.report("a1", "PRIVACY", "  ma maison  "))
        val sent = server.requests.single()
        assertEquals("POST", sent.method)
        assertEquals("/api/v1/publications/a1/reports", sent.path)
        assertEquals("session", sent.headers["X-Auth-Token"])
        assertEquals("ma maison", Json.parseToJsonElement(sent.body!!).jsonObject.getValue("comment").jsonPrimitive.content)
        assertEquals(CommunityOutcome.Refused("already_reported"), service.report("a1", "WRONG", ""))
    }
}
