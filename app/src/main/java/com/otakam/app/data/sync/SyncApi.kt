package com.otakam.app.data.sync

import com.otakam.app.account.AccountApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

// ---------- ce que l'application et le serveur s'echangent (cf. SyncMessages cote serveur) ----------

/** Une valeur et sa date de modification, a l'horloge de l'appareil (ISO 8601). */
@Serializable
data class WireField(val value: String? = null, val at: String)

/** Le parent (null : la racine) et la cle d'ordre. */
@Serializable
data class WirePosition(val parentId: String? = null, val sortKey: String? = null, val at: String)

/** Le trace, et la version du serveur dont l'appareil est parti (null s'il n'en a jamais recu). */
@Serializable
data class WireGeometry(val baseVersion: Int? = null, val document: JsonElement, val at: String)

/** Un noeud cree, modifie ou supprime sur l'appareil. Seuls les champs presents changent. */
@Serializable
data class WireChange(
    val id: String,
    val kind: String,
    val createdAt: String? = null,
    val source: String? = null,
    val name: WireField? = null,
    val position: WirePosition? = null,
    val color: WireField? = null,
    val description: WireField? = null,
    val link: WireField? = null,
    val profile: WireField? = null,
    val geometry: WireGeometry? = null,
    val deletedAt: String? = null,
)

@Serializable
data class PushRequest(
    val deviceTime: String,
    val installationId: String,
    val initial: Boolean,
    val changes: List<WireChange>,
)

/** Le sort d'un changement : OK, DELETED (supprime sur le compte) ou REJECTED ([code]). */
@Serializable
data class WireResult(
    val id: String,
    val status: String,
    val code: String? = null,
    val geometryVersion: Int? = null,
    val geometryKept: Boolean? = null,
)

@Serializable
data class PushResponse(val serverTime: String, val results: List<WireResult> = emptyList())

/** Un noeud du compte. [profile] : celui de l'application, "none" pour aucun, null s'il vient du site. */
@Serializable
data class WireNode(
    val id: String,
    val kind: String,
    val parentId: String? = null,
    val sortKey: String? = null,
    val name: String = "",
    val color: String? = null,
    val description: String? = null,
    val link: String? = null,
    val discipline: String? = null,
    val profile: String? = null,
    val source: String? = null,
    val createdAt: String? = null,
    val deletedAt: String? = null,
    val revision: Long = 0,
    val fieldDates: Map<String, String> = emptyMap(),
    val geometryVersion: Int? = null,
)

@Serializable
data class PullResponse(
    val serverTime: String,
    val revision: Long,
    val more: Boolean = false,
    val resetRequired: Boolean = false,
    val nodes: List<WireNode> = emptyList(),
)

/** Le droit a la synchronisation, et la place prise par les photos du compte. */
@Serializable
data class SyncStatusResponse(
    val entitled: Boolean,
    val until: String? = null,
    val photoBytes: Long = 0,
    val photoQuota: Long = 0,
)

@Serializable
data class PhotoList(val sha256: List<String>)

/** Un trace recu : son GeoJSON et sa version. */
class ReceivedGeometry(val geoJson: String, val version: Int)

// ---------- les echanges ----------

/** Une reponse du serveur, sans plus. */
class BinaryResponse(val status: Int, val headers: Map<String, String>, val body: ByteArray) {
    fun header(name: String): String? = headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value
}

/** Un echange HTTP en octets. Une interface pour que les tests rejouent un serveur sans reseau. */
fun interface BinaryTransport {
    /** @throws IOException si la requete n'aboutit pas du tout */
    fun send(method: String, url: String, headers: Map<String, String>, body: ByteArray?): BinaryResponse
}

/** Le serveur a refuse : [status] HTTP et son code stable ("subscription_required", "daily_limit"...). */
class SyncRefusedException(val status: Int, val code: String?) : Exception("HTTP $status ${code.orEmpty()}")

/**
 * L'API de synchronisation des parcours, sous `/api/v1/sync`.
 *
 * Les lots et les traces voyagent compresses en gzip dans les deux sens. Toute requete porte la session
 * (`X-Auth-Token`) et la version de l'application, comme celles du compte (cf. AccountApi).
 *
 * Les erreurs : [IOException] quand le serveur ne repond pas, [SyncRefusedException] quand il refuse.
 */
