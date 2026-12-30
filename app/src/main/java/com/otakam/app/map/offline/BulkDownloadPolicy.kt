package com.otakam.app.map.offline

import com.otakam.app.basemap.OtakamBasemap
import com.otakam.app.data.db.ProviderEntity
import com.otakam.app.map.CommunityBasemap

/**
 * Les fonds dont le service refuse qu'on telecharge les tuiles en masse.
 *
 * OpenStreetMap (tile.openstreetmap.org) l'interdit dans sa politique d'usage et renvoie des tuiles
 * "access blocked" a qui s'y risque. La regle vaut pour tout ce qui va chercher un couloir ou une zone
 * entiere de tuiles : le telechargement hors ligne comme l'envoi a la montre.
 *
 * Sentinel-2 d'EOX non plus : son service public n'autorise le hors ligne qu'avec sa licence payante, et demande
 * d'eviter les rafales de requetes (FAQ de cloudless.eox.at, lue le 2026-12-14).
 *
 * Le geoportail polonais non plus : les conditions de son service WMS excluent le telechargement automatique et la
 * collecte d'images (GetCapabilities de mapy.geoportal.gov.pl, lu le 2026-12-23).
 *
 * L'AF3V non plus, tant qu'elle n'a pas donne son accord : aucune licence n'est publiee, ses mentions legales
 * reservent les droits et son service annonce des conditions inconnues (lus le 2026-12-23).
 *
 * Lus le 2026-12-23 aussi (docs/roadmap/play-store/droits-des-donnees.md) :
 * - Waymarked Trails deconseille le telechargement en masse, et reserve ses tuiles aux applications non commerciales ;
 * - turistautak.hu (Hongrie) limite tout ce qui n'est pas sa base de donnees a l'usage prive ;
 * - l'ancienne carte de Freemap Slovakia (tiles.freemap.sk), retiree. Freemap Outdoor, elle, se telecharge dans les
 *   limites que Freemap a donnees (courriel du 2026-12-24, cf. [limitsOf]) ;
 * - la Norvege soumet la copie de ses niveaux 12 et plus a un accord particulier ;
 * - la Suisse renvoie l'usage hors ligne a son service de fichiers et exclut l'aspiration de ses tuiles ;
 * - la Belgique interdit les robots de sauvegarde (carte retiree, mais encore possible en carte ajoutee) ;
 * - OpenFreeMap limite chaque telechargement a 3 000 tuiles et 50 Mo, et sa carte est un style vectoriel que ce
 *   telechargement ne sait pas ranger. L'envoi a la montre, qui lit ses tuiles une a une, n'est pas concerne.
 *
 * Le fond Otakam non plus : son hors ligne vient en zones chiffrees, decoupees par le serveur dans ses archives
 * (TL-16), et non tuile par tuile.
 *
 * La carte Communaute non plus : c'est une seule liste GeoJSON, sans tuiles.
 */
object BulkDownloadPolicy {
    /** Les services qui refusent, reconnus a leur adresse : une carte ajoutee a la main suit la meme regle. */
    private val FORBIDDEN_SERVICES = listOf(
        "tile.openstreetmap.org", "tiles.maps.eox.at", "geoportal.gov.pl", "sig.af3v.org",
        "waymarkedtrails.org", "turistautak.hu", "//tiles.freemap.sk", "kartverket.no", "geo.admin.ch", "ngi.be",
        "tiles.openfreemap.org/styles",
    )

    /** Ce qu'un service accepte par telechargement : [maxZoom] au plus, et [maxTiles] tuiles au plus. */
    data class Limits(val maxZoom: Int, val maxTiles: Long)

    private const val FREEMAP_OUTDOOR_SERVICE = "outdoor.tiles.freemap.sk"
    private val FREEMAP_OUTDOOR_LIMITS = Limits(maxZoom = 16, maxTiles = 10_000)

    /** Les limites du service de [provider], pour le hors ligne comme pour l'envoi a la montre, ou null s'il n'en fixe pas. */
    fun limitsOf(provider: ProviderEntity): Limits? =
        FREEMAP_OUTDOOR_LIMITS.takeIf { provider.urlTemplate.contains(FREEMAP_OUTDOOR_SERVICE, ignoreCase = true) }

    /** Le zoom le plus fin qui se telecharge : celui de la carte, ou la limite de son service. */
    fun maxDownloadZoom(provider: ProviderEntity): Int =
        minOf(provider.maxZoom, limitsOf(provider)?.maxZoom ?: provider.maxZoom)

    fun forbids(provider: ProviderEntity): Boolean =
        FORBIDDEN_SERVICES.any { provider.urlTemplate.contains(it, ignoreCase = true) } ||
            provider.id == OtakamBasemap.PROVIDER_ID ||
            provider.id == CommunityBasemap.PROVIDER_ID
}
