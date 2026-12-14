package com.otakam.app.basemap.offline

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.otakam.app.basemap.OfflineZoneKeys
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.sinh

/**
 * Une zone hors ligne du fond Otakam.
 *
 * @param validUntilMs la fin du droit connue au dernier passage en ligne : apres elle, la zone ne se lit plus
 * @param wrappedKey la cle de la zone enveloppee par le Keystore (cf. [ZoneKeyVault]) ; null tant que le serveur
 *   ne l'a pas redonnee
 */
data class OfflineZone(
    val id: String,
    val name: String,
    val west: Double,
    val south: Double,
    val east: Double,
    val north: Double,
    val createdAtMs: Long,
    val bytes: Long,
    val tiles: Long,
    val archives: List<String>,
    val validUntilMs: Long,
    val wrappedKey: ByteArray?,
) {
    override fun equals(other: Any?): Boolean =
        other is OfflineZone && other.id == id && other.validUntilMs == validUntilMs && other.name == name &&
            other.bytes == bytes && other.wrappedKey.contentEquals(wrappedKey)

    override fun hashCode(): Int = id.hashCode()
}

/**
 * Les zones hors ligne du fond Otakam sur le telephone (TL-16) : un fichier SQLite par zone, dont chaque tuile
 * est chiffree ([TileCipher]), et un registre (`zones.json`) qui ne contient aucune cle en clair.
 *
 * UNE ZONE SE LIT tant que la fin du droit n'est pas passee ET que la cle sort du Keystore (qui applique la meme
 * fin de son cote). A la fin du droit, elle reste sur le telephone, verrouillee : decision du 2026-12-14, la
 * personne qui se reabonne la retrouve sans la retelecharger, et peut l'effacer pour faire de la place.
 *
 * Une horloge reculee (pour prolonger le droit) se voit : l'instant le plus tardif deja vu est garde, et une zone
 * ne se lit plus quand l'horloge revient nettement en arriere.
 */
