package com.otakam.app.ui.theme

import com.otakam.app.ui.tour.SnapshotChangesRule
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import com.otakam.app.data.db.SettingsEntity
import com.otakam.app.ui.routes.MapChrome
import com.otakam.app.ui.routes.rememberMapChrome
import com.otakam.app.ui.settings.settingsPaletteOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * La couleur de marque de TM-3 : boutons de la carte comme le bouton "Calculer" de la planche des
 * palettes, cartes des reglages teintees, entetes au fond des cartes (l'aplat de couleur a ete refuse),
 * selections et puces en couleur.
 */
@RunWith(RobolectricTestRunner::class)
class BrandAccentsTest {

    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createComposeRule()

    @Test fun `les cartes des reglages sont teintees, l'entete garde leur fond`() {
        val palette = settingsPaletteOf(OtakamLight, dark = false)
        assertEquals(OtakamLight.surfaceContainerLow, palette.card)
        assertEquals(OtakamLight.surfaceContainerHigh, palette.screen)
        assertEquals(palette.card, palette.header)
        assertEquals(OtakamLight.onSurface, palette.onHeader)
        val darkPalette = settingsPaletteOf(OtakamDark, dark = true)
        assertEquals(OtakamDark.surfaceContainerHigh, darkPalette.card)
        assertEquals(OtakamDark.surface, darkPalette.screen)
    }

    @Test fun `onglet retenu en primary, puce retenue en tertiaire`() {
        val palette = settingsPaletteOf(OtakamLight, dark = false)
        assertEquals(OtakamLight.primary, palette.selected)
        assertEquals(OtakamLight.onPrimary, palette.onSelected)
        assertEquals(OtakamLight.tertiaryContainer, palette.chipSelected)
        assertEquals(OtakamLight.onTertiaryContainer, palette.onChipSelected)
    }

    @Test fun `les boutons de la carte ont les couleurs du bouton Calculer, allumes celles du conteneur`() {
        var chrome: MapChrome? = null
        compose.setContent {
            OtakamTheme {
                // L'aplat : le relief, style par defaut, a sa propre palette (cf. ReliefButtonsTest).
                chrome = rememberMapChrome(SettingsEntity(mapButtonStyle = "flat"))
            }
        }
        compose.waitForIdle()
        assertEquals(OtakamLight.primary, chrome!!.bg)
        assertEquals(OtakamLight.onPrimary, chrome!!.buttonForeground(lit = false))
        assertEquals(OtakamLight.onPrimaryContainer, chrome!!.buttonForeground(lit = true))
    }

    /** Annuler, a cote d'un bouton plein : sans fond, texte et contour du vert du bouton plein. */
    @Test fun `secondary buttons have no fill, a primary text and a primary outline`() {
        var container: Color? = null
        var content: Color? = null
        var border: androidx.compose.foundation.BorderStroke? = null
        compose.setContent {
            OtakamTheme {
                val colors = secondaryButtonColors()
                container = colors.containerColor
                content = colors.contentColor
                border = secondaryButtonBorder()
            }
        }
        compose.waitForIdle()
        assertEquals(Color.Transparent, container)
        assertEquals(OtakamLight.primary, content)
        assertEquals(androidx.compose.ui.graphics.SolidColor(OtakamLight.primary), border!!.brush)
        assertEquals(1f, border!!.width.value)
    }

    @Test fun `les petits boutons prennent primary et onPrimary, translucides sur une image`() {
        var opaque: Color? = null
        var translucent: Color? = null
        var content: Color? = null
        compose.setContent {
            OtakamTheme {
                opaque = smallButtonBackground()
                translucent = smallButtonBackground(translucent = true)
                content = smallButtonContent()
            }
        }
        compose.waitForIdle()
        assertEquals(OtakamLight.primary, opaque)
        assertEquals(OtakamLight.primary.copy(alpha = TranslucentSmallButtonAlpha), translucent)
        assertEquals(OtakamLight.onPrimary, content)
    }

    @Test fun `le theme pose le clair ou le sombre de Mousse selon le reglage`() {
        var lightPrimary: Color? = null
        var darkPrimary: Color? = null
        compose.setContent {
            OtakamTheme("light") { lightPrimary = MaterialTheme.colorScheme.primary }
            OtakamTheme("dark") { darkPrimary = MaterialTheme.colorScheme.primary }
        }
        compose.waitForIdle()
        assertEquals(OtakamLight.primary, lightPrimary)
        assertEquals(OtakamDark.primary, darkPrimary)
    }
}
