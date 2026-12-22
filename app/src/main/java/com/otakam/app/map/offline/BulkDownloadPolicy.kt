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
 * Le fond Otakam non plus : son hors ligne vient en zones chiffrees, decoupees par le serveur dans ses archives
 * (TL-16), et non tuile par tuile.
 *
 * La carte Communaute non plus : c'est une seule liste GeoJSON, sans tuiles.
 */
object BulkDownloadPolicy {
    fun forbids(provider: ProviderEntity): Boolean =
        provider.urlTemplate.contains("tile.openstreetmap.org", ignoreCase = true) ||
            provider.urlTemplate.contains("tiles.maps.eox.at", ignoreCase = true) ||
            provider.id == OtakamBasemap.PROVIDER_ID ||
            provider.id == CommunityBasemap.PROVIDER_ID
}
