package com.otakam.app.data.sync

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.data.db.AppDatabase
import com.otakam.app.data.db.LayerEntity
import com.otakam.app.data.repo.LayerGeoJson
import com.otakam.app.data.repo.LibraryWrites
import com.otakam.app.domain.model.PointFeature
import com.otakam.app.domain.model.PropValue
import com.otakam.app.domain.model.RouteStep
import com.otakam.app.domain.model.TrackPoint
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.io.IOException
import java.time.Instant
import java.util.UUID

/**
 * La synchronisation des parcours contre un faux serveur : ce qui part, ce qui revient, et ce que la
 * bibliotheque en garde.
 */
@RunWith(RobolectricTestRunner::class)
class SyncEngineTest {

    @get:Rule val temporary = TemporaryFolder()

    private val context = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    private var now = 1_700_000_000_000L
    private val library = LibraryWrites(database) { now }
    private val server = FakeServer()
    private val files = FakeFiles()
    private val compressor = CountingCompressor()
    private val store = SyncStore(context.getSharedPreferences("sync-test-${UUID.randomUUID()}", 0))
    private val imagesDirectory by lazy { temporary.newFolder("images") }
    private val engine by lazy {
        SyncEngine(database, SyncApi("https://otakam.test", "1.0.0", server), store, files,
            SyncPhotos(imagesDirectory, store, compressor)) { now }
    }

    @After fun close() = database.close()

    // ---------- faux serveur, faux fichiers ----------

    private class Request(val method: String, val path: String, val body: ByteArray?)

    private inner class FakeServer : BinaryTransport {
        val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
        val requests = mutableListOf<Request>()
        var entitled = true
        var failure: Int? = null
        var offline = false
        /** Heure du serveur moins heure du telephone. */
        var skew = 0L
        val pulls = ArrayDeque<PullResponse>()
        var revision = 0L
        val geometries = mutableMapOf<String, Pair<String, Int>>()
        val photos = mutableMapOf<String, ByteArray>()
        var onPush: (WireChange) -> WireResult = { change ->
            val geometry = change.geometry
            if (geometry != null) WireResult(change.id, "OK", geometryVersion = (geometry.baseVersion ?: 0) + 1, geometryKept = true)
            else WireResult(change.id, "OK")
        }

        val pushes: List<PushRequest>
            get() = requests.filter { it.method == "POST" && it.path == "/api/v1/sync" }
                .map { json.decodeFromString(SyncApi.gunzip(it.body!!).toString(Charsets.UTF_8)) }

        private fun serverTime() = Instant.ofEpochMilli(now + skew).toString()

        private fun ok(body: String, headers: Map<String, String> = emptyMap()) =
            BinaryResponse(200, headers + ("Content-Encoding" to "gzip"), SyncApi.gzip(body.toByteArray()))

        override fun send(method: String, url: String, headers: Map<String, String>, body: ByteArray?): BinaryResponse {
            if (offline) throw IOException("offline")
            val path = url.removePrefix("https://otakam.test")
            requests += Request(method, path, body)
            failure?.let { return BinaryResponse(it, emptyMap(), """{"code":"failure"}""".toByteArray()) }
            return when {
                path == "/api/v1/sync/status" -> ok(json.encodeToString(SyncStatusResponse.serializer(),
                    SyncStatusResponse(entitled, until = "2027-03-01T00:00:00Z")))
                method == "POST" && path == "/api/v1/sync" -> {
                    val request = json.decodeFromString<PushRequest>(SyncApi.gunzip(body!!).toString(Charsets.UTF_8))
                    ok(json.encodeToString(PushResponse.serializer(), PushResponse(serverTime(), request.changes.map(onPush))))
                }
                method == "GET" && path.startsWith("/api/v1/sync?") -> {
                    val page = pulls.removeFirstOrNull() ?: PullResponse(serverTime(), revision)
                    ok(json.encodeToString(PullResponse.serializer(), page.copy(serverTime = serverTime())))
                }
                path.startsWith("/api/v1/sync/geometries/") -> {
                    val (geoJson, version) = geometries[path.substringAfterLast('/')]
                        ?: return BinaryResponse(404, emptyMap(), """{"code":"node_not_found"}""".toByteArray())
                    ok(geoJson, mapOf("X-Geometry-Version" to version.toString()))
                }
                path == "/api/v1/sync/photos/missing" -> {
                    val asked = json.decodeFromString<PhotoList>(body!!.toString(Charsets.UTF_8)).sha256
                    ok(json.encodeToString(PhotoList.serializer(), PhotoList(asked.filter { it !in photos })))
                }
                method == "PUT" && path.startsWith("/api/v1/sync/photos/") -> {
                    photos[path.substringAfterLast('/')] = body!!
                    BinaryResponse(204, emptyMap(), ByteArray(0))
                }
                method == "GET" && path.startsWith("/api/v1/sync/photos/") ->
                    photos[path.substringAfterLast('/')]?.let { BinaryResponse(200, emptyMap(), it) }
                        ?: BinaryResponse(404, emptyMap(), """{"code":"photo_not_found"}""".toByteArray())
                else -> BinaryResponse(404, emptyMap(), ByteArray(0))
            }
        }
    }

