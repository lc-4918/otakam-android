package com.otakam.app.basemap

import com.otakam.app.R

import com.otakam.app.data.db.CompositeEntity
import com.otakam.app.map.compositeIdFromBasemapId

/**
 * Le fond de plan Otakam dans l'application (TM-22) : un fond vectoriel servi par le VPS, gratuit pour tous et
 * fond par defaut depuis le 14/12/2026.
 *
 * Le style et ses polices restent publics ; les archives de tuiles (`/fond/tiles/`) recoivent le jeton de
 * courte duree que l'API delivre a qui a le droit (cf. [BasemapAccess], [TileTokenInterceptor]).
 */
object OtakamBasemap {
    /** L'identifiant du fond dans la table des fonds. */
    const val PROVIDER_ID = "otakam"

    /** Les niveaux que les archives du fond contiennent : au-dela du dernier, la carte agrandit ses tuiles. */
    val ZOOM_LEVELS = 0..14

    /**
     * Le fond libre ou revient la carte si le serveur refuse le fond Otakam : pas le fond par defaut, qui est
     * Otakam lui-meme.
     */
    const val REFUSED_FALLBACK_ID = "openfreemap"

    /**
     * La miniature du fond dans le gestionnaire de couches : une capture fixe (celle de la page d'apercu), pas
     * une carte dessinee. Les tuiles du fond exigent un jeton : sans droit, la miniature dessinee resterait vide.
     */
    fun fixedThumbnail(providerId: String): Int? =
        if (providerId == PROVIDER_ID) R.drawable.otakam_preview_mountain else null

    /** Le style, une version par langue de noms ({LANG}, cf. [styleLanguage]). */
    const val STYLE_URL = "https://otakam.com/fond/style/basemap-{LANG}.json"

    /** Le debut de l'adresse des archives de tuiles, sous [serverUrl]. */
    fun tilesPrefix(serverUrl: String): String = "${serverUrl.trimEnd('/')}/fond/tiles/"

    /** Le debut de l'adresse du fond tuile par tuile et de ses TileJSON (TL-16, cf. [OtakamTileUrls]). */
    fun xyzPrefix(serverUrl: String): String = "${serverUrl.trimEnd('/')}/fond/xyz/"

    /** Les adresses qui recoivent le jeton de tuiles. */
    fun tokenPrefixes(serverUrl: String): List<String> = listOf(tilesPrefix(serverUrl), xyzPrefix(serverUrl))

    /** Les langues dans lesquelles le style est publie (cf. otakam-web, export-style.mjs). */
    private val styleLanguages = setOf("fr", "en", "de", "es", "it")

    /**
     * La langue des noms du style pour la langue de l'application. Catalan et basque prennent l'espagnol (les
     * noms de lieux y sont plus proches que l'anglais), le reste l'anglais.
     */
    fun styleLanguage(appLanguage: String): String = when (appLanguage) {
        in styleLanguages -> appLanguage
        "ca", "eu" -> "es"
        else -> "en"
    }

    /** Vrai si le fond choisi [basemapId] montre le fond Otakam, seul ou dans un composite. */
    fun isShownBy(basemapId: String, composites: List<CompositeEntity>): Boolean {
        val compositeId = compositeIdFromBasemapId(basemapId) ?: return basemapId == PROVIDER_ID
        val composite = composites.firstOrNull { it.id == compositeId } ?: return false
        return composite.backgroundProviderId == PROVIDER_ID || composite.foregroundProviderId == PROVIDER_ID
    }
}
