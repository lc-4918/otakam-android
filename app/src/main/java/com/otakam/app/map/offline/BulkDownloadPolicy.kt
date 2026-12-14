package com.otakam.app.map.offline

import com.otakam.app.basemap.OtakamBasemap
import com.otakam.app.data.db.ProviderEntity

/**
 * Les fonds dont le service refuse qu'on telecharge les tuiles en masse.
 *
 * OpenStreetMap (tile.openstreetmap.org) l'interdit dans sa politique d'usage et renvoie des tuiles
 * "access blocked" a qui s'y risque. La regle vaut pour tout ce qui va chercher un couloir ou une zone
 * entiere de tuiles : le telechargement hors ligne comme l'envoi a la montre.
 *
 * Le fond Otakam non plus : son hors ligne viendra en zones chiffrees, delivrees par le serveur a qui a le
 * droit et illisibles a la fin de ce droit (TL-16). Une copie en clair survivrait a l'essai.
 */
object BulkDownloadPolicy {
    fun forbids(provider: ProviderEntity): Boolean =
        provider.urlTemplate.contains("tile.openstreetmap.org", ignoreCase = true) ||
            provider.id == OtakamBasemap.PROVIDER_ID
}
