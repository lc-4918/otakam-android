package com.otakam.app.map.offline

import com.otakam.app.data.db.ProviderEntity
import java.io.File

/**
 * La limite de taille des cartes telechargees sans compte premium (decision du 14/12/2026, portee de 1 a 4 Go le 21/12/2026) : 4 Go au total, les
 * zones du fond Otakam et les cartes telechargees d'un fond en ligne ensemble. Les cartes importees (MBTiles
 * venus d'ailleurs) ne comptent pas. Ce qui est deja sur le telephone reste : seul un nouveau telechargement qui
 * ferait passer la limite est refuse.
 */
object OfflineQuota {
    /** 4 Go, en octets decimaux comme les tailles affichees (cf. TileMath.formatSize). */
    const val FREE_LIMIT_BYTES = 4_000_000_000L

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
     * Ce que dit le texte sous une taille qui ne tient pas : null pour "Maximum 4 Go" (rien n'est encore
     * telecharge), sinon ce qui reste, a dire avec la limite totale ("Maximum 400 Mo (4 Go au total)"). Decision
     * de Luc du 21/12/2026 : la limite porte toujours sur le total, le texte s'adapte.
     */
    fun remainingToMention(remainingBytes: Long): Long? =
        remainingBytes.takeIf { it < FREE_LIMIT_BYTES }

    /** Un telechargement de [estimateBytes] tient-il dans ce qui reste ([remainingBytes]) ? */
    fun fits(estimateBytes: Long, remainingBytes: Long?): Boolean = remainingBytes == null || estimateBytes <= remainingBytes
}
