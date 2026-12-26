package com.otakam.app.data.sync

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import com.otakam.app.data.repo.LocalImagePath
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlin.math.max

/** Reduit une photo pour l'envoi ; null si le fichier ne se lit pas comme une image. */
fun interface PhotoCompressor {
    fun compress(source: File): ByteArray?
}

/**
 * Les photos des points, entre le telephone et le compte.
 *
 * Dans le GeoJSON d'une couche, une photo est `{"__t":"image","path":...}`. Le chemin local ne veut rien
 * dire ailleurs : a l'envoi, il devient `otakam-photo:<sha256>`, l'empreinte de la copie reduite (2048 px,
 * JPEG 80) que le serveur garde. A la reception, l'inverse : la photo est telechargee si besoin et rangee
 * dans le dossier des images sous `otakam_<sha256>.jpg`. Le fichier local de la couche garde ses chemins.
 *
 * La copie reduite d'une photo locale est gardee dans le meme dossier, et son empreinte notee
 * ([SyncStore.photoHash]) : une photo ne se reduit qu'une fois, meme renvoyee cent fois.
 */
class SyncPhotos(
    private val imagesDirectory: File,
    private val store: SyncStore,
    private val compressor: PhotoCompressor,
) {
    /** La copie gardee de la photo d'empreinte [sha256]. */
    fun file(sha256: String) = File(imagesDirectory, "$FILE_PREFIX$sha256.jpg")

    /** Le document a envoyer, et les empreintes des photos qu'il cite. */
    fun outgoing(document: JsonElement): Pair<JsonElement, Set<String>> {
        val cited = linkedSetOf<String>()
        val rewritten = mapImagePaths(document) { path ->
            val sha256 = hashOf(path) ?: return@mapImagePaths path
            cited += sha256
            REFERENCE_PREFIX + sha256
        }
        return rewritten to cited
    }

    /**
     * Le document recu, ses photos ramenees a des chemins locaux. [fetch] telecharge une photo absente ;
     * null (le compte ne l'a pas) laisse la reference telle quelle : le point dira "image introuvable".
     *
     * @throws IOException si le telechargement n'aboutit pas : le trace sera repris au passage suivant
     */
    fun incoming(document: JsonElement, fetch: (String) -> ByteArray?): JsonElement =
        mapImagePaths(document) { path ->
            if (!path.startsWith(REFERENCE_PREFIX)) return@mapImagePaths path
            val sha256 = path.removePrefix(REFERENCE_PREFIX)
            if (!isSha256(sha256)) return@mapImagePaths path
            val local = file(sha256)
            if (!local.isFile) {
                val bytes = fetch(sha256) ?: return@mapImagePaths path
                if (sha256Of(bytes) != sha256) return@mapImagePaths path
                val partial = File(imagesDirectory, local.name + ".part")
                imagesDirectory.mkdirs()
                partial.writeBytes(bytes)
                if (!partial.renameTo(local)) throw IOException("rename ${local.name}")
            }
            local.absolutePath
        }

    /** L'empreinte de la copie envoyee pour [path] ; null pour une adresse web ou un fichier introuvable. */
    private fun hashOf(path: String): String? {
        if (path.isBlank() || path.startsWith("http://") || path.startsWith("https://")) return null
        if (path.startsWith(REFERENCE_PREFIX)) return path.removePrefix(REFERENCE_PREFIX).takeIf(::isSha256)
        val source = File(LocalImagePath.resolve(path.removePrefix("file://"), imagesDirectory))
        if (!source.isFile) return null
        // Une photo recue d'un autre appareil : son nom porte deja son empreinte.
        val name = source.name
        if (name.startsWith(FILE_PREFIX) && name.endsWith(".jpg")) {
            val sha256 = name.removePrefix(FILE_PREFIX).removeSuffix(".jpg")
            if (isSha256(sha256)) return sha256
        }
        store.photoHash(source.absolutePath)?.let { known -> if (file(known).isFile) return known }
        val reduced = compressor.compress(source) ?: return null
        val sha256 = sha256Of(reduced)
        val target = file(sha256)
        if (!target.isFile) {
            imagesDirectory.mkdirs()
            target.writeBytes(reduced)
        }
        store.savePhotoHash(source.absolutePath, sha256)
        return sha256
    }

    companion object {
        const val REFERENCE_PREFIX = "otakam-photo:"
        const val FILE_PREFIX = "otakam_"
        private val SHA256 = Regex("[0-9a-f]{64}")

        fun isSha256(text: String) = SHA256.matches(text)

        fun sha256Of(bytes: ByteArray): String =
            MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

        /** [document] avec chaque chemin d'image passe par [transform] ; le reste a l'identique. */
        fun mapImagePaths(document: JsonElement, transform: (String) -> String): JsonElement = when (document) {
            is JsonObject -> {
                val path = (document["path"] as? JsonPrimitive)?.contentOrNull
                if ((document["__t"] as? JsonPrimitive)?.contentOrNull == "image" && path != null) {
                    JsonObject(document + ("path" to JsonPrimitive(transform(path))))
                } else {
                    JsonObject(document.mapValues { (_, value) -> mapImagePaths(value, transform) })
                }
            }
            is JsonArray -> JsonArray(document.map { mapImagePaths(it, transform) })
            else -> document
        }

        /** Les empreintes citees par un document deja pret a l'envoi. */
        fun referencesIn(document: JsonElement): Set<String> {
            val found = linkedSetOf<String>()
            mapImagePaths(document) { path ->
                if (path.startsWith(REFERENCE_PREFIX)) path.removePrefix(REFERENCE_PREFIX).takeIf(::isSha256)?.let(found::add)
                path
            }
            return found
        }
    }
}

/**
 * La reduction reelle : 2048 px sur le plus grand cote, JPEG qualite 80, l'orientation EXIF appliquee aux
 * pixels (la copie n'a plus d'EXIF, sans quoi une photo prise en portrait arriverait couchee).
 */
object AndroidPhotoCompressor : PhotoCompressor {
    const val MAX_SIDE = 2048
    const val QUALITY = 80

    override fun compress(source: File): ByteArray? = compress(source, MAX_SIDE)

    /** La meme reduction, a [maxSide] pixels sur le plus grand cote. */
    fun compress(source: File, maxSide: Int): ByteArray? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val decoded = BitmapFactory.decodeFile(source.path, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return null
        val longest = max(decoded.width, decoded.height)
        val scale = if (longest > maxSide) maxSide.toFloat() / longest else 1f
        val matrix = Matrix().apply {
            if (scale < 1f) postScale(scale, scale)
            val degrees = rotationOf(source)
            if (degrees != 0) postRotate(degrees.toFloat())
        }
        val oriented = if (matrix.isIdentity) decoded
        else Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        val out = ByteArrayOutputStream()
        oriented.compress(Bitmap.CompressFormat.JPEG, QUALITY, out)
        if (oriented !== decoded) oriented.recycle()
        decoded.recycle()
        return out.toByteArray()
    }

    private fun rotationOf(source: File): Int = try {
        when (ExifInterface(source.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
    } catch (_: IOException) {
        0
    }
}