class SyncApi(
    private val baseUrl: String,
    private val appVersion: String,
    private val transport: BinaryTransport = UrlConnectionBinaryTransport,
) {
    internal val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    fun status(token: String): SyncStatusResponse =
        json.decodeFromString(text(call("GET", "/api/v1/sync/status", token)))

    fun push(token: String, request: PushRequest): PushResponse {
        val body = gzip(json.encodeToString(PushRequest.serializer(), request).toByteArray())
        val response = call("POST", "/api/v1/sync", token, body, contentType = "application/json", gzipped = true)
        return json.decodeFromString(text(response))
    }

    fun pull(token: String, since: Long, limit: Int = PULL_LIMIT): PullResponse =
        json.decodeFromString(text(call("GET", "/api/v1/sync?since=$since&limit=$limit", token)))

    fun geometry(token: String, id: String): ReceivedGeometry {
        val response = call("GET", "/api/v1/sync/geometries/$id", token)
        val version = response.header("X-Geometry-Version")?.toIntOrNull()
            ?: throw SyncRefusedException(response.status, "unreadable_response")
        return ReceivedGeometry(text(response), version)
    }

    /** Parmi [sha256], les photos que le compte n'a pas encore. */
    fun missingPhotos(token: String, sha256: List<String>): List<String> {
        if (sha256.isEmpty()) return emptyList()
        val body = json.encodeToString(PhotoList.serializer(), PhotoList(sha256)).toByteArray()
        return json.decodeFromString<PhotoList>(
            text(call("POST", "/api/v1/sync/photos/missing", token, body, contentType = "application/json"))).sha256
    }

    fun putPhoto(token: String, sha256: String, jpeg: ByteArray) {
        call("PUT", "/api/v1/sync/photos/$sha256", token, jpeg, contentType = "image/jpeg")
    }

    /** La photo, ou null si le compte ne l'a pas (envoi refuse par le quota, par exemple). */
    fun photo(token: String, sha256: String): ByteArray? = try {
        call("GET", "/api/v1/sync/photos/$sha256", token).body
    } catch (refused: SyncRefusedException) {
        if (refused.status == 404) null else throw refused
    }

    private fun call(
        method: String, path: String, token: String, body: ByteArray? = null,
        contentType: String? = null, gzipped: Boolean = false,
    ): BinaryResponse {
        val headers = buildMap {
            put(AccountApi.VERSION_HEADER, appVersion)
            put(AccountApi.SESSION_HEADER, token)
            put("Accept-Encoding", "gzip")
            if (contentType != null) put("Content-Type", contentType)
            if (gzipped) put("Content-Encoding", "gzip")
        }
        val response = transport.send(method, baseUrl + path, headers, body)
        val decoded = if (response.header("Content-Encoding").equals("gzip", ignoreCase = true)) {
            BinaryResponse(response.status, response.headers, gunzip(response.body))
        } else {
            response
        }
        if (decoded.status !in 200..299) throw SyncRefusedException(decoded.status, problemCode(decoded.body))
        return decoded
    }

    private fun text(response: BinaryResponse) = response.body.toString(Charsets.UTF_8)

    private fun problemCode(body: ByteArray): String? = try {
        json.parseToJsonElement(body.toString(Charsets.UTF_8)).jsonObject["code"]?.jsonPrimitive?.content
    } catch (_: IllegalArgumentException) {
        null
    }

    companion object {
        const val PULL_LIMIT = 500

        fun gzip(bytes: ByteArray): ByteArray {
            val out = ByteArrayOutputStream()
            GZIPOutputStream(out).use { it.write(bytes) }
            return out.toByteArray()
        }

        fun gunzip(bytes: ByteArray): ByteArray = GZIPInputStream(ByteArrayInputStream(bytes)).use { it.readBytes() }
    }
}

/** Le transport reel, par HttpURLConnection. Plus patient que celui du compte : un lot peut etre gros. */
object UrlConnectionBinaryTransport : BinaryTransport {
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 120_000

    override fun send(method: String, url: String, headers: Map<String, String>, body: ByteArray?): BinaryResponse {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = false
            useCaches = false
            requestMethod = method
            headers.forEach(::setRequestProperty)
            doOutput = body != null
            if (body != null) setFixedLengthStreamingMode(body.size)
        }
        try {
            body?.let { bytes -> connection.outputStream.use { it.write(bytes) } }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val bytes = stream?.use { it.readBytes() } ?: ByteArray(0)
            val responseHeaders = connection.headerFields.filterKeys { it != null }
                .mapValues { it.value.firstOrNull().orEmpty() }
            return BinaryResponse(status, responseHeaders, bytes)
        } finally {
            connection.disconnect()
        }
    }
}
