package com.otakam.app.basemap.offline

import org.json.JSONObject
import java.io.DataInputStream
import java.io.IOException
import java.io.InputStream

/**
 * Relit une zone telle que le serveur l'envoie (`GET /api/v1/basemap/offline/zone`, cf. OfflineZones cote
 * serveur) :
 * ```
 *   "OTKZ" ; version (1 octet)
 *   longueur (4 octets) ; en-tete JSON : archive, extension, compression, minZoom, maxZoom
 *   pour chaque tuile : z (1) ; x (4) ; y (4) ; longueur (4) ; octets
 *   fin : 0xFF
 * ```
 */
object ZoneStreamReader {
    /** L'en-tete d'une archive de la zone. */
    data class Description(val archive: String, val extension: String, val compression: String, val minZoom: Int, val maxZoom: Int)

    private const val VERSION = 1
    private const val END = 0xFF
    private const val MAX_HEADER = 64 * 1024
    private const val MAX_TILE = 16 * 1024 * 1024

    /**
     * Lit tout le flux : [onTile] recoit chaque tuile, dans l'ordre. Un flux tronque ou etranger leve une
     * IOException : la zone ne doit pas etre gardee a moitie.
     */
    fun read(input: InputStream, onTile: (z: Int, x: Int, y: Int, bytes: ByteArray) -> Unit): Description {
        val data = DataInputStream(input)
        val magic = ByteArray(4).also(data::readFully)
        if (String(magic, Charsets.US_ASCII) != "OTKZ") throw IOException("pas une zone du fond")
        if (data.readUnsignedByte() != VERSION) throw IOException("version de zone inconnue")
        val headerLength = data.readInt()
        if (headerLength !in 1..MAX_HEADER) throw IOException("en-tete de zone illisible")
        val header = JSONObject(String(ByteArray(headerLength).also(data::readFully), Charsets.UTF_8))
        val description = Description(
            header.getString("archive"), header.getString("extension"), header.getString("compression"),
            header.getInt("minZoom"), header.getInt("maxZoom"),
        )
        while (true) {
            val z = data.readUnsignedByte()
            if (z == END) break
            if (z > description.maxZoom) throw IOException("niveau inattendu : $z")
            val x = data.readInt()
            val y = data.readInt()
            val length = data.readInt()
            if (length !in 0..MAX_TILE) throw IOException("tuile illisible")
            onTile(z, x, y, ByteArray(length).also(data::readFully))
        }
        return description
    }
}
