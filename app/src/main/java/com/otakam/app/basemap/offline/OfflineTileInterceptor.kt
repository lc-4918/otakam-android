package com.otakam.app.basemap.offline

import com.otakam.app.basemap.OtakamTileUrls
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.zip.GZIPInputStream

/**
 * Le hors ligne du fond Otakam dans le client HTTP de la carte (TL-16).
 *
 * - Une tuile du fond (`/fond/xyz/<archive>/{z}/{x}/{y}`) presente dans une zone lisible est servie depuis le
 *   telephone, en ligne comme hors ligne : plus rapide, sans donnees mobiles.
 * - Le TileJSON d'une archive et les polices de la carte se lisent sur le reseau ; chaque reponse est gardee, et
 *   la copie sert quand le reseau manque. Sans eux, une zone n'afficherait rien hors ligne.
 *
 * A placer AVANT l'intercepteur du jeton : une tuile servie ici ne part pas sur le reseau.
 */
class OfflineTileInterceptor(
    private val store: OfflineZoneStore,
    private val copies: PublicFileCache,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val url = request.url.toString()
        OtakamTileUrls.tileOf(url)?.let { tile ->
            val bytes = store.tile(tile.archive, tile.z, tile.x, tile.y)
            if (bytes != null) return localResponse(request, plain(bytes), mediaTypeOf(tile.extension))
            return chain.proceed(request)
        }
        if (OtakamTileUrls.tileJsonArchiveOf(url) != null || isGlyphs(url)) return networkThenCopy(chain, request, url)
        return chain.proceed(request)
    }

    private fun networkThenCopy(chain: Interceptor.Chain, request: Request, url: String): Response {
        val response = try {
            chain.proceed(request)
        } catch (offline: IOException) {
            val copy = copies.read(url) ?: throw offline
            return localResponse(request, copy, mediaTypeOf(url.substringAfterLast('.')))
        }
        if (response.code != 200) return response
        val body = response.body ?: return response
        val bytes = body.bytes()
        copies.save(url, bytes)
        return response.newBuilder().body(bytes.toResponseBody(body.contentType())).build()
    }

    private fun localResponse(request: Request, bytes: ByteArray, mediaType: String) = Response.Builder()
        .request(request).protocol(Protocol.HTTP_1_1).code(200).message("OK")
        .header("Content-Type", mediaType)
        .body(bytes.toResponseBody(mediaType.toMediaType()))
        .build()

    /**
     * Les tuiles vectorielles sont gardees comme l'archive les donne, compressees en gzip. Sur le reseau, la
     * couche HTTP les decompresse avant MapLibre (Content-Encoding) : ici, c'est a nous de le faire.
     */
    private fun plain(bytes: ByteArray): ByteArray =
        if (bytes.size > 2 && bytes[0] == 0x1f.toByte() && bytes[1] == 0x8b.toByte()) {
            GZIPInputStream(bytes.inputStream()).use { it.readBytes() }
        } else {
            bytes
        }

    private fun mediaTypeOf(extension: String) = when (extension) {
        "mvt", "pbf" -> "application/x-protobuf"
        "png" -> "image/png"
        "jpg" -> "image/jpeg"
        "webp" -> "image/webp"
        "json" -> "application/json"
        else -> "application/octet-stream"
    }

    private fun isGlyphs(url: String) = url.contains("/fonts/") && url.substringBefore('?').endsWith(".pbf")
}

/** Des fichiers publics gardes par adresse : TileJSON du fond, polices. */
class PublicFileCache(private val directory: File) {
    fun read(url: String): ByteArray? = file(url).takeIf { it.isFile && it.length() > 0 }?.readBytes()

    fun save(url: String, bytes: ByteArray) {
        runCatching {
            directory.mkdirs()
            val target = file(url)
            val partial = File(directory, target.name + ".part")
            partial.writeBytes(bytes)
            if (!partial.renameTo(target)) partial.delete()
        }
    }

    private fun file(url: String): File {
        val digest = MessageDigest.getInstance("SHA-256").digest(url.toByteArray())
        return File(directory, digest.joinToString("") { "%02x".format(it) })
    }
}
