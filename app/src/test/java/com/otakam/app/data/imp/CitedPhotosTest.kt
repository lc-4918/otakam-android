package com.otakam.app.data.imp

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.data.imp.CitedPhotos.FolderFile
import com.otakam.app.domain.model.PointFeature
import com.otakam.app.domain.model.PropValue
import java.io.File
import java.util.concurrent.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Les photos citees par un fichier importe, et leur recherche dans un dossier. */
@RunWith(RobolectricTestRunner::class)
class CitedPhotosTest {

    @get:Rule val storage = TemporaryFolder()

    private fun point(vararg paths: String) = PointFeature(
        "p0", 1.0, 43.0, LinkedHashMap(paths.withIndex().associate { (index, path) -> "photo$index" to PropValue.Image(path) }))

    private fun file(path: String) = FolderFile(path.split('/'), path)

    private fun write(path: String) = File(storage.root, path).apply { parentFile!!.mkdirs(); writeText(path) }

    @Test fun `seules les photos du telephone illisibles sont a chercher`() {
        val readable = write("lisible.jpg").path
        val points = listOf(
            point("https://site.fr/a.jpg", "", readable, "/storage/emulated/0/DCIM/a.jpg"),
            point("file:///storage/emulated/0/DCIM/a.jpg", "/data/user/0/com.otakam.app/files/images/b.jpg"),
        )
        assertEquals(listOf("/storage/emulated/0/DCIM/a.jpg"), CitedPhotos.missingPaths(points))
    }

    @Test fun `un chemin se decoupe, encode ou ecrit par Windows`() {
        assertEquals(listOf("sdcard", "Mes photos", "a.jpg"), CitedPhotos.segmentsOf("file:///sdcard/Mes%20photos/a.jpg"))
        assertEquals(listOf("C:", "photos", "a.jpg"), CitedPhotos.segmentsOf("C:\\photos\\a.jpg"))
        assertEquals(listOf("sdcard", "100%20.jpg"), CitedPhotos.segmentsOf("/sdcard/100%20.jpg"))
    }

    @Test fun `le nom suffit, a la casse pres`() {
        assertEquals(mapOf("/sdcard/Orux/IMG_1.JPG" to "Autre/img_1.jpg"),
            CitedPhotos.match(listOf("/sdcard/Orux/IMG_1.JPG", "/sdcard/Orux/absente.jpg"), listOf(file("Autre/img_1.jpg"))))
    }

    @Test fun `une photo citee sous deux ecritures se lit dans les deux cas`() {
        val photos = mapOf("/sdcard/a b.jpg" to 1)
        assertEquals(1, CitedPhotos.sourceOf(photos, "file:///sdcard/a%20b.jpg"))
        assertEquals(null, CitedPhotos.sourceOf(photos, "/sdcard/c.jpg"))
    }

    @Test fun `entre homonymes, le dossier le plus ressemblant l'emporte`() {
        val cited = listOf("/sdcard/lundi/a.jpg", "/sdcard/mardi/a.jpg")
        assertEquals(mapOf(cited[0] to "x/lundi/a.jpg", cited[1] to "x/mardi/a.jpg"),
            CitedPhotos.match(cited, listOf(file("x/mardi/a.jpg"), file("x/lundi/a.jpg"))))
    }

    @Test fun `un fichier ne sert pas a deux photos homonymes`() {
        val cited = listOf("/sdcard/lundi/a.jpg", "/sdcard/mardi/a.jpg")
        assertEquals(mapOf(cited[1] to "mardi/a.jpg"), CitedPhotos.match(cited, listOf(file("mardi/a.jpg"))))
    }

    @Test fun `la recherche descend dans les sous-dossiers et passe ceux qui se refusent`() {
        write("DCIM/Camera/a.jpg"); write("DCIM/autre.jpg")
        write("DCIM/${PhotoFolderProvider.UNREADABLE_FOLDER}/b.jpg")
        PhotoFolderProvider.install(storage.root)
        val resolver = ApplicationProvider.getApplicationContext<Application>().contentResolver
        val cited = listOf("/storage/emulated/0/DCIM/Camera/a.jpg", "/storage/emulated/0/DCIM/b.jpg")
        val found = CitedPhotos.findInFolder(resolver, PhotoFolderProvider.treeUri("DCIM"), cited)
        assertEquals(setOf(cited[0]), found.keys)
        assertEquals("DCIM/Camera/a.jpg",
            resolver.openInputStream(found.getValue(cited[0]))!!.use { it.readBytes().decodeToString() })
    }

    @Test fun `une recherche abandonnee s'arrete`() {
        PhotoFolderProvider.install(storage.root)
        val resolver = ApplicationProvider.getApplicationContext<Application>().contentResolver
        assertThrows(CancellationException::class.java) {
            CitedPhotos.findInFolder(resolver, PhotoFolderProvider.treeUri(""), listOf("/a.jpg")) { throw CancellationException() }
        }
    }
}