    /** Les fichiers des couches, en memoire. */
    private class FakeFiles : SyncLayerFiles {
        val contents = mutableMapOf<String, String>()
        private var written = 0

        override suspend fun readLayerGeoJson(layer: LayerEntity) = contents[layer.geometryFile]

        override suspend fun writeReceivedGeometry(layer: LayerEntity, geoJson: String): LayerEntity {
            val parsed = LayerGeoJson.parse(geoJson)
            val name = "received_${++written}.geojson"
            contents[name] = geoJson
            return layer.copy(geometryFile = name, hasLine = parsed.lines.isNotEmpty(), hasPoints = parsed.points.isNotEmpty())
        }

        override suspend fun deleteLayerFiles(geometryFile: String) {
            contents.remove(geometryFile)
        }
    }

    private class CountingCompressor : PhotoCompressor {
        var calls = 0
        override fun compress(source: File): ByteArray {
            calls++
            return "reduced ${source.name}".toByteArray()
        }
    }

    // ---------- aides ----------

    private val line = listOf(TrackPoint(2.0, 45.0, 100.0), TrackPoint(2.01, 45.01, 120.0))

    private suspend fun route(
        name: String, folderId: Long?, points: List<PointFeature> = emptyList(), localOnly: Boolean = false,
        source: String = "import", profile: String? = "mtb",
    ): LayerEntity {
        val file = "layer_${UUID.randomUUID()}.geojson"
        files.contents[file] = LayerGeoJson.write(points, listOf(line))
        val id = library.insertNewLayer(LayerEntity(name = name, folderId = folderId, source = source,
            geometryFile = file, sortKey = LibraryWrites.UNPLACED, routingProfile = profile, localOnly = localOnly,
            hasLine = true))
        return database.layers().byIdIncludingDeleted(id)!!
    }

    private suspend fun layer(id: Long) = database.layers().byIdIncludingDeleted(id)

    private fun node(
        id: String, kind: String = SyncEngine.KIND_ROUTE, name: String = "Du site", parentId: String? = null,
        revision: Long = 10, geometryVersion: Int? = 1, at: Long = now, deletedAt: Long? = null,
        profile: String? = null, discipline: String? = "HIKING", color: String? = "#1a2b3c",
    ) = WireNode(
        id = id, kind = kind, parentId = parentId, sortKey = "a0", name = name, color = color,
        description = "", link = null, discipline = discipline, profile = profile, source = "IMPORT",
        createdAt = Instant.ofEpochMilli(at).toString(), deletedAt = deletedAt?.let { Instant.ofEpochMilli(it).toString() },
        revision = revision, geometryVersion = if (kind == SyncEngine.KIND_FOLDER) null else geometryVersion,
        fieldDates = listOf("name", "position", "color", "description", "link", "discipline", "geometry")
            .associateWith { Instant.ofEpochMilli(at).toString() },
    )

    private fun page(vararg nodes: WireNode, revision: Long = 10, reset: Boolean = false) =
        PullResponse(Instant.ofEpochMilli(now).toString(), revision, more = false, resetRequired = reset, nodes = nodes.toList())

