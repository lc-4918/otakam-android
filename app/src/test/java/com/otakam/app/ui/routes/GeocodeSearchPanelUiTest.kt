package com.otakam.app.ui.routes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.otakam.app.geocode.GeocodePlace
import com.otakam.app.ui.geocode.GeocodeFieldTag
import com.otakam.app.ui.geocode.GeocodeSearchState
import com.otakam.app.ui.tour.SnapshotChangesRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Le champ de recherche de lieu, en haut de l'ecran, a droite du premier bouton. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr-w360dp-h720dp")
class GeocodeSearchPanelUiTest {

    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createComposeRule()

    private val places = (1..6).map { GeocodePlace("Lieu $it", 6.0 + it, 45.0) }
    private var picked: GeocodePlace? = null

    private fun showPanel(availableHeight: Int = 720) = compose.setContent {
        Box(Modifier.requiredSize(360.dp, availableHeight.dp).testTag("screen")) {
            GeocodeSearchPanel(GeocodeSearchState().apply { openSearch(); results = places }, 48.dp) { picked = it }
        }
    }

    @Test fun `le champ va du menu au bord droit, a la hauteur des boutons`() {
        showPanel()
        val screen = compose.onNodeWithTag("screen").getUnclippedBoundsInRoot()
        val field = compose.onNodeWithTag(GeocodeFieldTag).getUnclippedBoundsInRoot()
        assertEquals(64f, (field.left - screen.left).value, 1f)
        assertEquals(8f, (screen.right - field.right).value, 1f)
        assertEquals(8f, (field.top - screen.top).value, 1f)
    }

    @Test fun `les resultats s'ouvrent dessous et se choisissent`() {
        showPanel()
        val field = compose.onNodeWithTag(GeocodeFieldTag).getUnclippedBoundsInRoot()
        compose.onNodeWithText("Lieu 1").assertIsDisplayed()
        assertTrue(compose.onNodeWithText("Lieu 1").getUnclippedBoundsInRoot().top >= field.bottom)
        compose.onNodeWithText("Lieu 2").performClick()
        assertEquals(places[1], picked)
    }

    /** Le peu de hauteur que laisse le clavier, telephone couche : le champ garde la sienne. */
    @Test fun `sur un ecran bas, le champ reste entier et la premiere proposition visible`() {
        showPanel(availableHeight = 150)
        val field = compose.onNodeWithTag(GeocodeFieldTag).getUnclippedBoundsInRoot()
        assertTrue((field.bottom - field.top).value >= 47f)
        compose.onNodeWithText("Lieu 1").assertIsDisplayed()
    }
}
