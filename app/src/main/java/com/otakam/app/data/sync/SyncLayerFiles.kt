package com.otakam.app.data.sync

import com.otakam.app.data.db.LayerEntity

/** Les fichiers des couches, vus par la synchronisation (cf. OtakamRepository). */
interface SyncLayerFiles {
    /** Le GeoJSON source de [layer], ou null si son fichier manque. */
    suspend fun readLayerGeoJson(layer: LayerEntity): String?

    /**
     * Ecrit, sous un nom de fichier neuf, les fichiers d'un trace recu (source, rendu, profil), et rend [layer]
     * decrite par lui : fichier, schema, mesures, emprise. Les fichiers d'avant restent : a l'appelant de les
     * retirer une fois la ligne ecrite.
     *
     * @throws IllegalArgumentException si [geoJson] ne se lit pas
     */
    suspend fun writeReceivedGeometry(layer: LayerEntity, geoJson: String): LayerEntity

    /** Retire les fichiers d'une couche. */
    suspend fun deleteLayerFiles(geometryFile: String)
}
