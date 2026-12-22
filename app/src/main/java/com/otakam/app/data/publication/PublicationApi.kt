package com.otakam.app.data.publication

import com.otakam.app.account.AccountApi
import com.otakam.app.data.sync.BinaryResponse
import com.otakam.app.data.sync.BinaryTransport
import com.otakam.app.data.sync.UrlConnectionBinaryTransport
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Les disciplines de la Bibliotheque du site : une trace publiee se range dans l'une d'elles. */
enum class PublicationDiscipline { HIKING, MOUNTAIN_BIKE, TREKKING_BIKE }

/**
 * Ce qu'on publie (cf. PublishRequest cote serveur). [document] : le GeoJSON de la trace, au format de la
 * synchronisation ; [sourceNodeId] : le parcours du compte dont elle vient, l'uuid de la couche.
 */
@Serializable
data class PublishRequest(
    val name: String,
    val description: String,
    val discipline: String,
    val document: JsonElement,
    val sourceNodeId: String,
    val licenseAccepted: Boolean,
)

/** La publication telle que le serveur la rend ; seuls les champs dont l'application se sert. */
@Serializable
data class PublicationView(
    val id: String,
    val name: String = "",
    val state: String = "",
    val country: String? = null,
    val pageUrl: String? = null,
)

/** Un signalement (cf. ReportRequest cote serveur). */
@Serializable
data class ReportRequest(val reason: String, val comment: String)

/** Une publication vue par tous, pour la fiche du calque Communaute. */
@Serializable
data class PublicCommunityTrack(
    val id: String,
    val name: String = "",
    val description: String? = null,
    val discipline: String? = null,
    val author: String? = null,
    val lengthMeters: Int = 0,
    val ascentMeters: Int? = null,
    val descentMeters: Int? = null,
    val pageUrl: String? = null,
)

/** La fiche d'une trace publiee : la publication et son trace complet (FeatureCollection de lignes et de points). */
@Serializable
data class CommunityTrackDetail(val publication: PublicCommunityTrack, val geometry: JsonElement)

/** Le serveur a refuse : [status] HTTP et son code stable ("subscription_required", "outside_coverage"...). */
class PublicationRefusedException(val status: Int, val code: String?) : Exception("HTTP $status ${code.orEmpty()}")

/**
 * L'API de publication des traces, sous `/api/v1/publications`, independante de la synchronisation : on
 * publie sans l'avoir allumee. Meme session (`X-Auth-Token`) et meme version que le compte.
 *
 * Les erreurs : [java.io.IOException] quand le serveur ne repond pas, [PublicationRefusedException] quand il
 * refuse.
 */
class PublicationApi(
    private val baseUrl: String,
    private val appVersion: String,
    private val transport: BinaryTransport = UrlConnectionBinaryTransport,
) {
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    fun publish(token: String, request: PublishRequest): PublicationView =
        view(call("POST", "/api/v1/publications", token, body(request)))

    fun update(token: String, id: String, request: PublishRequest): PublicationView =
        view(call("PUT", "/api/v1/publications/$id", token, body(request)))

    fun withdraw(token: String, id: String) {
        call("DELETE", "/api/v1/publications/$id", token, null)
    }

    /** Le calque Communaute : toutes les traces publiees, en GeoJSON, une ligne allegee chacune. Sans compte. */
    fun community(): String =
        call("GET", "/api/v1/publications/community", null, null).body.toString(Charsets.UTF_8)

    /** La fiche d'une trace publiee : sa description, ses denivelees et son trace complet. Sans compte. */
    fun detail(id: String): CommunityTrackDetail =
        json.decodeFromString(CommunityTrackDetail.serializer(),
            call("GET", "/api/v1/publications/$id", null, null).body.toString(Charsets.UTF_8))

    /** Signaler une trace publiee ([reason] : COPYRIGHT, PRIVACY, WRONG ou OTHER). */
    fun report(token: String, id: String, reason: String, comment: String) {
        val body = json.encodeToString(ReportRequest.serializer(), ReportRequest(reason, comment)).toByteArray()
        call("POST", "/api/v1/publications/$id/reports", token, body)
    }

    private fun body(request: PublishRequest) =
        json.encodeToString(PublishRequest.serializer(), request).toByteArray()

    private fun view(response: BinaryResponse): PublicationView =
        json.decodeFromString(PublicationView.serializer(), response.body.toString(Charsets.UTF_8))

    private fun call(method: String, path: String, token: String?, body: ByteArray?): BinaryResponse {
        val headers = buildMap {
            put(AccountApi.VERSION_HEADER, appVersion)
            if (token != null) put(AccountApi.SESSION_HEADER, token)
            put("Accept", "application/json")
            if (body != null) put("Content-Type", "application/json")
        }
        val response = transport.send(method, baseUrl + path, headers, body)
        if (response.status !in 200..299) throw PublicationRefusedException(response.status, problemCode(response.body))
        return response
    }

    private fun problemCode(body: ByteArray): String? = try {
        json.parseToJsonElement(body.toString(Charsets.UTF_8)).jsonObject["code"]?.jsonPrimitive?.content
    } catch (_: IllegalArgumentException) {
        null
    }
}
