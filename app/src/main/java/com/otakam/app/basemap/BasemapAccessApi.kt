package com.otakam.app.basemap

import com.otakam.app.account.AccountApi
import com.otakam.app.account.ApiResult
import com.otakam.app.account.HttpTransport
import com.otakam.app.account.UrlConnectionTransport
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.IOException

/**
 * Ce que le serveur dit du droit au fond Otakam.
 *
 * @param access PREMIUM, TRIAL ou NONE
 * @param until la fin du droit (ISO 8601) ; nulle sans fin, ou sans droit
 * @param token le jeton de tuiles ; nul pour une simple question d'etat
 * @param zoneKeys la cle (base64) de chaque zone hors ligne demandee, avec le jeton seulement (TL-16)
 */
@Serializable
data class AccessGrant(
    val access: String = "NONE",
    val until: String? = null,
    val trialAvailable: Boolean = false,
    val token: String? = null,
    val tokenExpiresAt: String? = null,
    val zoneKeys: Map<String, String> = emptyMap(),
)

@Serializable
private data class ChallengeAnswer(val nonce: String)

/**
 * L'API du fond Otakam, `/api/v1/basemap`. Sans compte : l'identifiant de l'appareil voyage dans le corps.
 * Une session jointe (compte connecte) compte pour le compte premium.
 */
class BasemapAccessApi(
    private val baseUrl: String,
    private val appVersion: String,
    private val transport: HttpTransport = UrlConnectionTransport,
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun status(deviceId: String, session: String?): ApiResult<AccessGrant> =
        call("/status", """{"deviceId":${quote(deviceId)}}""", session) { json.decodeFromString(it) }

    /** Un defi a faire signer par Google (Play Integrity). */
    fun challenge(deviceId: String): ApiResult<String> =
        call("/challenge", """{"deviceId":${quote(deviceId)}}""", session = null) {
            json.decodeFromString<ChallengeAnswer>(it).nonce
        }

    fun startTrial(
        deviceId: String, nonce: String, integrityToken: String?, session: String?, zoneIds: List<String> = emptyList(),
    ): ApiResult<AccessGrant> =
        call("/trial", attested(deviceId, nonce, integrityToken, zoneIds), session) { json.decodeFromString(it) }

    /**
     * Un jeton de tuiles neuf ; [nonce] et [integrityToken] nuls pour un compte premium connecte. Les cles des
     * zones hors ligne [zoneIds] viennent avec lui.
     */
    fun token(
        deviceId: String, nonce: String?, integrityToken: String?, session: String?, zoneIds: List<String> = emptyList(),
    ): ApiResult<AccessGrant> =
        call("/token", attested(deviceId, nonce, integrityToken, zoneIds), session) { json.decodeFromString(it) }

    private fun attested(deviceId: String, nonce: String?, integrityToken: String?, zoneIds: List<String>): String =
        """{"deviceId":${quote(deviceId)},"nonce":${nonce?.let(::quote) ?: "null"},""" +
            """"integrityToken":${integrityToken?.let(::quote) ?: "null"},""" +
            """"zoneIds":[${zoneIds.joinToString(",") { quote(it) }}]}"""

    private fun <T> call(path: String, body: String, session: String?, parse: (String) -> T): ApiResult<T> {
        val headers = buildMap {
            put(AccountApi.VERSION_HEADER, appVersion)
            put("Accept", "application/json")
            put("Content-Type", "application/json")
            if (session != null) put(AccountApi.SESSION_HEADER, session)
        }
        val response = try {
            transport.send("POST", "$baseUrl/api/v1/basemap$path", headers, body.toByteArray())
        } catch (_: IOException) {
            return ApiResult.Offline
        }
        if (response.status !in 200..299) return ApiResult.Refused(response.status, problemCode(response.body))
        return try {
            ApiResult.Success(parse(response.body))
        } catch (_: IllegalArgumentException) {
            ApiResult.Refused(response.status, "unreadable_response")
        }
    }

    private fun problemCode(body: String): String? = try {
        json.parseToJsonElement(body).jsonObject["code"]?.jsonPrimitive?.content
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun quote(text: String) = Json.encodeToString(String.serializer(), text)
}