    private fun run(): SyncOutcome = runBlocking { engine.run("token", accountId = 7) }

    private fun documentOf(change: WireChange): JsonElement = change.geometry!!.document

    // ---------- le droit ----------

    @Test fun `without the subscription nothing is sent and nothing changes`() = runBlocking {
        val layer = route("Boucle", null)
        server.entitled = false
        assertEquals(SyncOutcome.NotEntitled, run())
        assertTrue(server.pushes.isEmpty())
        assertTrue(layer(layer.id)!!.pendingSync)
        assertEquals(false, store.entitlement?.first)
    }

    @Test fun `a payment refusal during the run stops it`() {
        server.failure = 402
        assertEquals(SyncOutcome.NotEntitled, run())
        assertEquals(false, store.entitlement?.first)
    }

    @Test fun `an expired session is reported`() {
        server.failure = 401
        assertEquals(SyncOutcome.Unauthorized, run())
    }

    @Test fun `an unreachable server is recorded`() {
        server.offline = true
        assertEquals(SyncOutcome.Offline, run())
        assertEquals(SyncEngine.ERROR_OFFLINE, store.lastError)
    }

    // ---------- l'envoi ----------

    @Test fun `the first push sends folders before their routes, never the local demo`() = runBlocking {
        val folder = library.createFolder("Sorties", null)
        val inFolder = route("Boucle", folder)
        val demo = library.createFolder("Demonstration", null, localOnly = true)
        route("Exemple", demo, localOnly = true)
        val movedIntoDemo = route("Rangee dans la demo", demo)
        route("Integree", null, source = LibraryWrites.BUNDLED_SOURCE)

        assertEquals(SyncOutcome.Done(), run())

        val push = server.pushes.single()
        assertTrue(push.initial)
        assertEquals(store.installationId, push.installationId)
        assertEquals(listOf(SyncEngine.KIND_FOLDER, SyncEngine.KIND_ROUTE, SyncEngine.KIND_ROUTE), push.changes.map { it.kind })
        val folderUuid = database.folders().byIdIncludingDeleted(folder)!!.uuid
        val sentRoute = push.changes.single { it.id == inFolder.uuid }
        assertEquals(folderUuid, sentRoute.position!!.parentId)
        assertEquals("mtb", sentRoute.profile!!.value)
        assertEquals("IMPORT", sentRoute.source)
        assertNull(sentRoute.geometry!!.baseVersion)
        // Rangee dans un dossier local, elle part a la racine du compte.
        assertNull(push.changes.single { it.id == movedIntoDemo.uuid }.position!!.parentId)

        val synced = layer(inFolder.id)!!
        assertFalse(synced.pendingSync)
        assertEquals(0L, synced.serverRevision)
        assertEquals(1, synced.geometryVersion)
        assertEquals(synced.geometryUpdatedAt, synced.geometrySyncedAt)
        assertFalse(database.folders().byIdIncludingDeleted(folder)!!.pendingSync)
        assertFalse(store.initialPending)
        assertNotNull(store.lastSuccessAt)
    }

    @Test fun `a rename sends the fields but not the trace again`() = runBlocking {
        val layer = route("Boucle", null)
        run()
        now += 60_000
        library.renameLayer(layer.id, "Grande boucle")
        run()
        val second = server.pushes.last().changes.single()
        assertEquals("Grande boucle", second.name!!.value)
        assertNull(second.geometry)
        assertFalse(server.pushes.last().initial)
    }

    @Test fun `a changed trace leaves from the version the server has`() = runBlocking {
        val layer = route("Boucle", null)
        run()
        now += 60_000
        val before = layer(layer.id)!!
        library.updateLayer(before, before.copy(distance = 1234.0))
        run()
        assertEquals(1, server.pushes.last().changes.single().geometry!!.baseVersion)
        assertEquals(2, layer(layer.id)!!.geometryVersion)
    }

    @Test fun `a deletion known to the server leaves as a tombstone and is then erased`() = runBlocking {
        val layer = route("Boucle", null)
        run()
        library.deleteLayerRow(layer(layer.id)!!)
        run()
        val change = server.pushes.last().changes.single()
        assertNotNull(change.deletedAt)
        assertNull(layer(layer.id))
    }

