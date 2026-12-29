package com.otakam.app.basemap.offline

import com.otakam.app.basemap.OtakamBasemap
import com.otakam.app.basemap.OtakamTileUrls
import com.otakam.app.basemap.ZoneGrant
import com.otakam.app.data.repo.LayerGeoJson
import com.otakam.app.domain.model.TrackPoint
import com.otakam.app.map.BasemapLayers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

/** Pourquoi une zone du fond n'a pas pu etre estimee ou telechargee. */
enum class ZoneFailure { NOT_ENTITLED, TOO_LARGE, OFFLINE, FAILED }

/** Ce que pese une zone, toutes archives comprises, et le plafond d'une zone. */
data class ZoneEstimate(val tiles: Long, val bytes: Long, val maxBytes: Long) {
    val tooLarge: Boolean get() = bytes > maxBytes
}

sealed interface ZoneResult<out T> {
    data class Done<T>(val value: T) : ZoneResult<T>
    data class Failed(val reason: ZoneFailure) : ZoneResult<Nothing>
}

/** Un rectangle en degres. */
data class ZoneBbox(val west: Double, val south: Double, val east: Double, val north: Double)

/** La bande le long d'une trace, a [radiusM] metres de chaque cote. [points] en (lon, lat). */
data class ZoneCorridor(val points: List<Pair<Double, Double>>, val radiusM: Double) {
    /**
     * Les points a envoyer : une trace enregistree en compte des dizaines de milliers, et quelques dizaines de
     * metres ne changent rien a une bande d'un kilometre. Le serveur en refuse plus de [MAX_POINTS].
     */
    fun simplifiedPoints(): List<Pair<Double, Double>> {
        val track = points.map { (lon, lat) -> TrackPoint(lon = lon, lat = lat) }
        var tolerance = radiusM * TOLERANCE_SHARE
        var kept = LayerGeoJson.simplifyKeep(track, tolerance)
        while (kept.count { it } > MAX_POINTS) {
            tolerance *= 2
            kept = LayerGeoJson.simplifyKeep(track, tolerance)
        }
        return points.filterIndexed { index, _ -> kept[index] }
    }

    companion object {
        const val MAX_POINTS = 5_000
        private const val TOLERANCE_SHARE = 0.02
    }
}

/**
 * Ce qu'une zone du fond Otakam emporte, tire du style publie : ses archives, les TileJSON des sources
 * vectorielles, et les polices de ses textes (sans elles, rien ne s'ecrit hors ligne).
 */
data class OtakamOfflinePlan(val archives: List<String>, val prefetch: List<String>) {
    companion object {
        /** Les plages de caracteres des langues d'Europe : latin, latin etendu, grec, cyrillique, ponctuation. */
        private val GLYPH_RANGES = listOf("0-255", "256-511", "512-767", "768-1023", "1024-1279", "8192-8447")

        fun of(style: JSONObject): OtakamOfflinePlan {
            val sources = style.optJSONObject("sources") ?: JSONObject()
            val archives = mutableListOf<String>()
            val prefetch = mutableListOf<String>()
            sources.keys().forEach { id ->
                val source = sources.getJSONObject(id)
                val archive = OtakamTileUrls.archiveOf(source.optString("url")) ?: return@forEach
                archives += archive.name
                if (source.optString("type") == "vector") prefetch += archive.tileJson
            }
            val fontStacks = mutableSetOf<String>()
            val layers = style.optJSONArray("layers") ?: JSONArray()
            for (index in 0 until layers.length()) {
                val font = layers.getJSONObject(index).optJSONObject("layout")?.opt("text-font") as? JSONArray ?: continue
                // Une liste de noms seulement : une expression (["literal", ...], ["step", ...]) se lit a l'affichage.
                if ((0 until font.length()).all { font.opt(it) is String } && font.length() > 0) {
                    fontStacks += (0 until font.length()).joinToString(",") { font.getString(it) }
                }
            }
            for (stack in fontStacks.sorted()) {
                val encoded = URLEncoder.encode(stack, "UTF-8").replace("+", "%20")
                GLYPH_RANGES.forEach { range ->
                    prefetch += BasemapLayers.GLYPHS_URL.replace("{fontstack}", encoded).replace("{range}", range)
                }
            }
            return OtakamOfflinePlan(archives.distinct(), prefetch)
        }
    }
}

