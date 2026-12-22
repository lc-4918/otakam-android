@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.otakam.app.ui.components.layermanager

import com.otakam.app.ui.tour.SnapshotChangesRule
import androidx.activity.ComponentActivity
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.otakam.app.ui.routes.TestOtakamApp
import com.otakam.app.ui.theme.OtakamDark
import com.otakam.app.ui.theme.OtakamLight
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Les couleurs du choix dans le gestionnaire de cartes : la puce Monde ou Pays retenue et l'onglet actif de
 * la barre du bas prennent la secondaire claire du theme, leur contour le vert des boutons secondaires.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr-w360dp-h640dp", application = TestOtakamApp::class)
class LayerPanelPaletteUiTest {
    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    private fun paletteFor(colorScheme: ColorScheme): LayerPanelPalette {
        var palette: LayerPanelPalette? = null
        compose.setContent { MaterialTheme(colorScheme = colorScheme) { palette = layerPanelPalette() } }
        compose.waitForIdle()
        return palette!!
    }

    @Test fun `en theme clair, le choix prend la secondaire claire du theme`() {
        val palette = paletteFor(OtakamLight)
        assertEquals(OtakamLight.secondaryContainer, palette.activeFill)
        assertEquals(OtakamLight.onSecondaryContainer, palette.onActive)
        assertEquals(OtakamLight.primary, palette.chipBorder)
        assertEquals(OtakamLight.secondaryContainer, layerPanelRipple(palette).color)
    }

    @Test fun `en theme sombre aussi`() {
        val palette = paletteFor(OtakamDark)
        assertEquals(OtakamDark.secondaryContainer, palette.activeFill)
        assertEquals(OtakamDark.onSecondaryContainer, palette.onActive)
        assertEquals(OtakamDark.primary, palette.chipBorder)
    }

    @Test fun `le contour des puces est le trait fin des boutons secondaires`() {
        assertEquals(1f, ChipBorderWidth.value)
    }
}
