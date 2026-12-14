package com.otakam.app.basemap.offline

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException

/** Les zones hors ligne du fond : chiffrees, lisibles jusqu'a la fin du droit, verrouillees ensuite sans etre perdues. */
@RunWith(RobolectricTestRunner::class)
class OfflineZoneStoreTest {

    private var now = 1_000_000_000_000L
    private val day = 24L * 3600 * 1000
    private val vault = FakeVault { now }
    private lateinit var directory: File
    private val key = ByteArray(32) { it.toByte() }
    private val zoneId = "0f8fad5b-d9cb-469f-a165-70867728950e"

    private fun store() = OfflineZoneStore(directory, vault) { now }

    @Before fun setUp() {
        directory = File(ApplicationProvider.getApplicationContext<android.app.Application>().filesDir, "zones-${System.nanoTime()}")
    }

    /** Une zone autour de Monaco, avec une tuile au niveau 14 et une au niveau 2. */
    private fun download(store: OfflineZoneStore, validUntil: Long = now + 7 * day) {
        store.writer(zoneId, key).use { writer ->
            writer.put("openmaptiles", 14, 8529, 5974, byteArrayOf(1, 2, 3))
            writer.put("openmaptiles", 2, 2, 1, byteArrayOf(9))
        }
        store.commit(zone(validUntil), key)
        assertEquals(listOf("$zoneId.db"), directory.list()!!.filter { it.startsWith(zoneId) })
    }

    private fun zone(validUntil: Long) = OfflineZone(
        zoneId, "Monaco", 7.40, 43.70, 7.45, 43.76, now, 4, 2, listOf("openmaptiles"), validUntil, null,
    )

    @Test fun `a zone reads back its tiles, and never keeps them in clear`() {
        val store = store()
        download(store)
        assertArrayEquals(byteArrayOf(1, 2, 3), store.tile("openmaptiles", 14, 8529, 5974))
        assertArrayEquals(byteArrayOf(9), store.tile("openmaptiles", 2, 2, 1))
        assertNull(store.tile("openmaptiles", 14, 8530, 5974))   // hors de la zone
        assertNull(store.tile("contours", 14, 8529, 5974))       // archive non emportee
        // Ni la cle ni les tuiles en clair sur le disque.
        val registry = File(directory, "zones.json").readText()
        assertFalse(registry.contains(java.util.Base64.getEncoder().encodeToString(key)))
        val database = File(directory, "$zoneId.db").readBytes()
        assertFalse(String(database, Charsets.ISO_8859_1).contains(String(byteArrayOf(1, 2, 3), Charsets.ISO_8859_1)))
    }

    @Test fun `the registry survives a restart`() {
        download(store())
        val again = store()
        assertEquals(listOf(zoneId), again.zoneIds())
        assertArrayEquals(byteArrayOf(1, 2, 3), again.tile("openmaptiles", 14, 8529, 5974))
    }

    @Test fun `at the end of the right the zone locks, stays, and opens again with a new key`() {
        val store = store()
        download(store, validUntil = now + day)
        now += day + 1
        assertNull(store.tile("openmaptiles", 14, 8529, 5974))
        assertFalse(store.isReadable(store.zones.value.single()))
        assertEquals(1, store.zones.value.size)   // gardee, verrouillee

        // Le droit revient : le serveur redonne la cle.
        store.renewKeys(mapOf(zoneId to key), now + 30 * day)
        assertArrayEquals(byteArrayOf(1, 2, 3), store.tile("openmaptiles", 14, 8529, 5974))
        assertEquals(now + 30 * day, store.zones.value.single().validUntilMs)
    }