    @Test fun `an id taken by another account is replaced and sent again in the same run`() = runBlocking {
        val layer = route("Boucle", null)
        var first = true
        server.onPush = { change ->
            if (first) {
                first = false
                WireResult(change.id, "REJECTED", code = "node_exists")
            } else {
                WireResult(change.id, "OK", geometryVersion = 1, geometryKept = true)
            }
        }
        assertEquals(SyncOutcome.Done(), run())
        assertEquals(2, server.pushes.size)
        assertNotEquals(layer.uuid, server.pushes[1].changes.single().id)
        assertFalse(layer(layer.id)!!.pendingSync)
    }

    @Test fun `the daily limit keeps the route waiting and is shown`() = runBlocking {
        val layer = route("Boucle", null)
        server.onPush = { WireResult(it.id, "REJECTED", code = "too_many_routes") }
        assertEquals(SyncOutcome.Done("too_many_routes"), run())
        assertTrue(layer(layer.id)!!.pendingSync)
        assertEquals("too_many_routes", store.lastError)
    }

    @Test fun `a route deleted on the account is deleted here`() = runBlocking {
        val layer = route("Boucle", null)
        run()
        now += 1000
        library.renameLayer(layer.id, "Autre nom")
        server.onPush = { WireResult(it.id, "DELETED") }
        run()
        assertNull(layer(layer.id))
        assertFalse(files.contents.containsKey(layer.geometryFile))
    }

    // ---------- les photos ----------

