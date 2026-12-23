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
import org.junit.Test
import java.io.IOException

/** La carte Communaute : la trace touchee, sa copie dans la bibliotheque et la fiche. */
class CommunityTracksTest {

    private fun feature(properties: String) =
        """{"type":"Feature","properties":$properties,"geometry":{"type":"LineString","coordinates":[[5.72,45.19],[5.73,45.20]]}}"""

    @Test fun `la trace touchee se lit dans son objet de la carte`() {
        val track = CommunityTracks.track(feature("""{"id":"a1","uid":"u1","name":"Boucle de la Bastille",
            "discipline":"MOUNTAIN_BIKE","country":"france","lengthMeters":12400.0,"author":"alice"}"""))!!
        assertEquals("a1", track.id)
        assertEquals("Boucle de la Bastille", track.name)
        assertEquals(PublicationDiscipline.MOUNTAIN_BIKE, track.discipline)
        assertEquals(12400, track.lengthMeters)
        assertEquals("alice", track.author)
        assertNull(CommunityTracks.track(feature("""{"id":"b2","discipline":"SKI"}"""))!!.discipline)
        assertNull(CommunityTracks.track(feature("""{"name":"Sans identifiant"}""")))
        assertNull(CommunityTracks.track("pas du json"))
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

    private class Request(val method: String, val path: String, val headers: Map<String, String>, val body: String?)

    private class FakeServer(val respond: (Request) -> BinaryResponse) : BinaryTransport {
        val requests = mutableListOf<Request>()
        override fun send(method: String, url: String, headers: Map<String, String>, body: ByteArray?): BinaryResponse {
            val request = Request(method, url.removePrefix("https://otakam.test"), headers, body?.toString(Charsets.UTF_8))
            requests += request
            return respond(request)
        }
    }

    @Test fun `la fiche se demande sans compte`() = runBlocking {
        val server = FakeServer { BinaryResponse(200, emptyMap(), detailJson.toByteArray()) }
        val api = PublicationApi("https://otakam.test", "1.0.0", server)
        val outcome = CommunityTrackService(api) { null }.detail("a1")
        assertEquals(640, (outcome as CommunityOutcome.Done).value.publication.ascentMeters)
        assertEquals(listOf("/api/v1/publications/a1"), server.requests.map { it.path })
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
        val track = CommunityTrack("a1", "Boucle", null, "france", 12400, "alice")
        assertEquals(CommunityOutcome.SignedOut, CommunityTrackService(api) { null }.report(track, "PRIVACY", ""))
        assertTrue(server.requests.isEmpty())
        val service = CommunityTrackService(api) { "session" }
        assertEquals(CommunityOutcome.Done(Unit), service.report(track, "PRIVACY", "  ma maison  "))
        val sent = server.requests.single()
        assertEquals("POST", sent.method)
        assertEquals("/api/v1/publications/a1/reports", sent.path)
        assertEquals("session", sent.headers["X-Auth-Token"])
        assertEquals("ma maison", Json.parseToJsonElement(sent.body!!).jsonObject.getValue("comment").jsonPrimitive.content)
        assertEquals(CommunityOutcome.Refused("already_reported"), service.report(track, "WRONG", ""))
    }

    /** Un serveur d'avant l'identifiant des auteurs n'en donne pas : la trace se lit quand meme. */
    @Test fun `the author identifier is read, and may be missing`() {
        fun trackWith(properties: String) = CommunityTracks.track("""{"properties":{"id":"a1","author":"alice"$properties}}""")!!
        assertEquals("id-a", trackWith(""","authorId":"id-a"""").authorId)
        assertEquals("", trackWith("").authorId)
    }
}
