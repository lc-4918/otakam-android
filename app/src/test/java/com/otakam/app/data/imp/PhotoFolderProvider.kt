package com.otakam.app.data.imp

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import java.io.File
import java.io.FileNotFoundException
import org.robolectric.Robolectric

/**
 * Un stockage partage de test, qui repond comme le selecteur du systeme : "primary:DCIM/Camera/a.jpg".
 *
 * Un simple ContentProvider et non un DocumentsProvider : Robolectric appelle l'ancienne forme de query,
 * que DocumentsProvider refuse.
 */
class PhotoFolderProvider : ContentProvider() {

    override fun onCreate() = true

    /** Seule requete servie : le contenu d'un dossier. */
    override fun query(
        uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?,
    ): Cursor {
        val folderId = DocumentsContract.getDocumentId(uri)
        val folder = fileOf(folderId)
        if (folder.name == UNREADABLE_FOLDER) throw SecurityException(folderId)
        return MatrixCursor(projection).also { cursor ->
            folder.listFiles().orEmpty().sorted().forEach { file ->
                cursor.addRow(projection!!.map { column ->
                    when (column) {
                        Document.COLUMN_DOCUMENT_ID -> "$folderId/${file.name}"
                        Document.COLUMN_DISPLAY_NAME -> file.name
                        else -> if (file.isDirectory) Document.MIME_TYPE_DIR else "image/jpeg"
                    }
                })
            }
        }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val file = fileOf(DocumentsContract.getDocumentId(uri))
        if (!file.isFile) throw FileNotFoundException(file.path)
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0

    companion object {
        const val UNREADABLE_FOLDER = "illisible"
        private const val AUTHORITY = "com.otakam.app.test.photos"
        private lateinit var storageRoot: File

        private fun fileOf(documentId: String) = File(storageRoot, documentId.substringAfter(':'))

        /** Met en service le fournisseur sur [root]. */
        fun install(root: File) {
            storageRoot = root
            Robolectric.setupContentProvider(PhotoFolderProvider::class.java, AUTHORITY)
        }

        /** Ce que rend le selecteur de dossier pour [path], relatif a la racine du stockage. */
        fun treeUri(path: String): Uri = DocumentsContract.buildTreeDocumentUri(AUTHORITY, "primary:$path")
    }
}
