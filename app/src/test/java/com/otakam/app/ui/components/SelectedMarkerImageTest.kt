package com.otakam.app.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** L'image du marqueur selectionne : ses dimensions, son lisere blanc et son ombre (cf. SelectedMarkerStyle). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SelectedMarkerImageTest {

    private val density = 3f

    @Test
    fun le_pin_est_agrandi_et_la_marge_loge_l_ombre() {
        // 36 dp a densite 3 = 108 px, agrandis de 1,25 = 135 px.
        val frame = selectedMarkerFrame(108f, density)
        assertEquals(135, frame.pinSize)
        // Ombre : 4 dp de decalage + 2 x 2,5 dp de flou = 9 dp = 27 px.
        assertEquals(27, frame.margin)
        assertEquals(135 + 2 * 27, frame.imageSize)
        // La pointe, a une marge du bas de l'image, retombe sur le point : 9 dp vers le bas.
        assertEquals(9f, frame.anchorOffset, 1e-4f)
    }

    @Test
    fun le_depart_de_l_animation_rend_la_taille_des_autres_marqueurs() {
        val frame = selectedMarkerFrame(108f, density)
        assertEquals(108f, frame.pinSize * SelectedMarkerStyle.START_ICON_SIZE, 0.5f)
    }

    @Test
    fun l_image_porte_le_pin_borde_de_blanc_et_son_ombre() {
        val frame = selectedMarkerFrame(108f, density)
        val pin = discPin(frame.pinSize)
        val image = selectedMarkerBitmap(pin, frame, density)
        assertEquals(frame.imageSize, image.width)
        assertEquals(frame.imageSize, image.height)
        val center = frame.margin + frame.pinSize / 2
        val radius = frame.pinSize / 2
        // Le pin lui-meme, rouge, au centre.
        assertEquals(Color.RED, image.getPixel(center, center))
        // Juste a sa gauche, dans l'epaisseur du lisere (1 dp = 3 px), du blanc presque opaque.
        val halo = image.getPixel(center - radius - 1, center)
        assertTrue("lisere opaque", Color.alpha(halo) > 200)
        assertTrue("lisere blanc", Color.red(halo) > 230 && Color.green(halo) > 230 && Color.blue(halo) > 230)
        // Sous le pin, hors du lisere (3 px) mais dans l'ombre decalee de 12 px vers le bas : sombre et
        // translucide.
        val shadow = image.getPixel(center + 6, center + radius + 8)
        assertTrue("ombre presente", Color.alpha(shadow) in 20..160)
        assertTrue("ombre sombre", Color.red(shadow) < 60)
        // En haut a gauche, a l'oppose de l'ombre et hors du lisere : rien.
        assertEquals(0, Color.alpha(image.getPixel(center - radius - 8, center - radius / 2)))
    }

    /** Un disque rouge en guise de pin : la silhouette suffit a verifier le lisere et l'ombre. */
    private fun discPin(size: Int): Bitmap {
        val bitmap = createBitmap(size, size)
        Canvas(bitmap).drawCircle(size / 2f, size / 2f, size / 2f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.RED })
        return bitmap
    }
}
