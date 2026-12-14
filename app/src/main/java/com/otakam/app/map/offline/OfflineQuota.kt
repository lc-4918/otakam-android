package com.otakam.app.map.offline

import com.otakam.app.data.db.ProviderEntity
import java.io.File

/**
 * La limite de taille des cartes telechargees sans compte premium (decision du 14/12/2026) : 1 Go au total, les
 * zones du fond Otakam et les cartes telechargees d'un fond en ligne ensemble. Les cartes importees (MBTiles
 * venus d'ailleurs) ne comptent pas. Ce qui est deja sur le telephone reste : seul un nouveau telechargement qui
 * ferait passer la limite est refuse.
 */
object OfflineQuota {
    /** 1 Go, en octets decimaux comme les tailles affichees (cf. TileMath.formatSize). */
    const val FREE_LIMIT_BYTES = 1_000_000_000L

    /**
     * Le debut de l'identifiant d'une carte telechargee dans l'application, qui la distingue d'une carte importee.
     * Les cartes telechargees avant cette marque (identifiant en "mb_") ne se distinguent pas des importees et ne
     * comptent pas.
     */
    const val DOWNLOADED_ID_PREFIX = "dl_"

    fun isDownloaded(provider: ProviderEntity): Boolean =
        provider.type == "MBTILES" && provider.id.startsWith(DOWNLOADED_ID_PREFIX)

    /** Le fichier d'une carte MBTiles : un chemin complet, ou un nom dans le dossier des cartes. */
    fun fileOf(provider: ProviderEntity, mbtilesDir: File): File =
        if (provider.urlTemplate.startsWith("mbtiles://")) File(provider.urlTemplate.removePrefix("mbtiles://"))
        else File(mbtilesDir, provider.urlTemplate)

    /** Ce que pesent les cartes telechargees de [providers], fichiers absents compris pour zero. */
    fun downloadedBytes(providers: List<ProviderEntity>, mbtilesDir: File): Long =
        providers.filter(::isDownloaded).sumOf { fileOf(it, mbtilesDir).length() }

    /** Ce qui reste a telecharger ; null sans limite (compte premium). */
    fun remainingBytes(usedBytes: Long, premium: Boolean): Long? =
        if (premium) null else (FREE_LIMIT_BYTES - usedBytes).coerceAtLeast(0)

    /**
     * En dessous, la jauge de la limite ne se montre pas : quelques petites zones ne regardent personne, et le
     * rappel d'une limite encore lointaine encombrait l'ecran (demande de Luc du 14/12/2026).
     */
    const val GAUGE_THRESHOLD_BYTES = 100_000_000L

    /**
     * La jauge se montre-t-elle ? Sans compte premium ([remainingBytes] non null), des que les cartes deja
     * telechargees passent [GAUGE_THRESHOLD_BYTES], ou quand le telechargement regle ne tient plus : le bouton se
     * ferme alors, et la jauge dit pourquoi.
     */
    fun gaugeShown(remainingBytes: Long?, estimateBytes: Long?): Boolean {
        if (remainingBytes == null) return false
        val used = FREE_LIMIT_BYTES - remainingBytes
        return used > GAUGE_THRESHOLD_BYTES || (estimateBytes != null && !fits(estimateBytes, remainingBytes))
    }

    /** Un telechargement de [estimateBytes] tient-il dans ce qui reste ([remainingBytes]) ? */
    fun fits(estimateBytes: Long, remainingBytes: Long?): Boolean = remainingBytes == null || estimateBytes <= remainingBytes
}
