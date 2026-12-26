package com.otakam.app.account

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Les images du profil : une par compte, un nom neuf a chaque choix, rien qui traine. */
class ProfileImageStoreTest {
    @get:Rule val temporaryFolder = TemporaryFolder()

    private val directory by lazy { File(temporaryFolder.root, "profile_images") }
    private fun newStore() = ProfileImageStore(directory, clock = { 1_000L })
    private fun picture(content: String) = temporaryFolder.newFile().apply { writeText(content) }

    @Test fun `a chosen image is found again at the next start`() {
        newStore().replace(7, ProfilePicture.AVATAR, picture("face"))
        val images = newStore().images.value.getValue(7)
        assertEquals("face", images.avatar?.readText())
        assertNull(images.cover)
    }

    @Test fun `a new image has another name and the old one is erased`() {
        val store = newStore()
        store.replace(7, ProfilePicture.COVER, picture("first"))
        val first = store.images.value.getValue(7).cover
        store.replace(7, ProfilePicture.COVER, picture("second"))
        val second = store.images.value.getValue(7).cover
        assertNotEquals(first, second)
        assertEquals("second", second?.readText())
        assertEquals(1, directory.listFiles()?.size)
    }

    @Test fun `removing the images of an account leaves the others`() {
        val store = newStore()
        store.replace(7, ProfilePicture.AVATAR, picture("seven"))
        store.replace(7, ProfilePicture.COVER, picture("seven"))
        store.replace(77, ProfilePicture.AVATAR, picture("other"))
        store.removeAll(7)
        assertNull(store.images.value[7])
        assertEquals("other", store.images.value.getValue(77).avatar?.readText())
    }
}
