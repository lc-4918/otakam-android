package com.otakam.app.account

import java.io.FilterOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Une lecture HTTP dont le corps passe directement dans un fichier : l'archive des donnees du compte peut
 * peser plusieurs gigaoctets avec les photos des points (TM-24), elle ne tient pas en memoire.
 *
 * Une interface pour que les tests rejouent un serveur sans reseau.
 */
fun interface DownloadTransport {
    /**
     * Ouvre [url] ; si le serveur repond 2xx, son corps est copie dans le flux que rend [openSink], ouvert
     * a ce moment-la seulement (un refus ne touche pas au fichier).
     *
     * @throws IOException si la requete ou la lecture echoue
     * @throws ArchiveWriteException si l'ecriture dans le fichier echoue
     */
    fun download(url: String, headers: Map<String, String>, openSink: () -> OutputStream): DownloadResponse
}

/** Le statut, et le corps d'un refus (vide apres un succes : il est dans le fichier). */
class DownloadResponse(val status: Int, val errorBody: ByteArray, val bytesWritten: Long)

/** L'ecriture dans le fichier choisi a echoue : la faute n'est pas au serveur ni au reseau. */
class ArchiveWriteException(cause: Throwable) : Exception(cause)

/**
 * Copie [input] dans le flux de [openSink], en distinguant une ecriture ratee ([ArchiveWriteException])
 * d'une lecture ratee (IOException).
 */
fun copyToSink(input: InputStream, openSink: () -> OutputStream): Long {
    val sink = try {
        openSink()
    } catch (failure: IOException) {
        throw ArchiveWriteException(failure)
    } catch (failure: SecurityException) {
        throw ArchiveWriteException(failure)
    }
    var written = 0L
    WriteGuard(sink).use { guarded ->
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            guarded.write(buffer, 0, read)
            written += read
        }
    }
    return written
}

/** Traduit les erreurs d'ecriture en [ArchiveWriteException]. */
private class WriteGuard(sink: OutputStream) : FilterOutputStream(sink) {
    override fun write(bytes: ByteArray, offset: Int, length: Int) = guard { out.write(bytes, offset, length) }
    override fun flush() = guard { out.flush() }
    override fun close() = guard { out.close() }

    private inline fun guard(block: () -> Unit) {
        try {
            block()
        } catch (failure: IOException) {
            throw ArchiveWriteException(failure)
        }
    }
}

/** Le transport reel, par HttpURLConnection, sans limite de duree totale : seul un silence de 2 min coupe. */
object UrlConnectionDownloadTransport : DownloadTransport {
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 120_000

    override fun download(url: String, headers: Map<String, String>, openSink: () -> OutputStream): DownloadResponse {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = false
            useCaches = false
            headers.forEach(::setRequestProperty)
        }
        try {
            val status = connection.responseCode
            if (status !in 200..299) {
                val body = connection.errorStream?.use { it.readBytes() } ?: ByteArray(0)
                return DownloadResponse(status, body, 0)
            }
            val written = connection.inputStream.use { copyToSink(it, openSink) }
            return DownloadResponse(status, ByteArray(0), written)
        } finally {
            connection.disconnect()
        }
    }
}
