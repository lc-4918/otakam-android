package com.otakam.app.data.publication

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.data.db.AppDatabase
import com.otakam.app.data.db.LayerEntity
import com.otakam.app.data.sync.BinaryResponse
import com.otakam.app.data.sync.BinaryTransport
import com.otakam.app.data.sync.SyncLayerFiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException

/** Publier une couche contre un faux serveur, et ce que la couche en retient. */
@RunWith(RobolectricTestRunner::class)
class LayerPublisherTest {

    private val context = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    private val server = FakeServer()
    private var token: String? = "session"
    private val publisher = LayerPublisher(
        PublicationApi("https://otakam.test", "1.0.0", server), database.layers(), FakeFiles(), { token },
        Dispatchers.Unconfined,
    )
    private val draft = PublicationDraft("Boucle de la Bastille", "Belle vue", PublicationDiscipline.MOUNTAIN_BIKE, true)

    @After fun close() = database.close()

    private class Request(val method: String, val path: String, val headers: Map<String, String>, val body: String?)

    private class FakeServer : BinaryTransport {
        val requests = mutableListOf<Request>()
        var offline = false
        var refusal: Pair<Int, String>? = null
        override fun send(method: String, url: String, headers: Map<String, String>, body: ByteArray?): BinaryResponse {
            if (offline) throw IOException("hors ligne")
            requests += Request(method, url.removePrefix("https://otakam.test"), headers, body?.toString(Charsets.UTF_8))
            refusal?.let { (status, code) -> return BinaryResponse(status, emptyMap(), """{"code":"$code"}""".toByteArray()) }
            if (method == "DELETE") return BinaryResponse(204, emptyMap(), ByteArray(0))
            val id = if (method == "PUT") url.substringAfterLast('/') else "pub-1"
            return BinaryResponse(if (method == "POST") 201 else 200, emptyMap(),
                """{"id":"$id","name":"Boucle","state":"PUBLISHED","pageUrl":"https://otakam.com/traces/$id"}""".toByteArray())
        }
    }

    private class FakeFiles : SyncLayerFiles {
        override suspend fun readLayerGeoJson(layer: LayerEntity): String? = if (layer.geometryFile == "absent") null else
            """{"type":"FeatureCollection","features":[{"type":"Feature","properties":{"coordTimes":["x","y"]},
               "geometry":{"type":"LineString","coordinates":[[5.72,45.19],[5.73,45.20]]}}]}"""
        override suspend fun writeReceivedGeometry(layer: LayerEntity, geoJson: String) = layer
        override suspend fun deleteLayerFiles(geometryFile: String) = Unit
    }

    private fun layer(publicationId: String? = null, file: String = "l.geojson"): LayerEntity = runBlocking {
        val id = database.layers().insert(LayerEntity(name = "Boucle", folderId = null, geometryFile = file,
            hasLine = true, publicationId = publicationId))
        database.layers().byId(id)!!
    }

    private fun stored(layer: LayerEntity) = runBlocking { database.layers().byId(layer.id)!!.publicationId }

    @Test fun `publishing sends the lines with the session, and the layer keeps the publication id`() = runBlocking {
        val layer = layer()
        val outcome = publisher.publish(layer, draft)
        assertEquals(PublicationOutcome.Published("https://otakam.com/traces/pub-1"), outcome)
        assertEquals("pub-1", stored(layer))
        val request = server.requests.single()
        assertEquals("POST", request.method)
        assertEquals("/api/v1/publications", request.path)
        assertEquals("session", request.headers["X-Auth-Token"])
        val body = Json.parseToJsonElement(request.body!!).jsonObject
        assertEquals("MOUNTAIN_BIKE", body["discipline"]!!.jsonPrimitive.content)
        assertEquals(layer.uuid, body["sourceNodeId"]!!.jsonPrimitive.content)
        assertEquals("true", body["licenseAccepted"]!!.jsonPrimitive.content)
        assertTrue("les temps restent sur le telephone", "coordTimes" !in request.body!!)
    }

    @Test fun `a published layer is updated in place, with the same id`() = runBlocking {
        val layer = layer(publicationId = "pub-7")
        assertEquals(PublicationOutcome.Published("https://otakam.com/traces/pub-7"), publisher.publish(layer, draft))
        assertEquals("PUT", server.requests.single().method)
        assertEquals("/api/v1/publications/pub-7", server.requests.single().path)
        assertEquals("pub-7", stored(layer))
    }

    @Test fun `withdrawing deletes the publication and the layer forgets it`() = runBlocking {
        val layer = layer(publicationId = "pub-7")
        assertEquals(PublicationOutcome.Withdrawn, publisher.withdraw(layer))
        assertEquals("DELETE", server.requests.single().method)
        assertNull(stored(layer))
    }

    @Test fun `a publication gone from the site is forgotten by the layer`() = runBlocking {
        val layer = layer(publicationId = "pub-7")
        server.refusal = 404 to "publication_not_found"
        assertEquals(PublicationOutcome.Gone, publisher.publish(layer, draft))
        assertNull(stored(layer))
    }

    @Test fun `a refusal keeps its code and changes nothing`() = runBlocking {
        val layer = layer()
        server.refusal = 422 to "outside_coverage"
        assertEquals(PublicationOutcome.Refused("outside_coverage"), publisher.publish(layer, draft))
        assertNull(stored(layer))
        val published = layer(publicationId = "pub-7")
        server.refusal = 402 to "subscription_required"
        assertEquals(PublicationOutcome.Refused("subscription_required"), publisher.publish(published, draft))
        assertEquals("pub-7", stored(published))
    }

    @Test fun `offline, signed out or without a line, nothing is sent`() = runBlocking {
        server.offline = true
        assertEquals(PublicationOutcome.Offline, publisher.publish(layer(), draft))
        server.offline = false
        assertEquals(PublicationOutcome.NoLine, publisher.publish(layer(file = "absent"), draft))
        token = null
        assertEquals(PublicationOutcome.SignedOut, publisher.publish(layer(), draft))
        assertTrue(server.requests.isEmpty())
    }
}
