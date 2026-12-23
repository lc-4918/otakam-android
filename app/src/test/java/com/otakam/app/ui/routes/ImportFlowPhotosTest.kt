package com.otakam.app.ui.routes

import android.app.Application
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.data.imp.PhotoFolderProvider
import com.otakam.app.domain.model.RoutingProfile
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Les photos citees, du chargement des fichiers jusqu'a l'import (cf. ImportFlow). */
@RunWith(RobolectricTestRunner::class)
class ImportFlowPhotosTest {

    @get:Rule val storage = TemporaryFolder()

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val scope = CoroutineScope(Job() + Dispatchers.Unconfined)

    /** Les photos parties avec chaque fichier importe. */
    private val importedPhotos = ArrayList<Map<String, Uri>>()
    private val flow = ImportFlow(context, scope, { _, _, _, _, photos -> importedPhotos.add(photos) }, {})

    private val citedPath = "/storage/emulated/0/DCIM/a.jpg"

    @Before fun preparePhotos() {
        File(storage.root, "DCIM").mkdirs()
        File(storage.root, "DCIM/a.jpg").writeText("photo")
        PhotoFolderProvider.install(storage.root)
    }

    @After fun stop() = scope.cancel()

    private fun gpx(name: String, link: String): Uri = Uri.fromFile(storage.newFile(name).apply {
        writeText("""<gpx version="1.1"><wpt lat="43" lon="1"><name>A</name>$link</wpt></gpx>""")
    })

    private fun load(uri: Uri) { flow.onFilesPicked(listOf(uri)); settle() }
    private fun settle() = runBlocking { scope.coroutineContext.job.children.forEach { it.join() } }

    @Test fun `les photos trouvees dans le dossier partent avec l'import`() {
        load(gpx("a.gpx", """<link href="$citedPath"/>"""))
        assertEquals(ImportPhotos(listOf(citedPath)), flow.photos)
        flow.onPhotoFolderPicked(PhotoFolderProvider.treeUri("DCIM")); settle()
        assertEquals(setOf(citedPath), flow.photos.found?.keys)
        flow.confirm(null, RoutingProfile.FOOT)
        assertEquals(setOf(citedPath), importedPhotos.single().keys)
        assertEquals(ImportPhotos(), flow.photos)
    }

    @Test fun `sans dossier, l'import part sans photo`() {
        load(gpx("a.gpx", """<link href="$citedPath"/>"""))
        flow.confirm(null, RoutingProfile.FOOT)
        assertTrue(importedPhotos.single().isEmpty())
    }

    @Test fun `un second dossier complete le premier`() {
        File(storage.root, "Orux").mkdirs()
        File(storage.root, "Orux/b.jpg").writeText("photo")
        load(gpx("a.gpx", """<link href="$citedPath"/><link href="/sdcard/Orux/b.jpg"/>"""))
        flow.onPhotoFolderPicked(PhotoFolderProvider.treeUri("DCIM")); settle()
        assertEquals(1, flow.photos.found?.size)
        flow.onPhotoFolderPicked(PhotoFolderProvider.treeUri("Orux")); settle()
        assertEquals(2, flow.photos.found?.size)
    }

    @Test fun `renoncer au dossier laisse les photos deja retrouvees`() {
        load(gpx("a.gpx", """<link href="$citedPath"/>"""))
        flow.onPhotoFolderPicked(PhotoFolderProvider.treeUri("DCIM")); settle()
        flow.onPhotoFolderPicked(null)
        assertEquals(1, flow.photos.found?.size)
    }

    @Test fun `d'autres fichiers effacent les photos des precedents`() {
        load(gpx("a.gpx", """<link href="$citedPath"/>"""))
        load(gpx("b.gpx", ""))
        assertEquals(ImportPhotos(), flow.photos)
    }

    @Test fun `un fichier illisible ne bloque rien`() {
        load(Uri.fromFile(storage.newFile("casse.gpx").apply { writeText("<gpx") }))
        assertFalse(flow.photos.busy)
        assertNull(flow.photos.found)
    }
}
