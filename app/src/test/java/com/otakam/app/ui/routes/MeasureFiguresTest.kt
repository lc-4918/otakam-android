package com.otakam.app.ui.routes

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.otakam.app.ui.theme.OtakamTypography
import com.otakam.app.ui.tour.SnapshotChangesRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode

/** Les chiffres de la mesure : unites entieres et cases de meme hauteur, sur un petit ecran et en toute langue. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MeasureFiguresTest {

    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createComposeRule()

    private val values = listOf("126,66 km", "~10 h 48 min", "12 340 ft", "11 340 ft")

    private fun check(language: String, fontScale: Float) {
        RuntimeEnvironment.setQualifiers(language)
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                androidx.compose.material3.MaterialTheme(typography = OtakamTypography) {
                    // 320 dp d'ecran, moins les marges de la feuille.
                    MeasureFigures(values[0], values[1], values[2], values[3], Modifier.width(292.dp))
                }
            }
        }
        values.forEach { value ->
            val layouts = ArrayList<TextLayoutResult>()
            compose.onNodeWithText(value).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(layouts)
            val layout = layouts.single()
            // hasVisualOverflow compare le cadre du texte, plus large que lui, et non ses lettres.
            val lineWidth = layout.getLineRight(0) - layout.getLineLeft(0)
            assertTrue("$value coupe en $language : $lineWidth > ${layout.size.width}", lineWidth <= layout.size.width + 1f)
        }
        val heights = listOf("distance", "duration", "ascent", "descent").map {
            val bounds = compose.onNodeWithTag("measure_$it").getUnclippedBoundsInRoot()
            assertTrue("$it sort du cadre", bounds.right <= 292.5.dp)
            bounds.bottom - bounds.top
        }
        heights.forEach { assertEquals("hauteurs $heights", heights[0].value, it.value, 0.6f) }
    }

    @Test fun francais() = check("fr", 1.3f)
    @Test fun anglais() = check("en", 1.3f)
    @Test fun allemand() = check("de", 1.3f)
    @Test fun espagnol() = check("es", 1.3f)
    @Test fun italien() = check("it", 1.3f)
    @Test fun catalan() = check("ca", 1.3f)
    @Test fun portugais() = check("pt", 1.3f)
    @Test fun basque() = check("eu", 1.3f)
}
