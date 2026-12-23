package com.otakam.app.poi

import com.otakam.app.BuildConfig
import com.otakam.app.domain.model.PoiCategory
import com.otakam.app.map.offline.TileHttp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runInterruptible
import kotlin.coroutines.coroutineContext

/**
 * Les lieux d'OpenStreetMap, lus d'abord sur le serveur Otakam, qui les prépare chaque mois pour toute l'Europe
 * (étape 46 de la chaîne du dépôt otakam-web), puis chez les instances publiques d'Overpass.
 *
 * Le serveur rend une réponse d'Overpass toute faite, que [Overpass.parse] lit. Une cellule couverte et vide y est
 * une réponse ; une cellule hors de la zone couverte (404) ou une panne envoient aux instances publiques.
 *
 * Qui a choisi sa propre instance n'est envoyé nulle part ailleurs, serveur Otakam compris (cf. [Overpass.isDefault]).
 */
object OsmPoiServer {
    private const val PATH = "/api/v1/poi/openstreetmap"

    /** Courts : un fichier tout prêt répond aussitôt, et le budget de la cellule doit rester aux secours. */
    private const val CONNECT_TIMEOUT_MS = 4_000
    private const val READ_TIMEOUT_MS = 8_000

    internal fun cellUrl(serverUrl: String, cell: PoiCell): String = serverUrl.trimEnd('/') + PATH + "?cell=" + cell.key

    /** Les lieux de la cellule, ou null si le serveur ne la couvre pas ou n'a pas répondu. */
    internal fun placesOf(body: String?, categories: Set<PoiCategory>): List<Poi>? =
        body?.takeIf { Overpass.hasPlaceList(it) }?.let { Overpass.parse(it, categories) }

    /** Charge une cellule. [budgetMs] borne le tout, serveur et secours compris (cf. [Overpass.fetch]). */
    suspend fun fetch(
        base: String, cell: PoiCell, categories: Set<PoiCategory>, budgetMs: Int? = null,
        askServer: suspend (PoiCell) -> String? = ::download,
        askPublic: suspend (Int?) -> Overpass.Fetched = { Overpass.fetch(base, cell.bbox, categories, it) },
    ): Overpass.Fetched {
        if (categories.all { it.osm.isEmpty() }) return Overpass.Fetched(emptyList(), failed = false)
        if (!Overpass.isDefault(base)) return askPublic(budgetMs)
        val startedAt = System.nanoTime()
        placesOf(askServer(cell), categories)?.let { return Overpass.Fetched(it, failed = false) }
        val elapsedMs = ((System.nanoTime() - startedAt) / 1_000_000).toInt()
        return askPublic(budgetMs?.let { (it - elapsedMs).coerceAtLeast(0) })
    }

    private suspend fun download(cell: PoiCell): String? {
        val version = BuildConfig.VERSION_NAME.substringBefore('-')
        val response = runInterruptible(Dispatchers.IO) {
            TileHttp.fetch(
                cellUrl(BuildConfig.OTAKAM_SERVER_URL, cell), CONNECT_TIMEOUT_MS, READ_TIMEOUT_MS,
                mapOf("X-Otakam-App-Version" to version),
            )
        }
        // Une lecture interrompue par l'annulation n'est pas une panne : rien ne doit partir ailleurs.
        coroutineContext.ensureActive()
        return response.body?.toString(Charsets.UTF_8)
    }
}
