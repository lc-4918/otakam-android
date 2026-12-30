package com.otakam.app.data.publication

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.put
import java.io.IOException
import kotlin.math.roundToInt

/** Une trace de la carte Communaute, telle que la liste du serveur la decrit (sans son trace complet). */
data class CommunityTrack(
    val id: String,
    val name: String,
    val discipline: PublicationDiscipline?,
    val country: String?,
    val lengthMeters: Int,
    val author: String,
    /** L'identifiant public de l'auteur, qui survit a un changement de pseudonyme ; vide si le serveur ne le donne pas. */
    val authorId: String = "",
)

/** Lecture d'une trace de la carte, et passage d'une trace publiee a une couche de la bibliotheque. */
object CommunityTracks {
    private val json = Json { ignoreUnknownKeys = true }

    /** La trace touchee sur la carte, lue dans son objet GeoJSON ; null sans identifiant ou s'il est illisible. */
    fun track(featureJson: String): CommunityTrack? {
        val feature = try {
            json.parseToJsonElement(featureJson) as? JsonObject
        } catch (_: IllegalArgumentException) {
            null
        }
        val properties = feature?.get("properties") as? JsonObject ?: return null
        return CommunityTrack(
            id = properties.text("id") ?: return null,
            name = properties.text("name").orEmpty(),
            discipline = properties.text("discipline")?.let { name ->
                PublicationDiscipline.entries.firstOrNull { it.name == name }
            },
            country = properties.text("country"),
            // Le moteur de la carte peut rendre un entier en nombre a virgule.
            lengthMeters = (properties["lengthMeters"] as? JsonPrimitive)?.doubleOrNull?.roundToInt() ?: 0,
            author = properties.text("author").orEmpty(),
            authorId = properties.text("authorId").orEmpty(),
        )
    }

    /** La discipline de la bibliotheque (cle de RoutingProfile) pour une discipline du site. */
    fun routingProfileOf(discipline: PublicationDiscipline?): String? = when (discipline) {
        PublicationDiscipline.HIKING -> "foot"
        PublicationDiscipline.MOUNTAIN_BIKE -> "mtb"
        PublicationDiscipline.TREKKING_BIKE -> "hybrid"
        null -> null
    }

    /**
     * Le GeoJSON de la couche qu'on ajoute a sa bibliotheque : les lignes et les points du trace publie, le nom,
     * la description (celle de l'auteur suivie de [attribution], qui cite l'auteur et la licence CC BY-SA) et le
     * lien vers la page publique, portes par la premiere ligne comme a l'import d'un fichier (cf. LayerImporter).
     * Null si le trace n'a aucune ligne.
     */
    fun libraryDocument(detail: CommunityTrackDetail, attribution: String): String? {
        val features = (detail.geometry as? JsonObject)?.get("features") as? JsonArray ?: return null
        var named = false
        val kept = features.mapNotNull { element ->
            val feature = element as? JsonObject ?: return@mapNotNull null
            val geometry = feature["geometry"] as? JsonObject ?: return@mapNotNull null
            val type = (geometry["type"] as? JsonPrimitive)?.contentOrNull
            val properties = (feature["properties"] as? JsonObject) ?: JsonObject(emptyMap())
            val isLine = type == "LineString" || type == "MultiLineString"
            val newProperties = if (isLine && !named && type == "LineString") {
                named = true
                buildJsonObject {
                    properties.forEach { (key, value) -> if (key != "coordTimes") put(key, value) }
                    put("name", detail.publication.name)
                    put("description", description(detail.publication.description, attribution))
                    detail.publication.pageUrl?.let { put("link", it) }
                }
            } else properties
            buildJsonObject {
                put("type", "Feature")
                put("properties", newProperties)
                put("geometry", geometry)
            }
        }
        if (!named) return null
        return buildJsonObject {
            put("type", "FeatureCollection")
            put("features", buildJsonArray { kept.forEach { add(it) } })
        }.toString()
    }

    private fun description(authorText: String?, attribution: String): String =
        listOfNotNull(authorText?.trim()?.takeIf { it.isNotEmpty() }, attribution).joinToString("\n\n")

    private fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
}

/** L'issue d'une demande de la fiche (trace complet, signalement). */
sealed interface CommunityOutcome<out T> {
    data class Done<T>(val value: T) : CommunityOutcome<T>
    /** La trace n'est plus publiee (retiree ou masquee depuis la liste). */
    data object Gone : CommunityOutcome<Nothing>
    data object Offline : CommunityOutcome<Nothing>
    data object SignedOut : CommunityOutcome<Nothing>
    data class Refused(val code: String?) : CommunityOutcome<Nothing>
}

/** La fiche d'une trace de la Communaute : son trace complet, et le signalement, avec la session du compte. */
class CommunityTrackService(
    private val api: PublicationApi,
    /** Le fil des requetes. Les tests d'ecran le remplacent, pour ne pas dependre d'une course entre deux fils. */
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val token: () -> String?,
) {

    suspend fun detail(id: String): CommunityOutcome<CommunityTrackDetail> = call { api.detail(id) }

    /** Signale [track], ou son auteur ([AUTHOR_REASON]) : le serveur ne connait pas ce motif, le commentaire le dit. */
    suspend fun report(track: CommunityTrack, reason: String, comment: String): CommunityOutcome<Unit> {
        val session = token() ?: return CommunityOutcome.SignedOut
        val aboutAuthor = reason == AUTHOR_REASON
        val text = if (aboutAuthor) "[Auteur : ${track.author}] ${comment.trim()}" else comment
        return call { api.report(session, track.id, if (aboutAuthor) "OTHER" else reason, text.trim().take(MAX_REPORT_COMMENT)) }
    }

    private suspend fun <T> call(block: () -> T): CommunityOutcome<T> = withContext(io) {
        try {
            CommunityOutcome.Done(block())
        } catch (_: IOException) {
            CommunityOutcome.Offline
        } catch (refused: PublicationRefusedException) {
            when {
                refused.status == 404 -> CommunityOutcome.Gone
                refused.status == 401 -> CommunityOutcome.SignedOut
                else -> CommunityOutcome.Refused(refused.code)
            }
        }
    }

    companion object {
        /** La limite du serveur (PublicationService.MAX_COMMENT). */
        const val MAX_REPORT_COMMENT = 1000
        const val AUTHOR_REASON = "AUTHOR"
        val REPORT_REASONS = listOf("COPYRIGHT", "PRIVACY", "WRONG", AUTHOR_REASON, "OTHER")
    }
}