    @Test fun `photos leave reduced once, named by their digest`() = runBlocking {
        val photo = File(imagesDirectory, "img_1_sommet.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val point = PointFeature("p0", 2.0, 45.0, linkedMapOf<String, PropValue>("photo" to PropValue.Image(photo.absolutePath)))
        val layer = route("Avec photo", null, points = listOf(point))
        run()
        val expected = SyncPhotos.sha256Of("reduced img_1_sommet.jpg".toByteArray())
        val document = documentOf(server.pushes.single().changes.single()).toString()
        assertTrue(document, document.contains("otakam-photo:$expected"))
        assertFalse(document.contains(photo.absolutePath))
        assertTrue(server.photos.containsKey(expected))
        assertEquals(1, compressor.calls)

        // Renvoyee avec un trace modifie : la copie reduite sert encore.
        val before = layer(layer.id)!!
        library.updateLayer(before, before.copy(distance = 1.0))
        run()
        assertEquals(1, compressor.calls)
        // Le fichier local garde son chemin.
        assertTrue(files.contents[layer.geometryFile]!!.contains(photo.absolutePath))
    }

    @Test fun `received photos are downloaded and pointed to locally`() = runBlocking {
        val bytes = "jpeg".toByteArray()
        val sha256 = SyncPhotos.sha256Of(bytes)
        server.photos[sha256] = bytes
        val point = PointFeature("p0", 2.0, 45.0, linkedMapOf<String, PropValue>("photo" to PropValue.Image("otakam-photo:$sha256")))
        val id = UUID.randomUUID().toString()
        server.geometries[id] = LayerGeoJson.write(listOf(point), listOf(line)) to 1
        server.pulls += page(node(id))
        run()
        val received = database.layers().byUuid(id)!!
        val stored = files.contents[received.geometryFile]!!
        assertTrue(stored.contains(File(imagesDirectory, "otakam_$sha256.jpg").absolutePath))
        assertTrue(File(imagesDirectory, "otakam_$sha256.jpg").isFile)
    }

    /** Le fichier part et revient tel quel, photos comprises : les etapes de l'itineraire avec lui. */
    @Test fun `the steps of a planned route survive the photo rewriting both ways`() {
        val steps = listOf(RouteStep(listOf("Depart"), 2.0, 45.0), RouteStep(listOf("Col"), 2.01, 45.01, alongM = 1361.0))
        val photos = SyncPhotos(imagesDirectory, store, CountingCompressor())
        val document = Json.parseToJsonElement(LayerGeoJson.write(emptyList(), listOf(line), steps))
        val (outgoing, _) = photos.outgoing(document)
        assertEquals(steps, LayerGeoJson.parse(outgoing.toString()).steps)
        assertEquals(steps, LayerGeoJson.parse(photos.incoming(outgoing) { null }.toString()).steps)
    }

    // ---------- la lecture ----------

    @Test fun `a route made on the site arrives with the matching profile and its folder`() = runBlocking {
        val folderId = UUID.randomUUID().toString()
        val routeId = UUID.randomUUID().toString()
        server.geometries[routeId] = LayerGeoJson.write(emptyList(), listOf(line)) to 3
        server.pulls += page(
            node(routeId, parentId = folderId, discipline = "MOUNTAIN_BIKE", revision = 12),
            node(folderId, kind = SyncEngine.KIND_FOLDER, name = "Du site", revision = 11),
        )
        assertEquals(SyncOutcome.Done(), run())

        val folder = database.folders().byUuid(folderId)!!
        val received = database.layers().byUuid(routeId)!!
        assertEquals(folder.id, received.folderId)
        assertEquals("mtb", received.routingProfile)
        assertEquals("#1A2B3C", received.color)
        assertNull(received.description)
        assertEquals(3, received.geometryVersion)
        assertEquals(12L, received.serverRevision)
        assertFalse(received.pendingSync)
        assertFalse(folder.pendingSync)
        assertTrue(received.hasLine)
        assertEquals(10L, store.cursor)
        // Rien a renvoyer : le passage suivant n'envoie rien.
        run()
        assertTrue(server.pushes.isEmpty())
    }

    @Test fun `profile none means no profile, and an app profile is kept as is`() = runBlocking {
        val noProfile = UUID.randomUUID().toString()
        val gravel = UUID.randomUUID().toString()
        listOf(noProfile, gravel).forEach { server.geometries[it] = LayerGeoJson.write(emptyList(), listOf(line)) to 1 }
        server.pulls += page(node(noProfile, profile = "none"), node(gravel, profile = "gravel", discipline = "TREKKING_BIKE"))
        run()
        assertNull(database.layers().byUuid(noProfile)!!.routingProfile)
        assertEquals("gravel", database.layers().byUuid(gravel)!!.routingProfile)
    }

    @Test fun `a newer local change wins field by field over the server`() = runBlocking {
        val layer = route("Boucle", null)
        run()
        // Une modification locale apres celle du serveur, une autre avant : chacun garde la plus recente.
        val serverAt = now + 10_000
        now += 20_000
        library.renameLayer(layer.id, "Nom du telephone")
        server.onPush = { WireResult(it.id, "REJECTED", code = "too_many_routes") }
        server.pulls += page(node(layer.uuid, name = "Nom du site", at = serverAt, color = "#000000",
            geometryVersion = 1, profile = "mtb"))
        run()
        val merged = layer(layer.id)!!
        assertEquals("Nom du telephone", merged.name)
        assertEquals("#000000", merged.color)
        assertTrue(merged.pendingSync)
    }

    @Test fun `server dates are brought back to the phone clock`() = runBlocking {
        server.skew = 3_600_000
        val id = UUID.randomUUID().toString()
        server.geometries[id] = LayerGeoJson.write(emptyList(), listOf(line)) to 1
        server.pulls += page(node(id, at = now + server.skew))
        run()
        assertEquals(now, database.layers().byUuid(id)!!.nameUpdatedAt)
    }

    @Test fun `a route deleted on the site disappears with its files`() = runBlocking {
        val layer = route("Boucle", null)
        run()
        server.pulls += page(node(layer.uuid, deletedAt = now, revision = 20), revision = 20)
        run()
        assertNull(layer(layer.id))
        assertFalse(files.contents.containsKey(layer.geometryFile))
    }

    @Test fun `a trace that lost a conflict is replaced by the account's`() = runBlocking {
        val layer = route("Boucle", null)
        run()
        now += 1000
        val before = layer(layer.id)!!
        library.updateLayer(before, before.copy(distance = 5.0))
        server.onPush = { WireResult(it.id, "OK", geometryVersion = 3, geometryKept = false) }
        val accountTrace = listOf(TrackPoint(3.0, 46.0, null), TrackPoint(3.1, 46.1, null))
        server.geometries[layer.uuid] = LayerGeoJson.write(emptyList(), listOf(accountTrace)) to 3
        run()
        val replaced = layer(layer.id)!!
        assertEquals(3, replaced.geometryVersion)
        assertTrue(files.contents[replaced.geometryFile]!!.contains("46.1"))
        assertFalse(files.contents.containsKey(layer.geometryFile))
    }

    @Test fun `a reset relists everything and forgets what the account purged`() = runBlocking {
        val kept = route("Gardee", null)
        val purged = route("Purgee", null)
        run()
        store.saveCursor(50)
        server.pulls += PullResponse(Instant.ofEpochMilli(now).toString(), 0, resetRequired = true)
        server.pulls += page(node(kept.uuid, name = "Gardee", geometryVersion = 1, profile = "mtb"), revision = 60)
        run()
        assertNotNull(layer(kept.id))
        assertNull(layer(purged.id))
        assertEquals(60L, store.cursor)
    }

    @Test fun `a folder deleted on the site sends what it held back to the root`() = runBlocking {
        val folder = library.createFolder("Sorties", null)
        val folderUuid = database.folders().byIdIncludingDeleted(folder)!!.uuid
        run()
        server.onPush = { WireResult(it.id, "REJECTED", code = "too_many_routes") }
        val layer = route("Nouvelle", folder)
        server.pulls += page(node(folderUuid, kind = SyncEngine.KIND_FOLDER, deletedAt = now, revision = 30), revision = 30)
        run()
        assertNull(database.folders().byIdIncludingDeleted(folder))
        assertNull(layer(layer.id)!!.folderId)
    }

    // ---------- le changement de compte, la deconnexion ----------

    @Test fun `another account makes the library local again before following it`() = runBlocking {
        val layer = route("Boucle", null)
        run()
        assertFalse(layer(layer.id)!!.pendingSync)
        runBlocking { engine.run("token", accountId = 8) }
        val resent = server.pushes.last().changes.single()
        assertEquals(layer.uuid, resent.id)
        assertNull(resent.geometry!!.baseVersion)
        assertTrue(server.pushes.last().initial)
    }

    @Test fun `keeping on sign out makes everything waiting again, tombstones forgotten`() = runBlocking {
        val kept = route("Gardee", null)
        val deleted = route("Supprimee", null)
        run()
        library.deleteLayerRow(layer(deleted.id)!!)
        engine.detachKeeping()
        val after = layer(kept.id)!!
        assertNull(after.serverRevision)
        assertNull(after.geometryVersion)
        assertTrue(after.pendingSync)
        assertNull(layer(deleted.id))
    }

    @Test fun `erasing on sign out keeps the local demo only`() = runBlocking {
        val folder = library.createFolder("Sorties", null)
        val erased = route("Du compte", folder)
        val demoFolder = library.createFolder("Demonstration", null, localOnly = true)
        val demo = route("Exemple", demoFolder, localOnly = true)
        run()
        engine.detachErasing()
        assertNull(layer(erased.id))
        assertNull(database.folders().byIdIncludingDeleted(folder))
        assertNotNull(layer(demo.id))
        assertNotNull(database.folders().byIdIncludingDeleted(demoFolder))
    }

    // ---------- les photos, a part ----------

    @Test fun `image paths are rewritten everywhere in a document, nothing else`() {
        val document = Json.parseToJsonElement(
            """{"type":"FeatureCollection","features":[{"type":"Feature","properties":{"a":{"__t":"image","path":"x"},""" +
                """"b":{"__t":"link","text":"t","url":"x"},"c":"x"},"geometry":{"type":"Point","coordinates":[1,2]}}]}""")
        val rewritten = SyncPhotos.mapImagePaths(document) { "y" }
        val properties = rewritten.jsonObject["features"]!!.jsonArray[0].jsonObject["properties"]!!.jsonObject
        assertEquals("y", properties["a"]!!.jsonObject["path"]!!.jsonPrimitive.content)
        assertEquals("x", properties["b"]!!.jsonObject["url"]!!.jsonPrimitive.content)
        assertEquals("x", properties["c"]!!.jsonPrimitive.content)
    }
}
