package com.otakam.app.data.imp

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import com.otakam.app.data.repo.LocalImagePath
import com.otakam.app.domain.model.PointFeature
import com.otakam.app.domain.model.PropValue
import java.io.File

/**
 * Les photos du telephone que cite un fichier importe, et leur recherche dans un dossier choisi.
 *
 * Un GPX d'OruxMaps, d'OsmAnd, de Locus ou de Garmin ne contient pas ses photos : il donne leur chemin.
 * Lire ce chemin demanderait READ_MEDIA_IMAGES, que Google Play reserve aux applications centrees sur les
 * photos. L'utilisateur designe donc le dossier par le selecteur du systeme, qui ne demande aucune
 * permission, et les photos s'y retrouvent par leur nom.
 */
object CitedPhotos {

    /** Un fichier trouve sous le dossier choisi : ses dossiers et son nom, et de quoi le lire. */
    data class FolderFile<T>(val segments: List<String>, val source: T)

    /**
     * Les chemins des photos citees par [points] que l'application ne sait pas lire elle-meme, sans doublon.
     *
     * Une photo en ligne n'est pas a chercher. Un chemin du stockage prive d'une application (/data/...)
     * non plus : personne ne peut choisir ce dossier-la.
     */
    fun missingPaths(points: List<PointFeature>, isReadable: (String) -> Boolean = ::isReadable): List<String> =
        points.asSequence()
            .flatMap { it.props.values }
            .filterIsInstance<PropValue.Image>()
            .map { it.path }
            .filter { it.isNotBlank() && !it.startsWith("http://") && !it.startsWith("https://") }
            .filterNot { it.removePrefix("file://").startsWith("/data/") }
            .distinctBy(::segmentsOf)
            .filterNot(isReadable)
            .toList()

    /** De quoi lire [path] parmi [photos], meme si le fichier importe l'ecrit aussi d'une autre facon. */
    fun <T> sourceOf(photos: Map<String, T>, path: String): T? =
        photos[path] ?: segmentsOf(path).let { segments -> photos.entries.firstOrNull { segmentsOf(it.key) == segments }?.value }

    /** Les dossiers et le nom d'un chemin cite, ecrit a la facon d'Android ou de Windows. */
    internal fun segmentsOf(path: String): List<String> {
        val plainPath = if (path.startsWith("file://")) Uri.decode(path.removePrefix("file://")) else path
        return plainPath.split('/', '\\').filter { it.isNotEmpty() }
    }

    /**
     * Rend, pour chaque chemin de [citedPaths] retrouve parmi [files], de quoi le lire.
     *
     * Le nom doit etre le meme, a la casse pres. Entre plusieurs fichiers du meme nom, celui dont les
     * dossiers ressemblent le plus au chemin cite l'emporte. Un fichier ne sert qu'une fois : deux photos
     * homonymes de dossiers differents ne doivent pas montrer la meme image.
     */
    fun <T> match(citedPaths: List<String>, files: List<FolderFile<T>>): Map<String, T> {
        val filesByName = files.groupBy { it.segments.last().lowercase() }
        val candidates = citedPaths.flatMap { path ->
            val citedSegments = segmentsOf(path)
            filesByName[citedSegments.lastOrNull()?.lowercase()].orEmpty()
                .map { file -> Triple(path, file, commonTail(citedSegments, file.segments)) }
        }.sortedByDescending { it.third }
        val matches = LinkedHashMap<String, T>()
        val usedFiles = HashSet<FolderFile<T>>()
        candidates.forEach { (path, file, _) ->
            if (path !in matches && usedFiles.add(file)) matches[path] = file.source
        }
        return matches
    }

    /** Le nombre de segments identiques en partant de la fin. */
    private fun commonTail(first: List<String>, second: List<String>): Int =
        first.asReversed().zip(second.asReversed()).takeWhile { (a, b) -> a.equals(b, ignoreCase = true) }.size

    /**
     * Cherche [citedPaths] sous le dossier [treeUri], sous-dossiers compris.
     *
     * Un sous-dossier illisible est passe. [checkActive] est appele a chaque dossier, pour qu'une recherche
     * abandonnee s'arrete.
     */
    fun findInFolder(
        resolver: ContentResolver, treeUri: Uri, citedPaths: List<String>, checkActive: () -> Unit = {},
    ): Map<String, Uri> {
        val wantedNames = citedPaths.mapNotNull { segmentsOf(it).lastOrNull()?.lowercase() }.toSet()
        val rootId = DocumentsContract.getTreeDocumentId(treeUri)
        val found = ArrayList<FolderFile<Uri>>()
        val visitedIds = hashSetOf(rootId)
        val pending = ArrayDeque(listOf(rootId to segmentsOf(rootId.substringAfter(':'))))
        while (pending.isNotEmpty()) {
            checkActive()
            val (folderId, folderSegments) = pending.removeFirst()
            runCatching {
                resolver.query(
                    DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, folderId), CHILD_COLUMNS, null, null, null,
                )?.use { cursor ->
                    while (cursor.moveToNext()) {
                        val childId = cursor.getString(0) ?: continue
                        val childName = cursor.getString(1) ?: continue
                        if (cursor.getString(2) == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (visitedIds.add(childId)) pending.addLast(childId to folderSegments + childName)
                        } else if (childName.lowercase() in wantedNames) {
                            found.add(FolderFile(folderSegments + childName,
                                DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)))
                        }
                    }
                }
            }
        }
        return match(citedPaths, found)
    }

    private val CHILD_COLUMNS = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
    )

    /** Lire un octet plutot que tester l'existence : un fichier du stockage partage peut exister et se refuser. */
    private fun isReadable(path: String): Boolean = runCatching {
        File(LocalImagePath.resolve(path.removePrefix("file://"))).inputStream().use { it.read() }
    }.isSuccess
}
