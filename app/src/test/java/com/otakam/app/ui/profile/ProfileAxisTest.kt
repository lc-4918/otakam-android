package com.otakam.app.ui.profile

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import com.otakam.app.ui.tour.SnapshotChangesRule
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** Les altitudes de l'axe : entieres, et dans la police de l'application. Police mesuree pour de vrai. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfileAxisTest {

    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createComposeRule()

    @Test fun `quatre chiffres tiennent dans la marge, a toute densite`() {
        val typefaces = ArrayList<Typeface>()
        compose.setContent {
            MaterialTheme {
                val regular = profileAxisTypeface(bold = false)
                val bold = profileAxisTypeface(bold = true)
                androidx.compose.runtime.SideEffect { typefaces.clear(); typefaces += listOf(regular, bold) }
            }
        }
        compose.waitForIdle()
        typefaces.forEach { typeface ->
            assertNotEquals("la police du systeme", Typeface.DEFAULT, typeface)
            for (fontPx in listOf(9f, 18f, 27f, 42f)) {
                val paint = Paint().apply { textSize = fontPx; this.typeface = typeface }
                for (label in listOf("0000", "4000", "8888", "-400")) {
                    val width = paint.measureText(label)
                    assertTrue("$label a $fontPx px : $width", width + 5f <= padL(fontPx))
                }
            }
        }
    }
}
