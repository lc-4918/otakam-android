package com.otakam.app.account

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Le compte tel que le serveur le montre. */
@Serializable
data class Account(
    val id: Long,
    val username: String,
    val email: String,
    val role: String = "USER",
    val hasPassword: Boolean = true,
) {
    val isAdmin: Boolean get() = role == "ADMIN"
}

/** Ce qu'une requete au serveur a donne. */
sealed interface ApiResult<out T> {
    data class Success<T>(val value: T, val sessionToken: String? = null) : ApiResult<T>

    /** Le serveur a refuse, avec son code stable ("authentication_failed", "recent_sign_in_required"...). */
    data class Refused(val status: Int, val code: String?) : ApiResult<Nothing>

    /** Pas de reponse : pas de reseau, serveur injoignable, delai depasse. */
    data object Offline : ApiResult<Nothing>
}

/**
 * Un echange HTTP, sans plus. Une interface pour que les tests rejouent les reponses du serveur sans
 * reseau.
 */
fun interface HttpTransport {
    /** @throws IOException si la requete n'aboutit pas du tout */
    fun send(method: String, url: String, headers: Map<String, String>, body: ByteArray?): HttpResponse
}

class HttpResponse(val status: Int, val headers: Map<String, String>, val body: String)

/**
 * L'API des comptes du serveur Otakam, sous `/api/v1`.
 *
 * La session voyage dans l'en-tete `X-Auth-Token`, jamais dans un cookie : le serveur la rend a la
 * connexion, l'application la renvoie a chaque requete. Chaque requete dit aussi la version de
 * l'application : trop ancienne, le serveur repond 426.
 */
class AccountApi(
    private val baseUrl: String,
    private val appVersion: String,
    private val transport: HttpTransport = UrlConnectionTransport,
) {
    private val json = Json { ignoreUnknownKeys = true }

    /** Les fournisseurs proposes par le serveur ("google", "apple"). */
    fun providers(): ApiResult<List<String>> =
        call("GET", "/api/v1/auth/providers", token = null, body = null) { json.decodeFromString(ListSerializer(String.serializer()), it) }

    /** La connexion par identifiant (pseudonyme ou adresse) et mot de passe. */
    fun signIn(login: String, password: String): ApiResult<Account> {
        val form = "login=${encode(login)}&password=${encode(password)}"
        return call("POST", "/api/v1/auth/login", token = null, body = form.toByteArray(),
            contentType = "application/x-www-form-urlencoded", parse = ::parseAccount)
    }

    /** La fin d'une connexion par Google ou Apple : le code recu au retour du navigateur, et le secret. */
    fun exchange(code: String, verifier: String): ApiResult<Account> {
        val body = """{"code":${quote(code)},"verifier":${quote(verifier)}}"""
        return call("POST", "/api/v1/auth/app/exchange", token = null, body = body.toByteArray(), parse = ::parseAccount)
    }

    fun me(token: String): ApiResult<Account> = call("GET", "/api/v1/me", token, body = null, parse = ::parseAccount)

    fun signOut(token: String): ApiResult<Unit> = call("POST", "/api/v1/auth/logout", token, body = null) { }

    /** @param password nul pour un compte sans mot de passe, qui doit alors s'etre connecte il y a peu */
    fun deleteAccount(token: String, password: String?): ApiResult<Unit> {
        val body = if (password == null) "{}" else """{"password":${quote(password)}}"""
        return call("DELETE", "/api/v1/me", token, body = body.toByteArray()) { }
    }

    /** L'adresse a ouvrir dans le navigateur pour se connecter par [provider]. */
    fun externalSignInUrl(provider: String, challenge: String, redirectUri: String): String =
        "$baseUrl/api/auth/app/${encode(provider)}?challenge=${encode(challenge)}&redirect_uri=${encode(redirectUri)}"

    /** Une page du site, pour ce que l'application ne fait pas elle-meme (inscription, mot de passe oublie). */
    fun sitePage(path: String): String = "$baseUrl$path"

    private fun parseAccount(body: String): Account = json.decodeFromString(body)

    private fun <T> call(
        method: String, path: String, token: String?, body: ByteArray?,
        contentType: String = "application/json", parse: (String) -> T,
    ): ApiResult<T> {
        val headers = buildMap {
            put(VERSION_HEADER, appVersion)
            put("Accept", "application/json")
            if (body != null) put("Content-Type", contentType)
            if (token != null) put(SESSION_HEADER, token)
        }
        val response = try {
            transport.send(method, baseUrl + path, headers, body)
        } catch (_: IOException) {
            return ApiResult.Offline
        }
        if (response.status !in 200..299) return ApiResult.Refused(response.status, problemCode(response.body))
        val value = try {
            parse(response.body)
        } catch (_: IllegalArgumentException) {
            return ApiResult.Refused(response.status, "unreadable_response")
        }
        return ApiResult.Success(value, response.headers.entries.firstOrNull { it.key.equals(SESSION_HEADER, true) }?.value)
    }

    private fun problemCode(body: String): String? = try {
        json.parseToJsonElement(body).jsonObject["code"]?.jsonPrimitive?.content
    } catch (_: IllegalArgumentException) {
        null
    }

    companion object {
        const val SESSION_HEADER = "X-Auth-Token"
        const val VERSION_HEADER = "X-Otakam-App-Version"

        private fun encode(text: String) = URLEncoder.encode(text, "UTF-8")
        private fun quote(text: String) = Json.encodeToString(String.serializer(), text)
    }
}

/** Le transport reel, par HttpURLConnection comme le reste de l'application (cf. TileHttp). */
object UrlConnectionTransport : HttpTransport {
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 20_000

    override fun send(method: String, url: String, headers: Map<String, String>, body: ByteArray?): HttpResponse {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = false
            useCaches = false
            requestMethod = method
            headers.forEach(::setRequestProperty)
            doOutput = body != null
        }
        try {
            body?.let { bytes -> connection.outputStream.use { it.write(bytes) } }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.use { it.readBytes().toString(Charsets.UTF_8) }.orEmpty()
            val responseHeaders = connection.headerFields.filterKeys { it != null }
                .mapValues { it.value.firstOrNull().orEmpty() }
            return HttpResponse(status, responseHeaders, text)
        } catch (failure: IOException) {
            connection.disconnect()
            throw failure
        }
    }
}
