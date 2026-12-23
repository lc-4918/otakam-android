package com.otakam.app.data.sync

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.exifinterface.media.ExifInterface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** La copie reduite n'a plus d'EXIF : l'orientation doit etre passee dans les pixels. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AndroidPhotoCompressorTest {
    @get:Rule val temporaryFolder = TemporaryFolder()

    private fun landscapePhoto(orientation: Int?): File {
        val photo = temporaryFolder.newFile("photo.jpg")
        photo.outputStream().use {
            Bitmap.createBitmap(40, 20, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 90, it)
        }
        if (orientation != null) ExifInterface(photo.path).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
            saveAttributes()
        }
        return photo
    }

    private fun compressedSize(photo: File): Pair<Int, Int> {
        val bytes = AndroidPhotoCompressor.compress(photo)!!
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        return bitmap.width to bitmap.height
    }

    @Test fun `une photo prise en portrait est redressee`() {
        assertEquals(20 to 40, compressedSize(landscapePhoto(ExifInterface.ORIENTATION_ROTATE_90)))
    }

    @Test fun `une photo sans orientation garde son sens`() {
        assertEquals(40 to 20, compressedSize(landscapePhoto(null)))
    }

    @Test fun `un fichier qui n'est pas une image ne donne rien`() {
        val text = temporaryFolder.newFile("notes.txt").apply { writeText("pas une image") }
        assertNull(AndroidPhotoCompressor.compress(text))
    }
}