/** Une lecture HTTP en flux, remplacee dans les tests. */
fun interface ZoneHttp {
    /** [read] lit le corps d'une reponse 2xx ; le statut est rendu dans tous les cas. @throws IOException sans reponse */
    fun post(url: String, headers: Map<String, String>, body: String, read: (InputStream) -> Unit): Int
}

object UrlConnectionZoneHttp : ZoneHttp {
    override fun post(url: String, headers: Map<String, String>, body: String, read: (InputStream) -> Unit): Int {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 120_000
            instanceFollowRedirects = false
            useCaches = false
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            headers.forEach(::setRequestProperty)
        }
        try {
            connection.outputStream.use { it.write(body.toByteArray()) }
            val status = connection.responseCode
            if (status in 200..299) connection.inputStream.use(read) else connection.errorStream?.close()
            return status
        } finally {
            connection.disconnect()
        }
    }
}

/**
 * Le telechargement d'une zone hors ligne du fond Otakam (TL-16) : estimation par le serveur, cle de la zone
 * demandee avec un jeton, tuiles de chaque archive chiffrees au fil de l'eau, puis TileJSON et polices gardes.
 * Rien n'est visible avant la fin : une zone interrompue ne laisse rien.
 */
class OfflineZoneDownloader(
    private val serverUrl: String,
    private val token: () -> String?,
    private val zoneGrant: suspend (String) -> ZoneGrant?,
    private val store: OfflineZoneStore,
    /** Lit chaque adresse par le client de la carte, qui en garde la copie (cf. [OfflineTileInterceptor]). */
    private val prefetch: suspend (String) -> Unit,
    private val http: ZoneHttp = UrlConnectionZoneHttp,
    private val nowMs: () -> Long = System::currentTimeMillis,
) {
    /** [corridor] limite la zone a la bande le long d'une trace, null pour tout le rectangle. [zoomLevels] : les niveaux emportes. */
    suspend fun estimate(
        archives: List<String>, bbox: ZoneBbox, corridor: ZoneCorridor? = null,
        zoomLevels: IntRange = OtakamBasemap.ZOOM_LEVELS,
    ): ZoneResult<ZoneEstimate> = withContext(Dispatchers.IO) {
        val bearer = token() ?: return@withContext ZoneResult.Failed(ZoneFailure.NOT_ENTITLED)
        var body: String? = null
        val status = try {
            http.post("${base()}/estimate", headers(bearer), requestBody(archives, bbox, corridor, zoomLevels)) { body = it.readBytes().toString(Charsets.UTF_8) }
        } catch (_: IOException) {
            return@withContext ZoneResult.Failed(ZoneFailure.OFFLINE)
        }
        val failure = failureOf(status)
        if (failure != null) return@withContext ZoneResult.Failed(failure)
        try {
            val json = JSONObject(body.orEmpty())
            ZoneResult.Done(ZoneEstimate(json.getLong("tiles"), json.getLong("bytes"), json.getLong("maxBytes")))
        } catch (_: org.json.JSONException) {
            ZoneResult.Failed(ZoneFailure.FAILED)
        }
    }

    /**
     * Telecharge la zone. [onProgress] recoit les tuiles recues sur [totalTiles] (celles de l'estimation).
     * Annulable : la coroutine annulee, rien ne reste.
     */
    suspend fun download(
        name: String, plan: OtakamOfflinePlan, bbox: ZoneBbox, estimate: ZoneEstimate,
        corridor: ZoneCorridor? = null, zoomLevels: IntRange = OtakamBasemap.ZOOM_LEVELS, onProgress: (done: Long) -> Unit,
    ): ZoneResult<OfflineZone> = withContext(Dispatchers.IO) {
        if (estimate.tooLarge) return@withContext ZoneResult.Failed(ZoneFailure.TOO_LARGE)
        val zoneId = UUID.randomUUID().toString()
        val grant = zoneGrant(zoneId) ?: return@withContext ZoneResult.Failed(
            if (token() == null) ZoneFailure.NOT_ENTITLED else ZoneFailure.OFFLINE,
        )
        val job = currentCoroutineContext()[Job]
        var done = 0L
        try {
            val writer = store.writer(zoneId, grant.key)
            val outcome = writer.use {
                for (archive in plan.archives) {
                    val bearer = token() ?: return@use ZoneFailure.NOT_ENTITLED
                    val status = try {
                        http.post("${base()}/zone", headers(bearer), requestBody(listOf(archive), bbox, corridor, zoomLevels)) { input ->
                            ZoneStreamReader.read(input) { z, x, y, bytes ->
                                if (job?.isActive == false) throw CancellationException()
                                writer.put(archive, z, x, y, bytes)
                                onProgress(++done)
                            }
                        }
                    } catch (_: IOException) {
                        return@use ZoneFailure.OFFLINE
                    }
                    failureOf(status)?.let { return@use it }
                }
                null
            }
            if (outcome != null) {
                store.discard(zoneId)
                return@withContext ZoneResult.Failed(outcome)
            }
            // Les TileJSON et les polices : au mieux, une zone sans eux s'afficherait encore en ligne.
            plan.prefetch.forEach { url -> runCatching { prefetch(url) } }
            val zone = OfflineZone(
                id = zoneId, name = name, west = bbox.west, south = bbox.south, east = bbox.east, north = bbox.north,
                createdAtMs = nowMs(), bytes = writer.bytes, tiles = writer.tiles, archives = plan.archives,
                validUntilMs = grant.validUntilMs, wrappedKey = null,
            )
            store.commit(zone, grant.key)
            ZoneResult.Done(store.zones.value.first { it.id == zoneId })
        } catch (cancelled: CancellationException) {
            store.discard(zoneId)
            throw cancelled
        } catch (failure: Exception) {
            store.discard(zoneId)
            ZoneResult.Failed(ZoneFailure.FAILED)
        }
    }

    private fun base() = "${serverUrl.trimEnd('/')}/api/v1/basemap/offline"

    private fun headers(bearer: String) = mapOf("Authorization" to "Bearer $bearer")

    private fun failureOf(status: Int): ZoneFailure? = when {
        status in 200..299 -> null
        status == 401 || status == 403 -> ZoneFailure.NOT_ENTITLED
        status == 413 -> ZoneFailure.TOO_LARGE
        else -> ZoneFailure.FAILED
    }

    private fun requestBody(archives: List<String>, bbox: ZoneBbox, corridor: ZoneCorridor?, zoomLevels: IntRange): String {
        val body = JSONObject().put("archives", JSONArray(archives))
            .put("west", bbox.west).put("south", bbox.south).put("east", bbox.east).put("north", bbox.north)
            .put("minZoom", zoomLevels.first).put("maxZoom", zoomLevels.last)
        // Une trace d'un seul point n'a pas de bande : le rectangle la couvre.
        val track = corridor?.simplifiedPoints()?.takeIf { it.size >= 2 } ?: return body.toString()
        return body.put("radiusMeters", corridor.radiusM)
            .put("track", JSONArray(track.map { (lon, lat) -> JSONArray(listOf(rounded(lon), rounded(lat))) })).toString()
    }

    /** Cinq decimales, soit un metre : le reste alourdirait l'envoi pour rien. */
    private fun rounded(degrees: Double): Double = Math.round(degrees * 1e5) / 1e5
}
