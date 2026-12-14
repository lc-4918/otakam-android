package com.otakam.app.data.backup

import com.otakam.app.data.db.ProviderEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** La sauvegarde « Cartes » : la liste des fonds, et la reconnaissance du fichier a restaurer. */
class MapsBackupTest {

    private val osm = ProviderEntity("osm", "OpenStreetMap", "Monde", "XYZ", "https://tile/{z}/{x}/{y}.png",
        apiKey = "cle", maxZoom = 18, enabled = false)

    @Test fun `l'aller-retour garde les fonds et marque le fichier`() {
        val text = MapsBackup.encode(listOf(osm))
        assertTrue(text, text.contains(""""kind": "otakam-maps""""))
        val entry = MapsBackup.decodeOrNull(text)!!.single()
        assertEquals("osm", entry.id)
        assertEquals("cle", entry.apiKey)
        assertEquals(18, entry.maxZoom)
        assertEquals(false, entry.enabled)
    }

    @Test fun `le code pays fait l'aller-retour, celui d'une carte semee compris`() {
        val andorra = ProviderEntity("ad_topo", "Andorre", "Pays", "XYZ", "https://ad/{z}/{x}/{y}.png", countryCode = "ad")
        val france = ProviderEntity("plan_ign", "Scan 25", "Pays", "WMTS", "https://ign")
        val entries = MapsBackup.decodeOrNull(MapsBackup.encode(listOf(andorra, france, osm)))!!
        assertEquals(listOf("ad", "fr", null), entries.map { it.countryCode })
    }

    /** Les exports de l'ancien bouton Exporter n'avaient pas de marqueur : leur liste suffit a les reconnaitre. */
    @Test fun `un ancien export sans marqueur se relit`() {
        val old = """{"version":"1.0","providers":[{"id":"osm","name":"OSM","groupName":"Monde","type":"XYZ","urlTemplate":"u"}]}"""
        assertEquals(listOf("osm"), MapsBackup.decodeOrNull(old)!!.map { it.id })
    }

    @Test fun `une sauvegarde de cartes de l'ancienne application Tunturo se relit`() {
        val tunturoExport = """{"kind":"tunturo-maps","version":"1.1","providers":[{"id":"perso","name":"Perso",
            "groupName":"Mes cartes","type":"XYZ","urlTemplate":"https://example.org/{z}/{x}/{y}.png"}]}"""
        assertEquals(listOf("perso"), MapsBackup.decodeOrNull(tunturoExport)?.map { it.id })
    }

    @Test fun `ce qui n'est pas une liste de cartes n'est pas reconnu`() {
        assertNull(MapsBackup.decodeOrNull("""{"kind":"autre","providers":[]}"""))
        assertNull(MapsBackup.decodeOrNull("""{"name":"sans liste"}"""))
        assertNull(MapsBackup.decodeOrNull("""[1, 2]"""))
        assertNull(MapsBackup.decodeOrNull("pas du json"))
    }

    @Test fun `le type d'un fichier se lit a ses premiers octets`() {
        assertEquals(BackupKind.SYSTEM_ARCHIVE, BackupKindDetector.detect(byteArrayOf(0x50, 0x4B, 3, 4, 0)))
        assertEquals(BackupKind.MAPS, BackupKindDetector.detect("{\"providers\":[]}".toByteArray()))
        assertEquals(BackupKind.MAPS, BackupKindDetector.detect("\n  {".toByteArray()))
        assertEquals(BackupKind.MAPS, BackupKindDetector.detect(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte(), '{'.code.toByte())))
        assertEquals(BackupKind.UNKNOWN, BackupKindDetector.detect("GPX".toByteArray()))
        assertEquals(BackupKind.UNKNOWN, BackupKindDetector.detect(ByteArray(0)))
    }

    /** Un flux qui ne rend qu'un octet a la fois, comme certains fournisseurs de contenu. */
    private class TrickleStream(private val bytes: ByteArray) : java.io.InputStream() {
        private var position = 0
        override fun read(): Int = if (position < bytes.size) bytes[position++].toInt() and 0xFF else -1
        override fun read(target: ByteArray, offset: Int, length: Int): Int {
            if (length == 0) return 0
            val next = read()
            if (next < 0) return -1
            target[offset] = next.toByte()
            return 1
        }
    }

    @Test fun `readHead gathers a head delivered byte by byte`() {
        val content = ByteArray(100) { it.toByte() }
        org.junit.Assert.assertArrayEquals(content.copyOf(64), BackupKindDetector.readHead(TrickleStream(content), 64))
    }

    @Test fun `readHead returns a short stream whole`() {
        val content = byteArrayOf(1, 2, 3)
        org.junit.Assert.assertArrayEquals(content, BackupKindDetector.readHead(TrickleStream(content), 64))
        org.junit.Assert.assertArrayEquals(ByteArray(0), BackupKindDetector.readHead(TrickleStream(ByteArray(0)), 64))
    }
}
