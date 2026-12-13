package com.tunturo.app.data.repo

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.tunturo.app.data.db.AppDatabase
import com.tunturo.app.data.db.FolderEntity
import com.tunturo.app.data.db.LayerEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Les ecritures de la bibliotheque : dates par champ, marque d'envoi, cles d'ordre, suppressions. */
@RunWith(RobolectricTestRunner::class)
class LibraryWritesTest {
    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(), AppDatabase::class.java,
    ).allowMainThreadQueries().build()

    private var now = 1_000L
    private val writes = LibraryWrites(database) { now }

    @After fun closeDatabase() = database.close()

    private suspend fun newLayer(name: String, folderId: Long?, source: String = "import", localOnly: Boolean = false): Long =
        writes.insertNewLayer(LayerEntity(name = name, folderId = folderId, geometryFile = "$name.geojson", source = source, localOnly = localOnly))

    private suspend fun layer(id: Long) = database.layers().byIdIncludingDeleted(id)!!
    private suspend fun folder(id: Long) = database.folders().byIdIncludingDeleted(id)!!

    /** Les enfants de [parentId] dans l'ordre de l'arbre, par nom. */
    private suspend fun order(parentId: Long?): List<String> = writes.orderedChildren(parentId).map {
        if (it is FolderEntity) it.name else (it as LayerEntity).name
    }

    @Test fun `new elements go to the end of their parent with every date set`() = runTest {
        val folderId = writes.createFolder("Rando", null)
        now = 2_000L
        val layerId = newLayer("Trace", null)
        assertEquals(listOf("Rando", "Trace"), order(null))
        val stored = layer(layerId)
        assertEquals(2_000L, stored.createdAt)
        assertEquals(
            List(9) { 2_000L },
            listOf(stored.updatedAt, stored.nameUpdatedAt, stored.positionUpdatedAt, stored.colorUpdatedAt,
                stored.descriptionUpdatedAt, stored.linkUpdatedAt, stored.disciplineUpdatedAt, stored.geometryUpdatedAt,
                stored.createdAt),
        )
        assertTrue(stored.pendingSync)
        assertTrue(folder(folderId).pendingSync)
        assertEquals(1_000L, folder(folderId).createdAt)
    }

    @Test fun `local and bundled elements are never marked to send`() = runTest {
        val folderId = writes.createFolder("Demo", null, localOnly = true)
        val localLayer = newLayer("Exemple", folderId, localOnly = true)
        val bundledLayer = newLayer("Integree", null, source = LibraryWrites.BUNDLED_SOURCE)
        writes.renameFolder(folderId, "Demonstration")
        writes.renameLayer(localLayer, "Exemple 2")
        writes.setLayerColor(bundledLayer, "#000000")
        assertFalse(folder(folderId).pendingSync)
        assertTrue(folder(folderId).localOnly)
        assertFalse(layer(localLayer).pendingSync)
        assertFalse(layer(bundledLayer).pendingSync)
    }

    @Test fun `a rename dates only the name`() = runTest {
        val layerId = newLayer("Avant", null)
        database.layers().update(layer(layerId).copy(pendingSync = false))
        now = 5_000L
        writes.renameLayer(layerId, "Apres")
        val stored = layer(layerId)
        assertEquals("Apres", stored.name)
        assertEquals(5_000L, stored.nameUpdatedAt)
        assertEquals(5_000L, stored.updatedAt)
        assertEquals(1_000L, stored.colorUpdatedAt)
        assertEquals(1_000L, stored.positionUpdatedAt)
        assertTrue(stored.pendingSync)
    }

    @Test fun `local only fields change nothing for the sync`() = runTest {
        val layerId = newLayer("Trace", null)
        database.layers().update(layer(layerId).copy(pendingSync = false))
        now = 5_000L
        database.layers().setVisible(layerId, false)
        database.layers().setSlopeColored(layerId, true)
        val stored = layer(layerId)
        assertEquals(1_000L, stored.updatedAt)
        assertFalse(stored.pendingSync)
    }

    @Test fun `stampChanges dates exactly the fields that changed`() {
        val before = LayerEntity(name = "A", folderId = null, geometryFile = "a.geojson", createdAt = 1L, pendingSync = false)
        val after = before.copy(color = "#ff0000", distance = 12.0, visible = false)
        val stamped = LibraryWrites.stampChanges(before, after, now = 9L)
        assertEquals(9L, stamped.colorUpdatedAt)
        assertEquals(9L, stamped.geometryUpdatedAt)
        assertEquals(9L, stamped.updatedAt)
        assertEquals(1L, stamped.nameUpdatedAt)
        assertEquals(1L, stamped.positionUpdatedAt)
        assertTrue(stamped.pendingSync)
        // Seul un champ local change : rien n'est date.
        val onlyLocal = LibraryWrites.stampChanges(before, before.copy(visible = false), now = 9L)
        assertEquals(1L, onlyLocal.updatedAt)
        assertFalse(onlyLocal.pendingSync)
    }

    @Test fun `placing an element changes only its own key`() = runTest {
        val first = newLayer("Un", null)
        val second = newLayer("Deux", null)
        val third = newLayer("Trois", null)
        val keysBefore = listOf(first, second).associateWith { layer(it).sortKey }
        now = 7_000L
        writes.placeAt("layer", third, null, 0)
        assertEquals(listOf("Trois", "Un", "Deux"), order(null))
        listOf(first, second).forEach { assertEquals(keysBefore[it], layer(it).sortKey) }
        assertEquals(7_000L, layer(third).positionUpdatedAt)
        assertEquals(1_000L, layer(first).positionUpdatedAt)
        writes.placeAt("layer", third, null, 1)
        assertEquals(listOf("Un", "Trois", "Deux"), order(null))
    }

    @Test fun `placing into a folder puts the element there at the given rank`() = runTest {
        val folderId = writes.createFolder("Dossier", null)
        newLayer("Dedans", folderId)
        val moved = newLayer("Dehors", null)
        writes.placeAt("layer", moved, folderId, 0)
        assertEquals(listOf("Dehors", "Dedans"), order(folderId))
        assertEquals(listOf("Dossier"), order(null))
    }

    @Test fun `siblings sharing a key are renumbered once before placing`() = runTest {
        val first = newLayer("Un", null)
        val second = newLayer("Deux", null)
        val third = newLayer("Trois", null)
        database.layers().update(layer(second).copy(sortKey = layer(first).sortKey))
        writes.placeAt("layer", third, null, 1)
        assertEquals(listOf("Un", "Trois", "Deux"), order(null))
        val keys = writes.orderedChildren(null).map { LibraryWrites.sortKeyOf(it) }
        assertEquals(keys.distinct(), keys)
    }

    @Test fun `rows without a key do not break placing`() = runTest {
        val unplacedFolder = database.folders().insert(FolderEntity(name = "Sans cle"))
        val unplacedLayer = database.layers().insert(LayerEntity(name = "Sans cle aussi", folderId = null, geometryFile = "x.geojson"))
        val placed = newLayer("Rangee", null)
        assertTrue(com.tunturo.app.data.sync.FractionalKey.isValid(layer(placed).sortKey))
        writes.placeAt("layer", placed, null, 0)
        assertEquals(listOf("Rangee", "Sans cle", "Sans cle aussi"), order(null))
        assertTrue(writes.orderedChildren(null).all { com.tunturo.app.data.sync.FractionalKey.isValid(LibraryWrites.sortKeyOf(it)) })
        writes.moveLayerToEnd(unplacedLayer, unplacedFolder)
        assertEquals(unplacedFolder, layer(unplacedLayer).folderId)
    }

    @Test fun `dissolving a folder puts its content in its place and in its order`() = runTest {
        newLayer("Avant", null)
        val folderId = writes.createFolder("Mes parcours", null)
        newLayer("Apres", null)
        newLayer("Matin", folderId)
        val sub = writes.createFolder("Sous", folderId)
        newLayer("Profond", sub)
        newLayer("Soir", folderId)
        writes.dissolveFolder(folder(folderId))
        assertEquals(listOf("Avant", "Matin", "Sous", "Soir", "Apres"), order(null))
        assertEquals(listOf("Profond"), order(sub))
        assertNull(database.folders().byIdIncludingDeleted(folderId))
    }

    @Test fun `deleting an element the server does not know erases it`() = runTest {
        val layerId = newLayer("Trace", null)
        val folderId = writes.createFolder("Dossier", null)
        writes.deleteLayerRow(layer(layerId))
        writes.deleteFolderRow(folder(folderId))
        assertNull(database.layers().byIdIncludingDeleted(layerId))
        assertNull(database.folders().byIdIncludingDeleted(folderId))
    }

    @Test fun `deleting an element the server knows leaves a tombstone that reads ignore`() = runTest {
        val layerId = newLayer("Trace", null)
        val folderId = writes.createFolder("Dossier", null)
        database.layers().update(layer(layerId).copy(serverRevision = 3, pendingSync = false))
        database.folders().erase(folderId)
        val knownFolder = database.folders().insert(FolderEntity(name = "Connu", sortKey = "a5", serverRevision = 4, pendingSync = false))
        now = 8_000L
        writes.deleteLayerRow(layer(layerId))
        writes.deleteFolderRow(folder(knownFolder))
        assertEquals(8_000L, layer(layerId).deletedAt)
        assertTrue(layer(layerId).pendingSync)
        assertEquals(8_000L, folder(knownFolder).deletedAt)
        assertTrue(database.layers().all().first().isEmpty())
        assertTrue(database.folders().all().first().isEmpty())
        assertNull(database.layers().byId(layerId))
        assertTrue(writes.orderedChildren(null).isEmpty())
    }

    @Test fun `restoring a snapshot brings a tombstone back under the same uuid`() = runTest {
        val layerId = newLayer("Trace", null)
        database.layers().update(layer(layerId).copy(serverRevision = 3, pendingSync = false))
        val snapshot = layer(layerId)
        now = 8_000L
        writes.deleteLayerRow(snapshot)
        now = 9_000L
        writes.restoreLayer(snapshot)
        val restored = layer(layerId)
        assertNull(restored.deletedAt)
        assertEquals(snapshot.uuid, restored.uuid)
        assertEquals(3L, restored.serverRevision)
        assertEquals(9_000L, restored.updatedAt)
        assertTrue(restored.pendingSync)
        assertNotNull(database.layers().byId(layerId))
    }

    @Test fun `restoring a snapshot of an erased layer brings it back as new`() = runTest {
        val layerId = newLayer("Trace", null)
        val snapshot = layer(layerId)
        writes.deleteLayerRow(snapshot)
        now = 9_000L
        writes.restoreLayer(snapshot)
        val restored = layer(layerId)
        assertEquals(snapshot.uuid, restored.uuid)
        assertEquals(snapshot.sortKey, restored.sortKey)
        assertEquals(9_000L, restored.nameUpdatedAt)
        assertTrue(restored.pendingSync)
    }

    @Test fun `sent tombstones are purged after ninety days, unsent ones are kept`() = runTest {
        val sent = newLayer("Envoyee", null)
        val unsent = newLayer("A envoyer", null)
        database.layers().update(layer(sent).copy(serverRevision = 1, deletedAt = 1_000L, pendingSync = false))
        database.layers().update(layer(unsent).copy(serverRevision = 1, deletedAt = 1_000L, pendingSync = true))
        now = 1_000L + LibraryWrites.TOMBSTONE_RETENTION_MILLIS + 1
        writes.purgeSentTombstones()
        assertNull(database.layers().byIdIncludingDeleted(sent))
        assertNotNull(database.layers().byIdIncludingDeleted(unsent))
    }
}
