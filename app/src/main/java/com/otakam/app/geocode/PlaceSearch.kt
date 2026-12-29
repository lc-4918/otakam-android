package com.otakam.app.geocode

import com.otakam.app.data.db.SettingsEntity
import android.content.Context
import com.otakam.app.geocode.offline.OfflinePlaces
import com.otakam.app.net.ServiceUrl

/**
 * La recherche de lieux telle que l'application la fait : Photon quand on peut l'atteindre, les index
 * telecharges avec les zones d'itineraire (cf. [OfflinePlaces]) quand on ne le peut pas - ou qu'il n'a pas
 * repondu.
 *
 * **Photon d'abord quand le reseau est la** : son classement et ses adresses postales valent mieux que ceux
 * de l'index, qui ne connait que des noms. **L'index d'abord sans reseau** : attendre l'echec d'une requete
 * qu'on sait perdue ferait attendre pour rien.
 *
 * Les deux rendent la meme chose que [Photon] - null quand rien n'a pu repondre, liste vide quand on a
 * repondu qu'il n'y avait rien -, si bien que les ecrans n'ont rien change a leurs messages.
 */
object PlaceSearch {

    /** L'index doit-il repondre avant Photon : le service est hors d'atteinte, et l'index a quelque chose. */
    internal fun offlineFirst(serviceReachable: Boolean, indexAvailable: Boolean): Boolean =
        !serviceReachable && indexAvailable

    private fun reachable(ctx: Context, base: String): Boolean =
        !ServiceUrl.needsInternet(base) || NetworkStatus.hasInternet(ctx)

    suspend fun search(
        ctx: Context, base: String, query: String, lang: String, limit: Int, center: Pair<Double, Double>? = null,
    ): List<GeocodePlace>? {
        val offline = OfflinePlaces.of(ctx)
        val available = offline.available()
        if (offlineFirst(reachable(ctx, base), available)) return offline.search(query, limit, center)
        return Photon.search(base, query, lang, limit, center)
            ?: if (available) offline.search(query, limit, center) else null
    }

    suspend fun reverse(ctx: Context, base: String, lon: Double, lat: Double, lang: String): List<GeocodePlace>? {
        val offline = OfflinePlaces.of(ctx)
        val available = offline.available()
        if (offlineFirst(reachable(ctx, base), available)) return offline.reverse(lon, lat)
        return Photon.reverse(base, lon, lat, lang)
            ?: if (available) offline.reverse(lon, lat) else null
    }

    /**
     * La commune d'un point, ou null : par le geocodeur s'il est permis (il passe de lui-meme a l'index hors
     * ligne sans reseau), sinon par le seul index hors ligne - eteindre le geocodage, c'est refuser que la
     * position parte vers un tiers.
     */
    suspend fun townAt(ctx: Context, settings: SettingsEntity?, lon: Double, lat: Double): String? {
        if (settings?.geocodingEnabled == true) return townOfPublicPlace(ctx, settings, lon, lat)
        val offline = OfflinePlaces.of(ctx)
        return if (offline.available()) offline.reverse(lon, lat)?.firstOrNull()?.town else null
    }

    /**
     * L'adresse d'un point d'une trace de l'utilisateur, liste vide s'il n'y a rien la, null si rien n'a pu
     * repondre. Meme refus que [townAt] : recherche de lieux eteinte, seul l'index hors ligne est interroge.
     */
    suspend fun trackAddressAt(ctx: Context, settings: SettingsEntity?, lon: Double, lat: Double): List<String>? {
        if (settings?.geocodingEnabled != true) {
            val offline = OfflinePlaces.of(ctx)
            return if (offline.available()) offline.reverse(lon, lat).firstOrNull()?.lines.orEmpty() else null
        }
        val base = settings.geocodingUrl.takeIf { it.isNotBlank() } ?: Photon.DEFAULT_URL
        return reverse(ctx, base, lon, lat, ctx.resources.configuration.locales[0].language)
            ?.let { places -> places.firstOrNull()?.lines.orEmpty() }
    }

    /**
     * La commune d'un lieu PUBLIC de la carte, un restaurant par exemple, ou null : demandee au geocodeur meme
     * quand la recherche de lieux est eteinte, ce qu'elle est par defaut (Luc, 2026-12-27).
     *
     * Jamais pour la position ou le parcours de l'utilisateur : c'est [townAt], qui respecte ce refus. Ici, seules
     * partent les coordonnees d'un lieu connu de tous, et seulement quand on touche son lien Google Maps.
     */
    suspend fun townOfPublicPlace(ctx: Context, settings: SettingsEntity?, lon: Double, lat: Double): String? {
        val base = settings?.geocodingUrl?.takeIf { it.isNotBlank() } ?: Photon.DEFAULT_URL
        return reverse(ctx, base, lon, lat, ctx.resources.configuration.locales[0].language)?.firstOrNull()?.town
    }
}