class OfflineZoneStore(
    private val directory: File,
    private val vault: ZoneKeyVault,
    private val nowMs: () -> Long = System::currentTimeMillis,
) : OfflineZoneKeys {
    private val registryFile = File(directory, "zones.json")
    private val lastSeenFile = File(directory, "last-seen")
    private val mutableZones = MutableStateFlow(loadRegistry())
    val zones: StateFlow<List<OfflineZone>> = mutableZones.asStateFlow()

    private val ciphers = ConcurrentHashMap<String, TileCipher>()
    private val databases = ConcurrentHashMap<String, SQLiteDatabase>()
    @Volatile private var lastSeenMs: Long = lastSeenFile.takeIf { it.exists() }?.readText()?.trim()?.toLongOrNull() ?: 0
    @Volatile private var lastSeenSavedMs: Long = lastSeenMs

    override fun zoneIds(): List<String> = zones.value.map { it.id }

    override fun renew(keys: Map<String, ByteArray>, validUntilMs: Long) = renewKeys(keys, validUntilMs)

    override fun hasLockedZones(): Boolean = zones.value.any { !isReadable(it) }

    /** Vrai si la zone se lit maintenant. */
    fun isReadable(zone: OfflineZone): Boolean = cipherOf(zone) != null

    /**
     * La tuile [archive] z/x/y en clair (encore compressee si l'archive l'est), prise dans une zone lisible qui
     * la contient ; null sinon.
     */
    fun tile(archive: String, z: Int, x: Int, y: Int): ByteArray? {
        val candidates = zones.value.filter { archive in it.archives && it.covers(z, x, y) }
        for (zone in candidates) {
            val cipher = cipherOf(zone) ?: continue
            val database = databaseOf(zone) ?: continue
            val sealed = database.rawQuery(
                "SELECT iv, data FROM tiles WHERE archive = ? AND z = ? AND x = ? AND y = ?",
                arrayOf(archive, z.toString(), x.toString(), y.toString()),
            ).use { cursor -> if (cursor.moveToFirst()) TileCipher.Sealed(cursor.getBlob(0), cursor.getBlob(1)) else null }
                ?: continue
            cipher.decrypt(sealed, archive, z, x, y)?.let { return it }
        }
        return null
    }

    /** Un fichier de zone en cours d'ecriture ; rien n'est visible avant [commit]. */
    fun writer(zoneId: String, key: ByteArray): ZoneWriter {
        directory.mkdirs()
        return ZoneWriter(partialFile(zoneId), TileCipher(key))
    }

    /** Range la zone ecrite par [writer] et l'ajoute au registre, sa cle enveloppee jusqu'a [OfflineZone.validUntilMs]. */
    @Synchronized
    fun commit(zone: OfflineZone, key: ByteArray) {
        val partial = partialFile(zone.id)
        check(partial.renameTo(zoneFile(zone.id))) { "zone ${zone.id} non rangee" }
        // Le journal vide que SQLite laisse derriere l'ecriture du fichier temporaire.
        File(directory, "${zone.id}.db.part-journal").delete()
        val stored = zone.copy(wrappedKey = vault.wrap(zone.id, key, zone.validUntilMs))
        saveRegistry(mutableZones.value.filter { it.id != zone.id } + stored)
    }

    /** Une zone abandonnee en cours d'ecriture : son fichier part. */
    fun discard(zoneId: String) {
        partialFile(zoneId).delete()
        File(directory, "${zoneId}.db.part-journal").delete()
    }

    /**
     * Les cles redonnees par le serveur avec un jeton (le droit est en cours jusqu'a [validUntilMs]) : chaque zone
     * est enveloppee de nouveau, jusqu'a la nouvelle fin. Une zone verrouillee redevient lisible.
     */
    @Synchronized
    fun renewKeys(keys: Map<String, ByteArray>, validUntilMs: Long) {
        if (keys.isEmpty()) return
        val renewed = mutableZones.value.map { zone ->
            val key = keys[zone.id] ?: return@map zone
            ciphers.remove(zone.id)
            zone.copy(validUntilMs = validUntilMs, wrappedKey = vault.wrap(zone.id, key, validUntilMs))
        }
        // L'horloge vient d'etre confirmee par le serveur : un recul passe n'empeche plus la lecture.
        lastSeenMs = nowMs()
        saveLastSeen()
        saveRegistry(renewed)
    }

    @Synchronized
    fun rename(zoneId: String, name: String) {
        saveRegistry(mutableZones.value.map { if (it.id == zoneId) it.copy(name = name) else it })
    }

    @Synchronized
    fun delete(zoneId: String) {
        ciphers.remove(zoneId)
        databases.remove(zoneId)?.close()
        vault.forget(zoneId)
        zoneFile(zoneId).delete()
        File(directory, "$zoneId.db-journal").delete()
        File(directory, "$zoneId.db.part-journal").delete()
        saveRegistry(mutableZones.value.filter { it.id != zoneId })
    }

    /** La place occupee par les zones, en octets. */
    fun usedBytes(): Long = zones.value.sumOf { zoneFile(it.id).length() }

    private fun cipherOf(zone: OfflineZone): TileCipher? {
        val now = nowMs()
        if (clockWentBack(now) || zone.validUntilMs <= now) {
            ciphers.remove(zone.id)
            return null
        }
        ciphers[zone.id]?.let { return it }
        val wrapped = zone.wrappedKey ?: return null
        val key = vault.unwrap(zone.id, wrapped) ?: return null
        return TileCipher(key).also { ciphers[zone.id] = it }
    }

    private fun clockWentBack(now: Long): Boolean {
        if (now + CLOCK_TOLERANCE_MS < lastSeenMs) return true
        if (now > lastSeenMs) {
            lastSeenMs = now
            if (now - lastSeenSavedMs > LAST_SEEN_SAVE_INTERVAL_MS) saveLastSeen()
        }
        return false
    }

    private fun saveLastSeen() {
        runCatching {
            directory.mkdirs()
            lastSeenFile.writeText(lastSeenMs.toString())
            lastSeenSavedMs = lastSeenMs
        }
    }

    private fun databaseOf(zone: OfflineZone): SQLiteDatabase? {
        databases[zone.id]?.let { return it }
        val file = zoneFile(zone.id)
        if (!file.exists()) return null
        return synchronized(databases) {
            databases.getOrPut(zone.id) {
                SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
            }
        }
    }

    private fun zoneFile(zoneId: String) = File(directory, "$zoneId.db")
    private fun partialFile(zoneId: String) = File(directory, "$zoneId.db.part")

    private fun loadRegistry(): List<OfflineZone> = runCatching {
        val array = JSONArray(registryFile.readText())
        (0 until array.length()).map { zoneOf(array.getJSONObject(it)) }
    }.getOrDefault(emptyList())

    private fun saveRegistry(zones: List<OfflineZone>) {
        directory.mkdirs()
        val array = JSONArray()
        zones.forEach { array.put(jsonOf(it)) }
        val partial = File(directory, "zones.json.part")
        partial.writeText(array.toString())
        check(partial.renameTo(registryFile)) { "registre des zones non ecrit" }
        mutableZones.value = zones
    }

    private fun jsonOf(zone: OfflineZone) = JSONObject()
        .put("id", zone.id).put("name", zone.name)
        .put("west", zone.west).put("south", zone.south).put("east", zone.east).put("north", zone.north)
        .put("createdAtMs", zone.createdAtMs).put("bytes", zone.bytes).put("tiles", zone.tiles)
        .put("archives", JSONArray(zone.archives)).put("validUntilMs", zone.validUntilMs)
        .put("wrappedKey", zone.wrappedKey?.let { Base64.getEncoder().encodeToString(it) } ?: JSONObject.NULL)

    private fun zoneOf(json: JSONObject): OfflineZone {
        val archives = json.getJSONArray("archives")
        return OfflineZone(
            id = json.getString("id"), name = json.getString("name"),
            west = json.getDouble("west"), south = json.getDouble("south"),
            east = json.getDouble("east"), north = json.getDouble("north"),
            createdAtMs = json.getLong("createdAtMs"), bytes = json.getLong("bytes"), tiles = json.getLong("tiles"),
            archives = (0 until archives.length()).map { archives.getString(it) },
            validUntilMs = json.getLong("validUntilMs"),
            wrappedKey = if (json.isNull("wrappedKey")) null else Base64.getDecoder().decode(json.getString("wrappedKey")),
        )
    }

    /** Ecrit les tuiles chiffrees d'une zone, sur un seul fil (contrainte de SQLite). */
    class ZoneWriter internal constructor(private val file: File, private val cipher: TileCipher) : AutoCloseable {
        private val database: SQLiteDatabase = run {
            file.delete()
            SQLiteDatabase.openOrCreateDatabase(file, null).apply {
                execSQL(
                    "CREATE TABLE tiles (archive TEXT NOT NULL, z INTEGER NOT NULL, x INTEGER NOT NULL, " +
                        "y INTEGER NOT NULL, iv BLOB NOT NULL, data BLOB NOT NULL, PRIMARY KEY (archive, z, x, y)) WITHOUT ROWID",
                )
                beginTransaction()
            }
        }
        private var pending = 0
        var tiles = 0L
            private set
        var bytes = 0L
            private set

        fun put(archive: String, z: Int, x: Int, y: Int, plain: ByteArray) {
            val sealed = cipher.encrypt(plain, archive, z, x, y)
            database.insertWithOnConflict("tiles", null, ContentValues(6).apply {
                put("archive", archive); put("z", z); put("x", x); put("y", y)
                put("iv", sealed.iv); put("data", sealed.data)
            }, SQLiteDatabase.CONFLICT_REPLACE)
            tiles++
            bytes += plain.size
            if (++pending >= BATCH) {
                database.setTransactionSuccessful()
                database.endTransaction()
                database.beginTransaction()
                pending = 0
            }
        }

        override fun close() {
            if (database.inTransaction()) {
                database.setTransactionSuccessful()
                database.endTransaction()
            }
            database.close()
        }

        private companion object {
            const val BATCH = 500
        }
    }

    private fun OfflineZone.covers(z: Int, x: Int, y: Int): Boolean {
        val n = (1 shl z).toDouble()
        val tileWest = x / n * 360 - 180
        val tileEast = (x + 1) / n * 360 - 180
        val tileNorth = Math.toDegrees(atan(sinh(PI * (1 - 2 * y / n))))
        val tileSouth = Math.toDegrees(atan(sinh(PI * (1 - 2 * (y + 1) / n))))
        return tileWest < east && tileEast > west && tileSouth < north && tileNorth > south
    }

    companion object {
        /** Sans fin de droit connue (compte premium sans echeance) : la zone se lit 30 jours sans repasser en ligne. */
        const val OPEN_RIGHT_GRACE_MS = 30L * 24 * 3600 * 1000
        /** Un decalage d'horloge ordinaire (fuseau, synchronisation) ne verrouille rien. */
        const val CLOCK_TOLERANCE_MS = 2L * 3600 * 1000
        private const val LAST_SEEN_SAVE_INTERVAL_MS = 10L * 60 * 1000

        /**
         * Ce que MapLibre doit croire du reseau : connecte tant qu'une zone existe (sinon, hors reseau, il ne
         * demande plus de tuiles et la zone ne s'affiche pas), son propre constat sinon (null).
         */
        fun mapConnectivityOverride(zones: List<OfflineZone>): Boolean? = if (zones.isNotEmpty()) true else null
    }
}
