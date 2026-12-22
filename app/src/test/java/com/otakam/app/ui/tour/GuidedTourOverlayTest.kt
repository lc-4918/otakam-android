package com.otakam.app.ui.tour

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import com.otakam.app.ui.theme.OtakamTheme
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GuidedTourOverlayTest {
    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createComposeRule()

    private val tour = GuidedTourState()

    private fun shown(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    @Test fun `le rond d'attente se montre des l'appui sur la visite, jusqu'a sa premiere bulle`() {
        compose.setContent { OtakamTheme { GuidedTourOverlay(tour) } }
        assertFalse(shown("busy_spinner"))

        compose.runOnIdle { tour.start(GuidedTour.BASEMAP) }
        compose.onNodeWithTag("busy_spinner").assertIsDisplayed()
        assertFalse(shown("tour_bubble"))

        compose.runOnIdle { tour.prepare(GuidedTour.BASEMAP, SceneTourScript(GuidedTour.BASEMAP.steps)) }
        compose.waitUntil(10_000) { shown("tour_bubble") }
        assertFalse(shown("busy_spinner"))
    }
}
