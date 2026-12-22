package com.otakam.app.data.publication

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import java.io.File
import java.io.IOException

/** Une trace du calque Communaute, telle que la liste du serveur la decrit (sans son trace complet). */
data class CommunityTrack(
    val id: String,
    val name: String,
    val discipline: PublicationDiscipline?,
    val country: String?,
    val lengthMeters: Int,
    val author: String,
)

/** Ce que montre le calque : le GeoJSON a poser sur la carte et les traces qu'il contient. */
class CommunitySnapshot(val geoJson: String, val tracks: Map<String, CommunityTrack>, val fromCache: Boolean)

/** Lecture de la liste du serveur, et passage d'une trace publiee a une couche de la bibliotheque. */
object CommunityTracks {
    private val json = Json { ignoreUnknownKeys = true }

    /** Les traces de la liste du serveur (GET /api/v1/publications/community) ; une liste illisible est vide. */
    fun parse(geoJson: String): Map<String, CommunityTrack> {
        val features = try {
            json.parseToJsonElement(geoJson).jsonObject["features"] as? JsonArray
        } catch (_: IllegalArgumentException) {
            null
        } ?: return emptyMap()
        return features.mapNotNull { feature ->
            val properties = (feature as? JsonObject)?.get("properties") as? JsonObject ?: return@mapNotNull null
            val id = properties.text("id") ?: return@mapNotNull null
            CommunityTrack(
                id = id,
                name = properties.text("name").orEmpty(),
                discipline = properties.text("discipline")?.let { name ->
                    PublicationDiscipline.entries.firstOrNull { it.name == name }
                },
                country = properties.text("country"),
                lengthMeters = (properties["lengthMeters"] as? JsonPrimitive)?.intOrNull ?: 0,
                author = properties.text("author").orEmpty(),
            )
        }.associateBy { it.id }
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

/**
 * Le calque Communaute : la liste du serveur, gardee dans [cacheFile] pour s'afficher hors ligne et a
 * l'ouverture suivante. On ne la redemande qu'au-dela de [MAX_AGE_MS] (le serveur la garde 5 minutes en cache).
 */
class CommunityTrackStore(
    private val fetch: () -> String,
    private val cacheFile: File,
    private val now: () -> Long = System::currentTimeMillis,
) {
    /** La liste gardee, sans reseau ; null si on ne l'a jamais recue. */
    suspend fun cached(): CommunitySnapshot? = withContext(Dispatchers.IO) {
        if (!cacheFile.isFile) return@withContext null
        val text = runCatching { cacheFile.readText() }.getOrNull() ?: return@withContext null
        CommunitySnapshot(text, CommunityTracks.parse(text), fromCache = true)
    }

    /**
     * La liste a jour : celle du serveur si la gardee a plus de [MAX_AGE_MS] (ou si [force]), sinon la gardee.
     * Serveur injoignable ou reponse illisible : la gardee, ou null s'il n'y en a pas.
     */
    suspend fun refresh(force: Boolean = false): CommunitySnapshot? = withContext(Dispatchers.IO) {
        val fresh = cacheFile.isFile && now() - cacheFile.lastModified() < MAX_AGE_MS
        if (fresh && !force) return@withContext cached()
        val text = try {
            fetch()
        } catch (_: IOException) {
            return@withContext cached()
        } catch (_: PublicationRefusedException) {
            return@withContext cached()
        }
        val tracks = CommunityTracks.parse(text)
        if (tracks.isEmpty() && !text.contains("\"features\"")) return@withContext cached()
        cacheFile.parentFile?.mkdirs()
        val partial = File(cacheFile.path + ".part")
        partial.writeText(text)
        if (!partial.renameTo(cacheFile)) {
            cacheFile.delete()
            partial.renameTo(cacheFile)
        }
        cacheFile.setLastModified(now())
        CommunitySnapshot(text, tracks, fromCache = false)
    }

    companion object {
        const val MAX_AGE_MS = 10 * 60 * 1000L
    }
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
class CommunityTrackService(private val api: PublicationApi, private val token: () -> String?) {

    suspend fun detail(id: String): CommunityOutcome<CommunityTrackDetail> = call { api.detail(id) }

    suspend fun report(id: String, reason: String, comment: String): CommunityOutcome<Unit> {
        val session = token() ?: return CommunityOutcome.SignedOut
        return call { api.report(session, id, reason, comment.trim().take(MAX_REPORT_COMMENT)) }
    }

    private suspend fun <T> call(block: () -> T): CommunityOutcome<T> = withContext(Dispatchers.IO) {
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
        val REPORT_REASONS = listOf("COPYRIGHT", "PRIVACY", "WRONG", "OTHER")
    }
}
