package com.otakam.app.feedback

import com.otakam.app.account.AccountApi
import com.otakam.app.account.ApiResult
import com.otakam.app.account.HttpTransport
import com.otakam.app.account.UrlConnectionTransport
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.IOException

enum class FeedbackKind { BUG, SUGGESTION }

/** Un bug ou une suggestion (cf. FeedbackRequest cote serveur). [screenshots] : des JPEG en base64. */
@Serializable
data class FeedbackMessage(
    val kind: FeedbackKind,
    val title: String,
    val description: String,
    val screenshots: List<String>,
    val appVersion: String,
    val system: String,
    val device: String,
    val language: String,
    val theme: String,
    /** Les parametres de l'application (cf. [FeedbackSettings]), pour un bug seulement. */
    val settings: JsonObject?,
)

/**
 * Le theme tel que l'issue le dit, en francais comme le reste de ses details. "system" ne dit pas ce qu'on a
 * sous les yeux : le theme de l'appareil suit entre parentheses.
 */
fun feedbackTheme(themePreference: String, systemDark: Boolean): String = when (themePreference) {
    "light" -> "clair"
    "dark" -> "sombre"
    else -> if (systemDark) "système (sombre)" else "système (clair)"
}

/** L'issue publiee, et son adresse. */
@Serializable
data class PublishedFeedback(val number: Int, val url: String)

/**
 * L'envoi d'un bug ou d'une suggestion, sans compte. Le serveur en fait une issue du depot : l'application ne
 * parle pas a GitHub elle-meme, il lui faudrait embarquer un jeton que n'importe qui lirait dans l'APK.
 */
class FeedbackApi(
    private val baseUrl: String,
    private val appVersion: String,
    private val transport: HttpTransport = UrlConnectionTransport,
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun send(message: FeedbackMessage): ApiResult<PublishedFeedback> {
        val headers = mapOf(
            AccountApi.VERSION_HEADER to appVersion,
            "Accept" to "application/json",
            "Content-Type" to "application/json",
        )
        val body = json.encodeToString(FeedbackMessage.serializer(), message).toByteArray()
        val response = try {
            transport.send("POST", "$baseUrl/api/v1/feedback", headers, body)
        } catch (_: IOException) {
            return ApiResult.Offline
        }
        if (response.status !in 200..299) return ApiResult.Refused(response.status, problemCode(response.body))
        return try {
            ApiResult.Success(json.decodeFromString(PublishedFeedback.serializer(), response.body))
        } catch (_: IllegalArgumentException) {
            ApiResult.Refused(response.status, "unreadable_response")
        }
    }

    private fun problemCode(body: String): String? = try {
        json.parseToJsonElement(body).jsonObject["code"]?.jsonPrimitive?.content
    } catch (_: IllegalArgumentException) {
        null
    }
}
