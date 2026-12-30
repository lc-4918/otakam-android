package com.otakam.app.watch

import android.database.sqlite.SQLiteDatabase
import com.otakam.app.data.db.ProviderEntity
import com.otakam.app.map.offline.BulkDownloadPolicy
import com.otakam.app.map.offline.TileHttp
import com.otakam.app.map.offline.TileUrl
import com.otakam.app.watch.vector.WatchOsmSource
import com.otakam.app.watch.vector.WatchVectorSource
import java.io.Closeable
import java.io.File

/**
 * Images des tuiles standard d'un fond, pour les decouper en tuiles montre.
 *
 * Un fond MBTiles est lu dans son fichier, hors ligne ; les autres sont demandes au service, par le meme
 * chemin que le telechargement hors ligne ([TileUrl], [TileHttp]).
 *
 * N'est pas sur pour plusieurs fils : la base SQLite est ouverte une fois et lue depuis le seul fil du
 * serveur ([WatchTileServer]).
 */
class WatchTileSource(private val provider: ProviderEntity, private val mbtilesFile: File?) : Closeable {

    companion object {
        /** Les fonds raster. Vectoriel, relief et PMTiles demanderaient un rendu que le telephone ne fait pas.
         *  Une surcouche transparente, seule, n'aurait rien sous elle sur la montre. */
        private val SUPPORTED_TYPES = setOf("XYZ", "WMS", "WMTS", "MBTILES")

        /**
         * Les fonds dont les conditions n'autorisent pas de ranger les tuiles dans une montre, reconnus a leur adresse :
         * Google, et le Scan 25 de l'IGN, dont la licence grand public fait payer toute mise en cache (decision IGN
         * 2021-295). Ils restent des fonds du telephone ; seul l'envoi les refuse (le telechargement hors ligne, lui, suit
         * BulkDownloadPolicy).
         */
        private val FORBIDDEN_FOR_WATCH = listOf("google.com", "GEOGRAPHICALGRIDSYSTEMS.MAPS", "SCAN25")

        private fun forbiddenForWatch(provider: ProviderEntity): Boolean =
            FORBIDDEN_FOR_WATCH.any { provider.urlTemplate.contains(it, ignoreCase = true) }

        /**
         * Un fond envoyable a la montre : raster, opaque, servi au zoom de la montre, autorise a y etre range (cf.
         * [FORBIDDEN_FOR_WATCH]) - et dont le service accepte qu'on telecharge un couloir entier (cf.
         * BulkDownloadPolicy) : l'envoi va chercher ses tuiles en ligne, comme le telechargement hors ligne.
         */
        fun supports(provider: ProviderEntity): Boolean =
            WatchVectorSource.isVector(provider) || WatchOsmSource.isOsm(provider) || (
                provider.type in SUPPORTED_TYPES && !provider.transparent &&
                    WatchTiles.Detail.FINE.sourceZoom in provider.minZoom..BulkDownloadPolicy.maxDownloadZoom(provider) &&
                    !BulkDownloadPolicy.forbids(provider) && !forbiddenForWatch(provider)
                )

        /**
         * Les niveaux de detail que ce fond sait remplir : ceux dont le zoom du fond existe. Au-dela de son zoom
         * maximal, ou de celui que son service laisse telecharger, un fond n'apporte pas plus de detail, il ne ferait qu'agrandir ses pixels.
         */
        fun availableDetails(provider: ProviderEntity): List<WatchTiles.Detail> =
            if (WatchVectorSource.isVector(provider)) WatchTiles.Detail.entries
            else if (WatchOsmSource.isOsm(provider)) WatchTiles.Detail.entries
            else WatchTiles.Detail.entries.filter {
                it != WatchTiles.Detail.ULTRA_FINE && it.sourceZoom in provider.minZoom..BulkDownloadPolicy.maxDownloadZoom(provider)
            }

        /**
         * Le fichier d'un fond MBTiles : chemin absolu derriere `mbtiles://`, ou nom de fichier dans
         * [mbtilesDir] (cf. StyleBuilder, qui le resout de la meme facon). null pour les autres types.
         */
        fun mbtilesFileOf(provider: ProviderEntity, mbtilesDir: File): File? {
            if (provider.type != "MBTILES") return null
            return if (provider.urlTemplate.startsWith("mbtiles://")) File(provider.urlTemplate.removePrefix("mbtiles://"))
            else File(mbtilesDir, provider.urlTemplate)
        }
    }

    private var database: SQLiteDatabase? = null

    /** Rend null si la tuile manque (hors couverture, hors plage de zoom) ou si le service ne repond pas. */
    fun sourceImage(zoom: Int, x: Int, y: Int): ByteArray? {
        if (zoom < provider.minZoom || zoom > provider.maxZoom) return null
        return if (provider.type == "MBTILES") readMbtiles(zoom, x, y)
        else TileHttp.get(TileUrl.build(provider, x, y, zoom))
    }

    private fun readMbtiles(zoom: Int, x: Int, y: Int): ByteArray? {
        val file = mbtilesFile ?: return null
        val openDatabase = database ?: SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
            .also { database = it }
        // MBTiles numerote les lignes depuis le bas (TMS), le pavage XYZ depuis le haut.
        val tmsRow = (1 shl zoom) - 1 - y
        openDatabase.rawQuery(
            "SELECT tile_data FROM tiles WHERE zoom_level = ? AND tile_column = ? AND tile_row = ?",
            arrayOf(zoom.toString(), x.toString(), tmsRow.toString()),
        ).use { cursor -> return if (cursor.moveToFirst()) cursor.getBlob(0) else null }
    }

    override fun close() {
        database?.close()
        database = null
    }
}
