package com.otakam.app.ui.routes

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.otakam.app.ui.tour.SnapshotChangesRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** La mention des sources : depliee cinq secondes au lancement, puis a la demande par le "i". */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr", application = TestOtakamApp::class)
class MapAttributionUiTest {
    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    private val state = MapAttributionState()

    private fun show() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            MaterialTheme {
                Column {
                    MapAttributionPanel(state, listOf("<a href=\"https://osm.org/copyright\">OSM</a>", "IGN"), 300.dp)
                    MapAttributionButton(state, dark = false)
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
    }

    /** L'annonce d'un etat modifie passe par la file principale : la vider avant de faire avancer l'horloge. */
    private fun settle() {
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(100)
    }

    private fun panelShown() = compose.onAllNodesWithTag(AttributionPanelTag).fetchSemanticsNodes().isNotEmpty()

    /** Cinq secondes au moins : la regle d'OpenStreetMap, a ne pas raccourcir. */
    @Test fun `the launch mention stays five seconds, then folds`() {
        assertEquals(5_000L, LaunchAttributionMs)
        show()
        compose.mainClock.advanceTimeBy(4_800)
        assertTrue(panelShown())
        compose.mainClock.advanceTimeBy(400)
        assertFalse(panelShown())
        compose.onNodeWithTag(AttributionButtonTag).assertIsDisplayed()
    }

    @Test fun `the button reopens the mention, which then stays until closed`() {
        show()
        compose.runOnIdle { state.collapse() }
        settle()
        assertFalse(panelShown())
        compose.onNodeWithTag(AttributionButtonTag).performClick()
        settle()
        compose.mainClock.advanceTimeBy(60_000)
        assertTrue(panelShown())
        compose.onNodeWithTag(AttributionButtonTag).performClick()
        settle()
        assertFalse(panelShown())
    }
}
