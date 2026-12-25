package com.otakam.app.routing

import com.otakam.app.BuildConfig
import com.otakam.app.map.offline.TileHttp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runInterruptible
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.coroutines.coroutineContext

/**
 * Les attributs OpenStreetMap des voies d'une trace, lus sur le serveur Otakam : il les prepare chaque mois pour
 * toute l'Europe et l'outre-mer francais (etape 46 de la chaine du depot otakam-web).
 *
 * Seuls des NUMEROS DE VOIES partent, jamais les points de la trace. Une voie absente de la reponse est inconnue du
 * serveur : hors de la zone couverte, ou plus recente que la derniere mise a jour.
 */
object WayTagsServer {
    private const val PATH = "/api/v1/ways/attributes"

    /** Le serveur refuse au-dela : `MAX_WAYS` de WayAttributesController. */
    internal const val WAYS_PER_REQUEST = 5_000
    private const val CONNECT_TIMEOUT_MS = 6_000
    private const val READ_TIMEOUT_MS = 12_000

    private val json = Json { ignoreUnknownKeys = true }

    @Serializable private data class Request(val ids: List<Long>)
    @Serializable private data class Answer(val ways: Map<Long, String>)

    internal fun url(serverUrl: String): String = serverUrl.trimEnd('/') + PATH

    internal fun body(wayIds: List<Long>): String = json.encodeToString(Request.serializer(), Request(wayIds))

    /** Les attributs par voie, ecrits `highway=track surface=gravel` ; null si la reponse n'est pas celle du serveur. */
    internal fun parse(body: String?): Map<Long, String>? =
        body?.let { runCatching { json.decodeFromString(Answer.serializer(), it).ways }.getOrNull() }

    /** Les attributs des voies [wayIds] que le serveur connait, ou null si une demande n'a pas abouti. */
    suspend fun tagsOf(
        wayIds: Collection<Long>, ask: suspend (String) -> String? = ::download,
    ): Map<Long, String>? {
        val tags = mutableMapOf<Long, String>()
        for (batch in wayIds.distinct().chunked(WAYS_PER_REQUEST)) {
            tags += parse(ask(body(batch))) ?: return null
        }
        return tags
    }

    private suspend fun download(body: String): String? {
        val version = BuildConfig.VERSION_NAME.substringBefore('-')
        val response = runInterruptible(Dispatchers.IO) {
            TileHttp.post(
                url(BuildConfig.OTAKAM_SERVER_URL), body.toByteArray(Charsets.UTF_8), "application/json",
                CONNECT_TIMEOUT_MS, READ_TIMEOUT_MS, mapOf("X-Otakam-App-Version" to version),
            )
        }
        coroutineContext.ensureActive()
        return response.body?.toString(Charsets.UTF_8)
    }
}
