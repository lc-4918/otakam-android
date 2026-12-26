package com.otakam.app.map

import android.graphics.Bitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException

/** Les styles vectoriels gardes sur disque (cf. VectorStyleStore). */
@RunWith(RobolectricTestRunner::class)
class VectorStyleStoreTest {
    @get:Rule val folder = TemporaryFolder()
    private val realDownload = VectorStyleStore.download
    private val realDirectory = VectorStyleStore.directory
    private val address = "https://t/style"

    private val realScope = VectorStyleStore.backgroundScope
    private val sentValidators = mutableListOf<String>()

    @Before fun useTemporaryFolder() {
        VectorStyleStore.directory = folder.root
        // Les verifications se font sur place : finies quand style() rend la main.
        VectorStyleStore.backgroundScope = CoroutineScope(Dispatchers.Unconfined)
        relaunchApp()
    }

    @After fun restore() {
        VectorStyleStore.download = realDownload
        VectorStyleStore.directory = realDirectory
        VectorStyleStore.backgroundScope = realScope
        relaunchApp()
    }

    private fun relaunchApp() = VectorStyleStore.lastCheckTimes.clear()

    /** Un serveur qui repond "pas change" a qui presente deja [validator]. */
    private fun serve(content: String, validator: String = "") {
        VectorStyleStore.download = { _, sentValidator ->
            sentValidators += sentValidator
            if (validator.isNotEmpty() && sentValidator == validator) null
            else DownloadedFile(content.toByteArray(), validator)
        }
    }
    private fun goOffline() { VectorStyleStore.download = { _, _ -> throw IOException("hors ligne") } }
    private suspend fun shownVersion() = VectorStyleStore.style(address)!!.getInt("version")
    private fun ageCopies() = folder.root.listFiles()!!.forEach { it.setLastModified(1_000L) }

    @Test fun `un style deja vu se relit hors ligne, meme ancien`() = runTest {
        serve("""{"version":8}""")
        VectorStyleStore.style(address)
        goOffline()
        ageCopies()
        assertEquals(8, VectorStyleStore.style(address)!!.getInt("version"))
    }

    @Test fun `un style republie se voit au deuxieme affichage apres le lancement`() = runTest {
        serve("""{"version":1}""", "a")
        shownVersion()
        serve("""{"version":2}""", "b")
        relaunchApp()
        assertEquals("la copie s'affiche sans attendre", 1, shownVersion())
        assertEquals(2, shownVersion())
        relaunchApp()
        shownVersion()
        assertEquals("le nouvel ETag est garde", "b", sentValidators.last())
    }

    @Test fun `le serveur n'est pas interroge a chaque affichage`() = runTest {
        serve("""{"version":1}""", "a")
        repeat(3) { shownVersion() }
        assertEquals(1, sentValidators.size)
        relaunchApp()
        repeat(3) { shownVersion() }
        assertEquals(listOf("", "a"), sentValidators)
    }

    @Test fun `une copie d'avant les ETag est verifiee des le lancement`() = runTest {
        serve("""{"version":1}""")
        shownVersion()
        folder.root.listFiles()!!.single { it.name.endsWith(".etag") }.delete()
        serve("""{"version":2}""", "b")
        relaunchApp()
        shownVersion()
        assertEquals(2, shownVersion())
    }

    @Test fun `sans ETag, la copie sert sept jours`() = runTest {
        serve("""{"version":1}""")
        shownVersion()
        serve("""{"version":2}""")
        relaunchApp()
        repeat(2) { assertEquals(1, shownVersion()) }
        ageCopies()
        shownVersion()
        assertEquals(2, shownVersion())
    }

    @Test fun `une verification ratee garde la copie et recommence`() = runTest {
        serve("""{"version":1}""", "a")
        shownVersion()
        relaunchApp()
        goOffline()
        assertEquals(1, shownVersion())
        serve("<html>portail wifi</html>", "portail")
        repeat(2) { assertEquals(1, shownVersion()) }
        serve("""{"version":2}""", "b")
        shownVersion()
        assertEquals(2, shownVersion())
    }

    @Test fun `un contenu illisible n'est pas garde`() = runTest {
        serve("<html>portail wifi</html>")
        assertNull(VectorStyleStore.style(address))
        assertTrue(folder.root.listFiles()!!.isEmpty())
    }

    @Test fun `le suffixe de la planche passe avant la cle`() {
        assertEquals("https://t/sprite@2x.png?key=a", VectorStyleStore.spriteFile("https://t/sprite?key=a", "png"))
        assertEquals("https://t/sprite@2x.json", VectorStyleStore.spriteFile("https://t/sprite", "json"))
    }

    @Test fun `la planche est decoupee, une icone hors cadre est ignoree`() {
        val sheet = Bitmap.createBitmap(40, 20, Bitmap.Config.ARGB_8888)
        val icons = VectorStyleStore.cut(
            JSONObject(
                """{"star":{"x":20,"y":0,"width":20,"height":10,"pixelRatio":2,"sdf":true},
                    "broken":{"x":30,"y":0,"width":20,"height":10}}""",
            ),
            sheet,
        )
        val star = icons.single()
        assertEquals("star", star.name)
        assertEquals(20 to 10, star.bitmap.width to star.bitmap.height)
        assertEquals(320, star.bitmap.density)
        assertTrue(star.sdf)
    }
}
