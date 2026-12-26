package com.otakam.app.map

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.DisplayMetrics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/** Une icone d'un fond vectoriel. [sdf] : une forme que le style recolorie. */
class BasemapIcon(val name: String, val bitmap: Bitmap, val sdf: Boolean)

/** Un fichier recu. [validator] : son ETag, qui permet de demander plus tard s'il a change ; vide si le serveur n'en donne pas. */
internal class DownloadedFile(val bytes: ByteArray, val validator: String)

/**
 * Les styles des fonds vectoriels et leurs planches d'icones, gardes sur disque : MapLibre ne charge plus ces
 * styles lui-meme (cf. [BasemapLayers]), et sans cette copie un fond vectoriel serait gris hors connexion.
 *
 * La copie s'affiche tout de suite ; le serveur est interroge en tache de fond, et un style republie remplace la
 * copie pour l'affichage suivant.
 */
object VectorStyleStore {
    /** Le dossier des copies, donne au demarrage (cf. OtakamApp). Null : rien n'est garde. */
    @Volatile var directory: File? = null

    /** Le telechargement, remplace dans les tests. Recoit l'ETag de la copie ; null si elle est toujours a jour. */
    internal var download: (address: String, validator: String) -> DownloadedFile? = ::downloadOverHttp

    /** La ou partent les verifications, remplace dans les tests. */
    internal var backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Quand chaque adresse a ete verifiee depuis le lancement de l'application. */
    internal val lastCheckTimes = ConcurrentHashMap<String, Long>()
    private val checksInProgress = ConcurrentHashMap.newKeySet<String>()

    private const val TimeoutMs = 10_000
    private const val CheckIntervalMs = 3600L * 1000

    /** Sans ETag, verifier c'est tout retelecharger : la copie sert alors sept jours. */
    private const val UnverifiableFreshMs = 7L * 24 * 3600 * 1000

    private fun downloadOverHttp(address: String, validator: String): DownloadedFile? {
        val connection = URL(address).openConnection().apply {
            connectTimeout = TimeoutMs
            readTimeout = TimeoutMs
            if (validator.isNotEmpty()) setRequestProperty("If-None-Match", validator)
        }
        if ((connection as? HttpURLConnection)?.responseCode == HttpURLConnection.HTTP_NOT_MODIFIED) return null
        val bytes = connection.getInputStream().use { it.readBytes() }
        return DownloadedFile(bytes, connection.getHeaderField("ETag").orEmpty())
    }

    /** Le style de cette adresse ; null s'il est injoignable et qu'aucune copie n'existe. */
    suspend fun style(url: String): JSONObject? = withContext(Dispatchers.IO) { read(url) { JSONObject(String(it)) } }

    /** Les icones de la planche [spriteUrl], en double definition ; vide si elle est injoignable. */
    suspend fun icons(spriteUrl: String): List<BasemapIcon> = withContext(Dispatchers.IO) {
        val index = read(spriteFile(spriteUrl, "json")) { JSONObject(String(it)) } ?: return@withContext emptyList()
        val sheet = read(spriteFile(spriteUrl, "png")) { BitmapFactory.decodeByteArray(it, 0, it.size)!! }
            ?: return@withContext emptyList()
        cut(index, sheet)
    }

    /** L'adresse d'un fichier de la planche : le suffixe passe avant les parametres (une cle, par exemple). */
    internal fun spriteFile(spriteUrl: String, extension: String): String {
        val path = spriteUrl.substringBefore('?')
        return "$path@2x.$extension" + spriteUrl.removePrefix(path)
    }

    internal fun cut(index: JSONObject, sheet: Bitmap): List<BasemapIcon> =
        index.keys().asSequence().mapNotNull { name ->
            runCatching {
                val icon = index.getJSONObject(name)
                val bitmap = Bitmap.createBitmap(
                    sheet, icon.getInt("x"), icon.getInt("y"), icon.getInt("width"), icon.getInt("height"),
                )
                // MapLibre deduit l'echelle de l'icone de la densite de l'image.
                bitmap.density = (icon.optDouble("pixelRatio", 1.0) * DisplayMetrics.DENSITY_DEFAULT).toInt()
                BasemapIcon(name, bitmap, icon.optBoolean("sdf"))
            }.getOrNull()
        }.toList()

    /** La copie, verifiee en tache de fond, sinon le reseau. Un contenu illisible n'est jamais garde. */
    private fun <T> read(url: String, parse: (ByteArray) -> T): T? {
        val copy = directory?.let { File(it, "${Integer.toHexString(url.hashCode())}_${url.length}") }
        val content = copy?.takeIf { it.length() > 0 }?.let { runCatching { parse(it.readBytes()) }.getOrNull() }
        if (copy == null || content == null) return runCatching { fetch(url, copy, validator = "", parse) }.getOrNull()
        checkInBackground(url, copy, parse)
        return content
    }

    /** Telecharge [url] et remplace [copy] ; null si le serveur la dit a jour. Leve une erreur si c'est injoignable ou illisible. */
    private fun <T> fetch(url: String, copy: File?, validator: String, parse: (ByteArray) -> T): T? {
        val file = download(url, validator)
        val content = file?.let { parse(it.bytes) }
        if (file != null && copy != null) runCatching {
            // Le contenu d'abord : interrompu entre les deux, l'ancien ETag fait seulement retelecharger.
            save(copy, file.bytes)
            save(validatorFile(copy), file.validator.toByteArray())
        }
        lastCheckTimes[url] = System.currentTimeMillis()
        return content
    }

    private fun <T> checkInBackground(url: String, copy: File, parse: (ByteArray) -> T) {
        val now = System.currentTimeMillis()
        if (now - (lastCheckTimes[url] ?: 0L) < CheckIntervalMs) return
        // Null : une copie d'avant les ETag, a verifier sans attendre.
        val validator = runCatching { validatorFile(copy).readText() }.getOrNull()
        if (validator == "" && now - copy.lastModified() < UnverifiableFreshMs) return
        if (!checksInProgress.add(url)) return
        backgroundScope.launch {
            try {
                runCatching { fetch(url, copy, validator.orEmpty(), parse) }
            } finally {
                checksInProgress.remove(url)
            }
        }
    }

    private fun validatorFile(copy: File) = File(copy.path + ".etag")

    private fun save(copy: File, bytes: ByteArray) {
        copy.parentFile?.mkdirs()
        val partial = File.createTempFile(copy.name, ".part", copy.parentFile)
        partial.writeBytes(bytes)
        if (!partial.renameTo(copy)) {
            partial.delete()
            throw IOException("copie impossible : ${copy.name}")
        }
    }
}