    @Test fun `a clock moved back does not reopen a locked zone`() {
        val store = store()
        download(store, validUntil = now + day)
        now += 2 * day
        assertNull(store.tile("openmaptiles", 14, 8529, 5974))
        now -= 2 * day   // l'horloge du telephone reculee avant la fin du droit
        assertNull(store.tile("openmaptiles", 14, 8529, 5974))
        // Un petit decalage ordinaire, lui, ne gene pas.
        val fresh = OfflineZoneStore(File(directory.path + "-b"), FakeVault { now }) { now }
        fresh.writer(zoneId, key).use { it.put("openmaptiles", 14, 8529, 5974, byteArrayOf(7)) }
        fresh.commit(zone(now + 7 * day), key)
        assertArrayEquals(byteArrayOf(7), fresh.tile("openmaptiles", 14, 8529, 5974))
        now -= 3600 * 1000
        assertArrayEquals(byteArrayOf(7), fresh.tile("openmaptiles", 14, 8529, 5974))
    }

    @Test fun `a deleted zone leaves nothing`() {
        val store = store()
        download(store)
        store.delete(zoneId)
        assertTrue(store.zones.value.isEmpty())
        // Plus que le registre et le dernier instant vu : ni la zone, ni un journal laisse par SQLite.
        assertEquals(emptyList<String>(), directory.list()!!.filter { it.startsWith(zoneId) })
        assertNull(store.tile("openmaptiles", 14, 8529, 5974))
    }

    @Test fun `an interrupted download leaves nothing`() {
        val store = store()
        store.writer(zoneId, key).use { it.put("openmaptiles", 14, 8529, 5974, byteArrayOf(1)) }
        store.discard(zoneId)
        assertTrue(store.zones.value.isEmpty())
        assertTrue(directory.listFiles().orEmpty().none { it.name.startsWith(zoneId) })
    }

    @Test fun `a tile moved inside the file no longer decrypts`() {
        val cipher = TileCipher(key)
        val sealed = cipher.encrypt(byteArrayOf(1, 2, 3), "openmaptiles", 14, 1, 2)
        assertArrayEquals(byteArrayOf(1, 2, 3), cipher.decrypt(sealed, "openmaptiles", 14, 1, 2))
        assertNull(cipher.decrypt(sealed, "openmaptiles", 14, 1, 3))
        assertNull(TileCipher(ByteArray(32)).decrypt(sealed, "openmaptiles", 14, 1, 2))
    }

    @Test fun `reads the zone stream of the server`() {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).run {
            write("OTKZ".toByteArray()); writeByte(1)
            val header = """{"archive":"openmaptiles","extension":"mvt","compression":"gzip","minZoom":0,"maxZoom":14}""".toByteArray()
            writeInt(header.size); write(header)
            writeByte(14); writeInt(8529); writeInt(5974); writeInt(2); write(byteArrayOf(5, 6))
            writeByte(0xFF)
        }
        val tiles = mutableListOf<String>()
        val description = ZoneStreamReader.read(ByteArrayInputStream(bytes.toByteArray())) { z, x, y, tile ->
            tiles += "$z/$x/$y:${tile.toList()}"
        }
        assertEquals("openmaptiles", description.archive)
        assertEquals(listOf("14/8529/5974:[5, 6]"), tiles)

        // Tronque : refuse.
        val truncated = bytes.toByteArray().copyOf(bytes.size() - 3)
        try {
            ZoneStreamReader.read(ByteArrayInputStream(truncated)) { _, _, _, _ -> }
            throw AssertionError("un flux tronque doit etre refuse")
        } catch (_: IOException) {
        }
    }

    /** Hors reseau, MapLibre ne demande plus rien : une zone presente le fait se croire connecte. */
    @Test fun `the map keeps asking for tiles while a zone exists`() {
        assertEquals(null, OfflineZoneStore.mapConnectivityOverride(emptyList()))
        val zone = OfflineZone(id = "z", name = "Zone", west = 0.0, south = 0.0, east = 1.0, north = 1.0,
            createdAtMs = 0, bytes = 1, tiles = 1, archives = listOf("a"), validUntilMs = 1, wrappedKey = null)
        assertEquals(true, OfflineZoneStore.mapConnectivityOverride(listOf(zone)))
    }
}
